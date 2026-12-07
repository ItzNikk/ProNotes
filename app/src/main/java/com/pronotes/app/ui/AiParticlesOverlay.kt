package com.pronotes.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarParticle(
    val x: Float,
    val y: Float,
    val r: Float,
    val phase: Float,
    val baseAlpha: Float,
)

private val AiBorderPalette = listOf(
    Color(0xFF38BDF8),
    Color(0xFF818CF8),
    Color(0xFFF472B6),
    Color(0xFF34D399),
    Color(0xFF38BDF8),
)

/**
 * Soft violet task lighting with a slow shimmer over the current surface.
 * Zero recompositions and zero per-frame Shader allocations for 120Hz/144Hz fluidity.
 */
@Composable
fun AiParticlesOverlay(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    if (LocalReduceMotion.current || LocalReduceEffects.current) return
    val infinite = rememberInfiniteTransition(label = "aiParticles")
    val phaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aiParticlePhase",
    )
    val particles = remember {
        val rng = Random(42)
        List(72) {
            StarParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                r = 0.45f + rng.nextFloat() * 0.65f,
                phase = rng.nextFloat() * (PI * 2.0).toFloat(),
                baseAlpha = 0.14f + rng.nextFloat() * 0.34f,
            )
        }
    }
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@drawWithCache onDrawBehind {}
            val a = intensity.coerceIn(0f, 1f)
            val r1 = w * 0.65f
            val r2 = w * 0.78f
            val r3 = w * 0.55f
            val rSweep = w * 0.42f
            val b1 = Brush.radialGradient(
                colors = listOf(Color(0xFF9B5CFA).copy(alpha = 0.34f * a), Color.Transparent),
                center = Offset.Zero,
                radius = r1,
            )
            val b2 = Brush.radialGradient(
                colors = listOf(Color(0xFF6157E8).copy(alpha = 0.30f * a), Color.Transparent),
                center = Offset.Zero,
                radius = r2,
            )
            val b3 = Brush.radialGradient(
                colors = listOf(Color(0xFFD68AFF).copy(alpha = 0.14f * a), Color.Transparent),
                center = Offset.Zero,
                radius = r3,
            )
            val bSweep = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.18f * a), Color.Transparent),
                center = Offset.Zero,
                radius = rSweep,
            )
            val pxRadii = FloatArray(particles.size) { idx -> particles[idx].r.dp.toPx() }
            val pxX = FloatArray(particles.size) { idx -> particles[idx].x * w }
            val pxY = FloatArray(particles.size) { idx -> particles[idx].y * h }

            onDrawBehind {
                val phase = phaseState.value
                val angle = phase * (PI * 2.0).toFloat()

                val c1x = w * (0.24f + 0.08f * cos(angle))
                val c1y = h * (0.42f + 0.06f * sin(angle))
                val c2x = w * (0.74f + 0.08f * sin(angle))
                val c2y = h * (0.56f + 0.06f * cos(angle))
                val c3x = w * (0.50f + 0.06f * sin(angle + 1.5f))
                val c3y = h * (0.30f + 0.06f * cos(angle + 1.1f))

                withTransform({ translate(c2x, c2y) }) { drawCircle(brush = b2, radius = r2, center = Offset.Zero) }
                withTransform({ translate(c1x, c1y) }) { drawCircle(brush = b1, radius = r1, center = Offset.Zero) }
                withTransform({ translate(c3x, c3y) }) { drawCircle(brush = b3, radius = r3, center = Offset.Zero) }

                val sweepX = -0.20f + phase * 1.40f
                val sweepY = 0.50f + 0.18f * sin(angle)
                withTransform({ translate(sweepX * w, sweepY * h) }) {
                    drawCircle(brush = bSweep, radius = rSweep, center = Offset.Zero)
                }

                for (i in particles.indices) {
                    val p = particles[i]
                    val dx = abs(p.x - sweepX)
                    val waveBoost = (1f - (dx / 0.26f).coerceIn(0f, 1f))
                    val twinkle = 0.75f + 0.25f * sin(angle + p.phase)
                    val alpha = ((p.baseAlpha + waveBoost * 0.72f) * twinkle * a).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = pxRadii[i],
                        center = Offset(pxX[i], pxY[i]),
                    )
                }
            }
        },
    )
}

/**
 * Animated multi-color aurora border for AI-active cards and sheets.
 * Zero recompositions and zero per-frame Brush allocations (GPU-translated outline).
 */
@Composable
fun Modifier.aiAuroraBorder(
    active: Boolean,
    shape: Shape = RoundedCornerShape(18.dp),
    width: Dp = 1.6.dp,
): Modifier {
    if (!active) return this.clip(shape)
    val infinite = rememberInfiniteTransition(label = "aiBorder")
    val shiftState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aiBorderShift",
    )
    return this
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val stroke = Stroke(width = width.toPx())
            val brush = Brush.linearGradient(
                colors = AiBorderPalette,
                start = Offset.Zero,
                end = Offset(520f, 520f),
                tileMode = TileMode.Mirror,
            )
            onDrawWithContent {
                drawContent()
                val offset = shiftState.value * 520f
                withTransform({ translate(left = -offset * 0.25f, top = 0f) }) {
                    drawOutline(outline = outline, brush = brush, style = stroke)
                }
            }
        }
}
