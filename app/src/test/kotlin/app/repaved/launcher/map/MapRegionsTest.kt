package app.repaved.launcher.map

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Unit tests run from the app folder, so this path starts there.
private const val REGIONS = "map/regions.json"

// How finely a box is checked: this many steps along each side.
private const val STEPS = 40

/** A town, and whether its latitude and longitude are in a country. */
private class Town(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

// Towns near each border that the shapes must get right. A town that
// sits on the line itself is left out: the shapes are only good to a
// few kilometers.
private val INSIDE =
    mapOf(
        "us" to
            listOf(
                Town("Naples, Florida", 26.142, -81.795),
                Town("Key West", 24.555, -81.780),
                Town("Seattle", 47.606, -122.332),
                Town("San Diego", 32.716, -117.161),
                Town("Buffalo", 42.886, -78.878),
                Town("Las Cruces", 32.320, -106.760),
                Town("McAllen", 26.203, -98.230),
                Town("Machias, Maine", 44.715, -67.461),
                Town("Anchorage", 61.218, -149.900),
                Town("Juneau", 58.302, -134.420),
                Town("Honolulu", 21.307, -157.858),
            ),
        "gb" to
            listOf(
                Town("London", 51.507, -0.128),
                Town("Dover", 51.128, 1.313),
                Town("Belfast", 54.597, -5.930),
                Town("Enniskillen", 54.344, -7.632),
                Town("Lerwick", 60.155, -1.145),
                Town("Penzance", 50.118, -5.537),
            ),
        "de" to
            listOf(
                Town("Berlin", 52.517, 13.389),
                Town("Aachen", 50.776, 6.084),
                Town("Offenburg", 48.473, 7.944),
                Town("Freiburg", 47.999, 7.842),
                Town("Trier", 49.750, 6.637),
                Town("Passau", 48.567, 13.431),
                Town("Bautzen", 51.181, 14.424),
                Town("Kiel", 54.323, 10.123),
                Town("Bergen on Rügen", 54.418, 13.433),
            ),
        "au" to
            listOf(
                Town("Sydney", -33.869, 151.209),
                Town("Perth", -31.950, 115.860),
                Town("Darwin", -12.463, 130.845),
                Town("Hobart", -42.882, 147.327),
                Town("Cairns", -16.920, 145.770),
            ),
        "jp" to
            listOf(
                Town("Tokyo", 35.681, 139.767),
                Town("Sapporo", 43.062, 141.354),
                Town("Wakkanai", 45.415, 141.673),
                Town("Nemuro", 43.330, 145.583),
                Town("Naha", 26.212, 127.679),
                Town("Izuhara on Tsushima", 34.204, 129.290),
                Town("Yonaguni", 24.467, 123.005),
            ),
    )

private val OUTSIDE =
    mapOf(
        "us" to
            listOf(
                Town("Toronto", 43.653, -79.383),
                Town("Vancouver", 49.283, -123.121),
                Town("Victoria", 48.428, -123.366),
                Town("Montreal", 45.502, -73.567),
                Town("Nassau", 25.047, -77.355),
                Town("Havana", 23.113, -82.366),
                Town("Whitehorse", 60.720, -135.057),
                Town("San Juan, Puerto Rico", 18.466, -66.106),
            ),
        "gb" to
            listOf(
                Town("Dublin", 53.350, -6.260),
                Town("Dundalk", 54.000, -6.405),
                Town("Letterkenny", 54.950, -7.734),
                Town("Sligo", 54.270, -8.470),
                Town("Calais", 50.951, 1.859),
                Town("St. Helier", 49.186, -2.106),
            ),
        "de" to
            listOf(
                Town("Strasbourg", 48.573, 7.752),
                Town("Mulhouse", 47.750, 7.335),
                Town("Haguenau", 48.816, 7.790),
                Town("Metz", 49.119, 6.176),
                Town("Luxembourg", 49.611, 6.130),
                Town("Venlo", 51.370, 6.172),
                Town("Szczecin", 53.428, 14.553),
                Town("Liège", 50.633, 5.567),
            ),
        "au" to
            listOf(
                Town("Port Moresby", -9.478, 147.150),
                Town("Dili", -8.556, 125.560),
                Town("Kupang", -10.178, 123.607),
                Town("Auckland", -36.848, 174.763),
            ),
        "jp" to
            listOf(
                Town("Busan", 35.180, 129.076),
                Town("Yuzhno-Sakhalinsk", 46.959, 142.738),
                Town("Yuzhno-Kurilsk", 44.031, 145.863),
                Town("Taipei", 25.033, 121.565),
                Town("Jeju", 33.500, 126.531),
            ),
    )

private fun regions(): JsonObject =
    JsonParser.parseString(File(REGIONS).readText()).asJsonObject

private fun shape(country: String): JsonObject =
    regions().getAsJsonObject(country).getAsJsonObject("shape")

class MapRegionsTest {
    @Test
    fun `towns near a border are on the right side of it`() {
        for ((country, towns) in INSIDE) {
            for (town in towns) {
                assertTrue(
                    "${town.name} should be in $country",
                    isInShape(town.latitude, town.longitude, shape(country)),
                )
            }
        }

        for ((country, towns) in OUTSIDE) {
            for (town in towns) {
                assertFalse(
                    "${town.name} should not be in $country",
                    isInShape(town.latitude, town.longitude, shape(country)),
                )
            }
        }
    }

    @Test
    fun `every plain box lies wholly inside its country's shape`() {
        for (country in regions().keySet()) {
            val region = regions().getAsJsonObject(country)
            val whole = region.getAsJsonObject("shape")

            for (box in region.getAsJsonArray("core")) {
                val (west, south, east, north) =
                    box.asJsonArray.map { side -> side.asDouble }

                // The style asks the boxes first and stops at a yes, so a
                // box that pokes out would hand a neighbor the wrong sign.
                for (across in 0..STEPS) {
                    for (up in 0..STEPS) {
                        val longitude = west + (east - west) * across / STEPS
                        val latitude = south + (north - south) * up / STEPS

                        assertTrue(
                            "$country box at $latitude, $longitude",
                            isInShape(latitude, longitude, whole),
                        )
                    }
                }
            }
        }
    }
}
