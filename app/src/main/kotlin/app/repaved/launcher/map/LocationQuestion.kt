package app.repaved.launcher.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.repaved.launcher.R
import app.repaved.launcher.look.Arrow
import app.repaved.launcher.look.FocusAtOpen
import app.repaved.launcher.look.Palette
import app.repaved.launcher.look.Press
import app.repaved.launcher.look.Sizes
import app.repaved.launcher.look.Type

// Where the app remembers that it has asked. It asks once.
private const val NOTES = "location"

private const val ASKED = "asked"

// Android 12 and later ignore a request for the precise permission
// alone, so both are asked for. The driver sees one question.
private val PERMISSIONS =
    arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

private fun allowed(context: Context): Boolean {
    val answer =
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)

    return answer == PackageManager.PERMISSION_GRANTED
}

private fun asked(context: Context): Boolean =
    context
        .getSharedPreferences(NOTES, Context.MODE_PRIVATE)
        .getBoolean(ASKED, false)

/** True at the first start only, and only while it is not allowed. */
private fun mustAsk(context: Context): Boolean {
    if (allowed(context)) {
        return false
    }

    return !asked(context)
}

private fun rememberAsked(context: Context) {
    context
        .getSharedPreferences(NOTES, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(ASKED, true)
        .apply()
}

@Composable
private fun CardButton(
    words: String,
    onPress: () -> Unit,
    color: Color,
    pressedColor: Color,
    wordsColor: Color,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    Press(
        onPress = onPress,
        color = color,
        pressedColor = pressedColor,
        ringColor = palette.focusRing,
        corner = Sizes.cardButtonCorner,
        modifier =
            modifier
                .fillMaxWidth()
                .height(Sizes.cardButton),
    ) {
        BasicText(
            text = words,
            style = Type.cardButton.copy(color = wordsColor),
        )
    }
}

@Composable
private fun LocationCard(
    onAllow: () -> Unit,
    onSkip: () -> Unit,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    val allow = remember { FocusRequester() }
    val skip = remember { FocusRequester() }

    var allowFocused by remember { mutableStateOf(false) }

    // The question opens with Allow focused.
    FocusAtOpen(allow, allowFocused)

    Column(
        verticalArrangement = Arrangement.spacedBy(Sizes.cardGap),
        modifier =
            modifier
                .width(Sizes.cardWidth)
                .background(
                    color = palette.surface,
                    shape = RoundedCornerShape(Sizes.cardCorner),
                ).padding(
                    horizontal = Sizes.cardPaddingAcross,
                    vertical = Sizes.cardPaddingDown,
                ),
    ) {
        Arrow(Sizes.cardIcon, palette.accent)

        BasicText(
            text = stringResource(R.string.location_title),
            style = Type.cardTitle.copy(color = palette.ink),
        )

        BasicText(
            text = stringResource(R.string.location_reason),
            style = Type.cardBody.copy(color = palette.inkQuiet),
        )

        Spacer(Modifier.height(Sizes.cardGap))

        CardButton(
            words = stringResource(R.string.location_allow),
            onPress = onAllow,
            color = palette.selected,
            pressedColor = palette.selected,
            wordsColor = palette.selectedInk,
            palette = palette,
            modifier =
                Modifier
                    .focusRequester(allow)
                    .onFocusChanged { state ->
                        allowFocused = state.hasFocus
                    }.focusProperties {
                        up = FocusRequester.Cancel
                        down = skip
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                    },
        )

        CardButton(
            words = stringResource(R.string.location_skip),
            onPress = onSkip,
            color = palette.surfaceRaised,
            pressedColor = palette.surfacePressed,
            wordsColor = palette.ink,
            palette = palette,
            modifier =
                Modifier
                    .focusRequester(skip)
                    .focusProperties {
                        up = allow
                        down = FocusRequester.Cancel
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                    },
        )
    }
}

/**
 * Whether the location question is still on the screen. The map
 * screen keeps one of these, because the map takes the focus only
 * when the question is not there to take it.
 */
class LocationAsk internal constructor(
    start: Boolean,
) {
    var asking by mutableStateOf(start)
        internal set
}

/**
 * `needed` is false when the map does not read GPS at all, as with a
 * spot typed for a test build, or on a unit with no GPS receiver.
 * Then there is nothing to ask for, and no card.
 */
@Composable
internal fun rememberLocationAsk(needed: Boolean): LocationAsk {
    val context = LocalContext.current

    return remember(needed) {
        val start =
            needed &&
                mustAsk(context)

        LocationAsk(start)
    }
}

/**
 * Asks the driver, once, whether the map may use GPS, in the words
 * of the Location card on the first-start drawing. Allow brings up
 * Android's own question, which is the one that counts. "Skip to the
 * map" and Back put the card away.
 *
 * Either way the app never asks again. After that, Android's own
 * settings are the place to change it.
 *
 * The card sits where the cards go, across from the driver, so it
 * never covers the road ahead. The map works behind it. While it is
 * up, the arrow keys stay on its two buttons. When it goes away, the
 * map takes the focus.
 *
 * It shows nothing when location is already allowed, or when it has
 * asked before.
 */
@Composable
internal fun LocationQuestion(
    ask: LocationAsk,
    driverOnRight: Boolean,
    palette: Palette,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Android's own question needs nothing done with its answer
    // here. The GPS source looks at the answer by itself when the
    // app's screen comes back.
    val android =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {}

    if (!ask.asking) {
        return
    }

    fun putAway() {
        rememberAsked(context)
        ask.asking = false
    }

    BackHandler { putAway() }

    val place =
        if (driverOnRight) {
            AbsoluteAlignment.TopLeft
        } else {
            AbsoluteAlignment.TopRight
        }

    Box(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(Sizes.edge),
    ) {
        LocationCard(
            onAllow = {
                putAway()
                android.launch(PERMISSIONS)
            },
            onSkip = { putAway() },
            palette = palette,
            modifier = Modifier.align(place),
        )
    }
}
