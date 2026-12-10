package com.pronotes.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Editorial multi-font typographic voices across Pro Notes so every element carries
 * distinct visual hierarchy and craft:
 *  - [heroDisplay] / [bookTitle] / [shelfHeading]: Editorial Serif for literary & architectural warmth
 *  - [actionLabel] / [bodyText] / [uiSubhead]: Clean Geometric Sans for effortless scanning & tactile controls
 *  - [metricMono] / [microMeta]: Technical Monospace with tabular numerals for counters, dates, pages & progress
 *  - [signatureCursive] / [whisperItalic]: Expressive Cursive / Italic Serif accents for mottos, ex-libris plates & secrets
 */
object ProFontVoice {

    @Composable
    fun heroDisplay(): TextStyle = MaterialTheme.typography.displaySmall.copy(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.65).sp,
    )

    @Composable
    fun sectionEditorial(): TextStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
    )

    @Composable
    fun bookTitle(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.15).sp,
    )

    @Composable
    fun shelfPlaque(): TextStyle = MaterialTheme.typography.titleSmall.copy(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.25.sp,
    )

    @Composable
    fun actionLabel(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.15.sp,
    )

    @Composable
    fun bodyClean(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
    )

    @Composable
    fun metricMono(): TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.45.sp,
        fontFeatureSettings = "tnum",
    )

    @Composable
    fun microMeta(): TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.65.sp,
        fontFeatureSettings = "tnum",
    )

    @Composable
    fun signatureCursive(): TextStyle = MaterialTheme.typography.titleSmall.copy(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp,
    )

    @Composable
    fun whisperItalic(): TextStyle = MaterialTheme.typography.bodySmall.copy(
        fontFamily = FontFamily.Serif,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp,
    )
}
