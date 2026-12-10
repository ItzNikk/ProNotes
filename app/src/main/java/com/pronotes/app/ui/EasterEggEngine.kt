package com.pronotes.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class EasterEggDiscovery(
    val id: String,
    val badge: String,
    val title: String,
    val motto: String,
    val message: String,
    val accentColor: Long,
)

/**
 * Playful hidden Easter Egg registry scattered across Pro Notes:
 *  1. Greeting / Day-of-Week 5-tap secret
 *  2. Long-press any geometric quick-action shape
 *  3. Secret search keywords ("42", "konami", "coffee", "owl", "magic", "pronotes")
 *  4. Hidden bookshelf ledge charm 3-tap secret
 *  5. Progress Tracker 100% completion or trophy 4-tap secret
 *  6. Settings About Version 7-tap architect secret
 */
object EasterEggCatalog {
    const val TOTAL_SECRETS = 6

    val GREETING_SECRET = EasterEggDiscovery(
        id = "greeting_time_desk",
        badge = "✦",
        title = "The Time-Traveler's Desk",
        motto = "“Great ideas never check the clock.”",
        message = "You tapped the greeting five times! May your ink flow smoothly and every page feel effortless today.",
        accentColor = 0xFFFF7A18,
    )

    val SHAPE_GEOMETRY_SECRET = EasterEggDiscovery(
        id = "sacred_geometry",
        badge = "△",
        title = "Sacred Geometry Unlocked",
        motto = "“Circle, square, triangle — the alphabet of creation.”",
        message = "You discovered the long-press secret hiding inside the geometric quick-create shapes!",
        accentColor = 0xFF10B981,
    )

    val BOOKSHELF_CHARM_SECRET = EasterEggDiscovery(
        id = "library_cat_blessing",
        badge = "🦉",
        title = "The Midnight Librarian's Charm",
        motto = "“A room without books is like a body without a soul.”",
        message = "You woke the tiny shelf guardian! Every PDF you finish adds a quiet spark to your personal library.",
        accentColor = 0xFFF59E0B,
    )

    val TRACKER_CHAMPION_SECRET = EasterEggDiscovery(
        id = "tracker_grandmaster",
        badge = "★",
        title = "Momentum Alchemist",
        motto = "“Small daily increments quietly build empires.”",
        message = "You unlocked the Progress Tracker milestone secret. Keep stacking those wins one step at a time!",
        accentColor = 0xFF8B5CF6,
    )

    val VERSION_ARCHITECT_SECRET = EasterEggDiscovery(
        id = "architects_ink",
        badge = "✒",
        title = "Architect's Secret Ink",
        motto = "“Crafted with pixels, paper physics, and midnight espresso.”",
        message = "Seven taps on the version plate! You found the builder's hidden Ex-Libris signature inside Pro Notes.",
        accentColor = 0xFFEF4444,
    )

    fun matchSearchSecret(rawQuery: String): EasterEggDiscovery? {
        val q = rawQuery.trim().lowercase()
        return when (q) {
            "42" -> EasterEggDiscovery(
                id = "search_secret",
                badge = "42",
                title = "Answer to Everything",
                motto = "“Don't Panic — always carry a towel and a stylus.”",
                message = "The Hitchhiker's secret index card appeared in your search bar.",
                accentColor = 0xFF3B82F6,
            )
            "konami", "uuddlrlrba" -> EasterEggDiscovery(
                id = "search_secret",
                badge = "↑↓",
                title = "30 Extra Pages Granted",
                motto = "“↑ ↑ ↓ ↓ ← → ← → B A — Studio Edition.”",
                message = "Classic cheat code detected! Unlimited inspiration mode is permanently active.",
                accentColor = 0xFFEC4899,
            )
            "coffee", "espresso" -> EasterEggDiscovery(
                id = "search_secret",
                badge = "☕",
                title = "Barista's Study Blend",
                motto = "“Fueling late-night margins since forever.”",
                message = "Fresh virtual espresso poured right beside your notebook. Take a sip and keep going!",
                accentColor = 0xFFD97706,
            )
            "owl", "cat" -> EasterEggDiscovery(
                id = "search_secret",
                badge = "✧",
                title = "Nocturnal Reading Companion",
                motto = "“Quiet company for deep focus.”",
                message = "A tiny studio mascot blinked from behind the index cards.",
                accentColor = 0xFF14B8A6,
            )
            "magic", "pronotes" -> EasterEggDiscovery(
                id = "search_secret",
                badge = "✦",
                title = "Hidden Studio Watermark",
                motto = "“Where handwriting meets luminous craft.”",
                message = "You typed the secret studio passphrase and uncovered the hidden index card!",
                accentColor = 0xFF6366F1,
            )
            else -> null
        }
    }
}

class EasterEggStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pronotes_easter_eggs", Context.MODE_PRIVATE)
    private val _discovered = MutableStateFlow(loadDiscovered())
    val discovered: StateFlow<Set<String>> = _discovered

    private val _activeOverlay = MutableStateFlow<EasterEggDiscovery?>(null)
    val activeOverlay: StateFlow<EasterEggDiscovery?> = _activeOverlay

    private fun loadDiscovered(): Set<String> =
        prefs.getStringSet("found_ids", emptySet())?.toSet() ?: emptySet()

    fun trigger(egg: EasterEggDiscovery) {
        val next = _discovered.value + egg.id
        if (next != _discovered.value) {
            _discovered.value = next
            prefs.edit().putStringSet("found_ids", next).apply()
        }
        _activeOverlay.value = egg
    }

    fun dismiss() {
        _activeOverlay.value = null
    }

    companion object {
        @Volatile private var instance: EasterEggStore? = null

        fun get(context: Context): EasterEggStore =
            instance ?: synchronized(this) {
                instance ?: EasterEggStore(context.applicationContext).also { instance = it }
            }
    }
}

/**
 * Celebratory, tasteful Easter Egg reveal overlay with floating geometric sparkles
 * and rich mixed typography (Cursive motto + Serif headline + Sans copy + Mono secret counter).
 */
@Composable
fun EasterEggCelebrationOverlay(
    egg: EasterEggDiscovery?,
    discoveredCount: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f

    AnimatedVisibility(
        visible = egg != null,
        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150)),
        modifier = modifier.fillMaxSize(),
    ) {
        val current = egg ?: return@AnimatedVisibility
        val accent = Color(current.accentColor)
        val infinite = rememberInfiniteTransition(label = "eggSparkles")
        val phase by if (reduceMotion) {
            remember { androidx.compose.runtime.mutableFloatStateOf(0.25f) }
        } else {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
                label = "eggPhase",
            )
        }
        val backdropSrc = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(interactionSource = backdropSrc, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle celebratory confetti / constellation particles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.46f
                val colors = listOf(
                    accent,
                    Color(0xFFFFD166),
                    Color(0xFF34D399),
                    Color(0xFF60A5FA),
                    Color(0xFFF472B6),
                )
                for (i in 0 until 22) {
                    val angle = (i * (360f / 22f) + phase * 360f) * (PI / 180.0)
                    val radius = (minOf(size.width, size.height) * (0.24f + (i % 5) * 0.055f))
                    val px = cx + (cos(angle) * radius).toFloat()
                    val py = cy + (sin(angle) * radius * 0.78).toFloat()
                    val dotR = (3.5f + (i % 3) * 2.2f).dp.toPx()
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = 0.72f),
                        radius = dotR,
                        center = Offset(px, py),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(30.dp),
                color = if (dark) Color(0xFF10121A) else Color(0xFFFFFCF7),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(accent, Color(0xFFFFD166), accent.copy(alpha = 0.45f))),
                ),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 390.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.08f)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = current.badge,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = accent,
                        )
                    }

                    Text(
                        text = "SECRET ${discoveredCount.coerceIn(1, EasterEggCatalog.TOTAL_SECRETS)} OF ${EasterEggCatalog.TOTAL_SECRETS} DISCOVERED",
                        style = ProFontVoice.microMeta(),
                        color = accent,
                    )

                    Text(
                        text = current.title,
                        style = ProFontVoice.sectionEditorial(),
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = current.motto,
                        style = ProFontVoice.signatureCursive(),
                        color = accent.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = current.message,
                        style = ProFontVoice.bodyClean(),
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    ) {
                        Text(
                            text = "Keep Exploring",
                            style = ProFontVoice.actionLabel(),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
