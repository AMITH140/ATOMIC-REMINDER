package com.avero.atomicreminder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealLight,
    onPrimaryContainer = TealDark,
    secondary = AmberAccent,
    onSecondary = Ink,
    secondaryContainer = AmberLight,
    onSecondaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = TealMist,
    onSurfaceVariant = InkSoft,
    outline = Line,
    error = Danger,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7DCFBE),
    onPrimary = TealDark,
    primaryContainer = TealPrimary,
    onPrimaryContainer = Color.White,
    secondary = AmberAccent,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF4A3810),
    onSecondaryContainer = AmberLight,
    background = Night,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF193B33),
    onSurfaceVariant = NightSoft,
    outline = NightLine,
    error = Color(0xFFFF8A80),
)

@Composable
fun AtomicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AtomicTypography,
        content = content,
    )
}
