// This file is a port of PositionFilter.kt from Vela,
// https://github.com/PimpinPumpkin/Vela, at
// core/src/main/java/app/vela/core/location/PositionFilter.kt,
// commit e61b1885e45f95aaa4cc4ade74ac26900eb42829.
//
// Vela is free software under the GNU General Public License,
// version 3, and so is Repaved. See LICENSE at the top of this repo.
//
// The math and the tuning are Vela's. What changed here:
//
// - Only the car's tuning is kept. Walking, cycling and steps are out.
// - The dials that Vela can tune from a server are out.
// - Vela also reads how sure the receiver is of its speed and of its
//   heading. Our position record does not carry those, so the filter
//   uses Vela's defaults for both, and the rule for a receiver that
//   "lost its grip" is out.
// - It also hands out the car's speed and course as the model sees
//   them.
// - A fix that is older than the newest one is never taken. Vela
//   starts the model over on a fix more than a second old, which put
//   the car back where that fix was.
// - When the unit stops being at rest, the model lets the next fixes
//   place it, as it does when the car comes to a stop.
// - The code is laid out in this repo's style.
//
// Two numbers come from another file of Vela's at the same commit,
// core/src/main/java/app/vela/core/location/Stillness.kt: a fix wider
// than 30 meters from a car slower than 3 meters a second tells no
// heading.

package app.repaved.launcher.drive

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Under this speed, in meters a second, the receiver says the car is
// stopped.
private const val REST_SPEED = 0.5

// A fix this unlikely is not taken. It is the 99.9% cut of a
// chi-square test with two degrees of freedom.
private const val GATE = 13.8

// How many fixes in a row may disagree with the model, while the car
// moves, before the model gives way to them.
private const val MAX_REJECTED = 2

// The same while the receiver says the car is stopped. That is about
// 20 seconds of fixes that all disagree.
private const val MAX_REJECTED_STOPPED = 20

// For this many seconds after it starts, the model gives way as if
// the car were moving. A bad first fix in a garage must not pin it.
private const val WARMUP_SECONDS = 30.0

// The most a car's speed changes in one second, in meters a second
// squared, braking or turning hard.
private const val MAX_ACCELERATION = 8.0

// After a gap longer than this, in seconds, the model starts over
// from the next fix.
private const val RESEED_SECONDS = 120.0

// How hard the model lets the speed change: moving, stopped by the
// receiver's word alone, and stopped with the unit at rest as well.
private const val NOISE_MOVING = 4.0

private const val NOISE_STOPPED = 0.2

private const val NOISE_AT_REST = 0.02

// Android's accuracy is the radius that holds the true place 68% of
// the time. For an even spread that is about 1.5 standard deviations.
private const val ACCURACY_TO_SIGMA = 1.5

private const val DEFAULT_ACCURACY = 10.0

private const val MIN_ACCURACY = 3.0

private const val MAX_ACCURACY = 200.0

// How far off a receiver's speed is taken to be, in meters a second,
// and its heading, in degrees.
private const val SPEED_ERROR = 0.5

private const val HEADING_ERROR_DEGREES = 8.0

// The error across the car's course stays between these two.
private const val MIN_CROSS_ERROR = 0.2

private const val MAX_CROSS_ERROR = 6.0

// A fix wider than this, in meters, from a car slower than the speed
// below, says nothing about its heading.
private const val HEADING_TRUST_ACCURACY = 30.0

private const val HEADING_TRUST_SPEED = 3.0

// How unsure the model is of its speed when the first fix has none,
// and how much doubt it adds to a speed that the first fix did give.
private const val SEED_SPEED_VARIANCE = 25.0

private const val SEED_SPEED_SLACK = 1.0

// A change of speed is a glitch when it is larger than a car can
// manage, plus this many times the speed's own error. This many
// glitches in a row are believed.
private const val GLITCH_ERRORS = 3

private const val GLITCHES_BELIEVED = 2

// How sure the model is that a car at rest has no speed.
private const val AT_REST_SPEED_SIGMA = 0.05

// GPS errors run on from one fix to the next, so the model never
// claims to know the place better than one meter.
private const val PLACE_VARIANCE_FLOOR = 1.0

// Under this speed, in meters a second, the model has no course.
private const val COURSE_MIN_SPEED = 0.3

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

private const val FULL_TURN = 360.0

// The model keeps four numbers: east, north, speed east and speed
// north. Its doubts about them are a table of four rows and columns.
private const val STATES = 4

private const val PLACE = 0

