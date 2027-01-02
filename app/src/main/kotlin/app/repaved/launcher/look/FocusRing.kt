package app.repaved.launcher.look

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp

/**
 * True while the driver is using keys or a knob, and false from the
 * next touch on. The focus ring shows only while this is true. A
 * driver who touches the screen never sees a ring, even though the
 * focus still rests somewhere.
 */
@Composable
fun keysInUse(): Boolean =
    LocalInputModeManager.current.inputMode == InputMode.Keyboard

/**
 * Our own focus ring: a solid line around the control that the arrow
 * keys have reached, with a gap between the two. Compose's stock tint
 * is too faint to see in a car.
 *
 * `corner` is the control's own corner. The ring's corner is larger
 * by the gap, so the two stay parallel. The ring is drawn outside
 * the control and takes no room in the layout.
 */
fun Modifier.focusRing(
    show: Boolean,
    color: Color,
    corner: Dp,
): Modifier =
    drawWithContent {
        drawContent()

        if (!show) {
            return@drawWithContent
        }

        val line = Sizes.focusRing.toPx()
        val grow = Sizes.focusRingGap.toPx() + line / 2
        val radius = corner.toPx() + grow

        drawRoundRect(
            color = color,
            topLeft = Offset(-grow, -grow),
            size = Size(size.width + grow * 2, size.height + grow * 2),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = line),
        )
    }

/**
 * The same ring for something that fills the screen, such as the
 * map. There is no room outside it, so the ring is drawn just inside
 * its edge.
 */
fun Modifier.focusRingInside(
    show: Boolean,
    color: Color,
): Modifier =
    drawWithContent {
        drawContent()

        if (!show) {
            return@drawWithContent
        }

        val line = Sizes.focusRing.toPx()
        val gap = Sizes.focusRingGap.toPx()
        val shrink = gap + line / 2

        drawRoundRect(
            color = color,
            topLeft = Offset(shrink, shrink),
            size = Size(size.width - shrink * 2, size.height - shrink * 2),
            cornerRadius = CornerRadius(gap, gap),
            style = Stroke(width = line),
        )
    }
