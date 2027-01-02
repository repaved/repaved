package app.repaved.launcher.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import app.repaved.launcher.drive.CarPosition
import kotlinx.coroutines.flow.collectLatest
import org.maplibre.android.maps.MapLibreMap

private const val NANOSECONDS_IN_A_MILLISECOND = 1_000_000L

/**
 * Keeps the camera on the car: tilted, turned the way the car
 * points, with the car at its place on the screen. It waits until
 * the map is ready and has a size.
 *
 * It draws a frame only while something is moving. A new position,
 * a drag or Recenter wakes it. It then runs frame by frame until the
 * car has reached the newest position, and goes back to sleep. A
 * parked car costs nothing.
 */
@Composable
internal fun MapCameraEffect(
    map: MapLibreMap?,
    position: CarPosition?,
    heightPixels: Int,
    driverOnRight: Boolean,
    follow: MapFollow,
) {
    val density = LocalContext.current.resources.displayMetrics.density
    val newest by rememberUpdatedState(position)

    DisposableEffect(map, follow) {
        if (map != null) {
            follow.attach(map)
        }

        onDispose { follow.detach() }
    }

    LaunchedEffect(map, heightPixels, driverOnRight, follow) {
        if (map == null) {
            return@LaunchedEffect
        }

        if (heightPixels == 0) {
            return@LaunchedEffect
        }

        follow.place(mapPadding(heightPixels, density, driverOnRight))

        // Each of these wakes the loop: a new position, and a change
        // from following to not following or back.
        snapshotFlow { newest to follow.following }.collectLatest {
            var more = true

            while (more) {
                more =
                    withFrameNanos { nanoseconds ->
                        follow.frame(
                            position = newest,
                            now = nanoseconds / NANOSECONDS_IN_A_MILLISECOND,
                        )
                    }
            }
        }
    }
}
