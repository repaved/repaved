package app.repaved.launcher.map

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File

// Where the style lists its font files, by the name that layers use.
private const val FONT_FACES = "font-faces"

private const val FONT_ADDRESS = "url"

// The letters that a font file is used for.
private const val FONT_LETTERS = "unicode-range"

// An address that starts like this is a file on the device itself.
private const val DEVICE_FILE = "file://"

/**
 * The map's fonts on this device: the style with only the font files
 * that are here, and the scripts that are left with no font at all.
 * Each of those is named by the first file the style asked for.
 */
data class MapFonts(
    val style: String,
    val scriptsWithoutFont: List<String>,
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
 * The faces of one name that are on this device. A script left with
 * none of its files is added to the list of scripts without a font.
 */
private fun facesOnDevice(
    faces: JsonArray,
    isOnDevice: (String) -> Boolean,
    scriptsWithoutFont: MutableList<String>,
): JsonArray {
    val kept = JsonArray()
    val firstFile = LinkedHashMap<String, String>()
    val found = HashSet<String>()

    for (face in faces) {
        val file = deviceFile(face)

        if (file == null) {
            kept.add(face)
            continue
        }

        // Files that draw the same letters stand in for each other.
        val letters = face.asJsonObject.get(FONT_LETTERS).toString()

        firstFile.putIfAbsent(letters, file)

        if (!isOnDevice(file)) {
            continue
        }

        found += letters
        kept.add(face)
    }

    for ((letters, file) in firstFile) {
        if (letters !in found) {
            scriptsWithoutFont += file
        }
    }

    return kept
}

/**
 * Takes out of a style each font file that this device does not have.
 *
 * Our own letter files cover the label font, Arabic and Hebrew. For
 * most other scripts the style points at the fonts that Android keeps
 * in /system/fonts, which costs the app no room. Not every device has
 * every one of them, and their names change between Android versions,
 * so the style lists several files for one script. The map engine
 * uses the first one that is left.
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

    val scriptsWithoutFont = mutableListOf<String>()
    val fitted = JsonObject()

    for ((name, list) in faces.entrySet()) {
        if (!list.isJsonArray) {
            fitted.add(name, list)
            continue
        }

        val kept =
            facesOnDevice(list.asJsonArray, isOnDevice, scriptsWithoutFont)

        if (kept.size() > 0) {
            fitted.add(name, kept)
        }
    }

    root.add(FONT_FACES, fitted)

    return MapFonts(root.toString(), scriptsWithoutFont.distinct())
}
