package app.repaved.launcher.drive

/**
 * One moment of a drive: when, where, which way and how fast. GPS, a
 * replayed drive and a fixed spot all hand the map this same thing.
 *
 * It carries two times, because each is good for one thing only.
 *
 * - `elapsed` is in milliseconds since the unit started. It counts
 *   evenly and never jumps, so use it for all math: filters, speeds
 *   and the timing of a replay. It means nothing after a restart.
 * - `time` is the clock time, in milliseconds since the start of 1970
 *   in UTC. Use it to name a drive and to show to people. Never do
 *   math with it, because a clock can be wrong and can be set while
 *   the car is moving. It is null when no clock time is known.
 *
 * The rest says what was measured. Null means that it was not. Never
 * use 0 for that: a heading of 0 is north, and a speed of 0 is a car
 * that stands still.
 *
 * - `heading` is in degrees clockwise from north, from 0 up to 360.
 * - `speed` is in meters a second.
 * - `accuracy` is how far off the place may be, in meters.
 */
data class CarPosition(
    val elapsed: Long,
    val time: Long?,
    val latitude: Double,
    val longitude: Double,
    val heading: Double?,
    val speed: Double?,
    val accuracy: Double?,
)
