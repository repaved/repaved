package app.repaved.launcher.drive

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.io.Writer
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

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
 * - `running` is true while a drive is being recorded.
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

/** The folder that recorded drives are kept in, on this unit. */
fun driveFolder(context: Context): File = File(context.filesDir, DRIVE_FOLDER)

// Makes the empty file for a new recording, or gives null when it
// cannot be made: the disk is full, or the folder cannot be written.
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
    } catch (failure: IOException) {
        return null
    }

    return file
}

// Each line goes to the file at once. The unit loses power when the
// car is switched off, and a drive that ends that way must still be
// whole up to its last position.
private fun writeLine(
    writer: Writer,
    line: String,
) {
    writer.write(line)
    writer.write("\n")
    writer.flush()
}

/**
 * Writes a drive to a file, one line for each position that the source
 * gives out, for as long as it runs. The format is in DriveFile.kt.
 *
 * It listens to whatever source it is given: GPS, a replay or a fixed
 * spot. It writes what the source says and adds nothing. A recording
 * starts with the position the source already holds, if it has one.
 *
 * The file stays on the unit, in the app's own storage. Nothing is
 * sent anywhere.
 *
 * This is the whole way in: `start`, `stop` and `recording`. Call
 * `start` and `stop` from the main thread. `start` makes the empty
 * file there, which is quick. The writing happens on another thread.
 *
 * It writes every position, also when several arrive at once after
 * the unit was busy. Those moments are the ones worth a recording.
 */
class DriveRecorder(
    private val source: CarPositionSource,
    private val folder: File,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val writeOn: CoroutineDispatcher = Dispatchers.IO,
) {
    private val state = MutableStateFlow(NOTHING_RECORDED)

    // The two halves of the recording that is running, if one is.
    private var listening: Job? = null

    private var lines: Channel<String>? = null

    /** Whether a drive is being recorded, and where the file is. */
    val recording: StateFlow<DriveRecording> = state

    // Turns each position into a line and queues it for the writer.
    // It runs until it is cancelled.
    private suspend fun listen(queue: SendChannel<String>) {
        var newest = Long.MIN_VALUE

        source.positions.collect { position ->
            if (position == null) {
                return@collect
            }

            // A position older than the last one queued is left out.
            // With it, the file could not be read back.
            if (position.elapsed < newest) {
                return@collect
            }

            val line = driveLine(position) ?: return@collect

            queue.trySend(line)
            newest = position.elapsed
        }
    }

    // Writes the queued lines until the queue is closed and empty, or
    // until the file cannot be written.
    private suspend fun write(
        file: File,
        queue: ReceiveChannel<String>,
    ) {
        file.bufferedWriter().use { writer ->
            writeLine(writer, DRIVE_HEADER)

            for (line in queue) {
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

            current.copy(running = false, failed = failed)
        }
    }

    /**
     * Starts a new recording in a new file. It does nothing when one
     * is already running. When the file cannot be made, `recording`
     * says that it failed.
     */
    fun start() {
        if (state.value.running) {
            return
        }

        val file = newFile(folder, clock())

        if (file == null) {
            state.value =
                DriveRecording(running = false, file = null, failed = true)
            return
        }

        state.value =
            DriveRecording(running = true, file = file, failed = false)

        val queue = Channel<String>(Channel.UNLIMITED)

        // A source holds only its newest position. When two arrive
        // in one breath, a listener on another thread wakes up too
        // late for the first. So the listener runs right where the
        // position is handed out, and only queues a line. The slow
        // part, the disk, is on another thread.
        val listener =
            scope.launch(Dispatchers.Unconfined) {
                listen(queue)
            }

        scope.launch(writeOn) {
            var failed = false

            try {
                write(file, queue)
            } catch (failure: IOException) {
                // A full disk ends the recording. It must never end
                // the app.
                failed = true
            } finally {
                // This also runs when the scope ends, so the
                // recorder never claims to run when it cannot.
                listener.cancel()
                ended(file, failed)
            }
        }

        listening = listener
        lines = queue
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

        // No new lines, and the writer ends when it has written the
        // ones that are queued.
        listening?.cancel()
        lines?.close()

        listening = null
        lines = null

        state.update { current -> current.copy(running = false) }
    }
}

/**
 * A recorder that keeps its drives in the app's own storage. The scope
 * decides how long a recording can last: when the scope ends, so does
 * the recording, and its file is closed.
 */
fun driveRecorder(
    context: Context,
    source: CarPositionSource,
    scope: CoroutineScope,
): DriveRecorder =
    DriveRecorder(
        source = source,
        folder = driveFolder(context),
        scope = scope,
    )
