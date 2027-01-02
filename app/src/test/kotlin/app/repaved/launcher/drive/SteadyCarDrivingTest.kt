package app.repaved.launcher.drive

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Every track here is made up. They start at Trafalgar Square in
// London, a public city center, and are laid out in meters east and
// north of it. The cases are the ones a second agent found on
// Jan. 2: each is a way for the map to stop while the car drives.
private const val ORIGIN_LATITUDE = 51.5080

private const val ORIGIN_LONGITUDE = -0.1281

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private val METERS_PER_DEGREE_EAST =
    111_320.0 * cos(Math.toRadians(ORIGIN_LATITUDE))

private const val SECOND = 1000L

// The promise. While the real car moves, the shown car never stays
// put for more than this many fixes in a row. A fix comes once a
// second.
private const val HELD_FIXES = 2

// At the end of a drive the shown car is this close to the real one,
// in meters.
private const val CLOSE = 10.0

// The place ends any hold. A reading is away from the held spot when
// it lies farther from it than this many meters and this many times
// its accuracy. The hold ends on this many readings away in a row.
private const val AWAY_METERS = 15.0

private const val AWAY_ACCURACIES = 3.0

private const val AWAY_FIXES = 3

// The real car moves when it does at least this, in meters a second.
// It is a slow walk.
private const val MOVING = 1.0

// Each case runs with this many rolls of the dice.
private const val ROLLS = 40

private const val HOLD_ROLLS = 300

// A made-up receiver scatters its fixes by this much, in meters on
// each axis, and its speed by this much, in meters a second.
private const val SCATTER = 2.0

private const val SPEED_NOISE = 0.15

private const val TOWN_SPEED = 14.0

private const val FULL_TURN = 360.0

private val CORNER_RATES = listOf(30.0, 50.0, 70.0, 90.0)

private val CORNER_SPEEDS = listOf(5.0, 12.0)

private val ACCURACIES = listOf(5.0, 10.0, 15.0, 20.0, 30.0)

private val CRAWL_SPEEDS = listOf(1.0, 1.5, 2.0, 3.0)

private val HEADING_NOISES = listOf(5.0, 10.0, 15.0)

// How fast a car gains speed at a green light, in meters a second
// each second, from gentle to brisk.
private val GAINS = listOf(0.7, 1.5, 2.5, 3.5)

/** One second of a made-up drive, as it truly was. */
private class DrivenMoment(
    val east: Double,
    val north: Double,
    val speed: Double,
    val heading: Double,
)

/** How a made-up receiver reports. */
private class DrivenReceiver(
    val accuracy: Double,
    val headingNoise: Double,
    val givesSpeed: Boolean,
)

/** Builds a drive from a speed and a heading for each second. */
private fun trackOf(steps: List<Pair<Double, Double>>): List<DrivenMoment> {
    var east = 0.0
    var north = 0.0
    val track = ArrayList<DrivenMoment>()

    for ((speed, heading) in steps) {
        east += speed * sin(Math.toRadians(heading))
        north += speed * cos(Math.toRadians(heading))
        track.add(DrivenMoment(east, north, speed, heading))
    }

    return track
}

/** Speeds up from `speed` to town speed, and drives on. */
private fun MutableList<Pair<Double, Double>>.driveOn(
    from: Double,
    heading: Double,
) {
    var speed = from

    repeat(40) {
        speed = minOf(TOWN_SPEED, speed + 1.5)
        add(speed to heading)
    }
}

/** A corner in town, taken at `speed`, turning `rate` each second. */
private fun cornerTrack(
    rate: Double,
    speed: Double,
): List<DrivenMoment> {
    val steps = ArrayList<Pair<Double, Double>>()
    var heading = 0.0

    repeat(15) { steps.add(speed + 5.0 to 0.0) }
    steps.add(speed + 3.0 to 0.0)
    steps.add(speed + 1.0 to 0.0)

    while (heading < 90.0) {
        heading = minOf(90.0, heading + rate)
        steps.add(speed to heading)
    }

    steps.driveOn(speed, 90.0)

    return trackOf(steps)
}

/** Three quarters of the way round a small roundabout. */
private fun roundaboutTrack(speed: Double): List<DrivenMoment> {
    val steps = ArrayList<Pair<Double, Double>>()
    var heading = 0.0

    repeat(15) { steps.add(speed + 4.0 to 0.0) }

    repeat(6) {
        heading += 43.0
        steps.add(speed to heading)
    }

    steps.driveOn(speed, heading)

    return trackOf(steps)
}

