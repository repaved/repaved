package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PERIOD = 16_666_667L

private const val NANOS_IN_MILLI = 1_000_000L

private const val DRAW = 4.0

// A million frames is four and a half hours of a moving map.
private const val MANY_FRAMES = 1_000_000

// One frame on a 60-frame screen lasts 16.7 million nanoseconds. The
// watch must stay far below a thousandth of that, even on a machine
// that is busy with other tests.
private const val MOST_NANOS_A_FRAME = 5_000L

/** A watch that keeps what it writes, with a clock the test moves. */
private class Watched {
    val written = mutableListOf<Pair<LogKind, Map<String, String>>>()

    var sinceStart = 0L

    var now = 0L

    val watch =
        MapWatch(
            periodNanos = PERIOD,
            sinceStart = { sinceStart },
            write = { kind, facts -> written.add(kind to facts) },
        )

    fun frame(
        afterMillis: Long,
        complete: Boolean = true,
    ) {
        now += afterMillis
        watch.frame(now * NANOS_IN_MILLI, now, complete, DRAW)
    }

    /** A frame of a steady move: the camera moved, the map drew. */
    fun movedFrame(afterMillis: Long) {
        watch.cameraMoved(now * NANOS_IN_MILLI + 1)
        watch.frameBegan()
        frame(afterMillis)
    }

    fun of(kind: LogKind) =
        written.filter { it.first == kind }.map { it.second }
}

class MapWatchTest {
    @Test
    fun `the first frame is written as the first picture`() {
        val watched = Watched()

        watched.sinceStart = 2_100
        watched.frame(0, complete = false)
        watched.frame(16, complete = false)

        assertEquals(
            listOf(mapOf(Fact.TOOK to "2100")),
            watched.of(LogKind.FIRST_PICTURE),
        )
    }

    @Test
    fun `the first full map is timed from the start of the app`() {
        val watched = Watched()

        watched.sinceStart = 800
        watched.frame(0, complete = false)
        repeat(13) { watched.watch.pieceFromSaved() }
        watched.sinceStart = 1_150
        watched.frame(350)

        val filled = watched.of(LogKind.AREA_FILLED).single()

        assertEquals("1150", filled[Fact.TOOK])
        assertEquals("13", filled[Fact.FROM_SAVED])
        assertEquals("0", filled[Fact.FROM_INTERNET])
        assertEquals("1", filled[Fact.FIRST])
    }

    @Test
    fun `a slow fill gets a line and a quick one only counts`() {
        val watched = Watched()

        watched.frame(0, complete = false)
        watched.frame(500)

        watched.frame(1_000, complete = false)
        watched.watch.pieceFromSaved()
        watched.frame(80)

        watched.frame(1_000, complete = false)
        watched.watch.pieceFromInternet()
        watched.frame(2_400)

        val lines = watched.of(LogKind.AREA_FILLED)

        assertEquals(2, lines.size)
        assertEquals("2400", lines.last()[Fact.TOOK])
        assertNull(lines.last()[Fact.FIRST])

        watched.watch.take()

        val fills = watched.of(LogKind.FILLS).single()

        assertEquals("80", fills[FillFrom.SAVED.code])
        assertEquals("2400", fills[FillFrom.INTERNET.code])
    }

    @Test
    fun `frames count only while the map moves`() {
        val watched = Watched()

        repeat(50) { watched.frame(17) }
        watched.watch.take()

        assertEquals(emptyList<Any>(), watched.of(LogKind.FRAMES))
    }

    @Test
    fun `a drive is counted as the app moving the map`() {
        val watched = Watched()

        watched.watch.moveBegan(fromTouch = false)
        repeat(61) { watched.movedFrame(17) }
        watched.watch.take()

        val frames = watched.of(LogKind.FRAMES).single()

        assertEquals(BY_APP, frames[Fact.BY])
        assertEquals("60", frames[Fact.FRAMES])
        assertEquals("1", frames[Fact.DROPPED])
        assertEquals("17:60", frames[Fact.FRAME_TIMES])
        assertEquals("4.0", frames[Fact.DRAW_MEAN])
    }

