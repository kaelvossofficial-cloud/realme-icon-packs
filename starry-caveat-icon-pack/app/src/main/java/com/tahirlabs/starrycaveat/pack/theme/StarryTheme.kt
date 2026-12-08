package com.tahirlabs.starrycaveat.pack.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object StarryPalette {
    val NightBg = Color(0xFF0E1E38)
    val NightInk = Color(0xFFF2DFB2)
    val NightSurface = Color(0xFF162A4C)
    val NightSurfaceVariant = Color(0xFF1F3863)

    val LightBg = Color(0xFFF5E9CE)
    val LightInk = Color(0xFF0E1E38)
    val LightSurface = Color(0xFFEBDCC0)
    val LightSurfaceVariant = Color(0xFFE0CEAE)

    val GoldAccent = Color(0xFFD4AF63)
}

private val StarryDarkColorScheme = darkColorScheme(
    primary = StarryPalette.NightInk,
    onPrimary = StarryPalette.NightBg,
    primaryContainer = StarryPalette.NightSurfaceVariant,
    onPrimaryContainer = StarryPalette.NightInk,
    secondary = StarryPalette.GoldAccent,
    onSecondary = StarryPalette.NightBg,
    secondaryContainer = StarryPalette.NightSurface,
    onSecondaryContainer = StarryPalette.NightInk,
    background = StarryPalette.NightBg,
    onBackground = StarryPalette.NightInk,
    surface = StarryPalette.NightSurface,
    onSurface = StarryPalette.NightInk,
    surfaceVariant = StarryPalette.NightSurfaceVariant,
    onSurfaceVariant = StarryPalette.NightInk.copy(alpha = 0.78f),
    outline = StarryPalette.NightInk.copy(alpha = 0.28f),
)

private val StarryLightColorScheme = lightColorScheme(
    primary = StarryPalette.LightInk,
    onPrimary = StarryPalette.LightBg,
    primaryContainer = StarryPalette.LightSurfaceVariant,
    onPrimaryContainer = StarryPalette.LightInk,
    secondary = StarryPalette.LightInk,
    onSecondary = StarryPalette.LightBg,
    secondaryContainer = StarryPalette.LightSurface,
    onSecondaryContainer = StarryPalette.LightInk,
    background = StarryPalette.LightBg,
    onBackground = StarryPalette.LightInk,
    surface = StarryPalette.LightSurface,
    onSurface = StarryPalette.LightInk,
    surfaceVariant = StarryPalette.LightSurfaceVariant,
    onSurfaceVariant = StarryPalette.LightInk.copy(alpha = 0.75f),
    outline = StarryPalette.LightInk.copy(alpha = 0.25f),
)

private val StarryTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun StarryCaveatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StarryDarkColorScheme else StarryLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StarryTypography,
        content = content,
    )
}
