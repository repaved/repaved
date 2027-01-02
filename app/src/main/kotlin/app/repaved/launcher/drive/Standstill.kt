package app.repaved.launcher.drive

import kotlin.math.cos
import kotlin.math.sqrt

// Below this speed, in meters a second, a reading says that the car
// stands. It is the speed at which the position filter calls a car
// stopped.
private const val STANDING_SPEED = 0.5

// This many readings in a row below that speed, and the car stands.
private const val QUIET_READINGS = 2

// This many readings in a row at that speed or above, and the car
// drives again.
private const val MOVING_READINGS = 2

// The place has the last word. A reading is away when it lies
// farther from the spot where the car is held than this, in meters,
// and than this many times the accuracy that the reading claims.
// This many readings in a row away, and the car drives, whatever its
// speed says. A parked car's fixes lie within one accuracy of it two
// times in three, and next to never beyond three.
private const val AWAY_METERS = 15.0

private const val AWAY_ACCURACIES = 3.0

private const val AWAY_READINGS = 3

// With no speed to go by, the car stands only when this many
// readings in a row all lie within this many meters of their middle.
// A car at 10 km/h or more never does that on a straight road, and
// a car on a small roundabout does not either.
private const val STAY_READINGS = 12

private const val STAY_METERS = 10.0

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

/**
 * One reading of where the car is and how fast it goes. `speed` is
 * what the receiver said, in meters a second, and null when it said
 * nothing. `accuracy` is in meters.
 */
class Reading(
    val latitude: Double,
    val longitude: Double,
    val speed: Double?,
    val accuracy: Double,
)

/** The spot where a standing car is drawn, in degrees. */
class HeldSpot(
    val latitude: Double,
    val longitude: Double,
)

private fun metersBetween(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double,
): Double {
    val east =
        (toLongitude - fromLongitude) *
            METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(fromLatitude))

    val north = (toLatitude - fromLatitude) * METERS_PER_DEGREE_NORTH

    return sqrt(east * east + north * north)
}

private fun saysDriving(reading: Reading): Boolean {
    val speed = reading.speed ?: return false

    return speed >= STANDING_SPEED
}

private fun saysStanding(reading: Reading): Boolean {
    val speed = reading.speed ?: return false

    return speed < STANDING_SPEED
}

private fun isAway(
    reading: Reading,
    held: HeldSpot,
): Boolean {
    val meters =
        metersBetween(
            held.latitude,
            held.longitude,
            reading.latitude,
            reading.longitude,
        )

    if (meters <= AWAY_METERS) {
        return false
    }

    return meters > reading.accuracy * AWAY_ACCURACIES
}

/** True when every reading lies close to the middle of them all. */
private fun stayPut(readings: List<Reading>): Boolean {
    val latitude = readings.sumOf { it.latitude } / readings.size
    val longitude = readings.sumOf { it.longitude } / readings.size

    return readings.all {
        val meters =
            metersBetween(latitude, longitude, it.latitude, it.longitude)

        meters <= STAY_METERS
    }
}

/**
 * Decides whether the car stands or drives.
 *
 * The two mistakes do not cost the same. A parked car that is drawn
 * a few meters off is a blemish. A map that stops while the car
 * drives is useless, and the driver cannot fix it. So the car
 * drives unless there is proof that it stands, and the proof is
 * dropped as soon as it is in doubt.
 *
 * There are two tests, and the second overrules the first:
 *
 * - The speed. Two readings in a row below half a meter a second,
 *   and the car stands. Two in a row at that speed or above, and it
 *   drives.
 * - The place. Three readings in a row farther from the spot where
 *   the car is held than 15 meters and than three times their
 *   accuracy, and the car drives, whatever its speed says. No hold
 *   outlasts that.
 *
 * A heading is never asked. A heading that swings is what a corner
 * looks like.
 *
 * The speed is taken as the receiver gives it, even from a fix too
 * wide for its speed to be used anywhere else. A wrong "drives" costs
 * a blemish, and a wrong "stands" is put right by the place.
 *
 * Some readings have no speed at all. Then the place has to prove
 * the stand as well, and that is slow on purpose: twelve readings in
 * a row within 10 meters of their middle.
 *
 * When the place ends a hold, the receiver's word that the car
 * stands was wrong. That word is then not taken again until the
 * receiver has reported a driving speed. This can only keep the map
 * moving. It can never stop it.
 *
 * It starts out driving. It is plain math with no Android in it.
 */
class Standstill {
    /** True while the car stands. */
    var standing = false
        private set

    // Readings in a row that say the car stands, that say it drives,
    // and that lie away from the held spot.
    private var quiet = 0
    private var moving = 0
    private var away = 0

    // True after the place has ended a hold, until the receiver
    // reports a driving speed.
    private var doubted = false

    // The readings since the last one that said the car drives, while
    // it drives. No more than STAY_READINGS are kept.
    private val idle = ArrayDeque<Reading>()

    private fun count(reading: Reading) {
        if (saysDriving(reading)) {
            moving += 1
            quiet = 0
            doubted = false

            return
        }

        moving = 0

        if (doubted ||
            !saysStanding(reading)
        ) {
            quiet = 0

            return
        }

        quiet += 1
    }

    private fun startDriving() {
        standing = false
        quiet = 0
        away = 0
        idle.clear()
    }

    private fun startStanding() {
        standing = true
        moving = 0
        away = 0
        idle.clear()
    }

    private fun whileStanding(
        reading: Reading,
        held: HeldSpot?,
    ) {
        val far =
            held != null &&
                isAway(reading, held)

        away = if (far) away + 1 else 0

        if (away >= AWAY_READINGS) {
            doubted = true
            startDriving()

            return
        }

        if (moving >= MOVING_READINGS) {
            startDriving()
        }
    }

    private fun whileDriving(reading: Reading) {
        if (moving > 0) {
            idle.clear()
        }

        if (moving == 0) {
            idle.addLast(reading)
        }

        if (idle.size > STAY_READINGS) {
            idle.removeFirst()
        }

        if (quiet >= QUIET_READINGS) {
            startStanding()

            return
        }

        if (idle.size < STAY_READINGS) {
            return
        }

        if (stayPut(idle)) {
            startStanding()
        }
    }

    /**
     * Takes the next reading, and the spot where the car is held if
     * it stands. Returns true when the car stands.
     */
    fun take(
        reading: Reading,
        held: HeldSpot?,
    ): Boolean {
        count(reading)

        if (standing) {
            whileStanding(reading, held)
        } else {
            whileDriving(reading)
        }

        return standing
    }
}
