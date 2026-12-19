package com.pronotes.app.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal object NaturalPalette {
    val sunshine = Color(0xFFFFD54C)
    val orange = Color(0xFFFF9745)
    val peach = Color(0xFFFFBD89)
    val green = Color(0xFF8ADDAB)
    val mint = Color(0xFF9AF0C7)
    val ink = Color(0xFF153D34)
    val heading = listOf(Color(0xFF12604F), Color(0xFF425187), Color(0xFF933D54))
    private val papers = listOf(
        Color(0xFFFFE58B), peach, green, Color(0xFFE7DCFF),
        Color(0xFFCEE9FF), Color(0xFFFFD9EB), mint, orange,
        Color(0xFFF6EDAB), Color(0xFFDBDFFF),
    )
    fun card(index: Int) = papers[Math.floorMod(index, papers.size)]
    private val accents = listOf(
        Color(0xFF09634E), Color(0xFF983D30), Color(0xFF6A4100),
        Color(0xFF62448D), Color(0xFF1D5880), Color(0xFF933D62),
    )
    fun accent(index: Int) = accents[Math.floorMod(index, accents.size)]
}

internal fun naturalScheme() = lightColorScheme(
    primary = Color(0xFF11634F), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDF72), onPrimaryContainer = NaturalPalette.ink,
    secondary = Color(0xFF365D41), onSecondary = Color.White,
    secondaryContainer = NaturalPalette.green, onSecondaryContainer = NaturalPalette.ink,
    tertiary = Color(0xFF944258), onTertiary = Color.White,
    tertiaryContainer = NaturalPalette.peach, onTertiaryContainer = Color(0xFF622336),
    background = Color(0xFFFFF5CC), onBackground = NaturalPalette.ink,
    surface = Color(0xFFFFFBE9), onSurface = NaturalPalette.ink,
    surfaceVariant = Color(0xFFE3F1E4), onSurfaceVariant = Color(0xFF41584E),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF8E4),
    surfaceContainer = Color(0xFFFFD6A8), surfaceContainerHigh = Color(0xFFC2EFD1),
    surfaceContainerHighest = Color(0xFFE1E8F8), surfaceTint = Color(0xFF11634F),
    outline = Color(0xFF667D70), outlineVariant = Color(0xFFCADBCD),
    inverseSurface = NaturalPalette.ink, inverseOnSurface = Color(0xFFFFFBF0),
    inversePrimary = Color(0xFF93E2BF),
)
