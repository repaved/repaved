package app.repaved.launcher.map

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import app.repaved.launcher.drive.CarPositionSource
import app.repaved.launcher.look.Sizes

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
 * The map from edge to edge, in day or night colors to match the
 * system, with the credit on top. It draws the car wherever the source
 * says it is.
 */
@Composable
fun MapScreen(
    source: CarPositionSource,
    driverOnRight: Boolean,
    modifier: Modifier = Modifier,
) {
    val position by source.positions.collectAsState()
    val night = isSystemInDarkTheme()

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
            modifier = Modifier.fillMaxSize(),
        )

        MapCreditInPlace(
            driverOnRight = driverOnRight,
            modifier = Modifier.align(creditCorner),
        )
    }
}
