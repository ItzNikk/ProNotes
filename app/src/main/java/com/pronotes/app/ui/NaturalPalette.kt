package com.pronotes.app.ui

import androidx.compose.material3.darkColorScheme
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
    // Clean harmonic gradients (2–3 analogous stops for sharp, editorial legibility)
    val heading = listOf(Color(0xFF0A664F), Color(0xFF147D5C), Color(0xFF285896))
    val headingNight = listOf(Color(0xFF6EE7B7), Color(0xFFFCD34D), Color(0xFFFB923C))
    private val papers = listOf(
        Color(0xFFFFDA52), peach, green, Color(0xFFD6C2FF),
        Color(0xFFAAD8FF), Color(0xFFFFB8DA), mint, orange,
        Color(0xFFF5E05C), Color(0xFFC2C8FF),
    )
    private val nightCards = listOf(
        Color(0xFF181409), Color(0xFF1A1109), Color(0xFF0B1811), Color(0xFF13101D),
        Color(0xFF0B151D), Color(0xFF1C0F16), Color(0xFF0B1915), Color(0xFF1B1209),
        Color(0xFF17160B), Color(0xFF10121D),
    )
    fun card(index: Int, dark: Boolean = false) =
        if (dark) nightCards[Math.floorMod(index, nightCards.size)]
        else papers[Math.floorMod(index, papers.size)]

    private val accents = listOf(
        Color(0xFF056B50), Color(0xFFAD311E), Color(0xFF8A4E00),
        Color(0xFF5E32A8), Color(0xFF0C5B94), Color(0xFFAD235A),
    )
    private val nightAccents = listOf(
        Color(0xFF5FEBB0), Color(0xFFFF8F6B), Color(0xFFFFC414),
        Color(0xFFC4B5FD), Color(0xFF7DD3FC), Color(0xFFF9A8D4),
    )
    fun accent(index: Int, dark: Boolean = false) =
        if (dark) nightAccents[Math.floorMod(index, nightAccents.size)]
        else accents[Math.floorMod(index, accents.size)]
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

/**
 * Natural Night mode: pure black backdrop & darker, calmer off-stone text
 * while keeping the signature Natural palette colors and gradients rich and vibrant.
 */
internal fun naturalNightScheme() = darkColorScheme(
    primary = NaturalPalette.mint, onPrimary = Color(0xFF042219),
    primaryContainer = Color(0xFF2B2308), onPrimaryContainer = NaturalPalette.sunshine,
    secondary = NaturalPalette.green, onSecondary = Color(0xFF062112),
    secondaryContainer = Color(0xFF0E2519), onSecondaryContainer = NaturalPalette.mint,
    tertiary = NaturalPalette.orange, onTertiary = Color(0xFF240F03),
    tertiaryContainer = Color(0xFF29160A), onTertiaryContainer = NaturalPalette.peach,
    background = Color(0xFF000000), onBackground = Color(0xFFCFD8D2),
    surface = Color(0xFF090C0A), onSurface = Color(0xFFD6DFD9),
    surfaceVariant = Color(0xFF131A15), onSurfaceVariant = Color(0xFF83978C),
    surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF0C100D),
    surfaceContainer = Color(0xFF121814), surfaceContainerHigh = Color(0xFF18221C),
    surfaceContainerHighest = Color(0xFF1E2B23), surfaceTint = NaturalPalette.mint,
    outline = Color(0xFF40564A), outlineVariant = Color(0xFF233029),
    inverseSurface = Color(0xFFDDE5E0), inverseOnSurface = Color(0xFF080A09),
    inversePrimary = Color(0xFF086B51),
)
