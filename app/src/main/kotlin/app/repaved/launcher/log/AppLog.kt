package app.repaved.launcher.log

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.Display
import app.repaved.launcher.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.time.ZoneId
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.atomic.AtomicBoolean

private const val LOG_FOLDER = "log"

private const val CRASH_FOLDER = "crash"

private const val RUN_MARK_FILE = "run.txt"

private const val WORKER_NAME = "repaved-log"

// The map engine keeps what it has downloaded in this file.
private const val MAP_CACHE_FILE = "mbgl-offline.db"

// How often the numbers are written down while the app is on screen.
private const val NUMBERS_EVERY_MILLIS = 60_000L

private const val NANOS_IN_SECOND = 1_000_000_000.0

// The rate to count dropped frames against when the screen will not
// say its own.
private const val USUAL_REFRESH = 60f

private const val BYTES_IN_KILOBYTE = 1_024L

// Day and night colors, as the log names them.
private const val COLORS_DAY = "day"

private const val COLORS_NIGHT = "night"

// The parts of Android's full memory count that a report lists.
private val MEMORY_PARTS =
    listOf(
        "summary.total-pss",
        "summary.java-heap",
        "summary.native-heap",
        "summary.graphics",
        "summary.code",
    )

private val NO_EVENTS = MutableStateFlow<List<LogEvent>>(emptyList())

private val NO_MAP_NUMBERS = MutableStateFlow(MapNumbers())

private fun sinceStart(): Long =
    SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

private fun newWorker(): ScheduledExecutorService =
    Executors.newSingleThreadScheduledExecutor { work ->
        val thread = Thread(work, WORKER_NAME)

        // The log must never slow the map down, so its thread steps
        // aside for every other thread.
        thread.priority = Thread.MIN_PRIORITY
        thread.isDaemon = true

        thread
    }

private fun refreshRate(app: Application): Float {
    val display =
        app
            .getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)

    val rate = display?.refreshRate ?: USUAL_REFRESH

    if (rate <= 0f) {
        return USUAL_REFRESH
    }

    return rate
}

private fun screenOf(app: Application): String {
    val screen = app.resources.displayMetrics

    return "${screen.widthPixels}x${screen.heightPixels} " +
        "at ${screen.densityDpi} dpi"
}

// Which build this is. A start and a crash both write it down.
private fun buildFacts(): Map<String, String> =
    mapOf(
        Fact.VERSION to BuildConfig.VERSION_NAME,
        Fact.BUILD to BuildConfig.BUILD_TYPE,
        Fact.COMMIT to BuildConfig.COMMIT,
    )

// What the app and the unit are. A start writes it down, and a report
// lists it.
private fun unitFacts(app: Application): Map<String, String> {
    val android = "${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}"

    return buildFacts() +
        mapOf(
            Fact.UNIT to "${Build.MANUFACTURER} ${Build.MODEL}",
            Fact.ANDROID to android,
            Fact.SCREEN to screenOf(app),
            Fact.REFRESH to refreshRate(app).toString(),
            Fact.LANGUAGE to
                app.resources.configuration.locales[0]
                    .toLanguageTag(),
        )
}

private fun startFacts(app: Application): Map<String, String> {
    val mapCache = File(app.filesDir, MAP_CACHE_FILE)

    return unitFacts(app) +
        mapOf(
            Fact.SINCE_BOOT to Process.getStartElapsedRealtime().toString(),
            Fact.MAP_CACHE to mapCache.length().toString(),
        )
}

// Android's full count of the app's memory. It is slow, so it is
// taken only for a report, while nobody is looking at the map.
private fun fullMemoryCount(): List<Pair<String, String>> {
    val info = Debug.MemoryInfo()

    Debug.getMemoryInfo(info)

    return MEMORY_PARTS.map { part ->
        val kilobytes = info.getMemoryStat(part)?.toLongOrNull() ?: 0

        "memory, $part" to "${kilobytes * BYTES_IN_KILOBYTE} bytes"
    }
}

/**
 * The app's own log. It is a set of files on the unit, in the app's
 * own storage, and it keeps about two weeks of driving. Nothing in it
 * is sent anywhere, and it needs no permission.
 *
 * Any part of the app may write to it, from any thread:
 *
 *     AppLog.write(LogKind.ERROR, mapOf(Fact.WHAT to "..."))
 *
 * Before `start` has run, every call here does nothing, so code that
 * writes to the log still works in a unit test.
 */
object AppLog {
    private val started = AtomicBoolean(false)
    private val sawFirstGps = AtomicBoolean(false)

    private var book: LogBook? = null
    private var crashFiles: CrashFiles? = null
    private var runMark: RunMark? = null
    private var memory: MemoryReader? = null
    private var worker: ScheduledExecutorService? = null
    private var unitNow: () -> List<Pair<String, String>> = { emptyList() }

    private val drawing = Handler(Looper.getMainLooper())

