package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NANOS_IN_MILLI = 1_000_000L

// A screen that shows 60 frames a second.
private const val PERIOD = 16_666_667L

private const val START = 5_000_000_000L

private const val NO_DRAW_TIME = 0.0

private const val CLOSE = 0.001

// A finger or a key moves the map, so the map may wait for it.
private const val NOT_GLIDING = false

// The map moves by itself, as when it follows the car.
private const val GLIDING = true

// The camera moved this soon after each frame: the map had work
// waiting, as it does while a finger drags or the car drives.
private const val ASKED_SOON = 2 * NANOS_IN_MILLI

/**
 * Feeds frames that are `gaps` milliseconds apart, after a first, as
 * in a steady move.
 */
private fun FrameMeter.frames(vararg gaps: Long) {
    var now = START

    frame(now, now, NOT_GLIDING, NO_DRAW_TIME)

    for (gap in gaps) {
        val asked = now + ASKED_SOON

        now += gap * NANOS_IN_MILLI
        frame(now, asked, NOT_GLIDING, NO_DRAW_TIME)
    }
}

/** One more frame, `gap` ms after `last`, that the map waited for. */
private fun FrameMeter.frameAfterWait(
    last: Long,
    gap: Long,
): Long {
    val now = last + gap * NANOS_IN_MILLI

    // The camera moved just before this frame, not just after the
    // one before.
    frame(now, now - ASKED_SOON, NOT_GLIDING, NO_DRAW_TIME)

    return now
}

class FrameMeterTest {
    @Test
    fun `a smooth move drops nothing`() {
        val meter = FrameMeter(PERIOD)
        var now = START

        repeat(61) {
            meter.frame(
                now,
                now - PERIOD + ASKED_SOON,
                NOT_GLIDING,
                NO_DRAW_TIME,
            )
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
    fun `a long stall in the middle of a move is counted in full`() {
        val meter = FrameMeter(PERIOD)

        // The map had a new camera to draw and took two seconds.
        meter.frames(17, 17, 2_000, 17)

        val counted = meter.take()

        assertEquals(4, counted.frames)
        assertEquals(119, counted.dropped)
        assertEquals(FRAME_LIMIT_MILLIS, counted.times.worst)
    }

    @Test
    fun `a map that waited for its next move did not drop frames`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(17, 17, 17)

        // Two seconds pass before anyone moves the map again. That
        // is a map at rest, not a frame that took two seconds.
        var last = START + 51 * NANOS_IN_MILLI

        last = meter.frameAfterWait(last, 2_000)

        val counted = meter.take()

        assertEquals(3, counted.frames)
        assertEquals(0, counted.dropped)
        assertEquals(17, counted.times.worst)
        assertEquals(START + 2_051 * NANOS_IN_MILLI, last)
    }

    @Test
    fun `a stall of the drawing thread during a glide is counted`() {
        val meter = FrameMeter(PERIOD)
        var now = START

        meter.frame(now, now, GLIDING, NO_DRAW_TIME)

        repeat(3) {
            now += 17 * NANOS_IN_MILLI
            meter.frame(now, now - ASKED_SOON, GLIDING, NO_DRAW_TIME)
        }

        // The thread that steps the camera stalls for half a second.
        // The camera moves late, just before the next frame, so the
        // map looks as if it had been waiting. It was not: it was
        // gliding after the car.
        now += 500 * NANOS_IN_MILLI
        meter.frame(now, now - ASKED_SOON, GLIDING, NO_DRAW_TIME)

        val counted = meter.take()

        assertEquals(4, counted.frames)
        assertEquals(29, counted.dropped)
        assertEquals(500, counted.times.worst)
    }

    @Test
    fun `the same late step under a finger is a finger that paused`() {
        val meter = FrameMeter(PERIOD)

        meter.frames(17, 17, 17)
        meter.frameAfterWait(START + 51 * NANOS_IN_MILLI, 500)

        val counted = meter.take()

        assertEquals(3, counted.frames)
        assertEquals(0, counted.dropped)
    }

    @Test
    fun `a glide that never said it ended does not count as a stall`() {
        val meter = FrameMeter(PERIOD)
        var now = START

        meter.frame(now, now, GLIDING, NO_DRAW_TIME)

        repeat(3) {
            now += 17 * NANOS_IN_MILLI
            meter.frame(now, now - ASKED_SOON, GLIDING, NO_DRAW_TIME)
        }

        // Five minutes with no frame is not a stall.
        now += 300_000 * NANOS_IN_MILLI
        meter.frame(now, now - ASKED_SOON, GLIDING, NO_DRAW_TIME)

        val counted = meter.take()

        assertEquals(3, counted.frames)
        assertEquals(0, counted.dropped)
    }

    @Test
    fun `a held arrow key is steps, not dropped frames`() {
        val meter = FrameMeter(PERIOD)
        var last = START

        meter.frame(last, last, NOT_GLIDING, NO_DRAW_TIME)

        // A held key moves the map 20 times a second. The map draws
        // each step at once and then waits for the next.
        repeat(40) { last = meter.frameAfterWait(last, 50) }

        val counted = meter.take()

        assertEquals(0, counted.frames)
        assertEquals(0, counted.dropped)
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
        val soon = START + 60 * NANOS_IN_MILLI

        meter.frame(soon, soon, NOT_GLIDING, NO_DRAW_TIME)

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

        meter.frame(START, START, NOT_GLIDING, 4.0)
        meter.frame(START + PERIOD, START, NOT_GLIDING, 8.0)
        meter.frame(START + 2 * PERIOD, START + PERIOD, NOT_GLIDING, 30.0)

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