private const val SPEED = 2

private fun metersPerDegreeEast(latitude: Double): Double =
    METERS_PER_DEGREE_EAST_AT_EQUATOR * cos(Math.toRadians(latitude))

private fun square(value: Double): Double = value * value

/**
 * A measurement of two of the model's numbers: the two values, and
 * the table of four that says how far off they may be.
 */
private class Measured(
    val values: DoubleArray,
    val doubt: DoubleArray,
)

/**
 * Where the model puts the car after one fix. `taken` is false when
 * the fix was not believed. `accuracy` is in meters, as Android
 * reports one.
 */
data class FilteredPlace(
    val latitude: Double,
    val longitude: Double,
    val taken: Boolean,
    val accuracy: Double,
)

/**
 * A steady position from GPS fixes. It is a Kalman filter over place
 * and speed. Each fix brings its place, weighted by the accuracy that
 * the fix reports, and its speed and heading, which a receiver
 * measures far better than it measures where it is.
 *
 * What that buys over the raw fix:
 *
 * - A fix that leaps away from where the motion says the car is, such
 *   as a reflection off a building, is not taken.
 * - While the receiver says the car is stopped, a leap is not taken
 *   for about 20 seconds, so a car parked between tall buildings
 *   stays put.
 * - A fix with nothing against it moves the position at once, so the
 *   map does not lag the way a simple average does.
 * - After a gap, such as a tunnel, the model's doubt has grown with
 *   the gap, and the first fix back is taken.
 * - While moving, a few fixes in a row that all disagree move the
 *   model to the last one. A model that is wrong cannot hold out
 *   against the GPS for long.
 *
 * It is plain math with no Android in it. Times are in seconds on a
 * clock that never jumps, distances in meters, speeds in meters a
 * second.
 */
class PositionFilter {
    private var latitude = 0.0
    private var longitude = 0.0
    private var speedEast = 0.0
    private var speedNorth = 0.0

    // The model's doubt, four rows of four.
    private val doubt = DoubleArray(STATES * STATES)

    private var lastSeconds = 0.0
    private var startedSeconds = 0.0
    private var rejected = 0
    private var speedRejected = 0
    private var wasStopped = false
    private var wasStill = false
    private var started = false

    /** The model's speed, in meters a second. */
    val speed: Double
        get() = sqrt(square(speedEast) + square(speedNorth))

    /**
     * The way the model says the car is going, in degrees clockwise
     * from north. It is null while the model is too slow to tell.
     */
    val course: Double?
        get() {
            if (!started) {
                return null
            }

            if (speed < COURSE_MIN_SPEED) {
                return null
            }

            val degrees = Math.toDegrees(atan2(speedEast, speedNorth))

            return degrees.mod(FULL_TURN)
        }

    private fun at(
        row: Int,
        column: Int,
    ): Int = row * STATES + column

    private fun placeSigma(): Double =
        sqrt((doubt[at(0, 0)] + doubt[at(1, 1)]) / 2)

    private fun result(taken: Boolean): FilteredPlace =
        FilteredPlace(
            latitude = latitude,
            longitude = longitude,
            taken = taken,
            accuracy = placeSigma() * ACCURACY_TO_SIGMA,
        )

    /**
     * The fix's speed and heading as speeds east and north, with how
     * far off they may be. A receiver knows its speed along the course
     * well, and the course itself less well, so the doubt is narrow
     * along the course and wide across it. It is null when the fix has
     * no speed, or no heading worth using.
     */
    private fun speedMeasured(
        speed: Double?,
        heading: Double?,
        accuracy: Double,
    ): Measured? {
        if (speed == null) {
            return null
        }

        val along = square(SPEED_ERROR)

        if (speed < REST_SPEED) {
            return Measured(
                values = doubleArrayOf(0.0, 0.0),
                doubt = doubleArrayOf(along, 0.0, 0.0, along),
            )
        }

        if (heading == null) {
            return null
        }

        // A wide fix from a car at a crawl says nothing about its
        // heading.
        val wide = accuracy > HEADING_TRUST_ACCURACY
        val slow = speed < HEADING_TRUST_SPEED

        if (wide &&
            slow
        ) {
            return null
        }

        val turn = Math.toRadians(heading)
        val east = sin(turn)
        val north = cos(turn)

        val crossError =
            (speed * Math.toRadians(HEADING_ERROR_DEGREES))
                .coerceIn(MIN_CROSS_ERROR, MAX_CROSS_ERROR)

        val across = square(crossError)
        val mixed = (along - across) * east * north

        return Measured(
            values = doubleArrayOf(speed * east, speed * north),
            doubt =
                doubleArrayOf(
                    along * east * east + across * north * north,
                    mixed,
                    mixed,
                    along * north * north + across * east * east,
                ),
        )
    }

