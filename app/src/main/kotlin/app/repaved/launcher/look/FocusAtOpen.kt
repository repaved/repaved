package app.repaved.launcher.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.delay

// How often to ask, and how long to wait between two tries, in
// milliseconds. Together that is two seconds.
private const val TRIES = 40

private const val WAIT = 50L

/**
 * Puts the focus on one control when a screen or a card opens, so
 * that the first key press is not wasted on finding something to
 * focus.
 *
 * Asking once is not enough. Right after a screen opens, Android has
 * not yet handed the window its focus, and a request made then is
 * lost. So this asks again until `focused` says that the focus has
 * landed, and then stops for good. It also gives up after two
 * seconds, which is what happens on a screen that is only touched.
 */
@Composable
fun FocusAtOpen(
    requester: FocusRequester,
    focused: Boolean,
) {
    val landed by rememberUpdatedState(focused)

    LaunchedEffect(requester) {
        repeat(TRIES) {
            if (landed) {
                return@LaunchedEffect
            }

            requester.requestFocus()
            delay(WAIT)
        }
    }
}
