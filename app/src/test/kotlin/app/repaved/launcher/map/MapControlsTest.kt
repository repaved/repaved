package app.repaved.launcher.map

import org.junit.Assert.assertEquals
import org.junit.Test

// The pair of zoom buttons is two buttons of 69 with 11 between.
private const val PAIR = 149

// These tests place the buttons with the app's own number,
// ZOOM_MIDDLE_DOWN, and check the result against the drawing. So
// moving the buttons in the app fails them.
class MapControlsTest {
    @Test
    fun `the zoom buttons start at 211 on the head unit's screen`() {
        assertEquals(211, topForMiddle(ZOOM_MIDDLE_DOWN, 480, PAIR))
    }

    @Test
    fun `they keep their share of the height on a taller screen`() {
        // 720 times the share is 428.25, less half the pair.
        assertEquals(354, topForMiddle(ZOOM_MIDDLE_DOWN, 720, PAIR))
    }
}
