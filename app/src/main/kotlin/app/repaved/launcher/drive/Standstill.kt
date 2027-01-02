package app.repaved.launcher.drive

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

// Below this speed, in meters a second, a reading says that the car
// stands. It is the speed at which the position filter calls a car
// stopped.
private const val STANDING_SPEED = 0.5

// This many readings in a row below that speed, and the car stands.
private const val QUIET_READINGS = 2

// This many readings in a row that agree, and the car drives. Two
// are enough when the newer one reports at least the speed below,
// which a car that pulls away reaches in a second or two.
private const val DRIVE_READINGS = 3

private const val QUICK_READINGS = 2

private const val QUICK_SPEED = 2.0

// Two headings agree when they are no more than this many degrees
// apart. A car at speed does not turn faster from one second to the
// next.
private const val AGREE_DEGREES = 45.0

// A receiver that has reported a speed while the car stood has to
// report this many times as much before it is believed.
private const val NOISE_FACTOR = 2.0

// A car that drives slowly stands once this many readings in a row
// have failed to agree with the one before, or when its headings
// swung within that many readings.
private const val STALE_READINGS = 3

// How many readings are kept, to see whether the car gets anywhere.
// The older half is compared with the newer half.
private const val KEPT = 8

// The car gets somewhere when the newer half lies farther from the
// older half than this, in meters, and than this many times the
// accuracy that the readings claim.
private const val PROGRESS_METERS = 15.0

private const val PROGRESS_ACCURACIES = 4.0

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

private const val HALF_TURN = 180.0

private const val FULL_TURN = 360.0

/**
 * One reading of where the car is and how it moves. `speed` and
 * `heading` are null when the receiver gave none, or none that can
 * be trusted. `reportedSpeed` is what the receiver said, trusted or
 * not. `accuracy` is in meters.
 */
class Reading(
    val latitude: Double,
    val longitude: Double,
    val speed: Double?,
    val heading: Double?,
    val reportedSpeed: Double?,
    val accuracy: Double,
)

private fun headingsAgree(
    one: Double?,
    other: Double?,
): Boolean {
    // A heading that is missing cannot disagree.
    if (one == null) {
        return true
    }

    if (other == null) {
        return true
    }

    val apart = abs((other - one + HALF_TURN).mod(FULL_TURN) - HALF_TURN)

    return apart <= AGREE_DEGREES
}

/** The middle of some readings, as latitude and longitude. */
private fun middleOf(readings: List<Reading>): Pair<Double, Double> {
    val latitude = readings.sumOf { it.latitude } / readings.size
    val longitude = readings.sumOf { it.longitude } / readings.size

    return latitude to longitude
}

private fun metersBetween(
    from: Pair<Double, Double>,
    to: Pair<Double, Double>,
): Double {
    val east =
        (to.second - from.second) *
            METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(from.first))

    val north = (to.first - from.first) * METERS_PER_DEGREE_NORTH

    return sqrt(east * east + north * north)
}

/**
 * Decides whether the car stands or drives, from more than one
 * reading, so that one bad value can never start the map moving.
 *
 * A parked receiver does not keep still. Its place scatters by
 * meters, it may report a speed that is not there, and its heading
 * swings all the way round. So the car stands unless its readings
 * agree that it drives. There are two ways to agree:
 *
 * - Readings in a row report a speed, with headings that point the
 *   same way. Three are enough, or two when the car is already at
 *   2 meters a second. Noise does not keep that up, and a car that
 *   pulls away does, within two or three seconds.
 * - The place itself gets somewhere: the newest readings lie well
 *   away from the ones before them. This is slower, and it is what
 *   moves a car whose receiver reports no speed, or a wrong one.
 *
 * The car that drives goes back to standing when two readings in a
 * row report a speed near zero. It also does when its place gets
 * nowhere and its readings have stopped agreeing with each other.
 *
 * A receiver that reports a speed while the car stands is noisy.
 * For the rest of that stand it has to report twice that speed to be
 * believed.
 *
 * It starts out standing. It is plain math with no Android in it.
 */
class Standstill {
    /** True while the car stands. */
    var standing = true
        private set

    private val kept = ArrayDeque<Reading>()

    private var last: Reading? = null

    // Readings in a row, while standing, that report a believable
    // speed and agree, and the largest speed among them.
    private var driveRun = 0
    private var runTop = 0.0

    // Readings in a row that report a speed near zero.
    private var quietRun = 0

    // How many readings ago one last agreed with the one before it,
    // and how many readings ago two headings last swung.
    private var sinceAgreed = 0
    private var sinceSwung = STALE_READINGS

    // The largest speed that came without a reading to agree with it.
    private var lonelyTop = 0.0

    // The largest speed that the receiver reported while the car
    // stood. It is noise.
    private var noise = 0.0

