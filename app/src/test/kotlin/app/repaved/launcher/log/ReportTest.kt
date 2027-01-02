package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

private val BERLIN = ZoneId.of("Europe/Berlin")

private val START =
    ZonedDateTime
        .of(2027, 1, 1, 16, 34, 24, 0, BERLIN)
        .toInstant()
        .toEpochMilli()

private const val MINUTE = 60_000L

private val UNIT_NOW =
    listOf(
        "version" to "0.1.0",
        "screen" to "1280x480 at 160 dpi",
    )

private fun event(
    after: Long,
    kind: LogKind,
    vararg facts: Pair<String, String>,
) = LogEvent(START + after, after, kind, facts.toMap())

// One run of the app: a start, a drag, a drive, a mark and an error.
private val A_RUN =
    listOf(
        event(
            0,
            LogKind.START,
            Fact.VERSION to "0.1.0",
            Fact.BUILD to "car",
            Fact.COMMIT to "290096b",
            Fact.MAP_CACHE to "0",
        ),
        event(2_100, LogKind.FIRST_PICTURE, Fact.TOOK to "2100"),
        event(
            9_400,
            LogKind.AREA_FILLED,
            Fact.TOOK to "9400",
            Fact.FROM_INTERNET to "14",
            Fact.FROM_SAVED to "0",
            Fact.FAILED to "2",
            Fact.FIRST to "1",
        ),
        event(
            MINUTE,
            LogKind.FRAMES,
            Fact.BY to BY_TOUCH,
            Fact.COLORS to "day",
            Fact.FRAMES to "90",
            Fact.DROPPED to "10",
            Fact.FRAME_TIMES to "17:80,33:10",
            Fact.DRAWN to "100",
            Fact.DRAW_MEAN to "8.0",
            Fact.DRAW_WORST to "21.5",
            Fact.TOUCH_TIMES to "38:20,61:1",
            Fact.TOUCH_FIRST_TIMES to "70:2",
        ),
        event(
            MINUTE,
            LogKind.FILLS,
            Fact.COLORS to "day",
            FillFrom.INTERNET.code to "800,2400,1200",
            FillFrom.SAVED.code to "90,110",
        ),
        event(
            MINUTE,
            LogKind.MEMORY,
            Fact.HELD to "200000000",
            Fact.HELD_MOST to "224000000",
        ),
        event(
            2 * MINUTE,
            LogKind.FRAMES,
            Fact.BY to BY_TOUCH,
            Fact.COLORS to "day",
            Fact.FRAMES to "110",
            Fact.DROPPED to "0",
            Fact.FRAME_TIMES to "17:110",
            Fact.DRAWN to "300",
            Fact.DRAW_MEAN to "4.0",
            Fact.DRAW_WORST to "9.0",
        ),
        event(
            2 * MINUTE,
            LogKind.FRAMES,
            Fact.BY to BY_APP,
            Fact.COLORS to "night",
            Fact.FRAMES to "1000",
            Fact.DROPPED to "8",
            Fact.FRAME_TIMES to "16:500,17:496,50:4",
            Fact.DRAWN to "1001",
            Fact.DRAW_MEAN to "6.5",
            Fact.DRAW_WORST to "48.0",
        ),
        event(
            2 * MINUTE + 5,
            LogKind.MARK,
            Fact.LATITUDE to "52.51700",
            Fact.LONGITUDE to "13.38890",
        ),
        event(3 * MINUTE, LogKind.MAP_ERROR, Fact.WHAT to "No connection"),
    )

private val A_CRASH =
    event(
        4 * MINUTE,
        LogKind.CRASH,
        Fact.VERSION to "0.1.0",
        Fact.BUILD to "car",
        Fact.COMMIT to "290096b",
        Fact.THREAD to "main",
        Fact.WHAT to "IllegalStateException",
        Fact.WHY to "The map had no style.",
        Fact.WHERE to "MapStyle.kt",
        Fact.LINE to "52",
        Fact.TRACE to "java.lang.IllegalStateException\n\tat MapStyle.kt:52",
    )

private fun report(
    events: List<LogEvent> = A_RUN,
    crash: LogEvent? = null,
): String =
    reportText(
        made = START + 10 * MINUTE,
        zone = BERLIN,
        unitNow = UNIT_NOW,
        lastCrash = crash,
        events = events,
    )

