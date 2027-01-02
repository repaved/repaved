package app.repaved.launcher.log

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// A report is read by whoever looks into a problem, often an agent.
// So it is plain text in English, with whole milliseconds and bytes,
// and the same words in every country. None of it is shown on a
// screen.

private const val MOST = 0.95

private val WHAT_IT_HOLDS =
    listOf(
        "What this file holds",
        "",
        "- What the app and this unit are: versions, screen, memory.",
        "- The log of the last two weeks: starts, first pictures,",
        "  connections, errors and each problem that was marked.",
        "- Where the map was looking each time a problem was marked.",
        "  That is a place.",
        "- Map errors. One can hold the address of a map tile, and that",
        "  gives a place away too.",
        "- The numbers: frame times, touch to movement, memory, and the",
        "  time to fill the map.",
        "- Each crash, with the lines of code it passed through.",
        "",
        "It holds no name, no account and no route. The app sent none",
        "of it anywhere. It left the unit because someone saved it.",
    )

// A line written by an older build can lack a fact that a newer one
// has.
private const val NOT_WRITTEN = "not written down"

private fun Map<String, String>.told(name: String): String =
    this[name] ?: NOT_WRITTEN

private fun stamp(
    time: Long,
    zone: ZoneId,
): String =
    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
        Instant.ofEpochMilli(time).atZone(zone),
    )

private fun middleOf(times: List<Long>): Long? {
    if (times.isEmpty()) {
        return null
    }

    return times.sorted()[(times.size - 1) / 2]
}

private fun timesFrom(text: String?): List<Long> =
    text
        .orEmpty()
        .split(',')
        .mapNotNull { it.toLongOrNull() }

/**
 * The numbers of one run of the app, from its start to the next
 * start, added up from the lines that the log wrote each minute.
 */
private class RunNumbers(
    val start: LogEvent?,
) {
    val frames = mutableMapOf<String, Int>()
    val dropped = mutableMapOf<String, Int>()
    val frameTimes = mutableMapOf<String, Tally>()
    val touch = Tally(TOUCH_LIMIT_MILLIS)
    val touchFirst = Tally(TOUCH_LIMIT_MILLIS)
    val fills = mutableMapOf<FillFrom, MutableList<Long>>()

    var firstPicture: String? = null
    var firstFullMap: LogEvent? = null
    var drawWorst = 0.0
    var heldMost = 0L
    var marks = 0
    var errors = 0
    var ending: String? = null

    private fun addFrames(event: LogEvent) {
        val by = event.facts[Fact.BY] ?: return
        val counted = event.facts[Fact.FRAMES]?.toIntOrNull() ?: 0
        val missed = event.facts[Fact.DROPPED]?.toIntOrNull() ?: 0
        val worst = event.facts[Fact.DRAW_WORST]?.toDoubleOrNull() ?: 0.0

        frames[by] = (frames[by] ?: 0) + counted
        dropped[by] = (dropped[by] ?: 0) + missed

        frameTimes
            .getOrPut(by) { Tally(FRAME_LIMIT_MILLIS) }
            .addWritten(event.facts[Fact.FRAME_TIMES])

        touch.addWritten(event.facts[Fact.TOUCH_TIMES])
        touchFirst.addWritten(event.facts[Fact.TOUCH_FIRST_TIMES])

        if (worst > drawWorst) {
            drawWorst = worst
        }
    }

    private fun addFills(event: LogEvent) {
        for (from in FillFrom.entries) {
            fills
                .getOrPut(from) { mutableListOf() }
                .addAll(timesFrom(event.facts[from.code]))
        }
    }

    private fun addMemory(event: LogEvent) {
        val most = event.facts[Fact.HELD_MOST]?.toLongOrNull() ?: return

        if (most > heldMost) {
            heldMost = most
        }
    }

    private fun addFilledArea(event: LogEvent) {
        if (event.facts[Fact.FIRST] != null && firstFullMap == null) {
            firstFullMap = event
        }
    }

    fun add(event: LogEvent) {
        when (event.kind) {
            LogKind.FRAMES -> addFrames(event)
            LogKind.FILLS -> addFills(event)
            LogKind.MEMORY -> addMemory(event)
            LogKind.AREA_FILLED -> addFilledArea(event)
            LogKind.FIRST_PICTURE -> firstPicture = event.facts[Fact.TOOK]
            LogKind.MARK -> marks++
            LogKind.ERROR -> errors++
            LogKind.MAP_ERROR -> errors++
            LogKind.CRASH -> ending = "a crash, see the log"
            LogKind.ENDED -> ending = "no record, see the log"
            else -> Unit
        }
    }
}

