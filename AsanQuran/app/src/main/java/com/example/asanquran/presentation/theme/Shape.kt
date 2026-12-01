package com.example.asanquran.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/** Radius tokens — `tokens/radius.css`. */
@Immutable
data class AtqShapes(
    val none: RoundedCornerShape = RoundedCornerShape(0.dp),
    val xs: RoundedCornerShape = RoundedCornerShape(4.dp),
    val sm: RoundedCornerShape = RoundedCornerShape(6.dp),
    val md: RoundedCornerShape = RoundedCornerShape(10.dp),
    val lg: RoundedCornerShape = RoundedCornerShape(14.dp),
    val xl: RoundedCornerShape = RoundedCornerShape(20.dp),
    val xxl: RoundedCornerShape = RoundedCornerShape(28.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
) {
    /** Semantic aliases the design system names directly. */
    val card: RoundedCornerShape get() = lg
    val control: RoundedCornerShape get() = md
    val sheet: RoundedCornerShape get() = xxl
}