class ReportTest {
    @Test
    fun `it says when it was made, in the unit's own time`() {
        assertTrue(report().contains("made: 2027-01-01T16:44:24+01:00"))
    }

    @Test
    fun `it says what it holds before anything else`() {
        val text = report()
        val promise = text.indexOf("What this file holds")
        val log = text.indexOf("The whole log")

        assertTrue(promise in 1 until log)
        assertTrue(text.contains("That is a place."))
        assertTrue(text.contains("no name, no account and no route"))
    }

    @Test
    fun `it holds what the app and the unit are`() {
        val text = report()

        assertTrue(text.contains("version: 0.1.0"))
        assertTrue(text.contains("screen: 1280x480 at 160 dpi"))
    }

    @Test
    fun `it holds every line of the log, oldest first`() {
        val text = report()
        val lines = text.substringAfter("The whole log, oldest first")

        for (kind in A_RUN.map { it.kind.code }) {
            assertTrue(kind, lines.contains("  $kind"))
        }

        assertTrue(
            lines.indexOf("first-picture") < lines.indexOf("map-error"),
        )

        assertTrue(
            lines.contains(
                "2027-01-01T16:34:26.1+01:00  +2100 ms  first-picture" +
                    "  took-ms=2100",
            ),
        )
    }

    @Test
    fun `it holds the place of a mark, as the screen says it does`() {
        val text = report()

        assertTrue(text.contains("latitude=52.51700"))
        assertTrue(text.contains("longitude=13.38890"))
    }

    @Test
    fun `it adds the minutes of a run up to one set of numbers`() {
        val text = report()

        assertTrue(
            text.contains(
                "frames while a finger moved the map: " +
                    "200 counted, 10 dropped, 4.8 percent",
            ),
        )

        assertTrue(
            text.contains(
                "frames while the app or a key moved the map: " +
                    "1000 counted, 8 dropped, 0.8 percent",
            ),
        )

        assertTrue(
            text.contains(
                "touch to movement: 21 timed, middle 38 ms, " +
                    "95 in 100 within 38 ms, worst 61 ms",
            ),
        )

        assertTrue(
            text.contains(
                "most memory held, shared memory included: 224000000 bytes",
            ),
        )

        assertTrue(text.contains("problems marked: 1, errors: 1"))
    }

    @Test
    fun `it gives the engine's mean time for a frame, not only the worst`() {
        val text = report()

        // 100 frames at 8 ms and 300 at 4 ms are 5 ms a frame.
        assertTrue(
            text.contains(
                "the map engine's own time for a frame: mean 5.0 ms, " +
                    "slowest 21.5 ms, over 400 frames",
            ),
        )

        assertTrue(
            text.contains(
                "the map engine's own time for a frame: mean 6.5 ms, " +
                    "slowest 48.0 ms, over 1001 frames",
            ),
        )
    }

    @Test
    fun `it keeps the numbers of day and of night apart`() {
        val text = report()
        val day = text.indexOf("  in day colors:")
        val night = text.indexOf("  in night colors:")
        val finger = text.indexOf("frames while a finger moved the map")
        val app = text.indexOf("frames while the app or a key moved")

        assertTrue(day in 1 until finger)
        assertTrue(finger < night)
        assertTrue(night < app)
    }

    @Test
    fun `numbers from before the colors were known say so`() {
        val old =
            event(
                MINUTE,
                LogKind.FRAMES,
                Fact.BY to BY_APP,
                Fact.FRAMES to "5",
                Fact.DROPPED to "1",
            )

        val text = report(listOf(A_RUN.first(), old))

        assertTrue(text.contains("  before the colors were known:"))
        assertTrue(text.contains("5 counted, 1 dropped"))
    }

    @Test
    fun `a crash before the first line is a run of its own`() {
        // The run before lasted four minutes. The next start crashed
        // after a quarter of a second, before it wrote its start. The
        // start after that found the crash.
        val early = A_CRASH.copy(time = START + 6 * MINUTE, sinceStart = 250)
        val nextStart = event(7 * MINUTE, LogKind.START, Fact.BUILD to "car")
        val text = report(A_RUN + early + nextStart, early)
        val runs = text.substringAfter("Each run, newest first")

        val lost = runs.indexOf("A run that crashed before it wrote")
        val older = runs.indexOf("Run from 2027-01-01T16:34:24")
        val ending = runs.indexOf("ended with: a crash")

        assertTrue(lost in 0 until older)
        assertTrue(ending in lost until older)
        assertEquals(1, runs.split("ended with: a crash").size - 1)
    }

