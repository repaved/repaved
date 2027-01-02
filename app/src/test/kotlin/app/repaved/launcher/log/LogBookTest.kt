package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.ZoneId
import java.util.concurrent.Executor

private val BERLIN = ZoneId.of("Europe/Berlin")

private const val TIME = 1_798_837_512_000L

private const val SINCE_START = 300L

// Runs the work at once, so a test can look at the result right away.
private val AT_ONCE = Executor { work -> work.run() }

class LogBookTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun store() = LogStore(folder.root, BERLIN)

    private fun book() =
        LogBook(
            store = store(),
            clock = { TIME },
            sinceStart = { SINCE_START },
            worker = AT_ONCE,
        )

    @Test
    fun `an event is stamped and kept`() {
        val book = book()

        book.open { emptyList() }
        book.write(LogKind.MARK, mapOf(Fact.ZOOM to "17.10"))

        val expected =
            LogEvent(
                TIME,
                SINCE_START,
                LogKind.MARK,
                mapOf(Fact.ZOOM to "17.10"),
            )

        assertEquals(listOf(expected), store().readAll())
        assertEquals(listOf(expected), book.recent.value)
    }

    @Test
    fun `the newest event is listed first`() {
        val book = book()

        book.open { emptyList() }
        book.write(LogKind.START)
        book.write(LogKind.FIRST_PICTURE)

        assertEquals(
            listOf(LogKind.FIRST_PICTURE, LogKind.START),
            book.recent.value.map { it.kind },
        )
    }

    @Test
    fun `the numbers are kept but not listed`() {
        val book = book()

        book.open { emptyList() }
        book.write(LogKind.START)
        book.write(LogKind.FRAMES)
        book.write(LogKind.MEMORY)
        book.write(LogKind.FILLS)

        assertEquals(1, book.recent.value.size)
        assertEquals(4, store().readAll().size)
    }

    @Test
    fun `a crash from the run before sits above this run's start`() {
        val crash = LogEvent(TIME - 9_000, 61_000, LogKind.CRASH)
        val book = book()

        book.open { listOf(crash) }
        book.write(LogKind.START)

        assertEquals(
            listOf(LogKind.CRASH, LogKind.START),
            store().readAll().map { it.kind },
        )

        assertEquals(
            listOf(LogKind.START, LogKind.CRASH),
            book.recent.value.map { it.kind },
        )
    }

    @Test
    fun `a look back that fails still leaves the list on the screen`() {
        val earlier = book()

        earlier.open { emptyList() }
        earlier.write(LogKind.START)

        val later = book()

        later.open { error("The crash folder could not be read.") }

        assertEquals(
            listOf(LogKind.START),
            later.recent.value.map { it.kind },
        )
    }

    @Test
    fun `a new start lists what earlier runs wrote`() {
        val earlier = book()

        earlier.open { emptyList() }
        earlier.write(LogKind.START)
        earlier.write(LogKind.MARK)

        val later = book()

        later.open { emptyList() }

        assertEquals(
            listOf(LogKind.MARK, LogKind.START),
            later.recent.value.map { it.kind },
        )
    }

    @Test
    fun `the list stops at its limit and the file does not`() {
        val book = book()

        book.open { emptyList() }

        repeat(EVENTS_SHOWN + 20) { book.write(LogKind.MARK) }

        assertEquals(EVENTS_SHOWN, book.recent.value.size)
        assertEquals(EVENTS_SHOWN + 20, store().readAll().size)
    }

    @Test
    fun `the whole log is handed over for a report`() {
        val book = book()
        var handed = emptyList<LogEvent>()

        book.open { emptyList() }
        book.write(LogKind.START)
        book.write(LogKind.FRAMES)
        book.withAll { events -> handed = events }

        assertEquals(
            listOf(LogKind.START, LogKind.FRAMES),
            handed.map { it.kind },
        )
    }

    @Test
    fun `storage that fails does not stop the app`() {
        // A file where the folder should be makes every write fail.
        val blocked = folder.newFile("not-a-folder")

        val book =
            LogBook(
                store = LogStore(blocked, BERLIN),
                clock = { TIME },
                sinceStart = { SINCE_START },
                worker = AT_ONCE,
            )

        book.open { emptyList() }
        book.write(LogKind.START)

        assertEquals(emptyList<LogEvent>(), book.recent.value)
    }
}
