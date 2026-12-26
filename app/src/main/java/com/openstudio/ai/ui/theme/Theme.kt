package com.openstudio.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object StudioColors {
    val Bg = Color(0xFF090B10)
    val NavBar = Color(0xFF0D111A)
    val Surface = Color(0xFF121621)
    val SurfaceHigh = Color(0xFF1A2030)
    val Border = Color(0xFF232C40)
    val Cyan = Color(0xFF00D4FF)
    val CyanSoft = Color(0x2600D4FF)
    val Violet = Color(0xFF8B5CF6)
    val VioletSoft = Color(0x268B5CF6)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0x26F59E0B)
    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0x2610B981)
    val Rose = Color(0xFFF43F5E)
    val RoseSoft = Color(0x26F43F5E)
    val TextPrimary = Color(0xFFEEF2F7)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val StudioColorScheme = darkColorScheme(
    primary = StudioColors.Cyan,
    onPrimary = Color(0xFF04121A),
    primaryContainer = Color(0xFF0B3242),
    onPrimaryContainer = StudioColors.Cyan,
    secondary = StudioColors.Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF281B47),
    onSecondaryContainer = Color(0xFFD8C8FF),
    tertiary = StudioColors.Amber,
    background = StudioColors.Bg,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.Surface,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = StudioColors.SurfaceHigh,
    onSurfaceVariant = StudioColors.TextSecondary,
    outline = StudioColors.Border,
    error = StudioColors.Rose,
    onError = Color.White
)

private val StudioTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 30.sp,
        color = StudioColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = StudioColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        color = StudioColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp,
        color = StudioColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = StudioColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        color = StudioColors.TextSecondary
    )
)

@Composable
fun OpenStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        content = content
    )
}
