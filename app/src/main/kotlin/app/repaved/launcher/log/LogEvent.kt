package app.repaved.launcher.log

private const val FIELD_BREAK = '\t'

private const val FACT_BREAK = '='

private const val ESCAPE = '\\'

// A line holds the time, the time since the start and the kind, and
// then its facts.
private const val FIELDS_BEFORE_FACTS = 3

/**
 * The kinds of thing the log writes down. `code` is the word in the
 * file. Never change a code, because old files on a unit still use it.
 *
 * `shown` says whether Diagnostics lists the kind under "What
 * happened". The rest are numbers, which come often and are for the
 * report.
 */
enum class LogKind(
    val code: String,
    val shown: Boolean,
) {
    START("start", true),
    FIRST_PICTURE("first-picture", true),
    FIRST_GPS("first-gps", true),
    INTERNET_UP("internet-up", true),
    INTERNET_WORKS("internet-works", true),
    INTERNET_DOWN("internet-down", true),
    AREA_FILLED("area-filled", true),
    MAP_ERROR("map-error", true),
    ERROR("error", true),
    MARK("mark", true),
    CRASH("crash", true),
    ENDED("ended", true),
    MEMORY_LOW("memory-low", true),
    REPORT_SAVED("report-saved", true),
    REPORT_FAILED("report-failed", true),
    COLORS("colors", false),
    FRAMES("frames", false),
    FILLS("fills", false),
    MEMORY("memory", false),
}

/**
 * The names of the facts that an event can carry. They are the words
 * in the file, so they do not change either.
 */
object Fact {
    // What the app and the unit are, on a start.
    const val VERSION = "version"
    const val BUILD = "build"
    const val COMMIT = "commit"
    const val UNIT = "unit"
    const val ANDROID = "android"
    const val SCREEN = "screen"
    const val REFRESH = "refresh-hz"
    const val LANGUAGE = "language"
    const val SINCE_BOOT = "since-boot-ms"
    const val MAP_CACHE = "map-cache-bytes"

    // How long something took, in milliseconds.
    const val TOOK = "took-ms"

    // What kind of connection came up.
    const val LINK = "link"
    const val FIRST = "first"

    // A GPS fix.
    const val ACCURACY = "accuracy-m"

    // Map tiles, by where they came from.
    const val FROM_INTERNET = "from-internet"
    const val FROM_SAVED = "from-saved"
    const val FAILED = "failed"

    // Something that went wrong.
    const val WHAT = "what"
    const val WHY = "why"
    const val COUNT = "count"

    // A crash.
    const val WHERE = "where"
    const val LINE = "line"
    const val THREAD = "thread"
    const val TRACE = "trace"

    // Where the map was looking when a problem was marked.
    const val LATITUDE = "latitude"
    const val LONGITUDE = "longitude"
    const val ZOOM = "zoom"
    const val TURN = "turn"
    const val TILT = "tilt"
    const val COLORS = "colors"

    // The end of a run that left no record.
    const val LAST_SEEN = "last-seen"

    // Frames. Who moved the map, how many frames were counted, how
    // many were missed, and how long each one took.
    const val BY = "by"
    const val FRAMES = "frames"
    const val DROPPED = "dropped"
    const val FRAME_TIMES = "frame-ms"
    const val DRAWN = "drawn"
    const val DRAW_MEAN = "draw-mean-ms"
    const val DRAW_WORST = "draw-worst-ms"
    const val TOUCH_TIMES = "touch-ms"
    const val TOUCH_FIRST_TIMES = "touch-first-ms"

    // Memory, in bytes.
    const val HELD = "held-bytes"
    const val HELD_MOST = "held-most-bytes"
    const val UNIT_FREE = "unit-free-bytes"
    const val LEVEL = "level"

    // A saved report.
    const val FILE = "file"
    const val PLACE = "place"
}

/**
 * Who moved the map while frames were counted: a finger, or the app.
 * A key counts as the app, because the map engine does not say that a
 * key moved it.
 */
const val BY_TOUCH = "touch"

const val BY_APP = "app"

/**
 * One thing that happened. `time` is the clock time in milliseconds
 * since the start of 1970. A unit's clock can be wrong, so
 * `sinceStart` also says how many milliseconds the app had been
 * running. That one counts evenly and is the one to do math with.
 */
data class LogEvent(
    val time: Long,
    val sinceStart: Long,
    val kind: LogKind,
    val facts: Map<String, String> = emptyMap(),
)

private fun escaped(text: String): String {
    val safe = StringBuilder()

    for (letter in text) {
        when (letter) {
            ESCAPE -> safe.append(ESCAPE).append(ESCAPE)
            FIELD_BREAK -> safe.append(ESCAPE).append('t')
            '\n' -> safe.append(ESCAPE).append('n')
            '\r' -> safe.append(ESCAPE).append('r')
            else -> safe.append(letter)
        }
    }

    return safe.toString()
}

private fun unescaped(text: String): String {
    val plain = StringBuilder()
    var afterEscape = false

    for (letter in text) {
        if (!afterEscape && letter == ESCAPE) {
            afterEscape = true
            continue
        }

        if (!afterEscape) {
            plain.append(letter)
            continue
        }

        afterEscape = false

        when (letter) {
            't' -> plain.append(FIELD_BREAK)
            'n' -> plain.append('\n')
            'r' -> plain.append('\r')
            else -> plain.append(letter)
        }
    }

    return plain.toString()
}

/**
 * The event as one line of the log file: the time, the time since the
 * start, the kind, and then each fact as `name=value`, with a tab
 * between them. A tab or a line break inside a value is written as
 * `\t` or `\n`, so one event is always one line.
 */
fun LogEvent.toLine(): String {
    val line = StringBuilder()

    line.append(time)
    line.append(FIELD_BREAK).append(sinceStart)
    line.append(FIELD_BREAK).append(kind.code)

    for ((name, value) in facts) {
        line.append(FIELD_BREAK)
        line.append(name).append(FACT_BREAK).append(escaped(value))
    }

    return line.toString()
}

private fun factFrom(field: String): Pair<String, String>? {
    val cut = field.indexOf(FACT_BREAK)

    if (cut <= 0) {
        return null
    }

    return field.substring(0, cut) to unescaped(field.substring(cut + 1))
}

/**
 * Reads a line back. It returns null for a line that is cut short or
 * damaged, and for a kind that this version does not know, so one bad
 * line never stops the rest from being read.
 */
fun logEventFrom(line: String): LogEvent? {
    val fields = line.split(FIELD_BREAK)

    if (fields.size < FIELDS_BEFORE_FACTS) {
        return null
    }

    val time = fields[0].toLongOrNull() ?: return null
    val sinceStart = fields[1].toLongOrNull() ?: return null
    val kind = LogKind.entries.find { it.code == fields[2] } ?: return null

    val facts =
        fields
            .drop(FIELDS_BEFORE_FACTS)
            .mapNotNull { field -> factFrom(field) }
            .toMap()

    return LogEvent(time, sinceStart, kind, facts)
}
