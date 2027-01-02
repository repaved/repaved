package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

// Every track here is made up. They start at Trafalgar Square in
// London, a public city center, and are laid out in meters east and
// north of it.
private const val ORIGIN_LATITUDE = 51.5080

private const val ORIGIN_LONGITUDE = -0.1281

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private val METERS_PER_DEGREE_EAST =
    111_320.0 * cos(Math.toRadians(ORIGIN_LATITUDE))

private const val SECOND = 1000L

// A car in town, in meters a second. That is 54 km/h.
private const val TOWN_SPEED = 15.0

private const val NORTH = 0.0

private const val EAST = 90.0

private const val GOOD_ACCURACY = 5.0

private const val WIDE_ACCURACY = 45.0

// Where the car in the parking test comes to rest, in meters north.
private const val PARKED_NORTH = 337.5

/** One raw fix, in meters east and north of the origin. */
private fun fix(
    second: Int,
    east: Double,
    north: Double,
    speed: Double?,
    heading: Double?,
    accuracy: Double = GOOD_ACCURACY,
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

/** Drives north at town speed, one fix a second, up to `until`. */
private fun SteadyCar.driveNorth(until: Int): CarPosition {
    var steady = take(fix(0, 0.0, 0.0, TOWN_SPEED, NORTH))

    for (second in 1..until) {
        val north = TOWN_SPEED * second

        steady = take(fix(second, 0.0, north, TOWN_SPEED, NORTH))
    }

    return steady
}

class SteadyCarTest {
    @Test
    fun `a moving car is followed and faces the way it drives`() {
        val car = SteadyCar()

        val steady = car.driveNorth(20)

        assertEquals(300.0, northOf(steady), 2.0)
        assertEquals(0.0, eastOf(steady), 2.0)
        assertEquals(NORTH, steady.heading!!, 0.01)
        assertEquals(TOWN_SPEED, steady.speed!!, 0.01)
    }

    @Test
    fun `a turn is followed`() {
        val car = SteadyCar()

        car.driveNorth(20)

        var steady = car.take(fix(21, 10.0, 310.0, TOWN_SPEED, 45.0))

        assertEquals(45.0, steady.heading!!, 0.01)

        for (second in 22..30) {
            val east = 10.0 + TOWN_SPEED * (second - 21)

            steady = car.take(fix(second, east, 315.0, TOWN_SPEED, EAST))
        }

        assertEquals(EAST, steady.heading!!, 0.01)
        assertEquals(145.0, eastOf(steady), 3.0)
    }

    @Test
    fun `a parked car keeps its heading and its place`() {
        val car = SteadyCar()
        val chance = Random(11)

        car.driveNorth(20)

        // The car brakes to a stop over five seconds.
        car.take(fix(21, 0.0, 313.5, 12.0, NORTH))
        car.take(fix(22, 0.0, 324.0, 9.0, NORTH))
        car.take(fix(23, 0.0, 331.5, 6.0, NORTH))
        car.take(fix(24, 0.0, 336.0, 3.0, NORTH))

        var parked = car.take(fix(25, 0.0, PARKED_NORTH, 0.0, null))

        for (second in 26..30) {
            parked = car.take(fix(second, 0.0, PARKED_NORTH, 0.0, null))
        }

        // Ten minutes parked. The place scatters by a few meters and
        // the receiver reports a heading that swings all the way
        // round, as a receiver does when it stands still.
        for (second in 31..630) {
            val raw =
                fix(
                    second,
                    chance.nextGaussian() * 2.5,
                    PARKED_NORTH + chance.nextGaussian() * 2.5,
                    chance.nextDouble() * 0.4,
                    chance.nextDouble() * 360.0,
                )

            val steady = car.take(raw)

            assertEquals(NORTH, steady.heading!!, 0.0)
            assertEquals(parked.latitude, steady.latitude, 0.0)
            assertEquals(parked.longitude, steady.longitude, 0.0)
        }
    }

    @Test
    fun `a crawl in traffic does not turn the map`() {
        val car = SteadyCar()

        car.driveNorth(20)

        // Walking pace, with a heading that wanders.
        var north = 300.0

        for (second in 21..60) {
            north += 1.5

            val wander = if (second % 2 == 0) 40.0 else 320.0
            val steady = car.take(fix(second, 0.0, north, 1.5, wander))

            assertEquals(NORTH, steady.heading!!, 0.0)
        }
    }

    @Test
    fun `a GPS jump is ignored`() {
        val car = SteadyCar()

        car.driveNorth(20)

        // One fix lands 80 meters to the side, then the track goes on.
        val jump = car.take(fix(21, 80.0, 315.0, TOWN_SPEED, NORTH))

        assertTrue(abs(eastOf(jump)) < 3.0)
        assertEquals(315.0, northOf(jump), 3.0)

        val after = car.take(fix(22, 0.0, 330.0, TOWN_SPEED, NORTH))

        assertTrue(abs(eastOf(after)) < 3.0)
        assertEquals(330.0, northOf(after), 3.0)
    }

    @Test
    fun `a tunnel with no fixes is picked up on the far side`() {
        val car = SteadyCar()

        val before = car.driveNorth(20)

        // Forty-five seconds with no fix at all. The car comes out
        // 600 meters on, heading east.
        val out = car.take(fix(66, 250.0, 850.0, TOWN_SPEED, EAST))

        assertTrue(metersApart(before, out) > 500.0)
        assertEquals(250.0, eastOf(out), 10.0)
        assertEquals(850.0, northOf(out), 10.0)

        // One fix is not enough to turn the map. The second agrees.
        assertEquals(NORTH, out.heading!!, 0.01)

        val next = car.take(fix(67, 265.0, 850.0, TOWN_SPEED, EAST))

        assertEquals(EAST, next.heading!!, 0.01)
    }

    @Test
    fun `a wide fix from a standing car turns nothing`() {
        val car = SteadyCar()

        car.driveNorth(20)

        // Wide fixes that report a speed and a heading that are not
        // there. A speed is never proof that the car stands, so the
        // car is followed. But nothing in a wide fix turns the map,
        // and the car ends up where its fixes are.
        for (second in 21..60) {
            val raw =
                fix(
                    second,
                    0.0,
                    300.0,
                    3.5,
                    200.0,
                    accuracy = WIDE_ACCURACY,
                )

            val steady = car.take(raw)

            assertEquals(NORTH, steady.heading!!, 0.0)

            // The filter needs a few fixes to come to rest.
            // The car stopped dead from town speed, which no car
            // can. The filter runs on for a while and comes back.
            if (second < 34) {
                continue
            }

            assertTrue(metersApart(steady, raw) < 10.0)
        }
    }

    @Test
    fun `a wide fix from a car that is clearly driving counts`() {
        val car = SteadyCar()

        car.driveNorth(20)

        var steady: CarPosition? = null

        for (second in 21..30) {
            val east = TOWN_SPEED * (second - 20)

            val raw =
                fix(
                    second,
                    east,
                    300.0,
                    TOWN_SPEED,
                    EAST,
                    accuracy = WIDE_ACCURACY,
                )

            steady = car.take(raw)
        }

        assertNotNull(steady)
        assertEquals(EAST, steady!!.heading!!, 0.01)
        assertEquals(TOWN_SPEED, steady.speed!!, 0.01)
    }

    @Test
    fun `a receiver with no speed or heading still turns the map`() {
        val car = SteadyCar()

        var steady: CarPosition? = null

        // East at town speed, with places only.
        for (second in 0..20) {
            val east = TOWN_SPEED * second

            steady = car.take(fix(second, east, 0.0, null, null))
        }

        assertEquals(EAST, steady!!.heading!!, 3.0)
    }

    @Test
    fun `there is no heading before the car has moved`() {
        val car = SteadyCar()

        val steady = car.take(fix(0, 0.0, 0.0, 0.0, null))

        assertNull(steady.heading)
    }

    @Test
    fun `a fix that arrives three seconds late changes nothing`() {
        val car = SteadyCar()

        val newest = car.driveNorth(40)

        // The fix for second 37 arrives after the one for second 40.
        val late = car.take(fix(37, 0.0, 555.0, TOWN_SPEED, NORTH))

        assertEquals(newest, late)

        // The drive goes on from where it was.
        val next = car.take(fix(41, 0.0, 615.0, TOWN_SPEED, NORTH))

        assertEquals(615.0, northOf(next), 2.0)
    }

    @Test
    fun `a late fix does not turn the map either`() {
        val car = SteadyCar()

        val newest = car.driveNorth(40)

        // Half a second old, and it points the other way.
        val late =
            car.take(
                fix(39, 0.0, 592.5, TOWN_SPEED, 180.0)
                    .copy(elapsed = 39_500),
            )

        assertEquals(newest, late)
        assertEquals(NORTH, late.heading!!, 0.0)
    }

    @Test
    fun `the same fix twice gives the same answer`() {
        val car = SteadyCar()

        car.driveNorth(40)

        val once = car.take(fix(41, 0.0, 615.0, TOWN_SPEED, NORTH))
        val twice = car.take(fix(41, 0.0, 615.0, TOWN_SPEED, NORTH))

        assertEquals(once, twice)
    }

    @Test
    fun `one wild heading at speed turns nothing`() {
        val car = SteadyCar()

        car.driveNorth(20)

        // One fix points backward. The next points north again.
        val wild = car.take(fix(21, 0.0, 315.0, TOWN_SPEED, 180.0))
        val after = car.take(fix(22, 0.0, 330.0, TOWN_SPEED, NORTH))

        assertEquals(NORTH, wild.heading!!, 0.0)
        assertEquals(NORTH, after.heading!!, 0.0)
    }

    @Test
    fun `the times of the fix are passed on`() {
        val car = SteadyCar()

        val raw = fix(7, 0.0, 0.0, 0.0, null).copy(time = 1_800_000_000L)
        val steady = car.take(raw)

        assertEquals(7 * SECOND, steady.elapsed)
        assertEquals(1_800_000_000L, steady.time)
    }
}
