package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NANOS_IN_MILLI = 1_000_000L

// A screen that shows 60 frames a second.
private const val PERIOD = 16_666_667L

private const val START = 5_000_000_000L

private const val NO_DRAW_TIME = 0.0

private const val CLOSE = 0.001

/** Feeds frames that are `gaps` milliseconds apart, after a first. */
private fun FrameMeter.frames(vararg gaps: Long) {
    var now = START

    frame(now, NO_DRAW_TIME)

    for (gap in gaps) {
        now += gap * NANOS_IN_MILLI
        frame(now, NO_DRAW_TIME)
    }
}

class FrameMeterTest {
    @Test
    fun `a smooth move drops nothing`() {
        val meter = FrameMeter(PERIOD)
        var now = START

        repeat(61) {
            meter.frame(now, NO_DRAW_TIME)
            now += PERIOD
        }

        val counted = meter.take()

        assertEquals(60, counted.frames)
        assertEquals(0, counted.dropped)
        assertEquals(17, counted.times.middle())
    }

    @Test
    fun `a frame that takes two turns of the screen drops one`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(17, 17, 33, 17)

        val counted = meter.take()

        assertEquals(4, counted.frames)
        assertEquals(1, counted.dropped)
        assertEquals(33, counted.times.worst)
    }

    @Test
    fun `a late frame and an early one cancel out`() {
        val meter = FrameMeter(PERIOD)

        // The second frame is reported 7 ms late, so the third one
        // seems to come 7 ms early. The screen missed nothing.
        meter.frames(17, 24, 9, 17)

        assertEquals(0, meter.take().dropped)
    }

    @Test
    fun `a stall shows up as many dropped frames`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(17, 17, 300, 17)

        val counted = meter.take()

        assertEquals(17, counted.dropped)
        assertEquals(300, counted.times.worst)
    }

    @Test
    fun `a map that stood still in between is two moves`() {
        val meter = FrameMeter(PERIOD)

        // Two seconds with no frame is a map at rest, not a frame
        // that took two seconds.
        meter.frames(17, 17, 17, 2_000, 17, 17, 17)

        val counted = meter.take()

        assertEquals(6, counted.frames)
        assertEquals(0, counted.dropped)
        assertEquals(17, counted.times.worst)
    }

    @Test
    fun `a jump of one or two frames is not a move`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(45, 50)
        meter.rest()

        val counted = meter.take()

        assertEquals(0, counted.frames)
        assertEquals(0, counted.dropped)
    }

    @Test
    fun `the third frame of a move brings the first two along`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(45, 50, 17)

        val counted = meter.take()

        assertEquals(3, counted.frames)
        assertEquals("17:1,45:1,50:1", counted.times.write())
        assertEquals(4, counted.dropped)
    }

    @Test
    fun `rest ends a move`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(17, 17, 17)
        meter.rest()

        // The next frame starts a new move, however soon it comes.
        meter.frame(START + 60 * NANOS_IN_MILLI, NO_DRAW_TIME)

        assertEquals(3, meter.take().frames)
    }

    @Test
    fun `taking the numbers starts the count again`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(17, 17, 33)
        meter.take()

        val again = meter.take()

        assertEquals(0, again.frames)
        assertEquals(0, again.dropped)
        assertEquals(0, again.times.total)
    }

    @Test
    fun `it keeps what the engine says a frame cost`() {
        val meter = FrameMeter(PERIOD)

        meter.frame(START, 4.0)
        meter.frame(START + PERIOD, 8.0)
        meter.frame(START + 2 * PERIOD, 30.0)

        val counted = meter.take()

        assertEquals(14.0, counted.drawMean, CLOSE)
        assertEquals(30.0, counted.drawWorst, CLOSE)
    }

    @Test
    fun `a slower screen is counted against its own rate`() {
        // 30 frames a second: 33 ms is on time.
        val meter = FrameMeter(2 * PERIOD)

        meter.frames(33, 33, 33, 33)

        assertEquals(0, meter.take().dropped)
    }
}
