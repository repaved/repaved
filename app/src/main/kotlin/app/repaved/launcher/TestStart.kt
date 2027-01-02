package app.repaved.launcher

import android.content.Intent
import app.repaved.launcher.drive.CarPosition
import app.repaved.launcher.drive.carPositionFrom

// Test builds can be started at another spot, from a computer:
//
//     adb -s emulator-5556 shell am start \
//       -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
//       --es at "52.5170,13.3889" --es turn "90" --es driver "right"
//
// The release build ignores these.
private const val EXTRA_SPOT = "at"

private const val EXTRA_HEADING = "turn"

private const val EXTRA_DRIVER_SIDE = "driver"

private const val DRIVER_ON_RIGHT = "right"

/**
 * What a test build was asked for when it was started. The position
 * is null when none was given, or when it could not be read.
 */
data class TestStart(
    val position: CarPosition?,
    val driverOnRight: Boolean,
)

/**
 * Reads the test settings from the intent that started the app. The
 * release build gets the plain answer whatever the intent holds.
 */
fun testStart(intent: Intent): TestStart {
    if (!BuildConfig.TEST_BUILD) {
        return TestStart(position = null, driverOnRight = false)
    }

    val position =
        carPositionFrom(
            spot = intent.getStringExtra(EXTRA_SPOT),
            heading = intent.getStringExtra(EXTRA_HEADING),
        )

    val side = intent.getStringExtra(EXTRA_DRIVER_SIDE)

    return TestStart(
        position = position,
        driverOnRight = side == DRIVER_ON_RIGHT,
    )
}
