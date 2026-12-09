package com.pronotes.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.AccentColor

/**
 * CompositionLocal toggling the experimental "Studio Prism" whole-app UI refresh.
 *
 * Inspired by Google's AI-era visual identity:
 * - Calm 60/30/10 neutral canvases paired with luminous spectral "energy" cues
 * - Editorial serif headlines mixed cleanly with crisp humanist sans-serif controls & tabular numbers
 * - Playful yet professional jewel-tone color coding across Library, Editor, Reader, and Settings
 * - Calmer, connected motion with neighbor wave bounce disabled
 */
val LocalStudioPrismUi = compositionLocalOf { false }

@Immutable
object StudioPrism {
    // 10% curated spectral accents (Light / Dark optically balanced pairs)
    val CobaltLight = Color(0xFF2B6EF2)
    val CobaltDark = Color(0xFF70A4FF)

    val PeriwinkleLight = Color(0xFF6B5CFF)
    val PeriwinkleDark = Color(0xFFA799FF)

    val SkyLight = Color(0xFF0284C7)
    val SkyDark = Color(0xFF56D4F5)

    val AmberLight = Color(0xFFD97706)
    val AmberDark = Color(0xFFFCD34D)

    val EmeraldLight = Color(0xFF059669)
    val EmeraldDark = Color(0xFF34D399)

    val CoralLight = Color(0xFFE11D48)
    val CoralDark = Color(0xFFFB7185)

    val TangerineLight = Color(0xFFEA580C)
    val TangerineDark = Color(0xFFFB923C)

    val BerryLight = Color(0xFFC026D3)
    val BerryDark = Color(0xFFE879F9)

    val MintLight = Color(0xFF0D9488)
    val MintDark = Color(0xFF2DD4BF)

    // 60% Neutral Canvas + 30% Structural Surfaces
    val LightCanvas = Color(0xFFF7F6FB)
    val LightSurface = Color(0xFFFFFFFF)
    val LightContainer = Color(0xFFF0EEF8)
    val LightContainerHigh = Color(0xFFFAF9FE)
    val LightOutline = Color(0xFFDCD8EC)
    val LightInk = Color(0xFF151624)
    val LightInkMuted = Color(0xFF5A5E75)

    val DarkCanvas = Color(0xFF0B0C14)
    val DarkSurface = Color(0xFF141624)
    val DarkContainer = Color(0xFF1C1F32)
    val DarkContainerHigh = Color(0xFF23273E)
    val DarkOutline = Color(0xFF303654)
    val DarkInk = Color(0xFFF5F5FC)
    val DarkInkMuted = Color(0xFFA7AEC8)

    fun cobalt(dark: Boolean): Color = if (dark) CobaltDark else CobaltLight
    fun periwinkle(dark: Boolean): Color = if (dark) PeriwinkleDark else PeriwinkleLight
    fun sky(dark: Boolean): Color = if (dark) SkyDark else SkyLight
    fun amber(dark: Boolean): Color = if (dark) AmberDark else AmberLight
    fun emerald(dark: Boolean): Color = if (dark) EmeraldDark else EmeraldLight
    fun coral(dark: Boolean): Color = if (dark) CoralDark else CoralLight
    fun tangerine(dark: Boolean): Color = if (dark) TangerineDark else TangerineLight
    fun berry(dark: Boolean): Color = if (dark) BerryDark else BerryLight
    fun mint(dark: Boolean): Color = if (dark) MintDark else MintLight

    /** Signature multi-spectrum jewel strip (not just blue!) used across borders, docks, and highlights. */
    fun energyColors(dark: Boolean): List<Color> = if (dark) {
        listOf(CoralDark, TangerineDark, AmberDark, EmeraldDark, SkyDark, PeriwinkleDark)
    } else {
        listOf(CoralLight, TangerineLight, AmberLight, EmeraldLight, SkyLight, PeriwinkleLight)
    }

