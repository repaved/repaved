package app.repaved.launcher.drive

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.cos

// Made-up readings on Ginza's main street in Tokyo, a public city
// center, laid out in meters east of one spot.
private const val LATITUDE = 35.6718

private const val LONGITUDE = 139.7639

private val METERS_PER_DEGREE_EAST =
    111_320.0 * cos(Math.toRadians(LATITUDE))

private const val GOOD_ACCURACY = 5.0

// How many rolls of the dice a case with chance in it gets.
private const val ROLLS = 200

private fun reading(
    east: Double,
    speed: Double?,
    accuracy: Double = GOOD_ACCURACY,
): Reading =
    Reading(
        latitude = LATITUDE,
        longitude = LONGITUDE + east / METERS_PER_DEGREE_EAST,
        speed = speed,
        accuracy = accuracy,
    )

private fun spot(east: Double): HeldSpot =
    HeldSpot(LATITUDE, LONGITUDE + east / METERS_PER_DEGREE_EAST)

/** Stops the car at the spot, with two readings of speed 0. */
private fun Standstill.stopAt(east: Double) {
    take(reading(east, 0.0), null)
    take(reading(east, 0.0), null)
}

class StandstillTest {
    @Test
    fun `it starts out driving`() {
        assertFalse(Standstill().standing)
    }

    @Test
    fun `two quiet readings stop the car, and one does not`() {
        val still = Standstill()

        assertFalse(still.take(reading(0.0, 0.0), null))
        assertTrue(still.take(reading(0.0, 0.0), null))
    }

    @Test
    fun `one reading of speed 0 at speed does not stop the car`() {
        val still = Standstill()

        still.take(reading(0.0, 10.0), null)

        assertFalse(still.take(reading(10.0, 0.0), null))
        assertFalse(still.take(reading(20.0, 10.0), null))
        assertFalse(still.take(reading(30.0, 0.0), null))
    }

    @Test
    fun `two readings with a speed start the car, and one does not`() {
        val still = Standstill()

        still.stopAt(0.0)

        assertTrue(still.take(reading(0.5, 0.7), spot(0.0)))
        assertFalse(still.take(reading(2.0, 1.4), spot(0.0)))
    }

    @Test
    fun `a speed that comes and goes does not start the car`() {
        val still = Standstill()

        still.stopAt(0.0)

        repeat(20) {
            assertTrue(still.take(reading(0.0, 3.0), spot(0.0)))
            assertTrue(still.take(reading(0.0, 0.0), spot(0.0)))
        }
    }

    @Test
    fun `the speed of a wide fix counts like any other`() {
        val still = Standstill()

        still.stopAt(0.0)

        still.take(reading(0.0, 3.0, accuracy = 40.0), spot(0.0))

        assertFalse(still.take(reading(0.0, 3.0, accuracy = 40.0), spot(0.0)))
        assertFalse(still.take(reading(0.0, 0.0, accuracy = 40.0), null))
        assertTrue(still.take(reading(0.0, 0.0, accuracy = 40.0), null))
    }

    @Test
    fun `the place ends a hold within three readings, whatever the speed`() {
        for (roll in 1L..ROLLS) {
            val chance = Random(roll)
            val still = Standstill()
            val accuracy = 3.0 + chance.nextDouble() * 40.0
            val bound = maxOf(15.0, accuracy * 3)

            still.stopAt(0.0)

            var standing = true

            // Each reading is past the bound. Its speed is missing,
            // zero or just under the standing speed, by chance.
            repeat(3) {
                val east = bound + 0.5 + chance.nextDouble() * 100.0
                val speed = listOf(null, 0.0, 0.4)[chance.nextInt(3)]

                standing =
                    still.take(reading(east, speed, accuracy), spot(0.0))
            }

            assertFalse("roll $roll, accuracy $accuracy", standing)
        }
    }

    @Test
    fun `readings inside the bound do not end a hold`() {
        val still = Standstill()

        still.stopAt(0.0)

        // 15 meters with a good fix, and three times the accuracy
        // with a wide one.
        repeat(20) {
            assertTrue(still.take(reading(14.5, 0.0), spot(0.0)))
            assertTrue(still.take(reading(-14.5, null), spot(0.0)))
            assertTrue(still.take(reading(59.0, 0.0, 20.0), spot(0.0)))
        }
    }

    @Test
    fun `two readings far away and back do not end a hold`() {
        val still = Standstill()

        still.stopAt(0.0)

        repeat(10) {
            assertTrue(still.take(reading(60.0, 0.0), spot(0.0)))
            assertTrue(still.take(reading(60.0, 0.0), spot(0.0)))
            assertTrue(still.take(reading(0.0, 0.0), spot(0.0)))
        }
    }

    @Test
    fun `a receiver that wrongly says speed 0 is overruled by the place`() {
        val still = Standstill()
        var east = 0.0
        var held = spot(0.0)
        var standing = 0

        repeat(40) {
            east += 12.0

            val stood = still.standing

            if (still.take(reading(east, 0.0), held)) {
                standing += 1
            }

            // The car is held where it came to stand.
            if (still.standing &&
                !stood
            ) {
                held = spot(east)
            }
        }

        // Two readings stop it, and three more end that hold. After
        // that it drives, whatever the receiver says.
        assertTrue("stood for $standing readings", standing <= 4)
        assertFalse(still.standing)
    }

    @Test
    fun `the receiver is believed again once it has reported a speed`() {
        val still = Standstill()

        still.stopAt(0.0)

        // The place ends the hold, so speed 0 was wrong.
        repeat(3) { still.take(reading(50.0, 0.0), spot(0.0)) }

        assertFalse(still.take(reading(50.0, 0.0), null))
        assertFalse(still.take(reading(50.0, 0.0), null))

        still.take(reading(60.0, 8.0), null)

        assertFalse(still.take(reading(60.0, 0.0), null))
        assertTrue(still.take(reading(60.0, 0.0), null))
    }

    @Test
    fun `with no speed, twelve readings that stay put stop the car`() {
        val still = Standstill()

        val offsets =
            listOf(3.0, -4.0, 6.0, -2.0, 0.0, 5.0, -6.0, 1.0, 4.0, -1.0, 2.0)

        for (offset in offsets) {
            assertFalse(still.take(reading(offset, null), null))
        }

        assertTrue(still.take(reading(-3.0, null), null))
    }

    @Test
    fun `with no speed, a car at 10 km an hour never stands`() {
        val still = Standstill()
        var east = 0.0

        repeat(120) {
            east += 2.8

            assertFalse(still.take(reading(east, null), null))
        }
    }

    @Test
    fun `with no speed, wide scatter is not proof of standing`() {
        val still = Standstill()
        val offsets = listOf(12.0, -9.0, 14.0, -13.0, 8.0, -11.0, 10.0, -12.0)

        repeat(5) {
            for (offset in offsets) {
                val here = reading(offset, null, accuracy = 10.0)

                assertFalse(still.take(here, null))
            }
        }
    }
}
