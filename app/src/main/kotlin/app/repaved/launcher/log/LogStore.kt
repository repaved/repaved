package app.repaved.launcher.log

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The log keeps this many days, and then lets them go. */
const val DAYS_KEPT = 14L

private const val FILE_START = "log-"

private const val FILE_END = ".txt"

private const val LINE_END = "\n"

/**
 * The log's files. There is one for each day, named for the day, such
 * as `log-2027-01-01.txt`. Each line is one event. A day's file is
 * deleted once it is more than two weeks old.
 *
 * A head unit's clock can be wrong for the first minute after a cold
 * start. So the day is never taken from the clock alone: if the clock
 * says a day before the newest file, the newest file is used. A few
 * lines with an old time then sit in a new file, where they are safe,
 * and not in an old file that is about to be deleted.
 *
 * Everything here reads or writes storage, so call it from one
 * background thread, never from the thread that draws.
 */
class LogStore(
    private val folder: File,
    private val zone: ZoneId,
) {
    private fun dayOf(file: File): LocalDate? {
        val day = file.name.removePrefix(FILE_START).removeSuffix(FILE_END)

        return runCatching { LocalDate.parse(day) }.getOrNull()
    }

    // Every day that has a file, oldest first.
    private fun days(): List<LocalDate> =
        folder
            .listFiles()
            .orEmpty()
            .filter { it.name.startsWith(FILE_START) }
            .filter { it.name.endsWith(FILE_END) }
            .mapNotNull { file -> dayOf(file) }
            .sorted()

    private fun fileOf(day: LocalDate): File =
        File(folder, "$FILE_START$day$FILE_END")

    // Today, but never a day before the newest file.
    private fun today(now: Long): LocalDate {
        val byClock = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val newest = days().lastOrNull() ?: return byClock

        if (newest.isAfter(byClock)) {
            return newest
        }

        return byClock
    }

    /**
     * Ends the last line of the newest file if a power cut tore it.
     * The next line would be glued to the torn one otherwise, and
     * both would be lost. Call it once, before the first write.
     */
    fun mendLastLine() {
        val newest = days().lastOrNull() ?: return
        val file = fileOf(newest)

        if (file.length() == 0L) {
            return
        }

        val lastByte =
            RandomAccessFile(file, "r").use { reader ->
                reader.seek(file.length() - 1)
                reader.read()
            }

        if (lastByte != LINE_END[0].code) {
            file.appendText(LINE_END)
        }
    }

    /** Adds one event to today's file. `now` is the clock time. */
    fun add(
        event: LogEvent,
        now: Long,
    ) {
        folder.mkdirs()

        FileOutputStream(fileOf(today(now)), true).use { file ->
            file.write((event.toLine() + LINE_END).toByteArray())
        }
    }

    /** Deletes each day that is more than two weeks old. */
    fun dropOldDays(now: Long) {
        val oldestKept = today(now).minusDays(DAYS_KEPT)

        for (day in days()) {
            if (day.isBefore(oldestKept)) {
                fileOf(day).delete()
            }
        }
    }

    /** Everything that is kept, oldest first. */
    fun readAll(): List<LogEvent> =
        days().flatMap { day ->
            fileOf(day)
                .readLines()
                .mapNotNull { line -> logEventFrom(line) }
        }

    /**
     * The newest events that pass `wanted`, newest first, and no more
     * than `most` of them. It reads the newest day first and stops as
     * soon as it has enough, so a start does not read two weeks.
     */
    fun readNewest(
        most: Int,
        wanted: (LogEvent) -> Boolean,
    ): List<LogEvent> {
        val found = mutableListOf<LogEvent>()

        for (day in days().reversed()) {
            val ofDay =
                fileOf(day)
                    .readLines()
                    .mapNotNull { line -> logEventFrom(line) }
                    .filter(wanted)
                    .reversed()

            found.addAll(ofDay)

            if (found.size >= most) {
                break
            }
        }

        return found.take(most)
    }
}
