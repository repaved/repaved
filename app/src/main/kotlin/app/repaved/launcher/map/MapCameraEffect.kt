package app.repaved.launcher.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import app.repaved.launcher.drive.CarPosition
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

private fun moveCamera(
    map: MapLibreMap,
    position: CarPosition,
    padding: MapPadding,
) {
    // With no heading, the map keeps facing the way it already does.
    val heading = position.heading ?: map.cameraPosition.bearing

    map.cameraPosition =
        CameraPosition
            .Builder()
            .target(LatLng(position.latitude, position.longitude))
            .zoom(MAP_ZOOM)
            .tilt(MAP_TILT)
            .bearing(heading)
            .padding(
                padding.left,
                padding.top,
                padding.right,
                padding.bottom,
            ).build()
}

/**
 * Keeps the camera on the car: tilted, turned the way the car points,
 * with the car at its place on the screen. It waits until the map is
 * ready and has a size. While there is no position, it leaves the
 * camera where it is.
 */
@Composable
internal fun MapCameraEffect(
    map: MapLibreMap?,
    position: CarPosition?,
    heightPixels: Int,
    driverOnRight: Boolean,
) {
    val density = LocalContext.current.resources.displayMetrics.density

    LaunchedEffect(map, position, heightPixels, driverOnRight) {
        val ready = map ?: return@LaunchedEffect
        val car = position ?: return@LaunchedEffect

        if (heightPixels == 0) {
            return@LaunchedEffect
        }

        moveCamera(
            ready,
            car,
            mapPadding(heightPixels, density, driverOnRight),
        )
    }
}
