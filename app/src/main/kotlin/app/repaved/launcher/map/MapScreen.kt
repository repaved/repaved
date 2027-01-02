package app.repaved.launcher.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import app.repaved.launcher.drive.CarPositionAge
import app.repaved.launcher.drive.CarPositionSource
import app.repaved.launcher.drive.GpsSource
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.paletteFor

/**
 * The credit sits at the bottom on the driver's side, where the bar
 * will end. The side belongs to the car, not to the language, so it
 * never flips for a language that reads right to left.
 */
@Composable
private fun MapCreditInPlace(
    driverOnRight: Boolean,
    modifier: Modifier = Modifier,
) {
    val inPlace =
        modifier
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(bottom = Sizes.mapCreditFromBottom)

    if (driverOnRight) {
        MapCredit(inPlace.absolutePadding(right = Sizes.mapBarSide))
        return
    }

    MapCredit(inPlace.absolutePadding(left = Sizes.mapBarSide))
}

/**
 * Whether the source's newest position has gone old. A source that
 * cannot tell, such as a fixed spot, is always current.
 */
@Composable
private fun positionIsOld(source: CarPositionSource): Boolean {
    val ages = source as? CarPositionAge ?: return false
    val old by ages.old.collectAsState()

    return old
}

/**
 * Whether the map reads this unit's GPS receiver. A spot typed for a
 * test build does not, and neither does a unit that has no receiver.
 * Then there is nothing to ask the driver for.
 */
private fun readsGps(source: CarPositionSource): Boolean {
    val gps = source as? GpsSource ?: return false

    return gps.hasReceiver
}

/**
 * The map from edge to edge, in day or night colors, following the
 * car. On top of it are the car's arrow, the credit and, after a
 * drag, zoom and Recenter. The location question shows once, at the
 * first start.
 *
 * While the source has no position, the map shows the start spot
 * with no car on it.
 */
@Composable
fun MapScreen(
    source: CarPositionSource,
    driverOnRight: Boolean,
    modifier: Modifier = Modifier,
) {
    val position by source.positions.collectAsState()
    val old = positionIsOld(source)
    val night = mapIsNight()
    val palette = paletteFor(night)

    val follow = remember { MapFollow() }
    val focus = remember { MapFocus() }
    val ask = rememberLocationAsk(needed = readsGps(source))

    val creditCorner =
        if (driverOnRight) {
            AbsoluteAlignment.BottomRight
        } else {
            AbsoluteAlignment.BottomLeft
        }

    Box(modifier.fillMaxSize()) {
        MapCanvas(
            position = position,
            night = night,
            driverOnRight = driverOnRight,
            follow = follow,
            modifier = Modifier.fillMaxSize(),
        )

        MapCar(follow.car, old, palette)

        MapKeysStop(
            follow = follow,
            focus = focus,
            driverOnRight = driverOnRight,
            palette = palette,
            reachable = !ask.asking,
        )

        MapCreditInPlace(
            driverOnRight = driverOnRight,
            modifier = Modifier.align(creditCorner),
        )

        if (!follow.following) {
            MapControls(follow, focus, driverOnRight, palette)
        }

        LocationQuestion(ask, driverOnRight, palette)
    }
}
