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

    // The ring around whatever the arrow keys have reached: this
    // wide, and this far from the control.
    val focusRing = 4.dp
    val focusRingGap = 4.dp

    // The car's arrow, its white edge and the soft circle around it.
    val mapCar = 64.dp
    val mapCarEdge = 4.dp
    val mapCarHalo = 112.dp

    // Zoom and Recenter, which show after a drag. The zoom buttons
    // stand this far from the room kept for the cards.
    val mapButton = 69.dp
    val mapButtonGap = 11.dp
    val mapButtonIcon = 29.dp
    val mapButtonIconLine = 2.7.dp
    val mapZoomFromCards = 24.dp
    val mapRecenterPadding = 21.dp
    val mapRecenterCorner = 21.dp
    val mapRecenterIcon = 27.dp
    val mapRecenterGap = 11.dp
    val mapRecenterFromBottom = 32.dp
    val mapButtonText = 23.sp

    // The one line that says how to move the map with keys.
    val mapHintHeight = 40.dp
    val mapHintPadding = 21.dp
    val mapHintFromBottom = 24.dp
    val mapHintText = 20.sp

    // A card, such as the one that asks for location.
    val edge = 13.dp
    val cardWidth = 280.dp
    val cardCorner = 27.dp
    val cardPaddingAcross = 24.dp
    val cardPaddingDown = 22.dp
    val cardGap = 10.dp
    val cardIcon = 42.dp
    val cardTitleText = 25.sp
    val cardBodyText = 20.sp
    val cardBodyLine = 26.sp
    val cardButton = 64.dp
    val cardButtonCorner = 21.dp
    val cardButtonText = 22.sp
}
