package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SwiftFlowExecutiveDarkScheme = darkColorScheme(
    primary = PlatinumPrimary,
    onPrimary = PlatinumOnPrimary,
    primaryContainer = PlatinumContainer,
    onPrimaryContainer = PlatinumOnContainer,
    secondary = SteelAccent,
    onSecondary = SteelOnAccent,
    secondaryContainer = SteelContainer,
    onSecondaryContainer = SteelOnContainer,
    tertiary = MutedAmber,
    onTertiary = Color.White,
    background = ObsidianCanvas,
    onBackground = AlabasterInk,
    surface = ObsidianSurface,
    onSurface = AlabasterInk,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = TitaniumMuted,
    surfaceContainerHigh = ObsidianElevated,
    outline = ObsidianHairline,
    error = RefinedCrimson,
    onError = Color.White
)

private val SwiftFlowRefinedLightScheme = lightColorScheme(
    primary = CharcoalInk,
    onPrimary = Color.White,
    primaryContainer = AlabasterVariant,
    onPrimaryContainer = CharcoalInk,
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = MutedAmber,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = AlabasterSurface,
    onSurface = CharcoalInk,
    surfaceVariant = AlabasterVariant,
    onSurfaceVariant = SlateMuted,
    outline = AlabasterHairline,
    error = RefinedCrimson,
    onError = Color.White
)

@Composable
fun SwiftFlowAppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SwiftFlowExecutiveDarkScheme else SwiftFlowRefinedLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    SwiftFlowAppTheme(darkTheme = darkTheme || !dynamicColor, content = content)
}
