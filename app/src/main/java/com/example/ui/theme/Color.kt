package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Arena Ultra palette.
 *
 * Every colour used by the native UI comes from here — screens and components
 * never hardcode hex values. The dark palette is the product identity: near
 * black AMOLED surfaces, glassy hairlines and two restrained accents (violet
 * and cyan). The light palette exists because the app has a real "light"
 * appearance preference that also has to reach the rendered Arena page.
 */
object UltraPalette {

    // ---- Dark / AMOLED (primary identity) ----
    val BackgroundDark = Color(0xFF080810)
    val BackgroundElevatedDark = Color(0xFF0D0D18)
    val SurfaceDark = Color(0xFF12121D)
    val SurfaceElevatedDark = Color(0xFF191927)
    val GlassOverlayDark = Color(0x0EFFFFFF) // rgba(255,255,255,0.055)
    val GlassOverlayStrongDark = Color(0x1AFFFFFF)
    val GlassBorderDark = Color(0x1AFFFFFF) // rgba(255,255,255,0.10)
    val GlassBorderStrongDark = Color(0x33FFFFFF)
    val TextPrimaryDark = Color(0xFFF4F3FA)
    val TextSecondaryDark = Color(0xFFA5A3B5)
    val TextMutedDark = Color(0xFF777587)
    val OutlineDark = Color(0xFF26263A)

    // ---- Light (secondary; same hierarchy, inverted values) ----
    val BackgroundLight = Color(0xFFF5F4FB)
    val BackgroundElevatedLight = Color(0xFFFFFFFF)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceElevatedLight = Color(0xFFFBFAFF)
    val GlassOverlayLight = Color(0xCCFFFFFF)
    val GlassOverlayStrongLight = Color(0xFFF2F0FA)
    val GlassBorderLight = Color(0xFFDDDAEC)
    val GlassBorderStrongLight = Color(0xFFC7C2DE)
    val TextPrimaryLight = Color(0xFF111018)
    val TextSecondaryLight = Color(0xFF4E4B60)
    val TextMutedLight = Color(0xFF73708A)
    val OutlineLight = Color(0xFFE1DEEC)

    // ---- Accents (shared) ----
    val Violet = Color(0xFFA78BFA)
    val VioletDeep = Color(0xFF7C3AED)
    val VioletShadow = Color(0x667C3AED)
    val Cyan = Color(0xFF65D5FF)
    val CyanDeep = Color(0xFF0EA5E9)

    // ---- Semantic (tuned for contrast on AMOLED) ----
    val Success = Color(0xFF4ADE80)
    val Warning = Color(0xFFFBBF24)
    val ErrorDark = Color(0xFFF87171)
    val ErrorLight = Color(0xFFDC2626)
    val OnAccentDark = Color(0xFF0A0713)
    val OnAccentLight = Color(0xFFFFFFFF)
}

/**
 * Role-based colour tokens for one appearance. Retrieve with
 * `UltraTheme.colors` inside a composable; never branch on `darkTheme` in a
 * screen just to pick a colour.
 */
@Immutable
data class UltraColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundElevated: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val glassOverlay: Color,
    val glassOverlayStrong: Color,
    val glassBorder: Color,
    val glassBorderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val outline: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val onAccent: Color,
) {
    companion object {
        val Dark = UltraColors(
            isDark = true,
            background = UltraPalette.BackgroundDark,
            backgroundElevated = UltraPalette.BackgroundElevatedDark,
            surface = UltraPalette.SurfaceDark,
            surfaceElevated = UltraPalette.SurfaceElevatedDark,
            glassOverlay = UltraPalette.GlassOverlayDark,
            glassOverlayStrong = UltraPalette.GlassOverlayStrongDark,
            glassBorder = UltraPalette.GlassBorderDark,
            glassBorderStrong = UltraPalette.GlassBorderStrongDark,
            textPrimary = UltraPalette.TextPrimaryDark,
            textSecondary = UltraPalette.TextSecondaryDark,
            textMuted = UltraPalette.TextMutedDark,
            outline = UltraPalette.OutlineDark,
            accent = UltraPalette.Violet,
            accentDeep = UltraPalette.VioletDeep,
            accentSecondary = UltraPalette.Cyan,
            success = UltraPalette.Success,
            warning = UltraPalette.Warning,
            error = UltraPalette.ErrorDark,
            onAccent = UltraPalette.OnAccentDark,
        )

        val Light = UltraColors(
            isDark = false,
            background = UltraPalette.BackgroundLight,
            backgroundElevated = UltraPalette.BackgroundElevatedLight,
            surface = UltraPalette.SurfaceLight,
            surfaceElevated = UltraPalette.SurfaceElevatedLight,
            glassOverlay = UltraPalette.GlassOverlayLight,
            glassOverlayStrong = UltraPalette.GlassOverlayStrongLight,
            glassBorder = UltraPalette.GlassBorderLight,
            glassBorderStrong = UltraPalette.GlassBorderStrongLight,
            textPrimary = UltraPalette.TextPrimaryLight,
            textSecondary = UltraPalette.TextSecondaryLight,
            textMuted = UltraPalette.TextMutedLight,
            outline = UltraPalette.OutlineLight,
            accent = UltraPalette.VioletDeep,
            accentDeep = UltraPalette.VioletDeep,
            accentSecondary = UltraPalette.CyanDeep,
            success = UltraPalette.Success,
            warning = UltraPalette.Warning,
            error = UltraPalette.ErrorLight,
            onAccent = UltraPalette.OnAccentLight,
        )

        fun of(dark: Boolean): UltraColors = if (dark) Dark else Light
    }
}
