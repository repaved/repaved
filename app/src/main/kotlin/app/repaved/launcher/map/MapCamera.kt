package app.repaved.launcher.map

import app.repaved.launcher.look.Sizes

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