    private fun isStopped(speed: Double?): Boolean {
        if (speed == null) {
            return false
        }

        return speed < REST_SPEED
    }

    /**
     * Whether the model must start over from this fix: at the first
     * fix, and after a long gap.
     */
    private fun startsOver(gap: Double): Boolean {
        if (!started) {
            return true
        }

        return gap > RESEED_SECONDS
    }

    /** Starts the model over from one fix. */
    private fun start(
        fixLatitude: Double,
        fixLongitude: Double,
        seconds: Double,
        placeVariance: Double,
        measured: Measured?,
        stopped: Boolean,
    ): FilteredPlace {
        latitude = fixLatitude
        longitude = fixLongitude
        lastSeconds = seconds
        startedSeconds = seconds

        doubt.fill(0.0)
        doubt[at(0, 0)] = placeVariance
        doubt[at(1, 1)] = placeVariance

        speedEast = measured?.values?.get(0) ?: 0.0
        speedNorth = measured?.values?.get(1) ?: 0.0

        doubt[at(2, 2)] = SEED_SPEED_VARIANCE
        doubt[at(3, 3)] = SEED_SPEED_VARIANCE

        if (measured != null) {
            doubt[at(2, 2)] = measured.doubt[0] + SEED_SPEED_SLACK
            doubt[at(2, 3)] = measured.doubt[1]
            doubt[at(3, 2)] = measured.doubt[2]
            doubt[at(3, 3)] = measured.doubt[3] + SEED_SPEED_SLACK
        }

        rejected = 0
        speedRejected = 0
        wasStopped = stopped
        started = true

        return result(taken = true)
    }

    /**
     * The car is stopped and the unit is at rest, so the speed is
     * zero. The model is told so before it looks ahead, and it forgets
     * what the speed had to do with the place.
     */
    private fun holdAtRest() {
        speedEast = 0.0
        speedNorth = 0.0

        for (row in 0 until STATES) {
            for (column in SPEED until STATES) {
                doubt[at(row, column)] = 0.0
                doubt[at(column, row)] = 0.0
            }
        }

        doubt[at(2, 2)] = square(AT_REST_SPEED_SIGMA)
        doubt[at(3, 3)] = square(AT_REST_SPEED_SIGMA)
        speedRejected = 0
    }

    private fun noiseFor(
        atRest: Boolean,
        stoppedThrough: Boolean,
    ): Double {
        if (atRest) {
            return NOISE_AT_REST
        }

        if (stoppedThrough) {
            return NOISE_STOPPED
        }

        return NOISE_MOVING
    }

    /**
     * Moves the model ahead by `gap` seconds at its own speed, and
     * lets its doubt grow. `noise` says how hard the speed may have
     * changed in that time.
     */
    private fun lookAhead(
        gap: Double,
        noise: Double,
    ) {
        latitude += speedNorth * gap / METERS_PER_DEGREE_NORTH
        longitude += speedEast * gap / metersPerDegreeEast(latitude)

        // The place picks up the speed's doubt, first by rows and then
        // by columns.
        val byRows = DoubleArray(STATES * STATES)

        for (row in 0 until STATES) {
            for (column in 0 until STATES) {
                var value = doubt[at(row, column)]

                if (row < SPEED) {
                    value += gap * doubt[at(row + SPEED, column)]
                }

                byRows[at(row, column)] = value
            }
        }

        for (row in 0 until STATES) {
            for (column in 0 until STATES) {
                var value = byRows[at(row, column)]

                if (column < SPEED) {
                    value += gap * byRows[at(row, column + SPEED)]
                }

                doubt[at(row, column)] = value
            }
        }

        val forPlace = noise * gap * gap * gap / 3
        val forBoth = noise * gap * gap / 2
        val forSpeed = noise * gap

        for (axis in 0 until SPEED) {
            doubt[at(axis, axis)] += forPlace
            doubt[at(axis, axis + SPEED)] += forBoth
            doubt[at(axis + SPEED, axis)] += forBoth
            doubt[at(axis + SPEED, axis + SPEED)] += forSpeed
        }
    }

