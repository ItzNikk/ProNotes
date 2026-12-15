package com.pronotes.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.AccentColor
import com.pronotes.app.data.AppFont
import com.pronotes.app.data.AppLanguages
import com.pronotes.app.data.LocalAppLanguage
import com.pronotes.app.data.LocalAppStrings
import com.pronotes.app.data.Localization
import com.pronotes.app.data.MotionStyle
import com.pronotes.app.data.PerformanceMode
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.ThemeMode
import com.pronotes.app.data.UiColorScheme
import kotlin.math.max
import kotlin.math.min

val Accent = Color(0xFF1A84FF)

val LocalNatural = compositionLocalOf { false }
val LocalTitleGradient = compositionLocalOf<List<Color>?> { null }
val LocalColorfulUiText = compositionLocalOf { true }
val LocalMotionStyle = compositionLocalOf { MotionStyle.SPRING }
val LocalTintPhotos = compositionLocalOf { false }
val LocalCornerRoundness = compositionLocalOf<Dp> { 20.dp }
val LocalPerformanceMode = compositionLocalOf { PerformanceMode.BALANCED }
val LocalUiColorScheme = compositionLocalOf { UiColorScheme.SLATE_STUDIO }
val LocalLiveBlur = compositionLocalOf { true }
val LocalScrollStacking = compositionLocalOf { true }
val LocalClassicAppearance = compositionLocalOf { false }
internal val LocalWorkspaceDarkScheme = compositionLocalOf { darkColorScheme() }
val LocalReduceEffects = compositionLocalOf { false }
val LocalReduceMotion = compositionLocalOf { false }
val LocalIosBottomNavBarExperimental = compositionLocalOf { false }
val LocalMaterial3Expressive = compositionLocalOf { false }
val LocalScrollRevealExperimental = compositionLocalOf { false }
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<androidx.compose.animation.SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = compositionLocalOf<androidx.compose.animation.AnimatedVisibilityScope?> { null }
val LocalInDialogWindow = compositionLocalOf { false }

/** Tracks the latest pointer tap in root-window coordinates so dialogs & popovers open from and return to their trigger. */
object WindowAnchorTracker {
    var lastTapWindow: androidx.compose.ui.geometry.Offset? = null
    var windowSize: androidx.compose.ui.unit.IntSize = androidx.compose.ui.unit.IntSize.Zero
}

fun contrastRatio(fg: Color, bg: Color): Float {
    val l1 = fg.luminance()
    val l2 = bg.luminance()
    return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
}

