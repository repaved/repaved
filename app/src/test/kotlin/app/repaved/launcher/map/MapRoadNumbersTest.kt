package app.repaved.launcher.map

import org.junit.Assert.assertEquals
import org.junit.Test

private const val WHITE = "#ffffff"

private const val BLACK = "#111111"

private const val YELLOW = "#ffd200"

// The yellow that the lab gave the number on a county road's sign.
private const val COUNTY_YELLOW = "#ffd84a"

// Public city centers, as latitude and longitude.
private val DENVER = 39.7392 to -104.9903

private val MORRISTOWN = 40.7968 to -74.4815

private val TORONTO = 43.6532 to -79.3832

private val MEXICO_CITY = 19.4326 to -99.1332

private val MUNICH = 48.1372 to 11.5755

private val HONG_KONG = 22.2800 to 114.1588

private val BERLIN = 52.5170 to 13.3889

private val PARIS = 48.8566 to 2.3522

private val LUXEMBOURG = 49.6116 to 6.1319

private val LONDON = 51.5074 to -0.1278

private val DUBLIN = 53.3498 to -6.2603

private val SYDNEY = -33.8688 to 151.2093

private val MELBOURNE = -37.8136 to 144.9631

private val TOKYO = 35.6812 to 139.7671

private val SAPPORO = 43.0618 to 141.3545

private val SEOUL = 37.5665 to 126.9780

private val SEBRING = 27.4956 to -81.4409

private val STUTTGART = 48.7758 to 9.1829

/** A road number as it is drawn: which picture, what text, what color. */
private data class Sign(
    val picture: String,
    val text: String,
    val color: String,
)

private fun road(
    number: String,
    kind: String,
    spot: Pair<Double, Double>,
    network: String = "road",
    name: String? = null,
): MapRoad {
    val details =
        mutableMapOf<String, Any>(
            "ref" to number,
            "ref_length" to number.length,
            "class" to kind,
            "network" to network,
        )

    if (name != null) {
        details["name"] = name
    }

    return MapRoad(details, spot.first, spot.second)
}

private fun layersThatDraw(
    start: String,
    road: MapRoad,
): List<String> =
    layers(readStyle("day.json"))
        .filter { layer -> layer.get("id").asString.startsWith(start) }
        .filter { layer -> draws(layer, road) }
        .map { layer -> layer.get("id").asString }

private fun signsIn(
    file: String,
    road: MapRoad,
): List<Sign> {
    val shields =
        layers(readStyle(file)).filter { layer ->
            layer.get("id").asString.startsWith("shield-")
        }

    return shields
        .filter { layer -> draws(layer, road) }
        .map { layer ->
            Sign(
                picture = layout(layer, "icon-image", road) as String,
                text = layout(layer, "text-field", road) as String,
                color = paint(layer, "text-color", road) as String,
            )
        }
}

// Every road gets one sign at most, and the same one day and night.
private fun sign(road: MapRoad): Sign? {
    val day = signsIn("day.json", road)
    val night = signsIn("night.json", road)

    assertEquals(day, night)
    assertEquals("More than one sign for one road", day.distinct(), day)

    if (day.size > 1) {
        throw AssertionError("More than one sign: $day")
    }

    return day.firstOrNull()
}

class MapRoadNumbersTest {
    @Test
    fun `the United States keeps its three signs`() {
        assertEquals(
            Sign("sh-us", "6", BLACK),
            sign(road("6", "primary", DENVER, "us-highway")),
        )
        assertEquals(
            Sign("sh-i", "25", WHITE),
            sign(road("25", "motorway", DENVER, "us-interstate")),
        )
        assertEquals(
            Sign("sh-cr", "510", COUNTY_YELLOW),
            sign(road("CR 510", "secondary", MORRISTOWN)),
        )
    }

