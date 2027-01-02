package app.repaved.launcher.log

import kotlin.math.roundToLong

/**
 * A frame time longer than this is kept in the tally as this. Dropped
 * frames are still worked out from the real time, so a long stall is
 * counted in full.
 */
const val FRAME_LIMIT_MILLIS = 700

/**
 * How many turns of the screen the map may go without a new camera
 * before it counts as waiting. A map that waits is not slow. A held
 * arrow key moves the map 20 times a second, and a position may come
 * once a second. The time between those steps is the key's or the
 * GPS's, and must not be counted as frames the map dropped.
 */
const val WAIT_LIMIT_PERIODS = 2

/**
 * A move has to last this many frames in a row before it counts. The
 * camera is set once or twice when the app starts, and a single press
 * of an arrow key moves it once. Those are jumps, not moves, and
 * their frames say nothing about how smooth the map is.
 */
const val SHORTEST_MOVE_FRAMES = 3

private const val NANOS_IN_MILLI = 1_000_000L

/**
 * What a meter counted since it was last asked.
 *
 * - `frames` is how many frames followed another frame of the same
 *   move. Only those have a time. A move shorter than
 *   `SHORTEST_MOVE_FRAMES` is left out.
 * - `dropped` is how many more frames the screen could have shown in
 *   that time.
 * - `times` holds the time from each frame to the next.
 * - `drawMean` and `drawWorst` are what the map engine says it spent
 *   on one frame, in milliseconds.
 */
class FrameNumbers(
    val frames: Int,
    val dropped: Int,
    val times: Tally,
    val drawMean: Double,
    val drawWorst: Double,
)

/**
 * Times the map's frames while the map has something new to draw. A
 * still map draws nothing, so only frames that follow a move of the
 * camera are counted, and only while the camera keeps moving.
 *
 * Each frame comes with the time the camera first moved after the
 * frame before. If that was soon, the map had work waiting, and the
 * time to this frame is the map's own. If it was late, the map was
 * waiting for a finger, a key or a position, and the move is over.
 * A stall of any length in the middle of a move is counted.
 *
 * It is told about every frame the map finishes, so it has to cost
 * next to nothing. One frame is a few additions and one counter. It
 * makes nothing new in memory and touches no file. The numbers are
 * written down about once a minute, somewhere else.
 *
 * `periodNanos` is how long the screen shows one frame: 16.7
 * milliseconds at 60 frames a second. Dropped frames are counted
 * against that. If the map is ever held to a lower rate on purpose,
 * pass that rate's period here instead.
 */
class FrameMeter(
    private val periodNanos: Long,
) {
    private var times = Tally(FRAME_LIMIT_MILLIS)
    private var frames = 0
    private var dropped = 0

    private var drawCount = 0
    private var drawSum = 0.0
    private var drawWorst = 0.0

    // Whether a move is going on, and when its last frame finished.
    private var moving = false
    private var lastFrame = 0L

    // The frames of one move in a row. Dropped frames are worked out
    // for the whole row at once, so a frame that is reported a little
    // late and the next one a little early cancel out.
    private var rowNanos = 0L
    private var rowFrames = 0

    // The first gaps of a row wait here until the row is long enough
    // to count as a move.
    private val firstGaps = LongArray(SHORTEST_MOVE_FRAMES - 1)

    private fun endRow() {
        val couldShow = (rowNanos.toDouble() / periodNanos).roundToLong()
        val missed = couldShow - rowFrames

        if (rowFrames >= SHORTEST_MOVE_FRAMES && missed > 0) {
            dropped += missed.toInt()
        }

        rowNanos = 0
        rowFrames = 0
    }

    /** The map stopped, or someone else is moving it now. */
    fun rest() {
        endRow()
        moving = false
    }

    private fun count(gapNanos: Long) {
        times.add((gapNanos.toDouble() / NANOS_IN_MILLI).roundToLong())
        frames++
    }

    /**
     * The map finished a frame at `nowNanos`. The camera first moved
     * at `askedNanos` after the frame before. `drawMillis` is what the
     * engine says it spent on the frame.
     */
    fun frame(
        nowNanos: Long,
        askedNanos: Long,
        drawMillis: Double,
    ) {
        drawCount++
        drawSum += drawMillis

        if (drawMillis > drawWorst) {
            drawWorst = drawMillis
        }

        val wasMoving = moving
        val gap = nowNanos - lastFrame
        val waited = askedNanos - lastFrame

        moving = true
        lastFrame = nowNanos

        if (!wasMoving) {
            return
        }

        if (waited > WAIT_LIMIT_PERIODS * periodNanos) {
            endRow()
            return
        }

        rowNanos += gap
        rowFrames++

        if (rowFrames < SHORTEST_MOVE_FRAMES) {
            firstGaps[rowFrames - 1] = gap
            return
        }

        if (rowFrames == SHORTEST_MOVE_FRAMES) {
            firstGaps.forEach { waiting -> count(waiting) }
        }

        count(gap)
    }

    /** What was counted since the last call. Counting starts again. */
    fun take(): FrameNumbers {
        endRow()

        val mean = if (drawCount == 0) 0.0 else drawSum / drawCount
        val taken = FrameNumbers(frames, dropped, times, mean, drawWorst)

        times = Tally(FRAME_LIMIT_MILLIS)
        frames = 0
        dropped = 0
        drawCount = 0
        drawSum = 0.0
        drawWorst = 0.0

        return taken
    }
}