/** Stands for half a minute, then crawls straight for two minutes. */
private fun crawlTrack(speed: Double): List<DrivenMoment> {
    val steps = ArrayList<Pair<Double, Double>>()

    repeat(30) { steps.add(0.0 to 90.0) }
    repeat(120) { steps.add(speed to 90.0) }

    return trackOf(steps)
}

/**
 * Stands, then crawls round a parking lot: 7 seconds straight and a
 * quarter turn over 3 seconds, twelve times.
 */
private fun parkingLotTrack(speed: Double): List<DrivenMoment> {
    val steps = ArrayList<Pair<Double, Double>>()
    var heading = 0.0

    repeat(30) { steps.add(0.0 to 0.0) }

    repeat(12) {
        repeat(7) { steps.add(speed to heading) }

        repeat(3) {
            heading = (heading + 30.0).mod(FULL_TURN)
            steps.add(speed to heading)
        }
    }

    return trackOf(steps)
}

/** Stands for half a minute, then pulls away at a green light. */
private fun pullAwayTrack(gain: Double): List<DrivenMoment> {
    val steps = ArrayList<Pair<Double, Double>>()
    var speed = 0.0

    repeat(30) { steps.add(0.0 to 90.0) }

    repeat(15) {
        speed = minOf(TOWN_SPEED, speed + gain)
        steps.add(speed to 90.0)
    }

    return trackOf(steps)
}

private fun eastOf(position: CarPosition): Double =
    (position.longitude - ORIGIN_LONGITUDE) * METERS_PER_DEGREE_EAST

private fun northOf(position: CarPosition): Double =
    (position.latitude - ORIGIN_LATITUDE) * METERS_PER_DEGREE_NORTH

private fun metersApart(
    one: CarPosition,
    other: CarPosition,
): Double {
    val east = eastOf(one) - eastOf(other)
    val north = northOf(one) - northOf(other)

    return sqrt(east * east + north * north)
}

private fun metersFrom(
    shown: CarPosition,
    truth: DrivenMoment,
): Double {
    val east = eastOf(shown) - truth.east
    val north = northOf(shown) - truth.north

    return sqrt(east * east + north * north)
}

/** The fix that the receiver reports for one second of the drive. */
private fun fixFor(
    second: Int,
    truth: DrivenMoment,
    receiver: DrivenReceiver,
    chance: Random,
): CarPosition {
    val moves = truth.speed >= MOVING / 2

    // A receiver that stands reports a heading that swings all the
    // way round, and next to no speed.
    val heading =
        if (moves) {
            truth.heading + chance.nextGaussian() * receiver.headingNoise
        } else {
            chance.nextDouble() * FULL_TURN
        }

    val speed =
        if (moves) {
            truth.speed + chance.nextGaussian() * SPEED_NOISE
        } else {
            chance.nextDouble() * 0.2
        }

    val east = truth.east + chance.nextGaussian() * SCATTER
    val north = truth.north + chance.nextGaussian() * SCATTER

    return CarPosition(
        elapsed = second * SECOND,
        time = null,
        latitude = ORIGIN_LATITUDE + north / METERS_PER_DEGREE_NORTH,
        longitude = ORIGIN_LONGITUDE + east / METERS_PER_DEGREE_EAST,
        heading = heading.mod(FULL_TURN).takeIf { receiver.givesSpeed },
        speed = maxOf(0.0, speed).takeIf { receiver.givesSpeed },
        accuracy = receiver.accuracy,
    )
}

/** Plays a drive through the steadying. Returns what it shows. */
private fun shownFor(
    track: List<DrivenMoment>,
    receiver: DrivenReceiver,
    roll: Long,
): List<CarPosition> {
    val car = SteadyCar()
    val chance = Random(roll)

    return track.mapIndexed { second, truth ->
        car.take(fixFor(second, truth, receiver, chance))
    }
}

/**
 * The most fixes in a row for which the shown car stayed put while
 * the real car moved.
 */
private fun longestHold(
    track: List<DrivenMoment>,
    shown: List<CarPosition>,
): Int {
    var longest = 0
    var held = 0

    for (second in 1 until track.size) {
        val moved = metersApart(shown[second], shown[second - 1]) > 0.05

        val holds =
            track[second].speed >= MOVING &&
                !moved

        held = if (holds) held + 1 else 0
        longest = maxOf(longest, held)
    }

    return longest
}

