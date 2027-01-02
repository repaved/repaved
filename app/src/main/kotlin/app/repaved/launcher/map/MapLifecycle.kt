package app.repaved.launcher.map

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.maps.MapView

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
internal fun MapLifecycle(mapView: MapView) {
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
internal fun MapMemory(mapView: MapView) {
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
