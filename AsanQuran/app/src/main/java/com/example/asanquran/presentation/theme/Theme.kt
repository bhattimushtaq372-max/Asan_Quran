package com.example.asanquran.presentation.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * PRD §13 — the design tokens are the API, bound once here.
 *
 * Material3 is present only as a primitive layer (ripples, text selection, window insets);
 * every visible surface reads [AtqTheme] instead of `MaterialTheme.colorScheme`.
 */
object AtqTheme {
    val colors: AtqColors
        @Composable @ReadOnlyComposable get() = LocalAtqColors.current

    val typography: AtqTypography
        @Composable @ReadOnlyComposable get() = LocalAtqTypography.current

    val spacing: AtqSpacing
        @Composable @ReadOnlyComposable get() = LocalAtqSpacing.current

    val shapes: AtqShapes
        @Composable @ReadOnlyComposable get() = LocalAtqShapes.current

    val motion: AtqMotion
        @Composable @ReadOnlyComposable get() = LocalAtqMotion.current
}

val LocalAtqColors = staticCompositionLocalOf { AtqLightColors }
val LocalAtqTypography = staticCompositionLocalOf { AtqTypography() }
val LocalAtqSpacing = staticCompositionLocalOf { AtqSpacing() }
val LocalAtqShapes = staticCompositionLocalOf { AtqShapes() }
val LocalAtqMotion = staticCompositionLocalOf { AtqMotion() }

@Composable
fun AtqAppTheme(
    night: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (night) AtqNightColors else AtqLightColors

    // Honour the system "remove animations" setting, exactly as the stylesheet honours
    // prefers-reduced-motion.
    val context = LocalContext.current
    val motion = remember(context) {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        if (scale == 0f) AtqMotion().reduced() else AtqMotion()
    }

    // Material3 gets a minimal scheme so its primitives (ripple, selection handles,
    // scrollbar) pick up the right hue instead of default purple.
    val m3 = if (night) {
        darkColorScheme(
            primary = colors.actionPrimary,
            background = colors.surfacePage,
            surface = colors.surfaceCard,
            onSurface = colors.textStrong,
        )
    } else {
        lightColorScheme(
            primary = colors.actionPrimary,
            background = colors.surfacePage,
            surface = colors.surfaceCard,
            onSurface = colors.textStrong,
        )
    }

    CompositionLocalProvider(
        LocalAtqColors provides colors,
        LocalAtqTypography provides AtqTypography(),
        LocalAtqSpacing provides AtqSpacing(),
        LocalAtqShapes provides AtqShapes(),
        LocalAtqMotion provides motion,
        LocalContentColor provides colors.textBody,
    ) {
        MaterialTheme(colorScheme = m3, content = content)
    }
}