    private val crash = MutableStateFlow<LogEvent?>(null)
    private val unseen = MutableStateFlow(false)
    private val held = MutableStateFlow<Long?>(null)

    private var heldMost = 0L
    private var screensUp = 0

    /** The map's watch, or null before `start`. `MapLog` feeds it. */
    var mapWatch: MapWatch? = null
        private set

    /** The newest events for "What happened", newest first. */
    val recent: StateFlow<List<LogEvent>>
        get() = book?.recent ?: NO_EVENTS

    /** The map's numbers for this run. */
    val mapNumbers: StateFlow<MapNumbers>
        get() = mapWatch?.ofRun ?: NO_MAP_NUMBERS

    /** The last crash that is still kept, or null. */
    val lastCrash: StateFlow<LogEvent?> = crash

    /** Whether there is a crash that nobody has been told about. */
    val crashUnseen: StateFlow<Boolean> = unseen

    /** The memory the app holds, in bytes, as last measured. */
    val memoryHeld: StateFlow<Long?> = held

    /** Writes something that happened just now. */
    fun write(
        kind: LogKind,
        facts: Map<String, String> = emptyMap(),
    ) {
        book?.write(kind, facts)
    }

    /**
     * Writes an error. `what` says what failed, in a few plain English
     * words, for the report. `why` is the reason as the system gave
     * it. The screen shows "Something failed" and the reason, because
     * `what` is not in the string file and cannot be translated.
     */
    fun error(
        what: String,
        why: String,
    ) {
        write(LogKind.ERROR, mapOf(Fact.WHAT to what, Fact.WHY to why))
    }

    /**
     * Writes the first GPS fix of this run, with how long it took.
     * Call it for every fix. Only the first one is written. `accuracy`
     * is in meters, or null when the fix did not say.
     */
    fun firstGps(accuracy: Double?) {
        if (sawFirstGps.getAndSet(true)) {
            return
        }

        val facts = mutableMapOf(Fact.TOOK to sinceStart().toString())

        if (accuracy != null) {
            facts[Fact.ACCURACY] = accuracy.toString()
        }

        write(LogKind.FIRST_GPS, facts)
    }

    // Runs on the log's thread.
    private fun measureMemory(thenWrite: Boolean) {
        val reader = memory ?: return
        val now = reader.held() ?: return

        if (now > heldMost) {
            heldMost = now
        }

        held.value = now

        if (!thenWrite) {
            return
        }

        write(
            LogKind.MEMORY,
            mapOf(
                Fact.HELD to now.toString(),
                Fact.HELD_MOST to heldMost.toString(),
                Fact.UNIT_FREE to reader.unitFree().toString(),
            ),
        )
    }

    /**
     * Brings the numbers that Diagnostics shows up to date. Call it
     * from the thread that draws.
     */
    fun refreshNumbers() {
        mapWatch?.take()
        worker?.execute { runCatching { measureMemory(thenWrite = false) } }
    }

    // Writes the numbers down. Runs on the thread that draws, because
    // the map's counters live there.
    private fun writeNumbers() {
        val clock = System.currentTimeMillis()
        val onScreen = screensUp > 0

        mapWatch?.take()

        worker?.execute {
            runCatching {
                measureMemory(thenWrite = true)
                runMark?.write(onScreen = onScreen, now = clock)
            }
        }
    }

    private val everyMinute =
        object : Runnable {
            override fun run() {
                writeNumbers()
                drawing.postDelayed(this, NUMBERS_EVERY_MILLIS)
            }
        }

    private fun cameOnScreen() {
        screensUp++

        if (screensUp > 1) {
            return
        }

        writeNumbers()
        drawing.postDelayed(everyMinute, NUMBERS_EVERY_MILLIS)
    }

    private fun leftScreen() {
        screensUp--

        if (screensUp > 0) {
            return
        }

        drawing.removeCallbacks(everyMinute)
        writeNumbers()

        // The time away must not count as a slow frame or a slow fill.
        mapWatch?.rest()
    }

    /**
     * Flags this moment. The map's numbers so far are written first,
     * so the frame lines just above the mark describe the seconds
     * before it. The mark holds where the map was looking, because "it
     * looked wrong here" needs a "here". Call it from the thread that
     * draws.
     */
    fun markProblem() {
        writeNumbers()
        write(LogKind.MARK, mapWatch?.lookingAt?.invoke().orEmpty())
    }

    /**
     * The app wears day or night colors now. Call it at the start and
     * at each change, from the thread that draws. The numbers carry
     * it, so a report can tell a day drive from a night drive.
     */
    fun colors(night: Boolean) {
        mapWatch?.colorsChanged(if (night) COLORS_NIGHT else COLORS_DAY)
    }

    /** Someone closed the notice about the last crash. */
    fun crashNoticeClosed() {
        unseen.value = false
        worker?.execute { runCatching { crashFiles?.markSeen() } }
    }

