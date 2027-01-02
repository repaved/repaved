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

private const val STARTED_BEFORE_THE_LOG =
    "A run that started before the log begins"

private const val CRASHED_AT_ONCE =
    "A run that crashed before it wrote its first line"

private val WHAT_IT_HOLDS =
    listOf(
        "What this file holds",
        "",
        "- What the app and this unit are: versions, screen, memory.",
        "- The log of about the last two weeks of driving: starts,",
        "  first pictures, connections, errors and each problem that",
        "  was marked.",
        "- Where the map was looking each time a problem was marked.",
        "  That is a place.",
        "- Map errors. One can hold the address of a map tile, and that",
        "  gives a place away too.",
        "- The numbers: frame times, touch to movement, memory, and the",
        "  time to fill the map, by day and by night.",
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
 * The map's numbers of one run in one set of colors, day or night,
 * added up from the lines that the log wrote each minute. A night
 * drive stresses the map differently, so the two are kept apart.
 */
private class MapPart {
    val frames = mutableMapOf<String, Int>()
    val dropped = mutableMapOf<String, Int>()
    val frameTimes = mutableMapOf<String, Tally>()
    val touch = Tally(TOUCH_LIMIT_MILLIS)
    val touchFirst = Tally(TOUCH_LIMIT_MILLIS)
    val fills = mutableMapOf<FillFrom, MutableList<Long>>()

    var drawn = 0
    var drawMillis = 0.0
    var drawWorst = 0.0

    fun addFrames(event: LogEvent) {
        val by = event.facts[Fact.BY] ?: return
        val counted = event.facts[Fact.FRAMES]?.toIntOrNull() ?: 0
        val missed = event.facts[Fact.DROPPED]?.toIntOrNull() ?: 0
        val mean = event.facts[Fact.DRAW_MEAN]?.toDoubleOrNull() ?: 0.0
        val worst = event.facts[Fact.DRAW_WORST]?.toDoubleOrNull() ?: 0.0

        // An older line does not say how many frames its mean is of.
        // The frames it counted are close enough.
        val drawnHere = event.facts[Fact.DRAWN]?.toIntOrNull() ?: counted

        frames[by] = (frames[by] ?: 0) + counted
        dropped[by] = (dropped[by] ?: 0) + missed

        frameTimes
            .getOrPut(by) { Tally(FRAME_LIMIT_MILLIS) }
            .addWritten(event.facts[Fact.FRAME_TIMES])

        touch.addWritten(event.facts[Fact.TOUCH_TIMES])
        touchFirst.addWritten(event.facts[Fact.TOUCH_FIRST_TIMES])

        drawn += drawnHere
        drawMillis += mean * drawnHere

        if (worst > drawWorst) {
            drawWorst = worst
        }
    }

    fun addFills(event: LogEvent) {
        for (from in FillFrom.entries) {
            fills
                .getOrPut(from) { mutableListOf() }
                .addAll(timesFrom(event.facts[from.code]))
        }
    }
}

/**
 * The numbers of one run of the app, from its start to the next
 * start. `start` is null for a run whose first line is not in the
 * log.
 */
private class RunNumbers(
    val start: LogEvent?,
    val title: String,
) {
    // The map's numbers by colors, in the order the colors came up.
    val parts = linkedMapOf<String, MapPart>()

    var firstPicture: String? = null
    var firstFullMap: LogEvent? = null
    var heldMost = 0L
    var marks = 0
    var errors = 0
    var ending: String? = null

    // How long the run had been going at its newest line.
    var latest = 0L

    private fun partOf(event: LogEvent): MapPart =
        parts.getOrPut(event.facts[Fact.COLORS].orEmpty()) { MapPart() }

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
        // The line about a run that ended with no record is written
        // by the next start, so its time is not this run's.
        if (event.kind != LogKind.ENDED && event.sinceStart > latest) {
            latest = event.sinceStart
        }

        when (event.kind) {
            LogKind.FRAMES -> partOf(event).addFrames(event)
            LogKind.FILLS -> partOf(event).addFills(event)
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

private fun titleOf(
    start: LogEvent,
    zone: ZoneId,
): String =
    "Run from ${stamp(start.time, zone)}, " +
        "version ${start.facts.told(Fact.VERSION)} " +
        "${start.facts.told(Fact.BUILD)}, " +
        "commit ${start.facts.told(Fact.COMMIT)}, " +
        "map cache ${start.facts.told(Fact.MAP_CACHE)} bytes"

/**
 * Whether a crash belongs to a run that wrote no line at all. A crash
 * is the last thing a run does, so it cannot be earlier in its run
 * than a line the run already has. If it is, the app crashed before
 * its start was written, and the crash is a run of its own.
 */
private fun isCrashOfLostRun(
    event: LogEvent,
    run: RunNumbers?,
): Boolean {
    if (event.kind != LogKind.CRASH) {
        return false
    }

    if (run == null) {
        return false
    }

    return event.sinceStart < run.latest
}

private fun runsOf(
    events: List<LogEvent>,
    zone: ZoneId,
): List<RunNumbers> {
    val runs = mutableListOf<RunNumbers>()

    for (event in events) {
        if (event.kind == LogKind.START) {
            runs.add(RunNumbers(event, titleOf(event, zone)))
            continue
        }

        if (isCrashOfLostRun(event, runs.lastOrNull())) {
            runs.add(RunNumbers(null, CRASHED_AT_ONCE))
        }

        // Lines from before the oldest start that is still kept.
        if (runs.isEmpty()) {
            runs.add(RunNumbers(null, STARTED_BEFORE_THE_LOG))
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

    return "    $name: ${tally.total} timed, middle $middle ms, " +
        "95 in 100 within $most ms, worst ${tally.worst} ms"
}

private fun framesLine(
    part: MapPart,
    by: String,
    name: String,
): List<String> {
    val counted = part.frames[by] ?: return emptyList()
    val missed = part.dropped[by] ?: 0

    if (counted == 0) {
        return emptyList()
    }

    val share = missed * 100.0 / (counted + missed)
    val dropped = "%.1f".format(Locale.ROOT, share)

    val lines =
        mutableListOf(
            "    frames while $name: $counted counted, $missed dropped, " +
                "$dropped percent",
        )

    val times = part.frameTimes[by] ?: return lines

    tallyLine("time from one frame to the next", times)?.let(lines::add)

    return lines
}

private fun drawLine(part: MapPart): String? {
    if (part.drawn == 0) {
        return null
    }

    val mean = "%.1f".format(Locale.ROOT, part.drawMillis / part.drawn)

    return "    the map engine's own time for a frame: mean $mean ms, " +
        "slowest ${part.drawWorst} ms, over ${part.drawn} frames"
}

private fun fillLine(
    part: MapPart,
    from: FillFrom,
    name: String,
): String? {
    val times = part.fills[from].orEmpty()
    val middle = middleOf(times) ?: return null

    return "    areas filled $name: ${times.size}, middle $middle ms, " +
        "worst ${times.max()} ms"
}

private fun colorsTitle(colors: String): String {
    if (colors.isEmpty()) {
        return "  before the colors were known:"
    }

    return "  in $colors colors:"
}

private fun partLines(
    colors: String,
    part: MapPart,
): List<String> {
    val lines = mutableListOf(colorsTitle(colors))

    lines.addAll(framesLine(part, BY_TOUCH, "a finger moved the map"))
    lines.addAll(framesLine(part, BY_APP, "the app or a key moved the map"))
    drawLine(part)?.let(lines::add)

    tallyLine("touch to movement", part.touch)?.let(lines::add)
    tallyLine("touch to movement, first of a drag", part.touchFirst)
        ?.let(lines::add)

    fillLine(part, FillFrom.INTERNET, "from the internet, empty cache")
        ?.let(lines::add)
    fillLine(part, FillFrom.SAVED, "from the cache alone")?.let(lines::add)
    fillLine(part, FillFrom.BOTH, "from both")?.let(lines::add)
    fillLine(part, FillFrom.MEMORY, "with nothing to load")?.let(lines::add)

    // A part with a title and nothing under it says nothing.
    if (lines.size == 1) {
        return emptyList()
    }

    return lines
}

private fun firstFullMapLine(event: LogEvent?): String? {
    val facts = event?.facts ?: return null

    return "  first full map: ${facts.told(Fact.TOOK)} ms after start, " +
        "${facts.told(Fact.FROM_INTERNET)} pieces from the internet, " +
        "${facts.told(Fact.FROM_SAVED)} from the cache, " +
        "${facts.told(Fact.FAILED)} failed"
}

private fun runLines(run: RunNumbers): List<String> {
    val lines = mutableListOf(run.title)

    run.firstPicture?.let { lines.add("  first picture: $it ms after start") }
    firstFullMapLine(run.firstFullMap)?.let(lines::add)

    for ((colors, part) in run.parts) {
        lines.addAll(partLines(colors, part))
    }

    if (run.heldMost > 0) {
        lines.add(
            "  most memory held, shared memory included: " +
                "${run.heldMost} bytes",
        )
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
        return listOf("Last crash", "", "None that is still kept.")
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

    for (run in runsOf(events, zone).reversed()) {
        lines.add("")
        lines.addAll(runLines(run))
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
