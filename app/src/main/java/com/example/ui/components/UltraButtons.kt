package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UltraRadius
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme

/**
 * Primary action: violet → deep violet gradient with dark ink.
 * Pressed feedback is a 3% scale plus a dimmed gradient — no ripple, so the
 * surface never flashes on an AMOLED black background.
 */
@Composable
fun UltraPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val colors = UltraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "primaryScale",
    )

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(UltraRadius.pillShape)
            .background(
                if (pressed && enabled) {
                    Brush.horizontalGradient(listOf(colors.accent, colors.accent.deep()))
                } else {
                    Brush.horizontalGradient(listOf(colors.accentDeep, colors.accent))
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = UltraSpacing.xl, vertical = UltraSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(UltraSpacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onAccent,
            textAlign = TextAlign.Center,
        )
    }
}

/** Secondary action: glass fill with a hairline border. */
@Composable
fun UltraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color? = null,
    leadingIcon: ImageVector? = null,
) {
    val colors = UltraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textMuted
            pressed -> colors.accent
            else -> contentColor ?: colors.textPrimary
        },
        animationSpec = tween(durationMillis = 140),
        label = "secondaryTint",
    )
    val fill by animateColorAsState(
        targetValue = if (pressed && enabled) colors.accent.copy(alpha = 0.14f) else colors.glassOverlay,
        animationSpec = tween(durationMillis = 140),
        label = "secondaryFill",
    )

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fillMaxWidth()
            .clip(UltraRadius.pillShape)
            .background(fill)
            .border(1.dp, colors.glassBorder, UltraRadius.pillShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = UltraSpacing.xl, vertical = UltraSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(UltraSpacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            textAlign = TextAlign.Center,
        )
    }
}

/** Inline text action (used for "Check for updates"). */
@Composable
fun UltraTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val colors = UltraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint = when {
        !enabled -> colors.textMuted
        pressed -> colors.accent
        else -> colors.accent
    }
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(UltraRadius.controlShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = UltraSpacing.sm, vertical = UltraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(UltraSpacing.xs))
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

/**
 * Icon-only action with a guaranteed 48 dp touch target and a glass pressed
 * state. Always needs a `contentDescription` for TalkBack.
 */
@Composable
fun UltraIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = UltraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.9f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "iconScale",
    )
    val background by animateColorAsState(
        targetValue = if (pressed && enabled) colors.glassOverlayStrong else Color.Transparent,
        animationSpec = tween(durationMillis = 130),
        label = "iconBackground",
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) colors.textPrimary else colors.textMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** One option of [UltraSegmented]. */
data class UltraSegment(val id: String, val label: String)

/**
 * Segmented selector. Selection is communicated by fill, border *and* a dot,
 * never by colour alone.
 */
@Composable
fun UltraSegmented(
    segments: List<UltraSegment>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UltraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(UltraRadius.controlShape)
            .background(colors.glassOverlay)
            .border(1.dp, colors.glassBorder, UltraRadius.controlShape)
            .padding(UltraSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(UltraSpacing.xs),
    ) {
        segments.forEach { segment ->
            val selected = segment.id == selectedId
            val fill by animateColorAsState(
                targetValue = if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent,
                animationSpec = tween(durationMillis = 160),
                label = "segmentFill",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                animationSpec = tween(durationMillis = 160),
                label = "segmentText",
            )
            val shape = UltraRadius.controlShape
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(shape)
                    .background(fill)
                    .then(
                        if (selected) Modifier.border(1.dp, colors.accent.copy(alpha = 0.55f), shape)
                        else Modifier
                    )
                    .clickable(role = Role.RadioButton, onClick = { onSelect(segment.id) })
                    .padding(horizontal = UltraSpacing.sm, vertical = UltraSpacing.sm),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.accentSecondary else colors.textMuted.copy(alpha = 0.5f))
                )
                Spacer(modifier = Modifier.width(UltraSpacing.sm))
                Text(
                    text = segment.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                )
            }
        }
    }
}

/** Small destructive text button, still a full 48 dp target. */
@Composable
fun UltraDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UltraTheme.colors
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fillMaxWidth()
            .clip(UltraRadius.controlShape)
            .background(colors.error.copy(alpha = 0.10f))
            .border(1.dp, colors.error.copy(alpha = 0.35f), UltraRadius.controlShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = UltraSpacing.lg, vertical = UltraSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = colors.error)
    }
}

/** Internal helper: darken a colour for the pressed gradient end. */
private fun Color.deep(): Color =
    Color(
        red = red * 0.72f,
        green = green * 0.72f,
        blue = blue * 0.72f,
        alpha = alpha,
    )
