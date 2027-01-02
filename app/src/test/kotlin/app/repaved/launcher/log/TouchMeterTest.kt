package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Test

class TouchMeterTest {
    @Test
    fun `it times a touch until the frame that shows it`() {
        val meter = TouchMeter()

        meter.dragBegan()
        meter.touched(1_000)
        meter.shown(1_038)

        assertEquals(38, meter.all.middle())
        assertEquals(1, meter.all.total)
    }

    @Test
    fun `the oldest touch that was not shown is the one timed`() {
        val meter = TouchMeter()

        meter.dragBegan()
        meter.touched(1_000)
        meter.touched(1_016)
        meter.touched(1_032)
        meter.shown(1_050)

        assertEquals(50, meter.all.worst)
        assertEquals(1, meter.all.total)
    }

    @Test
    fun `a frame with no touch before it times nothing`() {
        val meter = TouchMeter()

        meter.dragBegan()
        meter.shown(1_050)
        meter.touched(1_060)
        meter.shown(1_080)
        meter.shown(1_096)

        assertEquals(1, meter.all.total)
        assertEquals(20, meter.all.worst)
    }

    @Test
    fun `the first answer of each drag is kept apart`() {
        val meter = TouchMeter()

        meter.dragBegan()
        meter.touched(1_000)
        meter.shown(1_090)
        meter.touched(1_100)
        meter.shown(1_130)
        meter.dragEnded()

        meter.dragBegan()
        meter.touched(5_000)
        meter.shown(5_070)

        assertEquals(3, meter.all.total)
        assertEquals(2, meter.first.total)
        assertEquals("70:1,90:1", meter.first.write())
    }

    @Test
    fun `a touch that was never shown is dropped when the finger lifts`() {
        val meter = TouchMeter()

        meter.dragBegan()
        meter.touched(1_000)
        meter.dragEnded()
        meter.shown(9_000)

        assertEquals(0, meter.all.total)
    }

    @Test
    fun `taking the numbers starts the count again`() {
        val meter = TouchMeter()

        meter.dragBegan()
        meter.touched(1_000)
        meter.shown(1_038)

        val (all, first) = meter.take()

        assertEquals(1, all.total)
        assertEquals(1, first.total)
        assertEquals(0, meter.all.total)
        assertEquals(0, meter.first.total)
    }
}
