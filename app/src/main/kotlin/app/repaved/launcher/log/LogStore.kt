package app.repaved.launcher.log

import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The log keeps the runs of this many days on which the app ran, and
 * then lets the older ones go. That is two weeks for a car that is
 * driven every day, and two days to spare. A unit's clock can name a
 * day that never was, and such a day takes up a place like any other.
 */
const val DAYS_KEPT = 16

/**
 * The log never keeps more runs than this, whatever their days say.
 * A unit whose clock is never set names the same day forever, and
 * without this its log would only grow.
 */
const val RUNS_KEPT_AT_MOST = 400

private const val FILE_START = "log-"

private const val FILE_END = ".txt"

private const val NAME_BREAK = '-'

private const val NUMBER_DIGITS = 6

private const val LINE_END = "\n"

// The parts of a file's name: "log", the run's number, and then the
// day, which has two breaks of its own.
private const val NAME_PARTS = 3

/**
 * The file of one run of the app: its number, the day the clock named
 * when the run last wrote, and where it is.
 */
private class RunFile(
    val number: Int,
    val day: String,
    val file: File,
)

/**
 * The log's files. Each run of the app has a file of its own, named
 * for the run's number and for the day, such as
 * `log-000042-2027-01-01.txt`. Each line is one event.
 *
 * **Nothing here trusts the clock to decide what is old.** A head
 * unit often starts with a wrong clock, years behind or ahead, until
 * GPS sets it. So a file is never deleted because of its date. Runs
 * are counted in the order they were made, which no clock can change,
 * and the log keeps every run of the last `DAYS_KEPT` different days
 * that those runs name. A day that only a wrong clock named counts as
 * one day, however often it comes back.
 *
 * The day in a file's name is the one the clock named at the run's
 * last write. A run that starts with a wrong clock is given its right
 * day as soon as the clock is set. All of a run's lines stay in its
 * one file whatever the clock does, so a run is never torn in two.
 *
 * One of these is made for each run of the app. Everything here reads
 * or writes storage, so call it from one background thread, never
 * from the thread that draws.
 */
class LogStore(
    private val folder: File,
    private val zone: ZoneId,
) {
    // This run's number, once it has asked for one, and the file it
    // writes to, once it has written.
    private var ownNumber = 0
    private var ownFile: File? = null
    private var ownDay = ""

    private fun runFileOf(file: File): RunFile? {
        val name = file.name

        if (!name.startsWith(FILE_START) || !name.endsWith(FILE_END)) {
            return null
        }

        val parts =
            name
                .removePrefix(FILE_START)
                .removeSuffix(FILE_END)
                .split(NAME_BREAK, limit = NAME_PARTS - 1)

        val number = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val day = parts.getOrNull(1) ?: return null

        return RunFile(number, day, file)
    }

    // Every run that has a file, oldest first.
    private fun runs(): List<RunFile> =
        folder
            .listFiles()
            .orEmpty()
            .mapNotNull { file -> runFileOf(file) }
            .sortedBy { it.number }

    private fun fileFor(
        number: Int,
        day: String,
    ): File {
        val padded = number.toString().padStart(NUMBER_DIGITS, '0')

        return File(folder, "$FILE_START$padded$NAME_BREAK$day$FILE_END")
    }

    /**
     * This run's number: one more than the newest run that has a
     * file. Numbers only go up, so they put the runs in the order
     * they happened, which no clock can change.
     */
    fun ownRun(): Int {
        if (ownNumber == 0) {
            ownNumber = (runs().lastOrNull()?.number ?: 0) + 1
        }

        return ownNumber
    }

    // The file this run writes to, under the day the clock names now.
    // It is renamed when the day has changed, at midnight or when a
    // wrong clock is set right.
    private fun fileToWrite(now: Long): File {
        val day: LocalDate =
            Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        val current = ownFile

        if (current != null && ownDay == day.toString()) {
            return current
        }

        folder.mkdirs()

        val renamed = fileFor(ownRun(), day.toString())

        current?.renameTo(renamed)
        ownFile = renamed
        ownDay = day.toString()

        return renamed
    }

    /** Adds one event to this run's file. `now` is the clock time. */
    fun add(
        event: LogEvent,
        now: Long,
    ) {
        FileOutputStream(fileToWrite(now), true).use { file ->
            file.write((event.toLine() + LINE_END).toByteArray())
        }
    }

    /**
     * The number of the oldest run that is still kept, or of this run
     * when nothing is kept yet. A crash record that an older run
     * found has outlived its log.
     */
    fun oldestRunKept(): Int = runs().firstOrNull()?.number ?: ownRun()

    /**
     * Deletes the runs that are too old. It walks back from the newest
     * run and keeps every run until it has seen `DAYS_KEPT` different
     * days, and never more than `RUNS_KEPT_AT_MOST` runs. It does not
     * look at the clock.
     */
    fun dropOldRuns() {
        val days = mutableSetOf<String>()
        var kept = 0

        for (run in runs().reversed()) {
            days.add(run.day)
            kept++

            if (days.size > DAYS_KEPT || kept > RUNS_KEPT_AT_MOST) {
                run.file.delete()
            }
        }
    }

    private fun eventsOf(run: RunFile): List<LogEvent> =
        run.file
            .readLines()
            .mapNotNull { line -> logEventFrom(line) }

    /** Everything that is kept, oldest first. */
    fun readAll(): List<LogEvent> = runs().flatMap { run -> eventsOf(run) }

    /**
     * The newest events that pass `wanted`, newest first, and no more
     * than `most` of them. It reads the newest run first and stops as
     * soon as it has enough, so a start does not read two weeks.
     */
    fun readNewest(
        most: Int,
        wanted: (LogEvent) -> Boolean,
    ): List<LogEvent> {
        val found = mutableListOf<LogEvent>()

        for (run in runs().reversed()) {
            found.addAll(eventsOf(run).filter(wanted).reversed())

            if (found.size >= most) {
                break
            }
        }

        return found.take(most)
    }
}
