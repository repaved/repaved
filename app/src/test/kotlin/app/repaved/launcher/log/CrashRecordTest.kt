package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Duration

private const val TIME = 1_798_837_512_000L

private const val SINCE_START = 61_000L

// The number of the run that picks a crash up.
private const val RUN = 7

private val BUILD =
    mapOf(
        Fact.VERSION to "0.1.0",
        Fact.BUILD to "car",
        Fact.COMMIT to "290096b",
    )

private val TWO_WEEKS = Duration.ofDays(14).toMillis()

private fun crashOf(error: Throwable): LogEvent =
    crashEvent(error, "main", TIME, SINCE_START, BUILD)

/** An error that passed through a line of our own code. */
private fun errorInOurCode(): IllegalStateException {
    val error = IllegalStateException("The map had no style.")

    error.stackTrace =
        arrayOf(
            StackTraceElement("java.util.Objects", "check", "Objects.java", 9),
            StackTraceElement(
                "app.repaved.launcher.map.MapStyleKt",
                "mapStyle",
                "MapStyle.kt",
                52,
            ),
            StackTraceElement(
                "app.repaved.launcher.MainActivity",
                "onCreate",
                "MainActivity.kt",
                30,
            ),
        )

    return error
}

class CrashRecordTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a crash is named for the first line of ours it passed`() {
        val crash = crashOf(errorInOurCode())

        assertEquals(LogKind.CRASH, crash.kind)
        assertEquals(TIME, crash.time)
        assertEquals(SINCE_START, crash.sinceStart)
        assertEquals("IllegalStateException", crash.facts[Fact.WHAT])
        assertEquals("The map had no style.", crash.facts[Fact.WHY])
        assertEquals("MapStyle.kt", crash.facts[Fact.WHERE])
        assertEquals("52", crash.facts[Fact.LINE])
        assertEquals("main", crash.facts[Fact.THREAD])
        assertEquals("0.1.0", crash.facts[Fact.VERSION])
        assertEquals("car", crash.facts[Fact.BUILD])
        assertEquals("290096b", crash.facts[Fact.COMMIT])
    }

    @Test
    fun `a wrapped crash is named for what first went wrong`() {
        val wrapped = RuntimeException("Could not start.", errorInOurCode())
        val crash = crashOf(wrapped)

        assertEquals("IllegalStateException", crash.facts[Fact.WHAT])
        assertEquals("MapStyle.kt", crash.facts[Fact.WHERE])

        // The trace still holds the whole chain.
        val trace = crash.facts[Fact.TRACE].orEmpty()

        assertTrue(trace.contains("RuntimeException: Could not start."))
        assertTrue(trace.contains("Caused by"))
    }

    @Test
    fun `a crash outside our code is named for where it happened`() {
        val error = OutOfMemoryError()

        error.stackTrace =
            arrayOf(StackTraceElement("android.Bitmap", "make", "B.java", 7))

        val crash = crashOf(error)

        assertEquals("OutOfMemoryError", crash.facts[Fact.WHAT])
        assertEquals("", crash.facts[Fact.WHY])
        assertEquals("B.java", crash.facts[Fact.WHERE])
    }

    @Test
    fun `an optimized build has no file to name, and does not guess`() {
        val error = IllegalStateException("The map had no style.")

        error.stackTrace =
            arrayOf(
                StackTraceElement(
                    "app.repaved.launcher.map.MapStyleKt",
                    "mapStyle",
                    "r8-map-id-43fc43e36d4daef0e54958e567b9c8f8",
                    11,
                ),
            )

        val crash = crashOf(error)

        assertNull(crash.facts[Fact.WHERE])
        assertNull(crash.facts[Fact.LINE])
        assertTrue(crash.facts[Fact.TRACE].orEmpty().contains("r8-map-id-"))
    }

    @Test
    fun `a crash with no trace at all is still written`() {
        val error = IllegalStateException("No trace.")

        error.stackTrace = emptyArray()

        val crash = crashOf(error)

        assertNull(crash.facts[Fact.WHERE])
        assertEquals("No trace.", crash.facts[Fact.WHY])
    }

    @Test
    fun `a crash is written down and read back at the next start`() {
        val crash = crashOf(errorInOurCode())

        // The app dies right after this.
        CrashFiles(folder.root).write(crash)

        // The next start is a new program that finds the file.
        val nextStart = CrashFiles(folder.root)

        assertEquals(crash, nextStart.takeNew(RUN))
        assertEquals(crash, nextStart.last())
        assertTrue(nextStart.isUnseen())
    }

    @Test
    fun `a crash is handed out once`() {
        val files = CrashFiles(folder.root)

        files.write(crashOf(errorInOurCode()))

        assertNotNull(files.takeNew(RUN))
        assertNull(files.takeNew(RUN))
        assertNotNull(files.last())
    }

    @Test
    fun `the notice stays until someone closes it`() {
        val files = CrashFiles(folder.root)

        files.write(crashOf(errorInOurCode()))
        files.takeNew(RUN)

        // A start in between does not close it.
        assertTrue(CrashFiles(folder.root).isUnseen())

        files.markSeen()

        assertFalse(CrashFiles(folder.root).isUnseen())
        assertNotNull(files.last())
    }

    @Test
    fun `a newer crash takes the place of the last one`() {
        val files = CrashFiles(folder.root)
        val older = crashOf(errorInOurCode())
        val newer = older.copy(time = TIME + 5_000)

        files.write(older)
        files.takeNew(RUN)
        files.markSeen()
        files.write(newer)

        assertEquals(newer, files.takeNew(RUN))
        assertEquals(newer, files.last())
        assertTrue(files.isUnseen())
    }

    @Test
    fun `with no crash there is nothing to show`() {
        val files = CrashFiles(File(folder.root, "not-made-yet"))

        assertNull(files.takeNew(RUN))
        assertNull(files.last())
        assertFalse(files.isUnseen())

        files.dropOld(oldestRunKept = RUN)
    }

    @Test
    fun `a half-written record is not taken for a crash`() {
        File(folder.root, "new.txt.part").writeText("179883751")
        File(folder.root, "new.txt").writeText("cut sho")

        val files = CrashFiles(folder.root)

        assertNull(files.takeNew(RUN))
        assertNull(files.last())
    }

    @Test
    fun `the last crash is let go when the log lets go of its run`() {
        val files = CrashFiles(folder.root)

        files.write(crashOf(errorInOurCode()))
        files.takeNew(RUN)
        files.markSeen()

        // The log still holds the run that found the crash.
        files.dropOld(oldestRunKept = RUN)

        assertNotNull(files.last())

        // That run has gone from the log.
        files.dropOld(oldestRunKept = RUN + 1)

        assertNull(files.last())
    }

    @Test
    fun `the notice stays until it is closed, however old the crash`() {
        val files = CrashFiles(folder.root)

        files.write(crashOf(errorInOurCode()))
        files.takeNew(RUN)

        // The log has long let go of the run that found it.
        files.dropOld(oldestRunKept = RUN + 500)

        assertNotNull(files.last())
        assertTrue(files.isUnseen())
    }

    @Test
    fun `a wrong clock takes neither the crash nor its notice`() {
        val files = CrashFiles(folder.root)

        // The unit thought it was years ago when the app crashed, and
        // still did at the next start, which showed the notice. Then
        // the clock was set. No time is asked for here, so there is
        // none to get wrong.
        val wrong =
            crashOf(
                errorInOurCode(),
            ).copy(time = TIME - 300 * TWO_WEEKS)

        files.write(wrong)

        assertEquals(wrong, files.takeNew(RUN))

        files.dropOld(oldestRunKept = RUN)

        val later = CrashFiles(folder.root)

        later.dropOld(oldestRunKept = RUN)

        assertEquals(wrong, later.last())
        assertTrue(later.isUnseen())
    }

    @Test
    fun `the catcher writes the crash and then lets the app die`() {
        val files = CrashFiles(folder.root)
        val error = errorInOurCode()
        var passedOn: Throwable? = null

        val catcher =
            CrashCatcher(
                files = files,
                build = BUILD,
                clock = { TIME },
                sinceStart = { SINCE_START },
                next = { _, thrown -> passedOn = thrown },
            )

        catcher.uncaughtException(Thread.currentThread(), error)

        assertSame(error, passedOn)
        assertEquals(crashOf(error).facts[Fact.WHERE], "MapStyle.kt")
        assertEquals(TIME, files.takeNew(RUN)?.time)
    }

    @Test
    fun `a record that cannot be written does not hide the crash`() {
        // A file where the folder should be makes every write fail.
        val blocked = folder.newFile("not-a-folder")
        val error = errorInOurCode()
        var passedOn: Throwable? = null

        val catcher =
            CrashCatcher(
                files = CrashFiles(blocked),
                build = BUILD,
                clock = { TIME },
                sinceStart = { SINCE_START },
                next = { _, thrown -> passedOn = thrown },
            )

        catcher.uncaughtException(Thread.currentThread(), error)

        assertSame(error, passedOn)
    }
}
