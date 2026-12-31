package com.cloudgaminghub.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.AppUpdateState
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenWebLogin: (CloudProvider) -> Unit,
    onOpenOAuthFallback: (CloudProvider) -> Unit,
    onSyncCatalog: () -> Unit,
    onSaveApiKeys: (String, String, String) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestAudioCapture: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sgdbKey by remember(state.prefs.steamGridDbApiKey) { mutableStateOf(state.prefs.steamGridDbApiKey) }
    var igdbClientId by remember(state.prefs.igdbClientId) { mutableStateOf(state.prefs.igdbClientId) }
    var igdbToken by remember(state.prefs.igdbAccessToken) { mutableStateOf(state.prefs.igdbAccessToken) }

    val lastSyncLabel = if (state.prefs.lastCatalogSyncMs > 0L) {
        SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(state.prefs.lastCatalogSyncMs))
    } else {
        "Seeded locally"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0x22FF6342), CghTokens.ObsidianDeep),
                    radius = 1350f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 18.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HubTopBar(
                subtitle = "SETTINGS • ACCOUNTS, CATALOG & UPDATES",
                controllerState = state.controllerState,
                network = state.network,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // LEFT COLUMN: Linked Cloud Accounts + GitHub Auto-Updater
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Linked Cloud Accounts (One-time persistent logins)
                    SettingsCard(
                        icon = Icons.Rounded.CloudDone,
                        title = "LINKED CLOUD ACCOUNTS (INDIA SERVICES)",
                        subtitle = "Persistent WebView cookies + Chrome Custom Tab OAuth fallback for Google Sign-In",
                    ) {
                        state.linkedAccounts.forEach { acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x450E1118))
                                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (acc.isConnected) CghTokens.HealthyGreen else CghTokens.WarningAmber),
                                        )
                                        Text(
                                            text = acc.provider.displayName,
                                            color = CghTokens.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = if (acc.isConnected) "Connected • ${acc.detail}" else acc.detail,
                                        color = CghTokens.TextSecondary,
                                        fontSize = 10.5.sp,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallGlassAction("SIGN IN", CghTokens.CoralStart) { onOpenWebLogin(acc.provider) }
                                    SmallGlassAction("OAUTH", CghTokens.CyanStart) { onOpenOAuthFallback(acc.provider) }
                                }
                            }
                        }
                    }

                    // GitHub In-App Auto-Updater
                    SettingsCard(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "CHECK FOR UPDATES (GITHUB RELEASES)",
                        subtitle = "Repo: ${state.repoDisplay} • Installed: v${state.currentVersion}",
                    ) {
                        val statusText = when (val u = state.updateState) {
                            is AppUpdateState.Checking -> "Checking GitHub Releases..."
                            is AppUpdateState.UpToDate -> "You are up to date (v${u.currentVersion})."
                            is AppUpdateState.Available -> "New release available: v${u.release.versionName}"
                            is AppUpdateState.Error -> u.message
                            else -> "Checks automatically on startup and compares semantic version tags."
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = statusText,
                                color = when (state.updateState) {
                                    is AppUpdateState.UpToDate -> CghTokens.HealthyGreen
                                    is AppUpdateState.Error -> CghTokens.WarningAmber
                                    is AppUpdateState.Available -> CghTokens.CoralSoft
                                    else -> CghTokens.TextSecondary
                                },
                                fontSize = 11.5.sp,
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .background(CghTokens.BrandGradient)
                                    .clickable(enabled = state.updateState !is AppUpdateState.Checking, onClick = onCheckUpdates)
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (state.updateState is AppUpdateState.Checking) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
                                }
                                Text("CHECK NOW", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                // RIGHT COLUMN: Artwork & Catalog Sync + Haptics & OS Permissions
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SettingsCard(
                        icon = Icons.Rounded.CloudSync,
                        title = "ARTWORK & CATALOG SYNC",
                        subtitle = "Last sync: $lastSyncLabel • Refreshes automatically every 6h via WorkManager",
                    ) {
                        GlassInputField("SteamGridDB API Key (optional)", sgdbKey) { sgdbKey = it }
                        GlassInputField("IGDB Client ID (optional fallback)", igdbClientId) { igdbClientId = it }
                        GlassInputField("IGDB Access Token (optional fallback)", igdbToken) { igdbToken = it }

                        state.syncStatusMessage?.let { msg ->
                            Text(text = msg, color = CghTokens.HealthyGreen, fontSize = 11.sp)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallGlassAction("SAVE KEYS", CghTokens.CyanStart) {
                                onSaveApiKeys(sgdbKey, igdbClientId, igdbToken)
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .background(CghTokens.BrandGradient)
                                    .clickable(enabled = !state.isSyncing, onClick = onSyncCatalog)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(12.dp))
                                }
                                Text(
                                    text = if (state.isSyncing) "SYNCING..." else "SYNC CATALOG NOW",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }

                    SettingsCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = "HAPTICS, AUDIO & PERMISSIONS",
                        subtitle = "Grant system hooks for real telemetry, bass-to-rumble, and OEM Guide-key fallback",
                    ) {
                        PermissionRow(Icons.Rounded.GraphicEq, "Audio-to-Haptics Capture", "MediaProjection Sub-120Hz bass rumble", "ENABLE", onRequestAudioCapture)
                        PermissionRow(Icons.Rounded.WifiFind, "Wi-Fi SSID & Frequency", "Required by Android for 6 GHz / Wi-Fi 6E read", "GRANT", onRequestLocationPermission)
                        PermissionRow(
                            Icons.Rounded.DoNotDisturb,
                            "Do Not Disturb Control",
                            if (state.hasDndPermission) "Granted • Auto-silences in Quick Overlay" else "Needed for Quick Overlay DND toggle",
                            if (state.hasDndPermission) "OK" else "OPEN",
                            onOpenDndSettings,
                        )
                        PermissionRow(
                            Icons.Rounded.AccessibilityNew,
                            "Guide Button Fallback Service",
                            "Optional Accessibility hook if tablet OEM blocks KEYCODE_BUTTON_MODE",
                            "CONFIGURE",
                            onOpenAccessibilitySettings,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(CghTokens.PanelRadius), fillColor = CghTokens.GlassFillDark)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(19.dp))
            Column {
                Text(text = title, color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
                Text(text = subtitle, color = CghTokens.TextMuted, fontSize = 10.5.sp)
            }
        }
        content()
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x400E1118))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = CghTokens.CyanStart, modifier = Modifier.size(17.dp))
            Column {
                Text(text = title, color = CghTokens.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(text = subtitle, color = CghTokens.TextMuted, fontSize = 10.sp)
            }
        }
        SmallGlassAction(actionLabel, CghTokens.CyanStart, onClick)
    }
}

@Composable
private fun SmallGlassAction(label: String, accent: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = accent,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier
            .clip(RoundedCornerShape(CghTokens.PillRadius))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(CghTokens.PillRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    )
}

@Composable
private fun GlassInputField(placeholder: String, value: String, onValueChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x550A0D14))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, color = CghTokens.TextMuted, fontSize = 11.5.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = CghTokens.TextPrimary, fontSize = 11.5.sp),
            cursorBrush = SolidColor(CghTokens.CoralStart),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
