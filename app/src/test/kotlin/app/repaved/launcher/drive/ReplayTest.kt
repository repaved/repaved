package app.repaved.launcher.drive

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// The unit had been on for this long when the made-up drive began.
private const val DRIVE_BEGAN = 95_000L

// The test clock reads this when the replay begins. It is not the
// same as DRIVE_BEGAN, because a replay runs on another day.
private const val REPLAY_BEGAN = 7_000L

private const val FASTER = 8.0

private const val A_YEAR = 365L * 24 * 60 * 60 * 1_000

private fun fix(
    elapsed: Long,
    latitude: Double,
) = CarPosition(
    elapsed = elapsed,
    time = 1_791_969_160_000 + elapsed,
    latitude = latitude,
    longitude = 13.0,
    heading = null,
    speed = 11.0,
    accuracy = 4.0,
)

// Three fixes a second apart, then 20 seconds with no signal, then
// one more.
private val DRIVE =
    listOf(
        fix(DRIVE_BEGAN, 52.0),
        fix(DRIVE_BEGAN + 1_000, 52.1),
        fix(DRIVE_BEGAN + 2_000, 52.2),
        fix(DRIVE_BEGAN + 22_000, 52.3),
    )

// The same four moments on a unit whose clock was set back an hour
// after the second fix, and set right again before the last. The
// clock time then runs backward, stands still and leaps, while the
// elapsed time counts evenly.
private val DRIVE_WITH_A_CLOCK_THAT_JUMPS =
    listOf(
        DRIVE[0].copy(time = 1_791_969_160_000),
        DRIVE[1].copy(time = 1_791_969_161_000),
        DRIVE[2].copy(time = 1_791_965_562_000),
        DRIVE[3].copy(time = 1_791_969_182_000),
    )

// And on a unit that never learned what time it is.
private val DRIVE_WITH_NO_CLOCK = DRIVE.map { it.copy(time = null) }

// One position, and what the test clock read when it was handed out.
private data class Seen(
    val at: Long,
    val position: CarPosition,
)

