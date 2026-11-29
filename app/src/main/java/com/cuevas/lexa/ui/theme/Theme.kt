package com.cuevas.lexa.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun LEXATheme(
    lightTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = lexPalette(lightTheme)
    val colorScheme = if (lightTheme) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFFFFFFFF),
            secondary = palette.surfaceSecondary,
            onSecondary = palette.text,
            tertiary = palette.success,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceSecondary,
            onSurfaceVariant = palette.muted,
            outline = palette.border
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.text,
            secondary = palette.surfaceSecondary,
            onSecondary = palette.text,
            tertiary = palette.success,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceSecondary,
            onSurfaceVariant = palette.muted,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalLexaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
