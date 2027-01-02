package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val EXACT = 0.0

// A typed spot was never measured, so it has no clock time, speed or
// accuracy.
private fun typed(
    latitude: Double,
    longitude: Double,
    heading: Double?,
) = CarPosition(
    elapsed = 0,
    time = null,
    latitude = latitude,
    longitude = longitude,
    heading = heading,
    speed = null,
    accuracy = null,
)

class FixedSpotTest {
    @Test
    fun `reads a spot and a heading`() {
        val berlin = carPositionFrom("52.52, 13.405", "90")

        assertEquals(typed(52.52, 13.405, 90.0), berlin)
    }

    @Test
    fun `reads a spot south of the equator and west of Greenwich`() {
        val spot = carPositionFrom("-33.8688,-70.65", null)

        assertEquals(typed(-33.8688, -70.65, null), spot)
    }

    @Test
    fun `brings any heading into one full turn`() {
        val west = carPositionFrom("0,0", "-10")
        val east = carPositionFrom("0,0", "370")

        assertEquals(350.0, west!!.heading!!, EXACT)
        assertEquals(10.0, east!!.heading!!, EXACT)
    }

    @Test
    fun `a heading of north is not the same as no heading`() {
        assertEquals(0.0, carPositionFrom("0,0", "0")!!.heading!!, EXACT)
        assertNull(carPositionFrom("0,0", null)!!.heading)
    }

    @Test
    fun `leaves the heading unknown when it cannot be read`() {
        assertNull(carPositionFrom("0,0", "north")!!.heading)
        assertNull(carPositionFrom("0,0", "NaN")!!.heading)
    }

    @Test
    fun `the start spot faces north and claims no measurements`() {
        assertEquals(0.0, START_POSITION.heading!!, EXACT)
        assertNull(START_POSITION.time)
        assertNull(START_POSITION.speed)
        assertNull(START_POSITION.accuracy)
    }

    @Test
    fun `gives nothing when there is no spot`() {
        assertNull(carPositionFrom(null, "90"))
    }

    @Test
    fun `gives nothing for text that is not a spot`() {
        assertNull(carPositionFrom("", null))
        assertNull(carPositionFrom("Berlin", null))
        assertNull(carPositionFrom("52.52", null))
        assertNull(carPositionFrom("52.52,13.405,7", null))
    }

    @Test
    fun `gives nothing for a spot that is not on Earth`() {
        assertNull(carPositionFrom("91,0", null))
        assertNull(carPositionFrom("0,181", null))
        assertNull(carPositionFrom("NaN,0", null))
    }

    @Test
    fun `a fixed spot always reports the spot it was given`() {
        val berlin = typed(52.52, 13.405, 90.0)

        assertEquals(berlin, FixedSpot(berlin).positions.value)
    }
}
