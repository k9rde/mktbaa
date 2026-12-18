package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val LocalGlassOpacity = staticCompositionLocalOf { 0.42f }

private val DarkLiquidGlassScheme = darkColorScheme(
    primary = SkyAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = TealAccent,
    onSecondary = DarkOnAccent,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanGlow,
    onTertiary = DarkOnAccent,
    background = DeepCanvasTop,
    onBackground = TextPrimary,
    surface = SurfaceElevated,
    onSurface = TextPrimary,
    surfaceVariant = DeepCanvasBottom,
    onSurfaceVariant = TextSecondary,
    error = DangerCoral,
    onError = DarkOnAccent,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderSubtle
)

@Composable
fun MktbaaTheme(
    glassOpacity: Float = 0.42f,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalGlassOpacity provides glassOpacity.coerceIn(0.20f, 0.85f)
    ) {
        MaterialTheme(
            colorScheme = DarkLiquidGlassScheme,
            typography = AppTypography,
            content = content
        )
    }
}
