package app.repaved.launcher.drive

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.sqrt

// The made-up drives in scenarios/drives/, played through the
// steadying the way a worse receiver would report them.
private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

// While the real car moves, the shown car never stays put for more
// than this many fixes in a row.
private const val HELD_FIXES = 2

// The shown car is never farther from the fix than this, in meters.
// The worst is the Berlin corner with a receiver that claims 30
// meters: the filter runs 37 meters wide of a corner that no real
// car takes that fast. Every other drive stays within 25.
private const val NEVER_FARTHER = 40.0

// The real car moves when its fix says at least this, in meters a
// second. It is a slow walk.
private const val MOVING = 1.0

// A fix is due once a second. After a longer wait than this, in
// milliseconds, the signal was lost, and that fix is not judged.
private const val USUAL_GAP = 1_500L

// Each drive runs with this many rolls of the dice for each
// accuracy.
private const val ROLLS = 20

// The noise that is added: meters on each axis, meters a second, and
// degrees.
private const val SCATTER = 2.0

private const val SPEED_NOISE = 0.15

private const val HEADING_NOISE = 15.0

private const val FULL_TURN = 360.0

// The accuracy that the noisy receiver claims, in meters.
private val ACCURACIES = listOf(5.0, 10.0, 20.0, 30.0)

private fun metersApart(
    one: CarPosition,
    other: CarPosition,
): Double {
    val perDegreeEast =
        METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(one.latitude))

    val east = (one.longitude - other.longitude) * perDegreeEast
    val north = (one.latitude - other.latitude) * METERS_PER_DEGREE_NORTH

    return sqrt(east * east + north * north)
}

/** The fix as a worse receiver would report it. */
private fun noisy(
    fix: CarPosition,
    accuracy: Double,
    chance: Random,
): CarPosition {
    val perDegreeEast =
        METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(fix.latitude))

    val north = chance.nextGaussian() * SCATTER
    val east = chance.nextGaussian() * SCATTER
    val turn = chance.nextGaussian() * HEADING_NOISE
    val faster = chance.nextGaussian() * SPEED_NOISE

    return fix.copy(
        latitude = fix.latitude + north / METERS_PER_DEGREE_NORTH,
        longitude = fix.longitude + east / perDegreeEast,
        heading = fix.heading?.let { (it + turn).mod(FULL_TURN) },
        speed = fix.speed?.let { maxOf(0.0, it + faster) },
        accuracy = accuracy,
    )
}

/**
 * True when the fix says that the car moves, and the fix before it
 * came a second earlier.
 */
private fun movesAt(
    drive: List<CarPosition>,
    index: Int,
): Boolean {
    val speed = drive[index].speed ?: return false
    val waited = drive[index].elapsed - drive[index - 1].elapsed

    return speed >= MOVING &&
        waited <= USUAL_GAP
}

/**
 * Checks what the steadying showed for a drive. The shown car must
 * keep moving while the real car does, and stay near the fix.
 */
private fun assertFollowed(
    where: String,
    drive: List<CarPosition>,
    shown: List<CarPosition>,
) {
    var held = 0

    for (index in 1 until drive.size) {
        val moved = metersApart(shown[index], shown[index - 1]) > 0.05

        val holds =
            movesAt(drive, index) &&
                !moved

        held = if (holds) held + 1 else 0

        val away = metersApart(shown[index], drive[index])
        val here = "$where, fix $index"

        assertTrue("$here: held for $held fixes", held <= HELD_FIXES)
        assertTrue("$here: $away meters away", away <= NEVER_FARTHER)
    }
}

class SteadyCarTracksTest {
    @Test
    fun `every drive is followed as it was written`() {
        for (track in TEST_TRACKS) {
            val car = SteadyCar()
            val drive = positionsOf(track)

            assertFollowed(track.name, drive, drive.map(car::take))
        }
    }

    @Test
    fun `every drive is followed with a worse receiver`() {
        for (track in TEST_TRACKS) {
            val drive = positionsOf(track)

            for (accuracy in ACCURACIES) {
                for (roll in 1L..ROLLS) {
                    val car = SteadyCar()
                    val chance = Random(roll)

                    val shown =
                        drive.map { car.take(noisy(it, accuracy, chance)) }

                    val where = "${track.name}, accuracy $accuracy, roll $roll"

                    assertFollowed(where, drive, shown)
                }
            }
        }
    }

    @Test
    fun `the corner that froze the map on Jan 2 is followed`() {
        val track = TEST_TRACKS.single { it.name == "berlin-corner" }
        val drive = positionsOf(track)
        val car = SteadyCar()
        val shown = drive.map(car::take)
        val last = shown.last()

        assertFollowed(track.name, drive, shown)

        // It ends where the drive ends, facing down Unter den Linden.
        assertTrue(metersApart(last, drive.last()) < 5.0)
        assertTrue(last.heading!! in 75.0..95.0)
    }
}
