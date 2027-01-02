package app.repaved.launcher.map

import android.content.Context
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * Makes the map view. MapLibre's own logo, credit button and compass
 * are off. We draw the credit ourselves, in our own words and type.
 */
internal fun newMapView(context: Context): MapView {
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
