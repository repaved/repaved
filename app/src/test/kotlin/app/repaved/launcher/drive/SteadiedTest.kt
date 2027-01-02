package app.repaved.launcher.drive

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A made-up drive north from the start spot, a public city center.
private const val STEP_NORTH = 0.0001

private const val SECOND = 1000L

private class RawSource : CarPositionSource {
    val newest = MutableStateFlow<CarPosition?>(null)

    override val positions: StateFlow<CarPosition?> = newest
}

private fun rawFix(
    second: Int,
    steps: Int,
    heading: Double,
): CarPosition =
    START_POSITION.copy(
        elapsed = second * SECOND,
        latitude = START_POSITION.latitude + STEP_NORTH * steps,
        heading = heading,
        speed = 11.0,
        accuracy = 5.0,
    )

@OptIn(ExperimentalCoroutinesApi::class)
class SteadiedTest {
    @Test
    fun `it has no position until the raw source has one`() =
        runTest {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            val steady = steadied(RawSource(), scope)

            assertNull(steady.positions.value)

            scope.cancel()
        }

    @Test
    fun `it hands out what SteadyCar makes of each raw position`() =
        runTest {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            val raw = RawSource()
            val steady = steadied(raw, scope)
            val byHand = SteadyCar()

            for (second in 0..20) {
                val fix = rawFix(second, steps = second, heading = 0.0)

                raw.newest.value = fix

                assertEquals(byHand.take(fix), steady.positions.value)
            }

            scope.cancel()
        }

    @Test
    fun `one wild heading in the raw drive does not reach the map`() =
        runTest {
            val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            val raw = RawSource()
            val steady = steadied(raw, scope)

            for (second in 0..20) {
                raw.newest.value = rawFix(second, second, heading = 0.0)
            }

            raw.newest.value = rawFix(21, 21, heading = 180.0)

            assertEquals(0.0, steady.positions.value!!.heading!!, 0.0)

            scope.cancel()
        }
}
