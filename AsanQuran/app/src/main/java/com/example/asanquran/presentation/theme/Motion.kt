package com.example.asanquran.presentation.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Immutable

/**
 * Motion tokens — `tokens/motion.css`.
 * `reduceMotion` mirrors the stylesheet's `prefers-reduced-motion` block: every duration
 * collapses to 0 and press-scale becomes 1.
 */
@Immutable
data class AtqMotion(
    val instant: Int = 90,
    val fast: Int = 140,
    val base: Int = 200,
    val slow: Int = 320,
    val sheet: Int = 420,
    val pressScale: Float = 0.985f,
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    val easeOut: Easing = CubicBezierEasing(0f, 0f, 0.2f, 1f),
    val easeIn: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f),
    val gentle: Easing = CubicBezierEasing(0.33f, 0.1f, 0.25f, 1f),
) {
    fun reduced(): AtqMotion = copy(
        instant = 0, fast = 0, base = 0, slow = 0, sheet = 0, pressScale = 1f,
    )
}