    @Test
    fun `an American sign goes on any kind of road, as the lab had it`() {
        // The tiles class many county roads as small ones.
        assertEquals(
            Sign("sh-cr", "634", COUNTY_YELLOW),
            sign(road("CR 634", "tertiary", SEBRING)),
        )
        assertEquals(
            Sign("sh-cr", "663", COUNTY_YELLOW),
            sign(road("CR 663", "tertiary", MORRISTOWN)),
        )
        assertEquals(
            Sign("sh-cr", "668", COUNTY_YELLOW),
            sign(road("CR 668", "minor", MORRISTOWN)),
        )
        assertEquals(
            Sign("sh-us", "27", BLACK),
            sign(road("27", "tertiary", SEBRING, "us-highway")),
        )
        assertEquals(
            Sign("sh-i", "25", WHITE),
            sign(road("25", "motorway_construction", DENVER, "us-interstate")),
        )
    }

    @Test
    fun `a state road in the United States gets the plain plate`() {
        assertEquals(
            Sign("sh-plain-2", "2", BLACK),
            sign(road("2", "secondary", DENVER, "us-state")),
        )
    }

    @Test
    fun `a county road outside the United States is not given its sign`() {
        assertEquals(
            Sign("sh-plain-5", "CR 17", BLACK),
            sign(road("CR 17", "secondary", TORONTO)),
        )
    }

    @Test
    fun `Germany draws the Autobahn in blue and federal roads in yellow`() {
        assertEquals(
            Sign("sh-de-a", "100", WHITE),
            sign(road("A 100", "motorway", BERLIN)),
        )
        assertEquals(
            Sign("sh-yellow-3", "96a", BLACK),
            sign(road("B 96a", "primary", BERLIN)),
        )
        assertEquals(
            Sign("sh-plain-6", "L 1004", BLACK),
            sign(road("L 1004", "secondary", BERLIN)),
        )
    }

    @Test
    fun `a road with several numbers shows the first`() {
        assertEquals(
            Sign("sh-yellow-2", "2", BLACK),
            sign(road("B 2;B 5", "primary", BERLIN)),
        )
        assertEquals(
            Sign("sh-jp-n", "1", WHITE),
            sign(road("1;20", "trunk", TOKYO)),
        )
    }

    @Test
    fun `France and Luxembourg write like Germany but keep the plain plate`() {
        assertEquals(
            Sign("sh-plain-4", "A 13", BLACK),
            sign(road("A 13", "motorway", PARIS)),
        )
        assertEquals(
            Sign("sh-plain-3", "A 1", BLACK),
            sign(road("A 1", "motorway", LUXEMBOURG)),
        )
    }

    @Test
    fun `the United Kingdom colors a sign by the kind of road`() {
        assertEquals(
            Sign("sh-blue-3", "M25", WHITE),
            sign(road("M25", "motorway", LONDON, "gb-motorway")),
        )
        assertEquals(
            Sign("sh-blue-5", "A1(M)", WHITE),
            sign(road("A1(M)", "motorway", LONDON, "gb-motorway")),
        )
        assertEquals(
            Sign("sh-green-3", "A40", YELLOW),
            sign(road("A40", "trunk", LONDON, "gb-trunk")),
        )
        assertEquals(
            Sign("sh-plain-4", "B450", BLACK),
            sign(road("B450", "secondary", LONDON, "gb-primary")),
        )
    }

    @Test
    fun `a British sign does not depend on what the tiles call the network`() {
        assertEquals(
            Sign("sh-green-3", "A12", YELLOW),
            sign(road("A12", "trunk", LONDON)),
        )
    }

    @Test
    fun `Ireland is not the United Kingdom`() {
        assertEquals(
            Sign("sh-plain-3", "M50", BLACK),
            sign(road("M50", "motorway", DUBLIN)),
        )
    }

    @Test
    fun `Australia draws lettered routes in green and gold`() {
        assertEquals(
            Sign("sh-green-2", "M1", YELLOW),
            sign(road("M1", "motorway", SYDNEY)),
        )
        assertEquals(
            Sign("sh-green-3", "A38", YELLOW),
            sign(road("A38", "trunk", SYDNEY)),
        )
        assertEquals(
            Sign("sh-plain-2", "32", BLACK),
            sign(road("32", "primary", MELBOURNE)),
        )
    }