    /** Playful 6-color cycle for dropdown icon badges, tags, and interactive cards. */
    fun paletteCycle(dark: Boolean): List<Color> = if (dark) {
        listOf(TangerineDark, BerryDark, MintDark, PeriwinkleDark, AmberDark, CoralDark)
    } else {
        listOf(TangerineLight, BerryLight, MintLight, PeriwinkleLight, AmberLight, CoralLight)
    }

    fun accentAt(index: Int, dark: Boolean): Color {
        val list = paletteCycle(dark)
        return list[Math.floorMod(index, list.size)]
    }

    /** Luminous multi-hue horizontal spectral gradient for Studio Prism borders & accent handles. */
    fun spectralBorderBrush(dark: Boolean, alpha: Float = 0.5f): Brush =
        Brush.horizontalGradient(energyColors(dark).map { it.copy(alpha = alpha) })

    /** Playful multi-hue editorial title gradient: warm plum-berry through periwinkle to tangerine/sky. */
    fun titleGradient(dark: Boolean, primary: Color): List<Color> = if (dark) {
        listOf(
            Color(0xFFFFD6E7),
            Color(0xFFC4B5FD),
            Color(0xFF7DD3FC),
            Color(0xFFFDE68A),
        )
    } else {
        listOf(
            Color(0xFFBE185D),
            Color(0xFF6D28D9),
            lerp(primary, SkyLight, 0.35f),
            Color(0xFFD97706),
        )
    }

    /** Sleek sculptural high-contrast solid surface for floating '+' and primary circular buttons. */
    fun sculpturalFabContainer(dark: Boolean): Color = if (dark) DarkInk else LightInk

    fun sculpturalFabContent(dark: Boolean): Color = if (dark) DarkCanvas else Color.White

