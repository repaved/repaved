package app.repaved.launcher.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// Jan. 1, 2027, at 14:30:05 UTC, and 999 thousandths.
private const val CLOCK = 1_798_813_805_999L

private const val NAME_FOR_CLOCK = "drive-2027-01-01-143005.csv"

private const val FASTER = 8.0

private fun fix(
    elapsed: Long,
    latitude: Double = 52.0,
) = CarPosition(
    elapsed = elapsed,
    time = null,
    latitude = latitude,
    longitude = 13.0,
    heading = 90.0,
    speed = null,
    accuracy = 4.0,
)

// A source that gives out whatever a test puts in it.
private class HandFed(
    first: CarPosition? = null,
) : CarPositionSource {
    override val positions = MutableStateFlow(first)
}

private fun positionsIn(file: File): List<CarPosition> {
    val read = readDrive(file.inputStream())

    check(read is Drive) { "$read" }

    return read.positions
}

private fun recording(recorder: DriveRecorder): DriveRecording =
    recorder.recording.value

@OptIn(ExperimentalCoroutinesApi::class)
class DriveRecorderTest {
    @get:Rule
    val disk = TemporaryFolder()

    // A recorder that writes as soon as a position arrives, so a test
    // can read the file on its very next line.
    private fun TestScope.recorder(
        source: CarPositionSource,
        folder: File = File(disk.root, "drives"),
    ) = DriveRecorder(
        positions = source.positions,
        folder = folder,
        scope = backgroundScope,
        clock = { CLOCK },
        writeOn = UnconfinedTestDispatcher(testScheduler),
    )

    // A recorder whose disk does nothing until the test says so.
    private fun TestScope.slowDiskRecorder(source: CarPositionSource) =
        DriveRecorder(
            positions = source.positions,
            folder = File(disk.root, "drives"),
            scope = backgroundScope,
            clock = { CLOCK },
            writeOn = StandardTestDispatcher(testScheduler),
        )

    @Test
    fun `before anything is recorded there is no file`() =
        runTest {
            val recording = recorder(HandFed()).recording.value

            assertFalse(recording.running)
            assertFalse(recording.failed)
            assertNull(recording.file)
        }

