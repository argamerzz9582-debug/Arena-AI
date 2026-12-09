package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val UltraDarkScheme = darkColorScheme(
    primary = UltraPalette.Violet,
    onPrimary = UltraPalette.OnAccentDark,
    primaryContainer = UltraPalette.VioletDeep,
    onPrimaryContainer = UltraPalette.TextPrimaryDark,
    secondary = UltraPalette.Cyan,
    onSecondary = UltraPalette.OnAccentDark,
    secondaryContainer = UltraPalette.SurfaceElevatedDark,
    onSecondaryContainer = UltraPalette.TextPrimaryDark,
    tertiary = UltraPalette.Violet,
    onTertiary = UltraPalette.OnAccentDark,
    background = UltraPalette.BackgroundDark,
    onBackground = UltraPalette.TextPrimaryDark,
    surface = UltraPalette.SurfaceDark,
    onSurface = UltraPalette.TextPrimaryDark,
    surfaceVariant = UltraPalette.SurfaceElevatedDark,
    onSurfaceVariant = UltraPalette.TextSecondaryDark,
    surfaceContainer = UltraPalette.BackgroundElevatedDark,
    surfaceContainerHigh = UltraPalette.SurfaceDark,
    surfaceContainerHighest = UltraPalette.SurfaceElevatedDark,
    outline = UltraPalette.OutlineDark,
    outlineVariant = UltraPalette.GlassBorderDark,
    error = UltraPalette.ErrorDark,
    onError = UltraPalette.OnAccentDark,
    scrim = UltraPalette.BackgroundDark,
)

private val UltraLightScheme = lightColorScheme(
    primary = UltraPalette.VioletDeep,
    onPrimary = UltraPalette.OnAccentLight,
    primaryContainer = Color(0xFFEDE7FF),
    onPrimaryContainer = UltraPalette.TextPrimaryLight,
    secondary = UltraPalette.CyanDeep,
    onSecondary = UltraPalette.OnAccentLight,
    secondaryContainer = UltraPalette.SurfaceElevatedLight,
    onSecondaryContainer = UltraPalette.TextPrimaryLight,
    tertiary = UltraPalette.CyanDeep,
    onTertiary = UltraPalette.OnAccentLight,
    background = UltraPalette.BackgroundLight,
    onBackground = UltraPalette.TextPrimaryLight,
    surface = UltraPalette.SurfaceLight,
    onSurface = UltraPalette.TextPrimaryLight,
    surfaceVariant = UltraPalette.SurfaceElevatedLight,
    onSurfaceVariant = UltraPalette.TextSecondaryLight,
    surfaceContainer = UltraPalette.BackgroundElevatedLight,
    surfaceContainerHigh = UltraPalette.SurfaceLight,
    surfaceContainerHighest = UltraPalette.SurfaceElevatedLight,
    outline = UltraPalette.OutlineLight,
    outlineVariant = UltraPalette.GlassBorderLight,
    error = UltraPalette.ErrorLight,
    onError = UltraPalette.OnAccentLight,
    scrim = UltraPalette.TextPrimaryLight,
)

/**
 * Colour tokens for the current appearance. Read inside composables as
 * `UltraTheme.colors`.
 */
val LocalUltraColors = staticCompositionLocalOf { UltraColors.Dark }

object UltraTheme {
    val colors: UltraColors
        @Composable get() = LocalUltraColors.current
}

/**
 * The Arena Ultra theme. Always routes through the Ultra palette; platform
 * dynamic colour is intentionally unused because the AMOLED identity is the
 * product and must not be recoloured by the wallpaper.
 */
@Composable
fun ArenaUltraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalUltraColors provides UltraColors.of(darkTheme)) {
        MaterialTheme(
            colorScheme = if (darkTheme) UltraDarkScheme else UltraLightScheme,
            typography = UltraTypography,
            shapes = UltraShapes,
            content = content,
        )
    }
}

/**
 * Backwards-compatible entry point kept for existing call sites and tests.
 *
 * `dynamicColor` is accepted but ignored: Arena Ultra always uses its own
 * palette so the native chrome and the rendered page stay consistent.
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    ArenaUltraTheme(darkTheme = darkTheme, content = content)
}