private fun runsOf(events: List<LogEvent>): List<RunNumbers> {
    val runs = mutableListOf<RunNumbers>()

    for (event in events) {
        if (event.kind == LogKind.START) {
            runs.add(RunNumbers(event))
            continue
        }

        // Lines from before the oldest start that is still kept.
        if (runs.isEmpty()) {
            runs.add(RunNumbers(null))
        }

        runs.last().add(event)
    }

    return runs
}

private fun tallyLine(
    name: String,
    tally: Tally,
): String? {
    val middle = tally.middle() ?: return null
    val most = tally.atShare(MOST)

    return "  $name: ${tally.total} timed, middle $middle ms, " +
        "95 in 100 within $most ms, worst ${tally.worst} ms"
}

private fun framesLine(
    run: RunNumbers,
    by: String,
    name: String,
): List<String> {
    val counted = run.frames[by] ?: return emptyList()
    val missed = run.dropped[by] ?: 0

    if (counted == 0) {
        return emptyList()
    }

    val share = missed * 100.0 / (counted + missed)
    val dropped = "%.1f".format(Locale.ROOT, share)

    val lines =
        mutableListOf(
            "  frames while $name: $counted counted, $missed dropped, " +
                "$dropped percent",
        )

    val times = run.frameTimes[by] ?: return lines

    tallyLine("time from one frame to the next", times)?.let(lines::add)

    return lines
}

private fun fillLine(
    run: RunNumbers,
    from: FillFrom,
    name: String,
): String? {
    val times = run.fills[from].orEmpty()
    val middle = middleOf(times) ?: return null

    return "  areas filled $name: ${times.size}, middle $middle ms, " +
        "worst ${times.max()} ms"
}

private fun firstFullMapLine(event: LogEvent?): String? {
    val facts = event?.facts ?: return null

    return "  first full map: ${facts.told(Fact.TOOK)} ms after start, " +
        "${facts.told(Fact.FROM_INTERNET)} pieces from the internet, " +
        "${facts.told(Fact.FROM_SAVED)} from the cache, " +
        "${facts.told(Fact.FAILED)} failed"
}

private fun runLines(
    run: RunNumbers,
    zone: ZoneId,
): List<String> {
    val lines = mutableListOf<String>()
    val start = run.start

    if (start == null) {
        lines.add("A run that started before the log begins")
    }

    if (start != null) {
        lines.add(
            "Run from ${stamp(start.time, zone)}, " +
                "version ${start.facts.told(Fact.VERSION)} " +
                "${start.facts.told(Fact.BUILD)}, " +
                "commit ${start.facts.told(Fact.COMMIT)}, " +
                "map cache ${start.facts.told(Fact.MAP_CACHE)} bytes",
        )
    }

    run.firstPicture?.let { lines.add("  first picture: $it ms after start") }
    firstFullMapLine(run.firstFullMap)?.let(lines::add)

    lines.addAll(framesLine(run, BY_TOUCH, "a finger moved the map"))
    lines.addAll(framesLine(run, BY_APP, "the app or a key moved the map"))

    if (run.drawWorst > 0) {
        lines.add("  slowest frame, by the map engine: ${run.drawWorst} ms")
    }

    tallyLine("touch to movement", run.touch)?.let(lines::add)
    tallyLine("touch to movement, first of a drag", run.touchFirst)
        ?.let(lines::add)

    fillLine(run, FillFrom.INTERNET, "from the internet, empty cache")
        ?.let(lines::add)
    fillLine(run, FillFrom.SAVED, "from the cache alone")?.let(lines::add)
    fillLine(run, FillFrom.BOTH, "from both")?.let(lines::add)
    fillLine(run, FillFrom.MEMORY, "with nothing to load")?.let(lines::add)

    if (run.heldMost > 0) {
        lines.add("  most memory held: ${run.heldMost} bytes")
    }

    lines.add("  problems marked: ${run.marks}, errors: ${run.errors}")
    run.ending?.let { lines.add("  ended with: $it") }

    return lines
}

