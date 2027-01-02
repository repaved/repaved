package app.repaved.launcher.log

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.arrowDirection
import app.repaved.launcher.look.currentPalette
import app.repaved.launcher.look.rememberUnitFormat

/**
 * Moves focus for an arrow key, and says the key is dealt with even
 * when there was nowhere to go. Left alone, an arrow at the edge of
 * this screen would hand focus to the map underneath, and no arrow
 * would bring it back.
 */
private fun keepFocusInside(
    event: KeyEvent,
    focus: FocusManager,
): Boolean {
    val direction = arrowDirection(event.key) ?: return false

    if (event.type == KeyEventType.KeyDown) {
        focus.moveFocus(direction)
    }

    return true
}

/**
 * Diagnostics, screen 14: what happened on the left, and the tools on
 * the right. With the driver on the right, the two trade sides. The
 * side belongs to the car, so it does not flip for a language that
 * reads right to left.
 *
 * It covers the map and opens with Back focused. Every control can be
 * reached with arrow keys, Enter presses it, and Back leaves. The map
 * keeps running underneath, so going back is instant.
 *
 * The drawing has the left bar beside the list. The bar is not built
 * yet, so the list takes its room for now.
 */
@Composable
fun Diagnostics(
    driverOnRight: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = currentPalette()
    val format = rememberUnitFormat()
    val focus = LocalFocusManager.current
    val backFocus = remember { FocusRequester() }
    val events by AppLog.recent.collectAsState()

    LaunchedEffect(Unit) {
        AppLog.refreshNumbers()
        backFocus.requestFocus()
    }

    Row(
        modifier =
            modifier
                .fillMaxSize()
                .background(palette.background)
                // A touch that misses every control stops here, and
                // does not move the map underneath.
                .pointerInput(Unit) { detectTapGestures { } }
                .onKeyEvent { event -> keepFocusInside(event, focus) }
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(Sizes.screenEdge),
        horizontalArrangement =
            Arrangement.Absolute.spacedBy(Sizes.panelGap),
    ) {
        if (driverOnRight) {
            ToolsPanel(format, palette)
        }

        EventsPanel(
            events = events,
            format = format,
            palette = palette,
            backFocus = backFocus,
            onBack = onBack,
            modifier = Modifier.weight(1f),
        )

        if (!driverOnRight) {
            ToolsPanel(format, palette)
        }
    }
}
