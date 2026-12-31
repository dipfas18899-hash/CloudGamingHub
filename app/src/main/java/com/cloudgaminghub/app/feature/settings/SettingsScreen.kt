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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.AppUpdateState
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.GuideButtonMode
import com.cloudgaminghub.app.core.ui.components.HubTopBar
import com.cloudgaminghub.app.core.ui.focus.GamepadDropdownButton
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    primaryFocusRequester: FocusRequester,
    onOpenWebLogin: (CloudProvider) -> Unit,
    onSignOut: (CloudProvider) -> Unit,
    onSetGlobalGuideMode: (GuideButtonMode) -> Unit,
    onSetProviderGuideMode: (CloudProvider, GuideButtonMode) -> Unit,
    onSyncCatalog: () -> Unit,
    onSaveApiKeys: (String, String, String) -> Unit,
    onGrantAllWirelessPermissions: () -> Unit,
    onRequestAudioCapture: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sgdbKey by remember(state.prefs.steamGridDbApiKey) { mutableStateOf(state.prefs.steamGridDbApiKey) }
    var igdbClientId by remember(state.prefs.igdbClientId) { mutableStateOf(state.prefs.igdbClientId) }
    var igdbToken by remember(state.prefs.igdbAccessToken) { mutableStateOf(state.prefs.igdbAccessToken) }

    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primaryFocusRequester.requestFocus() }
    }

    val lastSyncLabel = if (state.prefs.lastCatalogSyncMs > 0L) {
        SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(state.prefs.lastCatalogSyncMs))
    } else {
        "Bundled real catalog"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(colors = listOf(Color(0x22FF6342), CghTokens.ObsidianDeep), radius = 1350f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CghTokens.ScreenHorizontalPadding)
                .padding(top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HubTopBar(
                subtitle = "SETTINGS • ACCOUNTS, WIRELESS & UPDATES",
                controllerState = state.controllerState,
                network = state.network,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // LEFT COLUMN: Linked Cloud Accounts + GitHub Auto-Updater
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsCard(
                        icon = Icons.Rounded.CloudDone,
                        title = "LINKED CLOUD ACCOUNTS (UNIFIED WEBVIEW LOGIN)",
                        subtitle = "Persistent cookies + live session detection (no separate OAuth tabs)",
                    ) {
                        state.linkedAccounts.forEachIndexed { idx, acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x450E1118))
                                    .border(
                                        1.dp,
                                        if (acc.isConnected) CghTokens.HealthyGreen.copy(alpha = 0.35f) else Color(0x1FFFFFFF),
                                        RoundedCornerShape(14.dp),
                                    )
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            Modifier.size(8.dp).clip(CircleShape)
                                                .background(if (acc.isConnected) CghTokens.HealthyGreen else CghTokens.WarningAmber),
                                        )
                                        Text(acc.provider.displayName, color = CghTokens.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        if (acc.isConnected) {
                                            Text(
                                                text = "CONNECTED",
                                                color = CghTokens.HealthyGreen,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(CghTokens.HealthyGreen.copy(alpha = 0.16f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(acc.detail, color = CghTokens.TextSecondary, fontSize = 10.sp)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (acc.isConnected) {
                                        SmallGlassAction(
                                            label = "OPEN",
                                            accent = CghTokens.CyanStart,
                                            modifier = if (idx == 0) Modifier.focusRequester(primaryFocusRequester) else Modifier,
                                        ) { onOpenWebLogin(acc.provider) }
                                        SmallGlassAction("SIGN OUT", CghTokens.CoralStart) { onSignOut(acc.provider) }
                                    } else {
                                        SmallGlassAction(
                                            label = "SIGN IN",
                                            accent = CghTokens.CoralStart,
                                            modifier = if (idx == 0) Modifier.focusRequester(primaryFocusRequester) else Modifier,
                                        ) { onOpenWebLogin(acc.provider) }
                                    }
                                }
                            }
                        }
                    }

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
                            else -> "Checks automatically on startup."
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = statusText,
                                color = when (state.updateState) {
                                    is AppUpdateState.UpToDate -> CghTokens.HealthyGreen
                                    is AppUpdateState.Error -> CghTokens.WarningAmber
                                    is AppUpdateState.Available -> CghTokens.CoralSoft
                                    else -> CghTokens.TextSecondary
                                },
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onCheckUpdates)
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

                // RIGHT COLUMN: Guide Button Mode + Catalog Sync + Wireless Permissions
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsCard(
                        icon = Icons.Rounded.SportsEsports,
                        title = "GUIDE / HOME BUTTON MODE",
                        subtitle = "Xbox Menu/Start button is always left untouched for in-game pause menus",
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Global Default", color = CghTokens.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(state.prefs.guideButtonModeGlobal.subtitle, color = CghTokens.TextMuted, fontSize = 9.5.sp)
                            }
                            GamepadDropdownButton(
                                selectedLabel = if (state.prefs.guideButtonModeGlobal == GuideButtonMode.PLATFORM_FIRST) "Platform First" else "App First",
                                options = GuideButtonMode.entries.map { it to it.displayName },
                                onSelected = onSetGlobalGuideMode,
                            )
                        }
                        CloudProvider.entries.forEach { provider ->
                            val mode = state.prefs.effectiveGuideMode(provider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(provider.displayName, color = CghTokens.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                GamepadDropdownButton(
                                    selectedLabel = if (mode == GuideButtonMode.PLATFORM_FIRST) "Platform First" else "App First",
                                    options = GuideButtonMode.entries.map { it to it.displayName },
                                    onSelected = { onSetProviderGuideMode(provider, it) },
                                )
                            }
                        }
                    }

                    SettingsCard(
                        icon = Icons.Rounded.CloudSync,
                        title = "ARTWORK & CLOUD CATALOG SYNC",
                        subtitle = "Last sync: $lastSyncLabel • Refreshes every 6h via WorkManager",
                    ) {
                        GlassInputField("SteamGridDB API Key (optional)", sgdbKey) { sgdbKey = it }
                        GlassInputField("IGDB Client ID (optional fallback)", igdbClientId) { igdbClientId = it }
                        GlassInputField("IGDB Access Token (optional fallback)", igdbToken) { igdbToken = it }
                        state.syncStatusMessage?.let { Text(it, color = CghTokens.HealthyGreen, fontSize = 10.5.sp) }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallGlassAction("SAVE KEYS", CghTokens.CyanStart) { onSaveApiKeys(sgdbKey, igdbClientId, igdbToken) }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CghTokens.PillRadius))
                                    .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onSyncCatalog)
                                    .background(CghTokens.BrandGradient)
                                    .clickable(enabled = !state.isSyncing, onClick = onSyncCatalog)
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(12.dp))
                                }
                                Text(if (state.isSyncing) "SYNCING..." else "SYNC CATALOG NOW", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    SettingsCard(
                        icon = Icons.Rounded.Bluetooth,
                        title = "WIRELESS, HAPTICS & PERMISSIONS",
                        subtitle = "Required for accurate Bluetooth vs USB detection, Wi-Fi 6E, and haptics",
                    ) {
                        val wp = state.wirelessPermissions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onGrantAllWirelessPermissions)
                                .background(
                                    if (wp.allGranted) {
                                        Brush.horizontalGradient(listOf(Color(0xFF144B2F), Color(0xFF1A603C)))
                                    } else {
                                        CghTokens.CyanGradient
                                    },
                                )
                                .clickable(onClick = onGrantAllWirelessPermissions)
                                .padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (wp.allGranted) "ALL WIRELESS PERMISSIONS GRANTED" else "GRANT ALL WIRELESS PERMISSIONS",
                                color = if (wp.allGranted) CghTokens.HealthyGreen else CghTokens.ObsidianDeep,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PermissionBadge("BT Connect", wp.bluetoothConnect, Modifier.weight(1f))
                            PermissionBadge("BT Scan", wp.bluetoothScan, Modifier.weight(1f))
                            PermissionBadge("Location", wp.fineLocation, Modifier.weight(1f))
                            PermissionBadge("Nearby Wi-Fi", wp.nearbyWifi, Modifier.weight(1f))
                        }

                        PermissionRow(Icons.Rounded.GraphicEq, "Audio-to-Haptics Capture", "MediaProjection Sub-120Hz bass rumble", "ENABLE", onRequestAudioCapture)
                        PermissionRow(Icons.Rounded.DoNotDisturb, "Do Not Disturb Control", if (state.hasDndPermission) "Granted" else "Needed for Quick Overlay DND", if (state.hasDndPermission) "OK" else "OPEN", onOpenDndSettings)
                        PermissionRow(Icons.Rounded.AccessibilityNew, "Guide Button Accessibility", "Optional OEM fallback", "CONFIGURE", onOpenAccessibilitySettings)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PermissionBadge(label: String, granted: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (granted) CghTokens.HealthyGreen.copy(alpha = 0.14f) else CghTokens.WarningAmber.copy(alpha = 0.14f))
            .border(1.dp, if (granted) CghTokens.HealthyGreen.copy(alpha = 0.5f) else CghTokens.WarningAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = CghTokens.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(if (granted) "GRANTED" else "REQUIRED", color = if (granted) CghTokens.HealthyGreen else CghTokens.WarningAmber, fontSize = 8.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun SettingsCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(CghTokens.PanelRadius), fillColor = CghTokens.GlassFillDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(icon, contentDescription = null, tint = CghTokens.CoralSoft, modifier = Modifier.size(18.dp))
            Column {
                Text(title, color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                Text(subtitle, color = CghTokens.TextMuted, fontSize = 9.8.sp)
            }
        }
        content()
    }
}

@Composable
private fun PermissionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, actionLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x400E1118))
            .padding(horizontal = 11.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(icon, contentDescription = null, tint = CghTokens.CyanStart, modifier = Modifier.size(16.dp))
            Column {
                Text(title, color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = CghTokens.TextMuted, fontSize = 9.5.sp)
            }
        }
        SmallGlassAction(actionLabel, CghTokens.CyanStart, onClick = onClick)
    }
}

@Composable
private fun SmallGlassAction(label: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text = label,
        color = accent,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Black,
        modifier = modifier
            .clip(RoundedCornerShape(CghTokens.PillRadius))
            .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onClick)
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
            .gamepadFocusable(RoundedCornerShape(10.dp), focusedScale = 1.01f, borderWidth = 2.dp)
            .background(Color(0x550A0D14))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        if (value.isEmpty()) Text(placeholder, color = CghTokens.TextMuted, fontSize = 11.sp)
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
