package app.repaved.launcher.log

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * A fill that takes this long gets a line of its own under "What
 * happened", because someone looking at the map would have seen the
 * gap. Every fill, fast or slow, is in the numbers.
 */
const val SLOW_FILL_MILLIS = 1_000L

// The map can fail again and again while the internet is away. One
// line every ten seconds, with a count, says as much as a flood.
private const val ERROR_PAUSE_MILLIS = 10_000L

/**
 * What a map error says when the engine could not draw a frame. The
 * engine gives no words for that, so the log keeps this code, and the
 * screen has words for it in the string file.
 */
const val RENDER_FAILED = "render-failed"

private const val YES = "1"

private const val TIME_BREAK = ","

/**
 * The map's numbers for this run so far, as Diagnostics shows them.
 * `touchMiddle` is null until a finger has moved the map.
 */
data class MapNumbers(
    val frames: Int = 0,
    val dropped: Int = 0,
    val touchMiddle: Int? = null,
)

private fun oneDecimal(value: Double): String =
    "%.1f".format(Locale.ROOT, value)

/**
 * Watches the map: how fast it draws while it moves, how fast it
 * answers a finger, and how long it takes to fill an area.
 *
 * It is told about every frame, every move and every piece of map by
 * `MapLog`, all on the thread that draws. So each of those calls only
 * counts. Nothing is written until `take`, which runs about once a
 * minute.
 *
 * Frames are counted whoever moves the map. A move that a finger
 * started is counted apart from a move that the app or a key started,
 * because a drag and a drive stress the map in different ways.
 */
