package com.pronotes.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class GlowOrbSpec(
    val baseX: Float,
    val baseY: Float,
    val ampX: Float,
    val ampY: Float,
    val freqX: Float,
    val freqY: Float,
    val phaseOff: Float,
    val radiusFactor: Float,
    val useMinDim: Boolean,
    val breatheAmp: Float,
    val color: Color,
    val coreAlpha: Float,
)

/**
 * Silky 120Hz deep-black atmospheric backdrop with ultra-subtle, non-banding ambient glow.
 *
 * Key engineering details:
 * - Preserves exact phase across pauses (scrolling, modals, sidebar) so the glow NEVER snaps or jumps.
 * - Reads phase exclusively inside `onDrawBehind` (zero per-frame Compose recompositions).
 * - Uses 7-stop cubic-eased radial falloffs on a deep obsidian base (`#040508`) so dark mode
 *   stays mostly deep black with a refined, subtle glow rather than washed-out blobs or hard rings.
 */
@Composable
fun WorkspaceGlow(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    paused: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val studioPrism = LocalStudioPrismUi.current
    val minimalMono = !studioPrism && LocalUiColorScheme.current == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK
    val dark = scheme.background.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current

    // Continuous phase state that freezes seamlessly in place when paused (no glitch/snap on scroll).
    val phaseState = remember { mutableFloatStateOf(0.14f) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val lifecycleState = lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isRobolectric = remember { android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    val animate = !reduceMotion && !reduceEffects && !paused && !isRobolectric &&
        lifecycleState.value == androidx.lifecycle.Lifecycle.State.RESUMED

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var lastNanos = 0L
        val cycleSeconds = 34f
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phaseState.floatValue = (phaseState.floatValue + dtSec / cycleSeconds) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val k = intensity.coerceIn(0.25f, 1.35f) * if (reduceEffects) 0.55f else 1f
    val accentPrimary = scheme.primary
    val accentSecondary = scheme.secondary

    val baseFill = remember(scheme.background, dark, minimalMono, studioPrism) {
        when {
            studioPrism && dark -> Brush.verticalGradient(
                0.00f to Color(0xFF101522),
                0.50f to Color(0xFF151C2D),
                1.00f to Color(0xFF0E1320),
            )
            studioPrism -> Brush.verticalGradient(
                0.00f to Color(0xFFFFFFFF),
                0.38f to Color(0xFFFCFDFE),
                0.76f to Color(0xFFF4F7FD),
                1.00f to Color(0xFFECEFF9),
            )
            minimalMono && dark -> Brush.verticalGradient(
                0.00f to Color(0xFF0A0B0E),
                0.55f to Color(0xFF121318),
                1.00f to Color(0xFF0A0B0E),
            )
            dark -> {
                Brush.verticalGradient(
                    0.00f to Color(0xFF10141F),
                    0.50f to Color(0xFF151A28),
                    1.00f to Color(0xFF0D111B),
                )
            }
            else -> {
                Brush.verticalGradient(
                    0.00f to Color(0xFFFFFFFF),
                    0.44f to Color(0xFFFAFBFD),
                    0.82f to Color(0xFFF2F5FB),
                    1.00f to Color(0xFFEAEEF8),
                )
            }
        }
    }

    val orbs = remember(accentPrimary, accentSecondary, dark, k, minimalMono, studioPrism) {
        if (studioPrism) {
            return@remember listOf(
                // 1. Airy ice-blue & periwinkle whisper (top-left)
                GlowOrbSpec(
                    baseX = 0.14f, baseY = 0.08f,
                    ampX = 0.045f, ampY = 0.035f,
                    freqX = 1f, freqY = 1f, phaseOff = 0.2f,
                    radiusFactor = 0.76f, useMinDim = false, breatheAmp = 0.04f,
                    color = if (dark) StudioPrism.cobalt(true) else Color(0xFF93C5FD),
                    coreAlpha = (if (dark) 0.16f else 0.14f) * k,
                ),
                // 2. Soft sunlit pearl-lavender sheen (upper-right)
                GlowOrbSpec(
                    baseX = 0.88f, baseY = 0.16f,
                    ampX = 0.04f, ampY = 0.04f,
                    freqX = 1f, freqY = 1f, phaseOff = 1.9f,
                    radiusFactor = 0.68f, useMinDim = false, breatheAmp = 0.035f,
                    color = if (dark) lerp(StudioPrism.periwinkle(true), StudioPrism.coral(true), 0.35f) else Color(0xFFD8B4FE),
                    coreAlpha = (if (dark) 0.14f else 0.11f) * k,
                ),
                // 3. Pure alabaster-sky luminous wash (mid-left)
                GlowOrbSpec(
                    baseX = 0.20f, baseY = 0.54f,
                    ampX = 0.05f, ampY = 0.04f,
                    freqX = 1f, freqY = 2f, phaseOff = 3.5f,
                    radiusFactor = 0.60f, useMinDim = true, breatheAmp = 0.035f,
                    color = if (dark) StudioPrism.sky(true) else Color(0xFFBAE6FD),
                    coreAlpha = (if (dark) 0.12f else 0.10f) * k,
                ),
                // 4. Warm champagne-blush whisper (bottom-right)
                GlowOrbSpec(
                    baseX = 0.80f, baseY = 0.86f,
                    ampX = 0.05f, ampY = 0.035f,
                    freqX = 2f, freqY = 1f, phaseOff = 5.1f,
                    radiusFactor = 0.64f, useMinDim = false, breatheAmp = 0.04f,
                    color = if (dark) lerp(StudioPrism.emerald(true), StudioPrism.amber(true), 0.42f) else Color(0xFFFFCE9C),
                    coreAlpha = (if (dark) 0.13f else 0.10f) * k,
                ),
            )
        }
        val cSapphire = when {
            minimalMono -> Color(0xFF27272A)
            dark -> lerp(accentPrimary, Color(0xFF2563EB), 0.35f)
            else -> lerp(accentPrimary, Color(0xFF3B82F6), 0.35f)
        }
        val cViolet = if (minimalMono) Color(0xFF18181B) else if (dark) Color(0xFF7C3AED) else Color(0xFF8B5CF6)
        val cCyan = if (minimalMono) Color(0xFF27272A) else if (dark) Color(0xFF06B6D4) else Color(0xFF0EA5E9)
        val cRose = if (minimalMono) Color(0xFFEF4444) else if (dark) Color(0xFFDB2777) else Color(0xFFEC4899)
        val cEmerald = if (minimalMono) Color(0xFF3F3F46) else if (dark) Color(0xFF10B981) else Color(0xFF14B8A6)
        val alphaBoost = if (minimalMono) 0.38f else 1f
        listOf(
            // 1. Upper-left sapphire blue ambient glow
            GlowOrbSpec(
                baseX = 0.18f, baseY = 0.14f,
                ampX = 0.06f, ampY = 0.05f,
                freqX = 1f, freqY = 1f, phaseOff = 0.25f,
                radiusFactor = 0.68f, useMinDim = false, breatheAmp = 0.055f,
                color = cSapphire, coreAlpha = (if (dark) 0.22f else 0.14f) * k * alphaBoost,
            ),
            // 2. Upper-right luminous violet-indigo wash
            GlowOrbSpec(
                baseX = 0.84f, baseY = 0.22f,
                ampX = 0.055f, ampY = 0.05f,
                freqX = 2f, freqY = 1f, phaseOff = 1.85f,
                radiusFactor = 0.62f, useMinDim = false, breatheAmp = 0.05f,
                color = cViolet, coreAlpha = (if (dark) 0.19f else 0.12f) * k * alphaBoost,
            ),
            // 3. Center-left cool cyan-teal glow across mid screen
            GlowOrbSpec(
                baseX = 0.28f, baseY = 0.54f,
                ampX = 0.07f, ampY = 0.055f,
                freqX = 1f, freqY = 2f, phaseOff = 3.40f,
                radiusFactor = 0.58f, useMinDim = true, breatheAmp = 0.05f,
                color = cCyan, coreAlpha = (if (dark) 0.16f else 0.10f) * k,
            ),
            // 4. Center-right soft rose-magenta whisper glow
            GlowOrbSpec(
                baseX = 0.76f, baseY = 0.62f,
                ampX = 0.06f, ampY = 0.055f,
                freqX = 1f, freqY = 1f, phaseOff = 4.90f,
                radiusFactor = 0.56f, useMinDim = true, breatheAmp = 0.045f,
                color = cRose, coreAlpha = (if (dark) 0.145f else 0.095f) * k,
            ),
            // 5. Lower-center emerald-indigo atmospheric bloom
            GlowOrbSpec(
                baseX = 0.48f, baseY = 0.88f,
                ampX = 0.075f, ampY = 0.045f,
                freqX = 2f, freqY = 1f, phaseOff = 5.65f,
                radiusFactor = 0.64f, useMinDim = false, breatheAmp = 0.05f,
                color = lerp(cEmerald, cSapphire, 0.45f), coreAlpha = (if (dark) 0.175f else 0.11f) * k,
            ),
        )
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .background(baseFill)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h).coerceAtLeast(1f)
                val maxDim = maxOf(w, h).coerceAtLeast(1f)
                // Smooth 7-stop cubic-eased radial falloff prevents banding & harsh rings on OLED.
                val cachedOrbs = orbs.map { spec ->
                    val r = ((if (spec.useMinDim) minDim else maxDim) * spec.radiusFactor).coerceAtLeast(64f)
                    val a = spec.coreAlpha.coerceIn(0f, 0.28f)
                    val brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to spec.color.copy(alpha = a),
                            0.18f to spec.color.copy(alpha = a * 0.78f),
                            0.36f to spec.color.copy(alpha = a * 0.50f),
                            0.55f to spec.color.copy(alpha = a * 0.25f),
                            0.74f to spec.color.copy(alpha = a * 0.09f),
                            0.89f to spec.color.copy(alpha = a * 0.025f),
                            1.00f to Color.Transparent,
                        ),
                        center = Offset.Zero,
                        radius = r,
                    )
                    Triple(spec, r, brush)
                }
                onDrawBehind {
                    if (w <= 0f || h <= 0f) return@onDrawBehind
                    val phase = phaseState.floatValue
                    val tau = (phase * 2.0 * PI).toFloat()
                    for ((spec, r, outerBrush) in cachedOrbs) {
                        val cx = w * (spec.baseX + spec.ampX * sin(tau * spec.freqX + spec.phaseOff))
                        val cy = h * (spec.baseY + spec.ampY * cos(tau * spec.freqY + spec.phaseOff * 0.72f))
                        val breathe = 1f + spec.breatheAmp * sin(tau * 2f + spec.phaseOff * 1.25f)
                        withTransform({
                            translate(left = cx, top = cy)
                            scale(scaleX = breathe, scaleY = breathe, pivot = Offset.Zero)
                        }) {
                            drawCircle(brush = outerBrush, radius = r, center = Offset.Zero)
                        }
                    }
                }
            },
    )
}

