package app.repaved.launcher.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Recenter brings the map back in this long, in milliseconds.
private const val RETURN = 400L

// A position comes once a second, and the car glides to it for a
// little longer than that.
private const val SECOND = 1000L

private const val GLIDE = 1150L

class WayBackTest {
    @Test
    fun `nothing is under way before Recenter`() {
        val back = WayBack()

        assertFalse(back.asked)
        assertFalse(back.under(0L))
        assertFalse(back.waits(0L))
    }

    @Test
    fun `the way back ends when it said it would`() {
        val back = WayBack()

        back.ask()

        assertTrue(back.asked)

        back.start(5000L, RETURN)

        assertFalse(back.asked)
        assertTrue(back.under(5000L))
        assertTrue(back.under(5399L))
        assertFalse(back.under(5400L))
    }

    @Test
    fun `positions that arrive on the way back do not make it longer`() {
        val back = WayBack()

        back.ask()
        back.start(0L, RETURN)

        // A minute of driving. This used to keep the way back open,
        // and the app drawing on every frame, until the car stopped.
        for (count in 0..60) {
            val now = 100L + count * SECOND

            back.carGlides(now, GLIDE)

            assertEquals(now < RETURN, back.under(now))
            assertFalse(back.under(now + RETURN))
        }
    }

    @Test
    fun `a position that arrives on the way back waits for its end`() {
        val back = WayBack()

        back.ask()
        back.start(0L, RETURN)
        back.carGlides(100L, GLIDE)

        assertTrue(back.waits(100L))
        assertTrue(back.waits(399L))
        assertFalse(back.waits(400L))

        // The camera then gets the rest of the car's glide.
        assertEquals(850L, back.left(400L))
    }

    @Test
    fun `the first frame after Recenter does not wait`() {
        val back = WayBack()

        back.ask()
        back.start(0L, RETURN)

        // Recenter again, while the camera is still on its way.
        back.ask()

        assertFalse(back.waits(200L))
    }

    @Test
    fun `a car that has arrived leaves no time`() {
        val back = WayBack()

        back.carGlides(0L, GLIDE)

        assertEquals(GLIDE, back.left(0L))
        assertEquals(0L, back.left(GLIDE))
        assertEquals(0L, back.left(GLIDE + SECOND))
    }

    @Test
    fun `a drag ends the way back at once`() {
        val back = WayBack()

        back.ask()
        back.start(0L, RETURN)
        back.stop()

        assertFalse(back.under(100L))
        assertFalse(back.waits(100L))

        back.ask()
        back.stop()

        assertFalse(back.asked)
    }
}