    @Test
    fun `writes each position the source gives out`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            source.positions.value = fix(2_000)
            recorder.stop()

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(1_000), fix(2_000)), positionsIn(file))
        }

    @Test
    fun `says that it is running, and then where the file went`() =
        runTest {
            val recorder = recorder(HandFed())

            recorder.start()

            val during = recorder.recording.value

            recorder.stop()

            val after = recorder.recording.value

            assertTrue(during.running)
            assertFalse(after.running)
            assertFalse(after.failed)
            assertEquals(during.file, after.file)
            assertTrue(after.file!!.isFile)
        }

    @Test
    fun `names the file for the moment it began, in UTC`() =
        runTest {
            val recorder = recorder(HandFed())

            recorder.start()

            val file = recorder.recording.value.file!!

            assertEquals(NAME_FOR_CLOCK, file.name)
            assertEquals(File(disk.root, "drives"), file.parentFile)
        }

    @Test
    fun `starts with the position the source already holds`() =
        runTest {
            val recorder = recorder(HandFed(fix(500)))

            recorder.start()

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(500)), positionsIn(file))
        }

    @Test
    fun `the file is whole after every position`() =
        runTest {
            // The unit loses power when the car is switched off, so
            // nobody may get to call stop.
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()

            val file = recorder.recording.value.file!!

            assertEquals(emptyList<CarPosition>(), positionsIn(file))

            source.positions.value = fix(1_000)

            assertEquals(listOf(fix(1_000)), positionsIn(file))
        }

    @Test
    fun `writes every position when several arrive in one breath`() =
        runTest {
            // The disk is on a thread that has not run yet, as it is
            // when the unit is busy. A source holds only its newest
            // position, so a recorder that listened from that thread
            // would write the last of these and miss the rest.
            val source = HandFed()
            val recorder = slowDiskRecorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            source.positions.value = fix(2_000)
            source.positions.value = fix(3_000)
            runCurrent()

            val file = recorder.recording.value.file!!

            assertEquals(
                listOf(fix(1_000), fix(2_000), fix(3_000)),
                positionsIn(file),
            )
        }

    @Test
    fun `stopping still writes what came before the stop`() =
        runTest {
            val source = HandFed()
            val recorder = slowDiskRecorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            source.positions.value = fix(2_000)
            recorder.stop()
            source.positions.value = fix(3_000)
            runCurrent()

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(1_000), fix(2_000)), positionsIn(file))
        }

    @Test
    fun `writes every position that a coroutine hands out in one go`() =
        runTest {
            // This is a coroutine on the main thread that sets one
            // position after another with no pause. A listener that
            // is told "later" sees only the last of the hundred.
            val source = HandFed()
            val recorder = slowDiskRecorder(source)
            val drive = List(100) { index -> fix(index * 1_000L) }

            recorder.start()

            launch(Dispatchers.Unconfined) {
                for (position in drive) {
                    source.positions.value = position
                }
            }

            runCurrent()

            assertEquals(drive, positionsIn(recorder.recording.value.file!!))
        }

    @Test
    fun `writes both positions when a source hands out two for each fix`() =
        runTest {
            // A source that is fed through a channel, and hands out
            // the fix as it came and then the fix made steady. A
            // listener that is told "later" sees only the second.
            val source = HandFed()
            val recorder = slowDiskRecorder(source)
            val fixes = Channel<Long>(Channel.UNLIMITED)

            backgroundScope.launch(Dispatchers.Unconfined) {
                for (elapsed in fixes) {
                    source.positions.value = fix(elapsed, latitude = 52.0)
                    source.positions.value = fix(elapsed, latitude = 52.5)
                }
            }

            recorder.start()

            repeat(50) { index -> fixes.trySend(index * 1_000L) }

            runCurrent()

            val written = positionsIn(recorder.recording.value.file!!)

            assertEquals(100, written.size)
            assertEquals(52.0, written[0].latitude, 0.0)
            assertEquals(52.5, written[1].latitude, 0.0)
        }

    @Test
    fun `records any flow of positions, not only a source`() =
        runTest {
            val drive = listOf(fix(1_000), fix(2_000), fix(3_000))

            val recorder =
                DriveRecorder(
                    positions = drive.asFlow(),
                    folder = File(disk.root, "drives"),
                    scope = backgroundScope,
                    clock = { CLOCK },
                    writeOn = UnconfinedTestDispatcher(testScheduler),
                )

            recorder.start()

            assertEquals(drive, positionsIn(recorder.recording.value.file!!))
        }

    @Test
    fun `one bad value from a receiver does not cost the recording`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            source.positions.value = fix(2_000).copy(speed = -0.1)
            source.positions.value = fix(3_000).copy(latitude = 91.0)
            source.positions.value = fix(4_000)
            recorder.stop()

            val file = recorder.recording.value.file!!

            assertEquals(
                listOf(fix(1_000), fix(2_000), fix(4_000)),
                positionsIn(file),
            )
        }

    @Test
    fun `the file is a drive from its first moment`() =
        runTest {
            // The disk thread has not run at all yet.
            val recorder = slowDiskRecorder(HandFed(fix(1_000)))

            recorder.start()

            val file = recorder.recording.value.file!!

            assertEquals(emptyList<CarPosition>(), positionsIn(file))
        }

    @Test
    fun `ends the recording when the file is full`() =
        runTest {
            // Room for the column names and two fixes, and no more.
            val line = driveLine(fix(1_000))!!.length + 1
            val room = DRIVE_HEADER.length + 1 + 2 * line

            val source = HandFed()

            val recorder =
                DriveRecorder(
                    positions = source.positions,
                    folder = File(disk.root, "drives"),
                    scope = backgroundScope,
                    clock = { CLOCK },
                    writeOn = UnconfinedTestDispatcher(testScheduler),
                    limit = room.toLong(),
                )

            recorder.start()
            source.positions.value = fix(1_000)
            source.positions.value = fix(2_000)
            source.positions.value = fix(3_000)
            source.positions.value = fix(4_000)

            val file = recorder.recording.value.file!!

            assertFalse(recording(recorder).running)
            assertFalse(recording(recorder).failed)
            assertEquals(room.toLong(), file.length())
            assertEquals(listOf(fix(1_000), fix(2_000)), positionsIn(file))
        }

    @Test
    fun `says that it failed when its file is deleted under it`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)

            File(disk.root, "drives").deleteRecursively()

            source.positions.value = fix(2_000)

            assertFalse(recording(recorder).running)
            assertTrue(recording(recorder).failed)
        }

    @Test
    fun `starting after its scope has ended fails and makes no file`() =
        runTest {
            val recorder = recorder(HandFed(fix(1_000)))

            backgroundScope.cancel()
            recorder.start()

            assertFalse(recording(recorder).running)
            assertTrue(recording(recorder).failed)
            assertNull(recording(recorder).file)
            assertFalse(File(disk.root, "drives").exists())
        }

    @Test
    fun `a source with no position yet writes no line`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            source.positions.value = null
            source.positions.value = fix(2_000)
            recorder.stop()

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(1_000), fix(2_000)), positionsIn(file))
        }

    @Test
    fun `leaves out a position that is older than the last one`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(2_000)
            source.positions.value = fix(1_000)
            source.positions.value = fix(3_000)
            recorder.stop()

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(2_000), fix(3_000)), positionsIn(file))
        }

    @Test
    fun `leaves out a position that is not a place`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000, latitude = Double.NaN)
            source.positions.value = fix(2_000)
            recorder.stop()

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(2_000)), positionsIn(file))
        }

    @Test
    fun `writes nothing after it is stopped`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            recorder.stop()
            source.positions.value = fix(2_000)

            val file = recorder.recording.value.file!!

            assertEquals(listOf(fix(1_000)), positionsIn(file))
        }

    @Test
    fun `starting twice makes one recording`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            recorder.start()
            source.positions.value = fix(1_000)
            recorder.stop()

            val files = File(disk.root, "drives").list()!!.toList()

            assertEquals(listOf(NAME_FOR_CLOCK), files)
            assertEquals(1, positionsIn(recorder.recording.value.file!!).size)
        }

    @Test
    fun `stopping when nothing runs does nothing`() =
        runTest {
            val recorder = recorder(HandFed())

            recorder.stop()

            assertNull(recording(recorder).file)
            assertFalse(recording(recorder).failed)
        }

    @Test
    fun `a second recording never writes over the first`() =
        runTest {
            // The test clock stands still, as a unit's clock might
            // after it was set back.
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            recorder.stop()

            val first = recorder.recording.value.file!!

            recorder.start()
            source.positions.value = fix(2_000)
            recorder.stop()

            val second = recorder.recording.value.file!!

            assertEquals("drive-2027-01-01-143005-2.csv", second.name)
            assertEquals(listOf(fix(1_000)), positionsIn(first))

            // The second starts with what the source still held.
            assertEquals(listOf(fix(1_000), fix(2_000)), positionsIn(second))
        }

    @Test
    fun `a folder that cannot be made fails plainly and does not crash`() =
        runTest {
            // A plain file sits where the folder should go.
            val blocked = disk.newFile("not-a-folder")
            val recorder = recorder(HandFed(fix(1_000)), folder = blocked)

            recorder.start()

            assertFalse(recording(recorder).running)
            assertTrue(recording(recorder).failed)
            assertNull(recording(recorder).file)
        }

    @Test
    fun `starting again clears a failure`() =
        runTest {
            val blocked = disk.newFile("not-a-folder")
            val recorder = recorder(HandFed(), folder = blocked)

            recorder.start()
            blocked.delete()
            recorder.start()

            assertTrue(recording(recorder).running)
            assertFalse(recording(recorder).failed)
        }

    @Test
    fun `stops by itself when its scope ends`() =
        runTest {
            val source = HandFed()
            val recorder = recorder(source)

            recorder.start()
            source.positions.value = fix(1_000)
            backgroundScope.cancel()
            source.positions.value = fix(2_000)

            val file = recorder.recording.value.file!!

            assertFalse(recording(recorder).running)
            assertFalse(recording(recorder).failed)
            assertEquals(listOf(fix(1_000)), positionsIn(file))
        }

    @Test
    fun `a recorded replay of each track is that track again`() =
        runTest {
            // Replay a made-up drive, record what comes out, and read
            // the recording. Only the elapsed time may differ, by the
            // same amount on every line.
            for (track in TEST_TRACKS) {
                val drive = positionsOf(track)
                val replay = Replay(FASTER) { currentTime }
                val recorder = recorder(replay, File(disk.root, track.name))

                recorder.start()
                replay.run(drive)
                recorder.stop()

                val recorded = positionsIn(recorder.recording.value.file!!)
                val shift = drive.first().elapsed - recorded.first().elapsed

                assertEquals(
                    track.name,
                    drive,
                    recorded.map { it.copy(elapsed = it.elapsed + shift) },
                )
            }
        }
}
