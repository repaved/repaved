package app.repaved.launcher.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A made-up stretch of George Street in the middle of Sydney, a
// public city center. One step north is about 11 meters.
private const val LATITUDE = -33.8680

private const val LONGITUDE = 151.2069

private const val STEP_NORTH = 0.0001

private const val NORTH = 0.0

private const val EAST = 90.0

private const val TINY = 1e-9

private fun place(
    steps: Int,
    heading: Double? = NORTH,
): CarPlace =
    CarPlace(
        latitude = LATITUDE + STEP_NORTH * steps,
        longitude = LONGITUDE,
        heading = heading,
    )

class CarGlideTest {
    @Test
    fun `nothing is drawn before the first position`() {
        val glide = CarGlide()

        assertNull(glide.at(0))
        assertNull(glide.aim)
        assertFalse(glide.moving(0))
    }

    @Test
    fun `the first position is shown at once`() {
        val glide = CarGlide()

        val lasts = glide.aim(place(0), 1000)

        assertEquals(0L, lasts)
        assertEquals(place(0), glide.at(1000))
        assertFalse(glide.moving(1000))
    }

    @Test
    fun `the car glides from one position to the next`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)

        val lasts = glide.aim(place(1), 1000)
        val halfway = glide.at(1000 + lasts / 2)!!

        assertTrue(glide.moving(1000 + lasts / 2))
        assertEquals(LATITUDE + STEP_NORTH / 2, halfway.latitude, TINY)
        assertEquals(place(1), glide.at(1000 + lasts))
        assertFalse(glide.moving(1000 + lasts))
    }

    @Test
    fun `a glide lasts a little longer than the positions are apart`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)
        glide.aim(place(1), 1000)

        val lasts = glide.aim(place(2), 2000)

        assertTrue(lasts > 1000)
        assertTrue(lasts < 1300)
    }

    @Test
    fun `a car that keeps driving never stands and waits`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)

        // One position a second, each a little late or early.
        val arrivals = listOf(1000L, 2080L, 2990L, 4100L, 5010L, 6050L)

        for ((index, now) in arrivals.withIndex()) {
            // Just before the next position lands, the car must still
            // be on its way to the last one.
            if (index > 0) {
                assertTrue(glide.moving(now - 1))
            }

            glide.aim(place(index + 1), now)
        }
    }

    @Test
    fun `a receiver that runs late now and then keeps the car moving`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)

        // Gaps of 0.8 and 1.4 seconds in turn, as a real receiver can
        // give them. The first few teach the glide what to expect.
        var now = 0L
        var waited = 0

        for (index in 1..30) {
            now += if (index % 2 == 0) 1400L else 800L

            val learning = index <= 3

            if (!learning &&
                !glide.moving(now - 1)
            ) {
                waited += 1
            }

            glide.aim(place(index), now)
        }

        assertEquals(0, waited)
    }

    @Test
    fun `one late position is made up for from the next one on`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)
        glide.aim(place(1), 1000)
        glide.aim(place(2), 2000)

        // This one takes 1.6 seconds, and the car has to wait for it.
        assertFalse(glide.moving(3599))

        val after = glide.aim(place(3), 3600)

        // The next glides allow for that much.
        assertTrue(after >= 1600)
    }

    @Test
    fun `a car that stops is never drawn past where it stopped`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)
        glide.aim(place(1), 1000)
        glide.aim(place(2), 2000)

        // No more positions. Long after, the car is at the last one.
        val resting = glide.at(60_000)!!

        assertEquals(place(2), resting)
        assertFalse(glide.moving(60_000))
    }

    @Test
    fun `the same fix twice in a moment does not cut the glide short`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)
        glide.aim(place(1), 1000)

        // The same position again, 150 milliseconds later, moved by
        // a hair.
        val again = place(1).copy(longitude = LONGITUDE + 0.000001)
        val lasts = glide.aim(again, 1150)

        assertTrue(lasts > 1000)
    }

    @Test
    fun `a position that has not changed needs no glide`() {
        val glide = CarGlide()

        glide.aim(place(3), 0)

        val lasts = glide.aim(place(3), 1000)

        assertEquals(0L, lasts)
        assertFalse(glide.moving(1000))
    }

    @Test
    fun `a far position is shown at once`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)

        // About 550 meters on, as after a tunnel.
        val lasts = glide.aim(place(50), 40_000)

        assertEquals(0L, lasts)
        assertEquals(place(50), glide.at(40_000))
    }

    @Test
    fun `the car turns the short way round`() {
        val glide = CarGlide()

        glide.aim(place(0, heading = 350.0), 0)

        val lasts = glide.aim(place(1, heading = 10.0), 1000)
        val halfway = glide.at(1000 + lasts / 2)!!

        assertEquals(0.0, halfway.heading!!, 0.5)
    }

    @Test
    fun `a position with no heading keeps the heading the car has`() {
        val glide = CarGlide()

        glide.aim(place(0, heading = EAST), 0)

        val lasts = glide.aim(place(1, heading = null), 1000)

        assertEquals(EAST, glide.at(1000 + lasts)!!.heading!!, 0.0)
        assertEquals(EAST, glide.aim!!.heading!!, 0.0)
    }

    @Test
    fun `a first heading is taken as it comes`() {
        val glide = CarGlide()

        glide.aim(place(0, heading = null), 0)

        assertNull(glide.at(0)!!.heading)

        val lasts = glide.aim(place(1, heading = EAST), 1000)

        assertEquals(EAST, glide.at(1000 + lasts / 2)!!.heading!!, 0.0)
    }

    @Test
    fun `clearing forgets the car`() {
        val glide = CarGlide()

        glide.aim(place(0), 0)
        glide.clear()

        assertNull(glide.at(1000))
        assertNull(glide.aim)
    }

    @Test
    fun `a heading between two others goes the short way`() {
        assertEquals(0.0, headingBetween(350.0, 10.0, 0.5), TINY)
        assertEquals(355.0, headingBetween(350.0, 10.0, 0.25), TINY)
        assertEquals(135.0, headingBetween(90.0, 180.0, 0.5), TINY)
        assertEquals(315.0, headingBetween(0.0, 270.0, 0.5), TINY)
    }
}
