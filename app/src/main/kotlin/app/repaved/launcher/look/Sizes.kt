package app.repaved.launcher.look

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The launcher's sizes. The drawings are 1280x480 at one pixel for each
 * dp, so these are the drawings' own numbers. A screen never holds a
 * raw number. Add a name here instead.
 */
object Sizes {
    // Room at the sides of the map. The bar sits on the driver's side
    // and the cards on the other. The car is drawn between them.
    val mapBarSide = 107.dp
    val mapCardSide = 300.dp

    // The map credit is a map label, so it may be smaller than the
    // smallest text on a screen, which is 20.
    val mapCreditText = 11.sp
    val mapCreditPaddingAcross = 7.dp
    val mapCreditPaddingDown = 3.dp
    val mapCreditCorner = 5.dp
    val mapCreditFromBottom = 4.dp
}
