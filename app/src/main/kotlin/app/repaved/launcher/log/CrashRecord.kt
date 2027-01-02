package app.repaved.launcher.log

import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter

private const val NEW_FILE = "new.txt"

private const val WRITING_FILE = "new.txt.part"

private const val LAST_FILE = "last.txt"

private const val FOUND_BY_FILE = "found-by.txt"

private const val UNSEEN_FILE = "unseen"

// Code of ours starts with this. A crash is named for the first line
// of ours that it passed through, because that is the line to look at.
private const val OUR_CODE = "app.repaved."

// An optimized build has no file names. It has this and a long
// number in their place, which names the table that gives them back.
private const val NO_FILE_NAME = "r8-map-id-"

private fun deepestCause(error: Throwable): Throwable {
    var deepest = error

    // A crash can be wrapped in another a few times over. A chain
    // that loops back on itself must not hang the app as it dies.
    val seen = mutableSetOf(error)

    while (true) {
        val cause = deepest.cause ?: return deepest

        if (!seen.add(cause)) {
            return deepest
        }

        deepest = cause
    }
}

private fun lineToBlame(error: Throwable): StackTraceElement? {
    val ours = error.stackTrace.find { it.className.startsWith(OUR_CODE) }

    return ours ?: error.stackTrace.firstOrNull()
}

private fun traceOf(error: Throwable): String {
    val text = StringWriter()

    PrintWriter(text).use { writer -> error.printStackTrace(writer) }

    return text.toString()
}

/**
 * A crash as a log event: what went wrong, on which line, on which
 * thread, and the whole trace for the report. Android 10 keeps none of
 * this, so the app writes it down itself.
 *
 * `build` says which build crashed: its version and its commit. The
 * file and line are left out in an optimized build, which does not
 * know them. The trace and the commit give them back.
 */
fun crashEvent(
    error: Throwable,
    thread: String,
    time: Long,
    sinceStart: Long,
    build: Map<String, String>,
): LogEvent {
    val cause = deepestCause(error)
    val file = lineToBlame(cause)?.fileName.orEmpty()
    val line = lineToBlame(cause)?.lineNumber ?: 0

    val facts = build.toMutableMap()

    facts[Fact.THREAD] = thread
    facts[Fact.WHAT] = cause.javaClass.simpleName
    facts[Fact.WHY] = cause.message.orEmpty()

    if (file.isNotEmpty() && !file.startsWith(NO_FILE_NAME)) {
        facts[Fact.WHERE] = file
        facts[Fact.LINE] = line.toString()
    }

    facts[Fact.TRACE] = traceOf(error)

    return LogEvent(time, sinceStart, LogKind.CRASH, facts)
}

/**
 * Where the last crash is kept. It is one small folder.
 *
 * - `new.txt` is a crash that the app has not seen since it happened.
 *   The dying app writes it, and the next start picks it up.
 * - `last.txt` is the last crash that was picked up. Diagnostics shows
 *   it for as long as the log still holds the run that found it.
 * - `found-by.txt` is the number of that run.
 * - `unseen` is there until someone has closed the notice about it.
 *
 * **Nothing here looks at the clock.** A unit's clock can be years
 * wrong when the app crashes or when it starts again. A record is let
 * go when the log has let go of the run that found it, and never
 * while its notice is still waiting to be closed.
 */
class CrashFiles(
    private val folder: File,
) {
    private val newFile = File(folder, NEW_FILE)
    private val lastFile = File(folder, LAST_FILE)
    private val foundByFile = File(folder, FOUND_BY_FILE)
    private val unseenFile = File(folder, UNSEEN_FILE)

    /**
     * Writes a crash down and waits until it is on the disk. The app
     * is about to die, so nothing here may be left for later. It is
     * written under another name first, so that a half-written file
     * is never taken for a crash.
     */
    fun write(crash: LogEvent) {
        folder.mkdirs()

        val writing = File(folder, WRITING_FILE)

        FileOutputStream(writing).use { file ->
            file.write(crash.toLine().toByteArray())
            file.fd.sync()
        }

        writing.renameTo(newFile)
    }

    /**
     * Picks up a crash from the run before, if there was one, and
     * keeps it as the last crash. Each crash is handed out once.
     * `run` is the number of the run that picks it up.
     */
    fun takeNew(run: Int): LogEvent? {
        if (!newFile.exists()) {
            return null
        }

        val crash = logEventFrom(newFile.readText())

        if (crash == null) {
            newFile.delete()
            return null
        }

        lastFile.delete()
        newFile.renameTo(lastFile)
        foundByFile.writeText(run.toString())
        unseenFile.createNewFile()

        return crash
    }

    /** The last crash, or null when there is none to show. */
    fun last(): LogEvent? {
        if (!lastFile.exists()) {
            return null
        }

        return logEventFrom(lastFile.readText())
    }

    /** Whether nobody has closed the notice about the last crash. */
    fun isUnseen(): Boolean = unseenFile.exists() && lastFile.exists()

    fun markSeen() {
        unseenFile.delete()
    }

    /**
     * Lets go of the last crash once the log no longer holds the run
     * that found it. `oldestRunKept` is the number of the oldest run
     * the log still has. A crash whose notice nobody has closed stays,
     * however old it is.
     */
    fun dropOld(oldestRunKept: Int) {
        if (isUnseen()) {
            return
        }

        if (!foundByFile.exists()) {
            return
        }

        val foundBy = foundByFile.readText().trim().toIntOrNull() ?: 0

        if (foundBy >= oldestRunKept) {
            return
        }

        lastFile.delete()
        foundByFile.delete()
    }
}

/**
 * Catches a crash on any thread, writes it down, and then lets
 * Android end the app the way it always does. It is put in place
 * before anything else starts.
 */
class CrashCatcher(
    private val files: CrashFiles,
    private val build: Map<String, String>,
    private val clock: () -> Long,
    private val sinceStart: () -> Long,
    private val next: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(
        thread: Thread,
        error: Throwable,
    ) {
        // Writing the record may fail too, on a full disk for one. That
        // must not hide the crash, so the failure is dropped here.
        runCatching {
            val crash =
                crashEvent(
                    error = error,
                    thread = thread.name,
                    time = clock(),
                    sinceStart = sinceStart(),
                    build = build,
                )

            files.write(crash)
        }

        next?.uncaughtException(thread, error)
    }
}
