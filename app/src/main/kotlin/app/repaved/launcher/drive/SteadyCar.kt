// The rule for which fixes to trust, and its numbers, come from Vela,
// https://github.com/PimpinPumpkin/Vela, commit
// e61b1885e45f95aaa4cc4ade74ac26900eb42829, in these files under
// core/src/main/java/app/vela/core/location/:
//
// - DotFix.kt: a wide fix's speed and heading count only for a car
//   that is clearly driving (vehicleRun and its limits).
// - StartFix.kt: a heading counts only at 3 meters a second or more.
//
// Vela is free software under the GNU General Public License,
// version 3, and so is Repaved. See LICENSE at the top of this repo.
//
// The code is rewritten for our own position record. Holding the
// heading below that speed, and holding the place of a stopped car,
// are ours.

package app.repaved.launcher.drive

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

// A fix wider than this, in meters, has a speed and a heading that
// mean nothing, unless the car is clearly driving.
private const val TRUST_ACCURACY = 20.0

private const val DEFAULT_ACCURACY = 10.0

// "Clearly driving" is this speed or more, in meters a second, on two
// fixes no more than this many seconds apart, with headings no more
// than this many degrees apart.
private const val DRIVING_SPEED = 4.0

private const val DRIVING_GAP_SECONDS = 3.0

private const val DRIVING_TURN_DEGREES = 60.0

// Below this speed, in meters a second, a heading is mostly noise,
// so the last good one is kept. It is about 11 km/h, or 7 mph.
private const val HEADING_MIN_SPEED = 3.0

// Below this speed the receiver says the car is stopped.
private const val STOPPED_SPEED = 0.5

// A stopped car stays exactly where it stopped, unless the filter
// moves it farther than this, in meters.
private const val HOLD_RADIUS = 3.0

private const val MILLISECONDS = 1000.0

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

private const val HALF_TURN = 180.0

private const val FULL_TURN = 360.0

/** The smallest turn from one heading to another, in degrees. */
private fun turnBetween(
    from: Double,
    to: Double,
): Double = abs((to - from + HALF_TURN).mod(FULL_TURN) - HALF_TURN)

private fun metersBetween(
    from: FilteredPlace,
    to: FilteredPlace,
): Double {
    val east =
        (to.longitude - from.longitude) *
            METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(from.latitude))

    val north = (to.latitude - from.latitude) * METERS_PER_DEGREE_NORTH

    return sqrt(east * east + north * north)
}

/**
 * Turns raw GPS fixes into a position that a map can follow without
 * jumping, creeping or spinning.
 *
 * - The place comes from the position filter, which skips GPS jumps.
 * - The heading changes only while the car moves faster than a crawl.
 *   Slower than that, and while stopped, the last good heading is
 *   kept, so a parked car never spins the map.
 * - A stopped car is held at the spot where it stopped.
 *
 * Give it every fix in order, from one drive. It is plain math with
 * no Android in it, so a replayed drive can use it too.
 */
class SteadyCar {
    private val filter = PositionFilter()

    private var heading: Double? = null
    private var held: FilteredPlace? = null

    // The last fix that read a driving speed: when, and which way.
    private var drivingSeconds: Double? = null
    private var drivingHeading: Double? = null

    /**
     * True when this fix and the one before it both read a driving
     * speed, close together in time and going the same way. Scatter
     * from a parked car never keeps that up.
     */
    private fun clearlyDriving(
        seconds: Double,
        fix: CarPosition,
    ): Boolean {
        val lastSeconds = drivingSeconds
        val lastHeading = drivingHeading
        val speed = fix.speed

        if (speed == null ||
            speed < DRIVING_SPEED
        ) {
            drivingSeconds = null
            drivingHeading = null

            return false
        }

        drivingSeconds = seconds
        drivingHeading = fix.heading

        if (lastSeconds == null) {
            return false
        }

        if (seconds - lastSeconds !in 0.0..DRIVING_GAP_SECONDS) {
            return false
        }

        // With a heading missing, the speed alone has to do.
        val heading = fix.heading ?: return true
        val before = lastHeading ?: return true

        return turnBetween(before, heading) <= DRIVING_TURN_DEGREES
    }

    /**
     * The heading to show after this fix. `speed` and `course` are the
     * fix's own, and null when they are missing or not trusted.
     */
    private fun nextHeading(
        trusted: Boolean,
        speed: Double?,
        course: Double?,
    ): Double? {
        if (!trusted) {
            return heading
        }

        if (speed != null &&
            speed < HEADING_MIN_SPEED
        ) {
            return heading
        }

        if (speed != null &&
            course != null
        ) {
            return course
        }

        // The receiver gave no speed or no heading. The filter works
        // both out from how the place changes.
        if (filter.speed < HEADING_MIN_SPEED) {
            return heading
        }

        return filter.course ?: heading
    }

    /**
     * Where to show the car. A stopped car stays where it first
     * stopped while the filter's small corrections come in.
     */
    private fun nextPlace(
        place: FilteredPlace,
        speed: Double?,
    ): FilteredPlace {
        if (speed == null ||
            speed >= STOPPED_SPEED
        ) {
            held = null

            return place
        }

        val spot = held

        if (spot != null &&
            metersBetween(spot, place) <= HOLD_RADIUS
        ) {
            return spot
        }

        held = place

        return place
    }

    /** Takes one raw fix and returns the steady position. */
    fun take(fix: CarPosition): CarPosition {
        val seconds = fix.elapsed / MILLISECONDS
        val accuracy = fix.accuracy ?: DEFAULT_ACCURACY

        val driving = clearlyDriving(seconds, fix)

        val trusted =
            driving ||
                accuracy <= TRUST_ACCURACY

        val speed = fix.speed.takeIf { trusted }
        val course = fix.heading.takeIf { trusted }

        val filtered =
            filter.update(
                fixLatitude = fix.latitude,
                fixLongitude = fix.longitude,
                seconds = seconds,
                accuracy = fix.accuracy,
                speed = speed,
                heading = course,
            )

        heading = nextHeading(trusted, speed, course)

        val place = nextPlace(filtered, speed)

        return CarPosition(
            elapsed = fix.elapsed,
            time = fix.time,
            latitude = place.latitude,
            longitude = place.longitude,
            heading = heading,
            speed = speed,
            accuracy = place.accuracy,
        )
    }
}
