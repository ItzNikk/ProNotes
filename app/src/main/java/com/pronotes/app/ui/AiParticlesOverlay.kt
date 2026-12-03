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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarParticle(
    val x: Float,
    val y: Float,
    val r: Float,
    val phase: Float,
    val speed: Float,
    val alpha: Float,
)

/**
 * Google Photos-inspired multi-color pastel mesh aura + twinkling fine starlight particles
 * rendered smoothly while AI tasks or handwriting/math conversions run.
 */
@Composable
fun AiParticlesOverlay(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val infinite = rememberInfiniteTransition(label = "aiParticles")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aiParticlePhase",
    )
    val particles = remember {
        val rng = Random(42)
        List(160) {
            StarParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                r = 0.65f + rng.nextFloat() * 1.45f,
                phase = rng.nextFloat() * (PI * 2.0).toFloat(),
                speed = 0.6f + rng.nextFloat() * 1.1f,
                alpha = 0.25f + rng.nextFloat() * 0.70f,
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val a = intensity.coerceIn(0f, 1f)

        // Drifting pastel radial mesh blobs (cyan, pink, lavender, mint)
        val c1 = Offset(w * (0.28f + 0.14f * cos(phase)), h * (0.38f + 0.14f * sin(phase)))
        val c2 = Offset(w * (0.72f + 0.14f * sin(phase * 0.8f)), h * (0.58f + 0.12f * cos(phase)))
        val c3 = Offset(w * (0.48f + 0.10f * sin(phase + 1.4f)), h * (0.25f + 0.12f * cos(phase + 1.1f)))

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.30f * a), Color.Transparent),
                center = c2,
                radius = w * 0.85f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF472B6).copy(alpha = 0.34f * a), Color.Transparent),
                center = c1,
                radius = w * 0.65f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF818CF8).copy(alpha = 0.28f * a), Color.Transparent),
                center = c3,
                radius = w * 0.70f,
            ),
        )

        // Fine twinkling starlight dust particles
        for (p in particles) {
            val twinkle = 0.35f + 0.65f * ((sin(phase * p.speed + p.phase) + 1f) * 0.5f)
            val px = ((p.x + 0.025f * sin(phase + p.phase)).coerceIn(0f, 1f)) * w
            val py = ((p.y + 0.025f * cos(phase * 0.9f + p.phase)).coerceIn(0f, 1f)) * h
            drawCircle(
                color = Color.White.copy(alpha = p.alpha * twinkle * a),
                radius = p.r.dp.toPx() * 0.65f,
                center = Offset(px, py),
            )
        }
    }
}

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
    val colors = if (shift < 0.5f) {
        listOf(Color(0xFF38BDF8), Color(0xFFF472B6), Color(0xFF818CF8), Color(0xFF6EE7B7))
    } else {
        listOf(Color(0xFFF472B6), Color(0xFF818CF8), Color(0xFF6EE7B7), Color(0xFF38BDF8))
    }
    return this
        .clip(shape)
        .border(width = width, brush = Brush.linearGradient(colors), shape = shape)
}
