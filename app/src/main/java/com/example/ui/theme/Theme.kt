package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val LocalGlassOpacity = staticCompositionLocalOf { 0.16f }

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
    surface = DeepCanvasBottom,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = DangerCoral,
    onError = DarkOnAccent,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderSubtle
)

@Composable
fun MktbaaTheme(
    glassOpacity: Float = 0.16f,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalGlassOpacity provides glassOpacity.coerceIn(0.06f, 0.42f)
    ) {
        MaterialTheme(
            colorScheme = DarkLiquidGlassScheme,
            typography = AppTypography,
            content = content
        )
    }
}
