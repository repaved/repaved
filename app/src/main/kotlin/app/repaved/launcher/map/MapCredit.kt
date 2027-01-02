package app.repaved.launcher.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.repaved.launcher.R
import app.repaved.launcher.look.DayPalette
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type

/**
 * Who made the map data. The people who give it away ask for this line
 * on every map. It is light in day and in night colors, as drawn.
 */
@Composable
fun MapCredit(modifier: Modifier = Modifier) {
    BasicText(
        text = stringResource(R.string.map_credit),
        style = Type.mapCredit.copy(color = DayPalette.ink),
        modifier =
            modifier
                .background(
                    color = DayPalette.surface,
                    shape = RoundedCornerShape(Sizes.mapCreditCorner),
                ).padding(
                    horizontal = Sizes.mapCreditPaddingAcross,
                    vertical = Sizes.mapCreditPaddingDown,
                ),
    )
}