private fun typographyFor(
    font: AppFont,
    headingGradient: List<Color>?,
    subGradient: List<Color>?,
    expressive: Boolean = false,
    studioPrism: Boolean = false,
): Typography {
    if (studioPrism) {
        // Mixed-font editorial studio voice: Fraunces serif display headlines + Plus Jakarta Sans body + crisp JetBrains Mono metadata.
        val headBrush = headingGradient?.let { Brush.linearGradient(it) }
        return Typography(
            displaySmall = TextStyle(fontFamily = ProFonts.DisplaySerif, fontSize = 37.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp, brush = headBrush),
            headlineLarge = TextStyle(fontFamily = ProFonts.DisplaySerif, fontSize = 32.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.45).sp, brush = headBrush),
            headlineMedium = TextStyle(fontFamily = ProFonts.DisplaySerif, fontSize = 26.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, brush = headBrush),
            headlineSmall = TextStyle(fontFamily = ProFonts.DisplaySerif, fontSize = 22.sp, lineHeight = 29.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
            titleLarge = TextStyle(fontFamily = ProFonts.EditorialSerif, fontSize = 20.5.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.15).sp),
            titleMedium = TextStyle(fontFamily = ProFonts.ModernSans, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            titleSmall = TextStyle(fontFamily = ProFonts.ModernSans, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.05.sp),
            bodyLarge = TextStyle(fontFamily = ProFonts.ModernSans, fontSize = 15.5.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
            bodyMedium = TextStyle(fontFamily = ProFonts.ModernSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
            bodySmall = TextStyle(fontFamily = ProFonts.ModernSans, fontSize = 12.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
            labelLarge = TextStyle(fontFamily = ProFonts.ModernSans, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.sp, fontFeatureSettings = "tnum"),
            labelMedium = TextStyle(fontFamily = ProFonts.StudioMono, fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.30.sp, fontFeatureSettings = "tnum"),
            labelSmall = TextStyle(fontFamily = ProFonts.StudioMono, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.50.sp, fontFeatureSettings = "tnum"),
        )
    }
    val bodyFamily = when (font) {
        AppFont.MODERN_SANS -> ProFonts.ModernSans
        AppFont.EDITORIAL_SERIF -> ProFonts.ModernSans
        AppFont.STUDIO_MONO -> ProFonts.StudioMono
        AppFont.ROUNDED -> ProFonts.RoundedSans
    }
    val headingFamily = when (font) {
        AppFont.EDITORIAL_SERIF -> ProFonts.EditorialSerif
        AppFont.MODERN_SANS -> ProFonts.DisplaySerif // Fraunces display serif paired with Plus Jakarta Sans body
        AppFont.ROUNDED -> ProFonts.RoundedSans
        AppFont.STUDIO_MONO -> ProFonts.StudioMono
    }
    val metaFamily = when (font) {
        AppFont.STUDIO_MONO -> ProFonts.StudioMono
        else -> ProFonts.StudioMono // Crisp JetBrains Mono with tabular numerals for counters & dates
    }
    val trackingBoost = (if (font == AppFont.ROUNDED) 0.12f else 0f) + (if (expressive) -0.15f else 0f)
    val headWeight = if (expressive) FontWeight.Black else FontWeight.ExtraBold
    val titleWeight = if (expressive) FontWeight.ExtraBold else FontWeight.Bold
    val headBrush = headingGradient?.let { Brush.linearGradient(it) }
    val subBrush = subGradient?.let { Brush.linearGradient(it) }

    // Rich multi-font typographic hierarchy: Curated Serif display/titles, Geometric Sans body/actions, Technical Mono metadata/counters.
    return Typography(
        displaySmall = TextStyle(fontFamily = headingFamily, fontSize = if (expressive) 40.sp else 38.sp, lineHeight = 46.sp, fontWeight = headWeight, letterSpacing = (-0.7 + trackingBoost).sp, brush = headBrush),
        headlineLarge = TextStyle(fontFamily = headingFamily, fontSize = if (expressive) 35.sp else 33.sp, lineHeight = 41.sp, fontWeight = headWeight, letterSpacing = (-0.5 + trackingBoost).sp, brush = headBrush),
        headlineMedium = TextStyle(fontFamily = headingFamily, fontSize = if (expressive) 28.sp else 27.sp, lineHeight = 34.sp, fontWeight = titleWeight, letterSpacing = (-0.35 + trackingBoost).sp, brush = headBrush),
        headlineSmall = TextStyle(fontFamily = headingFamily, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = titleWeight, letterSpacing = (-0.2 + trackingBoost).sp, brush = headBrush),
        titleLarge = TextStyle(fontFamily = headingFamily, fontSize = 21.5.sp, lineHeight = 28.sp, fontWeight = titleWeight, letterSpacing = (-0.15 + trackingBoost).sp, brush = headBrush),
        titleMedium = TextStyle(fontFamily = bodyFamily, fontSize = 16.5.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = trackingBoost.sp, brush = subBrush),
        titleSmall = TextStyle(fontFamily = bodyFamily, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (0.10 + trackingBoost).sp, brush = subBrush),
        bodyLarge = TextStyle(fontFamily = bodyFamily, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontFamily = bodyFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontFamily = bodyFamily, fontSize = 12.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
        labelLarge = TextStyle(fontFamily = bodyFamily, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = if (expressive) FontWeight.Bold else FontWeight.SemiBold, letterSpacing = (0.10 + trackingBoost).sp, fontFeatureSettings = "tnum"),
        labelMedium = TextStyle(fontFamily = metaFamily, fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (0.25 + trackingBoost).sp, fontFeatureSettings = "tnum"),
        labelSmall = TextStyle(fontFamily = metaFamily, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = (0.40 + trackingBoost).sp, fontFeatureSettings = "tnum"),
    )
}

@androidx.compose.runtime.Immutable
private data class ThemeSlice(
    val themeMode: ThemeMode,
    val uiColorScheme: UiColorScheme,
    val accent: AccentColor,
    val gradientTitles: Boolean,
    val colorfulUiText: Boolean,
    val appFont: AppFont,
    val cornerRoundnessDp: Float,
    val performanceMode: PerformanceMode,
    val motionStyle: MotionStyle,
    val liveBlur: Boolean,
    val tintPhotos: Boolean,
    val scrollStacking: Boolean,
    val classicAppearance: Boolean,
    val reduceEffects: Boolean,
    val removeAnimations: Boolean,
    val iosBottomNavBarExperimental: Boolean,
    val material3ExpressiveExperimental: Boolean,
    val studioPrismUiExperimental: Boolean,
    val scrollRevealExperimental: Boolean,
    val appLanguage: String,
    val haptics: Boolean,
)

private fun com.pronotes.app.data.AppSettings.toThemeSlice() = ThemeSlice(
    themeMode = themeMode,
    uiColorScheme = uiColorScheme,
    accent = accent,
    gradientTitles = gradientTitles,
    colorfulUiText = colorfulUiText,
    appFont = appFont,
    cornerRoundnessDp = cornerRoundnessDp,
    performanceMode = performanceMode,
    motionStyle = motionStyle,
    liveBlur = liveBlur,
    tintPhotos = tintPhotos,
    scrollStacking = scrollStacking,
    classicAppearance = classicAppearance,
    reduceEffects = reduceEffects,
    removeAnimations = removeAnimations,
    iosBottomNavBarExperimental = iosBottomNavBarExperimental,
    material3ExpressiveExperimental = material3ExpressiveExperimental,
    studioPrismUiExperimental = studioPrismUiExperimental,
    scrollRevealExperimental = scrollRevealExperimental,
    appLanguage = appLanguage,
    haptics = haptics,
)

@Composable
fun ProNotesTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore.get(context) }
    val settings by remember(store) {
        store.select { it.toThemeSlice() }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.toThemeSlice() })
    val natural = settings.themeMode == ThemeMode.NATURAL
    val dark = when {
        natural -> false
        settings.uiColorScheme == UiColorScheme.MINIMAL_DARK && settings.themeMode != ThemeMode.LIGHT -> true
        settings.themeMode == ThemeMode.SYSTEM -> isSystemInDarkTheme()
        settings.themeMode == ThemeMode.LIGHT -> false
        else -> true
    }
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            (context as? android.app.Activity)?.window?.let { window ->
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val uiScheme = if (natural) UiColorScheme.COLORFUL else settings.uiColorScheme
    val studioPrism = settings.studioPrismUiExperimental
    val minimalMono = !studioPrism && uiScheme == UiColorScheme.MINIMAL_DARK
    val colorful = !studioPrism && uiScheme == UiColorScheme.COLORFUL
    val expressive = settings.material3ExpressiveExperimental
    val accent = settings.accent
    val schemeBundle = remember(uiScheme, accent, expressive, studioPrism, natural) {
        if (natural) {
            val day = naturalScheme()
            val night = StudioPrism.darkScheme(accent)
            return@remember Triple(day, night, day.primary to night.primary)
        }
        if (studioPrism) {
            val l = StudioPrism.lightScheme(accent)
            val d = StudioPrism.darkScheme(accent)
            return@remember Triple(l, d, l.primary to d.primary)
        }
        if (minimalMono) {
            // True Minimal Monochrome Dark & Light (black/grey/white + subtle crimson red accent; zero rainbow colors)
            val redAccent = Color(0xFFEF4444)
            val lightMono = lightColorScheme(
                primary = Color(0xFFDC2626),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEE2E2),
                onPrimaryContainer = Color(0xFF7F1D1D),
                secondary = Color(0xFF52525B),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE4E4E7),
                onSecondaryContainer = Color(0xFF18181B),
                tertiary = Color(0xFF3F3F46),
                tertiaryContainer = Color(0xFFF4F4F5),
                onTertiaryContainer = Color(0xFF18181B),
                background = Color(0xFFF4F4F5),
                onBackground = Color(0xFF09090B),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF09090B),
                surfaceVariant = Color(0xFFE4E4E7),
                onSurfaceVariant = Color(0xFF52525B),
                surfaceContainer = Color(0xFFECECEE),
                surfaceContainerLow = Color(0xFFFAFAFA),
                surfaceContainerHigh = Color(0xFFE4E4E7),
                outline = Color(0xFFA1A1AA),
                outlineVariant = Color(0xFFD4D4D8),
                error = Color(0xFFDC2626),
            )
            val darkMono = darkColorScheme(
                primary = redAccent,
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFF3A1519),
                onPrimaryContainer = Color(0xFFFECACA),
                secondary = Color(0xFFA1A1AA),
                onSecondary = Color(0xFF09090B),
                secondaryContainer = Color(0xFF232329),
                onSecondaryContainer = Color(0xFFF4F4F5),
                tertiary = Color(0xFFA78BFA),
                onTertiary = Color(0xFF09090B),
                tertiaryContainer = Color(0xFF2B1E42),
                onTertiaryContainer = Color(0xFFEDE9FE),
                background = Color(0xFF000000),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF0D0D10),
                onSurface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFF1E1E24),
                onSurfaceVariant = Color(0xFFA1A1AA),
                surfaceContainer = Color(0xFF121217),
                surfaceContainerLow = Color(0xFF09090B),
                surfaceContainerHigh = Color(0xFF1B1B22),
                outline = Color(0xFF3F3F46),
                outlineVariant = Color(0xFF27272A),
                error = Color(0xFFEF4444),
            )
            return@remember Triple(lightMono, darkMono, Color(0xFFDC2626) to redAccent)
        }
        val schemePrimary = Color(uiScheme.seedPrimary)
        val primary = if (uiScheme == UiColorScheme.SLATE_STUDIO) Color(accent.argb) else if (colorful) schemePrimary else lerp(schemePrimary, Color(accent.argb), 0.35f)
        val secondary = Color(uiScheme.seedSecondary)
        val lightBg = Color(uiScheme.lightBg)
        val lightSurf = Color(uiScheme.lightSurface)
        val lightVar = if (colorful || expressive) lerp(lightBg, primary, 0.12f) else lerp(lightBg, schemePrimary, 0.06f)

        val light = lightColorScheme(
            primary = primary,
            onPrimary = if (contrastRatio(primary, Color.White) >= contrastRatio(primary, Color(0xFF101218))) Color.White else Color(0xFF101218),
            primaryContainer = lerp(primary, lightSurf, if (expressive) 0.70f else 0.84f),
            onPrimaryContainer = lerp(primary, Color(0xFF1F2421), 0.35f),
            secondary = secondary,
            onSecondary = if (colorful || expressive) Color.White else Color(0xFF111827),
            tertiary = when {
                expressive -> Color(0xFFE11D48)
                colorful -> Color(0xFFB53C58)
                else -> primary
            },
            tertiaryContainer = if (colorful || expressive) Color(0xFFFFD9E1) else lightVar,
            onTertiaryContainer = if (colorful || expressive) Color(0xFF450C20) else Color(0xFF181A1F),
            secondaryContainer = if (colorful || expressive) lerp(secondary, lightSurf, 0.72f) else lightVar,
            onSecondaryContainer = if (colorful || expressive) Color(0xFF093E3B) else Color(0xFF181A1F),
            background = lightBg,
            onBackground = Color(0xFF181A1F),
            surface = lightSurf,
            onSurface = Color(0xFF181A1F),
            surfaceVariant = lightVar,
            onSurfaceVariant = Color(0xFF565B64),
            surfaceContainer = if (expressive) lerp(lightVar, primary, 0.06f) else lightVar,
            surfaceContainerLow = if (expressive) lerp(lightSurf, primary, 0.05f) else lightSurf,
            surfaceContainerHigh = if (expressive) lerp(lightSurf, primary, 0.14f) else if (colorful) Color(0xFFF1E8FF) else lerp(lightSurf, Color.White, 0.64f),
            outline = Color(0xFF9EA3AE),
            outlineVariant = lerp(lightVar, Color(0xFF9EA3AE), 0.25f),
            error = Color(0xFFDC2626),
        )
        val darkBg = Color(uiScheme.darkBg)
        val darkSurf = Color(uiScheme.darkSurface)
        val darkVar = if (expressive) lerp(darkSurf, Color(0xFF8B5CF6), 0.14f) else lerp(darkSurf, Color(0xFF2A2C36), 0.45f)
        val darkPrimary = if (accent == AccentColor.GRAPHITE && uiScheme == UiColorScheme.SLATE_STUDIO) {
            Color(0xFFEF4444)
        } else {
            lerp(primary, Color(0xFFEF4444), if (expressive) 0.34f else 0.22f)
        }
        val darkScheme = darkColorScheme(
            primary = darkPrimary,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = lerp(darkSurf, Color(0xFFDC2626), if (expressive) 0.42f else 0.28f),
            onPrimaryContainer = Color(0xFFFFFFFF),
            secondary = if (colorful || expressive) Color(0xFFA78BFA) else Color(0xFFD4D4D8),
            onSecondary = Color(0xFF141418),
            tertiary = Color(0xFFA78BFA),
            tertiaryContainer = Color(0xFF2B1E42),
            onTertiaryContainer = Color(0xFFEDE9FE),
            secondaryContainer = Color(0xFF232530),
            onSecondaryContainer = Color(0xFFF8FAFC),
            background = darkBg,
            onBackground = Color(0xFFFFFFFF),
            surface = darkSurf,
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = darkVar,
            onSurfaceVariant = Color(0xFFB4B8C4),
            surfaceContainer = if (expressive) lerp(Color(0xFF14151B), Color(0xFF7C3AED), 0.08f) else Color(0xFF14151B),
            surfaceContainerLow = if (expressive) lerp(Color(0xFF101116), Color(0xFF7C3AED), 0.06f) else Color(0xFF101116),
            surfaceContainerHigh = if (expressive) lerp(Color(0xFF1C1E26), Color(0xFF7C3AED), 0.14f) else Color(0xFF1C1E26),
            outline = Color(0xFF525563),
            outlineVariant = if (expressive) Color(0xFFA78BFA).copy(alpha = 0.28f) else Color(0xFF2A2D38),
            error = Color(0xFFF28B82),
        )
        Triple(light, darkScheme, primary to darkPrimary)
    }
    val light = schemeBundle.first
    val darkScheme = schemeBundle.second
    val primary = schemeBundle.third.first
    val darkPrimary = schemeBundle.third.second

    // Vibrant multi-stop colorful UI gradient for headings & expressive titles (strictly follows settings & disabled in Minimal Dark).
    val enableGradients = !minimalMono && (settings.gradientTitles || studioPrism)
    val gradient = remember(enableGradients, dark, primary, darkPrimary, studioPrism, natural) {
        if (natural) return@remember if (enableGradients) NaturalPalette.heading else null
        if (studioPrism) {
            StudioPrism.titleGradient(dark, if (dark) darkPrimary else primary)
        } else if (enableGradients) {
            if (dark) {
                listOf(
                    lerp(darkPrimary, Color(0xFF60A5FA), 0.35f),
                    Color(0xFFC084FC),
                    Color(0xFFFF7EB6),
                    Color(0xFFFBBF24),
                )
            } else {
                listOf(
                    lerp(primary, Color(0xFF2563EB), 0.3f),
                    Color(0xFF8B5CF6),
                    Color(0xFFEC4899),
                    Color(0xFFF97316),
                )
            }
        } else {
            null
        }
    }
    val subGradient = remember(settings.colorfulUiText, minimalMono, dark, studioPrism, natural) {
        if (natural) return@remember null
        if (studioPrism) {
            null // Keep subheadings crisp solid ink for professional editorial legibility
        } else if (!minimalMono && settings.colorfulUiText) {
            if (dark) {
                listOf(Color(0xFF7DD3FC), Color(0xFFD8B4FE), Color(0xFFF9A8D4))
            } else {
                listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED), Color(0xFFDB2777))
            }
        } else {
            null
        }
    }
    val typography = remember(settings.appFont, gradient, subGradient, expressive, studioPrism, natural) {
        if (natural && settings.appFont == AppFont.MODERN_SANS) {
            val rounded = typographyFor(AppFont.ROUNDED, gradient, null, expressive)
            val serif = typographyFor(AppFont.EDITORIAL_SERIF, gradient, null, expressive)
            rounded.copy(displaySmall = serif.displaySmall, headlineLarge = serif.headlineLarge,
                headlineMedium = serif.headlineMedium, headlineSmall = serif.headlineSmall)
        } else typographyFor(settings.appFont, gradient, subGradient, expressive, studioPrism)
    }
    val userRoundness = settings.cornerRoundnessDp.coerceIn(8f, 32f)
    val roundnessValue = when {
        studioPrism -> (userRoundness + 6f).coerceIn(20f, 34f)
        expressive -> (userRoundness + 8f).coerceIn(18f, 36f)
        else -> userRoundness
    }
    val cornerDp = if (expressive && !studioPrism) roundnessValue.dp else userRoundness.dp
    val shapes = remember(roundnessValue, expressive, studioPrism) {
        Shapes(
            extraSmall = RoundedCornerShape(if (studioPrism) 14.dp else if (expressive) 10.dp else 6.dp),
            small = RoundedCornerShape((roundnessValue * (if (studioPrism) 0.72f else if (expressive) 0.65f else 0.55f)).coerceIn(12f, 24f).dp),
            medium = RoundedCornerShape((roundnessValue * (if (studioPrism) 0.90f else if (expressive) 0.85f else 0.75f)).coerceIn(16f, 30f).dp),
            large = RoundedCornerShape(roundnessValue.dp),
            extraLarge = RoundedCornerShape((roundnessValue + (if (studioPrism) 8f else if (expressive) 6f else 2f)).coerceIn(22f, 38f).dp),
        )
    }
    val perf = settings.performanceMode
    val systemRemoveAnimations = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = settings.removeAnimations || systemRemoveAnimations || perf == PerformanceMode.BATTERY_SAVER || settings.motionStyle == MotionStyle.REDUCED
    val effectiveMotion = if (reduceMotion) MotionStyle.REDUCED else settings.motionStyle
    val packVersion by com.pronotes.app.data.LanguagePackManager.packVersion.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(context) {
        com.pronotes.app.data.LanguagePackManager.refreshInstalled(context)
    }
    val appLanguageOpt = remember(settings.appLanguage) { AppLanguages.findByTag(settings.appLanguage) }
    val appStrings = remember(settings.appLanguage, packVersion) {
        Localization.stringsFor(context, settings.appLanguage)
    }
    val layoutDirection = remember(settings.appLanguage, packVersion) {
        val rtlReady = AppLanguages.isRtl(settings.appLanguage) &&
            com.pronotes.app.data.LanguagePackManager.isInstalled(context, settings.appLanguage)
        if (rtlReady) LayoutDirection.Rtl else LayoutDirection.Ltr
    }
    val activeScheme = if (dark) darkScheme else light
    CompositionLocalProvider(
        LocalNatural provides natural,
        LocalTitleGradient provides (if (minimalMono) null else gradient),
        LocalColorfulUiText provides (if (minimalMono) false else settings.colorfulUiText),
        LocalMotionStyle provides effectiveMotion,
        LocalCornerRoundness provides cornerDp,
        LocalPerformanceMode provides perf,
        LocalUiColorScheme provides uiScheme,
        LocalLiveBlur provides settings.liveBlur,
        LocalTintPhotos provides settings.tintPhotos,
        LocalScrollStacking provides settings.scrollStacking,
        LocalClassicAppearance provides settings.classicAppearance,
        LocalWorkspaceDarkScheme provides darkScheme,
        LocalReduceEffects provides settings.reduceEffects,
        LocalReduceMotion provides reduceMotion,
        LocalIosBottomNavBarExperimental provides settings.iosBottomNavBarExperimental,
        LocalMaterial3Expressive provides expressive,
        LocalStudioPrismUi provides studioPrism,
        LocalScrollRevealExperimental provides settings.scrollRevealExperimental,
        LocalAppStrings provides appStrings,
        LocalAppLanguage provides appLanguageOpt,
        LocalLayoutDirection provides layoutDirection,
        LocalHapticsEnabled provides settings.haptics,
    ) {
        androidx.compose.material3.MaterialTheme(
            colorScheme = activeScheme,
            typography = typography,
            shapes = shapes,
            content = {
                CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides activeScheme.onSurface) { content() }
            },
        )
    }
}