    // True when the place proved the receiver's "speed near zero"
    // wrong. Its quiet readings are then not listened to.
    private var deaf = false

    private fun keep(reading: Reading) {
        kept.addLast(reading)

        if (kept.size > KEPT) {
            kept.removeFirst()
        }
    }

    /**
     * Whether the place gets somewhere: the middle of the newer half
     * of the kept readings lies well away from the middle of the
     * older half.
     */
    private fun getsSomewhere(): Boolean {
        if (kept.size < KEPT) {
            return false
        }

        val older = kept.take(KEPT / 2)
        val newer = kept.drop(KEPT / 2)
        val moved = metersBetween(middleOf(older), middleOf(newer))
        val claimed = kept.maxOf { it.accuracy }

        if (moved <= PROGRESS_METERS) {
            return false
        }

        return moved > claimed * PROGRESS_ACCURACIES
    }

    private fun isFast(reading: Reading?): Boolean {
        val speed = reading?.speed ?: return false

        return speed >= STANDING_SPEED
    }

    /**
     * Notes how this reading sits with the one before it: whether
     * the two agree, whether their headings swung, and which speeds
     * came with nothing to back them up.
     */
    private fun compare(reading: Reading) {
        val before = last
        val speed = reading.speed ?: 0.0

        val both =
            isFast(reading) &&
                isFast(before)

        val agreed =
            both &&
                headingsAgree(before?.heading, reading.heading)

        val swung =
            both &&
                !agreed

        sinceAgreed += 1
        sinceSwung += 1

        if (agreed) {
            sinceAgreed = 0
            lonelyTop = 0.0
            return
        }

        if (isFast(reading)) {
            lonelyTop = maxOf(lonelyTop, speed)
        }

        if (swung) {
            sinceSwung = 0
            lonelyTop = maxOf(lonelyTop, before?.speed ?: 0.0)
        }
    }

    /**
     * While the car stands, counts the readings in a row that report
     * a speed worth believing and agree with each other. A speed that
     * leads nowhere is remembered as noise.
     */
    private fun countDriving(reading: Reading) {
        val speed = reading.speed ?: 0.0

        val believable =
            isFast(reading) &&
                speed >= noise * NOISE_FACTOR

        val carriesOn =
            believable &&
                sinceAgreed == 0 &&
                driveRun > 0

        if (carriesOn) {
            driveRun += 1
            runTop = maxOf(runTop, speed)
            return
        }

        // The run before this reading came to nothing.
        noise = maxOf(noise, runTop)
        driveRun = 0
        runTop = 0.0

        if (believable) {
            driveRun = 1
            runTop = speed
            return
        }

        if (isFast(reading)) {
            noise = maxOf(noise, speed)
        }
    }

    private fun countQuiet(reading: Reading) {
        val reported = reading.reportedSpeed

        if (isFast(reading)) {
            deaf = false
        }

        if (reported != null &&
            reported < STANDING_SPEED
        ) {
            quietRun += 1
            return
        }

        quietRun = 0
    }

    private fun shouldDrive(
        reading: Reading,
        somewhere: Boolean,
    ): Boolean {
        if (somewhere) {
            return true
        }

        if (driveRun >= DRIVE_READINGS) {
            return true
        }

        if (driveRun < QUICK_READINGS) {
            return false
        }

        return (reading.speed ?: 0.0) >= QUICK_SPEED
    }

    private fun shouldStand(somewhere: Boolean): Boolean {
        val quiet =
            quietRun >= QUIET_READINGS &&
                !deaf

        if (quiet) {
            return true
        }

        if (somewhere) {
            return false
        }

        if (sinceSwung < STALE_READINGS) {
            return true
        }

        return sinceAgreed >= STALE_READINGS
    }

    private fun startDriving(somewhere: Boolean) {
        // The place moved on while the receiver kept saying that the
        // car stands. The receiver is wrong about that.
        deaf =
            somewhere &&
            quietRun >= QUIET_READINGS

        standing = false
        noise = 0.0
        driveRun = 0
        runTop = 0.0
    }

    private fun startStanding() {
        standing = true
        deaf = false
        noise = lonelyTop
        driveRun = 0
        runTop = 0.0
    }

    /** Takes one reading and says whether the car stands now. */
    fun take(reading: Reading): Boolean {
        keep(reading)
        compare(reading)
        countQuiet(reading)

        if (standing) {
            countDriving(reading)
        }

        last = reading

        val somewhere = getsSomewhere()

        if (standing &&
            shouldDrive(reading, somewhere)
        ) {
            startDriving(somewhere)
            return false
        }

        if (!standing &&
            shouldStand(somewhere)
        ) {
            startStanding()
        }

        return standing
    }
}
