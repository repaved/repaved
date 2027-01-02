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

    // Text. 20 is the smallest on any screen.
    val textSmall = 20.sp
    val textBody = 22.sp
    val textButton = 24.sp
    val textTitle = 27.sp

    // The focus ring: a line this thick, this far outside the control
    // that has focus. Anything that scrolls must leave this much room
    // around its controls, or it cuts the ring off.
    val focusRingWidth = 4.dp
    val focusRingGap = 4.dp
    val focusRingRoom = focusRingWidth + focusRingGap

    // Buttons. 64 is the smallest. The big ones are for the things a
    // driver reaches for.
    val button = 64.dp
    val bigButton = 75.dp
    val buttonCorner = 21.dp
    val buttonPaddingAcross = 21.dp
    val buttonIcon = 27.dp
    val buttonIconGap = 11.dp

    // A screen that covers the map, such as Diagnostics: panels on the
    // background, with this much room at the edges and between them.
    val screenEdge = 13.dp
    val panelGap = 13.dp
    val panelCorner = 27.dp
    val panelPadding = 19.dp
    val toolsPanelWidth = 427.dp

    // A list of rows inside a panel.
    val rowGap = 9.dp
    val rowMinHeight = 56.dp
    val rowCorner = 16.dp
    val rowPaddingAcross = 19.dp
    val rowPaddingDown = 4.dp
    val rowPartGap = 16.dp
    val rowLineGap = 1.dp

    // The time at the start of a log row. It fits "12:35:12", the
    // widest a clock gets.
    val rowTimeWidth = 86.dp

    // A card of names and values inside a panel.
    val cardCorner = 21.dp
    val cardPadding = 19.dp
    val cardLineGap = 8.dp

    // The small note that can sit on the map, such as the one about
    // the last crash.
    val noticePadding = 13.dp
    val noticeGap = 13.dp
    val noticeTextWidth = 330.dp

    // The button on the map that opens Diagnostics sits where the
    // bar's last button will be: this far from the side and from the
    // bottom. The words that say how to use it show beside it.
    val doorInset = 21.dp
    val doorHintGap = 13.dp
    val doorHintPaddingAcross = 19.dp
    val doorHintPaddingDown = 13.dp
}
