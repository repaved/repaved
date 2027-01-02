package app.repaved.launcher.map

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.repaved.launcher.drive.CarPosition
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * Makes the map view. MapLibre's own logo, credit button and compass
 * are off. We draw the credit ourselves, in our own words and type.
 */
private fun newMapView(context: Context): MapView {
    MapLibre.getInstance(context)

    val density = context.resources.displayMetrics.density

    val options =
        MapLibreMapOptions
            .createFromAttributes(context)
            .pixelRatio(MAP_SCALE * density)
            .attributionEnabled(false)
            .logoEnabled(false)
            .compassEnabled(false)

    val mapView = MapView(context, options)

    // The map takes focus at the first key press, so that arrow keys
    // can move it. Android then lays its stock highlight over any
    // focused view, which put a pale haze over the whole map. The
    // launcher draws its own focus ring, so the stock one is off.
    mapView.defaultFocusHighlightEnabled = false

    return mapView
}

private fun passOn(
    mapView: MapView,
    event: Lifecycle.Event,
) {
    when (event) {
        Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
        Lifecycle.Event.ON_START -> mapView.onStart()
        Lifecycle.Event.ON_RESUME -> mapView.onResume()
        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
        Lifecycle.Event.ON_STOP -> mapView.onStop()
        Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
        Lifecycle.Event.ON_ANY -> Unit
    }
}

/**
 * The map view is an Android view, not a Compose one, so it has to be
 * told when the screen starts, stops and goes away.
 */
@Composable
private fun MapLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, mapView) {
        val observer =
            LifecycleEventObserver { _, event -> passOn(mapView, event) }

        lifecycle.addObserver(observer)

        onDispose { lifecycle.removeObserver(observer) }
    }
}

/**
 * Lets the map drop what it can when Android runs short of memory. The
 * head unit has little to spare.
 */
@Composable
private fun MapMemory(mapView: MapView) {
    val context = LocalContext.current.applicationContext

    DisposableEffect(context, mapView) {
        val callbacks =
            object : ComponentCallbacks2 {
                // Android makes us write the first two. The map has
                // nothing to do in them.
                override fun onConfigurationChanged(config: Configuration) {
                    return
                }

                override fun onTrimMemory(level: Int) {
                    return
                }

                @Suppress("OVERRIDE_DEPRECATION")
                override fun onLowMemory() {
                    mapView.onLowMemory()
                }
            }

        context.registerComponentCallbacks(callbacks)

        onDispose { context.unregisterComponentCallbacks(callbacks) }
    }
}

private fun moveCamera(
    map: MapLibreMap,
    position: CarPosition,
    padding: MapPadding,
) {
    map.cameraPosition =
        CameraPosition
            .Builder()
            .target(LatLng(position.latitude, position.longitude))
            .zoom(MAP_ZOOM)
            .tilt(MAP_TILT)
            .bearing(position.heading)
            .padding(
                padding.left,
                padding.top,
                padding.right,
                padding.bottom,
            ).build()
}

/**
 * The map itself: our style, tilted, turned the way the car points,
 * with the car at its place on the screen.
 */
@Composable
fun MapCanvas(
    position: CarPosition,
    night: Boolean,
    driverOnRight: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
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
        mapView.getMapAsync { ready -> map = ready }
    }

    LaunchedEffect(map, night) {
        map?.setStyle(mapStyle(context, night))
    }

    LaunchedEffect(map, position, height, driverOnRight) {
        val ready = map ?: return@LaunchedEffect

        if (height == 0) {
            return@LaunchedEffect
        }

        moveCamera(
            ready,
            position,
            mapPadding(height, density, driverOnRight),
        )
    }
}
