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

        assertEquals(crash, nextStart.takeNew(TIME))
        assertEquals(crash, nextStart.last())
        assertTrue(nextStart.isUnseen())
    }

    @Test
    fun `a crash is handed out once`() {
        val files = CrashFiles(folder.root)

        files.write(crashOf(errorInOurCode()))

        assertNotNull(files.takeNew(TIME))
        assertNull(files.takeNew(TIME))
        assertNotNull(files.last())
    }

    @Test
    fun `the notice stays until someone closes it`() {
        val files = CrashFiles(folder.root)

        files.write(crashOf(errorInOurCode()))
        files.takeNew(TIME)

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
        files.takeNew(TIME)
        files.markSeen()
        files.write(newer)

        assertEquals(newer, files.takeNew(TIME))
        assertEquals(newer, files.last())
        assertTrue(files.isUnseen())
    }

    @Test
    fun `with no crash there is nothing to show`() {
        val files = CrashFiles(File(folder.root, "not-made-yet"))

        assertNull(files.takeNew(TIME))
        assertNull(files.last())
        assertFalse(files.isUnseen())

        files.dropOld(TIME)
    }

    @Test
    fun `a half-written record is not taken for a crash`() {
        File(folder.root, "new.txt.part").writeText("179883751")
        File(folder.root, "new.txt").writeText("cut sho")

        val files = CrashFiles(folder.root)

        assertNull(files.takeNew(TIME))
        assertNull(files.last())
    }

    @Test
    fun `the last crash is let go two weeks after it was picked up`() {
        val files = CrashFiles(folder.root)
        val pickedUp = TIME + 60_000

        files.write(crashOf(errorInOurCode()))
        files.takeNew(pickedUp)

        files.dropOld(pickedUp + TWO_WEEKS)

        assertNotNull(files.last())

        files.dropOld(pickedUp + TWO_WEEKS + 1_000)

        assertNull(files.last())
        assertFalse(files.isUnseen())
    }

    @Test
    fun `a crash stamped by a wrong clock is still shown`() {
        val files = CrashFiles(folder.root)

        // The unit thought it was years ago when the app crashed.
        val wrong =
            crashOf(
                errorInOurCode(),
            ).copy(time = TIME - 300 * TWO_WEEKS)

        files.write(wrong)

        assertEquals(wrong, files.takeNew(TIME))

        files.dropOld(TIME)

        assertEquals(wrong, files.last())
        assertTrue(files.isUnseen())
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
        assertEquals(TIME, files.takeNew(TIME)?.time)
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
