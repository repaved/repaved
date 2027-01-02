package app.repaved.launcher.drive

/**
 * One moment of a drive: when, where, which way and how fast. GPS, a
 * replayed drive and a fixed spot all hand the map this same thing.
 *
 * - `time` is in milliseconds since the start of 1970, in UTC.
 * - `heading` is in degrees clockwise from north, from 0 up to 360.
 * - `speed` is in meters a second.
 * - `accuracy` is how far off the place may be, in meters.
 *
 * A spot that was typed in and never measured has a time, speed and
 * accuracy of 0.
 */
data class CarPosition(
    val time: Long,
    val latitude: Double,
    val longitude: Double,
    val heading: Double,
    val speed: Double,
    val accuracy: Double,
)
