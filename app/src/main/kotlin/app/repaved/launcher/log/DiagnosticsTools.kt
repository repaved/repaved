package app.repaved.launcher.log

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.repaved.launcher.R
import app.repaved.launcher.look.ColorMode
import app.repaved.launcher.look.LabelButton
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type
import app.repaved.launcher.look.UnitFormat
import app.repaved.launcher.look.focusRing
import app.repaved.launcher.look.rememberColorModeSetting
import java.time.ZoneId

// "Follow system" is the longest of the three words, so it gets the
// most room.
private const val SHORT_WORD_SHARE = 1f

private const val LONG_WORD_SHARE = 1.9f

/** One of the three choices of the color switch. */
@Composable
private fun ColorChoice(
    word: String,
    chosen: Boolean,
    palette: Palette,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (chosen) palette.selected else Color.Transparent
    val ink = if (chosen) palette.selectedInk else palette.ink

    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .ringStaysInView()
                .focusRing(palette.focusRing, Sizes.buttonCorner)
                .clip(RoundedCornerShape(Sizes.buttonCorner))
                .background(color)
                .selectable(
                    selected = chosen,
                    role = Role.RadioButton,
                    onClick = onChoose,
                ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = word,
            style = Type.smallStrong.copy(color = ink),
            maxLines = 1,
        )
    }
}

/**
 * Day, Night and Follow system. It is here for testing: it shows both
 * sets of colors without waiting for the sun. The choice is kept.
 */
@Composable
private fun ColorSwitch(palette: Palette) {
    val setting = rememberColorModeSetting()
    val name = stringResource(R.string.diagnostics_colors)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(Sizes.button)
                .background(
                    color = palette.surfaceRaised,
                    shape = RoundedCornerShape(Sizes.buttonCorner),
                ).selectableGroup()
                .semantics { contentDescription = name },
    ) {
        ColorChoice(
            word = stringResource(R.string.colors_day),
            chosen = setting.mode == ColorMode.DAY,
            palette = palette,
            onChoose = { setting.choose(ColorMode.DAY) },
            modifier = Modifier.weight(SHORT_WORD_SHARE),
        )

        ColorChoice(
            word = stringResource(R.string.colors_night),
            chosen = setting.mode == ColorMode.NIGHT,
            palette = palette,
            onChoose = { setting.choose(ColorMode.NIGHT) },
            modifier = Modifier.weight(SHORT_WORD_SHARE),
        )

        ColorChoice(
            word = stringResource(R.string.colors_follow_system),
            chosen = setting.mode == ColorMode.FOLLOW_SYSTEM,
            palette = palette,
            onChoose = { setting.choose(ColorMode.FOLLOW_SYSTEM) },
            modifier = Modifier.weight(LONG_WORD_SHARE),
        )
    }
}

@Composable
private fun NumberLine(
    name: String,
    value: String,
    palette: Palette,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            text = name,
            style = Type.small.copy(color = palette.ink),
            maxLines = 1,
        )

        BasicText(
            text = value,
            style = Type.smallBold.copy(color = palette.ink),
            maxLines = 1,
        )
    }
}

/**
 * The numbers of this run. A line shows only once there is something
 * to measure: no dropped frames before the map has moved, and no
 * touch time before a finger has moved it.
 *
 * The card takes focus so that arrow keys can reach it when the panel
 * has to scroll.
 */
@Composable
private fun NumbersCard(
    format: UnitFormat,
    palette: Palette,
) {
    val map by AppLog.mapNumbers.collectAsState()
    val held by AppLog.memoryHeld.collectAsState()
    val crash by AppLog.lastCrash.collectAsState()
    val name = stringResource(R.string.diagnostics_numbers)
    val now = remember(crash) { System.currentTimeMillis() }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .ringStaysInView()
                .focusRing(palette.focusRing, Sizes.cardCorner)
                .background(
                    color = palette.surfaceRaised,
                    shape = RoundedCornerShape(Sizes.cardCorner),
                ).focusable()
                .semantics { contentDescription = name }
                .padding(Sizes.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Sizes.cardLineGap),
    ) {
        if (map.frames > 0) {
            val share = map.dropped.toDouble() / (map.frames + map.dropped)

            NumberLine(
                name = stringResource(R.string.diagnostics_dropped_frames),
                value = format.percent(share),
                palette = palette,
            )
        }

        map.touchMiddle?.let { millis ->
            NumberLine(
                name = stringResource(R.string.diagnostics_touch),
                value = format.duration(millis.toLong()),
                palette = palette,
            )
        }

        held?.let { bytes ->
            NumberLine(
                name = stringResource(R.string.diagnostics_memory),
                value = format.megabytes(bytes),
                palette = palette,
            )
        }

        NumberLine(
            name = stringResource(R.string.diagnostics_last_crash),
            value =
                crash?.let { format.moment(it.time, now) }
                    ?: stringResource(R.string.diagnostics_no_crash),
            palette = palette,
        )
    }
}

