package app.repaved.launcher.map

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File

// Where the style lists its font files, by the name that layers use.
private const val FONT_FACES = "font-faces"

private const val FONT_ADDRESS = "url"

// An address that starts like this is a file on the device itself.
private const val DEVICE_FILE = "file://"

/**
 * The map's fonts on this device: the style with only the font files
 * that are here, and the files that were taken out of it.
 */
data class MapFonts(
    val style: String,
    val missingFiles: List<String>,
)

private fun isReadableFile(path: String): Boolean = File(path).canRead()

private fun deviceFile(face: JsonElement): String? {
    if (!face.isJsonObject) {
        return null
    }

    val address = face.asJsonObject.get(FONT_ADDRESS)?.asString

    if (address == null) {
        return null
    }

    if (!address.startsWith(DEVICE_FILE)) {
        return null
    }

    return address.removePrefix(DEVICE_FILE)
}

/**
 * Takes out of a style each font file that this device does not have.
 *
 * Our own letter files cover the label font, Arabic and Hebrew. For
 * most other scripts the style points at the fonts that Android keeps
 * in /system/fonts, which costs the app no room. Not every device has
 * every one of them, and their names change between Android versions,
 * so the style lists several for one script. The map engine uses the
 * first one that is left.
 *
 * A file that is not there must go. When the engine is sent to a
 * missing file, it never finishes that piece of the map.
 */
internal fun fitStyleToDevice(
    style: String,
    isOnDevice: (String) -> Boolean = ::isReadableFile,
): MapFonts {
    val root = JsonParser.parseString(style).asJsonObject
    val faces = root.getAsJsonObject(FONT_FACES)

    if (faces == null) {
        return MapFonts(style, emptyList())
    }

    val missing = mutableListOf<String>()
    val fitted = JsonObject()

    for ((name, list) in faces.entrySet()) {
        if (!list.isJsonArray) {
            fitted.add(name, list)
            continue
        }

        val kept = JsonArray()

        for (face in list.asJsonArray) {
            val file = deviceFile(face)

            if (file != null && !isOnDevice(file)) {
                missing += file
                continue
            }

            kept.add(face)
        }

        if (kept.size() > 0) {
            fitted.add(name, kept)
        }
    }

    root.add(FONT_FACES, fitted)

    return MapFonts(root.toString(), missing.distinct())
}
