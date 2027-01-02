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

    @Test
    fun `one screen pixel covers about half a meter in Berlin`() {
        val view = followView(CarPlace(52.5163, 13.3777, 0.0), 0.0)

        // At zoom 17.1 and 52.5 degrees north, one of the map's own
        // pixels covers 0.34 meters. A screen pixel is 0.67 of one.
        assertEquals(0.34, metersPerScreenPixel(view, 1f), 0.01)
        assertEquals(0.51, metersPerScreenPixel(view, 0.67f), 0.01)
    }

    @Test
    fun `a place just behind the car is drawn and one far behind is not`() {
        // The camera looks at the car and faces north.
        val view = followView(CarPlace(52.5163, 13.3777, 0.0), 0.0)
        val perPixel = metersPerScreenPixel(view, MAP_SCALE)
        val degreesPerMeter = 1.0 / 110_540.0

        // The bottom edge of a screen 480 high is about 0.36 heights
        // behind the car. That is on the screen, so it is drawn.
        val atEdge = 52.5163 - 480 * 0.36 * perPixel * degreesPerMeter

        assertFalse(liesBehindCamera(view, atEdge, 13.3777, 480f, MAP_SCALE))

        // A whole height behind is near the camera itself.
        val far = 52.5163 - 480 * 1.0 * perPixel * degreesPerMeter

        assertTrue(liesBehindCamera(view, far, 13.3777, 480f, MAP_SCALE))
    }

    @Test
    fun `a place far ahead or to the side is never called behind`() {
        val view = followView(CarPlace(52.5163, 13.3777, 90.0), 0.0)

        // The camera faces east. Two kilometers east is ahead, and
        // two kilometers north is to the side.
        assertFalse(liesBehindCamera(view, 52.5163, 13.4072, 480f, MAP_SCALE))
        assertFalse(liesBehindCamera(view, 52.5344, 13.3777, 480f, MAP_SCALE))

        // Two kilometers west is behind.
        assertTrue(liesBehindCamera(view, 52.5163, 13.3482, 480f, MAP_SCALE))
    }
}
