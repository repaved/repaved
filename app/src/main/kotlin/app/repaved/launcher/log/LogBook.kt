package app.repaved.launcher.log

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.Executor

/** How many events Diagnostics lists. The report holds them all. */
const val EVENTS_SHOWN = 100

/**
 * The log as the rest of the app sees it. An event can be written
 * from any thread. It is stamped with the time right away, and then
 * handed to one background thread that does all the reading and
 * writing, in order. The thread that draws never waits for storage.
 *
 * `recent` holds the newest events that Diagnostics lists, newest
 * first.
 */
class LogBook(
    private val store: LogStore,
    private val clock: () -> Long,
    private val sinceStart: () -> Long,
    private val worker: Executor,
) {
    private val shown = MutableStateFlow<List<LogEvent>>(emptyList())

    val recent: StateFlow<List<LogEvent>> = shown

    // A log that cannot be written must never stop the app, so a
    // failure here goes no further.
    private fun inOrder(work: () -> Unit) {
        worker.execute { runCatching(work) }
    }

    /**
     * Lets go of what is too old, and reads what Diagnostics lists.
     * Call it once, before the first write.
     *
     * `runBefore` is asked, on the log's thread, for what the run
     * before left behind, such as a crash. Those lines are written
     * first, so they sit above this run's first line. They go into
     * this run's own file, and a line that a power cut tore at the
     * end of the last run's file costs only itself.
     */
    fun open(runBefore: () -> List<LogEvent>) {
        inOrder {
            val now = clock()

            // Each step stands alone, so that one that fails does not
            // take the list on the screen down with it.
            runCatching { store.dropOldRuns() }

            runCatching {
                for (event in runBefore()) {
                    store.add(event, now)
                }
            }

            shown.value = store.readNewest(EVENTS_SHOWN) { it.kind.shown }
        }
    }

    /** Writes an event that already has its times, such as a crash. */
    fun write(event: LogEvent) {
        inOrder {
            store.add(event, clock())

            if (event.kind.shown) {
                shown.value = (listOf(event) + shown.value).take(EVENTS_SHOWN)
            }
        }
    }

    /** Writes something that happened just now. */
    fun write(
        kind: LogKind,
        facts: Map<String, String> = emptyMap(),
    ) {
        write(LogEvent(clock(), sinceStart(), kind, facts))
    }

    /**
     * Runs `work` on the log's thread, after everything written so
     * far, with the whole log. Making a report uses it.
     */
    fun withAll(work: (List<LogEvent>) -> Unit) {
        inOrder { work(store.readAll()) }
    }
}
