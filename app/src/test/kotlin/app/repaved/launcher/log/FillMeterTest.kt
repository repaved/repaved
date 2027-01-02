package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FillMeterTest {
    @Test
    fun `a map that is complete all along fills nothing`() {
        val meter = FillMeter()

        assertNull(meter.frame(1_000, complete = true))
        assertNull(meter.frame(1_016, complete = true))
    }

    @Test
    fun `it times from the first gap to the next complete frame`() {
        val meter = FillMeter()

        assertNull(meter.frame(1_000, complete = false))
        assertNull(meter.frame(1_500, complete = false))

        val fill = meter.frame(2_200, complete = true)

        assertEquals(1_200L, fill?.millis)
    }

    @Test
    fun `an empty cache means every piece was downloaded`() {
        val meter = FillMeter()

        meter.frame(1_000, complete = false)
        repeat(14) { meter.pieceFromInternet() }

        val fill = meter.frame(3_000, complete = true)

        assertEquals(14, fill?.fromInternet)
        assertEquals(0, fill?.fromSaved)
        assertEquals(FillFrom.INTERNET, fill?.from)
    }

    @Test
    fun `a full cache means every piece was on the unit`() {
        val meter = FillMeter()

        meter.frame(1_000, complete = false)
        repeat(16) { meter.pieceFromSaved() }

        val fill = meter.frame(1_300, complete = true)

        assertEquals(FillFrom.SAVED, fill?.from)
        assertEquals(16, fill?.fromSaved)
    }

    @Test
    fun `some of each is told apart from both`() {
        val meter = FillMeter()

        meter.frame(1_000, complete = false)
        meter.pieceFromSaved()
        meter.pieceFromInternet()
        meter.pieceFailed()

        val fill = meter.frame(1_900, complete = true)

        assertEquals(FillFrom.BOTH, fill?.from)
        assertEquals(1, fill?.failed)
    }

    @Test
    fun `a gap that needed no new piece is told apart too`() {
        val meter = FillMeter()

        meter.frame(1_000, complete = false)

        assertEquals(
            FillFrom.MEMORY,
            meter.frame(1_040, complete = true)?.from,
        )
    }

    @Test
    fun `time away from the screen is not time to fill`() {
        val meter = FillMeter()

        meter.frame(1_000, complete = false)
        meter.pieceFromInternet()

        // The driver opens another app for twenty minutes.
        meter.rest()

        assertNull(meter.frame(1_201_000, complete = true))

        meter.frame(1_202_000, complete = false)

        val fill = meter.frame(1_202_300, complete = true)

        assertEquals(300L, fill?.millis)
        assertEquals(0, fill?.fromInternet)
    }

    @Test
    fun `each fill counts only its own pieces`() {
        val meter = FillMeter()

        meter.frame(1_000, complete = false)
        repeat(5) { meter.pieceFromInternet() }
        meter.frame(2_000, complete = true)

        meter.frame(9_000, complete = false)
        meter.pieceFromSaved()

        val second = meter.frame(9_100, complete = true)

        assertEquals(0, second?.fromInternet)
        assertEquals(1, second?.fromSaved)
        assertEquals(100L, second?.millis)
    }
}
