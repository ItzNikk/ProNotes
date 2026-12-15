package com.pronotes.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pronotes.app.BuildConfig
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.UiColorScheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val LivingPalette = listOf(
    Color(0xFFE53945), // Crimson Rose
    Color(0xFFFF6B35), // Sunset Coral
    Color(0xFFEC4899), // Magenta Bloom
    Color(0xFF8B5CF6), // Electric Violet
    Color(0xFF3B82F6), // Cobalt Glow
    Color(0xFF10B981), // Emerald Aurora
)

private fun sampleLivingColor(phase: Float, offset: Float): Color {
    val n = LivingPalette.size
    val pos = (((phase + offset) % 1f) + 1f) % 1f * n
    val idx = pos.toInt() % n
    val next = (idx + 1) % n
    val frac = pos - pos.toInt()
    return lerp(LivingPalette[idx], LivingPalette[next], frac)
}

/**
 * Full-screen first-time welcome experience modeled after the minimalist editorial Update Screen,
 * brought to life with a continuously moving, color-shifting ambient mesh background.
 */
@Composable
fun FirstTimeWelcomeScreen(
    settings: AppSettings,
    onToggleExpressive: (Boolean) -> Unit,
    onToggleMinimalDark: (Boolean) -> Unit,
    onToggleStylusOnly: (Boolean) -> Unit,
    onStartGuide: () -> Unit,
    onSkipToApp: () -> Unit,
) {
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current

    val motionPhaseState: State<Float>
    val colorPhaseState: State<Float>
    if (reduceMotion) {
        motionPhaseState = remember { mutableFloatStateOf(0.18f) }
        colorPhaseState = remember { mutableFloatStateOf(0.0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "firstTimeLivingBg")
        motionPhaseState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "motionPhase",
        )
        colorPhaseState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "colorPhase",
        )
    }

    // Accent smoothly cycles along the same living palette (sampled smoothly for typography & CTA glow)
    val accentColor = sampleLivingColor(colorPhaseState.value, 0f)
    val accentBright = lerp(accentColor, Color.White, 0.16f)

    Dialog(
        onDismissRequest = onSkipToApp,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ForceHighRefreshDialogWindow()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050508)),
        ) {
            val wide = maxWidth >= 600.dp
            val hPad = if (wide) 56.dp else 28.dp
            val vPad = if (wide) 42.dp else 24.dp

            // Live moving, color-shifting ambient aurora backdrop (zero per-frame layout overhead)
            AnimatedLivingColorBackdrop(
                motionPhase = motionPhaseState,
                colorPhase = colorPhaseState,
                modifier = Modifier.fillMaxSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = hPad, vertical = vPad),
            ) {
                // Top editorial header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "WELCOME TO PRONOTES",
                        color = accentBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xB309090E))
                            .border(1.dp, accentColor.copy(alpha = 0.42f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} • FIRST SETUP",
                            color = accentBright,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp,
                        )
                    }
                }

                Spacer(Modifier.height(if (wide) 48.dp else 32.dp))

                // Scrollable editorial headline + workspace setup + highlights
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Sprout(64.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Your canvas is ready.",
                        color = Color.White,
                        fontSize = if (wide) 56.sp else 40.sp,
                        lineHeight = if (wide) 62.sp else 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.4).sp,
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Pick your workspace feel before your first stroke.",
                        color = Color(0xFFB4B4BE),
                        fontSize = if (wide) 18.sp else 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Normal,
                    )

                    Spacer(Modifier.height(if (wide) 44.dp else 32.dp))

                    Text(
                        text = "WORKSPACE SETUP",
                        color = accentBright,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp,
                    )

                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.widthIn(max = 580.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FirstTimeToggleLine(
                            title = "Material 3 Expressive",
                            subtitle = "Playful motion, tactile pills, and dynamic shapes",
                            checked = settings.material3ExpressiveExperimental,
                            onCheckedChange = onToggleExpressive,
                        )
                        FirstTimeToggleLine(
                            title = "Minimal Dark Mode",
                            subtitle = "Pure pitch-black canvas chrome with crisp contrast",
                            checked = settings.uiColorScheme == UiColorScheme.MINIMAL_DARK,
                            onCheckedChange = onToggleMinimalDark,
                        )
                        FirstTimeToggleLine(
                            title = "Stylus-only drawing",
                            subtitle = "Write with your pen while fingers scroll and zoom",
                            checked = settings.stylusOnly,
                            onCheckedChange = onToggleStylusOnly,
                        )
                    }

                    Spacer(Modifier.height(if (wide) 36.dp else 28.dp))

                    Text(
                        text = "CRAFTED FOR FLOW",
                        color = accentBright,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp,
                    )

                    Spacer(Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.widthIn(max = 620.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "True-quality vector PDF reading, zooming, and lossless export",
                            color = Color(0xFFECECF2),
                            fontSize = if (wide) 17.5.sp else 15.5.sp,
                            lineHeight = 24.sp,
                        )
                        Text(
                            text = "Edit shapes, outlines, and fills right inside lasso selection",
                            color = Color(0xFFECECF2),
                            fontSize = if (wide) 17.5.sp else 15.5.sp,
                            lineHeight = 24.sp,
                        )
                        Text(
                            text = "High-refresh-rate handwriting locked smoothly up to 144Hz",
                            color = Color(0xFFECECF2),
                            fontSize = if (wide) 17.5.sp else 15.5.sp,
                            lineHeight = 24.sp,
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                }

                // Bottom left-aligned glowing primary CTA + clean secondary action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .drawBehind {
                                val padX = 26.dp.toPx()
                                val padY = 20.dp.toPx()
                                drawRoundRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.48f),
                                            accentColor.copy(alpha = 0.20f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = maxOf(size.width, size.height) * 0.80f,
                                    ),
                                    topLeft = Offset(-padX, -padY),
                                    size = Size(size.width + padX * 2f, size.height + padY * 2f),
                                    cornerRadius = CornerRadius(size.height, size.height),
                                )
                            }
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xD90A0810))
                            .border(1.5.dp, accentColor, CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                onStartGuide()
                            }
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Play tour",
                            color = accentBright,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                onSkipToApp()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Skip tour",
                            color = accentBright.copy(alpha = 0.88f),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FirstTimeToggleLine(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(role = Role.Switch, onClickLabel = title) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = Color(0xFF9C9CA8),
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
            )
        }
        AppToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

