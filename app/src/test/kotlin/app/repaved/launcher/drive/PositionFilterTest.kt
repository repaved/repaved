package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

// Every track here is made up. They start at the Brandenburg Gate in
// Berlin, a public city center, and are laid out in meters east and
// north of it.
private const val ORIGIN_LATITUDE = 52.5163

private const val ORIGIN_LONGITUDE = 13.3777

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private val METERS_PER_DEGREE_EAST =
    111_320.0 * cos(Math.toRadians(ORIGIN_LATITUDE))

// A car in town, in meters a second. That is 54 km/h.
private const val TOWN_SPEED = 15.0

private const val NORTH = 0.0

private const val FULL_TURN = 360.0

private const val GOOD_ACCURACY = 5.0

/** A place in meters east and north of the origin. */
private class TrackSpot(
    val east: Double,
    val north: Double,
) {
    val latitude = ORIGIN_LATITUDE + north / METERS_PER_DEGREE_NORTH
    val longitude = ORIGIN_LONGITUDE + east / METERS_PER_DEGREE_EAST
}

private fun eastOf(place: FilteredPlace): Double =
    (place.longitude - ORIGIN_LONGITUDE) * METERS_PER_DEGREE_EAST

private fun northOf(place: FilteredPlace): Double =
    (place.latitude - ORIGIN_LATITUDE) * METERS_PER_DEGREE_NORTH

private fun metersBetween(
    place: FilteredPlace,
    spot: TrackSpot,
): Double {
    val east = eastOf(place) - spot.east
    val north = northOf(place) - spot.north

    return sqrt(east * east + north * north)
}

private fun PositionFilter.fix(
    spot: TrackSpot,
    seconds: Int,
    speed: Double?,
    heading: Double?,
    accuracy: Double = GOOD_ACCURACY,
    still: Boolean = false,
): FilteredPlace =
    update(
        fixLatitude = spot.latitude,
        fixLongitude = spot.longitude,
        seconds = seconds.toDouble(),
        accuracy = accuracy,
        speed = speed,
        heading = heading,
        still = still,
    )

/** Drives north at town speed for `seconds`, one fix a second. */
private fun PositionFilter.driveNorth(seconds: Int): FilteredPlace {
    var place = fix(TrackSpot(0.0, 0.0), 0, TOWN_SPEED, NORTH)

    for (second in 1..seconds) {
        val spot = TrackSpot(0.0, TOWN_SPEED * second)

        place = fix(spot, second, TOWN_SPEED, NORTH)
    }

    return place
}

class PositionFilterTest {
    @Test
    fun `a straight drive comes out steadier than its fixes`() {
        val filter = PositionFilter()
        val chance = Random(7)

        var rawSquares = 0.0
        var filteredSquares = 0.0
        var ahead = 0.0
        var counted = 0

        for (second in 0..120) {
            val truth = TrackSpot(0.0, TOWN_SPEED * second)

            val noisy =
                TrackSpot(
                    chance.nextGaussian() * 3,
                    TOWN_SPEED * second + chance.nextGaussian() * 3,
                )

            val place =
                filter.fix(
                    noisy,
                    second,
                    TOWN_SPEED + chance.nextGaussian() * 0.2,
                    (chance.nextGaussian() * 2).mod(FULL_TURN),
                )

            // The first ten seconds are the model settling in.
            if (second < 10) {
                continue
            }

            val rawEast = noisy.east - truth.east
            val rawNorth = noisy.north - truth.north

            rawSquares += rawEast * rawEast + rawNorth * rawNorth
            filteredSquares += metersBetween(place, truth).let { it * it }
            ahead += northOf(place) - truth.north
            counted += 1
        }

        val rawError = sqrt(rawSquares / counted)
        val filteredError = sqrt(filteredSquares / counted)

        assertTrue(filteredError < 0.8 * rawError)

        // It must not trail the car either.
        assertTrue(abs(ahead / counted) < 1.0)
    }

    @Test
    fun `one leap while moving is not taken`() {
        val filter = PositionFilter()

        filter.driveNorth(19)

        val leap = filter.fix(TrackSpot(40.0, 300.0), 20, TOWN_SPEED, NORTH)

        assertFalse(leap.taken)
        assertTrue(metersBetween(leap, TrackSpot(0.0, 300.0)) < 3.0)

        val next = filter.fix(TrackSpot(0.0, 315.0), 21, TOWN_SPEED, NORTH)

        assertTrue(next.taken)
    }

    @Test
    fun `a shift that lasts while moving is taken by the third fix`() {
        val filter = PositionFilter()

        filter.driveNorth(19)

        val first = filter.fix(TrackSpot(40.0, 300.0), 20, TOWN_SPEED, NORTH)
        val second = filter.fix(TrackSpot(40.0, 315.0), 21, TOWN_SPEED, NORTH)
        val third = filter.fix(TrackSpot(40.0, 330.0), 22, TOWN_SPEED, NORTH)

        assertFalse(first.taken)
        assertFalse(second.taken)
        assertTrue(third.taken)
        assertTrue(metersBetween(third, TrackSpot(40.0, 330.0)) < 1.0)
    }

