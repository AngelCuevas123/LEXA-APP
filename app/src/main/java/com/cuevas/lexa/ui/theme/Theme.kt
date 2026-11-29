package com.cuevas.lexa.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LexaColorScheme = darkColorScheme(
    primary = LexaAccent,
    onPrimary = LexaText,
    secondary = LexaSurfaceSecondary,
    onSecondary = LexaText,
    tertiary = LexaSuccess,
    background = LexaBackground,
    onBackground = LexaText,
    surface = LexaSurface,
    onSurface = LexaText,
    surfaceVariant = LexaSurfaceSecondary,
    onSurfaceVariant = LexaMuted,
    outline = LexaBorder
)

@Composable
fun LEXATheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LexaColorScheme,
        typography = Typography,
        content = content
    )
}
