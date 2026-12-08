package com.tahirlabs.liquidglass.ios.pack.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LiquidGlassPalette {
    val ObsidianBg = Color(0xFF0B1220)
    val ObsidianSurface = Color(0xFF162238)
    val ObsidianSurfaceVariant = Color(0xFF20314F)
    val FrostHighlight = Color(0xFFE9F0FF)
    val IceCyanAccent = Color(0xFF7CC7FF)

    val MistBg = Color(0xFFEEF3FA)
    val CrystalSurface = Color(0xFFFFFFFF)
    val CrystalSurfaceVariant = Color(0xFFDFEAFA)
    val SlateInk = Color(0xFF0F1A2E)
    val CobaltGlassAccent = Color(0xFF2B6BE6)
}

enum class GlassWallpaperBackdrop(val label: String) {
    STARRY("Starry"),
    AURORA("Aurora"),
    OBSIDIAN("Obsidian"),
    ;

    fun brush(): Brush = when (this) {
        STARRY -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF184A8C),
                Color(0xFF2E6EC2),
                Color(0xFF142A54),
                Color(0xFF5D92CE),
            ),
        )
        AURORA -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF0F4C5C),
                Color(0xFF27789E),
                Color(0xFF4C5FD5),
                Color(0xFF1B2347),
            ),
        )
        OBSIDIAN -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF0B101B),
                Color(0xFF1C2B45),
                Color(0xFF263B5E),
                Color(0xFF0E1626),
            ),
        )
    }
}

private val GlassDarkColorScheme = darkColorScheme(
    primary = LiquidGlassPalette.IceCyanAccent,
    onPrimary = LiquidGlassPalette.ObsidianBg,
    primaryContainer = LiquidGlassPalette.ObsidianSurfaceVariant,
    onPrimaryContainer = LiquidGlassPalette.FrostHighlight,
    secondary = LiquidGlassPalette.FrostHighlight,
    onSecondary = LiquidGlassPalette.ObsidianBg,
    secondaryContainer = LiquidGlassPalette.ObsidianSurface,
    onSecondaryContainer = LiquidGlassPalette.FrostHighlight,
    background = LiquidGlassPalette.ObsidianBg,
    onBackground = LiquidGlassPalette.FrostHighlight,
    surface = LiquidGlassPalette.ObsidianSurface,
    onSurface = LiquidGlassPalette.FrostHighlight,
    surfaceVariant = LiquidGlassPalette.ObsidianSurfaceVariant,
    onSurfaceVariant = LiquidGlassPalette.FrostHighlight.copy(alpha = 0.78f),
    outline = LiquidGlassPalette.FrostHighlight.copy(alpha = 0.28f),
)

private val GlassLightColorScheme = lightColorScheme(
    primary = LiquidGlassPalette.CobaltGlassAccent,
    onPrimary = LiquidGlassPalette.CrystalSurface,
    primaryContainer = LiquidGlassPalette.CrystalSurfaceVariant,
    onPrimaryContainer = LiquidGlassPalette.SlateInk,
    secondary = LiquidGlassPalette.SlateInk,
    onSecondary = LiquidGlassPalette.CrystalSurface,
    secondaryContainer = LiquidGlassPalette.CrystalSurface,
    onSecondaryContainer = LiquidGlassPalette.SlateInk,
    background = LiquidGlassPalette.MistBg,
    onBackground = LiquidGlassPalette.SlateInk,
    surface = LiquidGlassPalette.CrystalSurface,
    onSurface = LiquidGlassPalette.SlateInk,
    surfaceVariant = LiquidGlassPalette.CrystalSurfaceVariant,
    onSurfaceVariant = LiquidGlassPalette.SlateInk.copy(alpha = 0.74f),
    outline = LiquidGlassPalette.SlateInk.copy(alpha = 0.22f),
)

private val GlassTypography = Typography(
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
fun LiquidGlassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GlassDarkColorScheme else GlassLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GlassTypography,
        content = content,
    )
}
