package com.pronotes.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme

/**
 * Google AI design-language inspired smoothly flowing border tint.
 * Cycles seamlessly across luminous amber/yellow, sky blue, coral, periwinkle, and emerald
 * (or warm sunshine/amber/orange/sage in Natural mode).
 * Respects [LocalReduceMotion] and stays lightweight with draw-phase animation only.
 */
@Composable
fun Modifier.animatedAiBorder(
    cornerRadius: Dp = 20.dp,
    strokeWidth: Dp = 1.6.dp,
    alpha: Float = 0.72f,
    durationMs: Int = 6400,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val natural = LocalNatural.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val colors = when {
        natural -> listOf(
            Color(0xFFFFC414).copy(alpha = alpha),
            Color(0xFFFF7A1A).copy(alpha = alpha),
            Color(0xFF2ED47A).copy(alpha = alpha),
            Color(0xFFFFD94D).copy(alpha = alpha),
            Color(0xFFFF9248).copy(alpha = alpha),
            Color(0xFFFFC414).copy(alpha = alpha),
        )
        dark -> listOf(
            Color(0xFFFCD34D).copy(alpha = alpha), // amber yellow
            Color(0xFFFB923C).copy(alpha = alpha), // warm tangerine
            Color(0xFFFB7185).copy(alpha = alpha), // coral
            Color(0xFFA799FF).copy(alpha = alpha), // periwinkle
            Color(0xFF56D4F5).copy(alpha = alpha), // sky blue
            Color(0xFF34D399).copy(alpha = alpha), // emerald
            Color(0xFFFCD34D).copy(alpha = alpha),
        )
        else -> listOf(
            Color(0xFFF59E0B).copy(alpha = alpha), // amber yellow
            Color(0xFFEA580C).copy(alpha = alpha), // orange
            Color(0xFFE11D48).copy(alpha = alpha), // coral
            Color(0xFF6B5CFF).copy(alpha = alpha), // periwinkle
            Color(0xFF0284C7).copy(alpha = alpha), // sky blue
            Color(0xFF059669).copy(alpha = alpha), // emerald
            Color(0xFFF59E0B).copy(alpha = alpha),
        )
    }

    val angle = if (reduceMotion) {
        35f
    } else {
        val transition = rememberInfiniteTransition(label = "aiBorderSpin")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "aiBorderAngle",
        )
        animated
    }

    return this.drawWithContent {
        drawContent()
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val radiusPx = cornerRadius.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val brush = Brush.sweepGradient(colors = colors, center = center)
        rotate(degrees = angle, pivot = center) {
            drawRoundRect(
                brush = brush,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(
                    (size.width - strokePx).coerceAtLeast(1f),
                    (size.height - strokePx).coerceAtLeast(1f),
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokePx),
            )
        }
    }
}
