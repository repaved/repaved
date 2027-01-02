package app.repaved.launcher.log

import org.junit.Assert.assertEquals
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

/** The day that is `days` after the first of January 2027. */
private fun january(days: Int): String =
    LocalDate.parse("2027-01-01").plusDays(days.toLong()).toString()

class LogStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun names(): List<String> =
        folder.root
            .list()
            .orEmpty()
            .sorted()

    /** One run of the app: a new store, as a new start makes one. */
    private fun run(vararg times: Long) {
        val store = LogStore(folder.root, BERLIN)

        store.dropOldRuns()

        for (time in times) {
            store.add(mark(time), time)
        }
    }

    private fun kept(): List<Long> =
        LogStore(folder.root, BERLIN).readAll().map { it.time }

    @Test
    fun `each run gets a file of its own, named for its number and day`() {
        run(noon("2027-01-01"))
        run(noon("2027-01-01") + 5)
        run(noon("2027-01-02"))

        assertEquals(
            listOf(
                "log-000001-2027-01-01.txt",
                "log-000002-2027-01-01.txt",
                "log-000003-2027-01-02.txt",
            ),
            names(),
        )
    }

    @Test
    fun `it reads everything back, oldest first`() {
        val first = noon("2027-01-01")
        val second = noon("2027-01-01") + 1
        val third = noon("2027-01-02")

        run(first, second)
        run(third)

        assertEquals(listOf(first, second, third), kept())
    }

    @Test
    fun `a run that drives past midnight stays in one file`() {
        val lateEvening = noon("2027-01-01") + 11 * MILLIS_IN_HOUR
        val earlyMorning = noon("2027-01-01") + 13 * MILLIS_IN_HOUR

        run(lateEvening, earlyMorning)

        assertEquals(listOf("log-000001-2027-01-02.txt"), names())
        assertEquals(listOf(lateEvening, earlyMorning), kept())
    }

    @Test
    fun `the log lets go of runs after two weeks of days and two more`() {
        // One run a day for 16 days. All of them are kept.
        for (day in 0 until DAYS_KEPT) {
            run(noon(january(day)))
        }

        run()

        assertEquals(DAYS_KEPT, names().size)

        // The run of the 17th day is written. At the start after it,
        // the first day goes.
        run(noon(january(DAYS_KEPT)))
        run()

        assertEquals(DAYS_KEPT, names().size)
        assertEquals("log-000002-2027-01-02.txt", names().first())
    }

    @Test
    fun `many runs on one day count as one day`() {
        for (day in 0 until DAYS_KEPT) {
            repeat(5) { start -> run(noon(january(day)) + start) }
        }

        run()

        assertEquals(DAYS_KEPT * 5, names().size)
    }

    @Test
    fun `a clock that is behind and then right deletes nothing`() {
        run(noon("2027-01-01"))

        // A cold start. The unit thinks it is 2020, and the driver
        // marks a problem. Then GPS sets the clock, and the driver
        // marks another.
        val wrong = noon("2020-01-01")
        val right = noon("2027-01-02")

        run(wrong, right)

        // The run has one file, named for the day the clock ended on.
        assertEquals(
            listOf("log-000001-2027-01-01.txt", "log-000002-2027-01-02.txt"),
            names(),
        )

        // Many starts later, with the clock right, both marks of that
        // run are still there.
        repeat(5) { start -> run(noon("2027-01-03") + start) }

        assertTrue(kept().containsAll(listOf(wrong, right)))
        assertEquals(8, kept().size)
    }

    @Test
    fun `a clock that is far ahead and then right deletes nothing`() {
        for (day in 0 until 5) {
            run(noon(january(day)))
        }

        // One start with the clock in 2035.
        val ahead = noon("2035-06-01")

        run(ahead)

        // The starts after it have the right time again.
        val after = noon(january(5))

        run(after)
        run(after + 1)

        // Every older day is still there, and so is the 2035 run.
        assertEquals(8, kept().size)

        // New lines do not pile up in the file from 2035.
        assertEquals("log-000008-2027-01-06.txt", names().last())
        assertEquals(after + 1, kept().last())
    }

    @Test
    fun `a clock that is wrong for a whole run costs that run nothing`() {
        run(noon("2027-01-01"))

        val wrong = noon("2020-01-01")

        run(wrong, wrong + 60_000)

        repeat(10) { day -> run(noon(january(day + 1))) }

        assertTrue(kept().containsAll(listOf(wrong, wrong + 60_000)))
    }

    @Test
    fun `a wrong day that comes back at every start is one day`() {
        // Every cold start begins in 2020 and ends on the right day,
        // but one run each day never gets its clock set.
        for (day in 0 until 14) {
            run(noon("2020-01-01") + day)
            run(noon("2020-01-01"), noon(january(day)))
        }

        run()

        // Fourteen real days and the one wrong day are 15 days, so
        // nothing has gone.
        assertEquals(28, names().size)
    }

    @Test
    fun `a unit whose clock is never set does not fill its storage`() {
        repeat(RUNS_KEPT_AT_MOST + 25) { start ->
            run(noon("2020-01-01") + start)
        }

        run()

        assertEquals(RUNS_KEPT_AT_MOST, names().size)
    }

    @Test
    fun `a damaged line does not hide the lines around it`() {
        val time = noon("2027-01-01")
        val store = LogStore(folder.root, BERLIN)

        store.add(mark(time), time)
        File(folder.root, "log-000001-2027-01-01.txt").appendText("179883\n")
        store.add(mark(time + 1), time + 1)

        assertEquals(listOf(time, time + 1), kept())
    }

    @Test
    fun `a line torn by a power cut costs only itself`() {
        val time = noon("2027-01-01")

        run(time)

        // The power goes while the next line is half written.
        File(folder.root, "log-000001-2027-01-01.txt")
            .appendText("1798837\t12")

        // The next start writes to its own file.
        run(time + 5)

        assertEquals(listOf(time, time + 5), kept())
    }

    @Test
    fun `a file that is not a run of the log is left alone`() {
        val other = folder.newFile("run.txt")

        repeat(DAYS_KEPT + 3) { day -> run(noon(january(day))) }
        run()

        assertTrue(other.exists())
        assertEquals(DAYS_KEPT + 1, names().size)
    }

    @Test
    fun `the newest come first, and only as many as asked for`() {
        val monday = noon("2027-01-04")
        val tuesday = noon("2027-01-05")
        val first = LogStore(folder.root, BERLIN)

        first.add(mark(monday), monday)
        first.add(LogEvent(monday + 1, 0, LogKind.MEMORY), monday + 1)
        first.add(mark(monday + 2), monday + 2)

        run(tuesday, tuesday + 1)

        val newest =
            LogStore(folder.root, BERLIN)
                .readNewest(3) { it.kind == LogKind.MARK }

        assertEquals(
            listOf(tuesday + 1, tuesday, monday + 2),
            newest.map { it.time },
        )
    }

    @Test
    fun `runs are numbered in the order they happened`() {
        val first = LogStore(folder.root, BERLIN)

        assertEquals(1, first.ownRun())
        assertEquals(1, first.oldestRunKept())

        first.add(mark(noon("2027-01-01")), noon("2027-01-01"))

        val second = LogStore(folder.root, BERLIN)

        assertEquals(2, second.ownRun())
        assertEquals(1, second.oldestRunKept())
    }

    @Test
    fun `an empty log reads as nothing`() {
        val store = LogStore(File(folder.root, "not-made-yet"), BERLIN)

        assertEquals(emptyList<LogEvent>(), store.readAll())
        assertEquals(emptyList<LogEvent>(), store.readNewest(5) { true })

        store.dropOldRuns()
    }
}
