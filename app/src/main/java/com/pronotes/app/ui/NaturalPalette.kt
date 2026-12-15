package com.pronotes.app.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal object NaturalPalette {
    val sunshine = Color(0xFFFFD54C)
    val ink = Color(0xFF153D34)
    val heading = listOf(Color(0xFF12604F), Color(0xFF425187), Color(0xFF933D54))
    private val accents = listOf(
        Color(0xFF09634E), Color(0xFF983D30), Color(0xFF795000),
        Color(0xFF62448D), Color(0xFF1D5880), Color(0xFF933D62),
    )
    fun accent(index: Int) = accents[Math.floorMod(index, accents.size)]
}

internal fun naturalScheme() = lightColorScheme(
    primary = Color(0xFF11634F), onPrimary = Color.White,
    primaryContainer = Color(0xFFBEF1D5), onPrimaryContainer = NaturalPalette.ink,
    secondary = Color(0xFF775100), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE89C), onSecondaryContainer = Color(0xFF503500),
    tertiary = Color(0xFF944258), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDAD9), onTertiaryContainer = Color(0xFF622336),
    background = Color(0xFFFFFBF0), onBackground = NaturalPalette.ink,
    surface = Color(0xFFFFFEF9), onSurface = NaturalPalette.ink,
    surfaceVariant = Color(0xFFE3F1E4), onSurfaceVariant = Color(0xFF41584E),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF8E4),
    surfaceContainer = Color(0xFFF6F2E4), surfaceContainerHigh = Color(0xFFE7F2E8),
    surfaceContainerHighest = Color(0xFFE1E8F8), surfaceTint = Color(0xFF11634F),
    outline = Color(0xFF667D70), outlineVariant = Color(0xFFCADBCD),
    inverseSurface = NaturalPalette.ink, inverseOnSurface = Color(0xFFFFFBF0),
    inversePrimary = Color(0xFF93E2BF),
)
