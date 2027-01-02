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
    val focusRing: Color,
    val car: Color,
    val carEdge: Color,
    val carHalo: Color,
    val carOld: Color,
    val carOldHalo: Color,
    val accent: Color,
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
        focusRing = Color(0xFF1C232B),
        car = Color(0xFF0A5CFF),
        carEdge = Color(0xFFFFFFFF),
        carHalo = Color(0x380A5CFF),
        carOld = Color(0xFF7D8894),
        carOldHalo = Color(0x2E7D8894),
        accent = Color(0xFF12397A),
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
        focusRing = Color(0xFFFFFFFF),
        car = Color(0xFF5B9DFF),
        carEdge = Color(0xFFFFFFFF),
        carHalo = Color(0x385B9DFF),
        carOld = Color(0xFF7D8894),
        carOldHalo = Color(0x2E7D8894),
        accent = Color(0xFFC9DCFF),
    )

/** The colors for day or for night. */
fun paletteFor(night: Boolean): Palette {
    if (night) {
        return NightPalette
    }

    return DayPalette
}
