package app.repaved.launcher.map

/**
 * Keeps time for the camera's way back to the car after Recenter.
 *
 * While the camera is on its way back, the arrow is not at its usual
 * place, so the app draws it on every frame. That has to end. So the
 * way back lasts as long as it was started for, and nothing makes it
 * longer. A position that arrives meanwhile waits for its end. The
 * camera then gets the rest of the car's glide to reach it, so the
 * two arrive together.
 *
 * Before this, each new position pushed the end of the way back on.
 * A glide lasts longer than the wait for the next position, so the
 * app went on drawing every frame until the car stopped.
 *
 * All times are in milliseconds, on the clock that frames come with.
 * It is plain math with no Android in it.
 */
internal class WayBack {
    /** True after Recenter, until the camera has been sent back. */
    var asked = false
        private set

    private var endsAt = 0L

    // When the car's glide to its newest position ends.
    private var carArrivesAt = 0L

    /** Recenter was pressed. The next frame sends the camera back. */
    fun ask() {
        asked = true
    }

    /** The camera starts back now, and takes `lasts` to get there. */
    fun start(
        now: Long,
        lasts: Long,
    ) {
        asked = false
        endsAt = now + lasts
    }

    /** The driver took the map again, or the following stopped. */
    fun stop() {
        asked = false
        endsAt = 0L
    }

    /** The car starts a glide to a new position that takes `lasts`. */
    fun carGlides(
        now: Long,
        lasts: Long,
    ) {
        carArrivesAt = now + lasts
    }

    /** True while the camera is on its way back to the car. */
    fun under(now: Long): Boolean = now < endsAt

    /**
     * True when a new position has to wait before the camera is sent
     * after it, because the camera is still on its way back.
     */
    fun waits(now: Long): Boolean {
        if (asked) {
            return false
        }

        return under(now)
    }

    /**
     * How long the camera may take to reach the newest position: the
     * rest of the car's glide. It is 0 when the car is there already.
     */
    fun left(now: Long): Long = maxOf(0L, carArrivesAt - now)
}