/**
 * Live GPU-friendly moving and color-shifting ambient mesh glow backdrop.
 * Reads animation values strictly inside the Canvas draw phase so layout never recomposes.
 */
@Composable
private fun AnimatedLivingColorBackdrop(
    motionPhase: State<Float>,
    colorPhase: State<Float>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val maxDim = maxOf(w, h)
        val t = motionPhase.value * (2.0 * PI)
        val cPhase = colorPhase.value

        drawRect(color = Color(0xFF050508))

        val c1 = sampleLivingColor(cPhase, 0.00f)
        val c2 = sampleLivingColor(cPhase, 0.28f)
        val c3 = sampleLivingColor(cPhase, 0.56f)
        val c4 = sampleLivingColor(cPhase, 0.78f)

        // Orb 1: sweeping top-right aurora
        val o1 = Offset(
            x = w * (0.76f + 0.18f * cos(t).toFloat()),
            y = h * (0.24f + 0.16f * sin(t * 1.2).toFloat()),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c1.copy(alpha = 0.42f), c1.copy(alpha = 0.14f), Color.Transparent),
                center = o1,
                radius = maxDim * 0.62f,
            ),
            radius = maxDim * 0.62f,
            center = o1,
        )

        // Orb 2: deep flowing bottom-right / center prism
        val o2 = Offset(
            x = w * (0.64f + 0.24f * sin(t * 0.9 + 1.4).toFloat()),
            y = h * (0.74f + 0.18f * cos(t * 1.1).toFloat()),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c2.copy(alpha = 0.38f), c2.copy(alpha = 0.12f), Color.Transparent),
                center = o2,
                radius = maxDim * 0.58f,
            ),
            radius = maxDim * 0.58f,
            center = o2,
        )

        // Orb 3: warm drifting bottom-left underglow
        val o3 = Offset(
            x = w * (0.22f + 0.18f * cos(t * 0.8 + 2.6).toFloat()),
            y = h * (0.82f + 0.14f * sin(t * 1.3 + 0.8).toFloat()),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c3.copy(alpha = 0.30f), c3.copy(alpha = 0.08f), Color.Transparent),
                center = o3,
                radius = maxDim * 0.52f,
            ),
            radius = maxDim * 0.52f,
            center = o3,
        )

        // Orb 4: soft mid-left drift for continuous living color balance
        val o4 = Offset(
            x = w * (0.30f + 0.22f * sin(t * 0.7 + 4.1).toFloat()),
            y = h * (0.36f + 0.20f * cos(t * 0.9 + 2.0).toFloat()),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c4.copy(alpha = 0.22f), Color.Transparent),
                center = o4,
                radius = maxDim * 0.48f,
            ),
            radius = maxDim * 0.48f,
            center = o4,
        )

        // Subtle left-weighted editorial readability scrim so white typography always pops crisply
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x9E000000),
                    Color(0x52000000),
                    Color(0x18000000),
                ),
                startX = 0f,
                endX = w,
            ),
        )
    }
}