    /**
     * Makes a report and hands its text to `work`, on the log's own
     * thread. Writing the file there keeps the screen free. Call it
     * from the thread that draws.
     */
    fun withReport(work: (String) -> Unit) {
        val now = System.currentTimeMillis()

        mapWatch?.take()

        book?.withAll { events ->
            // The log's thread drops a failure without a word. A report
            // that was asked for must not vanish that way, so a failure
            // here becomes a line that the screen shows.
            val made =
                runCatching {
                    val text =
                        reportText(
                            made = now,
                            zone = ZoneId.systemDefault(),
                            unitNow = unitNow() + fullMemoryCount(),
                            lastCrash = crashFiles?.last(),
                            events = events,
                        )

                    work(text)
                }

            made.exceptionOrNull()?.let { failure ->
                write(
                    LogKind.REPORT_FAILED,
                    mapOf(Fact.WHY to failure.toString()),
                )
            }
        }
    }

    // What the run before left behind: a crash, or an end that left
    // no record. Runs on the log's thread.
    private fun runBefore(
        now: Long,
        store: LogStore,
    ): List<LogEvent> {
        val files = crashFiles ?: return emptyList()
        val newCrash = files.takeNew(store.ownRun())
        val lastSeen = runMark?.lastSeenOnScreen()

        files.dropOld(store.oldestRunKept())
        runMark?.write(onScreen = false, now = now)

        crash.value = files.last()
        unseen.value = files.isUnseen()

        if (newCrash != null) {
            return listOf(newCrash)
        }

        if (lastSeen == null) {
            return emptyList()
        }

        val ended =
            LogEvent(
                time = now,
                sinceStart = 0,
                kind = LogKind.ENDED,
                facts = mapOf(Fact.LAST_SEEN to lastSeen.toString()),
            )

        return listOf(ended)
    }

    private val screens =
        object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                cameOnScreen()
            }

            override fun onActivityStopped(activity: Activity) {
                leftScreen()
            }

            // Android makes us write the rest. The log has nothing to
            // do in them.
            override fun onActivityCreated(
                activity: Activity,
                saved: Bundle?,
            ) {
                return
            }

            override fun onActivityResumed(activity: Activity) {
                return
            }

            override fun onActivityPaused(activity: Activity) {
                return
            }

            override fun onActivitySaveInstanceState(
                activity: Activity,
                saved: Bundle,
            ) {
                return
            }

            override fun onActivityDestroyed(activity: Activity) {
                return
            }
        }

    private val shortOfMemory =
        object : ComponentCallbacks2 {
            // Android also calls this each time the app leaves the
            // screen, which is not a shortage. Only the calls that
            // arrive while the app is running say the unit is short.
            override fun onTrimMemory(level: Int) {
                if (level > ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
                    return
                }

                write(
                    LogKind.MEMORY_LOW,
                    mapOf(
                        Fact.LEVEL to level.toString(),
                        Fact.HELD to held.value?.toString().orEmpty(),
                    ),
                )
            }

            override fun onConfigurationChanged(config: Configuration) {
                return
            }

            @Suppress("OVERRIDE_DEPRECATION")
            override fun onLowMemory() {
                return
            }
        }

    /**
     * Starts the log. The app calls it once, before any screen. The
     * first thing it does is to catch crashes, so that even a crash
     * during the start is written down.
     *
     * The files are kept in the part of the app's storage that can be
     * read before the unit is unlocked after a cold start. An early
     * start, when there is one, can then write to the log and show
     * the last crash.
     */
    fun start(app: Application) {
        if (started.getAndSet(true)) {
            return
        }

        val storage = app.createDeviceProtectedStorageContext().filesDir
        val folder = File(storage, LOG_FOLDER)
        val files = CrashFiles(File(folder, CRASH_FOLDER))
        val clock = { System.currentTimeMillis() }

        Thread.setDefaultUncaughtExceptionHandler(
            CrashCatcher(
                files = files,
                build = buildFacts(),
                clock = clock,
                sinceStart = ::sinceStart,
                next = Thread.getDefaultUncaughtExceptionHandler(),
            ),
        )

        val thread = newWorker()
        val store = LogStore(folder, ZoneId.systemDefault())
        val log = LogBook(store, clock, ::sinceStart, thread)
        val period = (NANOS_IN_SECOND / refreshRate(app)).toLong()

        crashFiles = files
        runMark = RunMark(File(folder, RUN_MARK_FILE))
        memory = MemoryReader(app)
        worker = thread
        book = log
        mapWatch = MapWatch(period, ::sinceStart, ::write)
        unitNow = { unitFacts(app).toList() }

        val now = clock()

        log.open { runBefore(now, store) }
        log.write(LogKind.START, startFacts(app))

        app.registerActivityLifecycleCallbacks(screens)
        app.registerComponentCallbacks(shortOfMemory)

        // Android can refuse this, and the app must start anyway.
        runCatching {
            app
                .getSystemService(ConnectivityManager::class.java)
                .registerDefaultNetworkCallback(
                    InternetWatch(::sinceStart, ::write),
                )
        }
    }
}
