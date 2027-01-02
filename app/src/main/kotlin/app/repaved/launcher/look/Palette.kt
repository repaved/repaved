package app.repaved.launcher.look

import androidx.compose.ui.graphics.Color

/**
 * The launcher's colors. Every screen takes its colors from here and
 * never holds one of its own. The map's colors are not here. They are
 * in the style files.
 */
data class Palette(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfacePressed: Color,
    val ink: Color,
    val inkQuiet: Color,
    val selected: Color,
    val selectedInk: Color,
    val line: Color,
    // The title of something that went wrong.
    val alert: Color,
    // The ring around the control that has focus.
    val focusRing: Color,
)

val DayPalette =
    Palette(
        background = Color(0xFFEEF0EE),
        surface = Color(0xFFFBFCFD),
        surfaceRaised = Color(0xFFEEF1F5),
        surfacePressed = Color(0xFFDFE4EA),
        ink = Color(0xFF1C232B),
        inkQuiet = Color(0xFF4C5763),
        selected = Color(0xFFD5E3FF),
        selectedInk = Color(0xFF12397A),
        line = Color(0xFFD5DBE2),
        alert = Color(0xFFA3271B),
        focusRing = Color(0xFF1C232B),
    )

val NightPalette =
    Palette(
        background = Color(0xFF1B2027),
        surface = Color(0xFF101317),
        surfaceRaised = Color(0xFF1D232A),
        surfacePressed = Color(0xFF2A323B),
        ink = Color(0xFFEEF1F5),
        inkQuiet = Color(0xFFB9C2CC),
        selected = Color(0xFFC9DCFF),
        selectedInk = Color(0xFF12305F),
        line = Color(0xFF2F3842),
        alert = Color(0xFFFFB4A8),
        focusRing = Color(0xFFFFFFFF),
    )
