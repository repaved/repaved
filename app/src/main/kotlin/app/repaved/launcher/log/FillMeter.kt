package app.repaved.launcher.log

/**
 * Where the pieces of one filled map area came from. This is what
 * tells a start with an empty cache from a start with a full one.
 * `code` is the word in the log file.
 */
enum class FillFrom(
    val code: String,
) {
    /** Every piece was downloaded. The cache had none of this area. */
    INTERNET("internet"),

    /** Every piece was on the unit already. */
    SAVED("saved"),

    /** Some of each. */
    BOTH("both"),

    /** No piece was loaded. The map only had to draw again. */
    MEMORY("memory"),
}

/**
 * One time the map had a gap and then filled it: how long the gap was
 * there, and how many pieces arrived from where.
 */
data class Fill(
    val millis: Long,
    val fromInternet: Int,
    val fromSaved: Int,
    val failed: Int,
) {
    val from: FillFrom
        get() {
            if (fromInternet > 0 && fromSaved > 0) {
                return FillFrom.BOTH
            }

            if (fromInternet > 0) {
                return FillFrom.INTERNET
            }

            if (fromSaved > 0) {
                return FillFrom.SAVED
            }

            return FillFrom.MEMORY
        }
}

/**
 * Times how long the map takes to fill an area. The map engine says
 * for each frame whether everything in view was there. The first
 * frame with something missing starts the clock, and the next
 * complete frame stops it.
 *
 * It also counts the pieces that arrive in between, by where they
 * came from.
 */
class FillMeter {
    // Whether the map has a gap right now, and when the first frame
    // with that gap was drawn.
    private var hasGap = false
    private var gapSince = 0L

    private var fromInternet = 0
    private var fromSaved = 0
    private var failed = 0

    fun pieceFromInternet() {
        fromInternet++
    }

    fun pieceFromSaved() {
        fromSaved++
    }

    fun pieceFailed() {
        failed++
    }

    /**
     * The map went away or left the screen. A gap that was open is
     * forgotten, or the time away would count as time to fill.
     */
    fun rest() {
        hasGap = false
        fromInternet = 0
        fromSaved = 0
        failed = 0
    }

    /**
     * The map finished a frame at `nowMillis`. `complete` is the
     * engine's word that nothing in view was missing. It returns the
     * fill that this frame completed, or null.
     */
    fun frame(
        nowMillis: Long,
        complete: Boolean,
    ): Fill? {
        if (!complete && !hasGap) {
            hasGap = true
            gapSince = nowMillis
            return null
        }

        if (!complete) {
            return null
        }

        if (!hasGap) {
            return null
        }

        val fill =
            Fill(
                millis = nowMillis - gapSince,
                fromInternet = fromInternet,
                fromSaved = fromSaved,
                failed = failed,
            )

        hasGap = false
        fromInternet = 0
        fromSaved = 0
        failed = 0

        return fill
    }
}
