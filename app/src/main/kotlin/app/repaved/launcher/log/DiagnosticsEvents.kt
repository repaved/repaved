package app.repaved.launcher.log

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.repaved.launcher.R
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.RoundButton
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type
import app.repaved.launcher.look.UnitFormat
import app.repaved.launcher.look.focusRing

// A long error may take two lines. More than that is in the report.
private const val MOST_LINES = 2

/**
 * One line of "What happened": when, what, and a second line if there
 * is more to say. It takes focus, so that arrow keys can walk down
 * the list and the list scrolls along.
 */
@Composable
private fun EventRow(
    event: LogEvent,
    now: Long,
    format: UnitFormat,
    palette: Palette,
) {
    val resources = LocalResources.current

    val words =
        remember(event, format, resources) {
            logWords(event, resources, format)
        }

    val titleInk = if (words.alert) palette.alert else palette.ink

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .ringStaysInView()
                .focusRing(palette.focusRing, Sizes.rowCorner)
                .background(
                    color = palette.surfaceRaised,
                    shape = RoundedCornerShape(Sizes.rowCorner),
                ).focusable()
                .heightIn(min = Sizes.rowMinHeight)
                .padding(
                    horizontal = Sizes.rowPaddingAcross,
                    vertical = Sizes.rowPaddingDown,
                ),
        horizontalArrangement = Arrangement.spacedBy(Sizes.rowPartGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A day in another year comes with its year, and takes the
        // second line.
        BasicText(
            text = format.moment(event.time, now),
            style = Type.smallStrong.copy(color = palette.inkQuiet),
            maxLines = MOST_LINES,
            modifier = Modifier.width(Sizes.rowTimeWidth),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Sizes.rowLineGap),
        ) {
            BasicText(
                text = words.title,
                style = Type.smallStrong.copy(color = titleInk),
                maxLines = MOST_LINES,
                overflow = TextOverflow.Ellipsis,
            )

            words.detail?.let { detail ->
                BasicText(
                    text = detail,
                    style = Type.small.copy(color = palette.inkQuiet),
                    maxLines = MOST_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Back, the title, and the promise that the log stays on the unit. */
@Composable
private fun EventsHeader(
    palette: Palette,
    backFocus: FocusRequester,
    onBack: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(Sizes.focusRingRoom),
        horizontalArrangement = Arrangement.spacedBy(Sizes.rowPartGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundButton(
            icon = R.drawable.ic_back,
            label = stringResource(R.string.diagnostics_back),
            palette = palette,
            onPress = onBack,
            modifier = Modifier.focusRequester(backFocus),
        )

        BasicText(
            text = stringResource(R.string.diagnostics_title),
            style = Type.title.copy(color = palette.ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        BasicText(
            text = stringResource(R.string.diagnostics_stays),
            style = Type.small.copy(color = palette.inkQuiet),
            maxLines = 1,
        )
    }
}

/**
 * The panel with "What happened": the newest events, newest first.
 * The list scrolls by touch and with arrow keys.
 *
 * The panel's padding is smaller than in the drawing by the room a
 * focus ring needs, and each part adds that room back for itself.
 * The list would cut the ring off otherwise.
 */
@Composable
internal fun EventsPanel(
    events: List<LogEvent>,
    format: UnitFormat,
    palette: Palette,
    backFocus: FocusRequester,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()
    val now = remember(events) { System.currentTimeMillis() }
    val newest = events.firstOrNull()

    // A mark or a saved report is something the driver just did, so
    // the list goes back to the top to show it.
    LaunchedEffect(newest) {
        val kind = newest?.kind

        if (kind == LogKind.MARK || kind == LogKind.REPORT_SAVED) {
            list.scrollToItem(0)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .background(
                    color = palette.surface,
                    shape = RoundedCornerShape(Sizes.panelCorner),
                ).padding(Sizes.panelPadding - Sizes.focusRingRoom),
    ) {
        EventsHeader(palette, backFocus, onBack)

        LazyColumn(
            state = list,
            contentPadding = PaddingValues(Sizes.focusRingRoom),
            verticalArrangement = Arrangement.spacedBy(Sizes.rowGap),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
        ) {
            items(events) { event ->
                EventRow(event, now, format, palette)
            }
        }
    }
}
