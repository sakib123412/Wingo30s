package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class WingoExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val neonPurple: Color,
    val neonBlue: Color,
    val neonGreen: Color,
    val neonRed: Color,
    val neonAmber: Color,
    val bigColor: Color,
    val smallColor: Color,
    val winColor: Color,
    val lossColor: Color,
    val subtleText: Color
)

val DarkExtendedColors = WingoExtendedColors(
    isDark = true,
    glassSurface = GlassCardDark,
    glassSurfaceStrong = GlassCardElevatedDark,
    glassBorder = BorderGlowDark,
    neonPurple = NeonPurple,
    neonBlue = NeonBlue,
    neonGreen = NeonGreen,
    neonRed = NeonRed,
    neonAmber = NeonAmber,
    bigColor = NeonGreen,
    smallColor = NeonBlue,
    winColor = NeonGreen,
    lossColor = NeonRed,
    subtleText = DarkMuted
)

val LightExtendedColors = WingoExtendedColors(
    isDark = false,
    glassSurface = Color(0xF2FFFFFF),
    glassSurfaceStrong = Color(0xFFFFFFFF),
    glassBorder = LightBorder,
    neonPurple = NeonPurpleDeep,
    neonBlue = NeonBlueDeep,
    neonGreen = NeonGreenDeep,
    neonRed = Color(0xFFE11D48),
    neonAmber = Color(0xFFD97706),
    bigColor = NeonGreenDeep,
    smallColor = NeonBlueDeep,
    winColor = NeonGreenDeep,
    lossColor = Color(0xFFE11D48),
    subtleText = LightMuted
)

val LocalWingoColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = VoidBlack,
    primaryContainer = Color(0xFF2E1065),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = NeonBlue,
    onSecondary = VoidBlack,
    secondaryContainer = Color(0xFF0C2A44),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = NeonGreen,
    onTertiary = VoidBlack,
    tertiaryContainer = Color(0xFF063A29),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = VoidBlack,
    onBackground = DarkInk,
    surface = ObsidianSurface,
    onSurface = DarkInk,
    surfaceVariant = Color(0xFF161D33),
    onSurfaceVariant = DarkMuted,
    error = NeonRed,
    onError = VoidBlack,
    outline = Color(0xFF2B3354),
    outlineVariant = Color(0xFF1B223B)
)

private val LightColorScheme = lightColorScheme(
    primary = NeonPurpleDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = NeonBlueDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = NeonGreenDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = LightMuted,
    error = Color(0xFFE11D48),
    onError = Color.White,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun WingoAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalWingoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object WingoTheme {
    val colors: WingoExtendedColors
        @Composable
        get() = LocalWingoColors.current
}