    @Test
    fun `Japan draws national and prefectural routes in their shapes`() {
        assertEquals(
            Sign("sh-jp-n", "246", WHITE),
            sign(road("246", "trunk", TOKYO)),
        )
        assertEquals(
            Sign("sh-jp-p", "318", WHITE),
            sign(road("318", "primary", TOKYO)),
        )
        assertEquals(
            Sign("sh-jp-p", "10", WHITE),
            sign(road("10", "secondary", TOKYO)),
        )
    }

    @Test
    fun `Japan draws expressways in green`() {
        assertEquals(
            Sign("sh-green-3", "E20", WHITE),
            sign(road("E20", "motorway", TOKYO)),
        )
        assertEquals(
            Sign("sh-green-2", "C1", WHITE),
            sign(road("C1", "motorway", TOKYO)),
        )
        assertEquals(
            Sign("sh-green-2", "1", WHITE),
            sign(road("1", "motorway", TOKYO)),
        )
        assertEquals(
            Sign("sh-green-3", "E68", WHITE),
            sign(road("E68", "trunk", TOKYO)),
        )
    }

    @Test
    fun `a number too long for Japan's shapes gets the plain plate`() {
        assertEquals(
            Sign("sh-plain-4", "1176", BLACK),
            sign(road("1176", "secondary", SAPPORO)),
        )
    }

    @Test
    fun `everywhere else gets the plain plate`() {
        assertEquals(
            Sign("sh-plain-2", "1", BLACK),
            sign(road("1", "trunk", SEOUL)),
        )
        assertEquals(
            Sign("sh-plain-3", "A86", BLACK),
            sign(road("A86", "motorway", PARIS)),
        )
    }

    @Test
    fun `a number of seven or eight letters still gets a plate`() {
        assertEquals(
            Sign("sh-plain-7", "St 2080", BLACK),
            sign(road("St 2080", "secondary", MUNICH)),
        )
        assertEquals(
            Sign("sh-plain-7", "MEX 85D", BLACK),
            sign(road("MEX 85D", "motorway", MEXICO_CITY)),
        )
        assertEquals(
            Sign("sh-blue-7", "A308(M)", WHITE),
            sign(road("A308(M)", "motorway", LONDON)),
        )
        assertEquals(
            Sign("sh-blue-8", "A4200(M)", WHITE),
            sign(road("A4200(M)", "motorway", LONDON)),
        )
    }

    @Test
    fun `a number too long for any plate gets no sign`() {
        assertEquals(null, sign(road("Ruta 40 Sur", "primary", SEOUL)))
        assertEquals(null, sign(road("A 4200 (M)", "motorway", LONDON)))
    }

    @Test
    fun `a German number too long for its sign gets none, not a missing one`() {
        assertEquals(null, sign(road("B 173 (alt)", "primary", BERLIN)))
        assertEquals(
            Sign("sh-yellow-4", "173a", BLACK),
            sign(road("B 173a", "primary", BERLIN)),
        )
        assertEquals(
            Sign("sh-blue-4", "281a", WHITE),
            sign(road("A 281a", "motorway", BERLIN)),
        )
    }

    @Test
    fun `outside the United States only a signed kind of road gets a sign`() {
        // Tokyo Station's platforms and footways are numbered in the
        // tiles, and so is a footbridge in Hong Kong.
        val notRoads = listOf("path", "rail", "transit", "track", "service")

        for (kind in notRoads + "minor") {
            assertEquals(kind, null, sign(road("5", kind, TOKYO)))
            assertEquals(kind, null, sign(road("M1", kind, SYDNEY)))
            assertEquals(kind, null, sign(road("A 100", kind, BERLIN)))
            assertEquals(kind, null, sign(road("A40", kind, LONDON)))
            assertEquals(kind, null, sign(road("L1562", kind, DUBLIN)))
        }

        assertEquals(null, sign(road("KS49", "path", HONG_KONG)))
    }

