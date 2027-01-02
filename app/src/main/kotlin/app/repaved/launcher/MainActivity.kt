package app.repaved.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.repaved.launcher.drive.CarPosition
import app.repaved.launcher.drive.FixedSpot
import app.repaved.launcher.drive.START_POSITION
import app.repaved.launcher.drive.carPositionFrom
import app.repaved.launcher.map.MapScreen

// Test builds can be started at another spot, from a computer:
//
//     adb shell am start -n app.repaved.launcher.debug/\
//     app.repaved.launcher.MainActivity \
//     --es at "52.52,13.405" --es turn "90" --es driver "right"
//
// The release build ignores these.
private const val EXTRA_SPOT = "at"

private const val EXTRA_HEADING = "turn"

private const val EXTRA_DRIVER_SIDE = "driver"

private const val DRIVER_ON_RIGHT = "right"

/**
 * The one screen of 0.1. It is a plain app for now. It becomes the home
 * screen in 0.3.
 */
class MainActivity : ComponentActivity() {
    private fun testPosition(): CarPosition? {
        if (!BuildConfig.TEST_BUILD) {
            return null
        }

        return carPositionFrom(
            spot = intent.getStringExtra(EXTRA_SPOT),
            heading = intent.getStringExtra(EXTRA_HEADING),
        )
    }

    private fun testDriverOnRight(): Boolean {
        if (!BuildConfig.TEST_BUILD) {
            return false
        }

        return intent.getStringExtra(EXTRA_DRIVER_SIDE) == DRIVER_ON_RIGHT
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The map runs under the system bars, from edge to edge.
        enableEdgeToEdge()

        // Where the car is. GPS and replay take this place later.
        val source = FixedSpot(testPosition() ?: START_POSITION)
        val driverOnRight = testDriverOnRight()

        setContent {
            MapScreen(
                source = source,
                driverOnRight = driverOnRight,
            )
        }
    }
}
