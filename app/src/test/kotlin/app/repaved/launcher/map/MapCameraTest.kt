package app.repaved.launcher.map

import app.repaved.launcher.drive.START_POSITION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `the car on the screen is where the padding puts it`() {
        val unit = mapPadding(UNIT_HEIGHT, UNIT_DENSITY, false)
        val wide = mapPadding(WIDE_HEIGHT, UNIT_DENSITY, false)

        val onUnit = carOnScreen(1280f, 480f, unit)
        val onWide = carOnScreen(1920f, 720f, wide)

        assertEquals(543.5f, onUnit.x, 0.5f)
        assertEquals(350f, onUnit.y, 0.5f)
        assertEquals(863.5f, onWide.x, 0.5f)
        assertEquals(525f, onWide.y, 0.5f)
    }

    @Test
    fun `the view that follows the car faces the way it heads`() {
        val car = CarPlace(52.5163, 13.3777, heading = 90.0)

        val view = followView(car, facing = 200.0)

        assertEquals(52.5163, view.latitude, 0.0)
        assertEquals(13.3777, view.longitude, 0.0)
        assertEquals(MAP_ZOOM, view.zoom, 0.0)
        assertEquals(MAP_TILT, view.tilt, 0.0)
        assertEquals(90.0, view.bearing, 0.0)
    }

    @Test
    fun `with no heading the map keeps the way it faces`() {
        val car = CarPlace(52.5163, 13.3777, heading = null)

        val view = followView(car, facing = 200.0)

        assertEquals(200.0, view.bearing, 0.0)
    }

    @Test
    fun `with no car the map rests on the start spot facing north`() {
        val view = restView()

        assertEquals(START_POSITION.latitude, view.latitude, 0.0)
        assertEquals(START_POSITION.longitude, view.longitude, 0.0)
        assertEquals(MAP_ZOOM, view.zoom, 0.0)
        assertEquals(0.0, view.bearing, 0.0)
    }

    @Test
    fun `Recenter glides back from nearby and jumps from far away`() {
        val car = followView(CarPlace(52.5163, 13.3777, 0.0), 0.0)

        // A few streets away, and then in another town.
        val near = car.copy(latitude = 52.5263)
        val far = car.copy(latitude = 52.6163)

        assertTrue(closeEnoughToGlide(near, car))
        assertFalse(closeEnoughToGlide(far, car))
    }
}
