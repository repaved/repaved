package app.repaved.launcher.map

import android.content.Context
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

// Android's name for the font it uses by default. On every device it
// falls back, letter by letter, to whatever font has the letter.
private const val DEVICE_FONT = "sans-serif"

/**
 * Makes the map view. MapLibre's own logo, credit button and compass
 * are off. We draw the credit ourselves, in our own words and type.
 *
 * Chinese, Japanese and Korean letters come from the device's own
 * font. There are tens of thousands of them, far too many to ship,
 * and MapLibre can draw these scripts from the device by itself. It
 * does so by default. It is set here so that a later change to the
 * options cannot lose it without anyone noticing.
 */
internal fun newMapView(context: Context): MapView {
    MapLibre.getInstance(context)

    val density = context.resources.displayMetrics.density

    val options =
        MapLibreMapOptions
            .createFromAttributes(context)
            .pixelRatio(MAP_SCALE * density)
            .localIdeographFontFamilyEnabled(true)
            .localIdeographFontFamily(DEVICE_FONT)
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