    fun sculpturalFabBorder(dark: Boolean): Color =
        if (dark) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f)

    /** Vibrant warm studio orange for the primary floating '+' FAB and high-intent Studio Prism CTAs. */
    fun orangeFabContainer(dark: Boolean): Color = if (dark) Color(0xFFFF7A29) else Color(0xFFFF6614)

    fun orangeFabContent(dark: Boolean): Color = Color.White

    fun orangeFabBorder(dark: Boolean): Color =
        if (dark) Color(0xFFFFC194).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.34f)

    fun orangeFabGlow(dark: Boolean): Color =
        if (dark) Color(0xFFFF7A29).copy(alpha = 0.56f) else Color(0xFFFF6614).copy(alpha = 0.42f)

    /** Vibrant multi-color gradient brush retained for legacy/accent highlights. */
    fun fabGradientBrush(dark: Boolean): Brush = Brush.linearGradient(
        colors = if (dark) {
            listOf(CoralDark, BerryDark, PeriwinkleDark)
        } else {
            listOf(CoralLight, BerryLight, PeriwinkleLight)
        },
    )

    /** Subtle translucent spectral border brush for floating chrome & active containers. */
    fun energyBorderBrush(dark: Boolean, alpha: Float = if (dark) 0.52f else 0.44f): Brush =
        Brush.linearGradient(
            colors = energyColors(dark).map { it.copy(alpha = alpha) },
        )

    /** Soft top-edge sheen for floating frosted glass docks and sheets. */
    fun chromeSheenBrush(dark: Boolean): Brush = Brush.horizontalGradient(
        colors = listOf(
            coral(dark).copy(alpha = if (dark) 0.22f else 0.16f),
            tangerine(dark).copy(alpha = if (dark) 0.18f else 0.13f),
            berry(dark).copy(alpha = if (dark) 0.20f else 0.14f),
            mint(dark).copy(alpha = if (dark) 0.18f else 0.13f),
            sky(dark).copy(alpha = if (dark) 0.18f else 0.13f),
        ),
    )

    /**
     * Google AI-era luminous energy aura border: calm periwinkle -> electric sky -> warm coral -> soft mint.
     * Used sparingly on high-focus floating surfaces (Quick Actions, ink cycle HUD, active morphs)
     * so calm frosted surfaces carry quiet luminous energy without noisy clutter.
     */
    fun aiEnergyAuraBrush(dark: Boolean, alpha: Float = if (dark) 0.72f else 0.56f): Brush =
        Brush.linearGradient(
            colors = if (dark) {
                listOf(
                    PeriwinkleDark.copy(alpha = alpha),
                    SkyDark.copy(alpha = alpha * 0.95f),
                    CoralDark.copy(alpha = alpha * 0.88f),
                    MintDark.copy(alpha = alpha * 0.90f),
                )
            } else {
                listOf(
                    PeriwinkleLight.copy(alpha = alpha),
                    SkyLight.copy(alpha = alpha * 0.92f),
                    CoralLight.copy(alpha = alpha * 0.85f),
                    MintLight.copy(alpha = alpha * 0.88f),
                )
            },
        )

    /** Soft luminous surface wash echoing Google's translucent AI-era layering over porcelain/obsidian glass. */
    fun aiAmbientSurfaceWash(dark: Boolean, accent: Color): Brush = Brush.linearGradient(
        colors = if (dark) {
            listOf(
                lerp(DarkSurface, accent, 0.14f).copy(alpha = 0.97f),
                DarkSurface.copy(alpha = 0.97f),
                lerp(DarkSurface, PeriwinkleDark, 0.10f).copy(alpha = 0.97f),
            )
        } else {
            listOf(
                lerp(LightSurface, accent, 0.09f).copy(alpha = 0.98f),
                LightSurface.copy(alpha = 0.98f),
                lerp(LightSurface, SkyLight, 0.06f).copy(alpha = 0.98f),
            )
        },
    )

    /** Google Material 3 Expressive tactile spring for floating chrome and morphing controls. */
    fun expressiveFloatSpring(): SpringSpec<Float> =
        spring(dampingRatio = 0.74f, stiffness = 480f)

    /** Google Material 3 Expressive shape-morph spring for corner radius transitions. */
    fun expressiveDpSpring(): SpringSpec<Dp> =
        spring(dampingRatio = 0.72f, stiffness = 500f)

    /** Contrasting M3 Expressive shape morph: idle circular pill morphs into a sculptural squircle when active. */
    fun morphingCornerDp(selected: Boolean, idleDp: Dp = 24.dp, activeDp: Dp = 15.dp): Dp =
        if (selected) activeDp else idleDp

    fun lightScheme(accent: AccentColor): ColorScheme {
        val seed = if (accent == AccentColor.GRAPHITE) CobaltLight else lerp(CobaltLight, Color(accent.argb), 0.55f)
        return lightColorScheme(
            primary = seed,
            onPrimary = Color.White,
            primaryContainer = lerp(seed, LightSurface, 0.84f),
            onPrimaryContainer = lerp(seed, Color(0xFF0E172A), 0.52f),
            secondary = PeriwinkleLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF2E1E78),
            tertiary = CoralLight,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFE4EC),
            onTertiaryContainer = Color(0xFF6B0F2A),
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightContainer,
            onSurfaceVariant = LightInkMuted,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFBFCFF),
            surfaceContainer = LightContainer,
            surfaceContainerHigh = LightContainerHigh,
            surfaceContainerHighest = Color(0xFFE4EAF7),
            outline = Color(0xFF94A3B8),
            outlineVariant = LightOutline,
            error = Color(0xFFDC2626),
        )
    }

    fun darkScheme(accent: AccentColor): ColorScheme {
        val seed = if (accent == AccentColor.GRAPHITE) CobaltDark else lerp(CobaltDark, Color(accent.argb), 0.42f)
        return darkColorScheme(
            primary = seed,
            onPrimary = Color(0xFF081020),
            primaryContainer = lerp(DarkSurface, seed, 0.28f),
            onPrimaryContainer = Color(0xFFEAF2FF),
            secondary = PeriwinkleDark,
            onSecondary = Color(0xFF140D33),
            secondaryContainer = Color(0xFF252042),
            onSecondaryContainer = Color(0xFFEDE9FE),
            tertiary = CoralDark,
            onTertiary = Color(0xFF3B0818),
            tertiaryContainer = Color(0xFF3A1826),
            onTertiaryContainer = Color(0xFFFFE4EC),
            background = DarkCanvas,
            onBackground = DarkInk,
            surface = DarkSurface,
            onSurface = DarkInk,
            surfaceVariant = DarkContainer,
            onSurfaceVariant = DarkInkMuted,
            surfaceContainerLowest = Color(0xFF080A10),
            surfaceContainerLow = Color(0xFF10131D),
            surfaceContainer = DarkContainer,
            surfaceContainerHigh = DarkContainerHigh,
            surfaceContainerHighest = Color(0xFF2A3148),
            outline = Color(0xFF5D6985),
            outlineVariant = DarkOutline,
            error = Color(0xFFF87171),
        )
    }
}

