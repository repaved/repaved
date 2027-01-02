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
// heading below that speed, asking for two headings that agree, and
// holding the place of a car that stands, are ours.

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

// A new heading is taken only when the fix before it suggested one
// no more than this many degrees away. One wild heading turns
// nothing.
private const val HEADING_AGREE_DEGREES = 45.0

// A heading is proven once this many fixes in a row have agreed on
// it. A car that comes to stand goes back to its last proven
// heading, so a heading picked up in the last moments of doubt
// before the stop does not stay for the whole stop.
private const val PROVEN_FIXES = 4

// A car that stands is drawn where it stopped. It is moved only when
// the filter, which averages its fixes, ends up farther from that
// spot than this, in meters, and than this many times the accuracy
// the fix claims. That rescues a car whose first fix was far off.
private const val HOLD_METERS = 15.0

private const val HOLD_ACCURACIES = 3.0

// Below this speed, in meters a second, a fix says that the car
// stands.
private const val STANDING_SPEED = 0.5

private const val MILLISECONDS = 1000.0

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

private const val HALF_TURN = 180.0

private const val FULL_TURN = 360.0

/** A place on the map, in degrees. */
private class RestSpot(
    val latitude: Double,
    val longitude: Double,
)

/** The smallest turn from one heading to another, in degrees. */
private fun turnBetween(
    from: Double,
    to: Double,
): Double = abs((to - from + HALF_TURN).mod(FULL_TURN) - HALF_TURN)