    /**
     * The model's doubt about the two numbers that start at `first`,
     * plus the measurement's own.
     */
    private fun spread(
        first: Int,
        measuredDoubt: DoubleArray,
    ): DoubleArray =
        doubleArrayOf(
            doubt[at(first, first)] + measuredDoubt[0],
            doubt[at(first, first + 1)] + measuredDoubt[1],
            doubt[at(first + 1, first)] + measuredDoubt[2],
            doubt[at(first + 1, first + 1)] + measuredDoubt[3],
        )

    /**
     * How unlikely a difference is, given its spread. The larger the
     * number, the less the fix agrees with the model.
     */
    private fun unlikeliness(
        difference: DoubleArray,
        spread: DoubleArray,
    ): Double {
        val size = spread[0] * spread[3] - spread[1] * spread[2]

        if (size <= 0.0) {
            return Double.MAX_VALUE
        }

        val first = spread[3] * difference[0] - spread[1] * difference[1]
        val second = spread[0] * difference[1] - spread[2] * difference[0]

        return (difference[0] * first + difference[1] * second) / size
    }

    private fun shift(
        east: Double,
        north: Double,
    ) {
        latitude += north / METERS_PER_DEGREE_NORTH
        longitude += east / metersPerDegreeEast(latitude)
    }

    /**
     * Pulls the model toward a measurement of the two numbers that
     * start at `first`. `difference` is the measurement less the
     * model. This is the Kalman correction.
     */
    private fun correct(
        first: Int,
        difference: DoubleArray,
        spread: DoubleArray,
    ) {
        val size = spread[0] * spread[3] - spread[1] * spread[2]

        if (size <= 0.0) {
            return
        }

        val inverse =
            doubleArrayOf(
                spread[3] / size,
                -spread[1] / size,
                -spread[2] / size,
                spread[0] / size,
            )

        // How much of the difference each of the four numbers takes.
        val gain = DoubleArray(STATES * 2)

        for (row in 0 until STATES) {
            val left = doubt[at(row, first)]
            val right = doubt[at(row, first + 1)]

            gain[row * 2] = left * inverse[0] + right * inverse[2]
            gain[row * 2 + 1] = left * inverse[1] + right * inverse[3]
        }

        val change =
            DoubleArray(STATES) { row ->
                gain[row * 2] * difference[0] +
                    gain[row * 2 + 1] * difference[1]
            }

        shift(east = change[0], north = change[1])
        speedEast += change[2]
        speedNorth += change[3]

        val measuredRows =
            DoubleArray(STATES * 2) { index ->
                val row = index / STATES
                val column = index % STATES

                doubt[at(first + row, column)]
            }

        for (row in 0 until STATES) {
            for (column in 0 until STATES) {
                doubt[at(row, column)] -=
                    gain[row * 2] * measuredRows[column] +
                    gain[row * 2 + 1] * measuredRows[STATES + column]
            }
        }

        // Rounding must not tip the table to one side.
        for (row in 0 until STATES) {
            for (column in row + 1 until STATES) {
                val even =
                    (doubt[at(row, column)] + doubt[at(column, row)]) / 2

                doubt[at(row, column)] = even
                doubt[at(column, row)] = even
            }
        }
    }

    /**
     * Takes the fix's speed and heading. A change that no car makes in
     * the time since the last fix is a glitch, such as a speed of 0 on
     * a freeway for one fix. One of those is skipped. Two in a row are
     * believed.
     */
    private fun takeSpeed(
        gap: Double,
        measured: Measured,
    ) {
        val difference =
            doubleArrayOf(
                measured.values[0] - speedEast,
                measured.values[1] - speedNorth,
            )

        val error = sqrt((measured.doubt[0] + measured.doubt[3]) / 2)
        val bound = MAX_ACCELERATION * gap + GLITCH_ERRORS * error
        val change = square(difference[0]) + square(difference[1])

        if (change > square(bound)) {
            speedRejected += 1

            if (speedRejected < GLITCHES_BELIEVED) {
                return
            }
        }

        speedRejected = 0
        correct(SPEED, difference, spread(SPEED, measured.doubt))
    }

    private fun widenPlace(variance: Double) {
        if (doubt[at(0, 0)] < variance) {
            doubt[at(0, 0)] = variance
        }

        if (doubt[at(1, 1)] < variance) {
            doubt[at(1, 1)] = variance
        }
    }

