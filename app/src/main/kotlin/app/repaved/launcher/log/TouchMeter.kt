package app.repaved.launcher.log

/** A touch that took longer than this to show counts as this. */
const val TOUCH_LIMIT_MILLIS = 1_000

/**
 * Times how long the map takes to answer a finger: from the moment
 * Android says the finger moved, to the moment the map has finished
 * the frame that shows it. The time the screen itself then needs to
 * light up is not in it. Nothing inside the app can see that.
 *
 * Several finger moves can arrive before one frame. The oldest one
 * that has not been shown yet is the one that is timed, so the number
 * is the longest wait, not the shortest.
 *
 * The map draws on a thread of its own. A frame that was already
 * being drawn when the finger moved cannot show that move, so it does
 * not stop the clock. Only a frame that began after the move does.
 *
 * `all` holds every answer. `first` holds only the first answer of
 * each drag, which is the wait someone feels when they put a finger
 * down and start to pull.
 */
class TouchMeter {
    var all = Tally(TOUCH_LIMIT_MILLIS)
        private set

    var first = Tally(TOUCH_LIMIT_MILLIS)
        private set

    // Whether a finger move is waiting for a frame to show it, and
    // when the oldest such move happened.
    private var waiting = false
    private var waitingSince = 0L

    // Whether a frame began after that move.
    private var beganSince = false

    private var firstOfDrag = false

    /** A finger went down and began to move the map. */
    fun dragBegan() {
        firstOfDrag = true
        waiting = false
    }

    /** The finger moved, and Android stamped it with `eventMillis`. */
    fun touched(eventMillis: Long) {
        if (waiting) {
            return
        }

        waiting = true
        waitingSince = eventMillis
        beganSince = false
    }

    /** The map began to draw a frame. */
    fun frameBegan() {
        if (waiting) {
            beganSince = true
        }
    }

    /** The map finished a frame at `nowMillis`, on the same clock. */
    fun shown(nowMillis: Long) {
        if (!waiting) {
            return
        }

        if (!beganSince) {
            return
        }

        waiting = false

        val took = nowMillis - waitingSince

        all.add(took)

        if (firstOfDrag) {
            first.add(took)
            firstOfDrag = false
        }
    }

    /** The finger came up. A move that was never shown is dropped. */
    fun dragEnded() {
        waiting = false
        firstOfDrag = false
    }

    /** Hands over both tallies and starts new ones. */
    fun take(): Pair<Tally, Tally> {
        val taken = all to first

        all = Tally(TOUCH_LIMIT_MILLIS)
        first = Tally(TOUCH_LIMIT_MILLIS)

        return taken
    }
}
