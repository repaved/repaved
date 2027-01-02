package app.repaved.launcher

import androidx.compose.runtime.Composable
import app.repaved.launcher.drive.CarPositionSource
import app.repaved.launcher.map.MapScreen

/**
 * Everything the app shows. For now that is the map alone.
 *
 * A second screen, such as Diagnostics, is added here, along with the
 * way to open it and to come back. The map screen itself stays as it
 * is, so the people who work on the map and on a new screen do not
 * edit the same file.
 */
@Composable
fun Screens(
    source: CarPositionSource,
    driverOnRight: Boolean,
) {
    MapScreen(
        source = source,
        driverOnRight = driverOnRight,
    )
}