    /**
     * How many fixes in a row may disagree before the model moves to
     * the newest one.
     */
    private fun rejectedLimit(
        seconds: Double,
        stopped: Boolean,
        atRest: Boolean,
    ): Int {
        if (!stopped) {
            return MAX_REJECTED
        }

        if (seconds - startedSeconds < WARMUP_SECONDS) {
            return MAX_REJECTED
        }

        // Stopped by the receiver's word, and at rest by the unit's
        // own: the car is not moving, and a fix that leaps is the GPS.
        // Nothing gives way.
        if (atRest) {
            return Int.MAX_VALUE
        }

        return MAX_REJECTED_STOPPED
    }

    private fun moveTo(
        fixLatitude: Double,
        fixLongitude: Double,
        placeVariance: Double,
    ) {
        latitude = fixLatitude
        longitude = fixLongitude

        for (row in 0 until SPEED) {
            for (column in 0 until STATES) {
                doubt[at(row, column)] = 0.0
                doubt[at(column, row)] = 0.0
            }
        }

        doubt[at(0, 0)] = placeVariance
        doubt[at(1, 1)] = placeVariance
    }

    /**
     * Takes the fix's place, unless it leaps away from where the model
     * puts the car. It returns whether the fix was taken.
     */
    private fun takePlace(
        fixLatitude: Double,
        fixLongitude: Double,
        placeVariance: Double,
        limit: Int,
    ): Boolean {
        val east = (fixLongitude - longitude) * metersPerDegreeEast(latitude)
        val north = (fixLatitude - latitude) * METERS_PER_DEGREE_NORTH
        val difference = doubleArrayOf(east, north)

        val spread =
            spread(
                PLACE,
                doubleArrayOf(placeVariance, 0.0, 0.0, placeVariance),
            )

        if (unlikeliness(difference, spread) <= GATE) {
            rejected = 0
            correct(PLACE, difference, spread)

            return true
        }

        rejected += 1

        if (rejected <= limit) {
            return false
        }

        rejected = 0
        moveTo(fixLatitude, fixLongitude, placeVariance)

        return true
    }

    /**
     * Takes one GPS fix and returns where the model now puts the car.
     *
     * `seconds` is the fix's time on a clock that never jumps. `speed`
     * and `heading` are the fix's own, or null when it has none.
     * `still` is true when something other than GPS, such as a motion
     * sensor, says the unit is at rest.
     */
    fun update(
        fixLatitude: Double,
        fixLongitude: Double,
        seconds: Double,
        accuracy: Double?,
        speed: Double?,
        heading: Double?,
        still: Boolean = false,
    ): FilteredPlace {
        val radius =
            (accuracy ?: DEFAULT_ACCURACY)
                .coerceIn(MIN_ACCURACY, MAX_ACCURACY)

        val placeVariance = square(radius / ACCURACY_TO_SIGMA)
        val measured = speedMeasured(speed, heading, radius)
        val stopped = isStopped(speed)
        val gap = seconds - lastSeconds

        if (startsOver(gap)) {
            return start(
                fixLatitude,
                fixLongitude,
                seconds,
                placeVariance,
                measured,
                stopped,
            )
        }

        // A fix that is no newer than the last one says nothing about
        // where the car is now. The clock it is timed by never runs
        // backward, so this is always a fix that arrived late.
        if (gap <= 0.0) {
            return result(taken = false)
        }

        lastSeconds = seconds

        // The unit was at rest and no longer is.
        val released =
            wasStill &&
                !still

        wasStill = still

        // Stopped at both ends of the gap means that the car did not
        // move in it. The fix that first reads 0 closes the second in
        // which the car braked, and that second gets the moving model.
        val stoppedThrough =
            stopped &&
                wasStopped

        val justStopped =
            stopped &&
                !wasStopped

        val atRest =
            stoppedThrough &&
                still

        wasStopped = stopped

        if (atRest) {
            holdAtRest()
        }

        lookAhead(gap, noiseFor(atRest, stoppedThrough))

        if (measured != null &&
            !atRest
        ) {
            takeSpeed(gap, measured)
        }

        // The car just came to rest. Let the fixes place it, as an
        // average of the stop's fixes, instead of creeping from
        // wherever the braking left the model.
        if (justStopped) {
            widenPlace(placeVariance)
        }

        // The car just left its rest. While it stood, the model was
        // sure of the place and took little from each fix. Let the
        // next fixes place it, or the model trails the car.
        if (released) {
            widenPlace(placeVariance)
        }

        val taken =
            takePlace(
                fixLatitude,
                fixLongitude,
                placeVariance,
                rejectedLimit(seconds, stopped, atRest),
            )

        widenPlace(PLACE_VARIANCE_FLOOR)

        return result(taken)
    }
}
