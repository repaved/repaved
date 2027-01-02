package app.repaved.launcher.map

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import java.io.File

// Where the style lists its font files, by the name that layers use.
private const val FONT_FACES = "font-faces"

private const val FONT_ADDRESS = "url"

// The letters that a font file is used for, as ranges like
// "U+0E00-0E7F".
private const val FONT_LETTERS = "unicode-range"

private const val RANGE_START = "U+"

private const val RANGE_MIDDLE = "-"

private const val HEX = 16

// An address that starts like this is a file on the device itself.
private const val DEVICE_FILE = "file://"

// Where the style keeps what a layer writes, and in which font.
private const val LAYERS = "layers"

private const val LAYOUT = "layout"

private const val TEXT = "text-field"

private const val TEXT_FONT = "text-font"

// How many letters of a name are checked for a font. The style's own
// language has no loop, so each place in the name is a rule of its
// own. Few street names are longer than this.
private const val LETTERS_CHECKED = 64

// The name the style gives a text while it checks it.
private const val CHECKED = "shown"

/**
 * The map's fonts on this device: the style with only the font files
 * that are here, and the scripts that are left with no font at all.
 * Each of those is named by the first file the style asked for.
 */
data class MapFonts(
    val style: String,
    val scriptsWithoutFont: List<String>,
)

/** What the device cannot draw: scripts by file, and their letters. */
private class Gaps {
    val scripts = mutableListOf<String>()
    val lettersByFont = mutableMapOf<String, MutableList<IntRange>>()
}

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

private fun letterRanges(letters: JsonElement): List<IntRange> =
    letters.asJsonArray.map { range ->
        val ends = range.asString.removePrefix(RANGE_START).split(RANGE_MIDDLE)

        ends.first().toInt(HEX)..ends.last().toInt(HEX)
    }

/**
 * The faces of one font name that are on this device. A script left
 * with none of its files is noted, with the letters it would draw.
 */
private fun facesOnDevice(
    name: String,
    faces: JsonArray,
    isOnDevice: (String) -> Boolean,
    gaps: Gaps,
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
        if (letters in found) {
            continue
        }

        gaps.scripts += file
        gaps.lettersByFont
            .getOrPut(name) { mutableListOf() }
            .addAll(letterRanges(JsonParser.parseString(letters)))
    }

    return kept
}

// ---- Hiding a name that cannot be drawn whole ---------------------------

/** One rule in the style's own language, such as ["get", "name"]. */
private fun rule(vararg parts: Any): JsonArray {
    val written = JsonArray()

    for (part in parts) {
        when (part) {
            is JsonElement -> written.add(part)
            is Number -> written.add(JsonPrimitive(part))
            else -> written.add(JsonPrimitive(part.toString()))
        }
    }

    return written
}

private fun letter(code: Int): String = String(Character.toChars(code))

/**
 * Whether the checked text has a letter in one of these ranges. Text
 * sorts by its letters, so a letter is in a range when it sorts
 * between the two ends. Past the end of the text there is nothing,
 * which sorts before every letter.
 */
private fun hasLetterIn(ranges: List<IntRange>): JsonArray {
    val anywhere = rule("any")

    for (place in 0 until LETTERS_CHECKED) {
        val one = rule("slice", rule("var", CHECKED), place, place + 1)

        for (range in ranges) {
            val isAfterStart = rule(">=", one, letter(range.first))
            val isBeforeEnd = rule("<=", one, letter(range.last))

            anywhere.add(rule("all", isAfterStart, isBeforeEnd))
        }
    }

    return anywhere
}

/** The same text, or nothing when it has a letter with no font. */
private fun wholeOrNothing(
    text: JsonElement,
    ranges: List<IntRange>,
): JsonArray {
    val shown = rule("var", CHECKED)
    val choice = rule("case", hasLetterIn(ranges), "", shown)

    return rule("let", CHECKED, rule("to-string", text), choice)
}

/**
 * Makes each layer write nothing in place of a name that this device
 * could only draw in part.
 *
 * The map engine drops a letter it has no font for and draws the
 * rest. A Thai street name with a house number in it would be left
 * as "8/1", which reads as a road number. A name that cannot be drawn
 * whole is not drawn.
 */
private fun hideNamesWithoutFont(
    style: JsonObject,
    lettersByFont: Map<String, List<IntRange>>,
) {
    for (layer in style.getAsJsonArray(LAYERS)) {
        val layout = layer.asJsonObject.getAsJsonObject(LAYOUT)
        val text = layout?.get(TEXT)
        val fonts = layout?.get(TEXT_FONT)

        if (text == null || fonts == null || !fonts.isJsonArray) {
            continue
        }

        val ranges =
            fonts.asJsonArray
                .filter { font -> font.isJsonPrimitive }
                .flatMap { font -> lettersByFont[font.asString].orEmpty() }

        if (ranges.isEmpty()) {
            continue
        }

        layout.add(TEXT, wholeOrNothing(text, ranges))
    }
}

// ---- The whole fit ------------------------------------------------------

/**
 * Fits a style to the fonts on this device.
 *
 * Our own letter files cover the label font, Arabic and Hebrew. For
 * most other scripts the style points at the fonts that Android keeps
 * in /system/fonts, which costs the app no room. Not every device has
 * every one of them, and their names change between Android versions,
 * so the style lists several files for one script. The map engine
 * uses the first one that is left.
 *
 * A file that is not there must go. When the engine is sent to a
 * missing file, it never finishes that piece of the map. And when a
 * script is left with no file at all, names with its letters are not
 * drawn, because the engine would draw only what is left of them.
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

    val gaps = Gaps()
    val fitted = JsonObject()

    for ((name, list) in faces.entrySet()) {
        if (!list.isJsonArray) {
            fitted.add(name, list)
            continue
        }

        val kept = facesOnDevice(name, list.asJsonArray, isOnDevice, gaps)

        if (kept.size() > 0) {
            fitted.add(name, kept)
        }
    }

    root.add(FONT_FACES, fitted)
    hideNamesWithoutFont(root, gaps.lettersByFont)

    return MapFonts(root.toString(), gaps.scripts.distinct())
}
