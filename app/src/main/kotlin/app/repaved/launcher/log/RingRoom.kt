package app.repaved.launcher.log

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import app.repaved.launcher.look.Sizes
import kotlinx.coroutines.launch

/**
 * Keeps the whole focus ring in view inside something that scrolls.
 *
 * When arrow keys move focus to a control, a list scrolls just far
 * enough to show the control itself. The ring sits outside the
 * control, so its far edge stayed hidden on every row reached by
 * walking down, and on the last row. This asks the list for the
 * control and the ring's room around it.
 *
 * Put it before the modifier that takes focus.
 */
@Composable
internal fun Modifier.ringStaysInView(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val room = with(LocalDensity.current) { Sizes.focusRingRoom.toPx() }

    var size by remember { mutableStateOf(IntSize.Zero) }

    return this
        .onSizeChanged { measured -> size = measured }
        .bringIntoViewRequester(requester)
        .onFocusEvent { state ->
            if (!state.isFocused) {
                return@onFocusEvent
            }

            val withRing =
                Rect(
                    left = -room,
                    top = -room,
                    right = size.width + room,
                    bottom = size.height + room,
                )

            scope.launch { requester.bringIntoView(withRing) }
        }
}
