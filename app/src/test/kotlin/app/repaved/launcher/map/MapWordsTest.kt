package app.repaved.launcher.map

import org.junit.Assert.assertEquals
import org.junit.Test

private val NAME_LAYERS =
    listOf(
        "street-name",
        "main-road-name",
        "main-road-name-first",
        "main-road-name-again",
    )

// Public city centers, as latitude and longitude.
private val SEATTLE = 47.6062 to -122.3321

private val DENVER = 39.7392 to -104.9903

private val CHICAGO = 41.8781 to -87.6298

private val WASHINGTON = 38.9072 to -77.0369

private val LONDON = 51.5074 to -0.1278

private val SYDNEY = -33.8688 to 151.2093

private val DUBLIN = 53.3498 to -6.2603

private val AUCKLAND = -36.8485 to 174.7633

private val TORONTO = 43.6532 to -79.3832

private val BERLIN = 52.5170 to 13.3889

private val VIENNA = 48.2082 to 16.3738

private val ZURICH = 47.3769 to 8.5417

private val PARIS = 48.8566 to 2.3522

private val MONTREAL = 45.5019 to -73.5674

private val MEXICO_CITY = 19.4326 to -99.1332

private val TOKYO = 35.6812 to 139.7671

private val HANOI = 21.0285 to 105.8542

private val CAIRO = 30.0444 to 31.2357

private fun drawn(
    name: String,
    spot: Pair<Double, Double>,
): String {
    val road = MapRoad(mapOf("name" to name), spot.first, spot.second)

    val perStyle =
        listOf("day.json", "night.json").flatMap { file ->
            NAME_LAYERS.map { id ->
                layout(layer(readStyle(file), id), "text-field", road)
            }
        }

    // Day and night, and small streets and big roads, all agree.
    assertEquals(1, perStyle.toSet().size)

    return perStyle.first() as String
}

class MapWordsTest {
    @Test
    fun `English street words are shortened where English is spoken`() {
        assertEquals("Colfax Ave", drawn("Colfax Avenue", DENVER))
        assertEquals("Euston Rd", drawn("Euston Road", LONDON))
        assertEquals("High St", drawn("High Street", LONDON))
        assertEquals("Yurong Pkwy", drawn("Yurong Parkway", SYDNEY))
        assertEquals("Speer Blvd", drawn("Speer Boulevard", DENVER))
        assertEquals("Lake Shore Dr", drawn("Lake Shore Drive", CHICAGO))
    }

    @Test
    fun `English is shortened in Ireland and New Zealand too`() {
        assertEquals("Parnell St", drawn("Parnell Street", DUBLIN))
        assertEquals("Cathedral St", drawn("Cathedral Street", DUBLIN))
        assertEquals("Queen St", drawn("Queen Street", AUCKLAND))
    }

    @Test
    fun `English is left long where the style has no shape yet`() {
        // Canada's shape would have to leave out Quebec, where a name
        // can end in "Avenue" or "Place" and be French.
        assertEquals("Yonge Street", drawn("Yonge Street", TORONTO))
    }

    @Test
    fun `a compass point after the street word is shortened with it`() {
        assertEquals("1st Ave S", drawn("1st Avenue South", SEATTLE))
        assertEquals("Aurora Ave N", drawn("Aurora Avenue North", SEATTLE))
        assertEquals("9th St NE", drawn("9th Street Northeast", WASHINGTON))
    }

    @Test
    fun `a compass point is left alone when it is part of the name`() {
        assertEquals("South St", drawn("South Street", CHICAGO))
        assertEquals("North Rd", drawn("North Road", LONDON))
        assertEquals("Capitol North", drawn("Capitol North", WASHINGTON))
        assertEquals("Avenue North", drawn("Avenue North", SEATTLE))
    }

    @Test
    fun `only a whole last word is shortened`() {
        assertEquals("Broadway", drawn("Broadway", DENVER))
        assertEquals("Street of Dreams", drawn("Street of Dreams", CHICAGO))
        assertEquals("Avenue Rd", drawn("Avenue Road", LONDON))
        assertEquals("Eastcourt", drawn("Eastcourt", LONDON))
    }

    @Test
    fun `English words in other countries are left as written`() {
        assertEquals("Rue de la Place", drawn("Rue de la Place", PARIS))
        assertEquals("Grand Boulevard", drawn("Grand Boulevard", PARIS))
        assertEquals("5e Avenue", drawn("5e Avenue", MONTREAL))
        assertEquals("Calle Real Court", drawn("Calle Real Court", MEXICO_CITY))
        assertEquals("Sony Center Place", drawn("Sony Center Place", BERLIN))
    }

    @Test
    fun `German street words are shortened wherever they are`() {
        assertEquals("Friedrichstr.", drawn("Friedrichstraße", BERLIN))
        assertEquals("Leipziger Str.", drawn("Leipziger Straße", BERLIN))
        assertEquals(
            "Karl-Liebknecht-Str.",
            drawn("Karl-Liebknecht-Straße", BERLIN),
        )
        assertEquals("Mariahilfer Str.", drawn("Mariahilfer Straße", VIENNA))
        assertEquals("Bahnhofstr.", drawn("Bahnhofstrasse", ZURICH))
    }

    @Test
    fun `German names that do not end in the word are left as written`() {
        assertEquals("Unter den Linden", drawn("Unter den Linden", BERLIN))
        assertEquals(
            "Straße des 17. Juni",
            drawn("Straße des 17. Juni", BERLIN),
        )
        assertEquals("Alexanderplatz", drawn("Alexanderplatz", BERLIN))
    }

    @Test
    fun `names in other languages are left as written`() {
        assertEquals("新宿通り", drawn("新宿通り", TOKYO))
        assertEquals("Phố Lê Lai", drawn("Phố Lê Lai", HANOI))
        assertEquals("شارع التحرير", drawn("شارع التحرير", CAIRO))
        assertEquals("Avenida Juárez", drawn("Avenida Juárez", MEXICO_CITY))
    }
}