// Replays a drive on the test's own clock, which jumps ahead instead
// of waiting, and notes when each position came out.
@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun TestScope.replayed(
    drive: List<CarPosition>,
    speed: Double,
): List<Seen> {
    val replay = Replay(speed) { currentTime }
    val seen = mutableListOf<Seen>()

    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
        replay.positions.filterNotNull().collect { position ->
            seen.add(Seen(currentTime, position))
        }
    }

    delay(REPLAY_BEGAN)
    replay.run(drive)

    return seen
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReplayTest {
    @Test
    fun `has no position before it runs`() {
        assertNull(Replay().positions.value)
    }

    @Test
    fun `gives the first position at once`() =
        runTest {
            val seen = replayed(DRIVE, NORMAL_SPEED)

            assertEquals(REPLAY_BEGAN, seen.first().at)
        }

    @Test
    fun `keeps the drive's time at normal speed`() =
        runTest {
            val seen = replayed(DRIVE, NORMAL_SPEED)

            assertEquals(
                listOf(0L, 1_000L, 2_000L, 22_000L),
                seen.map { it.at - REPLAY_BEGAN },
            )
        }

    @Test
    fun `keeps the drive's time when faster`() =
        runTest {
            val seen = replayed(DRIVE, FASTER)

            assertEquals(
                listOf(0L, 125L, 250L, 2_750L),
                seen.map { it.at - REPLAY_BEGAN },
            )
        }

    @Test
    fun `keeps time by the elapsed time when the clock jumps`() =
        runTest {
            // A replay that kept time by the clock would hand out the
            // third fix an hour early, which is at once, and the last
            // one an hour late.
            val seen = replayed(DRIVE_WITH_A_CLOCK_THAT_JUMPS, NORMAL_SPEED)

            assertEquals(
                listOf(0L, 1_000L, 2_000L, 22_000L),
                seen.map { it.at - REPLAY_BEGAN },
            )
        }

    @Test
    fun `keeps time when the clock jumps and the replay is faster`() =
        runTest {
            val seen = replayed(DRIVE_WITH_A_CLOCK_THAT_JUMPS, FASTER)

            assertEquals(
                listOf(0L, 125L, 250L, 2_750L),
                seen.map { it.at - REPLAY_BEGAN },
            )
        }

    @Test
    fun `keeps time for a drive that has no clock time at all`() =
        runTest {
            val seen = replayed(DRIVE_WITH_NO_CLOCK, NORMAL_SPEED)

            assertEquals(
                listOf(0L, 1_000L, 2_000L, 22_000L),
                seen.map { it.at - REPLAY_BEGAN },
            )

            assertEquals(
                DRIVE.map { it.elapsed - DRIVE_BEGAN },
                seen.map { it.position.elapsed - REPLAY_BEGAN },
            )
        }

    @Test
    fun `hands the clock time out as recorded, jumps and all`() =
        runTest {
            val seen = replayed(DRIVE_WITH_A_CLOCK_THAT_JUMPS, FASTER)

            assertEquals(
                DRIVE_WITH_A_CLOCK_THAT_JUMPS.map { it.time },
                seen.map { it.position.time },
            )
        }

    @Test
    fun `at normal speed each position carries the time it came out`() =
        runTest {
            val seen = replayed(DRIVE, NORMAL_SPEED)

            assertEquals(seen.map { it.at }, seen.map { it.position.elapsed })
        }

    @Test
    fun `a faster replay leaves the gaps between positions alone`() =
        runTest {
            val seen = replayed(DRIVE, FASTER)

            assertEquals(
                DRIVE.map { it.elapsed - DRIVE_BEGAN },
                seen.map { it.position.elapsed - REPLAY_BEGAN },
            )
        }

    @Test
    fun `hands out everything but the elapsed time as recorded`() =
        runTest {
            val seen = replayed(DRIVE, FASTER)

            assertEquals(
                DRIVE.map { it.copy(elapsed = 0) },
                seen.map { it.position.copy(elapsed = 0) },
            )
        }

    @Test
    fun `gives nothing new while the drive had no fixes`() =
        runTest {
            val replay = Replay { currentTime }

            backgroundScope.launch { replay.run(DRIVE) }

            // Ten seconds into the 20 with no signal.
            delay(12_000)

            assertEquals(52.2, replay.positions.value!!.latitude, 0.0)
        }

    @Test
    fun `keeps the last position when the drive is over`() =
        runTest {
            val replay = Replay { currentTime }

            replay.run(DRIVE)
            delay(60_000)

            assertEquals(52.3, replay.positions.value!!.latitude, 0.0)
        }

    @Test
    fun `a replay that is behind still hands out every position`() =
        runTest {
            // The unit is busy for a minute after the first position,
            // so the other three are all overdue at once. A listener
            // must still get each of them, not only the last.
            var busyFor = 0L
            val replay = Replay { currentTime + busyFor }
            val seen = mutableListOf<Double>()

            backgroundScope.launch {
                replay.positions.filterNotNull().collect { position ->
                    seen.add(position.latitude)
                }
            }

            val running = launch { replay.run(DRIVE) }

            runCurrent()
            busyFor = 60_000
            running.join()
            runCurrent()

            assertEquals(listOf(52.0, 52.1, 52.2, 52.3), seen)
        }

    @Test
    fun `a drive with an endless gap does not play all at once`() =
        runTest {
            // The largest time a file can hold, right after the
            // first. The math for the wait must not wrap around.
            val drive = listOf(fix(0, 52.0), fix(Long.MAX_VALUE, 52.1))
            val replay = Replay(FASTER) { currentTime }

            backgroundScope.launch { replay.run(drive) }

            delay(A_YEAR)

            assertEquals(52.0, replay.positions.value!!.latitude, 0.0)
        }

    @Test
    fun `can be handed out to the map before its drive is there`() =
        runTest {
            // A test build reads the drive off the main thread. The
            // map has the replay by then, and waits with no position.
            val replay = Replay { currentTime }

            assertNull(replay.positions.value)

            delay(3_000)
            backgroundScope.launch { replay.run(DRIVE) }
            runCurrent()

            val first = replay.positions.value!!

            assertEquals(52.0, first.latitude, 0.0)
            assertEquals(3_000L, first.elapsed)
        }

    @Test
    fun `an empty drive gives nothing and ends at once`() =
        runTest {
            val replay = Replay { currentTime }

            replay.run(emptyList())

            assertNull(replay.positions.value)
            assertEquals(0L, currentTime)
        }

    @Test
    fun `a speed below normal is played at normal speed`() =
        runTest {
            val seen = replayed(DRIVE, 0.0)

            assertEquals(22_000L, seen.last().at - REPLAY_BEGAN)
        }

    @Test
    fun `reads a typed speed`() {
        assertEquals(8.0, replaySpeedFrom("8"), 0.0)
        assertEquals(2.5, replaySpeedFrom(" 2.5 "), 0.0)
    }

    @Test
    fun `a typed speed that makes no sense gives normal speed`() {
        assertEquals(NORMAL_SPEED, replaySpeedFrom(null), 0.0)
        assertEquals(NORMAL_SPEED, replaySpeedFrom("fast"), 0.0)
        assertEquals(NORMAL_SPEED, replaySpeedFrom("0"), 0.0)
        assertEquals(NORMAL_SPEED, replaySpeedFrom("-4"), 0.0)
        assertEquals(NORMAL_SPEED, replaySpeedFrom("0.5"), 0.0)
        assertEquals(NORMAL_SPEED, replaySpeedFrom("NaN"), 0.0)
    }

    @Test
    fun `every track takes as long as it was driven at normal speed`() =
        runTest {
            for (track in TEST_TRACKS) {
                val drive = positionsOf(track)
                val began = currentTime

                Replay { currentTime }.run(drive)

                assertEquals(
                    track.name,
                    drive.last().elapsed - drive.first().elapsed,
                    currentTime - began,
                )
            }
        }

    @Test
    fun `every track takes an eighth as long at eight times the speed`() =
        runTest {
            for (track in TEST_TRACKS) {
                val drive = positionsOf(track)
                val length = drive.last().elapsed - drive.first().elapsed
                val began = currentTime

                Replay(FASTER) { currentTime }.run(drive)

                assertEquals(
                    track.name,
                    (length / FASTER).toLong(),
                    currentTime - began,
                )
            }
        }

    @Test
    fun `every position of every track comes out when it is due`() =
        runTest {
            for (track in TEST_TRACKS) {
                val drive = positionsOf(track)
                val seen = replayed(drive, FASTER)
                val began = seen.first().at

                assertEquals(track.name, drive.size, seen.size)

                assertEquals(
                    track.name,
                    drive.map {
                        ((it.elapsed - drive[0].elapsed) / FASTER)
                            .toLong()
                    },
                    seen.map { it.at - began },
                )
            }
        }
}
