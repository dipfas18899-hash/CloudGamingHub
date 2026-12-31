package com.cloudgaminghub.app.core.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Locked Liquid Glass visual design tokens matching docs/screenshots/.
 */
object CghTokens {
    // Deep Obsidian Canvas
    val ObsidianDeep = Color(0xFF0A0B0F)
    val ObsidianBase = Color(0xFF0E1016)
    val ObsidianElevated = Color(0xFF12141C)

    // Translucent Glass Surfaces
    val GlassFillDark = Color(0xC2141720)       // ~76%
    val GlassFillMedium = Color(0x9E161923)     // ~62%
    val GlassFillSubtle = Color(0x701B1F2B)     // ~44%
    val GlassFillLight = Color(0x28FFFFFF)      // pill hover/active tint
    val GlassBorderTop = Color(0x45FFFFFF)
    val GlassBorderBottom = Color(0x14FFFFFF)
    val GlassDivider = Color(0x1FFFFFFF)

    // Brand Coral-to-Crimson Gradient
    val CoralStart = Color(0xFFFF6342)
    val CrimsonEnd = Color(0xFFFE2142)
    val CoralGlow = Color(0x66FF4E42)
    val CoralSoft = Color(0xFFFF7A5C)

    // Secondary Electric Cyan Accent
    val CyanStart = Color(0xFF26B7E8)
    val CyanEnd = Color(0xFF1B9FD9)
    val CyanGlow = Color(0x5526B7E8)

    // Telemetry Status Accents
    val HealthyGreen = Color(0xFF2CE684)
    val WarningAmber = Color(0xFFFFB020)
    val CriticalRed = Color(0xFFFF4042)

    // Xbox Face Button Accent Colors
    val ButtonA = Color(0xFF2CE684)
    val ButtonB = Color(0xFFFF5252)
    val ButtonX = Color(0xFF33B5FF)
    val ButtonY = Color(0xFFFFC83D)

    // Text Hierarchy
    val TextPrimary = Color(0xFFF6F7FB)
    val TextSecondary = Color(0xB8DCE2F0)
    val TextMuted = Color(0x7AAEB7CC)

    // Gradients
    val BrandGradient = Brush.linearGradient(listOf(CoralStart, CrimsonEnd))
    val CyanGradient = Brush.linearGradient(listOf(CyanStart, CyanEnd))
    val GlassBorderBrush = Brush.verticalGradient(listOf(GlassBorderTop, GlassBorderBottom))
    val CardFocusBorderBrush = Brush.linearGradient(listOf(CoralStart, CrimsonEnd, Color(0xFFFF8866)))

    // Radii & Spacing
    val CardRadius = 18.dp
    val PanelRadius = 24.dp
    val PillRadius = 999.dp
    val DockHeight = 56.dp
    val ScreenHorizontalPadding = 28.dp
    val OverlayWidth = 390.dp
}
