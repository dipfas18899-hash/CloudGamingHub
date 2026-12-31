package com.cloudgaminghub.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Usb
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.model.ControllerTransport
import com.cloudgaminghub.app.core.data.model.LibraryCategory
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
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
    controllerState: ActiveControllerState,
    network: NetworkDiagnostics,
    liveFps: Int? = null,
    showFullName: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val clock = rememberFormattedClock()
    val pingMs = network.bestPingMs
    val pingText = pingMs?.let { "$it ms" } ?: "-- ms"
    val fpsText = liveFps?.let { "$it FPS" } ?: if (network.isConnected) "60 FPS" else "--"

    val pingColor = when {
        pingMs == null -> CghTokens.TextSecondary
        pingMs < 40 -> CghTokens.HealthyGreen
        pingMs < 80 -> CghTokens.WarningAmber
        else -> CghTokens.CriticalRed
    }

    val transportIcon = when (controllerState.transport) {
        ControllerTransport.BLUETOOTH, ControllerTransport.WIRELESS_2_4GHZ -> Icons.Rounded.Bluetooth
        ControllerTransport.USB -> Icons.Rounded.Usb
        else -> Icons.Rounded.SportsEsports
    }

    Row(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(CghTokens.PillRadius),
                fillColor = CghTokens.GlassFillMedium,
                topHighlightAlpha = 0.16f,
            )
            .gamepadFocusable(
                shape = RoundedCornerShape(CghTokens.PillRadius),
                focusedScale = 1.03f,
                borderWidth = 2.dp,
                onActivate = onClick,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Real live transport + controller name
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = transportIcon,
                contentDescription = controllerState.transport.label,
                tint = when (controllerState.transport) {
                    ControllerTransport.BLUETOOTH, ControllerTransport.WIRELESS_2_4GHZ -> CghTokens.CyanStart
                    ControllerTransport.USB -> CghTokens.HealthyGreen
                    else -> CghTokens.TextMuted
                },
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (showFullName) controllerState.transportDetail else controllerState.transportBadge,
                color = if (controllerState.isConnected) CghTokens.TextPrimary else CghTokens.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        // Battery % when present
        if (controllerState.batteryPercent != null) {
            StatusDot()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(
                    imageVector = Icons.Rounded.BatteryFull,
                    contentDescription = "Battery",
                    tint = if (controllerState.batteryPercent < 20) CghTokens.CriticalRed else CghTokens.HealthyGreen,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "${controllerState.batteryPercent}%",
                    color = CghTokens.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        StatusDot()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = "Network",
                tint = if (network.isConnected) CghTokens.TextPrimary else CghTokens.CriticalRed,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = network.wifiStandardLabel,
                color = CghTokens.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        StatusDot()
        Text(text = pingText, color = pingColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        if (!showFullName) {
            StatusDot()
            Text(text = fpsText, color = CghTokens.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        StatusDot()
        Text(text = clock, color = CghTokens.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusDot() {
    Text("•", color = CghTokens.TextMuted, fontSize = 9.sp)
}

@Composable
fun HubTopBar(
    subtitle: String? = null,
    activeCategory: LibraryCategory? = null,
    onCategorySelected: ((LibraryCategory) -> Unit)? = null,
    searchPlaceholder: String? = null,
    onSearchClick: (() -> Unit)? = null,
    searchFocusRequester: FocusRequester? = null,
    controllerState: ActiveControllerState,
    network: NetworkDiagnostics,
    liveFps: Int? = null,
    showFullName: Boolean = false,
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
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(
                        text = "CLOUD GAMING HUB",
                        color = CghTokens.TextPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            color = CghTokens.TextMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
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
                        .width(250.dp)
                        .then(if (searchFocusRequester != null) Modifier.focusRequester(searchFocusRequester) else Modifier)
                        .liquidGlass(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            fillColor = CghTokens.GlassFillSubtle,
                        )
                        .gamepadFocusable(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            focusedScale = 1.02f,
                            borderWidth = 2.dp,
                            onActivate = onSearchClick,
                        )
                        .clickable(onClick = onSearchClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    FaceButtonGlyph("Y", CghTokens.TextSecondary, filled = false, size = 16.dp, fontSize = 8.5.sp)
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = CghTokens.TextMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = searchPlaceholder,
                        color = CghTokens.TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }

            TelemetryStatusPill(
                controllerState = controllerState,
                network = network,
                liveFps = liveFps,
                showFullName = showFullName,
                onClick = onTelemetryClick,
            )
        }

        if (subtitle != null && activeCategory != null && onCategorySelected != null) {
            Spacer(Modifier.padding(top = 11.dp))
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
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        BumperGlyph("LB")
        LibraryCategory.entries.forEachIndexed { index, cat ->
            val selected = cat == activeCategory
            val pillShape = RoundedCornerShape(CghTokens.PillRadius)
            Row(
                modifier = Modifier
                    .clip(pillShape)
                    .gamepadFocusable(
                        shape = pillShape,
                        focusedScale = 1.04f,
                        borderWidth = 2.dp,
                        onActivate = { onCategorySelected(cat) },
                    )
                    .background(
                        when {
                            selected && compact -> Color(0x40FFFFFF)
                            selected -> CghTokens.CoralStart.copy(alpha = 0.22f)
                            compact -> Color.Transparent
                            else -> CghTokens.GlassFillSubtle
                        },
                    )
                    .border(
                        width = if (selected && !compact) 1.dp else 0.dp,
                        color = if (selected && !compact) CghTokens.CoralStart.copy(alpha = 0.85f) else Color.Transparent,
                        shape = pillShape,
                    )
                    .clickable { onCategorySelected(cat) }
                    .padding(
                        horizontal = if (compact) 8.dp else 13.dp,
                        vertical = if (compact) 3.dp else 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selected && !compact) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = CghTokens.CoralSoft,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = cat.label,
                    color = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                    fontSize = if (compact) 10.sp else 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
            if (compact && index != LibraryCategory.entries.lastIndex) {
                Text("•", color = CghTokens.TextMuted, fontSize = 8.sp)
            }
        }
        BumperGlyph("RB")
    }
}
