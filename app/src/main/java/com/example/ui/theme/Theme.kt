package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

private val RevolutionDarkColorScheme = darkColorScheme(
    primary = SaffronGold,
    onPrimary = ObsidianVoid,
    primaryContainer = Color(0xFF3A2910),
    onPrimaryContainer = WarmAmber,
    secondary = WarmAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = IvoryText,
    tertiary = SoftRose,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = MutedAsh,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianElevated,
    outline = SubtleOutlineDark,
    error = SoftRose,
    onError = ObsidianVoid
)

private val RevolutionLightColorScheme = lightColorScheme(
    primary = SandalwoodGold,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6DFB8),
    onPrimaryContainer = SandalwoodAccent,
    secondary = SandalwoodAccent,
    onSecondary = Color.White,
    secondaryContainer = ParchmentContainer,
    onSecondaryContainer = DeepCharcoal,
    tertiary = DeepMaroon,
    onTertiary = Color.White,
    background = ParchmentBase,
    onBackground = DeepCharcoal,
    surface = ParchmentSurface,
    onSurface = DeepCharcoal,
    surfaceVariant = ParchmentContainer,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ParchmentBase,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = ParchmentContainer,
    outline = SubtleOutlineLight,
    error = DeepMaroon,
    onError = Color.White
)

val RevolutionShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RevolutionTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) RevolutionDarkColorScheme else RevolutionLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RevolutionTypography,
        shapes = RevolutionShapes,
        content = content
    )
}
