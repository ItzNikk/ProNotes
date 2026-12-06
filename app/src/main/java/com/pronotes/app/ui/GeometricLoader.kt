package com.pronotes.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.sin

private val SquidCoral = Color(0xFFFF3B6B)
private val SquidMint = Color(0xFF2EE6D6)
private val SquidGold = Color(0xFFFFC857)

/**
 * Cute Squid Game-inspired animated geometric loader featuring bouncing, glowing
 * rounded Circle (○), Triangle (△), and Square (□) glyphs.
 */
@Composable
fun SquidGeometricLoader(
    modifier: Modifier = Modifier,
    glyphSize: Dp = 16.dp,
    spacing: Dp = 10.dp,
    colorful: Boolean = true,
) {
    val reduceMotion = LocalReduceMotion.current
    val phase = if (reduceMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "squidGeoLoader")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "squidPhase",
        )
        anim
    }

    val circleColor = if (colorful) SquidCoral else MaterialTheme.colorScheme.primary
    val triColor = if (colorful) SquidMint else MaterialTheme.colorScheme.secondary
    val sqColor = if (colorful) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface

    val totalW = glyphSize * 3 + spacing * 2 + 8.dp
    val totalH = glyphSize + 10.dp

    Canvas(modifier = modifier.width(totalW).height(totalH)) {
        val gPx = glyphSize.toPx()
        val gapPx = spacing.toPx()
        val strokePx = (gPx * 0.17f).coerceIn(2f, 4.2f)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val baseCy = size.height * 0.56f
        val startX = (size.width - (gPx * 3f + gapPx * 2f)) / 2f + gPx * 0.5f

        fun wave(offsetRad: Float): Float {
            if (reduceMotion) return 0f
            val v = sin((phase + offsetRad).toDouble()).toFloat()
            return v.coerceAtLeast(0f)
        }

        // 1. Circle (○)
        val w0 = wave(0f)
        val c0 = Offset(startX, baseCy - w0 * gPx * 0.34f)
        val s0 = 1f + w0 * 0.14f
        scale(s0, s0, pivot = c0) {
            drawCircle(
                color = circleColor.copy(alpha = 0.22f + w0 * 0.18f),
                radius = gPx * 0.44f,
                center = c0,
            )
            drawCircle(
                color = circleColor,
                radius = gPx * 0.41f,
                center = c0,
                style = stroke,
            )
        }

        // 2. Triangle (△)
        val w1 = wave(-1.15f)
        val c1 = Offset(startX + gPx + gapPx, baseCy - w1 * gPx * 0.34f)
        val s1 = 1f + w1 * 0.14f
        scale(s1, s1, pivot = c1) {
            rotate(degrees = if (reduceMotion) 0f else w1 * 10f - 5f, pivot = c1) {
                val r = gPx * 0.43f
                val triPath = Path().apply {
                    moveTo(c1.x, c1.y - r * 0.96f)
                    lineTo(c1.x + r * 0.94f, c1.y + r * 0.78f)
                    lineTo(c1.x - r * 0.94f, c1.y + r * 0.78f)
                    close()
                }
                drawPath(triPath, color = triColor.copy(alpha = 0.20f + w1 * 0.18f))
                drawPath(triPath, color = triColor, style = stroke)
            }
        }

        // 3. Rounded Square (□)
        val w2 = wave(-2.3f)
        val c2 = Offset(startX + (gPx + gapPx) * 2f, baseCy - w2 * gPx * 0.34f)
        val s2 = 1f + w2 * 0.14f
        scale(s2, s2, pivot = c2) {
            rotate(degrees = if (reduceMotion) 0f else -w2 * 12f + 6f, pivot = c2) {
                val side = gPx * 0.78f
                val topLeft = Offset(c2.x - side / 2f, c2.y - side / 2f)
                val cr = CornerRadius(side * 0.24f, side * 0.24f)
                drawRoundRect(
                    color = sqColor.copy(alpha = 0.16f + w2 * 0.16f),
                    topLeft = topLeft,
                    size = Size(side, side),
                    cornerRadius = cr,
                )
                drawRoundRect(
                    color = sqColor,
                    topLeft = topLeft,
                    size = Size(side, side),
                    cornerRadius = cr,
                    style = stroke,
                )
            }
        }
    }
}

/**
 * Floating bottom loading pill displaying the cute Circle-Triangle-Square geometric loader.
 * Drop into any screen's root Box so loading feedback sits cleanly at the bottom edge.
 */
@Composable
fun BottomGeometricLoaderOverlay(
    visible: Boolean,
    label: String = "Loading…",
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 24.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(80f)
            .navigationBarsPadding()
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = if (reduceMotion) EnterTransition.None else (
                fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 }
                ),
            exit = if (reduceMotion) ExitTransition.None else (
                fadeOut(tween(150)) +
                    slideOutVertically(tween(180)) { it / 2 }
                ),
        ) {
            val pillShape = RoundedCornerShape(999.dp)
            val borderBrush = Brush.horizontalGradient(
                listOf(
                    SquidCoral.copy(alpha = 0.55f),
                    SquidMint.copy(alpha = 0.45f),
                    SquidGold.copy(alpha = 0.40f),
                ),
            )
            Surface(
                shape = pillShape,
                color = Color(0xEE10131C),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .clip(pillShape)
                    .border(1.1.dp, borderBrush, pillShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SquidGeometricLoader(glyphSize = 14.dp, spacing = 8.dp, colorful = true)
                    if (label.isNotBlank()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF8FAFC),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact inline bottom strip for dialogs, sheets, and update panels.
 */
@Composable
fun BottomGeometricInlineStrip(
    label: String,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .clip(pillShape)
            .background(Color(0xFF0E111A))
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        SquidCoral.copy(alpha = 0.42f),
                        SquidMint.copy(alpha = 0.36f),
                    ),
                ),
                pillShape,
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SquidGeometricLoader(glyphSize = 13.dp, spacing = 7.dp, colorful = true)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFE2E8F0),
        )
    }
}
