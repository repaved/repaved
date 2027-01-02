package app.repaved.launcher.drive

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * A source that hands out another source's positions after they
 * have gone through `SteadyCar`.
 */
private class SteadiedSource(
    raw: CarPositionSource,
    scope: CoroutineScope,
) : CarPositionSource {
    private val steady = MutableStateFlow<CarPosition?>(null)

    override val positions: StateFlow<CarPosition?> = steady

    init {
        scope.launch {
            val car = SteadyCar()

            raw.positions.collect { position ->
                steady.value = position?.let { fix -> car.take(fix) }
            }
        }
    }
}

/**
 * Wraps a source of raw positions, such as a replayed drive, so that
 * the map gets them steadied: no jumps, and a car that stands held
 * still. GPS does this by itself. A source of raw fixes needs it, or
 * the map shows every bit of scatter that was recorded.
 *
 * It listens for as long as `scope` lives. It does its math on each
 * position's own `elapsed`, so a drive replayed faster than it was
 * driven comes out the same.
 *
 * One wrapper is for one drive. A second drive needs a new one,
 * because a position that is older than the last one is taken to
 * have arrived late, and is dropped.
 */
fun steadied(
    raw: CarPositionSource,
    scope: CoroutineScope,
): CarPositionSource = SteadiedSource(raw, scope)
