package app.repaved.launcher.drive

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private const val LATITUDE_LIMIT = 90.0

private const val LONGITUDE_LIMIT = 180.0

private const val FULL_TURN = 360.0

private const val PARTS_OF_A_SPOT = 2

/**
 * Downtown Naples, Florida, on U.S. 41 and heading north. The map shows
 * this spot until GPS and replay arrive. It is a public city center on
 * purpose. Never put a place where someone tests or lives in this file.
 */
val START_POSITION =
    CarPosition(
        elapsed = 0,
        time = null,
        latitude = 26.14640,
        longitude = -81.79540,
        heading = 0.0,
        speed = null,
        accuracy = null,
    )

/**
 * Reads a heading typed in degrees, and brings it into one full turn.
 * It returns null when the text is missing or is not a number.
 */
private fun headingFrom(text: String?): Double? {
    val degrees = text?.trim()?.toDoubleOrNull() ?: return null

    if (!degrees.isFinite()) {
        return null
    }

    return degrees.mod(FULL_TURN)
}

/**
 * Reads a spot typed as "latitude,longitude", with the heading in
 * degrees beside it. Test builds use it to look at another city. It
 * returns null when the text is missing or is not a place on Earth.
 *
 * A typed spot was never measured. It has no clock time, speed or
 * accuracy, and it has a heading only when one was typed.
 */
fun carPositionFrom(
    spot: String?,
    heading: String?,
): CarPosition? {
    if (spot == null) {
        return null
    }

    val parts = spot.split(",").map { it.trim().toDoubleOrNull() }

    if (parts.size != PARTS_OF_A_SPOT) {
        return null
    }

    val latitude = parts[0] ?: return null
    val longitude = parts[1] ?: return null

    if (latitude !in -LATITUDE_LIMIT..LATITUDE_LIMIT) {
        return null
    }

    if (longitude !in -LONGITUDE_LIMIT..LONGITUDE_LIMIT) {
        return null
    }

    return CarPosition(
        elapsed = 0,
        time = null,
        latitude = latitude,
        longitude = longitude,
        heading = headingFrom(heading),
        speed = null,
        accuracy = null,
    )
}

/**
 * A car that never moves. The map reads this until GPS and replay
 * arrive, and tests can keep using it after that.
 */
class FixedSpot(
    spot: CarPosition,
) : CarPositionSource {
    override val positions: StateFlow<CarPosition?> = MutableStateFlow(spot)
}
