package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.UltraEyebrow
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme
import kotlin.math.roundToInt

/**
 * First-load surface. Shown only until the first page reports `onPageFinished`,
 * so it is a real loading state and not a permanent splash screen.
 *
 * Motion is a single rotating aura arc plus a slow opacity breath on the mark.
 * Both stop with the composable and both honour the system animator scale
 * (Compose reads `MotionDurationScale` from the platform).
 */
@Composable
fun ArenaBootOverlay(
    progress: Float,
    modifier: Modifier = Modifier,
    title: String = "Opening Arena",
    caption: String = "Restoring your session",
) {
    val colors = UltraTheme.colors
    val transition = rememberInfiniteTransition(label = "boot")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bootRotation",
    )
    val breath by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bootBreath",
    )
    val strokeWidth = with(LocalDensity.current) { 2.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        AuroraBackdrop()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = UltraSpacing.xxxl),
        ) {
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotation }
                ) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                colors.accent.copy(alpha = 0.05f),
                                colors.accent,
                                colors.accentSecondary,
                                Color.Transparent,
                            )
                        ),
                        style = Stroke(width = strokeWidth),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(colors.surface.copy(alpha = 0.65f), UltraRadiusPillShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(
                            if (colors.isDark) R.drawable.ic_arena_logo else R.drawable.ic_arena_logo_light
                        ),
                        contentDescription = null,
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer { alpha = breath },
                    )
                }
            }

            Spacer(modifier = Modifier.height(UltraSpacing.xxl))

            Text(
                text = "ARENA ULTRA",
                style = UltraEyebrow,
                color = colors.accentSecondary,
            )
            Spacer(modifier = Modifier.height(UltraSpacing.sm))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(UltraSpacing.xs))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(UltraSpacing.xl))

            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(3.dp)
                    .background(colors.glassBorderStrong, UltraRadiusPillShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(colors.accentDeep, colors.accent, colors.accentSecondary)
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(UltraSpacing.sm))
            Text(
                text = "${(progress.coerceIn(0f, 1f) * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    }
}

private val UltraRadiusPillShape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)
