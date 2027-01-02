package app.repaved.launcher.drive

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.Writer
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.coroutines.CoroutineContext

// Recorded drives are kept in this folder, inside the app's own
// storage. No other app can read it, and it needs no permission.
private const val DRIVE_FOLDER = "drives"

private const val FILE_START = "drive-"

/** Every drive file ends this way. A spreadsheet opens it. */
const val DRIVE_FILE_ENDING = ".csv"

// A recording is named for the moment it began, in UTC, such as
// drive-2027-01-01-143005.csv. UTC has no summer time, so two drives
// an hour apart can never get one name.
private val FILE_STAMP: DateTimeFormatter =
    DateTimeFormatter
        .ofPattern("yyyy-MM-dd-HHmmss")
        .withZone(ZoneOffset.UTC)

/**
 * What the recorder is doing.
 *
 * - `running` is true while a drive is being recorded. It turns
 *   false by itself when the file is full, at `DRIVE_FILE_LIMIT`.
 * - `file` is where the newest recording is going, or went. It is null
 *   until the first recording starts, and when no file could be made.
 * - `failed` is true when the newest recording could not start, or
 *   stopped by itself, because its file could not be written. Starting
 *   again clears it.
 */
data class DriveRecording(
    val running: Boolean,
    val file: File?,
    val failed: Boolean,
)

private val NOTHING_RECORDED =
    DriveRecording(running = false, file = null, failed = false)

private val COULD_NOT_START =
    DriveRecording(running = false, file = null, failed = true)

/** The folder that recorded drives are kept in, on this unit. */
fun driveFolder(context: Context): File = File(context.filesDir, DRIVE_FOLDER)

// Makes the file for a new recording, with the line that names the
// columns already in it, so that it is a drive from its first moment.
// It gives null when the file cannot be made: the disk is full, or
// the folder cannot be written.
//
// The unit's clock can be wrong, and can be set back. If a drive by
// this name is already there, a number is added. Nothing is ever
// written over.
private fun newFile(
    folder: File,
    began: Long,
): File? {
    val name = FILE_START + FILE_STAMP.format(Instant.ofEpochMilli(began))
    var file = File(folder, name + DRIVE_FILE_ENDING)
    var number = 2

    try {
        folder.mkdirs()

        while (!file.createNewFile()) {
            file = File(folder, "$name-$number$DRIVE_FILE_ENDING")
            number += 1
        }

        file.writeText(DRIVE_HEADER + "\n")
    } catch (failure: IOException) {
        return null
    }

    return file
}

// Each line is handed to Android at once, so an app that is killed
// or crashes loses nothing. Android puts it on the disk a little
// later. This does not wait for that: it would mean a write to the
// flash chip every second of every drive.
private fun writeLine(
    writer: Writer,
    line: String,
) {
    writer.write(line)
    writer.write("\n")
    writer.flush()
}

// Runs a listener right where a position is handed out: on that
// thread, before the source does anything else.
//
// A source holds only its newest position. A listener that is told
// "later" can come too late: when a coroutine on the main thread
// hands out two positions in one go, even the dispatcher that
// coroutines call unconfined puts the listener in a line behind that
// coroutine, and the first position is gone by the time it looks.
// This one never queues. It only suits a listener that does next to
// nothing, which is why the recorder's listener just passes each
// position on to the thread that writes.
private object RightThere : CoroutineDispatcher() {
    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        block.run()
    }
}

/**
 * Writes a drive to a file, one line for each position that a flow
 * gives out, for as long as it runs. The format is in DriveFile.kt.
 *
 * It listens to any flow of positions: a source's `positions`, a GPS
 * source's raw fixes, or a replay. It adds nothing of its own. A
 * recording starts with the position a `StateFlow` already holds, if
 * it has one.
 *
 * What it keeps is what `positionForFile` keeps. A value that makes
 * no sense is written as "not measured," and a fix that is nowhere
 * on Earth, or older than the one before it, is left out. So a
 * recording can always be read back.
 *
 * The file stays on the unit, in the app's own storage. Nothing is
 * sent anywhere.
 *
 * This is the whole way in: `start`, `stop` and `recording`. Call
 * `start` and `stop` from the main thread. `start` makes the file
 * there, which is quick. The writing happens on another thread.
 *
 * It sees every position that one thread hands out, however fast,
 * because it listens right where each is handed out. One limit is
 * left, and it is the flow's, not the recorder's: a `StateFlow`
 * holds only its newest value, so when two threads hand out
 * positions at the very same moment, one can be gone before anyone
 * could look. A flow that keeps a few values back has no such limit.
 */
