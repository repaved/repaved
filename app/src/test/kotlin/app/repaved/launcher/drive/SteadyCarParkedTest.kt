package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

// Every track here is made up. They start at Hyde Park in Sydney, a
// public city center, and are laid out in meters east and north of
// it. The cases are the ones a second agent found on Jan. 2: each is
// a way for a parked car to move or turn the map.
//
// A parked car is held to the last digit when its receiver reports
// a speed near zero, as receivers do. The cases at the end have a
// receiver that reports no speed, or one that is not there. Nothing
// but a motion sensor can tell those from a car that crawls, and a
// map that stops under a crawling car is the worse mistake. So those
// cars are followed, and their tests only say how far they drift.
private const val ORIGIN_LATITUDE = -33.8680

private const val ORIGIN_LONGITUDE = 151.2069

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private val METERS_PER_DEGREE_EAST =
    111_320.0 * cos(Math.toRadians(ORIGIN_LATITUDE))

private const val SECOND = 1000L

// A car in town, in meters a second. That is 54 km/h.
private const val TOWN_SPEED = 15.0

private const val EAST = 90.0

// The drive before the car parks lasts this long, and it ends here.
private const val DRIVE_SECONDS = 40

private const val DRIVE_END = 600.0

// Where the car comes to rest, in meters east.
private const val REST = 612.0

// The car is parked for two minutes.
private const val PARKED_SECONDS = 120

// A car that has just stopped gets this many fixes to settle before
// the map must hold still.
private const val SETTLE_FIXES = 6

// With no speed from the receiver, the place has to prove the stand,
// and that takes twelve fixes.
private const val SETTLE_FIXES_NO_SPEED = 13

// Each case runs with this many different rolls of the dice, so that
// no case passes by luck.
private const val ROLLS = 100

