package com.pronotes.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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

/**
 * Google Photos-style stationary starlight-dust shimmer:
 * particles stay fixed across the blurred screen while a smooth light wave sweeps across them.
 */
@Composable
fun AiParticlesOverlay(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val infinite = rememberInfiniteTransition(label = "aiParticles")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aiParticlePhase",
    )
    val particles = remember {
        val rng = Random(42)
        List(420) {
            StarParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                r = 0.45f + rng.nextFloat() * 0.65f,
                phase = rng.nextFloat() * (PI * 2.0).toFloat(),
                baseAlpha = 0.14f + rng.nextFloat() * 0.34f,
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val a = intensity.coerceIn(0f, 1f)
        val angle = phase * (PI * 2.0).toFloat()

        // Soft multi-color bokeh glows beneath the stationary dust
        val c1 = Offset(w * (0.24f + 0.08f * cos(angle)), h * (0.42f + 0.06f * sin(angle)))
        val c2 = Offset(w * (0.74f + 0.08f * sin(angle)), h * (0.56f + 0.06f * cos(angle)))
        val c3 = Offset(w * (0.50f + 0.06f * sin(angle + 1.5f)), h * (0.30f + 0.06f * cos(angle + 1.1f)))

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.26f * a), Color.Transparent),
                center = c2,
                radius = w * 0.78f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA855F7).copy(alpha = 0.28f * a), Color.Transparent),
                center = c1,
                radius = w * 0.65f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFBBF24).copy(alpha = 0.18f * a), Color.Transparent),
                center = c3,
                radius = w * 0.55f,
            ),
        )

        // Sweeping spotlight wave across the stationary particle field
        val sweepX = -0.20f + phase * 1.40f
        val sweepY = 0.50f + 0.18f * sin(angle)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.18f * a), Color.Transparent),
                center = Offset(sweepX * w, sweepY * h),
                radius = w * 0.42f,
            ),
        )

        // Stationary fine white starlight specks illuminated by the sweeping wave
        for (p in particles) {
            val dx = abs(p.x - sweepX)
            val waveBoost = (1f - (dx / 0.26f).coerceIn(0f, 1f))
            val twinkle = 0.75f + 0.25f * sin(angle + p.phase)
            val alpha = ((p.baseAlpha + waveBoost * 0.72f) * twinkle * a).coerceIn(0f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = p.r.dp.toPx(),
                center = Offset(p.x * w, p.y * h),
            )
        }
    }
}

/**
 * Animated multi-color aurora border for AI-active cards and sheets.
 */
@Composable
fun Modifier.aiAuroraBorder(
    active: Boolean,
    shape: Shape = RoundedCornerShape(18.dp),
    width: Dp = 1.6.dp,
): Modifier {
    if (!active) return this.clip(shape)
    val infinite = rememberInfiniteTransition(label = "aiBorder")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aiBorderShift",
    )
    val palette = listOf(
        Color(0xFF38BDF8),
        Color(0xFF818CF8),
        Color(0xFFF472B6),
        Color(0xFF34D399),
        Color(0xFF38BDF8),
    )
    val offset = shift * 900f
    return this
        .clip(shape)
        .border(
            width = width,
            brush = Brush.linearGradient(
                colors = palette,
                start = Offset(offset, 0f),
                end = Offset(offset + 520f, 520f),
            ),
            shape = shape,
        )
}