/**
 * Plays the drive with many rolls of the dice. On every one, the
 * shown car must keep moving while the real car does, and be close
 * to it at the end.
 */
private fun assertFollowed(
    name: String,
    track: List<DrivenMoment>,
    receiver: DrivenReceiver,
) {
    for (roll in 1L..ROLLS) {
        val shown = shownFor(track, receiver, roll)
        val held = longestHold(track, shown)
        val behind = metersFrom(shown.last(), track.last())

        val where =
            "$name, accuracy ${receiver.accuracy}, " +
                "heading noise ${receiver.headingNoise}, " +
                "speed given ${receiver.givesSpeed}, roll $roll"

        assertTrue("$where: held for $held fixes", held <= HELD_FIXES)
        assertTrue("$where: $behind meters behind", behind <= CLOSE)
    }
}

/** A fix at a place in meters from the origin. */
private fun fixAt(
    second: Int,
    east: Double,
    north: Double,
    speed: Double?,
    heading: Double?,
    accuracy: Double,
): CarPosition =
    CarPosition(
        elapsed = second * SECOND,
        time = null,
        latitude = ORIGIN_LATITUDE + north / METERS_PER_DEGREE_NORTH,
        longitude = ORIGIN_LONGITUDE + east / METERS_PER_DEGREE_EAST,
        heading = heading,
        speed = speed,
        accuracy = accuracy,
    )

/** A speed that is anything but the truth: none, zero or any other. */
private fun wrongSpeed(chance: Random): Double? =
    when (chance.nextInt(4)) {
        0 -> null
        1 -> 0.0
        2 -> 0.3
        else -> chance.nextDouble() * 20.0
    }

/** A speed that never says that the car drives. */
private fun standingSpeed(chance: Random): Double? =
    when (chance.nextInt(3)) {
        0 -> null
        1 -> 0.0
        else -> 0.3
    }

/** A car that has stopped at the origin, and where it is held. */
private class StoppedCar(
    val car: SteadyCar,
    val held: CarPosition,
)

private fun stoppedCar(accuracy: Double): StoppedCar {
    val car = SteadyCar()
    var held = car.take(fixAt(0, 0.0, 0.0, 0.0, null, accuracy))

    for (second in 1..4) {
        held = car.take(fixAt(second, 0.0, 0.0, 0.0, null, accuracy))
    }

    return StoppedCar(car, held)
}

/**
 * Stops a car, then drives it off in a straight line while its
 * receiver reports speeds and headings that mean nothing. The hold
 * must be over on the third fix in a row past the bound.
 */
private fun assertPlaceEndsTheHold(roll: Long) {
    val chance = Random(roll)
    val accuracy = ACCURACIES[chance.nextInt(ACCURACIES.size)]
    val bound = maxOf(AWAY_METERS, accuracy * AWAY_ACCURACIES)
    val speed = MOVING + chance.nextDouble() * 14.0
    val way = Math.toRadians(chance.nextDouble() * FULL_TURN)
    val stopped = stoppedCar(accuracy)
    var shown = stopped.held
    var distance = 0.0
    var second = 4
    var away = 0

    while (away < AWAY_FIXES) {
        distance += speed
        second += 1

        if (distance > bound) {
            away += 1
        }

        shown =
            stopped.car.take(
                fixAt(
                    second,
                    distance * sin(way),
                    distance * cos(way),
                    wrongSpeed(chance),
                    chance.nextDouble() * FULL_TURN,
                    accuracy,
                ),
            )
    }

    assertTrue(
        "roll $roll, accuracy $accuracy, speed $speed: still held",
        metersApart(shown, stopped.held) > 0.05,
    )
}

/**
 * Stops a car, then drives it off while its receiver never reports
 * a speed that says so. The place alone has to keep the shown car
 * coming. It must never trail by more than the bound, the three
 * fixes past it, and the room that the end of any drive gets.
 */
