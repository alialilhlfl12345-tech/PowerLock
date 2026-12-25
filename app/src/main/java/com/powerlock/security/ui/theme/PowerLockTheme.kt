package com.powerlock.security.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PowerLockColors {
    val Obsidian = Color(0xFF050811)
    val DeepNavy = Color(0xFF0A1120)
    val SlateSurface = Color(0xFF0F182B)
    val GlassFill = Color(0x9E0E1728)
    val GlassFillLight = Color(0x331B2B45)
    val GlassBorder = Color(0x4D00D4FF)
    val GlassBorderSubtle = Color(0x2BFFFFFF)

    val ElectricBlue = Color(0xFF00D4FF)
    val DeepElectricBlue = Color(0xFF2979FF)
    val VerifiedMint = Color(0xFF00F0B5)
    val AlertRed = Color(0xFFFF3B5C)
    val DeepAlertRed = Color(0xFFC51137)
    val WarningAmber = Color(0xFFFFB020)

    val TextPrimary = Color(0xFFF2F6FF)
    val TextSecondary = Color(0xFF9EB0CC)
    val TextMuted = Color(0xFF6B7F9E)
}

private val PowerLockDarkColorScheme = darkColorScheme(
    primary = PowerLockColors.ElectricBlue,
    onPrimary = PowerLockColors.Obsidian,
    primaryContainer = Color(0xFF0B2F47),
    onPrimaryContainer = PowerLockColors.ElectricBlue,
    secondary = PowerLockColors.VerifiedMint,
    onSecondary = PowerLockColors.Obsidian,
    secondaryContainer = Color(0xFF09312B),
    onSecondaryContainer = PowerLockColors.VerifiedMint,
    tertiary = PowerLockColors.DeepElectricBlue,
    onTertiary = Color.White,
    background = PowerLockColors.Obsidian,
    onBackground = PowerLockColors.TextPrimary,
    surface = PowerLockColors.DeepNavy,
    onSurface = PowerLockColors.TextPrimary,
    surfaceVariant = PowerLockColors.SlateSurface,
    onSurfaceVariant = PowerLockColors.TextSecondary,
    error = PowerLockColors.AlertRed,
    onError = Color.White,
    errorContainer = Color(0xFF3E111D),
    onErrorContainer = PowerLockColors.AlertRed,
    outline = PowerLockColors.GlassBorderSubtle
)

private val PowerLockTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun PowerLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PowerLockDarkColorScheme,
        typography = PowerLockTypography,
        content = content
    )
}