@Composable
fun GradientTitle(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) {
    val g = LocalTitleGradient.current
    if (g != null) {
        AnimatedGradientText(
            text = text,
            style = style,
            modifier = modifier,
            colors = g,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            durationMs = 3600,
            pulseAlpha = false,
        )
    } else {
        Text(
            text,
            modifier = modifier,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = style.copy(color = MaterialTheme.colorScheme.onBackground),
        )
    }
}

@Composable
fun GradientText(text: String, style: TextStyle = MaterialTheme.typography.bodyMedium, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    val g = LocalTitleGradient.current
    if (g != null) {
        AnimatedGradientText(
            text = text,
            style = style,
            modifier = modifier,
            colors = g,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            durationMs = 4000,
            pulseAlpha = false,
        )
    } else {
        Text(
            text,
            modifier = modifier,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = style,
        )
    }
}

/** A shared backdrop for library, settings and reading surfaces. */
@Composable
internal fun workspaceBackground(base: Color = MaterialTheme.colorScheme.background): Brush {
    val scheme = MaterialTheme.colorScheme
    val dark = base.luminance() < 0.45f
    val stops = when {
        LocalNatural.current && !dark -> listOf(Color(0xFFFFF2CE), base, Color(0xFFE3F6EB))
        dark && LocalUiColorScheme.current == UiColorScheme.MINIMAL_DARK -> listOf(
            Color(0xFF000000),
            Color(0xFF070709),
            Color(0xFF000000),
        )
        dark && LocalUiColorScheme.current == UiColorScheme.COLORFUL -> listOf(
            lerp(Color(0xFF040508), scheme.primary, 0.08f),
            Color(0xFF05060A),
            lerp(Color(0xFF040508), scheme.secondary, 0.06f),
            Color(0xFF030406),
        )
        dark -> listOf(
            Color(0xFF040508),
            lerp(Color(0xFF05060A), scheme.primary, 0.035f),
            Color(0xFF040508),
        )
        LocalUiColorScheme.current == UiColorScheme.COLORFUL -> listOf(
            Color(0xFFFFFFFF),
            lerp(Color(0xFFFAFBFD), scheme.primaryContainer, 0.22f),
            lerp(Color(0xFFF6F8FD), scheme.secondaryContainer, 0.18f),
            lerp(Color(0xFFF1F5FC), scheme.tertiaryContainer, 0.16f),
        )
        else -> listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFAFBFD),
            Color(0xFFF3F6FC),
            Color(0xFFECF1FA),
        )
    }
    return Brush.verticalGradient(stops)
}

