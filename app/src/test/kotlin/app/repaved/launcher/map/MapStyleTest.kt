package app.repaved.launcher.map

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val STYLES = listOf("day.json", "night.json")

// The map engine asks for letters 256 at a time, and there are 256
// such ranges below the number 65,536.
private const val RANGE_SIZE = 256

private const val RANGE_COUNT = 256

private const val ASSETS = "asset://"

private const val DEVICE_FONTS = "file:///system/fonts/"

// A plate's picture is named for its color and the length of the
// number on it, such as "sh-green-3".
private val PLATE_LENGTHS = 2..8

// The names that are placed before any sign from outside the United
// States, and the second round that is placed after them.
private val NAMES_FIRST =
    listOf("street-name", "main-road-name", "main-road-name-first")

private const val NAMES_AGAIN = "main-road-name-again"

// The lab's signs for the United States, which it drew above names.
private val LAB_SIGNS = listOf("shield-county", "shield-us", "shield-i")

private fun texts(rule: JsonElement?): List<String> {
    if (rule == null) {
        return emptyList()
    }

    if (rule.isJsonArray) {
        return rule.asJsonArray.flatMap { part -> texts(part) }
    }

    if (rule.isJsonObject) {
        return emptyList()
    }

    if (!rule.asJsonPrimitive.isString) {
        return emptyList()
    }

    return listOf(rule.asString)
}

private fun layoutTexts(
    style: JsonObject,
    setting: String,
): Set<String> =
    layers(style)
        .flatMap { layer ->
            texts(layer.getAsJsonObject("layout")?.get(setting))
        }.toSet()

private fun fontNames(style: JsonObject): Set<String> =
    layoutTexts(style, "text-font")

// A picture's name is said outright, or is the start of a plate's
// name that the style finishes with a length.
private fun pictureNames(style: JsonObject): Set<String> {
    val names = mutableSetOf<String>()
    val picture = Regex("^(sh|poi)-.+")

    for (text in layoutTexts(style, "icon-image")) {
        if (!picture.matches(text)) {
            continue
        }

        if (!text.endsWith("-")) {
            names += text
            continue
        }

        names += PLATE_LENGTHS.map { length -> "$text$length" }
    }

    return names
}

class MapStyleTest {
    @Test
    fun `both styles are version 8 and have the same layers`() {
        val day = readStyle("day.json")
        val night = readStyle("night.json")

        assertEquals(8, day.get("version").asInt)
        assertEquals(8, night.get("version").asInt)
        assertEquals(
            layers(day).map { it.get("id").asString },
            layers(night).map { it.get("id").asString },
        )
    }

    @Test
    fun `street names are placed before the new road signs`() {
        for (file in STYLES) {
            val ids = layers(readStyle(file)).map { it.get("id").asString }
            val firstName = NAMES_FIRST.minOf { name -> ids.indexOf(name) }
            val signs = ids.filter { id -> id.startsWith("shield-") }
            val newSigns = signs - LAB_SIGNS.toSet()

            // The engine places the layers on top first. A sign that
            // sits below the names can never take a name's room.
            for (sign in newSigns) {
                assertTrue(
                    "$file has $sign above a street name",
                    ids.indexOf(sign) < firstName,
                )
            }

            // The second round of a big road's name comes after the
            // signs, so a sign gets its turn between two names.
            for (sign in newSigns) {
                assertTrue(
                    "$file has $sign below the second round of names",
                    ids.indexOf(NAMES_AGAIN) < ids.indexOf(sign),
                )
            }

            assertTrue(signs.containsAll(LAB_SIGNS))
            assertEquals(2, newSigns.size)
        }
    }

    @Test
    fun `the lab's American signs stay on top, as the lab drew them`() {
        for (file in STYLES) {
            val ids = layers(readStyle(file)).map { it.get("id").asString }

            assertEquals(LAB_SIGNS, ids.takeLast(LAB_SIGNS.size))
        }
    }

    @Test
    fun `every picture a style can name is in the app`() {
        for (file in STYLES) {
            val names = pictureNames(readStyle(file))

            assertTrue("$file names no pictures", names.size > 20)

            for (name in names) {
                val picture = mapFile("icons/$name.png")

                assertTrue("$file names $name", picture.isFile)
            }
        }
    }

    @Test
    fun `every font name has all of its letter files`() {
        for (file in STYLES) {
            val style = readStyle(file)
            val address = style.get("glyphs").asString

            assertEquals(
                "${ASSETS}map/glyphs/{fontstack}/{range}.pbf",
                address,
            )

            for (font in fontNames(style)) {
                for (range in 0 until RANGE_COUNT) {
                    val first = range * RANGE_SIZE
                    val last = first + RANGE_SIZE - 1
                    val letters = mapFile("glyphs/$font/$first-$last.pbf")

                    // A missing file leaves a piece of the map blank.
                    assertTrue("$font lacks $first-$last", letters.isFile)
                }
            }
        }
    }

    @Test
    fun `device fonts are only listed for names that layers use`() {
        for (file in STYLES) {
            val style = readStyle(file)
            val faces = style.getAsJsonObject("font-faces")

            assertEquals(fontNames(style), faces.keySet())

            for (name in faces.keySet()) {
                for (face in faces.getAsJsonArray(name)) {
                    val address = face.asJsonObject.get("url").asString

                    assertTrue(address, address.startsWith(DEVICE_FONTS))
                }
            }
        }
    }

    @Test
    fun `the styles that ship are the ones the app can fit to a device`() {
        for (file in STYLES) {
            val fitted = fitStyleToDevice(mapFile(file).readText()) { false }

            // With no device font at all, every script is reported and
            // the style still stands.
            assertTrue(fitted.scriptsWithoutFont.size > 20)
            assertTrue(fitted.style.contains("\"layers\""))
        }
    }
}
