package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.UltraEyebrow
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme

/**
 * Compact native top bar.
 *
 * It is laid out *above* the WebView rather than over it, so it can never
 * swallow a tap meant for the Arena UI. Height stays at 56 dp (icon buttons are
 * 48 dp targets) and the whole bar can be hidden with the Immersive setting.
 */
@Composable
fun UltraTopBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    progress: Float,
    isLoading: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UltraTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.backgroundElevated)
            .background(
                Brush.verticalGradient(
                    listOf(colors.glassOverlay, colors.glassOverlay.copy(alpha = 0.02f))
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(start = UltraSpacing.md, end = UltraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            // Brand lockup
            Image(
                painter = painterResource(
                    if (colors.isDark) R.drawable.ic_arena_logo else R.drawable.ic_arena_logo_light
                ),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(UltraSpacing.sm))
            Text(
                text = "Arena",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    letterSpacing = (-0.2).sp,
                ),
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.width(UltraSpacing.sm))
            Text(
                text = "ULTRA",
                style = UltraEyebrow,
                color = colors.accent,
                modifier = Modifier
                    .background(colors.accent.copy(alpha = 0.12f), UltraRadiusPill)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )

            Spacer(modifier = Modifier.weight(1f))

            if (canGoBack) {
                UltraIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
            }
            if (canGoForward) {
                UltraIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Forward",
                    onClick = onForward,
                )
            }
            UltraIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = "Reload page",
                onClick = onReload,
            )
            UltraIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Open settings",
                onClick = onOpenSettings,
            )
        }

        // Hairline + load progress double as the bar's bottom edge.
        Box(modifier = Modifier.fillMaxWidth().height(2.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.glassBorder)
            )
            UltraProgressLine(progress = progress, visible = isLoading, height = 2.dp)
        }
    }
}

private val UltraRadiusPill = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)

/**
 * Determinate Aurora progress line (violet → cyan). Animates to the new value
 * instead of restarting, so incremental load progress stays smooth.
 */
@Composable
fun UltraProgressLine(
    progress: Float,
    visible: Boolean,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 2.dp,
) {
    val colors = UltraTheme.colors
    val target = progress.coerceIn(0f, 1f).coerceAtLeast(0.04f)
    val animated by animateFloatAsState(
        targetValue = if (visible) target else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "ultraProgress",
    )
    Box(modifier = modifier.fillMaxWidth().height(height)) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .background(
                    Brush.horizontalGradient(
                        listOf(colors.accentDeep, colors.accent, colors.accentSecondary)
                    )
                )
        )
    }
}
