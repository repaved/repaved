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

// Towns that the shapes must get right. A border is nudged out a
// little, so a town that sits on the line itself is in, and so is the
// town across the bridge from it. Two borders are nudged in: Germany's
// with France and Luxembourg, which write motorway numbers the way
// Germany does, and the United Kingdom's with Ireland, so that no
// Irish road gets the United Kingdom's signs. There a town on the
// line, such as Kehl or Strabane, is out.
private val INSIDE =
    mapOf(
        "us" to
            listOf(
                Town("Naples, Florida", 26.142, -81.795),
                Town("Key West", 24.555, -81.780),
                Town("Seattle", 47.606, -122.332),
                Town("Buffalo", 42.886, -78.878),
                Town("Anchorage", 61.218, -149.900),
                Town("Juneau", 58.302, -134.420),
                Town("Honolulu", 21.307, -157.858),
                // On the line with Mexico.
                Town("San Ysidro", 32.552, -117.043),
                Town("Calexico", 32.679, -115.499),
                Town("Nogales, Arizona", 31.340, -110.934),
                Town("Douglas", 31.345, -109.545),
                Town("El Paso", 31.759, -106.487),
                Town("Del Rio", 29.363, -100.897),
                Town("Eagle Pass", 28.709, -100.499),
                Town("Laredo", 27.506, -99.507),
                Town("Brownsville", 25.930, -97.484),
                // On the line with Canada.
                Town("Blaine", 48.994, -122.747),
                Town("Point Roberts", 48.985, -123.070),
                Town("Sweetgrass", 48.998, -111.960),
                Town("Pembina", 48.966, -97.244),
                Town("International Falls", 48.601, -93.411),
                Town("Sault Ste. Marie, Michigan", 46.495, -84.345),
                Town("Port Huron", 42.971, -82.425),
                Town("Detroit", 42.331, -83.046),
                Town("Niagara Falls, New York", 43.094, -79.057),
                Town("Ogdensburg", 44.694, -75.486),
                Town("Derby Line", 45.005, -72.099),
                Town("Madawaska", 47.355, -68.322),
                Town("Houlton", 46.126, -67.840),
                Town("Calais, Maine", 45.189, -67.279),
                Town("Eastport", 44.906, -66.990),
                Town("Hyder", 55.917, -130.024),
                Town("Skagway", 59.458, -135.314),
            ),
        "uk" to
            listOf(
                Town("London", 51.507, -0.128),
                Town("Dover", 51.128, 1.313),
                Town("Belfast", 54.597, -5.930),
                Town("Lerwick", 60.155, -1.145),
                Town("Penzance", 50.118, -5.537),
                // A few kilometers in from Ireland.
                Town("Derry", 54.996, -7.309),
                Town("Omagh", 54.598, -7.309),
                Town("Enniskillen", 54.344, -7.632),
                Town("Armagh", 54.350, -6.655),
                Town("Newry", 54.175, -6.339),
            ),
        "ie" to
            listOf(
                Town("Dublin", 53.350, -6.260),
                Town("Cork", 51.898, -8.476),
                Town("Galway", 53.271, -9.049),
                Town("Letterkenny", 54.950, -7.734),
                Town("Wexford", 52.336, -6.463),
                // The whole island is one shape for street words.
                Town("Belfast", 54.597, -5.930),
            ),
        "nz" to
            listOf(
                Town("Auckland", -36.848, 174.763),
                Town("Wellington", -41.287, 174.776),
                Town("Christchurch", -43.532, 172.636),
                Town("Invercargill", -46.413, 168.354),
                Town("Waitangi on the Chatham Islands", -43.950, -176.560),
            ),
        "de" to
            listOf(
                Town("Berlin", 52.517, 13.389),
                Town("Kiel", 54.323, 10.123),
                Town("Bergen on Rügen", 54.418, 13.433),
                // On the line with its other neighbors.
                Town("Flensburg", 54.793, 9.447),
                Town("Emden", 53.367, 7.206),
                Town("Gronau", 52.210, 7.020),
                Town("Kleve", 51.790, 6.140),
                Town("Herzogenrath", 50.870, 6.090),
                Town("Aachen", 50.776, 6.084),
                Town("Konstanz", 47.678, 9.173),
                Town("Lindau", 47.550, 9.690),
                Town("Garmisch-Partenkirchen", 47.492, 11.096),
                Town("Bad Reichenhall", 47.720, 12.880),
                Town("Passau", 48.567, 13.431),
                Town("Furth im Wald", 49.310, 12.840),
                Town("Zittau", 50.897, 14.807),
                Town("Görlitz", 51.153, 14.987),
                Town("Frankfurt (Oder)", 52.347, 14.551),
                // A few kilometers in from France and Luxembourg.
                Town("Trier", 49.750, 6.637),
                Town("Saarbrücken", 49.234, 6.997),
                Town("Zweibrücken", 49.247, 7.369),
                Town("Pirmasens", 49.200, 7.600),
                Town("Karlsruhe", 49.009, 8.404),
                Town("Rastatt", 48.858, 8.203),
                Town("Offenburg", 48.473, 7.944),
                Town("Freiburg", 47.999, 7.842),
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
                Town("London, Ontario", 42.984, -81.246),
                Town("Vancouver", 49.283, -123.121),
                Town("Victoria", 48.428, -123.366),
                Town("Winnipeg", 49.895, -97.138),
                Town("Montreal", 45.502, -73.567),
                Town("Fredericton", 45.964, -66.643),
                Town("Whitehorse", 60.720, -135.057),
                Town("Ensenada", 31.866, -116.596),
                Town("Hermosillo", 29.073, -110.956),
                Town("Chihuahua", 28.633, -106.069),
                Town("Monterrey", 25.686, -100.316),
                Town("Nassau", 25.047, -77.355),
                Town("Havana", 23.113, -82.366),
                Town("San Juan, Puerto Rico", 18.466, -66.106),
            ),
        "uk" to
            listOf(
                Town("Dublin", 53.350, -6.260),
                Town("Drogheda", 53.718, -6.348),
                Town("Dundalk", 54.000, -6.405),
                // Ireland, right up to the line.
                Town("Dundalk's north edge", 54.030, -6.400),
                Town("Blacklion", 54.291, -7.877),
                Town("Pettigo", 54.550, -7.830),
                Town("Lifford", 54.832, -7.483),
                Town("Bridgend", 55.040, -7.380),
                Town("Muff", 55.068, -7.269),
                Town("Monaghan", 54.249, -6.968),
                Town("Cavan", 53.990, -7.360),
                Town("Sligo", 54.270, -8.470),
                Town("Donegal", 54.654, -8.110),
                Town("Letterkenny", 54.950, -7.734),
                Town("Calais", 50.951, 1.859),
                Town("St. Helier", 49.186, -2.106),
            ),
        "ie" to
            listOf(
                Town("Holyhead", 53.309, -4.633),
                Town("Fishguard", 51.994, -4.976),
                Town("Douglas, Isle of Man", 54.150, -4.482),
                Town("Stranraer", 54.903, -5.027),
                Town("Campbeltown", 55.425, -5.605),
                Town("Port Ellen", 55.628, -6.190),
            ),
        "nz" to
            listOf(
                Town("Sydney", -33.869, 151.209),
                Town("Hobart", -42.882, 147.327),
                Town("Nouméa", -22.275, 166.458),
                Town("Suva", -18.142, 178.442),
            ),
        "de" to
            listOf(
                // France and Luxembourg, right up to the line.
                Town("Saint-Louis", 47.590, 7.562),
                Town("Mulhouse", 47.750, 7.335),
                Town("Strasbourg", 48.573, 7.752),
                Town("Haguenau", 48.816, 7.790),
                Town("Lauterbourg", 48.975, 8.178),
                Town("Wissembourg", 49.037, 7.945),
                Town("Sarreguemines", 49.110, 7.068),
                Town("Forbach", 49.188, 6.900),
                Town("Metz", 49.119, 6.176),
                Town("Schengen", 49.470, 6.366),
                Town("Remich", 49.545, 6.367),
                Town("Grevenmacher", 49.680, 6.440),
                Town("Wasserbillig", 49.715, 6.500),
                Town("Luxembourg", 49.611, 6.130),
                // Its other neighbors, well past the line.
                Town("Liège", 50.633, 5.567),
                Town("Eindhoven", 51.440, 5.470),
                Town("Szczecin", 53.428, 14.553),
                Town("Poznań", 52.410, 16.930),
                Town("Prague", 50.080, 14.440),
                Town("Innsbruck", 47.270, 11.390),
                Town("Zurich", 47.377, 8.542),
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
