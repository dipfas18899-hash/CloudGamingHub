package com.cloudgaminghub.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudgaminghub.app.core.data.model.HubTab
import com.cloudgaminghub.app.core.ui.focus.gamepadFocusable
import com.cloudgaminghub.app.core.ui.glass.liquidGlass
import com.cloudgaminghub.app.core.ui.theme.CghTokens

@Composable
fun FloatingBottomDock(
    selectedTab: HubTab,
    onSelectTab: (HubTab) -> Unit,
    hintItems: List<HintItem>,
    dockFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .shadow(22.dp, RoundedCornerShape(CghTokens.PillRadius), ambientColor = Color.Black, spotColor = Color.Black)
                .liquidGlass(
                    shape = RoundedCornerShape(CghTokens.PillRadius),
                    fillColor = Color(0xD9161923),
                    topHighlightAlpha = 0.20f,
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HubTab.entries.forEachIndexed { idx, tab ->
                val selected = tab == selectedTab
                val icon: ImageVector = when (tab) {
                    HubTab.HOME -> Icons.Rounded.Home
                    HubTab.LIBRARY -> Icons.Rounded.GridView
                    HubTab.CONTROLLER -> Icons.Rounded.SportsEsports
                    HubTab.TELEMETRY -> Icons.AutoMirrored.Rounded.ShowChart
                    HubTab.SETTINGS -> Icons.Rounded.Settings
                }
                Row(
                    modifier = Modifier
                        .then(if (idx == 0 && dockFocusRequester != null) Modifier.focusRequester(dockFocusRequester) else Modifier)
                        .clip(RoundedCornerShape(CghTokens.PillRadius))
                        .gamepadFocusable(
                            shape = RoundedCornerShape(CghTokens.PillRadius),
                            focusedScale = 1.04f,
                            borderWidth = 2.dp,
                            onActivate = { onSelectTab(tab) },
                        )
                        .background(if (selected) Color(0x36FFFFFF) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 15.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = tab.label,
                        color = if (selected) CghTokens.TextPrimary else CghTokens.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        ControllerHintLegendBar(items = hintItems)
    }
}
