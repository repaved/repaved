package app.repaved.launcher.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.DisplayMetrics
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

private const val DAY_STYLE = "map/day.json"

private const val NIGHT_STYLE = "map/night.json"

private const val ICON_FOLDER = "map/icons"

private const val ICON_ENDING = ".png"

private const val LOG_TAG = "RepavedMap"

// Written to Android's log when a script has no font on this device.
// Names in that script lose those letters. It is for whoever reads
// the log, so it is not in the string file.
private const val NO_FONT = "No font on this device for the letters of"

/**
 * Reads one place icon or road shield. The map sizes a picture by its
 * density, so every icon is marked as one pixel for each map unit. The
 * style then scales them, which keeps them the same size as the labels
 * on any screen.
 */
private fun readIcon(
    context: Context,
    file: String,
): Bitmap {
    val icon =
        context.assets.open("$ICON_FOLDER/$file").use { stream ->
            BitmapFactory.decodeStream(stream)
        }

    icon.density = DisplayMetrics.DENSITY_DEFAULT

    return icon
}

/**
 * The map's look, ready to hand to the map: our own style in day or
 * night colors, with the icons that it names, and with only the font
 * files that this device has.
 */
fun mapStyle(
    context: Context,
    night: Boolean,
): Style.Builder {
    val file = if (night) NIGHT_STYLE else DAY_STYLE

    val json =
        context.assets
            .open(file)
            .bufferedReader()
            .use { reader -> reader.readText() }

    val fonts = fitStyleToDevice(json)

    if (fonts.scriptsWithoutFont.isNotEmpty()) {
        Log.w(LOG_TAG, "$NO_FONT ${fonts.scriptsWithoutFont}")
    }

    val style = Style.Builder().fromJson(fonts.style)

    val icons = context.assets.list(ICON_FOLDER).orEmpty()

    for (icon in icons) {
        style.withImage(
            icon.removeSuffix(ICON_ENDING),
            readIcon(context, icon),
        )
    }

    return style
}

/**
 * Gives the map its style once the map is ready, and again each time
 * day turns to night or back.
 */
@Composable
internal fun MapStyleEffect(
    map: MapLibreMap?,
    night: Boolean,
) {
    val context = LocalContext.current

    LaunchedEffect(map, night) {
        map?.setStyle(mapStyle(context, night))
    }
}