/**
 * Subtle Nothing-style micro dot-matrix pattern for Studio Prism hero cards and banners.
 * Uses drawWithCache + a single batched drawPoints GPU call for zero per-frame allocations at 120Hz+.
 */
@Composable
fun StudioPrismDotMatrix(
    color: Color,
    modifier: Modifier = Modifier,
    spacingDp: Float = 9f,
    radiusDp: Float = 1.15f,
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val step = spacingDp.dp.toPx().coerceAtLeast(4f)
            val diameter = (radiusDp.dp.toPx().coerceAtLeast(0.8f)) * 2f
            val cols = ((size.width / step).toInt() + 1).coerceAtLeast(0)
            val rows = ((size.height / step).toInt() + 1).coerceAtLeast(0)
            val pts = ArrayList<Offset>(cols * rows)
            var y = step * 0.5f
            while (y < size.height) {
                var x = step * 0.5f
                while (x < size.width) {
                    pts.add(Offset(x, y))
                    x += step
                }
                y += step
            }
            onDrawBehind {
                if (pts.isNotEmpty()) {
                    drawPoints(
                        points = pts,
                        pointMode = androidx.compose.ui.graphics.PointMode.Points,
                        color = color,
                        strokeWidth = diameter,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
            }
        },
    )
}

/**
 * Interactive preview card for Settings -> Look & Feel allowing users to toggle
 * the experimental Studio Prism UI refresh with an immediate miniature visual preview.
 */
@Composable
fun StudioPrismPreviewCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val borderBrush = if (enabled) {
        StudioPrism.energyBorderBrush(dark, alpha = if (dark) 0.78f else 0.65f)
    } else {
        Brush.linearGradient(listOf(scheme.outlineVariant, scheme.outlineVariant))
    }
    val cardFill = if (enabled) {
        if (dark) Color(0xFF161828) else Color(0xFFFFFFFF)
    } else {
        scheme.surfaceContainerLow
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(cardFill)
            .border(width = if (enabled) 1.5.dp else 1.dp, brush = borderBrush, shape = RoundedCornerShape(28.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Miniature luminous energy strip preview with subtle Nothing-style dot matrix
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = if (dark) {
                            listOf(Color(0xFF23162D), Color(0xFF1B1936), Color(0xFF14242C))
                        } else {
                            listOf(Color(0xFFFFF0F5), Color(0xFFF5EEFF), Color(0xFFECFDF7))
                        },
                    ),
                )
                .border(1.dp, StudioPrism.energyBorderBrush(dark, alpha = 0.42f), RoundedCornerShape(20.dp)),
        ) {
            StudioPrismDotMatrix(
                color = (if (dark) Color.White else StudioPrism.BerryLight).copy(alpha = if (dark) 0.08f else 0.07f),
                modifier = Modifier.matchParentSize(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Studio Prism",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            brush = Brush.linearGradient(StudioPrism.titleGradient(dark, StudioPrism.berry(dark))),
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "MIXED FONTS · PLAYFUL COLOR · PLUSH GLASS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = if (dark) StudioPrism.DarkInkMuted else StudioPrism.LightInkMuted,
                        maxLines = 1,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioPrism.energyColors(dark).forEach { dotColor ->
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp),
            ) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(StudioPrism.energyColors(dark)),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height * 0.5f),
                    alpha = if (enabled) 0.94f else 0.58f,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Studio Prism UI (Experimental)",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = if (enabled) FontFamily.Serif else MaterialTheme.typography.titleSmall.fontFamily,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = scheme.onSurface,
                )
                Text(
                    text = "Playful multi-color studio with mixed Serif + Nothing-style Mono fonts, plush rounded chrome, refreshed icons, and calm motion.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(4.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = StudioPrism.berry(dark),
                ),
            )
        }
    }
}

