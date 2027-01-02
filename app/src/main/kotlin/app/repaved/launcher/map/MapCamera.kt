package app.repaved.launcher.map

import app.repaved.launcher.drive.START_POSITION
import app.repaved.launcher.look.Sizes
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** How close the map is. It comes from the map lab. */
const val MAP_ZOOM = 17.1

/** How far the map leans back, in degrees. */
const val MAP_TILT = 52.0

/**
 * How large the map draws for each dp. The lab drew at 1920x720 and
 * shrank the picture by a third, and this matches it.
 */
const val MAP_SCALE = 0.67f

// The car sits in the middle of what is left after padding. These
// numbers are in dp and come from the drawings at 1280x480, where the
// car is 543 across and 350 down.

// The room at the sides is in look, because the bar and the cards
// do not grow on a wider screen.

// The car keeps the same share of the height on a taller screen, so
// the road ahead gets the extra room.
private const val TOP_PADDING_SHARE = 220.0 / 480.0

// The camera floats behind the spot that it looks at, by more than
// the height of the screen. A place behind the camera has no point
// on the screen that means anything, and MapLibre may still hand one
// out. The bottom edge of the screen is only about a third of a
// height behind that spot. So a place that lies farther behind it
// than this share of the height is not drawn. It would not be on
// the screen anyway.
private const val BEHIND_SHARE = 0.75

// How many meters one of the map's own pixels covers at zoom 0, at
// the equator. MapLibre's tiles are 512 pixels wide.
private const val METERS_PER_PIXEL_AT_ZOOM_0 = 78_271.517

// Each zoom level doubles the size of everything.
private const val ZOOM_BASE = 2.0

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

// Recenter glides back to the car when the car is closer than this,
// in meters. From farther away the map goes straight there, so it
// does not fly across a whole town.
private const val RETURN_GLIDE_METERS = 3000.0

/** Room kept clear at each edge of the map, in pixels. */
data class MapPadding(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
)

/**
 * The padding that puts the car in its place. The bar sits on the
 * driver's side and the cards on the other, so a driver on the right
 * trades the two sides.
 */
fun mapPadding(
    heightPixels: Int,
    density: Float,
    driverOnRight: Boolean,
): MapPadding {
    val barSide = (Sizes.mapBarSide.value * density).toDouble()
    val cardSide = (Sizes.mapCardSide.value * density).toDouble()
    val top = heightPixels * TOP_PADDING_SHARE

    if (driverOnRight) {
        return MapPadding(cardSide, top, barSide, 0.0)
    }

    return MapPadding(barSide, top, cardSide, 0.0)
}

/** A point on the screen, in pixels from its top left corner. */
data class ScreenPoint(
    val x: Float,
    val y: Float,
)

/**
 * Where the car sits on the screen while the map follows it: in the
 * middle of the room that the padding leaves.
 */
fun carOnScreen(
    widthPixels: Float,
    heightPixels: Float,
    padding: MapPadding,
): ScreenPoint {
    val across = (widthPixels - padding.left - padding.right) / 2
    val down = (heightPixels - padding.top - padding.bottom) / 2

    return ScreenPoint(
        x = (padding.left + across).toFloat(),
        y = (padding.top + down).toFloat(),
    )
}

/**
 * What the camera looks at: a place, how close, how far it leans
 * back and which way is up, in degrees clockwise from north.
 */
data class CameraView(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
    val tilt: Double,
    val bearing: Double,
)

/**
 * The view that follows the car: on the car, tilted, and turned the
 * way the car heads. While the heading is not known, the map keeps
 * `facing`, the way it already faces.
 */
fun followView(
    car: CarPlace,
    facing: Double,
): CameraView =
    CameraView(
        latitude = car.latitude,
        longitude = car.longitude,
        zoom = MAP_ZOOM,
        tilt = MAP_TILT,
        bearing = car.heading ?: facing,
    )

/**
 * The view while nobody knows where the car is: the start spot, a
 * public city center, facing north. No car is drawn on it.
 */
fun restView(): CameraView =
    CameraView(
        latitude = START_POSITION.latitude,
        longitude = START_POSITION.longitude,
        zoom = MAP_ZOOM,
        tilt = MAP_TILT,
        bearing = 0.0,
    )

/** Whether Recenter may glide between two views, or must jump. */
fun closeEnoughToGlide(
    from: CameraView,
    to: CameraView,
): Boolean {
    val meters =
        metersBetween(
            from.latitude,
            from.longitude,
            to.latitude,
            to.longitude,
        )

    return meters <= RETURN_GLIDE_METERS
}

/**
 * How many meters one pixel of the screen covers, at the spot the
 * camera looks at. `scale` is how many screen pixels one of the
 * map's own pixels takes.
 */
fun metersPerScreenPixel(
    view: CameraView,
    scale: Float,
): Double {
    val atEquator = METERS_PER_PIXEL_AT_ZOOM_0 / ZOOM_BASE.pow(view.zoom)

    return atEquator * cos(Math.toRadians(view.latitude)) / scale
}

/**
 * Whether a place lies too far behind the spot that the camera looks
 * at to be drawn. After a drag, the car can be anywhere, and this
 * is asked before MapLibre is asked for its point on the screen. It
 * is plain math, so it costs nothing on a frame.
 */
fun liesBehindCamera(
    view: CameraView,
    latitude: Double,
    longitude: Double,
    heightPixels: Float,
    scale: Float,
): Boolean {
    val east =
        (longitude - view.longitude) *
            METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(view.latitude))

    val north = (latitude - view.latitude) * METERS_PER_DEGREE_NORTH

    // How far the place lies in the direction the camera faces.
    val facing = Math.toRadians(view.bearing)
    val ahead = east * sin(facing) + north * cos(facing)

    val limit =
        heightPixels * BEHIND_SHARE * metersPerScreenPixel(view, scale)

    return ahead < -limit
}