private fun whereLine(facts: Map<String, String>): String {
    val where =
        facts[Fact.WHERE]
            ?: return "where: not known in an optimized build. Build " +
                "the commit again and retrace, as app/AGENTS.md says."

    return "where: $where, line ${facts.told(Fact.LINE)}"
}

private fun crashLines(
    crash: LogEvent?,
    zone: ZoneId,
): List<String> {
    if (crash == null) {
        return listOf("Last crash", "", "None in the last two weeks.")
    }

    val facts = crash.facts

    return listOf(
        "Last crash",
        "",
        "when: ${stamp(crash.time, zone)}",
        "after running for: ${crash.sinceStart} ms",
        "version: ${facts.told(Fact.VERSION)} ${facts.told(Fact.BUILD)}",
        "commit: ${facts.told(Fact.COMMIT)}",
        "thread: ${facts.told(Fact.THREAD)}",
        "what: ${facts.told(Fact.WHAT)}",
        "why: ${facts.told(Fact.WHY)}",
        whereLine(facts),
        "",
        facts[Fact.TRACE].orEmpty().trimEnd(),
    )
}

// The trace of a crash has many lines, so it is kept out of the
// crash's own line and printed under it, a little to the right.
private fun traceLines(event: LogEvent): List<String> {
    val trace = event.facts[Fact.TRACE] ?: return emptyList()

    return trace.trimEnd().lines().map { line -> "    $line" }
}

private fun logLine(
    event: LogEvent,
    zone: ZoneId,
): String {
    val line = StringBuilder()

    line.append(stamp(event.time, zone))
    line.append("  +").append(event.sinceStart).append(" ms")
    line.append("  ").append(event.kind.code)

    for ((name, value) in event.facts) {
        if (name == Fact.TRACE) {
            continue
        }

        line
            .append("  ")
            .append(name)
            .append('=')
            .append(value)
    }

    return line.toString()
}

/**
 * Puts a report together as text.
 *
 * - `made` is the clock time now, and `zone` is the unit's time zone.
 * - `unitNow` is what the app and the unit are, as names and values.
 * - `lastCrash` is the last crash that is still kept, if any.
 * - `events` is the whole log, oldest first.
 *
 * The first part says what the file holds, in the same plain words as
 * the screen that asks before it is saved.
 */
fun reportText(
    made: Long,
    zone: ZoneId,
    unitNow: List<Pair<String, String>>,
    lastCrash: LogEvent?,
    events: List<LogEvent>,
): String {
    val lines = mutableListOf<String>()

    lines.add("Repaved report")
    lines.add("made: ${stamp(made, zone)}")
    lines.add("")
    lines.addAll(WHAT_IT_HOLDS)
    lines.add("")
    lines.add("The app and this unit, now")
    lines.add("")

    for ((name, value) in unitNow) {
        lines.add("$name: $value")
    }

    lines.add("")
    lines.addAll(crashLines(lastCrash, zone))
    lines.add("")
    lines.add("Each run, newest first")

    for (run in runsOf(events).reversed()) {
        lines.add("")
        lines.addAll(runLines(run, zone))
    }

    lines.add("")
    lines.add("The whole log, oldest first")
    lines.add("")

    for (event in events) {
        lines.add(logLine(event, zone))
        lines.addAll(traceLines(event))
    }

    lines.add("")

    return lines.joinToString("\n")
}
