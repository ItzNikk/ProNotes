package com.pronotes.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pronotes.app.data.QuotesProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimal, serene opening screen displaying the Pro Notes mark and a real verified quote.
 * Matches the user's active theme with zero blocking or heavy visual clutter.
 */
@Composable
fun AppOpeningSplash(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val quote = remember { QuotesProvider.getInstantQuote(context) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.94f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        launch { QuotesProvider.refreshFromWeb(context) }
        if (!reduceMotion) {
            launch { alphaAnim.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
            launch { scaleAnim.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        }
        delay(1550L)
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(if (reduceMotion) 0 else 280, easing = FastOutSlowInEasing)),
    ) {
        val scheme = MaterialTheme.colorScheme
        val dark = scheme.background.luminance() < 0.5f
        val bgBrush = remember(scheme.background, scheme.primary, dark) {
            Brush.radialGradient(
                colors = listOf(
                    scheme.primary.copy(alpha = if (dark) 0.12f else 0.08f),
                    scheme.background,
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
                .background(bgBrush)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 36.dp)
                    .widthIn(max = 400.dp)
                    .graphicsLayer {
                        alpha = alphaAnim.value
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Sprout(size = 76.dp)

                Spacer(Modifier.height(20.dp))

                Text(
                    text = "Pro Notes",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                )

                Spacer(Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(scheme.primary.copy(alpha = 0.45f)),
                )

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "\u201C${quote.text}\u201D",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = ProFonts.EditorialSerif,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 25.sp,
                    ),
                    color = scheme.onBackground.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = quote.author,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