    @Test
    fun `a drag is counted apart, with the wait after each touch`() {
        val watched = Watched()

        watched.watch.moveBegan(fromTouch = true)
        watched.watch.dragBegan()

        repeat(10) {
            watched.watch.touched(watched.now + 5)
            watched.movedFrame(33)
        }

        watched.watch.dragEnded()
        watched.watch.moveEnded()
        watched.watch.take()

        val frames = watched.of(LogKind.FRAMES).single()

        assertEquals(BY_TOUCH, frames[Fact.BY])
        assertEquals("9", frames[Fact.FRAMES])
        assertEquals("9", frames[Fact.DROPPED])
        assertEquals("28:10", frames[Fact.TOUCH_TIMES])
        assertEquals("28:1", frames[Fact.TOUCH_FIRST_TIMES])
    }

    @Test
    fun `a move that nobody announced counts as the app's`() {
        val watched = Watched()

        // The app can set the camera for every frame without saying
        // that a move began. A key does the same.
        repeat(20) { watched.movedFrame(17) }
        watched.watch.take()

        assertEquals(BY_APP, watched.of(LogKind.FRAMES).single()[Fact.BY])
    }

    /** A frame whose camera step came late, just before the frame. */
    private fun Watched.lateFrame(afterMillis: Long) {
        watch.cameraMoved((now + afterMillis - 1) * NANOS_IN_MILLI)
        watch.frameBegan()
        frame(afterMillis)
    }

    @Test
    fun `a stall while the map follows the car is counted`() {
        val watched = Watched()

        // The app sends the camera after the car, and says so.
        watched.watch.moveBegan(fromTouch = false)
        repeat(4) { watched.movedFrame(17) }

        // The thread that steps the camera stalls for half a second.
        watched.lateFrame(500)
        watched.watch.moveEnded()
        watched.watch.take()

        val frames = watched.of(LogKind.FRAMES).single()

        assertEquals(BY_APP, frames[Fact.BY])
        assertEquals("4", frames[Fact.FRAMES])
        assertEquals("29", frames[Fact.DROPPED])
    }

    @Test
    fun `the same late step from a held key is a step, not a stall`() {
        val watched = Watched()

        // A key moves the camera, and no move is announced.
        repeat(4) { watched.movedFrame(17) }
        watched.lateFrame(500)
        watched.watch.take()

        val frames = watched.of(LogKind.FRAMES).single()

        assertEquals("3", frames[Fact.FRAMES])
        assertEquals("0", frames[Fact.DROPPED])
    }

    @Test
    fun `a finger that pauses in a drag is not a stall`() {
        val watched = Watched()

        watched.watch.moveBegan(fromTouch = true)
        watched.watch.dragBegan()
        repeat(4) { watched.movedFrame(17) }
        watched.lateFrame(500)
        watched.watch.take()

        assertEquals("0", watched.of(LogKind.FRAMES).single()[Fact.DROPPED])
    }

    @Test
    fun `the glide after a drag has no finger to wait for`() {
        val watched = Watched()

        watched.watch.moveBegan(fromTouch = true)
        watched.watch.dragBegan()
        repeat(4) { watched.movedFrame(17) }
        watched.watch.dragEnded()

        // The finger is up and the map glides on. A late step now is
        // a stall.
        watched.lateFrame(500)
        watched.watch.moveEnded()
        watched.watch.take()

        val frames = watched.of(LogKind.FRAMES).single()

        assertEquals(BY_TOUCH, frames[Fact.BY])
        assertEquals("29", frames[Fact.DROPPED])
    }