    @Test
    fun `it tells an empty cache from a full one`() {
        val text = report()

        assertTrue(
            text.contains(
                "first full map: 9400 ms after start, " +
                    "14 pieces from the internet, 0 from the cache, " +
                    "2 failed",
            ),
        )

        assertTrue(
            text.contains(
                "areas filled from the internet, empty cache: 3, " +
                    "middle 1200 ms, worst 2400 ms",
            ),
        )

        assertTrue(
            text.contains(
                "areas filled from the cache alone: 2, " +
                    "middle 90 ms, worst 110 ms",
            ),
        )
    }

    @Test
    fun `it says so when there was no crash`() {
        assertTrue(report().contains("None that is still kept."))
    }

    @Test
    fun `it holds the last crash with its whole trace`() {
        val text = report(crash = A_CRASH)

        assertTrue(text.contains("what: IllegalStateException"))
        assertTrue(text.contains("why: The map had no style."))
        assertTrue(text.contains("where: MapStyle.kt, line 52"))
        assertTrue(text.contains("\n\tat MapStyle.kt:52"))
        assertFalse(text.contains("None that is still kept."))
    }

    @Test
    fun `it says which build each run and the crash came from`() {
        val text = report(crash = A_CRASH)

        assertTrue(text.contains("version 0.1.0 car, commit 290096b,"))
        assertTrue(text.contains("version: 0.1.0 car\ncommit: 290096b"))
    }

    @Test
    fun `a crash in an optimized build says how to find its line`() {
        val optimized =
            A_CRASH.copy(facts = A_CRASH.facts - Fact.WHERE - Fact.LINE)

        val text = report(crash = optimized)

        assertTrue(text.contains("where: not known in an optimized build."))
        assertFalse(text.contains("null"))
    }

    @Test
    fun `a line from an older build that lacks a fact says so`() {
        val old = event(0, LogKind.START, Fact.VERSION to "0.1.0")
        val text = report(listOf(old))

        assertTrue(text.contains("commit not written down"))
        assertFalse(text.contains("null"))
    }

    @Test
    fun `a crash belongs to the run it ended`() {
        val nextStart = event(5 * MINUTE, LogKind.START, Fact.BUILD to "car")
        val text = report(A_RUN + A_CRASH + nextStart, A_CRASH)
        val runs = text.substringAfter("Each run, newest first")

        val newer = runs.indexOf("Run from 2027-01-01T16:39:24")
        val older = runs.indexOf("Run from 2027-01-01T16:34:24")
        val ending = runs.indexOf("ended with: a crash")

        assertTrue(newer in 0 until older)
        assertTrue(ending > older)
    }

    @Test
    fun `lines from before the oldest start are not lost`() {
        val text = report(A_RUN.drop(1))

        assertTrue(text.contains("A run that started before the log begins"))
        assertTrue(text.contains("first picture: 2100 ms after start"))
    }

    @Test
    fun `an empty log still makes a report`() {
        val text = report(emptyList())

        assertTrue(text.startsWith("Repaved report\n"))
        assertTrue(text.contains("The whole log, oldest first"))
    }

    @Test
    fun `every crash in the log keeps its trace, not only the last`() {
        val earlierTrace = Fact.TRACE to "Error\n\tat First.kt:1"

        val earlier =
            A_CRASH.copy(
                time = START + MINUTE,
                facts = A_CRASH.facts + earlierTrace,
            )

        val text = report(listOf(earlier) + A_RUN + A_CRASH, A_CRASH)
        val log = text.substringAfter("The whole log, oldest first")

        assertTrue(log.contains("    \tat First.kt:1"))
        assertTrue(log.contains("    \tat MapStyle.kt:52"))
    }

    @Test
    fun `it says when pieces of the first map failed`() {
        assertTrue(report().contains("0 from the cache, 2 failed"))
    }
}