/**
 * What a report holds, in plain words, with Save and Cancel. It takes
 * the place of the tools until the driver picks one. A report can
 * show where the car was, so nobody saves one without being told.
 */
@Composable
private fun BeforeSaving(
    palette: Palette,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val saveFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { saveFocus.requestFocus() }

    Column(
        modifier = modifier.padding(Sizes.focusRingRoom),
        verticalArrangement = Arrangement.spacedBy(Sizes.panelGap),
    ) {
        BasicText(
            text = stringResource(R.string.report_holds_title),
            style = Type.bodyBold.copy(color = palette.ink),
        )

        BasicText(
            text = stringResource(R.string.report_holds_body),
            style = Type.small.copy(color = palette.inkQuiet),
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(Sizes.panelGap),
        ) {
            LabelButton(
                text = stringResource(R.string.report_save),
                palette = palette,
                onPress = onSave,
                strong = true,
                height = Sizes.bigButton,
                modifier =
                    Modifier
                        .weight(1f)
                        .focusRequester(saveFocus),
            )

            LabelButton(
                text = stringResource(R.string.report_cancel),
                palette = palette,
                onPress = onCancel,
                height = Sizes.bigButton,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * The switch and the numbers. This part scrolls when the screen is
 * too short for all of it, so the two big buttons below always stay
 * in view.
 *
 * The row for "Record this drive" from the drawing goes first in
 * this column, above the color switch, once the recorder exists.
 */
@Composable
private fun ToolsThatScroll(
    format: UnitFormat,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(Sizes.focusRingRoom),
        verticalArrangement = Arrangement.spacedBy(Sizes.panelGap),
    ) {
        ColorSwitch(palette)
        NumbersCard(format, palette)
    }
}

/**
 * The panel beside the list: the color switch, the numbers, Mark a
 * problem now and Save report.
 *
 * Save report first says what a report holds. Then it opens Android's
 * own screen for saving a file, which can reach a USB stick. On a
 * unit that has no such screen, the report goes to the Download
 * folder. Either way the list on the left says where it went.
 */
@Composable
internal fun ToolsPanel(
    format: UnitFormat,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val saveFocus = remember { FocusRequester() }

    var asking by rememberSaveable { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }

    val picker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(REPORT_FILE_TYPE),
        ) { file ->
            if (file != null) {
                saveReportTo(context, file)
            }
        }

    val save = {
        val now = System.currentTimeMillis()
        val name = reportFileName(now, ZoneId.systemDefault())

        try {
            picker.launch(name)
        } catch (noSaveScreen: ActivityNotFoundException) {
            saveReportInDownloads(context, name)
        }

        asking = false
    }

    // When the question goes away, its button goes with it, and focus
    // would be lost. It returns to the button that asked.
    LaunchedEffect(asking) {
        if (!asking && asked) {
            saveFocus.requestFocus()
        }

        asked = asking
    }

    val panel =
        modifier
            .width(Sizes.toolsPanelWidth)
            .fillMaxHeight()
            .background(
                color = palette.surface,
                shape = RoundedCornerShape(Sizes.panelCorner),
            ).padding(Sizes.panelPadding - Sizes.focusRingRoom)

    if (asking) {
        BeforeSaving(
            palette = palette,
            onSave = save,
            onCancel = { asking = false },
            modifier = panel,
        )

        return
    }

    Column(modifier = panel) {
        ToolsThatScroll(format, palette, Modifier.weight(1f))

        Spacer(Modifier.height(Sizes.panelGap - Sizes.focusRingRoom))

        Column(
            modifier =
                Modifier.padding(
                    start = Sizes.focusRingRoom,
                    end = Sizes.focusRingRoom,
                    bottom = Sizes.focusRingRoom,
                ),
            verticalArrangement = Arrangement.spacedBy(Sizes.panelGap),
        ) {
            LabelButton(
                text = stringResource(R.string.diagnostics_mark),
                palette = palette,
                onPress = { AppLog.markProblem() },
                strong = true,
                icon = R.drawable.ic_mark,
                height = Sizes.bigButton,
                modifier = Modifier.fillMaxWidth(),
            )

            LabelButton(
                text = stringResource(R.string.diagnostics_save),
                palette = palette,
                onPress = { asking = true },
                icon = R.drawable.ic_save,
                height = Sizes.bigButton,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(saveFocus),
            )
        }
    }
}
