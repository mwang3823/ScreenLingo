package com.wang.screenlingo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class IosColors(
    val background: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val glassSurface: Color,
    val primary: Color,
    val success: Color,
    val warning: Color,
    val destructive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val separator: Color,
    val isDark: Boolean
)

private val LightIosColors = IosColors(
    background = IosLightBackground,
    surfaceCard = IosLightSurfaceCard,
    surfaceElevated = IosLightSurfaceElevated,
    glassSurface = IosLightGlass,
    primary = IosLightPrimary,
    success = IosLightSuccess,
    warning = IosLightWarning,
    destructive = IosLightDestructive,
    textPrimary = IosLightTextPrimary,
    textSecondary = IosLightTextSecondary,
    separator = IosLightSeparator,
    isDark = false
)

private val DarkIosColors = IosColors(
    background = IosDarkBackground,
    surfaceCard = IosDarkSurfaceCard,
    surfaceElevated = IosDarkSurfaceElevated,
    glassSurface = IosDarkGlass,
    primary = IosDarkPrimary,
    success = IosDarkSuccess,
    warning = IosDarkWarning,
    destructive = IosDarkDestructive,
    textPrimary = IosDarkTextPrimary,
    textSecondary = IosDarkTextSecondary,
    separator = IosDarkSeparator,
    isDark = true
)

val LocalIosColors = staticCompositionLocalOf { LightIosColors }

private val DarkColorScheme = darkColorScheme(
    primary = IosDarkPrimary,
    onPrimary = Color.White,
    background = IosDarkBackground,
    onBackground = IosDarkTextPrimary,
    surface = IosDarkSurfaceCard,
    onSurface = IosDarkTextPrimary,
    error = IosDarkDestructive,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = IosLightPrimary,
    onPrimary = Color.White,
    background = IosLightBackground,
    onBackground = IosLightTextPrimary,
    surface = IosLightSurfaceCard,
    onSurface = IosLightTextPrimary,
    error = IosLightDestructive,
    onError = Color.White
)

@Composable
fun ScreenLingoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val iosColors = if (darkTheme) DarkIosColors else LightIosColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalIosColors provides iosColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
