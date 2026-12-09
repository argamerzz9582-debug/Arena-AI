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
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.AuroraBackdrop
import com.example.ui.components.GlassPanel
import com.example.ui.components.UltraPrimaryButton
import com.example.ui.theme.UltraEyebrow
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme

/**
 * Offline state. Same contract as before (`Retry` re-checks connectivity and
 * reloads), new presentation.
 */
@Composable
fun OfflineScreen(
    onRetryClick: () -> Unit,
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
                        .background(colors.error.copy(alpha = 0.12f), CircleShape)
                        .border(1.dp, colors.error.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.WifiOff,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(modifier = Modifier.height(UltraSpacing.lg))

                Text(
                    text = "NO CONNECTION",
                    style = UltraEyebrow,
                    color = colors.error,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.xs))
                Text(
                    text = "You're offline",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.sm))
                Text(
                    text = "Arena needs an active connection to load chats, models and battles. " +
                        "Check Wi-Fi or mobile data, then try again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )

                Spacer(modifier = Modifier.height(UltraSpacing.xl))

                UltraPrimaryButton(
                    text = "Try again",
                    onClick = onRetryClick,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(UltraSpacing.md))
                Text(
                    text = "Your sign-in session is kept: nothing is cleared while offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}
