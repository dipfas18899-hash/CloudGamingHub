package com.cloudgaminghub.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun rememberFormattedClock(): String {
    val formatter = remember { DateTimeFormatter.ofPattern("h:mm a") }
    var clock by remember { mutableStateOf(LocalTime.now().format(formatter)) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = LocalTime.now().format(formatter)
            delay(15_000L)
        }
    }
    return clock
}

@Composable
fun TelemetryStatusPill(
    controllerState: ControllerLiveState,
    network: NetworkDiagnostics,
    liveFps: Int? = null,
    showConnectedName: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val clock = rememberFormattedClock()
    val batteryText = controllerState.batteryPercent?.let { "$it%" }
        ?: if (controllerState.isConnected) "USB" else "--"
    val pingMs = network.bestPingMs
    val pingText = pingMs?.let { "${it} ms" } ?: "-- ms"
    val fpsText = liveFps?.let { "$it FPS" } ?: "${network.linkSpeedMbps?.let { "Ready" } ?: "--"}"

    val pingColor = when {
        pingMs == null -> CghTokens.TextSecondary
        pingMs < 40 -> CghTokens.HealthyGreen
        pingMs < 80 -> CghTokens.WarningAmber
        else -> CghTokens.CriticalRed
    }

    Row(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(CghTokens.PillRadius),
                fillColor = CghTokens.GlassFillMedium,
                topHighlightAlpha = 0.16f,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Controller battery
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = "Controller",
                tint = if (controllerState.isConnected) CghTokens.TextPrimary else CghTokens.TextMuted,
                modifier = Modifier.size(15.dp),
            )
            Icon(
                imageVector = if (controllerState.batteryPercent != null) Icons.Rounded.BatteryFull else Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = when {
                    (controllerState.batteryPercent ?: 100) < 20 -> CghTokens.CriticalRed
                    controllerState.isConnected -> CghTokens.HealthyGreen
                    else -> CghTokens.TextMuted
                },
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = batteryText,
                color = CghTokens.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        StatusDot()

        if (showConnectedName) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = if (controllerState.isConnected) "${controllerState.deviceName} (Connected)" else "No Controller",
                    color = if (controllerState.isConnected) CghTokens.TextPrimary else CghTokens.TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            StatusDot()
        } else {
            // Wi-Fi Standard
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Network",
                    tint = if (network.isConnected) CghTokens.TextPrimary else CghTokens.CriticalRed,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = network.wifiStandardLabel,
                    color = CghTokens.TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            StatusDot()
        }

        Text(
            text = pingText,
            color = pingColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )

        if (!showConnectedName) {
            StatusDot()
            Text(
                text = fpsText,
                color = CghTokens.TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        StatusDot()
        Text(
            text = clock,
            color = CghTokens.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun StatusDot() {
    Text("•", color = CghTokens.TextMuted, fontSize = 10.sp)
}

@Composable
fun HubTopBar(
    subtitle: String? = null,
    activeCategory: LibraryCategory? = null,
    onCategorySelected: ((LibraryCategory) -> Unit)? = null,
    searchPlaceholder: String? = null,
    onSearchClick: (() -> Unit)? = null,
    controllerState: ControllerLiveState,
    network: NetworkDiagnostics,
    liveFps: Int? = null,
    showConnectedName: Boolean = false,
    onTelemetryClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandAppIcon(size = 38.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "CLOUD GAMING HUB",
                        color = CghTokens.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            color = CghTokens.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        )
                    } else if (activeCategory != null && onCategorySelected != null) {
                        Spacer(Modifier.padding(top = 2.dp))
                        CategoryTabsRow(
                            activeCategory = activeCategory,
                            onCategorySelected = onCategorySelected,
                            compact = true,
                        )
                    }
                }
            }

            if (searchPlaceholder != null && onSearchClick != null) {
                Row(
                    modifier = Modifier
                        .width(290.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            fillColor = CghTokens.GlassFillSubtle,
                        )
                        .clickable(onClick = onSearchClick)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FaceButtonGlyph("Y", CghTokens.TextSecondary, filled = false, size = 17.dp, fontSize = 9.sp)
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = CghTokens.TextMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = searchPlaceholder,
                        color = CghTokens.TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }

            TelemetryStatusPill(
                controllerState = controllerState,
                network = network,
                liveFps = liveFps,
                showConnectedName = showConnectedName,
                onClick = onTelemetryClick,
            )
        }

        if (subtitle != null && activeCategory != null && onCategorySelected != null) {
            Spacer(Modifier.padding(top = 12.dp))
            CategoryTabsRow(
                activeCategory = activeCategory,
                onCategorySelected = onCategorySelected,
                compact = false,
            )
        }
    }
}

@Composable
fun CategoryTabsRow(
    activeCategory: LibraryCategory,
    onCategorySelected: (LibraryCategory) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        BumperGlyph("LB")
        LibraryCategory.entries.forEachIndexed { index, cat ->
            val selected = cat == activeCategory
            val pillShape = RoundedCornerShape(CghTokens.PillRadius)
            Row(
                modifier = Modifier
                    .clip(pillShape)
                    .background(
                        when {
                            selected && compact -> Color(0x40FFFFFF)
                            selected -> CghTokens.CoralStart.copy(alpha = 0.20f)
                            compact -> Color.Transparent
                            else -> CghTokens.GlassFillSubtle
                        },
                    )
                    .border(
                        width = if (selected && !compact) 1.dp else 0.dp,
                        color = if (selected && !compact) CghTokens.CoralStart.copy(alpha = 0.8f) else Color.Transparent,
                        shape = pillShape,
                    )
                    .clickable { onCategorySelected(cat) }
                    .padding(
                        horizontal = if (compact) 10.dp else 14.dp,
                        vertical = if (compact) 4.dp else 7.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selected && !compact) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = CghTokens.CoralSoft,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = cat.label,
                    color = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
            if (compact && index != LibraryCategory.entries.lastIndex) {
                Text("•", color = CghTokens.TextMuted, fontSize = 9.sp)
            }
        }
        BumperGlyph("RB")
    }
}