    @Test
    fun `the numbers say whether it was day or night`() {
        val watched = Watched()

        watched.watch.colorsChanged("day")
        watched.watch.colorsChanged("day")
        repeat(20) { watched.movedFrame(17) }

        // Night falls in the middle of a drive. What was counted by
        // day is written as day.
        watched.watch.colorsChanged("night")
        repeat(20) { watched.movedFrame(17) }
        watched.watch.take()

        assertEquals(
            listOf("day", "night"),
            watched.of(LogKind.COLORS).map { it[Fact.COLORS] },
        )

        assertEquals(
            listOf("day", "night"),
            watched.of(LogKind.FRAMES).map { it[Fact.COLORS] },
        )
    }

    @Test
    fun `leaving the screen forgets a gap that was open`() {
        val watched = Watched()

        watched.frame(0, complete = false)
        watched.frame(500)

        watched.frame(100, complete = false)
        watched.watch.rest()
        watched.frame(1_200_000)
        watched.watch.take()

        assertEquals(1, watched.of(LogKind.AREA_FILLED).size)
        assertEquals(emptyList<Any>(), watched.of(LogKind.FILLS))
    }

    @Test
    fun `the numbers of the run add up across minutes`() {
        val watched = Watched()

        repeat(31) { watched.movedFrame(17) }
        watched.watch.take()
        watched.watch.rest()

        watched.watch.moveBegan(fromTouch = true)
        watched.watch.dragBegan()

        repeat(11) {
            watched.watch.touched(watched.now)
            watched.movedFrame(33)
        }

        watched.watch.take()

        val run = watched.watch.ofRun.value

        // 30 frames at 17 ms on a 16.7 ms screen miss one. Ten frames
        // at 33 ms miss ten.
        assertEquals(40, run.frames)
        assertEquals(11, run.dropped)
        assertEquals(33, run.touchMiddle)
    }

    @Test
    fun `a minute with nothing to say writes nothing`() {
        val watched = Watched()

        watched.watch.take()
        watched.watch.take()

        assertTrue(watched.written.isEmpty())
        assertEquals(MapNumbers(), watched.watch.ofRun.value)
    }

    @Test
    fun `a flood of map errors becomes one line with a count`() {
        val watched = Watched()

        watched.watch.failed("No connection", 1_000)
        repeat(40) { watched.watch.failed("No connection", 2_000) }
        watched.watch.failed("No connection", 11_500)

        val errors = watched.of(LogKind.MAP_ERROR)

        assertEquals(2, errors.size)
        assertEquals("1", errors[0][Fact.COUNT])
        assertEquals("41", errors[1][Fact.COUNT])
    }

    @Test
    fun `errors that were held back are written with the numbers`() {
        val watched = Watched()

        watched.watch.failed("No connection", 1_000)
        repeat(49) { watched.watch.failed("No connection", 2_000) }
        watched.watch.take()
        watched.watch.take()

        val errors = watched.of(LogKind.MAP_ERROR)

        assertEquals(2, errors.size)
        assertEquals("49", errors[1][Fact.COUNT])
        assertEquals("No connection", errors[1][Fact.WHAT])
    }

    @Test
    fun `watching a frame costs next to nothing`() {
        val watched = Watched()

        watched.watch.moveBegan(fromTouch = true)
        watched.watch.dragBegan()

        val began = System.nanoTime()

        repeat(MANY_FRAMES) { frame ->
            val now = frame * PERIOD

            watched.watch.cameraMoved(now)
            watched.watch.touched(now / NANOS_IN_MILLI)
            watched.watch.pieceFromSaved()
            watched.watch.frameBegan()
            watched.watch.frame(now, now / NANOS_IN_MILLI, frame % 2 == 0, DRAW)
        }

        val each = (System.nanoTime() - began) / MANY_FRAMES

        println("Watching one frame took $each nanoseconds.")

        assertTrue("$each ns a frame", each < MOST_NANOS_A_FRAME)
    }
}
