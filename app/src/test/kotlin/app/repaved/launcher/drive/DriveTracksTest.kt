package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

private const val EARTH_RADIUS = 6_371_008.8

// No track may wander this far from its city center, in meters. It
// keeps a made-up drive downtown, where anyone may be.
private const val NEAR_THE_CENTER = 2_000.0

// A fix is due about once a second.
private const val USUAL_GAP = 1_100L

// Longer than this between two fixes, in milliseconds, is a stretch
// with no signal.
private const val LOST_SIGNAL = 10_000L

// Slower than this, in meters a second, is standing still.
private const val STANDING_STILL = 0.5

private const val FIXES_AT_A_LIGHT = 10

// A turn onto a cross street changes the heading by at least this
// much, within this many fixes.
private const val A_TURN = 60.0

private const val FIXES_IN_A_TURN = 12

private const val HALF_TURN = 180.0

private const val FULL_TURN = 360.0

// Good enough over two kilometers. The ground is treated as flat.
private fun metersBetween(
    latitude: Double,
    longitude: Double,
    otherLatitude: Double,
    otherLongitude: Double,
): Double {
    val north = Math.toRadians(otherLatitude - latitude)
    val squeeze = cos(Math.toRadians(latitude))
    val east = Math.toRadians(otherLongitude - longitude) * squeeze

    return hypot(north, east) * EARTH_RADIUS
}

private fun turnBetween(
    heading: Double,
    other: Double,
): Double {
    val apart = abs(other - heading).mod(FULL_TURN)

    if (apart > HALF_TURN) {
        return FULL_TURN - apart
    }

    return apart
}

private fun sharpestTurn(drive: List<CarPosition>): Double {
    val headings = drive.map { it.heading }

    return headings
        .windowed(FIXES_IN_A_TURN)
        .mapNotNull { window ->
            val from = window.first() ?: return@mapNotNull null
            val to = window.last() ?: return@mapNotNull null

            turnBetween(from, to)
        }.max()
}

private fun longestStandstill(drive: List<CarPosition>): Int {
    var longest = 0
    var current = 0

    for (position in drive) {
        val speed = position.speed

        if (speed != null && speed < STANDING_STILL) {
            current += 1
        } else {
            current = 0
        }

        longest = maxOf(longest, current)
    }

    return longest
}

private fun gapsIn(drive: List<CarPosition>): List<Long> =
    drive.zipWithNext { before, after -> after.elapsed - before.elapsed }

class DriveTracksTest {
    @Test
    fun `there is a track for each city that 0_1 must pass in`() {
        val names = TEST_TRACKS.map { it.name }

        // After the five cities come the misses that became tests.
        assertEquals(
            listOf(
                "berlin",
                "london",
                "sydney",
                "tokyo",
                "naples",
                "berlin-corner",
            ),
            names,
        )
    }

    @Test
    fun `every track reads back as written`() {
        for (track in TEST_TRACKS) {
            val drive = positionsOf(track)

            assertEquals(track.name, Drive(drive), readDrive(writeDrive(drive)))
        }
    }

    @Test
    fun `every track is written the way the recorder writes`() {
        // The comments at the top are for people. Below them, a track
        // must be what the app itself would write for that drive.
        for (track in TEST_TRACKS) {
            val written =
                trackFile(track)
                    .readLines()
                    .filter { !it.startsWith("#") }
                    .joinToString(separator = "\n", postfix = "\n")

            assertEquals(track.name, written, writeDrive(positionsOf(track)))
        }
    }

    @Test
    fun `every track stays in its public city center`() {
        for (track in TEST_TRACKS) {
            val farthest =
                positionsOf(track).maxOf { position ->
                    metersBetween(
                        track.centerLatitude,
                        track.centerLongitude,
                        position.latitude,
                        position.longitude,
                    )
                }

            assertTrue(
                "${track.name} goes $farthest meters from its center",
                farthest < NEAR_THE_CENTER,
            )
        }
    }

    @Test
    fun `every track is a few minutes of one fix a second`() {
        for (track in TEST_TRACKS) {
            val drive = positionsOf(track)
            val usual = gapsIn(drive).count { it <= USUAL_GAP }

            assertTrue(track.name, drive.size > 100)
            assertTrue(track.name, usual >= drive.size - 2)
        }
    }

    @Test
    fun `every track turns onto a cross street`() {
        for (track in TEST_TRACKS) {
            val sharpest = sharpestTurn(positionsOf(track))

            assertTrue(
                "${track.name} turns by $sharpest degrees at most",
                sharpest > A_TURN,
            )
        }
    }

    @Test
    fun `every track waits at a light after it has been moving`() {
        for (track in TEST_TRACKS) {
            // The first fixes are a car that has not pulled off yet,
            // so look for the wait after the first fix with a heading.
            val drive = positionsOf(track).dropWhile { it.heading == null }

            assertTrue(
                track.name,
                longestStandstill(drive) >= FIXES_AT_A_LIGHT,
            )
        }
    }

    @Test
    fun `every track has one stretch with no fixes`() {
        for (track in TEST_TRACKS) {
            val lost = gapsIn(positionsOf(track)).filter { it > LOST_SIGNAL }

            assertEquals(track.name, 1, lost.size)
        }
    }

    @Test
    fun `every track has fixes that do not know heading or speed`() {
        for (track in TEST_TRACKS) {
            val drive = positionsOf(track)

            // A car that stands still has no heading, and the first
            // fix after the signal comes back has no speed either.
            assertTrue(track.name, drive.any { it.heading == null })
            assertTrue(track.name, drive.any { it.speed == null })
            assertTrue(track.name, drive.any { it.speed == 0.0 })
        }
    }
}
