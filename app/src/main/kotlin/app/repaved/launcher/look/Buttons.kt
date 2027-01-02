package app.repaved.launcher.look

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

/**
 * A button with words, and an icon before them if it has one. It
 * takes focus, shows the ring, and Enter presses it.
 *
 * `strong` gives it the one loud color of a screen. Use that for the
 * thing the driver came to do, and at most once on a screen.
 */
@Composable
fun LabelButton(
    text: String,
    palette: Palette,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    @DrawableRes icon: Int? = null,
    height: Dp = Sizes.button,
) {
    val color = if (strong) palette.selected else palette.surfacePressed
    val ink = if (strong) palette.selectedInk else palette.ink

    Row(
        modifier =
            modifier
                .height(height)
                .focusRing(palette.focusRing, Sizes.buttonCorner)
                .clip(RoundedCornerShape(Sizes.buttonCorner))
                .background(color)
                .clickable(role = Role.Button, onClick = onPress)
                .padding(horizontal = Sizes.buttonPaddingAcross),
        horizontalArrangement =
            Arrangement.spacedBy(
                Sizes.buttonIconGap,
                Alignment.CenterHorizontally,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ink),
                modifier = Modifier.size(Sizes.buttonIcon),
            )
        }

        BasicText(
            text = text,
            style = Type.button.copy(color = ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A round button with only an icon. `label` says what it does, for
 * someone who has the screen read out.
 */
@Composable
fun RoundButton(
    @DrawableRes icon: Int,
    label: String,
    palette: Palette,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(Sizes.button)
                .focusRing(palette.focusRing, Sizes.button)
                .clip(CircleShape)
                .background(palette.surfacePressed)
                .clickable(role = Role.Button, onClick = onPress)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(palette.ink),
            modifier = Modifier.size(Sizes.buttonIcon),
        )
    }
}
