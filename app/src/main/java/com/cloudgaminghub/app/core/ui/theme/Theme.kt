package com.cloudgaminghub.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val ColorSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF1A1D28)

private val CghDarkScheme = darkColorScheme(
    primary = CghTokens.CoralStart,
    onPrimary = CghTokens.TextPrimary,
    primaryContainer = CghTokens.CrimsonEnd,
    secondary = CghTokens.CyanStart,
    onSecondary = CghTokens.ObsidianDeep,
    background = CghTokens.ObsidianDeep,
    onBackground = CghTokens.TextPrimary,
    surface = CghTokens.ObsidianElevated,
    onSurface = CghTokens.TextPrimary,
    surfaceVariant = ColorSurfaceVariant,
    onSurfaceVariant = CghTokens.TextSecondary,
    outline = CghTokens.GlassBorderTop,
    outlineVariant = CghTokens.GlassDivider,
    error = CghTokens.CriticalRed,
)

val CghTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        color = CghTokens.TextPrimary,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.6.sp,
        color = CghTokens.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.5.sp,
        color = CghTokens.TextPrimary,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.1.sp,
        color = CghTokens.TextSecondary,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = CghTokens.TextPrimary,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = CghTokens.TextSecondary,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.7.sp,
        color = CghTokens.TextPrimary,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum",
        color = CghTokens.TextSecondary,
    ),
)

@Composable
fun CloudGamingHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CghDarkScheme,
        typography = CghTypography,
        content = content,
    )
}
