package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Shared geometry tokens. Radii stay in a small, consistent set: the design
 * avoids the "every control is a 28 dp pill" look, but keeps generous corners
 * on panels and fully round shapes only for icon actions.
 */
object UltraRadius {
    val hairline = 4.dp
    val control = 12.dp
    val card = 18.dp
    val panel = 22.dp
    val sheet = 28.dp
    val pill = 999.dp

    val cardShape = RoundedCornerShape(card)
    val controlShape = RoundedCornerShape(control)
    val panelShape = RoundedCornerShape(panel)
    val sheetShape = RoundedCornerShape(topStart = sheet, topEnd = sheet)
    val pillShape = RoundedCornerShape(pill)
}

/** 4 dp rhythm. */
object UltraSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object UltraElevation {
    val glass = 2.dp
    val raised = 6.dp
}

val UltraShapes = Shapes(
    extraSmall = RoundedCornerShape(UltraRadius.hairline),
    small = RoundedCornerShape(UltraRadius.control),
    medium = RoundedCornerShape(UltraRadius.card),
    large = RoundedCornerShape(UltraRadius.panel),
    extraLarge = RoundedCornerShape(UltraRadius.sheet),
)