private fun assertNeverLeftBehind(roll: Long) {
    val chance = Random(roll)
    val accuracy = ACCURACIES[chance.nextInt(ACCURACIES.size)]
    val bound = maxOf(AWAY_METERS, accuracy * AWAY_ACCURACIES)
    val speed = MOVING + chance.nextDouble() * 14.0
    val way = Math.toRadians(chance.nextDouble() * FULL_TURN)
    val most = bound + speed * AWAY_FIXES + CLOSE
    val stopped = stoppedCar(accuracy)
    var distance = 0.0
    var second = 4

    while (distance < bound + 300.0) {
        distance += speed
        second += 1

        val raw =
            fixAt(
                second,
                distance * sin(way),
                distance * cos(way),
                standingSpeed(chance),
                null,
                accuracy,
            )

        val behind = metersApart(stopped.car.take(raw), raw)

        assertTrue(
            "roll $roll, accuracy $accuracy, speed $speed: " +
                "$behind meters behind at $distance",
            behind <= most,
        )
    }
}

/**
 * Pulls away at a green light. The shown car must move on the second
 * fix that says so, and be close to the real car soon after.
 */
private fun assertPullsAway(
    gain: Double,
    accuracy: Double,
    roll: Long,
) {
    val track = pullAwayTrack(gain)
    val receiver = DrivenReceiver(accuracy, 8.0, true)
    val shown = shownFor(track, receiver, roll)
    val first = track.indexOfFirst { it.speed >= MOVING }
    val where = "gaining $gain, accuracy $accuracy, roll $roll"

    // While it waited, it was held to the last digit.
    assertTrue(where, metersApart(shown[first - 2], shown[first - 10]) == 0.0)

    assertTrue(
        "$where: not moving on the second fix",
        metersApart(shown[first + 1], shown[first - 2]) > 0.05,
    )

    assertTrue(
        "$where: not close after five fixes",
        metersFrom(shown[first + 5], track[first + 5]) <= CLOSE,
    )
}

class SteadyCarDrivingTest {
    @Test
    fun `a corner never stops the map`() {
        for (rate in CORNER_RATES) {
            for (speed in CORNER_SPEEDS) {
                val track = cornerTrack(rate, speed)
                val name = "corner of $rate degrees a second at $speed"

                for (accuracy in ACCURACIES) {
                    val receiver = DrivenReceiver(accuracy, 3.0, true)

                    assertFollowed(name, track, receiver)
                }
            }
        }
    }

    @Test
    fun `a corner never stops the map of a receiver with no speed`() {
        for (rate in CORNER_RATES) {
            for (speed in CORNER_SPEEDS) {
                val track = cornerTrack(rate, speed)
                val name = "corner of $rate degrees a second at $speed"

                for (accuracy in ACCURACIES) {
                    val receiver = DrivenReceiver(accuracy, 3.0, false)

                    assertFollowed(name, track, receiver)
                }
            }
        }
    }

    @Test
    fun `a roundabout never stops the map`() {
        for (speed in CORNER_SPEEDS) {
            val track = roundaboutTrack(speed)
            val name = "roundabout at $speed"

            for (accuracy in ACCURACIES) {
                assertFollowed(
                    name,
                    track,
                    DrivenReceiver(accuracy, 3.0, true),
                )

                assertFollowed(
                    name,
                    track,
                    DrivenReceiver(accuracy, 3.0, false),
                )
            }
        }
    }

    @Test
    fun `a crawl never stops the map`() {
        for (speed in CRAWL_SPEEDS) {
            val track = crawlTrack(speed)

            for (noise in HEADING_NOISES) {
                val receiver = DrivenReceiver(5.0, noise, true)

                assertFollowed("crawl at $speed", track, receiver)
            }
        }
    }

    @Test
    fun `a crawl round a parking lot never stops the map`() {
        for (speed in CRAWL_SPEEDS) {
            val track = parkingLotTrack(speed)

            for (noise in HEADING_NOISES) {
                val receiver = DrivenReceiver(5.0, noise, true)

                assertFollowed("parking lot at $speed", track, receiver)
            }
        }
    }

    @Test
    fun `pulling away at a green light takes two fixes`() {
        for (gain in GAINS) {
            for (accuracy in ACCURACIES) {
                for (roll in 1L..ROLLS) {
                    assertPullsAway(gain, accuracy, roll)
                }
            }
        }
    }

    @Test
    fun `the place ends a hold in three fixes, whatever the receiver says`() {
        for (roll in 1L..HOLD_ROLLS) {
            assertPlaceEndsTheHold(roll)
        }
    }

    @Test
    fun `a receiver that never says it drives is not left behind`() {
        for (roll in 1L..HOLD_ROLLS) {
            assertNeverLeftBehind(roll)
        }
    }
}
