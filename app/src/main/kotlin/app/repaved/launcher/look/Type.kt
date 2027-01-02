package app.repaved.launcher.look

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import app.repaved.launcher.R

// How tall a line of text is, against the size of its letters.
private val LINE_HEIGHT = 1.2.em

/**
 * One weight of Figtree, cut from the single font file that holds them
 * all.
 */
private fun figtree(weight: FontWeight) =
    Font(
        resId = R.font.figtree,
        weight = weight,
        variationSettings =
            FontVariation.Settings(
                FontVariation.weight(weight.weight),
            ),
    )

/**
 * Figtree is the font of the launcher's own screens. The map's labels
 * use another font, which the map style names.
 */
val Figtree =
    FontFamily(
        figtree(FontWeight.Medium),
        figtree(FontWeight.SemiBold),
        figtree(FontWeight.Bold),
    )

/**
 * The launcher's text styles. A screen picks one and adds a color from
 * the palette.
 */
object Type {
    val mapCredit =
        TextStyle(
            fontFamily = Figtree,
            fontWeight = FontWeight.Medium,
            fontSize = Sizes.mapCreditText,
        )

    // The styles below are for the launcher's own screens. Each line
    // is a fifth taller than its letters, as in the drawings.

    val small =
        TextStyle(
            fontFamily = Figtree,
            fontWeight = FontWeight.Medium,
            fontSize = Sizes.textSmall,
            lineHeight = LINE_HEIGHT,
        )

    val smallStrong = small.copy(fontWeight = FontWeight.SemiBold)

    val smallBold = small.copy(fontWeight = FontWeight.Bold)

    val bodyBold =
        TextStyle(
            fontFamily = Figtree,
            fontWeight = FontWeight.Bold,
            fontSize = Sizes.textBody,
            lineHeight = LINE_HEIGHT,
        )

    val button =
        TextStyle(
            fontFamily = Figtree,
            fontWeight = FontWeight.SemiBold,
            fontSize = Sizes.textButton,
            lineHeight = LINE_HEIGHT,
        )

    val title =
        TextStyle(
            fontFamily = Figtree,
            fontWeight = FontWeight.Bold,
            fontSize = Sizes.textTitle,
            lineHeight = LINE_HEIGHT,
        )
}
