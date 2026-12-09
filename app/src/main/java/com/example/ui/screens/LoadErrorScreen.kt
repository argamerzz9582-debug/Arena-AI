package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AuroraBackdrop
import com.example.ui.components.GlassPanel
import com.example.ui.components.UltraPrimaryButton
import com.example.ui.theme.UltraEyebrow
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme

/**
 * Shown when the *main frame* of a page fails to load while the device is still
 * online (a server error, a DNS hiccup, a blocked request). It never replaces the
 * WebView for sub-resource failures: only `isForMainFrame` errors get here.
 */
@Composable
fun LoadErrorScreen(
    onRetryClick: () -> Unit,
    failedUrl: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = UltraTheme.colors

    Box(modifier = modifier.fillMaxSize()) {
        AuroraBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = UltraSpacing.xxl, vertical = UltraSpacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                contentPadding = PaddingValues(UltraSpacing.xxl),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(colors.warning.copy(alpha = 0.12f), CircleShape)
                        .border(1.dp, colors.warning.copy(alpha = 0.32f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(modifier = Modifier.height(UltraSpacing.lg))

                Text(
                    text = "PAGE ERROR",
                    style = UltraEyebrow,
                    color = colors.warning,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.xs))
                Text(
                    text = "This page didn't load",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.sm))
                Text(
                    text = "The connection is fine, but Arena didn't answer this request. " +
                        "Reloading usually fixes it — your session and drafts stay in place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )

                if (!failedUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(UltraSpacing.md))
                    Text(
                        text = failedUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(UltraSpacing.xl))

                UltraPrimaryButton(
                    text = "Reload page",
                    onClick = onRetryClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
