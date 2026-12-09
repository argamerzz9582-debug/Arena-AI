package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UltraRadius
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme
import com.example.ui.theme.UltraPalette

/**
 * "Liquid glass" panel.
 *
 * Real backdrop blur is expensive and unavailable below API 31, so translucency
 * is simulated with three cheap layers: a solid surface, a white sheen gradient
 * and a hairline gradient border. Everything is static, so scrolling a sheet of
 * these costs nothing extra.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = UltraRadius.cardShape,
    contentPadding: PaddingValues = PaddingValues(UltraSpacing.lg),
    accentEdge: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = UltraTheme.colors
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .background(
                Brush.verticalGradient(
                    0f to colors.glassOverlayStrong,
                    0.55f to colors.glassOverlay,
                    1f to Color.Transparent,
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    0f to colors.glassBorderStrong,
                    1f to colors.glassBorder,
                ),
                shape = shape,
            )
            .padding(contentPadding),
    ) {
        if (accentEdge) AccentRule()
        content()
    }
}

/** 2 dp violet → cyan rule used to mark a panel as "active" or brand-facing. */
@Composable
fun AccentRule(modifier: Modifier = Modifier) {
    val colors = UltraTheme.colors
    Box(
        modifier = modifier
            .padding(bottom = UltraSpacing.md)
            .fillMaxWidth()
            .height(2.dp)
            .clip(RoundedCornerShape(UltraRadius.pill))
            .background(
                Brush.horizontalGradient(
                    listOf(colors.accentDeep, colors.accent, colors.accentSecondary)
                )
            )
    )
}

/** Hairline separator that fades at both ends instead of a hard line. */
@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val colors = UltraTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        colors.glassBorderStrong,
                        colors.glassBorderStrong,
                        Color.Transparent,
                    )
                )
            )
    )
}

/**
 * Static aurora backdrop: two large, very low alpha radial glows over the AMOLED
 * base. No animation, no blur, one draw pass — it reads as depth without cost.
 */
@Composable
fun AuroraBackdrop(modifier: Modifier = Modifier) {
    val colors = UltraTheme.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(colors.background)
        val violet = if (colors.isDark) UltraPalette.VioletDeep else UltraPalette.Violet
        val cyan = if (colors.isDark) UltraPalette.Cyan else UltraPalette.CyanDeep
        val violetAlpha = if (colors.isDark) 0.22f else 0.10f
        val cyanAlpha = if (colors.isDark) 0.13f else 0.07f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(violet.copy(alpha = violetAlpha), Color.Transparent),
                center = Offset(size.width * 0.12f, -size.height * 0.04f),
                radius = size.minDimension * 0.95f,
            ),
            radius = size.minDimension * 0.95f,
            center = Offset(size.width * 0.12f, -size.height * 0.04f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cyan.copy(alpha = cyanAlpha), Color.Transparent),
                center = Offset(size.width * 1.02f, size.height * 0.08f),
                radius = size.minDimension * 0.8f,
            ),
            radius = size.minDimension * 0.8f,
            center = Offset(size.width * 1.02f, size.height * 0.08f),
        )
    }
}
