package app.repaved.launcher.look

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key

/**
 * The way an arrow key points, or null for any other key. A knob in a
 * car sends the same four keys.
 */
fun arrowDirection(key: Key): FocusDirection? =
    when (key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        Key.DirectionLeft -> FocusDirection.Left
        Key.DirectionRight -> FocusDirection.Right
        else -> null
    }
