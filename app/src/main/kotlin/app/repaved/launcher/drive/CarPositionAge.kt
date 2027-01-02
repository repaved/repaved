package app.repaved.launcher.drive

import kotlinx.coroutines.flow.StateFlow

/**
 * A source that can tell when its newest position has gone old. GPS
 * can: it stops hearing from the sky in a tunnel, and before its
 * first fix it knows only where the car was last time.
 *
 * `old` is true while the newest position may no longer be where the
 * car is. The map then draws the car in gray. A source that does not
 * have this, such as a fixed spot, is taken to be current.
 */
interface CarPositionAge {
    val old: StateFlow<Boolean>
}
