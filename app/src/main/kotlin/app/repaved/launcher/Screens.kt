package app.repaved.launcher

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import app.repaved.launcher.drive.CarPositionSource
import app.repaved.launcher.log.AppLog
import app.repaved.launcher.log.CrashNotice
import app.repaved.launcher.log.Diagnostics
import app.repaved.launcher.log.DiagnosticsDoor
import app.repaved.launcher.log.crashOnPurpose
import app.repaved.launcher.log.logTestStart
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.arrowDirection
import app.repaved.launcher.look.currentPalette
import app.repaved.launcher.look.isNight
import app.repaved.launcher.look.rememberUnitFormat
import app.repaved.launcher.map.MapScreen

/**
 * The button that opens Diagnostics, at the bottom on the driver's
 * side, where the bar's last button will be.
 */
@Composable
private fun BoxScope.DoorInPlace(
    driverOnRight: Boolean,
    doorFocus: FocusRequester,
    onOpen: () -> Unit,
) {
    val corner =
        if (driverOnRight) {
            AbsoluteAlignment.BottomRight
        } else {
            AbsoluteAlignment.BottomLeft
        }

    DiagnosticsDoor(
        palette = currentPalette(),
        driverOnRight = driverOnRight,
        onOpen = onOpen,
        modifier =
            Modifier
                .align(corner)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(Sizes.doorInset),
        buttonModifier = Modifier.focusRequester(doorFocus),
    )
}

/**
 * The note about the last crash, at the top, clear of the room that
 * is kept for the bar. When it is closed, its buttons go away, so
 * focus moves on to the button that opens Diagnostics.
 */
@Composable
private fun BoxScope.CrashNoticeInPlace(
    driverOnRight: Boolean,
    doorFocus: FocusRequester,
    onSee: () -> Unit,
) {
    val crash by AppLog.lastCrash.collectAsState()
    val unseen by AppLog.crashUnseen.collectAsState()
    val toShow = crash

    if (!unseen || toShow == null) {
        return
    }

    val inPlace =
        Modifier
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(top = Sizes.screenEdge)

    val onSide =
        if (driverOnRight) {
            inPlace
                .align(AbsoluteAlignment.TopRight)
                .absolutePadding(right = Sizes.mapBarSide)
        } else {
            inPlace
                .align(AbsoluteAlignment.TopLeft)
                .absolutePadding(left = Sizes.mapBarSide)
        }

    CrashNotice(
        crash = toShow,
        palette = currentPalette(),
        format = rememberUnitFormat(),
        onSee = {
            AppLog.crashNoticeClosed()
            onSee()
        },
        onClose = {
            AppLog.crashNoticeClosed()
            doorFocus.requestFocus()
        },
        modifier = onSide,
    )
}

/**
 * What an arrow key or Back does on the map screen when no control
 * used the key.
 *
 * The map fills the screen and the controls sit on top of it, so no
 * arrow ever points from a control "to the map". And once the map
 * has focus, it uses every arrow itself to move. So the map is a
 * place that focus steps into and out of:
 *
 * - An arrow that has no control to go to hands focus to the map.
 * - Back hands it from the map to the Diagnostics button.
 *
 * The keys a control or the map did use never get here.
 */
private fun keyNobodyUsed(
    event: KeyEvent,
    mapHasFocus: Boolean,
    focus: FocusManager,
    mapFocus: FocusRequester,
    doorFocus: FocusRequester,
): Boolean {
    if (mapHasFocus && event.key != Key.Back) {
        return false
    }

    if (mapHasFocus && event.type == KeyEventType.KeyUp) {
        doorFocus.requestFocus()
    }

    if (mapHasFocus) {
        return true
    }

    val direction = arrowDirection(event.key) ?: return false

    if (event.type != KeyEventType.KeyDown) {
        return true
    }

    if (!focus.moveFocus(direction)) {
        mapFocus.requestFocus()
    }

    return true
}

/**
 * Everything the app shows: the map, and Diagnostics on top of it
 * when it is open.
 *
 * Diagnostics opens from a small button on the map, which has to be
 * pressed twice. Back closes it. The map screen itself stays as it
 * is, so the people who work on the map and on another screen do not
 * edit the same file. The map keeps running under Diagnostics.
 *
 * A test build can start on Diagnostics, or crash on purpose. See
 * `log/LogTestStart.kt`.
 */
@Composable
fun Screens(
    source: CarPositionSource,
    driverOnRight: Boolean,
) {
    val activity = LocalActivity.current
    val start = remember { logTestStart(activity?.intent) }
    val doorFocus = remember { FocusRequester() }
    val mapFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current

    var diagnosticsOpen by rememberSaveable {
        mutableStateOf(start.showDiagnostics)
    }

    var wasOpen by remember { mutableStateOf(false) }
    var mapHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(start) {
        if (start.crash) {
            crashOnPurpose()
        }
    }

    // The log notes day or night, at the start and at each change,
    // so that a report can tell the two apart.
    val night = isNight()

    LaunchedEffect(night) { AppLog.colors(night) }

    // When Diagnostics closes, focus goes back to the button that
    // opened it. It would be lost otherwise.
    LaunchedEffect(diagnosticsOpen) {
        if (!diagnosticsOpen && wasOpen) {
            doorFocus.requestFocus()
        }

        wasOpen = diagnosticsOpen
    }

    BackHandler(enabled = diagnosticsOpen) { diagnosticsOpen = false }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .onKeyEvent { event ->
                    if (diagnosticsOpen) {
                        return@onKeyEvent false
                    }

                    keyNobodyUsed(
                        event = event,
                        mapHasFocus = mapHasFocus,
                        focus = focus,
                        mapFocus = mapFocus,
                        doorFocus = doorFocus,
                    )
                },
    ) {
        MapScreen(
            source = source,
            driverOnRight = driverOnRight,
            modifier =
                Modifier
                    .focusRequester(mapFocus)
                    .onFocusChanged { mapHasFocus = it.hasFocus },
        )

        if (diagnosticsOpen) {
            Diagnostics(
                driverOnRight = driverOnRight,
                onBack = { diagnosticsOpen = false },
            )

            return@Box
        }

        DoorInPlace(
            driverOnRight = driverOnRight,
            doorFocus = doorFocus,
            onOpen = { diagnosticsOpen = true },
        )

        CrashNoticeInPlace(
            driverOnRight = driverOnRight,
            doorFocus = doorFocus,
            onSee = { diagnosticsOpen = true },
        )
    }
}
