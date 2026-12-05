package com.pronotes.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Google Multi-Gradient Dark Studio Palette
private val GBlue = Color(0xFF4285F4)
private val GPurple = Color(0xFF8B5CF6)
private val GPink = Color(0xFFEA4335)
private val GMagenta = Color(0xFFEC4899)
private val GGold = Color(0xFFFBBC05)
private val GGreen = Color(0xFF34A853)
private val GCyan = Color(0xFF22D3EE)
private val ObsidianBg = Color(0xFF06080E)
private val ObsidianCard = Color(0xD8111521)

private data class GuideSlide(
    val kicker: String,
    val title: String,
    val subtitle: String,
    val highlights: List<String>,
    val accentA: Color,
    val accentB: Color,
    val demoIndex: Int,
)

private val GUIDE_SLIDES = listOf(
    GuideSlide(
        kicker = "01 · Ink & Touch",
        title = "Fluid stylus ink that feels effortless",
        subtitle = "Write naturally with Jetpack Ink prediction, 8 tactile pen nibs, palm rejection, and subtle physical haptics on every gesture.",
        highlights = listOf(
            "Hold at the end of any stroke to snap crisp geometric shapes",
            "Scribble over mistakes to erase without switching tools",
            "Customize S Pen & stylus barrel buttons in Settings",
        ),
        accentA = GBlue,
        accentB = GCyan,
        demoIndex = 0,
    ),
    GuideSlide(
        kicker = "02 · Full Page & Lasso",
        title = "Edge-to-edge canvas & instant selection",
        subtitle = "Switch on Full Page Mode to stretch your notebook cleanly across portrait or landscape screens, and circle anything to select.",
        highlights = listOf(
            "Circle-to-Lasso: loop around notes and hold to grab instantly",
            "Full Page Mode fills the screen both horizontally and vertically",
            "Extend page margins left, right, or bottom whenever you need room",
        ),
        accentA = GPurple,
        accentB = GMagenta,
        demoIndex = 1,
    ),
    GuideSlide(
        kicker = "03 · Tables & Diagrams",
        title = "Structured tables, charts & diagrams",
        subtitle = "Insert ready-made table presets or build bar charts, line graphs, pie charts, flowcharts, and timelines right inside your notes.",
        highlights = listOf(
            "6 instant Table presets: Weekly Plan, Cornell, Tasks & more",
            "Tap any table cell to type or annotate directly with your pen",
            "Diagram Studio turns data into crisp vector charts on the page",
        ),
        accentA = GGreen,
        accentB = GBlue,
        demoIndex = 2,
    ),
    GuideSlide(
        kicker = "04 · Reading & Stickies",
        title = "Calm reading mode & classic sticky notes",
        subtitle = "Flip through books and notebooks with opaque frosted live-blur bars, eye-comfort warmth tinting, and foldable sticky notes.",
        highlights = listOf(
            "Dial in warm sepia or dim eye-comfort filters for night study",
            "Tap outside any unpinned sticky note to fold it back neatly",
            "Pin multiple notebooks as tabs for seamless reference",
        ),
        accentA = GGold,
        accentB = GPink,
        demoIndex = 3,
    ),
    GuideSlide(
        kicker = "05 · ProCraft Studio",
        title = "Tailor every control to your hand",
        subtitle = "Long-press the Workbench icon to unlock ProCraft Studio — drag, resize, tint, nudge, and snap UI elements with undo/redo.",
        highlights = listOf(
            "Long-press Workbench to activate so short taps never get in the way",
            "Dock the studio panel Top, Center, or Bottom to edit freely",
            "Everything stays 100% local with encrypted .pnbak backups",
        ),
        accentA = GMagenta,
        accentB = GPurple,
        demoIndex = 4,
    ),
)

/**
 * Full-screen animated interactive Feature Guide in a modern minimal dark theme
 * powered by Google's multi-gradient ambient mesh.
 *
 * Shown automatically for beginners and optionally accessible anytime for active users.
 */
