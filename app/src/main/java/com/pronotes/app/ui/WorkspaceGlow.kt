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
    val dark = scheme.background.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current

    // Continuous phase state that freezes seamlessly in place when paused (no glitch/snap on scroll).
    val phaseState = remember { mutableFloatStateOf(0.14f) }
    val animate = !reduceMotion && !reduceEffects && !paused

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

    val baseFill = remember(scheme.background, dark) {
        if (dark) {
            // Deep obsidian black base with almost imperceptible tonal depth
            Brush.verticalGradient(
                0.00f to Color(0xFF040508),
                0.52f to Color(0xFF06070B),
                1.00f to Color(0xFF030406),
            )
        } else {
            val bg = scheme.background
            Brush.verticalGradient(
                0.00f to bg,
                0.55f to lerp(bg, Color.White, 0.14f),
                1.00f to bg,
            )
        }
    }

    val orbs = remember(accentPrimary, accentSecondary, dark, k) {
        val cPrimary = if (dark) lerp(accentPrimary, Color(0xFF2563EB), 0.35f) else lerp(accentPrimary, Color(0xFF3B82F6), 0.35f)
        val cIndigo = if (dark) Color(0xFF5B3CE6) else Color(0xFF7C3AED)
        val cCyan = if (dark) Color(0xFF0EA5E9) else Color(0xFF06B6D4)
        listOf(
            // Subtle upper-left sapphire whisper
            GlowOrbSpec(
                baseX = 0.14f, baseY = 0.10f,
                ampX = 0.055f, ampY = 0.045f,
                freqX = 1f, freqY = 1f, phaseOff = 0.25f,
                radiusFactor = 0.62f, useMinDim = false, breatheAmp = 0.045f,
                color = cPrimary, coreAlpha = (if (dark) 0.125f else 0.095f) * k,
            ),
            // Subtle lower-right deep violet-indigo aura
            GlowOrbSpec(
                baseX = 0.88f, baseY = 0.84f,
                ampX = 0.06f, ampY = 0.05f,
                freqX = 1f, freqY = 2f, phaseOff = 2.40f,
                radiusFactor = 0.66f, useMinDim = false, breatheAmp = 0.05f,
                color = cIndigo, coreAlpha = (if (dark) 0.105f else 0.08f) * k,
            ),
            // Whisper-light top-right cool cyan rim glow
            GlowOrbSpec(
                baseX = 0.86f, baseY = 0.16f,
                ampX = 0.045f, ampY = 0.045f,
                freqX = 2f, freqY = 1f, phaseOff = 4.30f,
                radiusFactor = 0.50f, useMinDim = true, breatheAmp = 0.04f,
                color = cCyan, coreAlpha = (if (dark) 0.075f else 0.065f) * k,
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
                // Smooth 7-stop cubic-eased radial falloff prevents banding & harsh circle rings on OLED.
                val cachedOrbs = orbs.map { spec ->
                    val r = ((if (spec.useMinDim) minDim else maxDim) * spec.radiusFactor).coerceAtLeast(48f)
                    val a = spec.coreAlpha.coerceIn(0f, 0.22f)
                    val brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to spec.color.copy(alpha = a),
                            0.18f to spec.color.copy(alpha = a * 0.76f),
                            0.36f to spec.color.copy(alpha = a * 0.46f),
                            0.55f to spec.color.copy(alpha = a * 0.22f),
                            0.74f to spec.color.copy(alpha = a * 0.08f),
                            0.89f to spec.color.copy(alpha = a * 0.02f),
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
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    paused: Boolean = false,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        WorkspaceGlow(intensity = intensity, paused = paused)
        content()
    }
}
