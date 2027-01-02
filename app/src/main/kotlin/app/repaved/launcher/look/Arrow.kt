package app.repaved.launcher.look

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp

// The arrow as drawn, on a square of 24 units: the tip, the right
// tail, the notch and the left tail.
private const val SQUARE = 24f

private const val TIP_X = 12f

private const val TIP_Y = 2.5f

private const val RIGHT_TAIL_X = 20f

private const val TAIL_Y = 21f

private const val NOTCH_Y = 17f

private const val LEFT_TAIL_X = 4f

/**
 * The small arrow that stands for the car and for location, as on
 * Recenter and on the location card. It points up and is one flat
 * color.
 */
@Composable
fun Arrow(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val unit = this.size.width / SQUARE

        val arrow =
            Path().apply {
                moveTo(TIP_X * unit, TIP_Y * unit)
                lineTo(RIGHT_TAIL_X * unit, TAIL_Y * unit)
                lineTo(TIP_X * unit, NOTCH_Y * unit)
                lineTo(LEFT_TAIL_X * unit, TAIL_Y * unit)
                close()
            }

        drawPath(arrow, color)
    }
}
