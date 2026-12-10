package com.pronotes.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pronotes.app.R

/**
 * Curated studio typeface families bundled in `res/font/` (Fraunces, Lora, Plus Jakarta Sans,
 * Nunito, JetBrains Mono, Caveat) replacing generic system fallbacks across the workspace.
 */
@OptIn(ExperimentalTextApi::class)
object ProFonts {

    val DisplaySerif: FontFamily = FontFamily(
        Font(R.font.fraunces, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.fraunces, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.fraunces, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.fraunces, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.fraunces, FontWeight.ExtraBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
        Font(R.font.fraunces, FontWeight.Black, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
        Font(R.font.fraunces_italic, FontWeight.Normal, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.fraunces_italic, FontWeight.Medium, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.fraunces_italic, FontWeight.SemiBold, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.fraunces_italic, FontWeight.Bold, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

    val EditorialSerif: FontFamily = FontFamily(
        Font(R.font.lora, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.lora, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.lora, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.lora, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.lora_italic, FontWeight.Medium, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.lora_italic, FontWeight.SemiBold, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.lora_italic, FontWeight.Bold, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

    val ModernSans: FontFamily = FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    )

    val RoundedSans: FontFamily = FontFamily(
        Font(R.font.nunito, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.nunito, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.nunito, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.nunito, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.nunito, FontWeight.ExtraBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    )

    val StudioMono: FontFamily = FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.jetbrains_mono, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.jetbrains_mono, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.jetbrains_mono, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

    val HandScript: FontFamily = FontFamily(
        Font(R.font.caveat, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.caveat, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.caveat, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.caveat, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )
}

/**
 * Editorial multi-font typographic voices across Pro Notes so every element carries
 * distinct visual hierarchy and craft:
 *  - [heroDisplay] / [sectionEditorial] / [bookTitle] / [shelfPlaque]: Fraunces & Lora editorial serifs
 *  - [actionLabel] / [bodyClean]: Plus Jakarta Sans for effortless scanning & tactile controls
 *  - [metricMono] / [microMeta]: JetBrains Mono with tabular numerals for counters, dates & progress
 *  - [signatureCursive] / [whisperItalic]: Caveat script & Lora Italic for mottos & reading notes
 */
object ProFontVoice {

    @Composable
    fun heroDisplay(): TextStyle = MaterialTheme.typography.displaySmall.copy(
        fontFamily = ProFonts.DisplaySerif,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.65).sp,
    )

    @Composable
    fun sectionEditorial(): TextStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = ProFonts.DisplaySerif,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
    )

    @Composable
    fun bookTitle(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontFamily = ProFonts.EditorialSerif,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.15).sp,
    )

    @Composable
    fun shelfPlaque(): TextStyle = MaterialTheme.typography.titleSmall.copy(
        fontFamily = ProFonts.EditorialSerif,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp,
    )

    @Composable
    fun actionLabel(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontFamily = ProFonts.ModernSans,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.1.sp,
    )

    @Composable
    fun bodyClean(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = ProFonts.ModernSans,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
    )

    @Composable
    fun metricMono(): TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontFamily = ProFonts.StudioMono,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum",
    )

    @Composable
    fun microMeta(): TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontFamily = ProFonts.StudioMono,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.55.sp,
        fontFeatureSettings = "tnum",
    )

    @Composable
    fun signatureCursive(): TextStyle = MaterialTheme.typography.titleSmall.copy(
        fontFamily = ProFonts.HandScript,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    )

    @Composable
    fun whisperItalic(): TextStyle = MaterialTheme.typography.bodySmall.copy(
        fontFamily = ProFonts.EditorialSerif,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.12.sp,
    )
}