private fun parkedFix(
    second: Int,
    east: Double,
    north: Double,
    speed: Double?,
    heading: Double?,
    accuracy: Double?,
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

/** Drives east at town speed, then brakes to a stop in 3 seconds. */
private fun SteadyCar.driveAndStop() {
    for (second in 0..DRIVE_SECONDS) {
        val east = TOWN_SPEED * second

        take(parkedFix(second, east, 0.0, TOWN_SPEED, EAST, 5.0))
    }

    take(parkedFix(41, DRIVE_END + 8, 0.0, 8.0, EAST, 5.0))
    take(parkedFix(42, DRIVE_END + 11, 0.0, 3.0, EAST, 5.0))
    take(parkedFix(43, REST, 0.0, 0.8, EAST, 5.0))
}

/** What a parked receiver reports, apart from its place. */
private class Receiver(
    val scatter: Double,
    val accuracy: Double?,
    val speed: (Random) -> Double?,
    val heading: (Random) -> Double?,
)

private val swings = { chance: Random -> chance.nextDouble() * 360.0 }

private val noHeading = { _: Random -> null }

private val noSpeed = { _: Random -> null }

private val speedZero = { _: Random -> 0.0 }

private fun speedUpTo(most: Double) =
    { chance: Random -> chance.nextDouble() * most }

/**
 * Parks the car for two minutes with a receiver that reports what
 * `receiver` says. After the car has settled, the steady position
 * must not move by a hair, and its heading must stay east.
 */
private fun assertHeldWhileParked(
    receiver: Receiver,
    roll: Long,
    settle: Int = SETTLE_FIXES,
) {
    val car = SteadyCar()
    val chance = Random(roll)

    car.driveAndStop()

    var rest: CarPosition? = null

    for (count in 1..PARKED_SECONDS) {
        val raw =
            parkedFix(
                second = 43 + count,
                east = REST + chance.nextGaussian() * receiver.scatter,
                north = chance.nextGaussian() * receiver.scatter,
                speed = receiver.speed(chance),
                heading = receiver.heading(chance),
                accuracy = receiver.accuracy,
            )

        val steady = car.take(raw)

        if (count < settle) {
            continue
        }

        val held = rest ?: steady

        rest = held

        val where = "roll $roll, fix $count, scatter ${receiver.scatter}"

        assertEquals(where, EAST, steady.heading!!, 0.0)
        assertEquals(where, held.latitude, steady.latitude, 0.0)
        assertEquals(where, held.longitude, steady.longitude, 0.0)
    }

    // The spot it is held at is where it stopped, give or take what
    // the receiver's own scatter allows.
    val allowed = maxOf(15.0, receiver.scatter * 3)
    val where = "roll $roll, scatter ${receiver.scatter}"

    assertTrue(where, abs(eastOf(rest!!) - REST) < allowed)
    assertTrue(where, abs(northOf(rest)) < allowed)
}

private fun assertHeldOnEveryRoll(
    receiver: Receiver,
    settle: Int = SETTLE_FIXES,
) {
    for (roll in 1L..ROLLS) {
        assertHeldWhileParked(receiver, roll, settle)
    }
}

/** How a parked car that is not held fared on one roll. */
private class Drift(
    val farthest: Double,
    val turned: Boolean,
)

/**
 * Parks the car for two minutes with a receiver that reports what
 * `receiver` says. Returns how far the steady position got from the
 * spot where the car really stands, and whether its heading left
 * east.
 */
private fun driftWhileParked(
    receiver: Receiver,
    roll: Long,
): Drift {
    val car = SteadyCar()
    val chance = Random(roll)
    val spot = parkedFix(0, REST, 0.0, null, null, null)
    var farthest = 0.0
    var turned = false

    car.driveAndStop()

    for (count in 1..PARKED_SECONDS) {
        val raw =
            parkedFix(
                second = 43 + count,
                east = REST + chance.nextGaussian() * receiver.scatter,
                north = chance.nextGaussian() * receiver.scatter,
                speed = receiver.speed(chance),
                heading = receiver.heading(chance),
                accuracy = receiver.accuracy,
            )

        val steady = car.take(raw)

        farthest = maxOf(farthest, metersApart(steady, spot))

        if (steady.heading != EAST) {
            turned = true
        }
    }

    return Drift(farthest, turned)
}

/**
 * Checks a parked car that is followed instead of held. On every
 * roll it must stay within `within` meters of the spot where it
 * stands. Its heading must stay east as well, unless `mayTurn`.
 */
private fun assertDriftsNoFartherThan(
    within: Double,
    receiver: Receiver,
    mayTurn: Boolean = false,
) {
    for (roll in 1L..ROLLS) {
        val drift = driftWhileParked(receiver, roll)
        val where = "roll $roll, scatter ${receiver.scatter}"

        assertTrue(
            "$where: drifted ${drift.farthest} meters",
            drift.farthest <= within,
        )

        assertTrue(
            "$where: turned",
            mayTurn ||
                !drift.turned,
        )
    }
}

class SteadyCarParkedTest {
    @Test
    fun `parked under trees with wide fixes`() {
        assertHeldOnEveryRoll(Receiver(15.0, 40.0, speedZero, swings))
    }

    @Test
    fun `parked with a heading that swings`() {
        assertHeldOnEveryRoll(Receiver(2.0, 10.0, speedZero, swings))
        assertHeldOnEveryRoll(Receiver(8.0, 10.0, speedZero, swings))
    }

    @Test
    fun `parked with no heading at all`() {
        assertHeldOnEveryRoll(Receiver(5.0, 10.0, speedZero, noHeading))
    }

    @Test
    fun `parked with a receiver that gives no speed`() {
        val quiet = Receiver(2.0, 10.0, noSpeed, noHeading)

        assertHeldOnEveryRoll(quiet, SETTLE_FIXES_NO_SPEED)
    }

    @Test
    fun `parked with no speed, no heading and no accuracy`() {
        val quiet = Receiver(2.0, null, noSpeed, noHeading)

        assertHeldOnEveryRoll(quiet, SETTLE_FIXES_NO_SPEED)
    }

    // From here on the car is followed, not held. The numbers say
    // how far it got from its spot in 100 rolls of two minutes each,
    // with some room added.
    @Test
    fun `parked with no speed and wide scatter drifts`() {
        // Up to 15 meters. The heading turned on 8 to 14 rolls.
        assertDriftsNoFartherThan(
            20.0,
            Receiver(5.0, 10.0, noSpeed, noHeading),
            mayTurn = true,
        )

        assertDriftsNoFartherThan(
            20.0,
            Receiver(5.0, 10.0, noSpeed, swings),
            mayTurn = true,
        )

        assertDriftsNoFartherThan(
            20.0,
            Receiver(5.0, null, noSpeed, noHeading),
            mayTurn = true,
        )

        // Up to 43 meters, and the heading turned on every roll.
        assertDriftsNoFartherThan(
            60.0,
            Receiver(10.0, 10.0, noSpeed, noHeading),
            mayTurn = true,
        )
    }

    @Test
    fun `parked with a speed that is not there drifts and does not turn`() {
        // Up to 10 meters.
        assertDriftsNoFartherThan(
            15.0,
            Receiver(4.0, 10.0, speedUpTo(1.2), swings),
        )

        assertDriftsNoFartherThan(
            15.0,
            Receiver(4.0, 10.0, speedUpTo(2.5), swings),
        )
    }

    @Test
    fun `parked with a speed that spikes past the turning speed drifts`() {
        // Up to 18 meters, and the heading turned on 98 rolls.
        assertDriftsNoFartherThan(
            30.0,
            Receiver(6.0, 10.0, speedUpTo(4.5), swings),
            mayTurn = true,
        )
    }

    @Test
    fun `a car that pulls away after a quiet stop gets going at once`() {
        val car = SteadyCar()

        car.driveAndStop()

        for (second in 44..103) {
            car.take(parkedFix(second, REST, 0.0, 0.0, null, 5.0))
        }

        val parked = car.take(parkedFix(104, REST, 0.0, 0.0, null, 5.0))

        // It pulls away, 1.5 meters a second faster each second.
        val first = car.take(parkedFix(105, REST + 0.8, 0.0, 1.5, EAST, 5.0))
        val second = car.take(parkedFix(106, REST + 3.0, 0.0, 3.0, EAST, 5.0))
        val third = car.take(parkedFix(107, REST + 6.8, 0.0, 4.5, EAST, 5.0))

        // One fix is not yet proof. Two that agree are, at this speed.
        assertEquals(eastOf(parked), eastOf(first), 0.0)
        assertEquals(3.0, second.speed!!, 0.0)
        assertTrue(eastOf(third) > eastOf(parked) + 2.0)

        var steady = third
        var east = REST + 6.8

        for (second in 108..113) {
            east += 6.0
            steady = car.take(parkedFix(second, east, 0.0, 6.0, EAST, 5.0))
        }

        assertEquals(east, eastOf(steady), 3.0)
        assertEquals(6.0, steady.speed!!, 0.0)
    }

    @Test
    fun `a car that pulls away after a noisy stop gets going too`() {
        val car = SteadyCar()
        val chance = Random(3)

        car.driveAndStop()

        // A minute parked with a speed of up to 2.5 that is not there.
        for (second in 44..103) {
            val raw =
                parkedFix(
                    second,
                    REST + chance.nextGaussian() * 4,
                    chance.nextGaussian() * 4,
                    chance.nextDouble() * 2.5,
                    chance.nextDouble() * 360.0,
                    10.0,
                )

            car.take(raw)
        }

        // It drives off north and reaches town speed in 5 seconds.
        var north = 0.0
        var steady: CarPosition? = null

        for (count in 1..12) {
            val speed = minOf(TOWN_SPEED, 3.0 * count)

            north += speed
            steady =
                car.take(parkedFix(103 + count, REST, north, speed, 0.0, 10.0))
        }

        assertEquals(north, northOf(steady!!), 5.0)
        assertEquals(0.0, steady.heading!!, 0.01)
    }

    @Test
    fun `stop and go in traffic is followed`() {
        val car = SteadyCar()

        car.driveAndStop()

        var east = REST
        var steady: CarPosition? = null

        // Five times: stand for 3 seconds, then roll on for 5.
        repeat(5) { round ->
            val start = 44 + round * 8

            for (second in start until start + 3) {
                steady = car.take(parkedFix(second, east, 0.0, 0.0, null, 5.0))
            }

            for (second in start + 3 until start + 8) {
                east += 3.0
                steady = car.take(parkedFix(second, east, 0.0, 3.0, EAST, 5.0))
            }

            // By the end of each roll the map has caught up.
            assertEquals(east, eastOf(steady!!), 4.0)
        }
    }

    @Test
    fun `a receiver that always says speed 0 is still followed`() {
        val car = SteadyCar()
        var worst = 0.0

        for (second in 0..90) {
            val east = 12.0 * second
            val steady = car.take(parkedFix(second, east, 0.0, 0.0, 0.0, 5.0))

            worst = maxOf(worst, abs(eastOf(steady) - east))
        }

        // Before this was fixed, the map trailed by 246 meters.
        assertTrue("trailed by $worst", worst < 110.0)
    }

    @Test
    fun `a receiver with no speed or heading is followed round a corner`() {
        val car = SteadyCar()
        var steady: CarPosition? = null

        for (second in 0..20) {
            steady =
                car.take(parkedFix(second, 12.0 * second, 0.0, null, null, 5.0))
        }

        assertEquals(EAST, steady!!.heading!!, 3.0)

        for (second in 21..40) {
            val north = 12.0 * (second - 20)

            steady = car.take(parkedFix(second, 240.0, north, null, null, 5.0))
        }

        assertEquals(240.0, northOf(steady!!), 5.0)
        assertTrue(abs(steady.heading!!) < 3.0 || steady.heading!! > 357.0)
    }

    @Test
    fun `a first fix that is far off does not pin a parked car`() {
        val car = SteadyCar()

        // The first fix, in a garage, is 60 meters off. Then the
        // receiver finds the car and stays there.
        car.take(parkedFix(0, 60.0, 0.0, 0.0, null, 8.0))

        var steady: CarPosition? = null

        for (second in 1..20) {
            steady = car.take(parkedFix(second, 0.0, 0.0, 0.0, null, 8.0))
        }

        assertTrue(
            metersApart(steady!!, parkedFix(0, 0.0, 0.0, null, null, null)) <
                5.0,
        )
    }
}
