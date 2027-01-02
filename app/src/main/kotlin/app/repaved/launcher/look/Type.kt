package app.repaved.launcher.look

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.repaved.launcher.R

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
}
