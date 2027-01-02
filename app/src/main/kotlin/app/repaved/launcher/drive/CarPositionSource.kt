package app.repaved.launcher.drive

import kotlinx.coroutines.flow.StateFlow

/**
 * Something that knows where the car is: GPS, a replayed drive or a
 * fixed spot. The map reads one of these and does not care which.
 *
 * There is always a newest position, even before the first fix. A
 * source starts with the best one that it has, such as the last place
 * the car was. The map then has something to draw right away, with no
 * pop-up to say that GPS is not ready.
 */
interface CarPositionSource {
    val positions: StateFlow<CarPosition>
}
