package app.repaved.launcher.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Sizes

// The arrow as drawn, on a square of 96 units: the tip, the right
// tail, the notch and the left tail.
private const val ARROW_SQUARE = 96f

private const val TIP_X = 48f

private const val TIP_Y = 10f

private const val RIGHT_TAIL_X = 82f

private const val TAIL_Y = 82f

private const val NOTCH_Y = 66f

private const val LEFT_TAIL_X = 14f

/**
 * The arrow's outline, pointing up, with the middle of its square on
 * `center`. `side` is the length of the square in pixels.
 */
private fun arrowAround(
    center: Offset,
    side: Float,
): Path {
    val unit = side / ARROW_SQUARE
    val left = center.x - side / 2
    val top = center.y - side / 2

    return Path().apply {
        moveTo(left + TIP_X * unit, top + TIP_Y * unit)
        lineTo(left + RIGHT_TAIL_X * unit, top + TAIL_Y * unit)
        lineTo(left + TIP_X * unit, top + NOTCH_Y * unit)
        lineTo(left + LEFT_TAIL_X * unit, top + TAIL_Y * unit)
        close()
    }
}

private fun DrawScope.drawArrow(
    center: Offset,
    palette: Palette,
    old: Boolean,
) {
    val fill = if (old) palette.carOld else palette.car
    val arrow = arrowAround(center, Sizes.mapCar.toPx())

    drawPath(arrow, fill)

    drawPath(
        path = arrow,
        color = palette.carEdge,
        style =
            Stroke(
                width = Sizes.mapCarEdge.toPx(),
                join = StrokeJoin.Round,
            ),
    )
}

/**
 * The car: an arrow with a soft circle around it, drawn over the
 * map. It is blue while the position is fresh. It turns gray when
 * the position is old, as before the first GPS fix and in a tunnel.
 * Nothing else says that GPS is missing.
 *
 * With no car to draw, it draws nothing.
 */
@Composable
internal fun MapCar(
    car: CarOnScreen?,
    old: Boolean,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    if (car == null) {
        return
    }

    Canvas(modifier.fillMaxSize()) {
        val center = Offset(car.x, car.y)
        val halo = if (old) palette.carOldHalo else palette.carHalo

        drawCircle(
            color = halo,
            radius = Sizes.mapCarHalo.toPx() / 2,
            center = center,
        )

        rotate(degrees = car.turn, pivot = center) {
            drawArrow(center, palette, old)
        }
    }
}