class DriveRecorder(
    private val positions: Flow<CarPosition?>,
    private val folder: File,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val writeOn: CoroutineDispatcher = Dispatchers.IO,
    private val limit: Long = DRIVE_FILE_LIMIT,
) {
    private val state = MutableStateFlow(NOTHING_RECORDED)

    // The two halves of the recording that is running, if one is.
    private var listening: Job? = null

    private var queued: Channel<CarPosition>? = null

    /** Whether a drive is being recorded, and where the file is. */
    val recording: StateFlow<DriveRecording> = state

    // Passes each position on to the writer. It runs until it is
    // cancelled.
    private suspend fun listen(queue: SendChannel<CarPosition>) {
        positions.collect { position ->
            if (position != null) {
                queue.trySend(position)
            }
        }
    }

    // Writes the queued positions until the queue is closed and
    // empty, or the file is full, or the file cannot be written.
    private suspend fun write(
        file: File,
        queue: ReceiveChannel<CarPosition>,
    ) {
        val lines = DriveLines()
        var size = file.length()

        FileOutputStream(file, true).bufferedWriter().use { writer ->
            for (position in queue) {
                val line = lines.next(position) ?: continue

                // A file that was deleted can still be written to,
                // and the lines go nowhere. Say so instead.
                if (!file.isFile) {
                    throw IOException("The drive file is gone.")
                }

                // A line holds plain letters, so it is as many bytes
                // as it is long, plus one for its ending.
                size += line.length + 1

                // The reader refuses a file past the limit, so the
                // recording ends here, whole and readable.
                if (size > limit) {
                    return
                }

                writeLine(writer, line)
            }
        }
    }

    // Notes that the recording to this file is over. A newer
    // recording has another file, and is left alone.
    private fun ended(
        file: File,
        failed: Boolean,
    ) {
        state.update { current ->
            if (current.file != file) {
                return@update current
            }

            current.copy(running = false, failed = current.failed || failed)
        }
    }

    /**
     * Starts a new recording in a new file. It does nothing when one
     * is already running. When the file cannot be made, or the
     * recorder's scope has ended, `recording` says that it failed.
     */
    fun start() {
        if (state.value.running) {
            return
        }

        // A scope that has ended runs nothing, so no file is made.
        if (!scope.isActive) {
            state.value = COULD_NOT_START
            return
        }

        val file = newFile(folder, clock())

        if (file == null) {
            state.value = COULD_NOT_START
            return
        }

        state.value =
            DriveRecording(running = true, file = file, failed = false)

        val queue = Channel<CarPosition>(Channel.UNLIMITED)

        val listener =
            scope.launch(RightThere) {
                listen(queue)
            }

        val writer =
            scope.launch(writeOn) {
                try {
                    write(file, queue)
                } catch (failure: IOException) {
                    // A full disk ends the recording. It must never
                    // end the app.
                    ended(file, failed = true)
                }
            }

        // However the writing ends, the recorder stops listening and
        // stops saying that it runs. This is also called when the
        // scope ends, even before the writer got to begin.
        writer.invokeOnCompletion {
            listener.cancel()
            ended(file, failed = false)
        }

        listening = listener
        queued = queue
    }

    /**
     * Stops the recording. What was handed out before this call is
     * still written, and then the file is closed. `recording` still
     * says where the file is. It does nothing when no recording is
     * running.
     */
    fun stop() {
        if (!state.value.running) {
            return
        }

        // No new positions, and the writer ends when it has written
        // the ones that are queued.
        listening?.cancel()
        queued?.close()

        listening = null
        queued = null

        state.update { current -> current.copy(running = false) }
    }
}

/**
 * A recorder that keeps its drives in the app's own storage. Give it
 * the flow to record, such as a source's `positions`. The scope
 * decides how long a recording can last: when the scope ends, so does
 * the recording, and its file is closed.
 */
fun driveRecorder(
    context: Context,
    positions: Flow<CarPosition?>,
    scope: CoroutineScope,
): DriveRecorder =
    DriveRecorder(
        positions = positions,
        folder = driveFolder(context),
        scope = scope,
    )
