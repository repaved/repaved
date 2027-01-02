package app.repaved.launcher.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.repaved.launcher.R
import app.repaved.launcher.look.FocusAtOpen
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type
import app.repaved.launcher.look.focusRingInside
import app.repaved.launcher.look.keysInUse
import org.maplibre.android.maps.MapView

// One press of an arrow key moves the map by this share of the
// screen. Holding the key repeats it.
private const val LOOK_STEP = 0.22f

// One press of a plus or minus key is one zoom level.
private const val ZOOM_STEP = 1.0

/**
 * The four things on the map screen that the arrow keys can reach.
 * Each has a handle here, so that every arrow leads somewhere that
 * was chosen and focus never wanders or gets lost.
 */
class MapFocus {
    val map = FocusRequester()
    val zoomIn = FocusRequester()
    val zoomOut = FocusRequester()
    val recenter = FocusRequester()
}

/**
 * Says where the arrow that points at the cards leads. The cards are
 * across the screen from the driver.
 */
internal fun FocusProperties.towardCards(
    driverOnRight: Boolean,
    to: FocusRequester,
) {
    if (driverOnRight) {
        left = to
        return
    }

    right = to
}

/** Says where the arrow that points at the driver's side leads. */
internal fun FocusProperties.towardBar(
    driverOnRight: Boolean,
    to: FocusRequester,
) {
    if (driverOnRight) {
        right = to
        return
    }

    left = to
}

/**
 * MapLibre's own view takes the arrow keys and moves the map with
 * them, so no key would ever reach a button. This switches that off.
 * The launcher's own focus stop for the map, below, does the moving.
 *
 * Call it once the map is ready. MapLibre switches the keys on when
 * it builds the map, which is after the view is made.
 */
internal fun leaveKeysToTheLauncher(mapView: MapView) {
    mapView.isFocusable = false
    mapView.isFocusableInTouchMode = false
}

private fun isEnter(key: Key): Boolean {
    if (key == Key.Enter) {
        return true
    }

    if (key == Key.NumPadEnter) {
        return true
    }

    return key == Key.DirectionCenter
}

/**
 * Zooms on a plus or minus key. It returns false for any other key.
 */
private fun zoomWith(
    key: Key,
    follow: MapFollow,
): Boolean {
    val levels =
        when (key) {
            Key.Plus, Key.Equals, Key.NumPadAdd, Key.ZoomIn -> ZOOM_STEP
            Key.Minus, Key.NumPadSubtract, Key.ZoomOut -> -ZOOM_STEP
            else -> return false
        }

    follow.zoomBy(levels)

    return true
}

/**
 * Moves the map on an arrow key, the same way a drag does. It
 * returns false for any other key.
 */
private fun lookWith(
    key: Key,
    follow: MapFollow,
): Boolean {
    when (key) {
        Key.DirectionUp -> follow.lookBy(across = 0f, down = -LOOK_STEP)
        Key.DirectionDown -> follow.lookBy(across = 0f, down = LOOK_STEP)
        Key.DirectionLeft -> follow.lookBy(across = -LOOK_STEP, down = 0f)
        Key.DirectionRight -> follow.lookBy(across = LOOK_STEP, down = 0f)
        else -> return false
    }

    return true
}

/** The one line that says what the keys do, under the car. */
@Composable
private fun MapKeysHint(
    moving: Boolean,
    driverOnRight: Boolean,
    palette: Palette,
) {
    val words =
        if (moving) {
            stringResource(R.string.map_keys_moving)
        } else {
            stringResource(R.string.map_keys_start)
        }

    // The same room as the camera keeps, so the line is centered
    // under the car.
    val room =
        if (driverOnRight) {
            Modifier.absolutePadding(
                left = Sizes.mapCardSide,
                right = Sizes.mapBarSide,
            )
        } else {
            Modifier.absolutePadding(
                left = Sizes.mapBarSide,
                right = Sizes.mapCardSide,
            )
        }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier =
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .then(room)
                .padding(bottom = Sizes.mapHintFromBottom),
    ) {
        BasicText(
            text = words,
            style = Type.mapHint.copy(color = palette.ink),
            modifier =
                Modifier
                    .height(Sizes.mapHintHeight)
                    .background(
                        color = palette.surface,
                        shape = RoundedCornerShape(Sizes.mapHintHeight / 2),
                    ).padding(horizontal = Sizes.mapHintPadding)
                    .wrapContentHeight(),
        )
    }
}

/**
 * The map as one stop for the arrow keys, so a driver with a knob
 * and no touch can do everything a finger can.
 *
 * When the keys reach the map, it shows our ring at the edge of the
 * screen and one line that says what to press. Enter starts moving
 * the map. The arrows then move it, which stops the following the
 * way a drag does. Enter or Back ends it, and the arrows go back to
 * moving between the controls. Plus and minus zoom at any time.
 *
 * Moving is a mode with a way in and a way out on purpose. If the
 * arrows moved the map whenever it had the focus, they could never
 * leave it to reach a button.
 *
 * Nothing here shows for a driver who only touches the screen.
 *
 * `reachable` is false while a card is up that keeps the keys to
 * itself. The keys then cannot reach the map.
 */
@Composable
internal fun MapKeysStop(
    follow: MapFollow,
    focus: MapFocus,
    driverOnRight: Boolean,
    palette: Palette,
    reachable: Boolean,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }

    val name = stringResource(R.string.map_name)
    val dragged = !follow.following
    val keys = keysInUse()

    // The ring and the hint are for keys only.
    val ringed =
        focused &&
            keys

    // A touch ends the moving with keys, as Back does.
    LaunchedEffect(keys) {
        if (!keys) {
            moving = false
        }
    }

    fun onKey(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) {
            return false
        }

        if (isEnter(event.key)) {
            // A held key repeats. Only the first press counts, or the
            // mode would flip back and forth.
            if (event.nativeKeyEvent.repeatCount == 0) {
                moving = !moving
            }

            return true
        }

        if (zoomWith(event.key, follow)) {
            return true
        }

        if (!moving) {
            return false
        }

        return lookWith(event.key, follow)
    }

    // The screen opens with the map focused, unless a card is up
    // that keeps the keys to itself.
    if (reachable) {
        FocusAtOpen(focus.map, focused)
    }

    // After a drag, Back goes back to following the car.
    BackHandler(enabled = dragged) {
        focus.map.requestFocus()
        follow.recenter()
    }

    // While the arrows move the map, Back ends that first.
    BackHandler(enabled = moving) {
        moving = false
    }

    Box(
        modifier
            .fillMaxSize()
            .focusRingInside(ringed, palette.focusRing)
            .focusRequester(focus.map)
            .focusProperties {
                canFocus = reachable

                up = FocusRequester.Cancel
                down = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel

                // Zoom and Recenter exist only after a drag.
                if (dragged) {
                    down = focus.zoomIn
                    towardCards(driverOnRight, focus.zoomIn)
                    towardBar(driverOnRight, focus.recenter)
                }
            }.onFocusChanged { state ->
                focused = state.isFocused

                if (!state.isFocused) {
                    moving = false
                }
            }.onKeyEvent { event -> onKey(event) }
            .semantics { contentDescription = name }
            .focusable(),
    )

    if (ringed) {
        MapKeysHint(moving, driverOnRight, palette)
    }
}
