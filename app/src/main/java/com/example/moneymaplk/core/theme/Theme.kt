package com.example.moneymaplk.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MoneyMapBlue,
    onPrimary = Color.White,
    primaryContainer = MoneyMapSky,
    onPrimaryContainer = MoneyMapTextPrimary,
    secondary = MoneyMapGreen,
    onSecondary = Color.White,
    secondaryContainer = MoneyMapGreenSoft,
    onSecondaryContainer = MoneyMapTextPrimary,
    tertiary = MoneyMapAmber,
    error = MoneyMapRed,
    onError = Color.White,
    errorContainer = MoneyMapRedSoft,
    background = MoneyMapBackground,
    onBackground = MoneyMapTextPrimary,
    surface = MoneyMapSurface,
    onSurface = MoneyMapTextPrimary,
    surfaceVariant = MoneyMapSurfaceVariant,
    onSurfaceVariant = MoneyMapTextSecondary,
    outline = MoneyMapOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9CCBFF),
    onPrimary = Color(0xFF04243F),
    secondary = Color(0xFF74D996),
    onSecondary = Color(0xFF052D15),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF101820),
    onBackground = Color(0xFFE5EDF5),
    surface = Color(0xFF17212B),
    onSurface = Color(0xFFE5EDF5),
    surfaceVariant = Color(0xFF263341),
    onSurfaceVariant = Color(0xFFC7D0DB),
    outline = Color(0xFF617181)
)

@Composable
fun MoneyMapLKTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = MoneyMapTypography,
        shapes = MoneyMapShapes,
        content = content
    )
}
