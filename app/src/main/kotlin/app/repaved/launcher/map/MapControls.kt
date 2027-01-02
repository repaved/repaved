package app.repaved.launcher.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import app.repaved.launcher.R
import app.repaved.launcher.look.Arrow
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Press
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type
import kotlin.math.roundToInt

// One press of a zoom button is one level, which doubles or halves
// the size of everything.
private const val ZOOM_STEP = 1.0

// The middle of the pair of zoom buttons sits this far down the
// screen: 285.5 of 480 in the drawing, where the top button starts
// at 211. Like the car, they keep their share of the height on a
// taller screen. The test reads this number, so that a change here
// has to be a change there.
internal const val ZOOM_MIDDLE_DOWN = 285.5f / 480f

// A plus or minus sign fills this much of its square.
private const val SIGN_INSET = 5f / 24f

/**
 * Where the top of something goes, so that its middle lies `share`
 * of the way down the room it is placed in. All three are in pixels.
 */
internal fun topForMiddle(
    share: Float,
    room: Int,
    size: Int,
): Int = (room * share - size / 2f).roundToInt()

/**
 * Places something hard against the left or the right edge, with its
 * middle `share` of the way down. Compose's own way of placing by a
 * share divides up the spare room, not the whole height, which put
 * the zoom buttons 14 pixels too high.
 */
private fun middleAt(
    share: Float,
    atRight: Boolean,
): Alignment =
    Alignment { size, space, _ ->
        val across = if (atRight) space.width - size.width else 0

        IntOffset(across, topForMiddle(share, space.height, size.height))
    }

/** A plus sign, or a minus sign when `plus` is false. */
@Composable
private fun ZoomSign(
    plus: Boolean,
    color: Color,
) {
    Canvas(Modifier.size(Sizes.mapButtonIcon)) {
        val line = Sizes.mapButtonIconLine.toPx()
        val near = size.width * SIGN_INSET
        val far = size.width - near
        val middle = size.width / 2

        drawLine(
            color = color,
            start = Offset(near, middle),
            end = Offset(far, middle),
            strokeWidth = line,
            cap = StrokeCap.Round,
        )

        if (!plus) {
            return@Canvas
        }

        drawLine(
            color = color,
            start = Offset(middle, near),
            end = Offset(middle, far),
            strokeWidth = line,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ZoomButton(
    plus: Boolean,
    onPress: () -> Unit,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    val name =
        if (plus) {
            stringResource(R.string.map_zoom_in)
        } else {
            stringResource(R.string.map_zoom_out)
        }

    Press(
        name = name,
        onPress = onPress,
        color = palette.surface,
        pressedColor = palette.surfacePressed,
        ringColor = palette.focusRing,
        corner = Sizes.mapButton / 2,
        modifier = modifier.size(Sizes.mapButton),
    ) {
        ZoomSign(plus, palette.ink)
    }
}

@Composable
private fun RecenterButton(
    onPress: () -> Unit,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    Press(
        onPress = onPress,
        color = palette.selected,
        pressedColor = palette.selected,
        ringColor = palette.focusRing,
        corner = Sizes.mapRecenterCorner,
        modifier = modifier.height(Sizes.mapButton),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                Arrangement.spacedBy(Sizes.mapRecenterGap),
            modifier =
                Modifier.padding(horizontal = Sizes.mapRecenterPadding),
        ) {
            Arrow(Sizes.mapRecenterIcon, palette.selectedInk)

            BasicText(
                text = stringResource(R.string.map_recenter),
                style = Type.mapButton.copy(color = palette.selectedInk),
            )
        }
    }
}

/**
 * Zoom and Recenter, which show only after a drag, as drawn on
 * screen 5. The zoom buttons stand beside the room kept for the
 * cards. Recenter sits on the driver's side, at the bottom, just
 * above the map credit.
 *
 * The sides belong to the car, not to the language, so nothing here
 * flips for a language that reads right to left.
 */
@Composable
internal fun MapControls(
    follow: MapFollow,
    focus: MapFocus,
    driverOnRight: Boolean,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    val cardsEdge = Sizes.mapCardSide + Sizes.mapZoomFromCards

    // With the driver on the left, the cards and the zoom buttons
    // are on the right and Recenter is on the left.
    val zoomPlace = middleAt(ZOOM_MIDDLE_DOWN, atRight = !driverOnRight)

    val zoomPadding =
        if (driverOnRight) {
            Modifier.absolutePadding(left = cardsEdge)
        } else {
            Modifier.absolutePadding(right = cardsEdge)
        }

    val recenterPlace =
        if (driverOnRight) {
            AbsoluteAlignment.BottomRight
        } else {
            AbsoluteAlignment.BottomLeft
        }

    val recenterPadding =
        if (driverOnRight) {
            Modifier.absolutePadding(right = Sizes.mapBarSide)
        } else {
            Modifier.absolutePadding(left = Sizes.mapBarSide)
        }

    Box(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Sizes.mapButtonGap),
            modifier = Modifier.align(zoomPlace).then(zoomPadding),
        ) {
            ZoomButton(
                plus = true,
                onPress = { follow.zoomBy(ZOOM_STEP) },
                palette = palette,
                modifier =
                    Modifier
                        .focusRequester(focus.zoomIn)
                        .focusProperties {
                            up = focus.map
                            down = focus.zoomOut
                            towardBar(driverOnRight, focus.recenter)
                            towardCards(driverOnRight, FocusRequester.Cancel)
                        },
            )

            ZoomButton(
                plus = false,
                onPress = { follow.zoomBy(-ZOOM_STEP) },
                palette = palette,
                modifier =
                    Modifier
                        .focusRequester(focus.zoomOut)
                        .focusProperties {
                            up = focus.zoomIn
                            down = focus.recenter
                            towardBar(driverOnRight, focus.recenter)
                            towardCards(driverOnRight, FocusRequester.Cancel)
                        },
            )
        }

        RecenterButton(
            onPress = {
                // Recenter is about to go away. The map takes the
                // focus first, so that it is never lost.
                focus.map.requestFocus()
                follow.recenter()
            },
            palette = palette,
            modifier =
                Modifier
                    .align(recenterPlace)
                    .then(recenterPadding)
                    .padding(bottom = Sizes.mapRecenterFromBottom)
                    .focusRequester(focus.recenter)
                    .focusProperties {
                        up = focus.zoomOut
                        down = FocusRequester.Cancel
                        towardCards(driverOnRight, focus.zoomOut)
                        towardBar(driverOnRight, FocusRequester.Cancel)
                    },
        )
    }
}
