package com.pronotes.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pronotes.app.BuildConfig
import com.pronotes.app.R
import com.pronotes.app.data.QuotesProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fast, polished opening screen showing the ProNotes logo, version pill, and a real
 * verified quote. Never blocks on the network — refreshes the quote cache in background.
 */
@Composable
fun AppOpeningSplash(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val quote = remember { QuotesProvider.getInstantQuote(context) }
    val scale = remember { Animatable(if (reduceMotion) 1f else 0.88f) }
    val contentAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        launch { QuotesProvider.refreshFromWeb(context) }
        if (!reduceMotion) {
            launch { scale.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch { contentAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        }
        delay(1750L)
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(if (reduceMotion) 0 else 280)) +
            scaleOut(tween(if (reduceMotion) 0 else 280), targetScale = 1.04f),
    ) {
        val scheme = MaterialTheme.colorScheme
        val dark = scheme.background.luminance() < 0.5f
        val bgBrush = remember(dark, scheme.background, scheme.primaryContainer) {
            if (dark) {
                Brush.verticalGradient(listOf(Color(0xFF0A0C14), Color(0xFF101628), Color(0xFF080A11)))
            } else {
                Brush.verticalGradient(listOf(scheme.background, scheme.primaryContainer.copy(alpha = 0.25f), scheme.background))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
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
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 440.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = contentAlpha.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Logo inside smoothly animated AI border ring
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .animatedAiBorder(cornerRadius = 28.dp, strokeWidth = 2.6.dp, alpha = 0.9f, durationMs = 4200)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF1149DF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.quill),
                        contentDescription = "Pro Notes",
                        modifier = Modifier.size(68.dp),
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "Pro Notes",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                )

                Spacer(Modifier.height(6.dp))

                Surface(
                    shape = CircleShape,
                    color = scheme.primaryContainer.copy(alpha = 0.72f),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Spacer(Modifier.height(34.dp))

                Text(
                    text = "\u201C${quote.text}\u201D",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic,
                        lineHeight = 25.sp,
                    ),
                    color = scheme.onBackground.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "— ${quote.author}",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