private val DefaultOrangePinkGradientBrush: Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFF7A18),
        Color(0xFFFF5E3A),
        Color(0xFFFF3D8B),
        Color(0xFFEC4899),
    ),
)

/** Vibrant orange-to-pink gradient brush for the Library Folder button border and Studio accents. */
fun orangePinkGradientBrush(alpha: Float = 1f): Brush =
    if (alpha >= 0.999f) DefaultOrangePinkGradientBrush else Brush.linearGradient(
        colors = listOf(
            Color(0xFFFF7A18).copy(alpha = alpha),
            Color(0xFFFF5E3A).copy(alpha = alpha),
            Color(0xFFFF3D8B).copy(alpha = alpha),
            Color(0xFFEC4899).copy(alpha = alpha),
        ),
    )

/**
 * Subtle thin looping spectral horizon aurora wave backdrop inspired by the luminous
 * cobalt + rainbow horizon crest pattern.
 *
 * High-refresh-rate (120Hz/144Hz) optimized:
 * - Zero Compose recompositions per frame (State<Float> values are read strictly in onDrawBehind)
 * - Zero per-frame Shader/Brush/Path allocations (all gradients & reusable Path cached in drawWithCache)
 * - Horizon clipRect avoids shading the upper ~65% of the screen, eliminating full-screen GPU overdraw
 * - Automatically pauses off-screen / when lifecycle is not RESUMED or in Maximum Performance mode
 */
