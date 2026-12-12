package com.pronotes.app.library

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.LocalReduceMotion

// One clock per pane, so moving items in and out of the viewport never restarts the cascade.
@Composable
internal fun rememberDocumentEntrance(): androidx.compose.runtime.State<Float> {
    val reduced = LocalReduceMotion.current
    val clock = remember(reduced) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(clock) {
        if (!reduced) clock.animateTo(1f, tween(720, easing = LinearEasing))
    }
    return clock.asState()
}

internal fun Modifier.documentEntrance(clock: androidx.compose.runtime.State<Float>, order: Int): Modifier {
    if (order !in 0..9) return this
    return graphicsLayer {
        val t = ((clock.value * 720f - order * 31f) / 435f).coerceIn(0f, 1f)
        val remaining = (1f - t) * (1f - t) * (1f - t)
        translationY = 34.dp.toPx() * remaining
        alpha = .12f + .88f * (1f - remaining)
        scaleX = 1f - .075f * remaining
        scaleY = scaleX
        rotationZ = (if (order % 2 == 0) -2f else 2f) * remaining
    }
}

@Composable
internal fun EmptyNotebookArt() {
    val entrance = rememberDocumentEntrance()
    Canvas(Modifier.size(208.dp, 148.dp)) {
        val unit = size.width / 208f
        val t = entrance.value
        val open = 1f - (1f - t) * (1f - t)
        scale(unit, unit, Offset.Zero) {
            drawCircle(Brush.radialGradient(listOf(Color(0x338778FF), Color.Transparent),
                Offset(104f, 74f), 74f), 74f, Offset(104f, 74f))
            for (i in -1..1) {
                val side = when (i) { -1 -> -1; 0 -> 1; else -> 0 }
                val color = when (side) {
                    -1 -> Color(0xFF39B9BA)
                    1 -> Color(0xFFFF977E)
                    else -> Color(0xFF7255E8)
                }
                rotate(side * open * 23f, Offset(104f, 120f)) {
                    val origin = Offset(67f + side * open * 17f, 17f + 12f * kotlin.math.abs(side))
                    drawRoundRect(Color(0x200B0D38), origin + Offset(2f, 5f), Size(76f, 103f), CornerRadius(10f))
                    drawRoundRect(Brush.linearGradient(listOf(color, androidx.compose.ui.graphics.lerp(color, Color.Black, .22f)),
                        origin, origin + Offset(76f, 103f)), origin, Size(76f, 103f), CornerRadius(10f))
                    drawRoundRect(Color(0x330F133B), origin + Offset(8f, 0f), Size(3f, 103f))
                    drawRoundRect(Color(0xFFFFFAF0), origin + Offset(20f, 20f), Size(43f, 25f), CornerRadius(4f))
                    repeat(2) { row ->
                        val start = origin + Offset(27f, 29f + row * 7f)
                        drawLine(color, start, start + Offset((28f - 10f * row) * open, 0f), 2.5f, StrokeCap.Round)
                    }
                }
            }
            listOf(Offset(32f, 35f), Offset(167f, 20f), Offset(191f, 94f)).forEachIndexed { i, at ->
                val radius = (if (i == 1) 9f else 5f) * open
                rotate(90f * t, at) {
                    drawLine(Color(0xFF9A7DF5), at - Offset(radius, 0f), at + Offset(radius, 0f), 3f, StrokeCap.Round)
                    drawLine(Color(0xFF9A7DF5), at - Offset(0f, radius), at + Offset(0f, radius), 3f, StrokeCap.Round)
                }
            }
        }
    }
}