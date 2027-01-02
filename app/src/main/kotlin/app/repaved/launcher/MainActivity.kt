package app.repaved.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.repaved.launcher.drive.FixedSpot
import app.repaved.launcher.drive.START_POSITION
import app.repaved.launcher.map.MapScreen

/**
 * The one screen of 0.1. It is a plain app for now. It becomes the home
 * screen in 0.3.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The map runs under the system bars, from edge to edge.
        enableEdgeToEdge()

        val start = testStart(intent)

        // Where the car is. GPS and replay take this place later.
        val source = FixedSpot(start.position ?: START_POSITION)

        setContent {
            MapScreen(
                source = source,
                driverOnRight = start.driverOnRight,
            )
        }
    }
}