@Composable
fun FeatureGuideScreen(
    isBeginnerFlow: Boolean = false,
    onFinish: () -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { GUIDE_SLIDES.size })
    val reduceMotion = LocalReduceMotion.current

    val infinite = rememberInfiniteTransition(label = "guideAmbient")
    val ambientPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientPhase",
    )
    val demoProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "demoProgress",
    )

    val currentSlide = GUIDE_SLIDES[pagerState.currentPage.coerceIn(0, GUIDE_SLIDES.lastIndex)]
    val activeAccentA by animateColorAsState(
        targetValue = currentSlide.accentA,
        animationSpec = tween(420),
        label = "accentA",
    )
    val activeAccentB by animateColorAsState(
        targetValue = currentSlide.accentB,
        animationSpec = tween(420),
        label = "accentB",
    )

    // Subtle haptic tick on page change
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage > 0) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        // Animated Google Multi-Gradient Dark Mesh Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p = if (reduceMotion) 0.5f else ambientPhase

            // Top-left Google Blue -> Purple glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GBlue.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * (0.18f + 0.08f * cos(p)), h * (0.14f + 0.05f * sin(p))),
                    radius = w * 0.78f,
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.18f + 0.08f * cos(p)), h * (0.14f + 0.05f * sin(p))),
            )
            // Top-right Gemini Purple -> Magenta glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GPurple.copy(alpha = 0.24f), GMagenta.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * (0.86f + 0.06f * sin(p * 0.8f)), h * (0.24f + 0.06f * cos(p * 0.8f))),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.86f + 0.06f * sin(p * 0.8f)), h * (0.24f + 0.06f * cos(p * 0.8f))),
            )
            // Bottom-left Warm Coral/Gold glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GPink.copy(alpha = 0.18f), GGold.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(w * (0.20f + 0.07f * sin(p * 0.7f)), h * (0.84f + 0.05f * cos(p))),
                    radius = w * 0.68f,
                ),
                radius = w * 0.68f,
                center = Offset(w * (0.20f + 0.07f * sin(p * 0.7f)), h * (0.84f + 0.05f * cos(p))),
            )
            // Bottom-right Emerald/Cyan glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GGreen.copy(alpha = 0.15f), GCyan.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * (0.82f + 0.05f * cos(p * 1.1f)), h * (0.82f + 0.05f * sin(p))),
                    radius = w * 0.62f,
                ),
                radius = w * 0.62f,
                center = Offset(w * (0.82f + 0.05f * cos(p * 1.1f)), h * (0.82f + 0.05f * sin(p))),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Minimal Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(GBlue, GPurple, GPink, GGold))),
                    )
                    Text(
                        text = if (isBeginnerFlow) "ProNotes Guide" else "Feature Guide",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                    )
                }

                val skipInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .tactilePressScale(skipInteraction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                        .clickable(interactionSource = skipInteraction, indication = null) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onFinish()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isBeginnerFlow) "Skip" else "Close",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFCBD5E1),
                    )
                    if (!isBeginnerFlow) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close Guide",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Interactive Horizontal Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val slide = GUIDE_SLIDES[page]
                GuideSlidePage(
                    slide = slide,
                    demoProgress = if (reduceMotion) 0.72f else demoProgress,
                    ambientPhase = if (reduceMotion) 0f else ambientPhase,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Animated Multi-Gradient Progress Indicators & Navigation Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Back button
                val canGoBack = pagerState.currentPage > 0
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        if (canGoBack) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = canGoBack,
                    modifier = Modifier
                        .size(46.dp)
                        .tactilePressScale(backInteraction, enabled = canGoBack, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .background(if (canGoBack) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (canGoBack) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                            CircleShape,
                        ),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous",
                        tint = if (canGoBack) Color(0xFFF8FAFC) else Color.Transparent,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Expressive morphing pill indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(GUIDE_SLIDES.size) { i ->
                        val selected = pagerState.currentPage == i
                        val dotW by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                            label = "guideDotW",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotW)
                                .clip(CircleShape)
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(listOf(activeAccentA, activeAccentB))
                                    } else {
                                        Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.22f)))
                                    },
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    scope.launch { pagerState.animateScrollToPage(i) }
                                },
                        )
                    }
                }

                // Next / Start CTA button with Google multi-gradient fill
                val isLast = pagerState.currentPage == GUIDE_SLIDES.lastIndex
                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaBrush = Brush.horizontalGradient(
                    listOf(GBlue, GPurple, GMagenta, GPink),
                )
                Row(
                    modifier = Modifier
                        .tactilePressScale(ctaInteraction, pressedScale = 0.93f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(ctaBrush)
                        .clickable(interactionSource = ctaInteraction, indication = null) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (isLast) {
                                onFinish()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isLast) "Start Creating" else "Next",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Icon(
                        imageVector = if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideSlidePage(
    slide: GuideSlide,
    demoProgress: Float,
    ambientPhase: Float,
) {
    val cardShape = RoundedCornerShape(30.dp)
    val gradientBorder = Brush.linearGradient(
        colors = listOf(
            slide.accentA.copy(alpha = 0.58f),
            Color.White.copy(alpha = 0.14f),
            slide.accentB.copy(alpha = 0.48f),
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Animated Live Vector Feature Demo Card
        Surface(
            shape = cardShape,
            color = ObsidianCard,
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
                .clip(cardShape)
                .border(1.25.dp, gradientBorder, cardShape),
        ) {
            Box(Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle multi-gradient interior wash
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                slide.accentA.copy(alpha = 0.11f),
                                Color.Transparent,
                                slide.accentB.copy(alpha = 0.10f),
                            ),
                        ),
                    )
                    when (slide.demoIndex) {
                        0 -> drawInkDemo(demoProgress, slide.accentA, slide.accentB)
                        1 -> drawLassoFullPageDemo(demoProgress, ambientPhase, slide.accentA, slide.accentB)
                        2 -> drawTableAndChartDemo(demoProgress, slide.accentA, slide.accentB)
                        3 -> drawReadingAndStickyDemo(demoProgress, slide.accentA, slide.accentB)
                        else -> drawWorkbenchDemo(demoProgress, slide.accentA, slide.accentB)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Kicker text (unboxed clean prose)
        Text(
            text = slide.kicker,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = slide.accentA,
        )

        Spacer(Modifier.height(8.dp))

        // Expressive Display Headline
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 34.sp,
                letterSpacing = (-0.5).sp,
            ),
            color = Color(0xFFF8FAFC),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = slide.subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        )

        Spacer(Modifier.height(20.dp))

        // Clean Minimal Highlights Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            slide.highlights.forEachIndexed { idx, line ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val dotColor = when (idx) {
                        0 -> GBlue
                        1 -> GPurple
                        else -> GPink
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = Color(0xFFE2E8F0),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawInkDemo(progress: Float, accentA: Color, accentB: Color) {
    val pad = 34f
    val lineColor = Color.White.copy(alpha = 0.08f)
    for (i in 1..4) {
        val y = size.height * (i / 5f)
        drawLine(lineColor, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1.5f)
    }

    val steps = 48
    val maxIdx = (steps * progress.coerceIn(0.08f, 1f)).toInt().coerceAtLeast(2)
    val strokePath = Path()
    var lastPt = Offset(pad, size.height * 0.5f)
    for (i in 0..maxIdx) {
        val t = i / steps.toFloat()
        val x = pad + (size.width - pad * 2f) * t
        val y = size.height * 0.52f + sin(t * PI * 3.2).toFloat() * size.height * 0.22f - t * 14f
        if (i == 0) strokePath.moveTo(x, y) else strokePath.lineTo(x, y)
        lastPt = Offset(x, y)
    }
    drawPath(
        path = strokePath,
        brush = Brush.horizontalGradient(listOf(accentA, GPurple, accentB, GGold)),
        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Glowing stylus tip pulse
    drawCircle(accentB.copy(alpha = 0.26f), radius = 18f, center = lastPt)
    drawCircle(Color.White, radius = 6.5f, center = lastPt)
}

private fun DrawScope.drawLassoFullPageDemo(progress: Float, phase: Float, accentA: Color, accentB: Color) {
    val margin = 24f + (1f - progress) * 28f
    val rectW = size.width - margin * 2f
    val rectH = size.height - margin * 1.4f
    val topLeft = Offset(margin, (size.height - rectH) / 2f)

    // Stretching Full-Page sheet
    drawRoundRect(
        color = Color.White.copy(alpha = 0.06f),
        topLeft = topLeft,
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(18f, 18f),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.22f),
        topLeft = topLeft,
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(2f),
    )

    // Sample ink inside page
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    drawLine(Color(0xFFE2E8F0), Offset(cx - 54f, cy - 12f), Offset(cx + 46f, cy - 12f), 5f, StrokeCap.Round)
    drawLine(Color(0xFF94A3B8), Offset(cx - 40f, cy + 12f), Offset(cx + 58f, cy + 12f), 5f, StrokeCap.Round)

    // Animated Circle-to-Lasso contour
    val rx = 84f + sin(phase).toFloat() * 5f
    val ry = 46f + cos(phase).toFloat() * 3f
    drawOval(
        brush = Brush.sweepGradient(listOf(GBlue, GPurple, GMagenta, GGold, GBlue)),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(
            width = 4.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), phase * 18f),
        ),
    )
}

private fun DrawScope.drawTableAndChartDemo(progress: Float, accentA: Color, accentB: Color) {
    val padX = 28f
    val mid = size.width * 0.52f
    val top = 36f
    val h = size.height - 72f

    // Left: Mini Table Grid
    val tblW = mid - padX - 14f
    val tblRect = Size(tblW, h)
    drawRoundRect(Color.White.copy(alpha = 0.05f), Offset(padX, top), tblRect, CornerRadius(14f))
    drawRoundRect(accentB.copy(alpha = 0.24f), Offset(padX, top), Size(tblW, h / 4f), CornerRadius(12f))
    drawRoundRect(accentB.copy(alpha = 0.55f), Offset(padX, top), tblRect, CornerRadius(14f), style = Stroke(2f))
    for (r in 1..3) {
        val y = top + h * (r / 4f)
        drawLine(Color.White.copy(alpha = 0.16f), Offset(padX, y), Offset(padX + tblW, y), 1.5f)
    }
    for (c in 1..2) {
        val x = padX + tblW * (c / 3f)
        drawLine(Color.White.copy(alpha = 0.16f), Offset(x, top), Offset(x, top + h), 1.5f)
    }

    // Right: Animated Bar Chart + Trend Line
    val chartL = mid + 14f
    val chartW = size.width - chartL - padX
    val base = top + h - 8f
    val heights = listOf(0.42f, 0.78f, 0.56f, 0.92f)
    val barColors = listOf(GBlue, GPurple, GMagenta, accentA)
    val barGap = 12f
    val barW = ((chartW - barGap * 3f) / 4f).coerceAtLeast(14f)
    val linePath = Path()
    heights.forEachIndexed { idx, frac ->
        val animFrac = (frac * (0.35f + 0.65f * progress)).coerceIn(0.1f, 0.95f)
        val bh = (h - 24f) * animFrac
        val bx = chartL + idx * (barW + barGap)
        val by = base - bh
        drawRoundRect(
            color = barColors[idx].copy(alpha = 0.88f),
            topLeft = Offset(bx, by),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(8f, 8f),
        )
        val pt = Offset(bx + barW / 2f, by - 12f)
        if (idx == 0) linePath.moveTo(pt.x, pt.y) else linePath.lineTo(pt.x, pt.y)
        drawCircle(Color.White, radius = 4.5f, center = pt)
    }
    drawPath(linePath, color = GGold, style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(Color.White.copy(alpha = 0.25f), Offset(chartL, base), Offset(chartL + chartW, base), 2f)
}

private fun DrawScope.drawReadingAndStickyDemo(progress: Float, accentA: Color, accentB: Color) {
    // Warm eye-comfort reading card on left
    val pageL = 32f
    val pageW = size.width * 0.52f
    val pageT = 30f
    val pageH = size.height - 60f
    drawRoundRect(
        color = Color(0xFF1A1713).copy(alpha = 0.95f),
        topLeft = Offset(pageL, pageT),
        size = Size(pageW, pageH),
        cornerRadius = CornerRadius(18f),
    )
    drawRoundRect(
        color = accentA.copy(alpha = 0.35f + progress * 0.25f),
        topLeft = Offset(pageL, pageT),
        size = Size(pageW, pageH),
        cornerRadius = CornerRadius(18f),
        style = Stroke(2f),
    )
    for (i in 0..4) {
        val y = pageT + 30f + i * 24f
        val lw = if (i == 4) pageW * 0.45f else pageW - 36f
        drawLine(Color(0xFFFDE68A).copy(alpha = 0.72f), Offset(pageL + 18f, y), Offset(pageL + 18f + lw, y), 4.5f, StrokeCap.Round)
    }
    // Frosted top reading bar pill
    drawRoundRect(
        color = Color(0xFF0E111B),
        topLeft = Offset(pageL + 14f, pageT + pageH - 30f),
        size = Size(pageW - 28f, 18f),
        cornerRadius = CornerRadius(99f),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(accentA, accentB)),
        topLeft = Offset(pageL + 18f, pageT + pageH - 25f),
        size = Size((pageW - 36f) * (0.25f + 0.65f * progress), 8f),
        cornerRadius = CornerRadius(99f),
    )

    // Unfolding Classic Yellow Sticky Note on right
    val sx = pageL + pageW + 20f
    val maxW = (size.width - sx - 28f).coerceAtLeast(64f)
    val unfold = 0.48f + 0.52f * progress
    val sw = maxW * unfold
    val sh = (size.height - 84f) * unfold
    val sy = size.height * 0.5f - sh * 0.5f
    drawRoundRect(
        color = Color(0xFFFFF176),
        topLeft = Offset(sx, sy),
        size = Size(sw, sh),
        cornerRadius = CornerRadius(16f),
    )
    drawLine(Color(0xFF473A08).copy(alpha = 0.55f), Offset(sx + 14f, sy + 26f), Offset(sx + sw - 14f, sy + 26f), 4f, StrokeCap.Round)
    if (sh > 70f) {
        drawLine(Color(0xFF473A08).copy(alpha = 0.35f), Offset(sx + 14f, sy + 44f), Offset(sx + sw * 0.72f, sy + 44f), 4f, StrokeCap.Round)
    }
}

private fun DrawScope.drawWorkbenchDemo(progress: Float, accentA: Color, accentB: Color) {
    // Top docked Workbench bar
    val barL = 34f
    val barW = size.width - 68f
    drawRoundRect(
        color = Color(0xFF171C2B),
        topLeft = Offset(barL, 26f),
        size = Size(barW, 40f),
        cornerRadius = CornerRadius(20f),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(GBlue, GPurple, accentA)),
        topLeft = Offset(barL, 26f),
        size = Size(barW, 40f),
        cornerRadius = CornerRadius(20f),
        style = Stroke(2f),
    )
    // Swatch dots inside top studio bar
    listOf(GBlue, GPurple, GMagenta, GGold, GGreen).forEachIndexed { idx, col ->
        drawCircle(col, radius = 7f, center = Offset(barL + 28f + idx * 24f, 46f))
    }

    // Center long-press ripple ring + movable control pill
    val cx = size.width * 0.5f + (progress - 0.5f) * 68f
    val cy = size.height * 0.58f
    val rippleR = 24f + progress * 34f
    drawCircle(
        color = accentA.copy(alpha = (1f - progress) * 0.45f),
        radius = rippleR,
        center = Offset(cx, cy),
        style = Stroke(3f),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(accentA, accentB)),
        topLeft = Offset(cx - 52f, cy - 22f),
        size = Size(104f, 44f),
        cornerRadius = CornerRadius(22f),
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cx - 52f, cy - 22f),
        size = Size(104f, 44f),
        cornerRadius = CornerRadius(22f),
        style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
    )

    // Bottom navigation dock kept completely clear and unobstructed!
    val dockW = size.width * 0.62f
    val dockL = (size.width - dockW) / 2f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(dockL, size.height - 40f),
        size = Size(dockW, 24f),
        cornerRadius = CornerRadius(99f),
    )
    for (i in 0..3) {
        drawCircle(
            color = if (i == 0) Color.White else Color.White.copy(alpha = 0.38f),
            radius = 5f,
            center = Offset(dockL + dockW * ((i + 0.5f) / 4f), size.height - 28f),
        )
    }
}