/**
 * Custom user wallpaper rendered softly behind outer screens (Documents, Settings, Reader Hub)
 * without ever altering notebook pages or ink.
 */
@Composable
fun WorkspaceBackdropWallpaper(
    modifier: Modifier = Modifier,
    paused: Boolean = false,
) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore.get(context) }
    val bgSpec by remember(store) {
        store.select { it.workspaceBgImage to it.workspaceBgOpacity }
    }.collectAsStateWithLifecycle(initialValue = remember(store) { store.settings.value.let { it.workspaceBgImage to it.workspaceBgOpacity } })
    val path = bgSpec.first
    val opacity = bgSpec.second.coerceIn(0.1f, 0.85f)
    if (path.isBlank()) {
        // WorkspaceGlow renders the clean, seamless ambient backdrop without double-layering seams.
        return
    }
    val isVideo = remember(path) {
        val lower = path.lowercase()
        lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".mkv") || lower.endsWith(".mov")
    }
    if (isVideo) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                android.widget.VideoView(ctx).apply {
                    setVideoPath(path)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        mp.setVolume(0f, 0f)
                        if (!paused) start()
                    }
                }
            },
            update = { view ->
                if (paused) {
                    if (view.isPlaying) view.pause()
                } else if (!view.isPlaying) {
                    runCatching { view.start() }
                }
            },
            modifier = modifier.alpha(opacity),
        )
        return
    }

    val bitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, path) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val f = java.io.File(path)
                if (!f.exists()) return@runCatching null
                val maxDim = 3840
                val bmp: android.graphics.Bitmap? = if (android.os.Build.VERSION.SDK_INT >= 28) {
                    runCatching {
                        val src = android.graphics.ImageDecoder.createSource(f)
                        android.graphics.ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = false
                            val longest = maxOf(info.size.width, info.size.height)
                            if (longest > maxDim) {
                                val sc = maxDim.toFloat() / longest.toFloat()
                                decoder.setTargetSize(
                                    (info.size.width * sc).toInt().coerceAtLeast(1),
                                    (info.size.height * sc).toInt().coerceAtLeast(1),
                                )
                            }
                        }
                    }.getOrNull()
                } else {
                    null
                } ?: run {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(f.absolutePath, bounds)
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) sample *= 2
                    val opts = android.graphics.BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                    }
                    val raw = android.graphics.BitmapFactory.decodeFile(f.absolutePath, opts) ?: return@runCatching null
                    val orient = runCatching {
                        android.media.ExifInterface(f.absolutePath).getAttributeInt(
                            android.media.ExifInterface.TAG_ORIENTATION,
                            android.media.ExifInterface.ORIENTATION_NORMAL,
                        )
                    }.getOrDefault(android.media.ExifInterface.ORIENTATION_NORMAL)
                    val matrix = android.graphics.Matrix()
                    when (orient) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                        android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                        android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                        android.media.ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
                        android.media.ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
                    }
                    if (!matrix.isIdentity) {
                        runCatching { android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true) }
                            .getOrNull()?.also { if (it !== raw) raw.recycle() } ?: raw
                    } else raw
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
    }
    val bmp = bitmap ?: return
    val photoModifier = if (!LocalTintPhotos.current) modifier else modifier.drawWithCache {
        val wash = Brush.linearGradient(listOf(Color(0x55FFD94D), Color(0x22FF92B3), Color(0x804497FF)))
        onDrawWithContent {
            drawContent()
            drawRect(wash)
        }
    }
    androidx.compose.foundation.Image(
        bitmap = bmp,
        contentDescription = null,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        alpha = opacity,
        modifier = photoModifier,
    )
}
