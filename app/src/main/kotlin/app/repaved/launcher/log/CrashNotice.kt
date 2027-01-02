package app.repaved.launcher.log

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import app.repaved.launcher.R
import app.repaved.launcher.look.LabelButton
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type
import app.repaved.launcher.look.UnitFormat

/**
 * The note that the app stopped by itself the last time. It sits on
 * the map, out of the way, from the next start until someone presses
 * one of its two buttons. It never comes back for the same crash.
 *
 * Android 10 tells nobody why an app ended, so without this a crash
 * would look like the app had simply been closed.
 */
@Composable
fun CrashNotice(
    crash: LogEvent,
    palette: Palette,
    format: UnitFormat,
    onSee: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember(crash) { System.currentTimeMillis() }
    val moment = format.moment(crash.time, now)

    Row(
        modifier =
            modifier
                .background(
                    color = palette.surface,
                    shape = RoundedCornerShape(Sizes.panelCorner),
                )
                // A touch on the words stops here, and does not move
                // the map underneath.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(Sizes.noticePadding),
        horizontalArrangement = Arrangement.spacedBy(Sizes.noticeGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(Sizes.noticeTextWidth)) {
            BasicText(
                text = stringResource(R.string.crash_notice_title),
                style = Type.smallStrong.copy(color = palette.ink),
            )

            BasicText(
                text = stringResource(R.string.crash_notice_when, moment),
                style = Type.small.copy(color = palette.inkQuiet),
            )
        }

        LabelButton(
            text = stringResource(R.string.crash_notice_see),
            palette = palette,
            onPress = onSee,
            strong = true,
        )

        LabelButton(
            text = stringResource(R.string.crash_notice_close),
            palette = palette,
            onPress = onClose,
        )
    }
}
