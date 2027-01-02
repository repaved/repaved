package app.repaved.launcher.log

private const val PAIR_BREAK = ','

private const val COUNT_BREAK = ':'

private const val HALF = 0.5

/**
 * Counts how often each whole number of milliseconds was measured, so
 * that the middle and the worst can be read back later. It holds one
 * counter for each millisecond up to its limit. Adding a time makes
 * nothing new in memory, so it is safe to do for every frame. A time
 * past the limit counts as the limit.
 *
 * In the log it reads "16:120,17:340", which means 16 ms 120 times
 * and 17 ms 340 times. Two tallies can be added together, so the
 * numbers of each minute add up to the numbers of a whole drive.
 */
class Tally(
    private val limit: Int,
) {
    private val counts = IntArray(limit + 1)

    /** How many times were added. */
    var total = 0
        private set

    /** The longest time added, or 0 when there is none. */
    var worst = 0
        private set

    private fun addTimes(
        millis: Int,
        times: Int,
    ) {
        val slot = millis.coerceIn(0, limit)

        counts[slot] += times
        total += times

        if (slot > worst) {
            worst = slot
        }
    }

    fun add(millis: Long) {
        addTimes(millis.coerceIn(0, limit.toLong()).toInt(), 1)
    }

    fun add(other: Tally) {
        for (millis in 0..other.limit) {
            val times = other.counts[millis]

            if (times > 0) {
                addTimes(millis, times)
            }
        }
    }

    /**
     * The time that this share of all times stayed at or under. A
     * share of 0.5 gives the middle. It is null when nothing was
     * added.
     */
    fun atShare(share: Double): Int? {
        if (total == 0) {
            return null
        }

        val needed = (total * share).coerceAtLeast(1.0)
        var seen = 0

        for (millis in 0..limit) {
            seen += counts[millis]

            if (seen >= needed) {
                return millis
            }
        }

        return worst
    }

    /** The middle time, or null when nothing was added. */
    fun middle(): Int? = atShare(HALF)

    /** The tally as text for the log. Empty when nothing was added. */
    fun write(): String {
        val text = StringBuilder()

        for (millis in 0..limit) {
            val times = counts[millis]

            if (times == 0) {
                continue
            }

            if (text.isNotEmpty()) {
                text.append(PAIR_BREAK)
            }

            text.append(millis).append(COUNT_BREAK).append(times)
        }

        return text.toString()
    }

    /** Adds what `write` wrote. A damaged piece is skipped. */
    fun addWritten(text: String?) {
        if (text.isNullOrEmpty()) {
            return
        }

        for (pair in text.split(PAIR_BREAK)) {
            val parts = pair.split(COUNT_BREAK)
            val millis = parts.getOrNull(0)?.toIntOrNull() ?: continue
            val times = parts.getOrNull(1)?.toIntOrNull() ?: continue

            if (times > 0) {
                addTimes(millis, times)
            }
        }
    }
}
