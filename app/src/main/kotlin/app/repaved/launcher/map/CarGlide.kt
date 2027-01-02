package app.repaved.launcher.map

import kotlin.math.cos
import kotlin.math.sqrt

// GPS gives about one position a second, so a glide from one to the
// next starts out lasting this long, in milliseconds.
private const val USUAL_GAP = 1000.0

// The glide then learns how far apart positions really come. Only
// gaps between these two count. A shorter one is the same fix
// arriving twice, and a longer one is a tunnel.
private const val SHORTEST_GAP = 500L

private const val LONGEST_GAP = 2000L

// A real receiver's positions are not evenly spaced. The glide goes
// by the longest of this many gaps, not by their average, so that a
// receiver that runs late now and then does not leave the car
// standing each time.
private const val GAPS_KEPT = 5

// A glide lasts a little longer than that gap. A position that
// comes a moment later still finds the car moving, not standing and
// waiting for it.
private const val GLIDE_STRETCH = 1.15

// A move longer than this, in meters, is not a glide. The car comes
// out of a tunnel, or the first position arrives, and the map goes
// straight there.
private const val JUMP_METERS = 250.0

private const val METERS_PER_DEGREE_NORTH = 110_540.0

private const val METERS_PER_DEGREE_EAST_AT_EQUATOR = 111_320.0

private const val HALF_TURN = 180.0

private const val FULL_TURN = 360.0

/**
 * Where the car is drawn at one moment, and the way it faces in
 * degrees clockwise from north. The heading is null while nobody
 * knows it.
 */
data class CarPlace(
    val latitude: Double,
    val longitude: Double,
    val heading: Double?,
)

internal fun metersBetween(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double,
): Double {
    val east =
        (toLongitude - fromLongitude) *
            METERS_PER_DEGREE_EAST_AT_EQUATOR *
            cos(Math.toRadians(fromLatitude))

    val north = (toLatitude - fromLatitude) * METERS_PER_DEGREE_NORTH

    return sqrt(east * east + north * north)
}

/**
 * A heading part of the way from one to another, turning the short
 * way round. `share` runs from 0 to 1.
 */
internal fun headingBetween(
    from: Double,
    to: Double,
    share: Double,
): Double {
    val turn = (to - from + HALF_TURN).mod(FULL_TURN) - HALF_TURN

    return (from + turn * share).mod(FULL_TURN)
}

private fun between(
    from: Double,
    to: Double,
    share: Double,
): Double = from + (to - from) * share

/**
 * The heading part of the way through a glide. A heading that is not
 * known never replaces one that is.
 */
private fun headingOnTheWay(
    from: Double?,
    to: Double?,
    share: Double,
): Double? {
    if (to == null) {
        return from
    }

    if (from == null) {
        return to
    }

    return headingBetween(from, to, share)
}

private fun placeBetween(
    from: CarPlace,
    to: CarPlace,
    share: Double,
): CarPlace =
    CarPlace(
        latitude = between(from.latitude, to.latitude, share),
        longitude = between(from.longitude, to.longitude, share),
        heading = headingOnTheWay(from.heading, to.heading, share),
    )

/**
 * Moves the car smoothly between positions. GPS speaks once a second
 * and the screen draws sixty times a second, so a car drawn only at
 * its fixes would hop.
 *
 * Each new position becomes the aim. The car glides there in a
 * straight line from wherever it is drawn now, and it turns the short
 * way round. It never runs ahead of the newest position, so a car
 * that stops is never drawn past where it stopped. The cost is that
 * the drawn car trails the real one by about a second.
 *
 * While the map follows the car, MapLibre moves the camera the same
 * way by itself, and this class only says how long each move takes.
 * After a drag, this class says where on the still map the arrow is.
 *
 * Times are in milliseconds on any clock that counts evenly. It is
 * plain math with no Android in it.
 */
class CarGlide {
    private var from: CarPlace? = null
    private var to: CarPlace? = null
    private var startedAt = 0L
    private var lasts = 0L
    private var aimedAt: Long? = null
    private val gaps = ArrayDeque<Long>()

    /** The newest aim, or null before the first one. */
    val aim: CarPlace?
        get() = to

    /** Where to draw the car now, or null before the first aim. */
    fun at(now: Long): CarPlace? {
        val start = from ?: return null
        val end = to ?: return null

        if (lasts <= 0L) {
            return placeBetween(start, end, 1.0)
        }

        val share = (now - startedAt).toDouble() / lasts

        return placeBetween(start, end, share.coerceIn(0.0, 1.0))
    }

    /** True while the car is still on its way to the aim. */
    fun moving(now: Long): Boolean {
        if (lasts <= 0L) {
            return false
        }

        return now < startedAt + lasts
    }

    private fun jumpTo(place: CarPlace) {
        from = place
        to = place
        lasts = 0L
    }

    /**
     * Learns how far apart positions come, from the last few gaps.
     */
    private fun learnGap(now: Long) {
        val last = aimedAt

        aimedAt = now

        if (last == null) {
            return
        }

        val gap = now - last

        if (gap !in SHORTEST_GAP..LONGEST_GAP) {
            return
        }

        gaps.addLast(gap)

        if (gaps.size > GAPS_KEPT) {
            gaps.removeFirst()
        }
    }

    /**
     * How long a glide lasts: a little longer than the longest gap
     * of late. The car is then still on its way when the next
     * position arrives, and never stands waiting for it.
     */
    private fun glideTime(): Long {
        val longest = gaps.maxOrNull()?.toDouble() ?: USUAL_GAP

        return (longest * GLIDE_STRETCH).toLong()
    }

    /**
     * Sets a new aim. The car glides there from where it is now. It
     * returns how long the glide lasts, in milliseconds. That is 0
     * when the car goes straight there, and when it is there already.
     */
    fun aim(
        target: CarPlace,
        now: Long,
    ): Long {
        val current = at(now)

        learnGap(now)

        if (current == null) {
            jumpTo(target)
            return 0L
        }

        // With no new heading, the car keeps the one it has.
        val next = target.copy(heading = target.heading ?: current.heading)

        // The car has not moved or turned, so there is nothing to
        // glide through, and nothing to draw again.
        if (current == next) {
            jumpTo(next)
            return 0L
        }

        val meters =
            metersBetween(
                current.latitude,
                current.longitude,
                next.latitude,
                next.longitude,
            )

        if (meters > JUMP_METERS) {
            jumpTo(next)
            return 0L
        }

        from = current
        to = next
        startedAt = now
        lasts = glideTime()

        return lasts
    }

    /** Forgets the car. Nothing is drawn until the next aim. */
    fun clear() {
        from = null
        to = null
        lasts = 0L
        aimedAt = null
        gaps.clear()
    }
}