    @Test
    fun `a small numbered road that is signed gets its plate`() {
        assertEquals(
            Sign("sh-plain-5", "D 105", BLACK),
            sign(road("D 105", "tertiary", PARIS)),
        )
        assertEquals(
            Sign("sh-plain-6", "D 917a", BLACK),
            sign(road("D 917a", "tertiary", PARIS)),
        )
        assertEquals(
            Sign("sh-plain-6", "K 6911", BLACK),
            sign(road("K 6911", "tertiary", STUTTGART)),
        )
        assertEquals(
            Sign("sh-plain-3", "405", BLACK),
            sign(road("405", "tertiary", TOKYO)),
        )
    }

    @Test
    fun `outside the United States a road not open yet gets no sign`() {
        val kinds = listOf("motorway_construction", "trunk_construction")

        for (kind in kinds) {
            assertEquals(kind, null, sign(road("Y", kind, TOKYO)))
            assertEquals(kind, null, sign(road("A 100", kind, BERLIN)))
            assertEquals(kind, null, sign(road("M8", kind, SYDNEY)))
        }
    }

    @Test
    fun `a named main road has its own sign layer`() {
        val unnamed = road("A4200", "primary", LONDON)
        val small = road("B504", "secondary", LONDON, name = "Judd Street")
        val big = road("A4200", "primary", LONDON, name = "Eversholt Street")

        assertEquals(listOf("shield-world"), layersThatDraw("shield-", unnamed))
        assertEquals(listOf("shield-world"), layersThatDraw("shield-", small))
        assertEquals(
            listOf("shield-world-taking-turns"),
            layersThatDraw("shield-", big),
        )
    }

    @Test
    fun `a named and numbered main road has its name placed in two rounds`() {
        val turns = listOf("main-road-name-again", "main-road-name-first")
        val plain = listOf("main-road-name")

        val euston =
            road("A501", "trunk", LONDON, "gb-trunk", "Euston Road")
        val linden =
            road("B 2;B 5", "primary", BERLIN, name = "Unter den Linden")
        val cahill =
            road("M1", "motorway", SYDNEY, name = "Cahill Expressway")

        for (road in listOf(euston, linden, cahill)) {
            assertEquals(turns, layersThatDraw("main-road", road).sorted())
        }

        // A smaller road, and a big one with no number, keep one round.
        val judd = road("B504", "secondary", LONDON, name = "Judd Street")
        val unnumbered =
            MapRoad(
                mapOf("class" to "primary", "name" to "Kingsway"),
                LONDON.first,
                LONDON.second,
            )

        assertEquals(plain, layersThatDraw("main-road", judd))
        assertEquals(plain, layersThatDraw("main-road", unnumbered))
    }

    @Test
    fun `American roads keep their names in one round, as the lab had them`() {
        val plain = listOf("main-road-name")
        val highway =
            road("6", "primary", DENVER, "us-highway", "West Colfax Avenue")
        val interstate =
            road("25", "motorway", DENVER, "us-interstate", "Valley Highway")
        val state =
            road("2", "primary", DENVER, "us-state", "Colorado Boulevard")
        val county =
            road("CR 510", "primary", MORRISTOWN, name = "Washington Street")

        for (american in listOf(highway, interstate, state, county)) {
            assertEquals(plain, layersThatDraw("main-road", american))
        }

        // A state road's plain plate is placed after the names.
        assertEquals(listOf("shield-world"), layersThatDraw("shield-", state))
    }

    @Test
    fun `a number in letters too wide for a plate gets no sign`() {
        assertEquals(null, sign(road("総武1", "motorway", TOKYO)))
        assertEquals(null, sign(road("首都高速", "motorway", TOKYO)))
        assertEquals(null, sign(road("国道1号", "trunk", SEOUL)))
    }

    @Test
    fun `a number in Greek or Russian letters gets a plate`() {
        assertEquals(
            Sign("sh-plain-3", "ΕΟ8", BLACK),
            sign(road("ΕΟ8", "primary", SEOUL)),
        )
        assertEquals(
            Sign("sh-plain-4", "М-10", BLACK),
            sign(road("М-10", "trunk", SEOUL)),
        )
    }

    @Test
    fun `a road with no number gets no sign`() {
        val road = MapRoad(mapOf("class" to "primary"), 52.5170, 13.3889)

        assertEquals(null, sign(road))
    }
}
