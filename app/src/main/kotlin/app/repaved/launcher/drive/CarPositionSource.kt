package app.repaved.launcher.drive

import kotlinx.coroutines.flow.StateFlow

/**
 * Something that knows where the car is: GPS, a replayed drive or a
 * fixed spot. The map reads one of these and does not care which.
 *
 * `positions` holds the newest position. It holds null for as long as
 * the source has none to give. What the driver sees in that time is
 * not decided here.
 */
interface CarPositionSource {
    val positions: StateFlow<CarPosition?>
}
