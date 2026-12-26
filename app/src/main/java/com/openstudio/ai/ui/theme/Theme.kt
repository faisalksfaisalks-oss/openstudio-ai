package com.openstudio.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object StudioColors {
    val Void = Color(0xFF05070D)
    val Deep = Color(0xFF0A0E18)
    val Glass = Color(0xCC111625)
    val GlassHigh = Color(0xE0182036)
    val GlassBorder = Color(0x38FFFFFF)
    val GlassBorderSubtle = Color(0x1FFFFFFF)
    val Cyan = Color(0xFF00E5FF)
    val CyanSoft = Color(0x2400E5FF)
    val Violet = Color(0xFF8B5CF6)
    val VioletSoft = Color(0x288B5CF6)
    val Magenta = Color(0xFFEC4899)
    val MagentaSoft = Color(0x24EC4899)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0x24F59E0B)
    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0x2410B981)
    val Rose = Color(0xFFF43F5E)
    val RoseSoft = Color(0x28F43F5E)
    val TextPrimary = Color(0xFFF4F7FB)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val BrandGradient = Brush.linearGradient(listOf(Cyan, Violet, Magenta))
    val AstraGradient = Brush.linearGradient(listOf(Cyan, Color(0xFF6366F1)))
    val MuseGradient = Brush.linearGradient(listOf(Violet, Magenta))
    val EmeraldGradient = Brush.linearGradient(listOf(Emerald, Cyan))
    val CardStroke = Brush.linearGradient(
        listOf(
            Color(0x4500E5FF),
            Color(0x228B5CF6),
            Color(0x35EC4899)
        )
    )
}

private val DarkScheme = darkColorScheme(
    primary = StudioColors.Cyan,
    onPrimary = Color(0xFF031018),
    primaryContainer = Color(0xFF0C2E3F),
    onPrimaryContainer = StudioColors.Cyan,
    secondary = StudioColors.Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF281A4A),
    onSecondaryContainer = Color(0xFFE0D4FF),
    tertiary = StudioColors.Magenta,
    background = StudioColors.Void,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.Deep,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = StudioColors.GlassHigh,
    onSurfaceVariant = StudioColors.TextSecondary,
    outline = StudioColors.GlassBorder,
    error = StudioColors.Rose,
    onError = Color.White
)

private val StudioTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
        color = StudioColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        color = StudioColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = StudioColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = StudioColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = StudioColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        color = StudioColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp,
        color = StudioColors.TextSecondary
    )
)

@Composable
fun OpenStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = StudioTypography,
        content = content
    )
}