/** Convenience container that layers [WorkspaceGlow] behind full-screen workspace content. */
@Composable
fun GlowingWorkspace(
    documentPaper: Boolean = false,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    paused: Boolean = false,
    scrolling: () -> Boolean = { false },
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val natural = LocalNatural.current
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        if (documentPaper || natural) {
            val paper = when {
                natural && isDark -> Color(0xFF000000)
                natural -> MaterialTheme.colorScheme.background
                isDark -> Color(0xFF090A10)
                else -> Color.White
            }
            androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache {
                // Anchor washes to the edges, leaving the reading area pure paper white (or pure black at night).
                val edge = size.minDimension.coerceAtLeast(1f)
                fun bloom(x: Float, y: Float, radius: Float, tint: Color): Pair<Brush, androidx.compose.ui.geometry.Rect> {
                    val center = Offset(size.width * x, size.height * y)
                    val r = radius * edge
                    val brush = Brush.radialGradient(
                        0f to tint, .48f to tint.copy(alpha = tint.alpha * .42f),
                        1f to tint.copy(alpha = 0f),
                        center = center, radius = r,
                    )
                    return brush to androidx.compose.ui.geometry.Rect(
                        maxOf(0f, center.x - r), maxOf(0f, center.y - r),
                        minOf(size.width, center.x + r), minOf(size.height, center.y + r),
                    )
                }
                val corners = when {
                    natural && isDark -> listOf(
                        bloom(0f, 0f, .52f, NaturalPalette.sunshine.copy(alpha = .24f)),
                        bloom(1f, 0f, .50f, NaturalPalette.orange.copy(alpha = .22f)),
                        bloom(0f, 1f, .52f, NaturalPalette.mint.copy(alpha = .26f)),
                        bloom(1f, 1f, .40f, NaturalPalette.green.copy(alpha = .18f)),
                    )
                    natural -> listOf(
                        bloom(0f, 0f, .58f, Color(0x90FFCC26)),
                        bloom(1f, 0f, .58f, NaturalPalette.orange.copy(alpha = .72f)),
                        bloom(0f, 1f, .56f, NaturalPalette.green.copy(alpha = .84f)),
                        bloom(1f, 1f, .36f, Color(0x50ACABFF)),
                        bloom(1f, .52f, if (documentPaper) .66f else .38f, if (documentPaper) Color(0x994597FF) else Color(0x3875B9FF)),
                    )
                    else -> listOf(
                        bloom(0f, 0f, .44f, Color(0x5567ACFF)),
                        bloom(1f, .52f, .62f, Color(0x774597FF)),
                        bloom(1f, 0f, .28f, Color(0x258C70FD)),
                        bloom(0f, 1f, .25f, Color(0x2060CDBE)),
                        bloom(1f, 1f, .36f, Color(0x38FFAA66)),
                    )
                }
                onDrawBehind {
                    drawRect(paper)
                    corners.forEach { (brush, bounds) -> drawRect(brush, bounds.topLeft, bounds.size) }
                }
            })
        } else {
            ScrollAwareGlow(intensity, paused, scrolling)
        }
        ScrollAwareWallpaper(paused, scrolling)
        content()
    }
}

// Read scroll state here so the library and reader content can skip recomposition.
@Composable
internal fun ScrollAwareGlow(intensity: Float, paused: Boolean, scrolling: () -> Boolean) {
    WorkspaceGlow(intensity = intensity, paused = paused || scrolling())
}

@Composable
private fun ScrollAwareWallpaper(paused: Boolean, scrolling: () -> Boolean) {
    WorkspaceBackdropWallpaper(Modifier.fillMaxSize(), paused = paused || scrolling())
}