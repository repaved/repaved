package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

private val BERLIN = ZoneId.of("Europe/Berlin")

private const val MILLIS_IN_HOUR = 3_600_000L

/** Noon on a day in Berlin, as clock time. */
private fun noon(day: String): Long =
    LocalDate
        .parse(day)
        .atTime(12, 0)
        .atZone(BERLIN)
        .toInstant()
        .toEpochMilli()

private fun mark(time: Long) = LogEvent(time, 0, LogKind.MARK)

class LogStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun names(): List<String> =
        folder.root
            .list()
            .orEmpty()
            .sorted()

    @Test
    fun `each day gets a file of its own`() {
        val store = LogStore(folder.root, BERLIN)

        store.add(mark(noon("2027-01-01")), noon("2027-01-01"))
        store.add(mark(noon("2027-01-02")), noon("2027-01-02"))

        assertEquals(
            listOf("log-2027-01-01.txt", "log-2027-01-02.txt"),
            names(),
        )
    }

    @Test
    fun `it reads everything back, oldest first`() {
        val store = LogStore(folder.root, BERLIN)
        val first = mark(noon("2027-01-01"))
        val second = mark(noon("2027-01-01") + 1)
        val third = mark(noon("2027-01-02"))

        store.add(first, first.time)
        store.add(second, second.time)
        store.add(third, third.time)

        assertEquals(listOf(first, second, third), store.readAll())
    }

    @Test
    fun `the log rolls over at two weeks`() {
        val store = LogStore(folder.root, BERLIN)

        store.add(mark(noon("2027-01-01")), noon("2027-01-01"))
        store.add(mark(noon("2027-01-02")), noon("2027-01-02"))
        store.add(mark(noon("2027-01-15")), noon("2027-01-15"))

        // On the 15th, the 1st is exactly two weeks old. It stays.
        store.dropOldDays(noon("2027-01-15"))

        assertEquals(3, names().size)

        // On the 16th, the 1st is more than two weeks old. It goes,
        // and the 2nd stays one more day.
        store.dropOldDays(noon("2027-01-16"))

        assertEquals(
            listOf("log-2027-01-02.txt", "log-2027-01-15.txt"),
            names(),
        )
    }

    @Test
    fun `the day turns at midnight where the unit is`() {
        val store = LogStore(folder.root, BERLIN)
        val lateEvening = noon("2027-01-01") + 11 * MILLIS_IN_HOUR
        val earlyMorning = noon("2027-01-01") + 13 * MILLIS_IN_HOUR

        store.add(mark(lateEvening), lateEvening)
        store.add(mark(earlyMorning), earlyMorning)

        assertEquals(
            listOf("log-2027-01-01.txt", "log-2027-01-02.txt"),
            names(),
        )
    }

    @Test
    fun `a clock that runs behind does not write into an old day`() {
        val store = LogStore(folder.root, BERLIN)

        store.add(mark(noon("2027-01-10")), noon("2027-01-10"))

        // The unit starts cold and thinks it is 2019 for a minute.
        val wrong = noon("2019-09-01")

        store.add(mark(wrong), wrong)

        assertEquals(listOf("log-2027-01-10.txt"), names())
        assertEquals(2, store.readAll().size)

        // Nothing is thrown away on the word of that clock either.
        store.dropOldDays(wrong)

        assertEquals(2, store.readAll().size)
    }

    @Test
    fun `a damaged line does not hide the lines around it`() {
        val store = LogStore(folder.root, BERLIN)
        val time = noon("2027-01-01")

        store.add(mark(time), time)
        File(folder.root, "log-2027-01-01.txt").appendText("179883\n")
        store.add(mark(time + 1), time + 1)

        assertEquals(listOf(mark(time), mark(time + 1)), store.readAll())
    }

    @Test
    fun `a line torn by a power cut costs only itself`() {
        val store = LogStore(folder.root, BERLIN)
        val time = noon("2027-01-01")

        store.add(mark(time), time)

        // The power goes while the next line is half written.
        File(folder.root, "log-2027-01-01.txt").appendText("1798837\t12")

        // The next start mends the file and writes on.
        store.mendLastLine()
        store.mendLastLine()
        store.add(mark(time + 5), time + 5)

        assertEquals(listOf(mark(time), mark(time + 5)), store.readAll())
    }

    @Test
    fun `a file that is not a day of the log is left alone`() {
        val store = LogStore(folder.root, BERLIN)
        val other = folder.newFile("run.txt")

        store.add(mark(noon("2027-01-01")), noon("2027-01-01"))
        store.dropOldDays(noon("2028-01-01"))

        assertTrue(other.exists())
        assertFalse(File(folder.root, "log-2027-01-01.txt").exists())
    }

    @Test
    fun `the newest come first, and only as many as asked for`() {
        val store = LogStore(folder.root, BERLIN)
        val monday = noon("2027-01-04")
        val tuesday = noon("2027-01-05")

        store.add(mark(monday), monday)
        store.add(LogEvent(monday + 1, 0, LogKind.MEMORY), monday + 1)
        store.add(mark(monday + 2), monday + 2)
        store.add(mark(tuesday), tuesday)
        store.add(mark(tuesday + 1), tuesday + 1)

        val newest = store.readNewest(3) { it.kind == LogKind.MARK }

        assertEquals(
            listOf(tuesday + 1, tuesday, monday + 2),
            newest.map { it.time },
        )
    }

    @Test
    fun `an empty log reads as nothing`() {
        val store = LogStore(File(folder.root, "not-made-yet"), BERLIN)

        assertEquals(emptyList<LogEvent>(), store.readAll())
        assertEquals(emptyList<LogEvent>(), store.readNewest(5) { true })

        store.dropOldDays(noon("2027-01-01"))
    }
}
