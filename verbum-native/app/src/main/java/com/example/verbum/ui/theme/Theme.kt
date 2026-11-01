package com.example.verbum.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = DuoGreen,
    onPrimary = DuoBackgroundLight,
    primaryContainer = DuoGreenDark,
    onPrimaryContainer = DuoBackgroundLight,
    secondary = DuoGold,
    onSecondary = DuoBackgroundDark,
    secondaryContainer = DuoGoldDark,
    tertiary = DuoBlue,
    onTertiary = DuoBackgroundLight,
    error = DuoRed,
    background = DuoBackgroundDark,
    onBackground = DuoTextPrimaryDark,
    surface = DuoSurfaceDark,
    onSurface = DuoTextPrimaryDark,
    surfaceVariant = DuoSurfaceVariantDark,
    outline = DuoBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = DuoGreen,
    onPrimary = DuoBackgroundLight,
    primaryContainer = DuoGreenLight,
    onPrimaryContainer = DuoGreenDark,
    secondary = DuoGold,
    onSecondary = DuoTextPrimaryLight,
    secondaryContainer = DuoGoldLight,
    tertiary = DuoBlue,
    onTertiary = DuoBackgroundLight,
    error = DuoRed,
    background = DuoBackgroundLight,
    onBackground = DuoTextPrimaryLight,
    surface = DuoSurfaceLight,
    onSurface = DuoTextPrimaryLight,
    surfaceVariant = DuoSurfaceVariantLight,
    outline = DuoBorderLight
)

@Composable
fun VerbumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
