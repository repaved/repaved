package app.repaved.launcher.look

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/**
 * A button: something to tap, or to reach with the arrow keys and
 * press with Enter. It shows our focus ring when the keys have
 * reached it, and its pressed color while a finger is on it.
 *
 * The caller gives it its size, and draws what is inside. `name` is
 * what a screen reader says for a button with no words on it. Leave
 * it out when the button shows its own words.
 */
@Composable
fun Press(
    onPress: () -> Unit,
    color: Color,
    pressedColor: Color,
    ringColor: Color,
    corner: Dp,
    modifier: Modifier = Modifier,
    name: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val touches = remember { MutableInteractionSource() }
    val focused by touches.collectIsFocusedAsState()
    val pressed by touches.collectIsPressedAsState()

    val ringed =
        focused &&
            keysInUse()

    val fill = if (pressed) pressedColor else color

    val named =
        if (name == null) {
            Modifier
        } else {
            Modifier.semantics { contentDescription = name }
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .focusRing(ringed, ringColor, corner)
                .background(fill, RoundedCornerShape(corner))
                .clickable(
                    interactionSource = touches,
                    indication = null,
                    role = Role.Button,
                    onClick = onPress,
                ).then(named),
        content = content,
    )
}
