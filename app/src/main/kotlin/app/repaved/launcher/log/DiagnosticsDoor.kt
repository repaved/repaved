package app.repaved.launcher.log

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.repaved.launcher.R
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type
import app.repaved.launcher.look.focusRing
import kotlinx.coroutines.delay

// How long the button waits for the second press.
private const val SECOND_PRESS_MILLIS = 3_000L

@Composable
private fun DoorButton(
    palette: Palette,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(R.string.diagnostics_open)

    Box(
        modifier =
            modifier
                .size(Sizes.button)
                .focusRing(palette.focusRing, Sizes.button)
                .clip(CircleShape)
                .background(palette.surface)
                .clickable(role = Role.Button, onClick = onPress)
                .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_diagnostics),
            contentDescription = null,
            colorFilter = ColorFilter.tint(palette.ink),
            modifier = Modifier.size(Sizes.buttonIcon),
        )
    }
}

@Composable
private fun DoorHint(palette: Palette) {
    BasicText(
        text = stringResource(R.string.diagnostics_open_hint),
        style = Type.small.copy(color = palette.ink),
        modifier =
            Modifier
                .background(
                    color = palette.surface,
                    shape = RoundedCornerShape(Sizes.panelCorner),
                ).padding(
                    horizontal = Sizes.doorHintPaddingAcross,
                    vertical = Sizes.doorHintPaddingDown,
                ),
    )
}

/**
 * The way into Diagnostics until the app has its bar and its About
 * screen: one small button on the map. It takes two presses, by a
 * finger or with Enter, so a stray tap or a bump of the knob does not
 * cover the map. The first press shows the words "Press again to open
 * Diagnostics" for a moment, and a second press in that time opens
 * it.
 *
 * It does not ask for a long hold, because nobody knows yet whether a
 * car's knob can send one.
 *
 * The words show on the side away from the screen's edge.
 */
@Composable
fun DiagnosticsDoor(
    palette: Palette,
    driverOnRight: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
) {
    var pressedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(pressedOnce) {
        if (pressedOnce) {
            delay(SECOND_PRESS_MILLIS)
            pressedOnce = false
        }
    }

    val press = {
        if (pressedOnce) {
            onOpen()
        }

        pressedOnce = !pressedOnce
    }

    Row(
        modifier = modifier,
        horizontalArrangement =
            Arrangement.Absolute.spacedBy(Sizes.doorHintGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pressedOnce && driverOnRight) {
            DoorHint(palette)
        }

        DoorButton(
            palette = palette,
            onPress = press,
            modifier = buttonModifier,
        )

        if (pressedOnce && !driverOnRight) {
            DoorHint(palette)
        }
    }
}
