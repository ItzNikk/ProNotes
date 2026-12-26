package com.pronotes.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class SnowFlake(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val swayAmp: Float,
    val swaySpeed: Float,
    val alpha: Float,
)

/** Optional lightweight snowfall particle overlay (respects reduced motion). */
@Composable
fun SnowfallOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    if (!enabled || reduceMotion) return

    val flakes = remember {
        val rng = Random(20261225)
        List(38) {
            SnowFlake(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.045f + rng.nextFloat() * 0.075f,
                radius = 1.6f + rng.nextFloat() * 3.0f,
                swayAmp = 6f + rng.nextFloat() * 14f,
                swaySpeed = 0.6f + rng.nextFloat() * 1.1f,
                alpha = 0.35f + rng.nextFloat() * 0.45f,
            )
        }
    }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                elapsedSec = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val flakeColor = if (dark) Color.White else Color(0xFF9EC5F8)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = elapsedSec
        for (f in flakes) {
            val y = ((f.yOffset + t * f.speed) % 1.08f) * h - h * 0.04f
            val x = (f.xFrac * w + sin((t * f.swaySpeed + f.yOffset * 10f) * PI.toFloat()) * f.swayAmp)
            drawCircle(
                color = flakeColor.copy(alpha = f.alpha),
                radius = f.radius * density,
                center = Offset(x, y),
            )
        }
    }
}

/** True during New Year's Eve / New Year's Day (Dec 31 or Jan 1–2). */
fun isNewYearWindow(): Boolean {
    val cal = Calendar.getInstance()
    val month = cal.get(Calendar.MONTH) // 0=Jan, 11=Dec
    val day = cal.get(Calendar.DAY_OF_MONTH)
    return (month == Calendar.DECEMBER && day == 31) || (month == Calendar.JANUARY && day in 1..2)
}

fun currentNewYearTargetYear(): Int {
    val cal = Calendar.getInstance()
    val year = cal.get(Calendar.YEAR)
    return if (cal.get(Calendar.MONTH) == Calendar.DECEMBER) year + 1 else year
}

@Composable
fun NewYearWishOverlay(
    visible: Boolean,
    year: Int,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(360)),
        exit = fadeOut(tween(260)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 380.dp)
                    .animatedAiBorder(cornerRadius = 28.dp, strokeWidth = 2.4.dp, alpha = 0.92f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Happy New Year $year!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Wishing you fresh ideas, clear focus, and notebooks full of great moments in $year.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Let's Begin")
                    }
                }
            }
        }
    }
}
