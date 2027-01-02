package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val EXACT = 0.0

// A typed spot was never measured, so its time, speed and accuracy
// are all 0.
private fun typed(
    latitude: Double,
    longitude: Double,
    heading: Double,
) = CarPosition(
    time = 0,
    latitude = latitude,
    longitude = longitude,
    heading = heading,
    speed = 0.0,
    accuracy = 0.0,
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

        assertEquals(typed(-33.8688, -70.65, 0.0), spot)
    }

    @Test
    fun `brings any heading into one full turn`() {
        assertEquals(350.0, carPositionFrom("0,0", "-10")!!.heading, EXACT)
        assertEquals(10.0, carPositionFrom("0,0", "370")!!.heading, EXACT)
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
