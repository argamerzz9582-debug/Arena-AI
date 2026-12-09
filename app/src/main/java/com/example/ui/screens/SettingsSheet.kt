package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.MyFirebaseMessagingService
import com.example.core.AppPreferences
import com.example.ui.components.GlassDivider
import com.example.ui.components.UltraDangerButton
import com.example.ui.components.UltraPrimaryButton
import com.example.ui.components.UltraSecondaryButton
import com.example.ui.components.UltraSectionCard
import com.example.ui.components.UltraSegment
import com.example.ui.components.UltraSegmented
import com.example.ui.components.UltraSwitchRow
import com.example.ui.components.UltraTextAction
import com.example.ui.components.UltraValueRow
import com.example.ui.theme.UltraEyebrow
import com.example.ui.theme.UltraRadius
import com.example.ui.theme.UltraSpacing
import com.example.ui.theme.UltraTheme

/**
 * Settings, reorganised into one hierarchy with the same behaviour.
 *
 * Everything the previous sheet could do is still here:
 * appearance (System/Light/Dark), the notification permission request and mock
 * push sender, hardware acceleration, clear cache & cookies, version + manual
 * update check, author/community links and the active-page readout. The only
 * addition is Immersive mode, which is a real, persisted preference.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaSettingsSheet(
    themePreference: String,
    onThemePreferenceChange: (String) -> Unit,
    isHardwareAccelerated: Boolean,
    onHardwareAcceleratedChange: (Boolean) -> Unit,
    immersiveMode: Boolean,
    onImmersiveModeChange: (Boolean) -> Unit,
    onClearCacheClick: () -> Unit,
    onCheckForUpdates: () -> Unit,
    isCheckingForUpdates: Boolean,
    currentUrl: String,
    onDismiss: () -> Unit,
) {
    val colors = UltraTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Mock push composer (same defaults as before: they exist so the
    // notification channel can be verified without a backend).
    var pushTitle by remember { mutableStateOf("Super Leaderboard!") }
    var pushMessage by remember { mutableStateOf("Discover the new LLM leading the leaderboard.") }
    val pushUrl = "https://arena.ai/"

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        Toast.makeText(
            context,
            if (granted) "Notifications allowed" else "Notification permission denied",
            Toast.LENGTH_SHORT
        ).show()
    }

    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?: BuildConfig.VERSION_NAME
        } catch (e: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.backgroundElevated,
        contentColor = colors.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = UltraRadius.sheetShape,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(colors.glassBorderStrong, RoundedCornerShape(999.dp))
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = UltraSpacing.xl)
                .padding(bottom = UltraSpacing.xxl)
                .navigationBarsPadding(),
        ) {
            // ---------------------------------------------------------- header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "ARENA ULTRA",
                        style = UltraEyebrow,
                        color = colors.accentSecondary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = "v$versionName",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }

            Spacer(modifier = Modifier.height(UltraSpacing.lg))

            // ------------------------------------------------------ appearance
            UltraSectionCard(
                title = "Appearance",
                eyebrow = "Display",
                description = "Applies to the app and to the rendered Arena page.",
            ) {
                UltraSegmented(
                    segments = listOf(
                        UltraSegment(AppPreferences.THEME_SYSTEM, "System"),
                        UltraSegment(AppPreferences.THEME_LIGHT, "Light"),
                        UltraSegment(AppPreferences.THEME_DARK, "Dark"),
                    ),
                    selectedId = themePreference,
                    onSelect = onThemePreferenceChange,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.md))
                GlassDivider()
                Spacer(modifier = Modifier.height(UltraSpacing.md))
                UltraSwitchRow(
                    title = "Immersive mode",
                    subtitle = "Hide the top bar and give the page the full height",
                    checked = immersiveMode,
                    onCheckedChange = onImmersiveModeChange,
                )
            }

            Spacer(modifier = Modifier.height(UltraSpacing.md))

            // --------------------------------------------------- notifications
            UltraSectionCard(
                title = "Notifications",
                eyebrow = "Native",
                description = if (hasNotificationPermission) {
                    "Download progress and completion alerts are shown natively."
                } else {
                    "Allow notifications to see download progress and completion alerts."
                },
            ) {
                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    UltraPrimaryButton(
                        text = "Allow notifications",
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = "Send a local test notification to verify the channel:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(UltraSpacing.sm))
                    UltraField(
                        value = pushTitle,
                        onValueChange = { pushTitle = it },
                        label = "Title",
                    )
                    Spacer(modifier = Modifier.height(UltraSpacing.sm))
                    UltraField(
                        value = pushMessage,
                        onValueChange = { pushMessage = it },
                        label = "Message",
                    )
                    Spacer(modifier = Modifier.height(UltraSpacing.md))
                    UltraSecondaryButton(
                        text = "Send test notification",
                        onClick = {
                            MyFirebaseMessagingService.sendNotification(
                                context,
                                pushTitle,
                                pushMessage,
                                pushUrl
                            )
                            Toast.makeText(context, "Test notification sent", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(UltraSpacing.md))

            // ----------------------------------------------------- performance
            UltraSectionCard(
                title = "Performance",
                eyebrow = "Rendering",
                description = "Tune how the embedded page is drawn on this device.",
            ) {
                UltraSwitchRow(
                    title = "Hardware acceleration",
                    subtitle = "Use the GPU for smooth scrolling and effects",
                    checked = isHardwareAccelerated,
                    onCheckedChange = onHardwareAcceleratedChange,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.md))
                GlassDivider()
                Spacer(modifier = Modifier.height(UltraSpacing.md))
                UltraDangerButton(
                    text = "Clear cache & cookies",
                    onClick = onClearCacheClick,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.sm))
                Text(
                    text = "Signs you out of Arena and removes cached site data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }

            Spacer(modifier = Modifier.height(UltraSpacing.md))

            // -------------------------------------------------------- about
            UltraSectionCard(
                title = "About",
                eyebrow = "Application",
            ) {
                UltraValueRow(label = "Version", value = "v$versionName")
                UltraValueRow(
                    label = "Author",
                    value = "PiBOH",
                    underline = true,
                    onClick = { uriHandler.openUri("https://piboh.github.io/") },
                )

                Spacer(modifier = Modifier.height(UltraSpacing.sm))
                UltraTextAction(
                    text = if (isCheckingForUpdates) "Checking for updates…" else "Check for updates",
                    onClick = onCheckForUpdates,
                    enabled = !isCheckingForUpdates,
                    leadingIcon = Icons.Outlined.Refresh,
                )

                Spacer(modifier = Modifier.height(UltraSpacing.md))
                GlassDivider()
                Spacer(modifier = Modifier.height(UltraSpacing.md))

                Text(
                    text = "About LMSYS Chatbot Arena",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.xs))
                Text(
                    text = "An open LLM evaluation platform built by researchers at UC Berkeley, " +
                        "ranking models through blind human preference.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(UltraSpacing.sm))
                Text(
                    text = "Unofficial client. Not affiliated with LMSYS, UC Berkeley or arena.ai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }

            Spacer(modifier = Modifier.height(UltraSpacing.md))

            // ---------------------------------------------------- community
            UltraSectionCard(
                title = "Community & feedback",
                eyebrow = "GitHub",
                description = "Report bugs, request features or contribute code.",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UltraSpacing.sm),
                ) {
                    UltraPrimaryButton(
                        text = "New issue",
                        onClick = {
                            uriHandler.openUri("https://github.com/PiBOH/Arena-AI/issues/new/choose")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    UltraSecondaryButton(
                        text = "Pull requests",
                        onClick = { uriHandler.openUri("https://github.com/PiBOH/Arena-AI/pulls") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(UltraSpacing.lg))
            GlassDivider()
            Spacer(modifier = Modifier.height(UltraSpacing.md))

            Text(
                text = "Active page",
                style = UltraEyebrow,
                color = colors.textMuted,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = currentUrl.ifBlank { "arena.ai" },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Settings text field styled with the Ultra tokens. */
@Composable
private fun UltraField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    val colors = UltraTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = UltraRadius.controlShape,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.textMuted,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.glassBorder,
            cursorColor = colors.accent,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
        ),
    )
}
