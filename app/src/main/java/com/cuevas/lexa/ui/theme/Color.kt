package com.cuevas.lexa.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class LexaPalette(
    val background: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val muted: Color,
    val text: Color,
    val accent: Color,
    val border: Color,
    val success: Color
)

private val DarkLexaPalette = LexaPalette(
    background = Color(0xFF121212),
    surface = Color(0xFF1F2937),
    surfaceSecondary = Color(0xFF334155),
    muted = Color(0xFF94A3B8),
    text = Color(0xFFF1F5F9),
    accent = Color(0xFFEC4899),
    border = Color(0xFF334155),
    success = Color(0xFF34D399)
)

private val LightLexaPalette = LexaPalette(
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFF0F1F7),
    muted = Color(0xFF667085),
    text = Color(0xFF182238),
    accent = Color(0xFFB83273),
    border = Color(0xFFE0E4EC),
    success = Color(0xFF16865D)
)

val LocalLexaPalette = staticCompositionLocalOf { DarkLexaPalette }

val LexaBackground: Color
    @Composable get() = LocalLexaPalette.current.background
val LexaSurface: Color
    @Composable get() = LocalLexaPalette.current.surface
val LexaSurfaceSecondary: Color
    @Composable get() = LocalLexaPalette.current.surfaceSecondary
val LexaMuted: Color
    @Composable get() = LocalLexaPalette.current.muted
val LexaText: Color
    @Composable get() = LocalLexaPalette.current.text
val LexaAccent: Color
    @Composable get() = LocalLexaPalette.current.accent
val LexaBorder: Color
    @Composable get() = LocalLexaPalette.current.border
val LexaSuccess: Color
    @Composable get() = LocalLexaPalette.current.success

internal fun lexPalette(lightTheme: Boolean): LexaPalette =
    if (lightTheme) LightLexaPalette else DarkLexaPalette
