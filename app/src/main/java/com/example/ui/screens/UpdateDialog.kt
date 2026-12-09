package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.GitHubRelease
import com.example.ui.components.AccentRule
import com.example.ui.components.GlassPanel
import com.example.ui.components.UltraPrimaryButton
import com.example.ui.components.UltraSecondaryButton
import com.example.ui.theme.UltraEyebrow
import com.example.ui.theme.UltraRadius
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme

/**
 * Update prompt for the existing GitHub release checker.
 *
 * The app only ever shows this when `ReleaseUpdateChecker` confirmed that the
 * published version is newer than the installed one — the redesign does not
 * invent update availability.
 */
@Composable
fun UpdateAvailableDialog(
    release: GitHubRelease,
    currentVersion: String,
    onDismiss: () -> Unit,
) {
    val colors = UltraTheme.colors
    val uriHandler = LocalUriHandler.current
    val downloadUrl = release.apkUrl ?: release.pageUrl

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            shape = UltraRadius.panelShape,
            contentPadding = PaddingValues(UltraSpacing.xl),
        ) {
            AccentRule()

            Text(
                text = "UPDATE AVAILABLE",
                style = UltraEyebrow,
                color = colors.accentSecondary,
            )
            Spacer(modifier = Modifier.height(UltraSpacing.xs))
            Text(
                text = "Arena Ultra v${release.version}",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(UltraSpacing.xs))
            Text(
                text = "Installed: v$currentVersion",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )

            if (release.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(UltraSpacing.md))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp)
                        .background(colors.glassOverlay, UltraRadius.controlShape)
                        .verticalScroll(rememberScrollState())
                        .padding(UltraSpacing.md)
                ) {
                    Text(
                        text = release.notes.take(600),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(UltraSpacing.lg))

            UltraPrimaryButton(
                text = if (release.apkUrl != null) "Download update" else "Open release page",
                onClick = {
                    if (downloadUrl.isNotBlank()) uriHandler.openUri(downloadUrl)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(UltraSpacing.sm))
            UltraSecondaryButton(
                text = "Later",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