private fun metersBetween(
    from: RestSpot,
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
 * - Whether the car stands or drives is decided from more than one
 *   fix, by `Standstill`. One bad value cannot start the map moving.
 * - A car that stands is drawn at the spot where it stopped, with
 *   the heading it had. Nothing its receiver says moves or turns it
 *   until the car really drives.
 * - While the car drives, the place comes from the position filter,
 *   which skips GPS jumps.
 * - The heading changes only while the car moves faster than a
 *   crawl, and only when two fixes in a row agree on it.
 * - A fix that arrives late, after a newer one, is dropped whole.
 *
 * Give it every fix of one drive, from one source. It is plain math
 * with no Android in it, so a replayed drive can use it too.
 */
class SteadyCar {
    private val filter = PositionFilter()
    private val standstill = Standstill()

    // The last position handed out.
    private var shown: CarPosition? = null

    private var heading: Double? = null

    // The last heading that enough fixes in a row agreed on, and how
    // many fixes in a row have agreed by now.
    private var proven: Double? = null
    private var agreeing = 0

    // Where a standing car is drawn.
    private var rest: RestSpot? = null

    // The heading that the fix before this one suggested, and when.
    private var suggested: Double? = null
    private var suggestedSeconds = 0.0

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

    private fun moves(speed: Double?): Boolean {
        if (speed == null) {
            return false
        }

        return speed >= STANDING_SPEED
    }

    /**
     * The heading that this fix suggests, or null when it suggests
     * none. `speed` and `course` are the fix's own, and null when
     * they are missing or not trusted.
     */
    private fun suggestion(
        trusted: Boolean,
        speed: Double?,
        course: Double?,
    ): Double? {
        if (!trusted) {
            return null
        }

        if (speed != null &&
            speed < HEADING_MIN_SPEED
        ) {
            return null
        }

        if (speed != null &&
            course != null
        ) {
            return course
        }

        // The receiver gave no speed or no heading. The filter works
        // both out from how the place changes.
        if (filter.speed < HEADING_MIN_SPEED) {
            return null
        }

        return filter.course
    }

    /**
     * The heading to show after this fix. A suggestion counts only
     * when the fix before it, a moment ago, suggested nearly the
     * same. Otherwise the last good heading is kept.
     */
    private fun nextHeading(
        seconds: Double,
        now: Double?,
    ): Double? {
        val before = suggested
        val beforeSeconds = suggestedSeconds
        val agreedBefore = agreeing

        suggested = now
        suggestedSeconds = seconds

        // This fix starts the count again, unless it agrees below.
        agreeing = if (now == null) 0 else 1

        if (now == null ||
            before == null
        ) {
            return heading
        }

        if (seconds - beforeSeconds > DRIVING_GAP_SECONDS) {
            return heading
        }

        if (turnBetween(before, now) > HEADING_AGREE_DEGREES) {
            return heading
        }

        agreeing = agreedBefore + 1

        if (agreeing >= PROVEN_FIXES) {
            proven = now
        }

        return now
    }

    /**
     * Where to draw a car that stands: where the filter put it when
     * it came to stand. If the filter, which goes on averaging the
     * fixes, settles far from there, the car goes to where the
     * filter puts it.
     */
    private fun restingSpot(
        filtered: FilteredPlace,
        accuracy: Double,
    ): RestSpot {
        val here = RestSpot(filtered.latitude, filtered.longitude)
        val start = rest ?: return here
        val far = maxOf(HOLD_METERS, accuracy * HOLD_ACCURACIES)

        if (metersBetween(start, filtered) <= far) {
            return start
        }

        return here
    }

    private fun standing(
        fix: CarPosition,
        filtered: FilteredPlace,
        accuracy: Double,
    ): CarPosition {
        val spot = restingSpot(filtered, accuracy)

        rest = spot
        suggested = null
        agreeing = 0
        heading = proven ?: heading

        return CarPosition(
            elapsed = fix.elapsed,
            time = fix.time,
            latitude = spot.latitude,
            longitude = spot.longitude,
            heading = heading,
            speed = 0.0,
            accuracy = filtered.accuracy,
        )
    }

    private fun driving(
        fix: CarPosition,
        filtered: FilteredPlace,
        speed: Double?,
        suggests: Double?,
    ): CarPosition {
        rest = null
        heading = nextHeading(fix.elapsed / MILLISECONDS, suggests)

        return CarPosition(
            elapsed = fix.elapsed,
            time = fix.time,
            latitude = filtered.latitude,
            longitude = filtered.longitude,
            heading = heading,
            speed = speed,
            accuracy = filtered.accuracy,
        )
    }

    /** Takes one raw fix and returns the steady position. */
    fun take(fix: CarPosition): CarPosition {
        val before = shown

        // A fix that is no newer than the last one arrived late. It
        // says nothing about where the car is now, so nothing of it
        // is used, not its place and not its heading.
        if (before != null &&
            fix.elapsed <= before.elapsed
        ) {
            return before
        }

        val seconds = fix.elapsed / MILLISECONDS
        val accuracy = fix.accuracy ?: DEFAULT_ACCURACY

        val driving = clearlyDriving(seconds, fix)

        val trusted =
            driving ||
                accuracy <= TRUST_ACCURACY

        val trustedSpeed = fix.speed.takeIf { trusted }
        val trustedCourse = fix.heading.takeIf { trusted }

        val stands =
            standstill.take(
                Reading(
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    speed = trustedSpeed,
                    heading = trustedCourse,
                    reportedSpeed = fix.speed,
                    accuracy = accuracy,
                ),
            )

        // The car drives, and the fix says that it stands. Then the
        // fix's speed is wrong, and its heading with it. The filter
        // works both out from how the place changes.
        val believed = moves(trustedSpeed)
        val speed = trustedSpeed.takeIf { believed }
        val course = trustedCourse.takeIf { believed }

        // A car that stands has no speed and no heading worth
        // hearing. The filter is told so, and it then averages the
        // fixes and takes no leap.
        val filtered =
            filter.update(
                fixLatitude = fix.latitude,
                fixLongitude = fix.longitude,
                seconds = seconds,
                accuracy = fix.accuracy,
                speed = if (stands) 0.0 else speed,
                heading = if (stands) null else course,
                still = stands,
            )

        val steady =
            if (stands) {
                standing(fix, filtered, accuracy)
            } else {
                val suggests = suggestion(trusted, speed, course)

                driving(fix, filtered, speed, suggests)
            }

        shown = steady

        return steady
    }
}
