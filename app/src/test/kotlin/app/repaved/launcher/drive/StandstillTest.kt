package app.repaved.launcher.drive

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos

// Made-up readings on Ginza's main street in Tokyo, a public city
// center, laid out in meters east of one spot.
private const val LATITUDE = 35.6718

private const val LONGITUDE = 139.7639

private val METERS_PER_DEGREE_EAST =
    111_320.0 * cos(Math.toRadians(LATITUDE))

private const val EAST = 90.0

private const val GOOD_ACCURACY = 5.0

private fun reading(
    east: Double,
    speed: Double?,
    heading: Double? = EAST,
    accuracy: Double = GOOD_ACCURACY,
): Reading =
    Reading(
        latitude = LATITUDE,
        longitude = LONGITUDE + east / METERS_PER_DEGREE_EAST,
        speed = speed,
        heading = heading,
        reportedSpeed = speed,
        accuracy = accuracy,
    )

/** Drives east at 10 meters a second until the car is moving. */
private fun Standstill.drive(): Double {
    var east = 0.0

    repeat(10) {
        east += 10.0
        take(reading(east, 10.0))
    }

    return east
}

class StandstillTest {
    @Test
    fun `it starts out standing`() {
        assertTrue(Standstill().standing)
    }

    @Test
    fun `one reading with a speed does not start the car`() {
        val still = Standstill()

        assertTrue(still.take(reading(0.0, 0.0)))
        assertTrue(still.take(reading(3.0, 3.0)))
    }

    @Test
    fun `two readings that agree start a car that is already rolling`() {
        val still = Standstill()

        still.take(reading(0.0, 0.0))
        still.take(reading(1.5, 1.5))

        assertFalse(still.take(reading(4.5, 3.0)))
    }

    @Test
    fun `a slow start takes three readings that agree`() {
        val still = Standstill()

        still.take(reading(0.0, 0.0))

        assertTrue(still.take(reading(0.8, 0.8)))
        assertTrue(still.take(reading(1.8, 1.0)))
        assertFalse(still.take(reading(3.0, 1.2)))
    }

    @Test
    fun `readings whose headings disagree do not start the car`() {
        val still = Standstill()

        still.take(reading(0.0, 0.0))

        assertTrue(still.take(reading(0.0, 3.0, heading = 10.0)))
        assertTrue(still.take(reading(0.0, 3.0, heading = 200.0)))
        assertTrue(still.take(reading(0.0, 3.0, heading = 80.0)))
    }

    @Test
    fun `a speed that came to nothing has to double to be believed`() {
        val still = Standstill()

        still.take(reading(0.0, 0.0))

        // A lone reading of 2 meters a second, then nothing.
        still.take(reading(0.0, 2.0))
        still.take(reading(0.0, 0.0))

        // The same speed again, three times, is not believed now.
        assertTrue(still.take(reading(0.0, 2.0)))
        assertTrue(still.take(reading(0.0, 2.0)))
        assertTrue(still.take(reading(0.0, 2.0)))

        // Twice that speed is.
        still.take(reading(0.0, 4.0))

        assertFalse(still.take(reading(0.0, 4.0)))
    }

    @Test
    fun `two quiet readings stop the car, and one does not`() {
        val still = Standstill()
        val east = still.drive()

        assertFalse(still.standing)
        assertFalse(still.take(reading(east, 0.0)))
        assertTrue(still.take(reading(east, 0.0)))
    }

    @Test
    fun `one reading of speed 0 at speed does not stop the car`() {
        val still = Standstill()
        val east = still.drive()

        assertFalse(still.take(reading(east + 10, 0.0)))
        assertFalse(still.take(reading(east + 20, 10.0)))
    }

    @Test
    fun `a car that gets nowhere with swinging headings stands`() {
        val still = Standstill()
        val east = still.drive()

        // It brakes, and then the receiver reports speeds and
        // headings that are not there.
        still.take(reading(east + 4, 4.0))
        still.take(reading(east + 5, 1.0))
        still.take(reading(east + 5, 1.5, heading = 250.0))
        still.take(reading(east + 5, 2.0, heading = 20.0))
        still.take(reading(east + 5, 1.2, heading = 170.0))

        assertTrue(still.take(reading(east + 5, 1.8, heading = 300.0)))
    }

    @Test
    fun `a receiver with no speed stands until the place moves on`() {
        val still = Standstill()

        repeat(20) {
            assertTrue(still.take(reading(0.0, null, heading = null)))
        }

        var east = 0.0
        var standing = true

        // It drives off at 10 meters a second. The place alone has
        // to show that, which takes a few readings.
        repeat(8) {
            east += 10.0
            standing = still.take(reading(east, null, heading = null))
        }

        assertFalse(standing)

        // And it stands again once the place stops moving on.
        repeat(8) {
            standing = still.take(reading(east, null, heading = null))
        }

        assertTrue(standing)
    }

    @Test
    fun `a receiver that wrongly says speed 0 is overruled by the place`() {
        val still = Standstill()
        var east = 0.0
        var driving = 0

        repeat(40) {
            east += 12.0

            if (!still.take(reading(east, 0.0, heading = 0.0))) {
                driving += 1
            }
        }

        // It takes 8 readings to see the place move on. After that
        // the car drives, whatever the receiver says.
        assertTrue(driving >= 30)
    }

    @Test
    fun `scatter around one spot is not getting somewhere`() {
        val still = Standstill()
        val offsets = listOf(12.0, -9.0, 14.0, -13.0, 8.0, -11.0, 10.0, -12.0)

        repeat(5) {
            for (offset in offsets) {
                val here =
                    reading(offset, null, heading = null, accuracy = 10.0)

                assertTrue(still.take(here))
            }
        }
    }
}
