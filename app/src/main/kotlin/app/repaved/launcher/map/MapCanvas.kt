package app.repaved.launcher.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import app.repaved.launcher.drive.CarPosition
import org.maplibre.android.maps.MapLibreMap

/**
 * The map itself: our style, tilted, turned the way the car points,
 * with the car at its place on the screen. `follow` holds whether
 * the map still follows the car, and a drag changes it.
 *
 * This file only puts the parts together. Each part has a file of its
 * own, so that people who work on different parts do not meet here.
 * To add a part, add its one line below.
 */
@Composable
fun MapCanvas(
    position: CarPosition?,
    night: Boolean,
    driverOnRight: Boolean,
    follow: MapFollow,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = remember { newMapView(context) }

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var height by remember { mutableIntStateOf(0) }

    MapLifecycle(mapView)
    MapMemory(mapView)

    AndroidView(
        factory = { mapView },
        modifier = modifier.onSizeChanged { size -> height = size.height },
    )

    LaunchedEffect(mapView) {
        mapView.getMapAsync { ready ->
            leaveKeysToTheLauncher(mapView)
            map = ready
        }
    }

    MapStyleEffect(map, night)
    MapCameraEffect(map, position, height, driverOnRight, follow)
}
