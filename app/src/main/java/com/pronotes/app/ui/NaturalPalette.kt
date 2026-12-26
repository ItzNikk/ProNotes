package com.pronotes.app.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal object NaturalPalette {
    // Richer, higher-saturation natural palette (v27.2)
    val sunshine = Color(0xFFFFC414)
    val orange = Color(0xFFFF7A1A)
    val peach = Color(0xFFFFA55C)
    val green = Color(0xFF4CD687)
    val mint = Color(0xFF5FEBB0)
    val ink = Color(0xFF0E332A)
    val heading = listOf(Color(0xFF0B664F), Color(0xFF2B469B), Color(0xFFA82B4D))
    private val papers = listOf(
        Color(0xFFFFDA52), peach, green, Color(0xFFD6C2FF),
        Color(0xFFAAD8FF), Color(0xFFFFB8DA), mint, orange,
        Color(0xFFF5E05C), Color(0xFFC2C8FF),
    )
    fun card(index: Int) = papers[Math.floorMod(index, papers.size)]
    private val accents = listOf(
        Color(0xFF056B50), Color(0xFFAD311E), Color(0xFF8A4E00),
        Color(0xFF5E32A8), Color(0xFF0C5B94), Color(0xFFAD235A),
    )
    fun accent(index: Int) = accents[Math.floorMod(index, accents.size)]
}

internal fun naturalScheme() = lightColorScheme(
    primary = Color(0xFF086B51), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD036), onPrimaryContainer = NaturalPalette.ink,
    secondary = Color(0xFF1F6636), onSecondary = Color.White,
    secondaryContainer = NaturalPalette.green, onSecondaryContainer = NaturalPalette.ink,
    tertiary = Color(0xFFB33252), onTertiary = Color.White,
    tertiaryContainer = NaturalPalette.peach, onTertiaryContainer = Color(0xFF5C1829),
    background = Color(0xFFFFF0A8), onBackground = NaturalPalette.ink,
    surface = Color(0xFFFFF7D1), onSurface = NaturalPalette.ink,
    surfaceVariant = Color(0xFFCBEED4), onSurfaceVariant = Color(0xFF2B4D3F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF3BD),
    surfaceContainer = Color(0xFFFFC880), surfaceContainerHigh = Color(0xFF9EEBC0),
    surfaceContainerHighest = Color(0xFFCBD8FA), surfaceTint = Color(0xFF086B51),
    outline = Color(0xFF4B705B), outlineVariant = Color(0xFFA6CBAE),
    inverseSurface = NaturalPalette.ink, inverseOnSurface = Color(0xFFFFFBF0),
    inversePrimary = Color(0xFF6CEAB5),
)
