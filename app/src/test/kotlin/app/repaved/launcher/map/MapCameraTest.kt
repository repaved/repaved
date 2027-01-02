package app.repaved.launcher.map

import org.junit.Assert.assertEquals
import org.junit.Test

private const val CLOSE_ENOUGH = 0.5

// The head unit's screen, where one dp is one pixel.
private const val UNIT_WIDTH = 1280

private const val UNIT_HEIGHT = 480

private const val UNIT_DENSITY = 1f

// The other common size, at the same density.
private const val WIDE_WIDTH = 1920

private const val WIDE_HEIGHT = 720

private fun carAcross(
    width: Int,
    padding: MapPadding,
): Double = padding.left + (width - padding.left - padding.right) / 2

private fun carDown(
    height: Int,
    padding: MapPadding,
): Double = padding.top + (height - padding.top - padding.bottom) / 2

class MapCameraTest {
    @Test
    fun `the car sits where the drawing puts it at 1280x480`() {
        val padding = mapPadding(UNIT_HEIGHT, UNIT_DENSITY, false)

        assertEquals(543.0, carAcross(UNIT_WIDTH, padding), CLOSE_ENOUGH)
        assertEquals(350.0, carDown(UNIT_HEIGHT, padding), CLOSE_ENOUGH)
    }

    @Test
    fun `a driver on the right trades the two sides`() {
        val left = mapPadding(UNIT_HEIGHT, UNIT_DENSITY, false)
        val right = mapPadding(UNIT_HEIGHT, UNIT_DENSITY, true)

        assertEquals(left.left, right.right, 0.0)
        assertEquals(left.right, right.left, 0.0)
        assertEquals(left.top, right.top, 0.0)
        assertEquals(737.0, carAcross(UNIT_WIDTH, right), CLOSE_ENOUGH)
    }

    @Test
    fun `a wider screen gives its extra room to the map`() {
        val unit = mapPadding(UNIT_HEIGHT, UNIT_DENSITY, false)
        val wide = mapPadding(WIDE_HEIGHT, UNIT_DENSITY, false)

        assertEquals(unit.left, wide.left, 0.0)
        assertEquals(unit.right, wide.right, 0.0)
        assertEquals(863.5, carAcross(WIDE_WIDTH, wide), CLOSE_ENOUGH)
        assertEquals(525.0, carDown(WIDE_HEIGHT, wide), CLOSE_ENOUGH)
    }

    @Test
    fun `a denser screen keeps the same room in dp`() {
        val padding = mapPadding(UNIT_HEIGHT * 2, UNIT_DENSITY * 2, false)

        assertEquals(214.0, padding.left, 0.0)
        assertEquals(600.0, padding.right, 0.0)
        assertEquals(440.0, padding.top, 0.0)
    }
}
