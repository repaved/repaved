package app.repaved.launcher.drive

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.yield

/** A replay at this speed takes as long as the drive did. */
const val NORMAL_SPEED = 1.0

// A replay never runs slower than the drive, and never backward.
private fun atLeastNormal(speed: Double): Double {
    if (speed.isNaN()) {
        return NORMAL_SPEED
    }

    if (speed < NORMAL_SPEED) {
        return NORMAL_SPEED
    }

    return speed
}

/**
 * Reads how fast to replay a drive, typed as a number: "1" is the
 * speed it was driven at, and "8" is eight times as fast. Anything
 * missing, unreadable or slower than the drive gives normal speed.
 */
fun replaySpeedFrom(text: String?): Double {
    val speed = text?.trim()?.toDoubleOrNull() ?: return NORMAL_SPEED

    return atLeastNormal(speed)
}

// Waits until a position is due.
private suspend fun pause(
    wait: Long,
    isFirst: Boolean,
) {
    if (wait > 0) {
        delay(wait)
        return
    }

    // The first position is handed out at once, so that the map has
    // a place to show from its first picture.
    if (isFirst) {
        return
    }

    // A replay that is behind does not wait. It hands out what is
    // overdue and catches up. It still lets others run in between.
    // `positions` holds only the newest position, so without this a
    // listener would miss all but the last of them.
    yield()
}

// A moment that lies some milliseconds after another. A drive file
// may claim a gap longer than a clock can count. The answer is then
// the last moment there is, never a wrapped-around one in the past.
private fun later(
    moment: Long,
    by: Long,
): Long {
    if (by > Long.MAX_VALUE - moment) {
        return Long.MAX_VALUE
    }

    return moment + by
}

/**
 * A recorded drive, handed out again as if it were happening now. The
 * map reads it the way it reads GPS.
 *
 * Nothing happens until `run` is called with a drive. Until then
 * `positions` holds nothing, so a replay can be given to the map
 * first and its drive read afterward, off the main thread.
 *
 * `run` gives the first position at once and each later one when it
 * is due. Where the drive had no fixes for a while, the replay gives
 * none either, and `positions` keeps the last one, as GPS does. When
 * the drive is over, the last position stays.
 *
 * All timing comes from `elapsed`, never from the clock time.
 *
 * Each position is handed out as it was recorded, but for `elapsed`.
 * That is moved onto this unit's own clock: the first position gets
 * the moment the replay began, and each later one keeps its recorded
 * distance from the first. So at normal speed a replayed position
 * looks like a live one.
 *
 * A faster replay shortens the waits and changes nothing else. The
 * gaps in `elapsed` stay as recorded, so a filter that does its math
 * on `elapsed` sees the same drive at any speed. It also means that
 * `elapsed` runs ahead of the unit's clock in a faster replay. Compare
 * positions with each other, not with the clock.
 */
class Replay(
    speed: Double = NORMAL_SPEED,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) : CarPositionSource {
    private val speed = atLeastNormal(speed)

    private val newest = MutableStateFlow<CarPosition?>(null)

    override val positions: StateFlow<CarPosition?> = newest

    /**
     * Plays a drive from its first position to its last, then
     * returns. Cancel it to stop early.
     */
    suspend fun run(drive: List<CarPosition>) {
        val first = drive.firstOrNull() ?: return
        val began = now()

        for (position in drive) {
            val intoDrive = position.elapsed - first.elapsed
            val intoReplay = (intoDrive / speed).toLong()

            // Each wait is measured from the start of the replay, not
            // from the position before. Waits that are a little late
            // then do not add up over a long drive.
            val wait = intoReplay - (now() - began)

            pause(wait, isFirst = position === first)

            newest.value = position.copy(elapsed = later(began, intoDrive))
        }
    }
}
