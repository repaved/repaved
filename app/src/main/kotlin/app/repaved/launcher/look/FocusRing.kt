package app.repaved.launcher.look

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp

private const val BOTH_SIDES = 2

/**
 * Draws the ring while the control has focus, and nothing otherwise.
 * The ring sits outside the control, so it never covers what is in
 * it.
 */
private class FocusRingNode(
    var color: Color,
    var corner: Dp,
) : Modifier.Node(),
    FocusEventModifierNode,
    DrawModifierNode {
    private var focused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (focused == focusState.isFocused) {
            return
        }

        focused = focusState.isFocused
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()

        if (!focused) {
            return
        }

        val width = Sizes.focusRingWidth.toPx()

        // The line is drawn along its middle, so the middle is the gap
        // and half the line away from the control.
        val out = Sizes.focusRingGap.toPx() + width / BOTH_SIDES

        drawRoundRect(
            color = color,
            topLeft = Offset(-out, -out),
            size =
                Size(
                    size.width + out * BOTH_SIDES,
                    size.height + out * BOTH_SIDES,
                ),
            cornerRadius = CornerRadius(corner.toPx() + out),
            style = Stroke(width),
        )
    }
}

private data class FocusRingElement(
    val color: Color,
    val corner: Dp,
) : ModifierNodeElement<FocusRingNode>() {
    override fun create() = FocusRingNode(color, corner)

    override fun update(node: FocusRingNode) {
        node.color = color
        node.corner = corner
        node.invalidateDraw()
    }
}

/**
 * The launcher's own focus ring, for someone who drives the screen
 * with a knob or arrow keys: a clear line around the control that has
 * focus, a little way outside it. `corner` is the control's own corner.
 * The ring's color comes from the palette.
 *
 * Put it before the modifier that takes focus, such as `clickable`,
 * and before anything that clips:
 *
 *     Modifier.focusRing(palette.focusRing, corner).clickable { }
 *
 * The ring needs `Sizes.focusRingRoom` of free space around the
 * control. A list or anything else that scrolls cuts off what sticks
 * out, so give it that much padding inside.
 */
fun Modifier.focusRing(
    color: Color,
    corner: Dp,
): Modifier = this then FocusRingElement(color, corner)