class MapWatch(
    periodNanos: Long,
    private val sinceStart: () -> Long,
    private val write: (LogKind, Map<String, String>) -> Unit,
) {
    private val touchFrames = FrameMeter(periodNanos)
    private val appFrames = FrameMeter(periodNanos)
    private val touch = TouchMeter()
    private val fill = FillMeter()

    private val fills =
        FillFrom.entries.associateWith { mutableListOf<Long>() }

    private val touchOfRun = Tally(TOUCH_LIMIT_MILLIS)
    private val numbers = MutableStateFlow(MapNumbers())

    // Whether the camera moved since the last frame, and when it
    // first did.
    private var moved = false
    private var movedAtNanos = 0L

    // Whether a finger started the move that is going on.
    private var byTouch = false

    // Whether a move is under way that the map was told of when it
    // began and will be told of when it ends: a glide by the app, a
    // drag, or the glide after a drag.
    private var moveOpen = false

    // Whether a finger is on the map and moving it.
    private var fingerDown = false

    // Day or night colors, as the log names them, once known.
    private var colors = ""

    private var sawFirstPicture = false
    private var sawFirstFullMap = false

    private var sawError = false
    private var lastError = ""
    private var lastErrorAt = 0L
    private var errorsHeldBack = 0

    /** The numbers of this run, as of the last `take`. */
    val ofRun: StateFlow<MapNumbers> = numbers

    /**
     * Says where the map is looking, as facts for the log. `MapLog`
     * sets it while there is a map.
     */
    var lookingAt: (() -> Map<String, String>)? = null

    /** The camera moved at `nowNanos`, whoever moved it. */
    fun cameraMoved(nowNanos: Long) {
        if (moved) {
            return
        }

        moved = true
        movedAtNanos = nowNanos
    }

    /** The map began to draw a frame. */
    fun frameBegan() {
        touch.frameBegan()
    }

    /** A move began. `fromTouch` says whether a finger began it. */
    fun moveBegan(fromTouch: Boolean) {
        byTouch = fromTouch
        moveOpen = true
    }

    /** The move, and any glide after it, is over. */
    fun moveEnded() {
        byTouch = false
        moveOpen = false
    }

    fun dragBegan() {
        fingerDown = true
        touch.dragBegan()
    }

    /** A finger moved, and Android stamped it with `eventMillis`. */
    fun touched(eventMillis: Long) {
        touch.touched(eventMillis)
    }

    fun dragEnded() {
        fingerDown = false
        touch.dragEnded()
    }

    /**
     * The colors changed to `code`, "day" or "night". The numbers so
     * far are written first, under the colors they were counted in,
     * so a report can tell a day drive from a night drive.
     */
    fun colorsChanged(code: String) {
        if (code == colors) {
            return
        }

        take()
        colors = code
        write(LogKind.COLORS, mapOf(Fact.COLORS to code))
    }

    fun pieceFromInternet() {
        fill.pieceFromInternet()
    }

    fun pieceFromSaved() {
        fill.pieceFromSaved()
    }

    fun pieceFailed() {
        fill.pieceFailed()
    }

    private fun filled(done: Fill) {
        val facts =
            mutableMapOf(
                Fact.TOOK to done.millis.toString(),
                Fact.FROM_INTERNET to done.fromInternet.toString(),
                Fact.FROM_SAVED to done.fromSaved.toString(),
                Fact.FAILED to done.failed.toString(),
            )

        // The first full map is timed from the start of the app, not
        // from the first frame, because that is the wait at the start
        // of a drive.
        if (!sawFirstFullMap) {
            sawFirstFullMap = true
            facts[Fact.TOOK] = sinceStart().toString()
            facts[Fact.FIRST] = YES
            write(LogKind.AREA_FILLED, facts)
            return
        }

        fills.getValue(done.from).add(done.millis)

        if (done.millis >= SLOW_FILL_MILLIS) {
            write(LogKind.AREA_FILLED, facts)
        }
    }

    /**
     * The map finished a frame. `nowNanos` and `nowMillis` are the
     * same moment on the clock that never jumps. `complete` is the
     * engine's word that nothing in view was missing, and
     * `drawMillis` is what it says the frame cost.
     */
    fun frame(
        nowNanos: Long,
        nowMillis: Long,
        complete: Boolean,
        drawMillis: Double,
    ) {
        if (!sawFirstPicture) {
            sawFirstPicture = true

            write(
                LogKind.FIRST_PICTURE,
                mapOf(Fact.TOOK to sinceStart().toString()),
            )
        }

        // The map glides by itself while a move is open and no finger
        // holds it: when the app sends the camera after the car, and
        // in the glide after a drag. A finger can stop for a moment,
        // and a key's steps are never announced, so those may wait.
        val gliding = moveOpen && !fingerDown

        if (moved && byTouch) {
            touchFrames.frame(nowNanos, movedAtNanos, gliding, drawMillis)
            appFrames.rest()
            touch.shown(nowMillis)
        }

        if (moved && !byTouch) {
            appFrames.frame(nowNanos, movedAtNanos, gliding, drawMillis)
            touchFrames.rest()
        }

        // A glide is due to move the camera for every frame. A frame
        // without a move is then a late step, not the end of the move.
        if (!moved && !gliding) {
            touchFrames.rest()
            appFrames.rest()
        }

        moved = false

        fill.frame(nowMillis, complete)?.let { done -> filled(done) }
    }

    private fun writeError(count: Int) {
        write(
            LogKind.MAP_ERROR,
            mapOf(Fact.WHAT to lastError, Fact.COUNT to count.toString()),
        )
    }

    /** The map engine said that something failed. */
    fun failed(
        what: String,
        nowMillis: Long,
    ) {
        val sinceLast = nowMillis - lastErrorAt

        if (sawError && sinceLast < ERROR_PAUSE_MILLIS) {
            errorsHeldBack++
            return
        }

        lastError = what
        writeError(errorsHeldBack + 1)

        sawError = true
        lastErrorAt = nowMillis
        errorsHeldBack = 0
    }

    /**
     * The map went away or left the screen, so no move is going on
     * and no gap is being filled.
     */
    fun rest() {
        touchFrames.rest()
        appFrames.rest()
        touch.dragEnded()
        fill.rest()
        moved = false
        byTouch = false
        moveOpen = false
        fingerDown = false
    }

    private fun frameFacts(
        by: String,
        counted: FrameNumbers,
    ): MutableMap<String, String> =
        mutableMapOf(
            Fact.BY to by,
            Fact.COLORS to colors,
            Fact.FRAMES to counted.frames.toString(),
            Fact.DROPPED to counted.dropped.toString(),
            Fact.FRAME_TIMES to counted.times.write(),
            Fact.DRAWN to counted.drawn.toString(),
            Fact.DRAW_MEAN to oneDecimal(counted.drawMean),
            Fact.DRAW_WORST to oneDecimal(counted.drawWorst),
        )

    // Errors that were held back get their line now. Otherwise a
    // burst with nothing after it would read as one error.
    private fun takeErrors() {
        if (errorsHeldBack == 0) {
            return
        }

        writeError(errorsHeldBack)
        errorsHeldBack = 0
    }

    private fun takeFills() {
        if (fills.values.all { it.isEmpty() }) {
            return
        }

        val facts =
            fills
                .filterValues { it.isNotEmpty() }
                .map { (from, times) ->
                    from.code to times.joinToString(TIME_BREAK)
                }.toMap()

        write(LogKind.FILLS, facts + (Fact.COLORS to colors))

        fills.values.forEach { it.clear() }
    }

    /**
     * Writes what was counted since the last call, and starts
     * counting again. It writes nothing when nothing moved.
     */
    fun take() {
        val byFinger = touchFrames.take()
        val byApp = appFrames.take()
        val (touchAll, touchFirst) = touch.take()

        if (byFinger.frames > 0 || touchAll.total > 0) {
            val facts = frameFacts(BY_TOUCH, byFinger)

            facts[Fact.TOUCH_TIMES] = touchAll.write()
            facts[Fact.TOUCH_FIRST_TIMES] = touchFirst.write()

            write(LogKind.FRAMES, facts)
        }

        if (byApp.frames > 0) {
            write(LogKind.FRAMES, frameFacts(BY_APP, byApp))
        }

        takeFills()
        takeErrors()

        touchOfRun.add(touchAll)

        val before = numbers.value

        numbers.value =
            MapNumbers(
                frames = before.frames + byFinger.frames + byApp.frames,
                dropped = before.dropped + byFinger.dropped + byApp.dropped,
                touchMiddle = touchOfRun.middle(),
            )
    }
}
