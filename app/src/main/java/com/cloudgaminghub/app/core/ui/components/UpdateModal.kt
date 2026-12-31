package com.cloudgaminghub.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.AppReleaseInfo
import com.cloudgaminghub.app.core.data.model.AppUpdateState
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay

@Composable
fun UpdateModal(
    state: AppUpdateState,
    currentVersion: String,
    onDownload: (AppReleaseInfo) -> Unit,
    onInstallApk: (String) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onDismissLater: (String?) -> Unit,
) {
    val visible = state is AppUpdateState.Available ||
        state is AppUpdateState.Downloading ||
        state is AppUpdateState.ReadyToInstall ||
        state is AppUpdateState.NeedsInstallPermission
    if (!visible) return

    val release = when (state) {
        is AppUpdateState.Available -> state.release
        is AppUpdateState.Downloading -> state.release
        is AppUpdateState.ReadyToInstall -> state.release
        is AppUpdateState.NeedsInstallPermission -> state.release
        else -> return
    }

    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { primaryFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99040508)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(500.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(CghTokens.PanelRadius),
                    fillColor = Color(0xEC161923),
                    tintAccent = CghTokens.CoralStart,
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BrandAppIcon(size = 42.dp)
                Column {
                    Text("UPDATE AVAILABLE • v${release.versionName}", color = CghTokens.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text("Current version: v$currentVersion • GitHub Release", color = CghTokens.TextSecondary, fontSize = 11.5.sp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x550A0C12))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                Text("RELEASE NOTES", color = CghTokens.CoralSoft, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(release.releaseNotes, color = CghTokens.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp))
            }

            if (state is AppUpdateState.Downloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        color = CghTokens.CoralStart,
                        trackColor = Color(0x26FFFFFF),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                    )
                    val mbRead = state.bytesRead / (1024f * 1024f)
                    val mbTotal = (state.totalBytes / (1024f * 1024f)).coerceAtLeast(0.1f)
                    Text("Downloading APK... ${(state.progress * 100).toInt()}% (%.1f / %.1f MB)".format(mbRead, mbTotal), color = CghTokens.TextSecondary, fontSize = 11.sp)
                }
            }

            if (state is AppUpdateState.NeedsInstallPermission) {
                Text("Allow \"Install unknown apps\" for Cloud Gaming Hub on first update, then tap Install.", color = CghTokens.WarningAmber, fontSize = 11.5.sp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = { onDismissLater(release.tagName) })
                        .background(Color(0x26FFFFFF))
                        .clickable { onDismissLater(release.tagName) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FaceButtonGlyph("B", CghTokens.ButtonB, filled = false, size = 16.dp, fontSize = 9.sp)
                    Text("LATER", color = CghTokens.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                when (state) {
                    is AppUpdateState.Available -> {
                        Row(
                            modifier = Modifier
                                .focusRequester(primaryFocus)
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = { onDownload(release) })
                                .background(CghTokens.BrandGradient)
                                .clickable { onDownload(release) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FaceButtonGlyph("A", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                            Text("DOWNLOAD & INSTALL", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    is AppUpdateState.NeedsInstallPermission -> {
                        Row(
                            modifier = Modifier
                                .focusRequester(primaryFocus)
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = onOpenInstallPermission)
                                .background(CghTokens.CyanGradient)
                                .clickable(onClick = onOpenInstallPermission)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("ALLOW INSTALLS", color = CghTokens.ObsidianDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    is AppUpdateState.ReadyToInstall -> {
                        Row(
                            modifier = Modifier
                                .focusRequester(primaryFocus)
                                .clip(RoundedCornerShape(CghTokens.PillRadius))
                                .gamepadFocusable(RoundedCornerShape(CghTokens.PillRadius), onActivate = { onInstallApk(state.apkPath) })
                                .background(CghTokens.BrandGradient)
                                .clickable { onInstallApk(state.apkPath) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FaceButtonGlyph("A", Color.White, filled = true, size = 16.dp, fontSize = 9.sp)
                            Text("INSTALL NOW", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}
