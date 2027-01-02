package app.repaved.launcher.drive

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
        latitude = 26.14640,
        longitude = -81.79540,
        heading = 0.0,
    )

/**
 * Where the car is and which way it points. The heading is in degrees
 * clockwise from north.
 */
data class CarPosition(
    val latitude: Double,
    val longitude: Double,
    val heading: Double,
)

/**
 * Reads a spot typed as "latitude,longitude", with the heading in
 * degrees beside it. Test builds use it to look at another city. It
 * returns null when the text is missing or is not a place on Earth.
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

    val degrees = heading?.trim()?.toDoubleOrNull() ?: 0.0

    if (!degrees.isFinite()) {
        return null
    }

    return CarPosition(latitude, longitude, degrees.mod(FULL_TURN))
}