    @Test
    fun `a stopped car ignores a leap that lasts ten seconds`() {
        val filter = PositionFilter()
        val chance = Random(3)
        var second = 20

        filter.driveNorth(19)

        // Thirty seconds at a red light, with the usual scatter.
        repeat(30) {
            val scattered =
                TrackSpot(
                    chance.nextGaussian() * 2,
                    285.0 + chance.nextGaussian() * 2,
                )

            filter.fix(scattered, second, 0.0, null)
            second += 1
        }

        // A reflection puts the fix 60 meters to the side.
        repeat(10) {
            val leap = filter.fix(TrackSpot(60.0, 285.0), second, 0.0, null)

            assertFalse(leap.taken)
            assertTrue(metersBetween(leap, TrackSpot(0.0, 285.0)) < 5.0)
            second += 1
        }

        val back = filter.fix(TrackSpot(1.0, 285.0), second, 0.0, null)

        assertTrue(back.taken)
    }

    @Test
    fun `a car at rest never takes a leap`() {
        val filter = PositionFilter()
        var second = 20

        filter.driveNorth(19)

        repeat(30) {
            filter.fix(TrackSpot(0.0, 285.0), second, 0.0, null, still = true)
            second += 1
        }

        repeat(60) {
            val leap =
                filter.fix(
                    TrackSpot(60.0, 285.0),
                    second,
                    0.0,
                    null,
                    still = true,
                )

            assertFalse(leap.taken)
            second += 1
        }
    }

    @Test
    fun `the first fix after a tunnel is taken`() {
        val filter = PositionFilter()

        filter.driveNorth(19)

        // Forty seconds with no fix. The road bent east inside.
        val out = filter.fix(TrackSpot(350.0, 700.0), 60, TOWN_SPEED, 90.0)

        assertTrue(out.taken)
        assertTrue(metersBetween(out, TrackSpot(350.0, 700.0)) < 10.0)
    }

    @Test
    fun `a gap of more than two minutes starts over`() {
        val filter = PositionFilter()

        filter.driveNorth(19)

        val far = TrackSpot(5_000.0, 5_000.0)
        val out = filter.fix(far, 200, 0.0, null)

        assertTrue(out.taken)
        assertTrue(metersBetween(out, far) < 0.01)
    }

    @Test
    fun `a fix from the past is not taken`() {
        val filter = PositionFilter()

        filter.driveNorth(19)

        val late = filter.fix(TrackSpot(0.0, 0.0), 19, TOWN_SPEED, NORTH)

        assertFalse(late.taken)
    }

    @Test
    fun `a fix that arrives three seconds late changes nothing`() {
        val filter = PositionFilter()

        val newest = filter.driveNorth(19)

        // The fix for second 16 arrives after the one for second 19.
        val late = filter.fix(TrackSpot(0.0, 240.0), 16, TOWN_SPEED, NORTH)

        assertFalse(late.taken)
        assertEquals(newest.latitude, late.latitude, 0.0)
        assertEquals(newest.longitude, late.longitude, 0.0)

        // The drive goes on from where it was, not from the late fix.
        val next = filter.fix(TrackSpot(0.0, 300.0), 20, TOWN_SPEED, NORTH)

        assertTrue(next.taken)
        assertTrue(metersBetween(next, TrackSpot(0.0, 300.0)) < 1.0)
    }

    @Test
    fun `a car that leaves its rest is placed by its next fixes`() {
        val filter = PositionFilter()
        var second = 20

        filter.driveNorth(19)

        // A minute at rest. The model becomes sure of the place.
        repeat(60) {
            filter.fix(TrackSpot(0.0, 285.0), second, 0.0, null, still = true)
            second += 1
        }

        // The car pulls away: 6, 12 and 19 meters on.
        filter.fix(TrackSpot(0.0, 291.0), second, 4.0, NORTH)
        filter.fix(TrackSpot(0.0, 297.0), second + 1, 6.0, NORTH)

        val third = filter.fix(TrackSpot(0.0, 304.0), second + 2, 7.0, NORTH)

        assertTrue(metersBetween(third, TrackSpot(0.0, 304.0)) < 2.0)
    }

    @Test
    fun `the course follows the drive when fixes have no heading`() {
        val filter = PositionFilter()

        // Northeast, with places only.
        for (second in 0..20) {
            val along = 10.0 * second

            filter.fix(TrackSpot(along, along), second, null, null)
        }

        val course = filter.course

        assertNotNull(course)
        assertEquals(45.0, course!!, 3.0)
        assertEquals(14.1, filter.speed, 1.0)
    }

    @Test
    fun `a stopped car has no course`() {
        val filter = PositionFilter()
        var second = 20

        filter.driveNorth(19)

        repeat(10) {
            filter.fix(TrackSpot(0.0, 285.0), second, 0.0, null)
            second += 1
        }

        assertNull(filter.course)
    }

    @Test
    fun `there is no course before the first fix`() {
        assertNull(PositionFilter().course)
    }
}
