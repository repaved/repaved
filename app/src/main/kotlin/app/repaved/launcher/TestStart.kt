package app.repaved.launcher

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import app.repaved.launcher.drive.BadDrive
import app.repaved.launcher.drive.CarPosition
import app.repaved.launcher.drive.CarPositionSource
import app.repaved.launcher.drive.DRIVE_FILE_ENDING
import app.repaved.launcher.drive.Drive
import app.repaved.launcher.drive.DriveRead
import app.repaved.launcher.drive.Replay
import app.repaved.launcher.drive.START_POSITION
import app.repaved.launcher.drive.carPositionFrom
import app.repaved.launcher.drive.driveFolder
import app.repaved.launcher.drive.readDrive
import app.repaved.launcher.drive.replaySpeedFrom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream

// Test builds can be started at another spot, from a computer:
//
//     "$SDK/platform-tools/adb" -s emulator-5556 shell am start \
//       -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
//       --es at "52.5170,13.3889" --es turn "90" --es driver "right"
//
// Or with a drive to replay, here at eight times its speed:
//
//     "$SDK/platform-tools/adb" -s emulator-5556 shell am start \
//       -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
//       --es replay "berlin" --es speed "8"
//
// The release build ignores these. Call adb by its full path, as here.
// app/AGENTS.md says why.
private const val EXTRA_SPOT = "at"

private const val EXTRA_HEADING = "turn"

private const val EXTRA_DRIVER_SIDE = "driver"

private const val EXTRA_REPLAY = "replay"

private const val EXTRA_REPLAY_SPEED = "speed"

private const val DRIVER_ON_RIGHT = "right"

private const val LOG_TAG = "Repaved"

// How much of the name that was asked for a log line may repeat.
private const val NAME_IN_LOG = 40

/**
 * What a test build was asked for when it was started.
 *
 * - `position` is null when none was given, or when it could not be
 *   read.
 * - `replay` is the name of a drive to replay, such as "berlin". It is
 *   null when none was asked for.
 * - `replaySpeed` is how many times faster than the drive to replay
 *   it. It is 1 when nothing else was asked for.
 */
data class TestStart(
    val position: CarPosition?,
    val driverOnRight: Boolean,
    val replay: String?,
    val replaySpeed: Double,
)

/**
 * Reads the test settings from the intent that started the app. The
 * release build gets the plain answer whatever the intent holds.
 */
fun testStart(intent: Intent): TestStart {
    if (!BuildConfig.TEST_BUILD) {
        return TestStart(
            position = null,
            driverOnRight = false,
            replay = null,
            replaySpeed = replaySpeedFrom(null),
        )
    }

    val position =
        carPositionFrom(
            spot = intent.getStringExtra(EXTRA_SPOT),
            heading = intent.getStringExtra(EXTRA_HEADING),
        )

    val side = intent.getStringExtra(EXTRA_DRIVER_SIDE)
    val speed = intent.getStringExtra(EXTRA_REPLAY_SPEED)

    return TestStart(
        position = position,
        driverOnRight = side == DRIVER_ON_RIGHT,
        replay = intent.getStringExtra(EXTRA_REPLAY),
        replaySpeed = replaySpeedFrom(speed),
    )
}

// Opens a drive by its name, with or without the ending. A drive that
// was recorded on this unit comes first. After that come the made-up
// drives that every test build carries. It is null when there is no
// drive by that name.
private fun openDrive(
    context: Context,
    name: String,
): InputStream? {
    val fileName = name.removeSuffix(DRIVE_FILE_ENDING) + DRIVE_FILE_ENDING

    // A name is one file, never a path to somewhere else.
    if (fileName.contains(File.separatorChar)) {
        return null
    }

    val recorded = File(driveFolder(context), fileName)

    try {
        if (recorded.isFile) {
            return recorded.inputStream()
        }

        return context.assets.open(fileName)
    } catch (missing: IOException) {
        return null
    }
}

// Reads the drive that was asked for. When there is none, or it is
// bad, the answer says why in plain words.
private fun readDriveNamed(
    context: Context,
    name: String,
): DriveRead {
    val stream =
        openDrive(context, name)
            ?: return BadDrive("There is no drive by that name.")

    val read = readDrive(stream)

    if (read !is Drive) {
        return read
    }

    if (read.positions.isEmpty()) {
        return BadDrive("The drive has no positions.")
    }

    return read
}

// What to play. A good drive is played as it is. When the drive is
// missing or bad, the log says why in plain words, and the "drive"
// is one position: the spot the app would have shown with no replay.
// A typo in a command must not look like a crash.
private fun positionsToPlay(
    read: DriveRead,
    name: String,
    start: TestStart,
): List<CarPosition> =
    when (read) {
        is Drive -> {
            read.positions
        }

        is BadDrive -> {
            val asked = name.take(NAME_IN_LOG)

            Log.w(LOG_TAG, "Cannot replay \"$asked\". ${read.problem}")

            listOf(start.position ?: START_POSITION)
        }
    }

/**
 * The replay that a test build was asked for. It is null when none
 * was asked for.
 *
 * The drive is read off the main thread, because a long one takes a
 * while. So the map gets the replay at once, with no position in it,
 * and the first position follows when the drive has been read. For
 * the made-up drives that is a blink.
 *
 * The replay ends with the activity.
 */
fun replayFor(
    activity: ComponentActivity,
    start: TestStart,
): CarPositionSource? {
    val name = start.replay ?: return null

    val context = activity.applicationContext
    val replay = Replay(start.replaySpeed)

    activity.lifecycleScope.launch {
        val read =
            withContext(Dispatchers.IO) {
                readDriveNamed(context, name)
            }

        replay.run(positionsToPlay(read, name, start))
    }

    return replay
}