@Composable
fun SpectralHorizonAuroraBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    paused: Boolean = false,
) {
    if (paused) return
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val maxPerf = LocalPerformanceMode.current == com.pronotes.app.data.PerformanceMode.MAXIMUM
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val lifecycleState = lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val animate = !reduceMotion && !maxPerf && lifecycleState.value == androidx.lifecycle.Lifecycle.State.RESUMED

    val transition = if (animate) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "auroraWave")
    } else null

    val phaseState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 12000,
                easing = androidx.compose.animation.core.LinearEasing,
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "auroraPhase",
    )

    val driftState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 16000,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "auroraDriftVal",
    )

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) {
                return@drawWithCache onDrawBehind {}
            }

            val bandH = (h * 0.24f).coerceIn(110f, 340f)
            val baseY = h - bandH * 0.22f
            val clipTop = (h - bandH * 1.85f).coerceAtLeast(0f)
            val gain = intensity.coerceIn(0.25f, 1.8f) * (if (dark) 0.42f else 0.22f)
            val rad = (w * 0.36f).coerceAtLeast(bandH * 1.35f)

            // Pre-build radial glow brushes ONCE centered at Offset.Zero (moved on GPU via translate).
            val glowColors = listOf(
                Color(0xFF3B82F6) to 1.0f,
                Color(0xFFA855F7) to 0.90f,
                Color(0xFFEC4899) to 0.82f,
                Color(0xFFFACC15) to 0.84f,
                Color(0xFF22C55E) to 0.88f,
            )
            val glowBrushes = glowColors.map { (col, weight) ->
                Brush.radialGradient(
                    colors = listOf(
                        col.copy(alpha = (gain * weight * 0.70f).coerceIn(0f, 0.85f)),
                        col.copy(alpha = (gain * weight * 0.20f).coerceIn(0f, 0.42f)),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = rad,
                )
            }

            val ribbonColors = listOf(
                Color(0xFF3B82F6).copy(alpha = (gain * 1.35f).coerceIn(0f, 0.92f)),
                Color(0xFF8B5CF6).copy(alpha = (gain * 1.30f).coerceIn(0f, 0.90f)),
                Color(0xFFEC4899).copy(alpha = (gain * 1.25f).coerceIn(0f, 0.88f)),
                Color(0xFFFACC15).copy(alpha = (gain * 1.28f).coerceIn(0f, 0.90f)),
                Color(0xFF10B981).copy(alpha = (gain * 1.25f).coerceIn(0f, 0.88f)),
                Color(0xFF06B6D4).copy(alpha = (gain * 1.20f).coerceIn(0f, 0.85f)),
            )
            val bloomBrush = Brush.horizontalGradient(
                colors = ribbonColors.map { it.copy(alpha = it.alpha * 0.42f) },
                startX = 0f,
                endX = w,
            )
            val crestBrush = Brush.horizontalGradient(
                colors = ribbonColors,
                startX = 0f,
                endX = w,
            )
            val bloomStroke = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 16.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            val crestStroke = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.4.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            val wavePath = androidx.compose.ui.graphics.Path()
            val xFracs = FloatArray(5)
            val steps = 24
            val amp = bandH * 0.14f

            onDrawBehind {
                val phase = phaseState?.value ?: 0.25f
                val drift = driftState?.value ?: 0.5f
                val cy = h - bandH * (0.14f + 0.14f * drift)

                clipRect(top = clipTop) {
                    xFracs[0] = 0.16f + 0.08f * kotlin.math.sin(phase)
                    xFracs[1] = 0.36f + 0.06f * kotlin.math.cos(phase * 0.8f)
                    xFracs[2] = 0.54f + 0.07f * kotlin.math.sin(phase + 1.3f)
                    xFracs[3] = 0.70f + 0.06f * kotlin.math.cos(phase + 2.1f)
                    xFracs[4] = 0.86f + 0.05f * kotlin.math.sin(phase + 3.0f)
                    for (idx in glowBrushes.indices) {
                        val cx = (w * xFracs[idx]).coerceIn(0f, w)
                        withTransform({
                            translate(left = cx, top = cy)
                        }) {
                            drawCircle(
                                brush = glowBrushes[idx],
                                radius = rad,
                                center = Offset.Zero,
                            )
                        }
                    }

                    wavePath.rewind()
                    for (i in 0..steps) {
                        val frac = i.toFloat() / steps
                        val x = frac * w
                        val y = baseY -
                            kotlin.math.sin(frac * 5.2f + phase) * amp -
                            kotlin.math.cos(frac * 2.8f - phase * 0.7f) * (amp * 0.55f)
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }

                    drawPath(path = wavePath, brush = bloomBrush, style = bloomStroke)
                    drawPath(path = wavePath, brush = crestBrush, style = crestStroke)
                }
            }
        },
    )
}

/**
 * Crisp circular reading progress ring replacing straight bars across Reader Hub & book tiles.
 */
@Composable
fun CircularReadingProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    strokeWidth: Dp = 3.8.dp,
    trackColor: Color = color.copy(alpha = 0.16f),
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    showPercent: Boolean = true,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val pct = (clamped * 100f).toInt().coerceIn(0, 100)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 0.5f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokePx,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                ),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = (clamped * 360f).coerceAtLeast(if (clamped > 0f) 10f else 0f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokePx,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                ),
            )
        }
        if (showPercent) {
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = labelColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Tactile checkbox-style tick selector pill for multi-select tool filters (e.g. Eraser & Lasso targets).
 */
@Composable
fun CheckboxFilterPill(
    checked: Boolean,
    label: String,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(14.dp)
    val bg = if (checked) accent.copy(alpha = if (dark) 0.22f else 0.12f) else scheme.surfaceContainerHigh.copy(alpha = 0.65f)
    val border = if (checked) accent.copy(alpha = if (dark) 0.70f else 0.55f) else scheme.outlineVariant.copy(alpha = 0.50f)

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.1.dp, border, shape)
            .clickable(onClick = onCheckedChange)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (checked) accent else Color.Transparent)
                .border(
                    width = 1.6.dp,
                    color = if (checked) accent else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(5.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Canvas(Modifier.size(11.dp)) {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width * 0.14f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.80f)
                        lineTo(size.width * 0.88f, size.height * 0.22f)
                    }
                    drawPath(
                        path = p,
                        color = Color.White,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 2.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.SemiBold,
            color = if (checked) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

