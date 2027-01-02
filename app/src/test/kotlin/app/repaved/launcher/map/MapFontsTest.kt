package app.repaved.launcher.map

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val THAI = "/system/fonts/NotoSansThai-Regular.ttf"

private const val OLD_ROBOTO = "/system/fonts/Roboto-Medium.ttf"

private const val NEW_ROBOTO = "/system/fonts/Roboto-Regular.ttf"

// A small style with the parts that matter here: one number that
// must come back as it was written, and three device fonts.
private val STYLE =
    """
    {
      "version": 8,
      "layers": [{"id": "a", "layout": {"text-size": 21.849999999999998}}],
      "font-faces": {
        "dinish-500": [
          {"url": "file://$OLD_ROBOTO", "unicode-range": ["U+0370-03FF"]},
          {"url": "file://$NEW_ROBOTO", "unicode-range": ["U+0370-03FF"]},
          {"url": "file://$THAI", "unicode-range": ["U+0E00-0E7F"]}
        ],
        "dinish-700": [
          {"url": "file://$OLD_ROBOTO", "unicode-range": ["U+0370-03FF"]}
        ]
      }
    }
    """.trimIndent()

private fun addresses(
    style: String,
    name: String,
): List<String> {
    val faces =
        JsonParser
            .parseString(style)
            .asJsonObject
            .getAsJsonObject("font-faces")
            .getAsJsonArray(name)

    return faces.map { face -> face.asJsonObject.get("url").asString }
}

class MapFontsTest {
    @Test
    fun `a device with every font keeps the whole list`() {
        val fitted = fitStyleToDevice(STYLE) { true }

        assertEquals(emptyList<String>(), fitted.scriptsWithoutFont)
        assertEquals(3, addresses(fitted.style, "dinish-500").size)
        assertEquals(1, addresses(fitted.style, "dinish-700").size)
    }

    @Test
    fun `a font that is not on the device is taken out`() {
        val fitted = fitStyleToDevice(STYLE) { file -> file != THAI }

        assertEquals(listOf(THAI), fitted.scriptsWithoutFont)
        assertEquals(
            listOf("file://$OLD_ROBOTO", "file://$NEW_ROBOTO"),
            addresses(fitted.style, "dinish-500"),
        )
    }

    @Test
    fun `a newer Android keeps the font under its newer name`() {
        val fitted = fitStyleToDevice(STYLE) { file -> file != OLD_ROBOTO }

        assertEquals(
            listOf("file://$NEW_ROBOTO", "file://$THAI"),
            addresses(fitted.style, "dinish-500"),
        )
    }

    @Test
    fun `a script is without a font only when every name for it fails`() {
        val newer = fitStyleToDevice(STYLE) { file -> file == NEW_ROBOTO }

        // The 500 weight still has Roboto under its newer name. Thai
        // has nothing, and the 700 weight knew only the older name.
        assertEquals(listOf(THAI, OLD_ROBOTO), newer.scriptsWithoutFont)
    }

    @Test
    fun `a name with no font left is dropped, not left empty`() {
        val fitted = fitStyleToDevice(STYLE) { file -> file != OLD_ROBOTO }

        val faces =
            JsonParser
                .parseString(fitted.style)
                .asJsonObject
                .getAsJsonObject("font-faces")

        assertFalse(faces.has("dinish-700"))
        assertTrue(faces.has("dinish-500"))
    }

    @Test
    fun `a script with no font is named once, by its first file`() {
        val fitted = fitStyleToDevice(STYLE) { false }

        assertEquals(listOf(OLD_ROBOTO, THAI), fitted.scriptsWithoutFont)
    }

    @Test
    fun `numbers come back exactly as they were written`() {
        val fitted = fitStyleToDevice(STYLE) { false }

        assertTrue(fitted.style.contains("21.849999999999998"))
    }

    @Test
    fun `a name the device cannot draw whole is not drawn`() {
        val noThai = { file: String -> !file.contains("Thai") }
        val fitted = fitStyleToDevice(mapFile("day.json").readText(), noThai)
        val style = JsonParser.parseString(fitted.style).asJsonObject

        val drawn = { name: String ->
            // Bangkok, where no street word is shortened.
            val road = MapRoad(mapOf("name" to name), 13.7563, 100.5018)

            layout(layer(style, "street-name"), "text-field", road)
        }

        // What the engine would have left of these is "8/1" and "3",
        // which read as road numbers.
        assertEquals("", drawn("ซอย 8/1"))
        assertEquals("", drawn("ถนนพระราม 3"))
        assertEquals("", drawn("Soi สุขุมวิท"))

        // Names in scripts that still have a font are untouched.
        assertEquals("Sukhumvit Road", drawn("Sukhumvit Road"))
        assertEquals("Phố Lê Lai", drawn("Phố Lê Lai"))
        assertEquals("Οδός Αθηνάς", drawn("Οδός Αθηνάς"))
    }

    @Test
    fun `place names are hidden the same way as street names`() {
        val noThai = { file: String -> !file.contains("Thai") }
        val fitted = fitStyleToDevice(mapFile("day.json").readText(), noThai)
        val style = JsonParser.parseString(fitted.style).asJsonObject
        val place = MapRoad(mapOf("name" to "ร้าน 24"), 13.7563, 100.5018)

        assertEquals("", layout(layer(style, "poi-food"), "text-field", place))
    }

    @Test
    fun `a device with every font has its names left as they are`() {
        val text = mapFile("day.json").readText()
        val before = JsonParser.parseString(text).asJsonObject
        val after =
            JsonParser
                .parseString(fitStyleToDevice(text) { true }.style)
                .asJsonObject

        assertEquals(before.get("layers"), after.get("layers"))
    }

    @Test
    fun `a style with no font list comes back untouched`() {
        val plain = """{"version": 8, "layers": []}"""

        assertEquals(plain, fitStyleToDevice(plain) { false }.style)
    }
}
