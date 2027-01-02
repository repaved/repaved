package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

private const val TIME = 1_798_837_512_000L

class RunMarkTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun mark() = RunMark(File(folder.root, "log/run.txt"))

    @Test
    fun `a first start has no run before it`() {
        assertNull(mark().lastSeenOnScreen())
    }

    @Test
    fun `a run that was still on screen is found at the next start`() {
        mark().write(onScreen = true, now = TIME)

        assertEquals(TIME, mark().lastSeenOnScreen())
    }

    @Test
    fun `a run that left the screen the usual way is not`() {
        mark().write(onScreen = true, now = TIME)
        mark().write(onScreen = false, now = TIME + 1)

        assertNull(mark().lastSeenOnScreen())
    }

    @Test
    fun `a damaged note reads as no run`() {
        File(folder.root, "log").mkdirs()
        File(folder.root, "log/run.txt").writeText("on-scr")

        assertNull(mark().lastSeenOnScreen())
    }
}
