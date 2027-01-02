package app.repaved.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.repaved.launcher.drive.FixedSpot
import app.repaved.launcher.drive.gpsSource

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

        // Where the car is. The first source on this list that exists
        // is used. Each kind of source has a line of its own, so two
        // people can each add one without a clash.
        val source =
            listOfNotNull(
                // A replayed drive goes under this line.
                replayFor(this, start),
                start.position?.let { spot -> FixedSpot(spot) },
                // GPS goes under this line. It is always there, and it
                // is last. A unit with no GPS receiver gets a source
                // with no position, so the map shows no car.
                gpsSource(this),
            ).first()

        setContent {
            Screens(
                source = source,
                driverOnRight = start.driverOnRight,
            )
        }
    }
}
