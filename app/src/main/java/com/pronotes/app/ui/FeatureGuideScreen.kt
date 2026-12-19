package com.pronotes.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Obsidian Multi-Gradient Studio Palette
private val GBlue = Color(0xFF4285F4)
private val GPurple = Color(0xFF8B5CF6)
private val GPink = Color(0xFFEA4335)
private val GMagenta = Color(0xFFEC4899)
private val GGold = Color(0xFFFBBC05)
private val GGreen = Color(0xFF34A853)
private val GCyan = Color(0xFF22D3EE)
private val ObsidianBg = Color(0xFF06080E)
private val ObsidianCard = Color(0xDF101522)

private data class GuideSlide(
    val kicker: String,
    val title: String,
    val subtitle: String,
    val tips: List<String>,
    val accentA: Color,
    val accentB: Color,
    val demoIndex: Int,
)

private val GUIDE_SLIDES = listOf(
    GuideSlide(
        kicker = "01 · Ink & Snap",
        title = "Draw, snap shapes & scribble away",
        subtitle = "Sketch directly inside the studio pad below. Pick an ink color, draw freely, or snap crisp geometry cleanly.",
        tips = listOf(
            "Hold at the end of a stroke on any page to auto-snap lines, circles & boxes",
            "Quick scribble over mistakes erases without changing tools",
            "8 tactile nibs with palm rejection and S Pen barrel shortcuts",
        ),
        accentA = GBlue,
        accentB = GCyan,
        demoIndex = 0,
    ),
    GuideSlide(
        kicker = "02 · Lasso & Lock Shield",
        title = "Lock elements & protect stickies",
        subtitle = "Pinned stickies and Lasso-locked items are immune to every eraser. Flip the shield and sweep the test eraser!",
        tips = listOf(
            "Lasso anything and tap Lock to block erase, move, resize & recolor",
            "Pinned sticky notes are automatically immune to stroke & scribble erasers",
            "Unlock anytime right from the Lasso selection bar",
        ),
        accentA = GGold,
        accentB = GPurple,
        demoIndex = 1,
    ),
    GuideSlide(
        kicker = "03 · Tables & Chart Studio",
        title = "Live checklists, formulas & charts",
        subtitle = "Tap checkboxes or slide Q4 below — watch live =SUM math and vector chart bars react instantaneously.",
        tips = listOf(
            "Tap [ ] checklist cells right on the canvas without opening a modal",
            "Use =SUM, =AVG, =MIN, =MAX or =COUNT formulas in any table cell",
            "Turn any table straight into a Bar, Line, Pie, or Timeline chart",
        ),
        accentA = GGreen,
        accentB = GBlue,
        demoIndex = 2,
    ),
    GuideSlide(
        kicker = "04 · Stickies & Night Reader",
        title = "Foldable stickies & calm reading",
        subtitle = "Tap the sticky note to fold it away cleanly, or switch on Night Warmth to inspect the frosted reader mood.",
        tips = listOf(
            "Tap outside any unpinned sticky note to tuck it into a neat tab",
            "Pin important stickies open across study sessions",
            "Warm sepia and brightness dimming keep late-night reading effortless",
        ),
        accentA = GGold,
        accentB = GPink,
        demoIndex = 3,
    ),
    GuideSlide(
        kicker = "05 · Smart Eraser Targets",
        title = "Choose exactly what disappears",
        subtitle = "Separate eraser behavior from target filters. Toggle Ink, Highlighter, or Charts below and sweep!",
        tips = listOf(
            "Quick presets: Ink + HL, Highlighter Only, or Everything",
            "Keep Tables, Charts, Images, and Text safe while wiping rough ink",
            "Toggle targets right inside the Eraser sheet or quick toolbar chip",
        ),
        accentA = GMagenta,
        accentB = GCyan,
        demoIndex = 4,
    ),
    GuideSlide(
        kicker = "06 · ProCraft & Palette",
        title = "Tactile studio & custom colors",
        subtitle = "Tap any tool below to feel the organic neighbor spring wave, or pick a palette swatch to re-skin the bar.",
        tips = listOf(
            "Touching any pill nudges nearby controls naturally with spring physics",
            "Long-press Workbench to reposition, resize, or customize any control",
            "Full Spectrum Palette lets you save bespoke colors inside ProCraft",
        ),
        accentA = GPurple,
        accentB = GMagenta,
        demoIndex = 5,
    ),
)

/**
 * Full-screen playable interactive Feature Guide in an obsidian multi-gradient studio theme.
 * Shown automatically for beginners and accessible anytime from Library or Settings.
 */
@Composable
internal fun HandsOnGuide(
    isBeginnerFlow: Boolean = false,
    onFinish: () -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { GUIDE_SLIDES.size })
    val reduceMotion = LocalReduceMotion.current
    suspend fun navigateTo(index: Int) {
        val target = index.coerceIn(0, GUIDE_SLIDES.lastIndex)
        if (reduceMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
    }
    val playedSlides = remember { mutableStateListOf<Int>() }
    fun markPlayed(idx: Int) {
        if (idx !in playedSlides) playedSlides.add(idx)
    }

    val ambientPhase = if (reduceMotion) {
        null
    } else {
        val infinite = rememberInfiniteTransition(label = "guideAmbient")
        val p = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambientPhase",
        )
        p
    }

    val currentSlide = GUIDE_SLIDES[pagerState.currentPage.coerceIn(0, GUIDE_SLIDES.lastIndex)]
    val activeAccentA by animateColorAsState(
        targetValue = currentSlide.accentA,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else tween(420),
        label = "accentA",
    )
    val activeAccentB by animateColorAsState(
        targetValue = currentSlide.accentB,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else tween(420),
        label = "accentB",
    )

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
        // Reactive Ambient Mesh
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p = ambientPhase?.value ?: 0.5f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeAccentA.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * (0.20f + 0.08f * cos(p)), h * (0.14f + 0.05f * sin(p))),
                    radius = w * 0.78f,
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.20f + 0.08f * cos(p)), h * (0.14f + 0.05f * sin(p))),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeAccentB.copy(alpha = 0.24f), GMagenta.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(w * (0.86f + 0.06f * sin(p * 0.8f)), h * (0.28f + 0.06f * cos(p * 0.8f))),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.86f + 0.06f * sin(p * 0.8f)), h * (0.28f + 0.06f * cos(p * 0.8f))),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GPink.copy(alpha = 0.16f), GGold.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * (0.22f + 0.07f * sin(p * 0.7f)), h * (0.86f + 0.05f * cos(p))),
                    radius = w * 0.66f,
                ),
                radius = w * 0.66f,
                center = Offset(w * (0.22f + 0.07f * sin(p * 0.7f)), h * (0.86f + 0.05f * cos(p))),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            // Studio Header with Play Counter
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
                            .background(Brush.linearGradient(listOf(activeAccentA, GPurple, activeAccentB))),
                    )
                    Text(
                        text = if (isBeginnerFlow) "Interactive Tour" else "Interactive Guide",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(activeAccentA.copy(alpha = 0.16f))
                            .border(1.dp, activeAccentA.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${playedSlides.size}/${GUIDE_SLIDES.size} Tried",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0),
                        )
                    }
                }

                val skipInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .tactilePressScale(skipInteraction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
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

            Spacer(Modifier.height(10.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val slide = GUIDE_SLIDES[page]
                Box(Modifier.fillMaxSize().graphicsLayer {
                    if (!reduceMotion) {
                        val distance = abs(pagerState.currentPage - page + pagerState.currentPageOffsetFraction)
                            .coerceIn(0f, 1f)
                        scaleX = 1f - .06f * distance
                        scaleY = scaleX
                        alpha = 1f - .55f * distance
                        translationY = size.height * .04f * distance
                    }
                }) {
                    GuideSlidePage(
                        slide = slide,
                        played = slide.demoIndex in playedSlides,
                        onInteracted = { markPlayed(slide.demoIndex) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Navigation Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val canGoBack = pagerState.currentPage > 0
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        if (canGoBack) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            scope.launch { navigateTo(pagerState.currentPage - 1) }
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(GUIDE_SLIDES.size) { i ->
                        val selected = pagerState.currentPage == i
                        val done = i in playedSlides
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
                                    when {
                                        selected -> Brush.horizontalGradient(listOf(activeAccentA, activeAccentB))
                                        done -> Brush.horizontalGradient(listOf(GGreen.copy(alpha = 0.72f), GGreen.copy(alpha = 0.72f)))
                                        else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.22f)))
                                    },
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    scope.launch { navigateTo(i) }
                                },
                        )
                    }
                }

                val isLast = pagerState.currentPage == GUIDE_SLIDES.lastIndex
                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaBrush = Brush.horizontalGradient(listOf(activeAccentA, GPurple, activeAccentB))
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
                                scope.launch { navigateTo(pagerState.currentPage + 1) }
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
    played: Boolean,
    onInteracted: () -> Unit,
) {
    val scroll = rememberScrollState()
    val reduced = LocalReduceMotion.current
    val cardShape = RoundedCornerShape(28.dp)
    val gradientBorder = Brush.linearGradient(
        colors = listOf(
            slide.accentA.copy(alpha = 0.62f),
            Color.White.copy(alpha = 0.14f),
            slide.accentB.copy(alpha = 0.52f),
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = slide.kicker,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = slide.accentA,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 30.sp,
                letterSpacing = (-0.4).sp,
            ),
            color = Color(0xFFF8FAFC),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = slide.subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = Color(0xFFCBD5E1),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(Modifier.height(14.dp))

        // Playable Interactive Playground Card
        Surface(
            shape = cardShape,
            color = ObsidianCard,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val progress = if (reduced) 0f else (scroll.value / size.height.coerceAtLeast(1f)).coerceAtMost(1f)
                    scaleX = 1f - .035f * progress
                    scaleY = scaleX
                }
                .clip(cardShape)
                .border(1.25.dp, gradientBorder, cardShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                slide.accentA.copy(alpha = 0.10f),
                                Color.Transparent,
                                slide.accentB.copy(alpha = 0.08f),
                            ),
                        ),
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(slide.accentA.copy(alpha = 0.16f))
                            .border(1.dp, slide.accentA.copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(slide.accentB),
                        )
                        Text(
                            text = "PLAYGROUND · TRY IT LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC),
                        )
                    }

                    if (played) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(GGreen.copy(alpha = 0.18f))
                                .border(1.dp, GGreen.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = GGreen,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Tried!",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD1FAE5),
                            )
                        }
                    }
                }

                when (slide.demoIndex) {
                    0 -> InkSnapPlayground(slide.accentA, slide.accentB, onInteracted)
                    1 -> LockShieldPlayground(onInteracted)
                    2 -> TableChartPlayground(slide.accentA, slide.accentB, onInteracted)
                    3 -> StickyReaderPlayground(onInteracted)
                    4 -> EraserTargetPlayground(slide.accentA, onInteracted)
                    else -> ProCraftWavePlayground(onInteracted)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            slide.tips.forEachIndexed { idx, line ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val dotColor = when (idx) {
                        0 -> slide.accentA
                        1 -> slide.accentB
                        else -> GGold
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
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = Color(0xFFE2E8F0),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

private data class MiniInkStroke(val points: List<Offset>, val color: Color)

@Composable
private fun InkSnapPlayground(
    accentA: Color,
    accentB: Color,
    onInteracted: () -> Unit,
) {
    val view = LocalView.current
    val palette = remember(accentA, accentB) { listOf(accentA, GPurple, accentB, GGold, GGreen) }
    var activeColor by remember { mutableStateOf(accentA) }
    val strokes = remember { mutableStateListOf<MiniInkStroke>() }
    val activePoints = remember { mutableStateListOf<Offset>() }
    var snappedCircle by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .pointerInput(activeColor) {
                    detectDragGestures(
                        onDragStart = { start ->
                            snappedCircle = false
                            activePoints.clear()
                            activePoints.add(start)
                            onInteracted()
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activePoints.add(change.position)
                        },
                        onDragEnd = {
                            if (activePoints.size > 1) {
                                strokes.add(MiniInkStroke(activePoints.toList(), activeColor))
                            }
                            activePoints.clear()
                        },
                        onDragCancel = { activePoints.clear() },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 34f
                var y = step
                while (y < size.height) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(16f, y), Offset(size.width - 16f, y), 1.2f)
                    y += step
                }

                // Sample hint curve when canvas is empty
                if (strokes.isEmpty() && activePoints.isEmpty() && !snappedCircle) {
                    val hint = Path()
                    for (i in 0..32) {
                        val t = i / 32f
                        val hx = 40f + (size.width - 80f) * t
                        val hy = size.height * 0.52f + sin(t * PI * 2.5).toFloat() * 34f
                        if (i == 0) hint.moveTo(hx, hy) else hint.lineTo(hx, hy)
                    }
                    drawPath(
                        path = hint,
                        color = activeColor.copy(alpha = 0.28f),
                        style = Stroke(
                            width = 6f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)),
                        ),
                    )
                }

                if (snappedCircle) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = minOf(size.width, size.height) * 0.30f
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(activeColor, GPurple, GCyan, activeColor)),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 7f, cap = StrokeCap.Round),
                    )
                }

                fun drawStroke(pts: List<Offset>, col: Color) {
                    if (pts.size < 2) return
                    val p = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    }
                    drawPath(
                        path = p,
                        color = col,
                        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                strokes.forEach { drawStroke(it.points, it.color) }
                drawStroke(activePoints, activeColor)
            }

            if (strokes.isEmpty() && activePoints.isEmpty() && !snappedCircle) {
                Text(
                    text = "Draw with your finger or stylus here ✨",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                palette.forEach { col ->
                    val selected = activeColor == col
                    Box(
                        modifier = Modifier
                            .size(if (selected) 26.dp else 21.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(if (selected) 2.2.dp else 1.dp, Color.White.copy(alpha = if (selected) 0.95f else 0.35f), CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                activeColor = col
                                onInteracted()
                            },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlaygroundActionChip(
                    label = "Snap Shape",
                    icon = Icons.Rounded.AutoFixHigh,
                    tint = GPurple,
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    strokes.clear()
                    snappedCircle = true
                    onInteracted()
                }
                PlaygroundActionChip(
                    label = "Clear",
                    icon = Icons.Rounded.Refresh,
                    tint = Color(0xFF94A3B8),
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    strokes.clear()
                    snappedCircle = false
                    onInteracted()
                }
            }
        }
    }
}

@Composable
private fun LockShieldPlayground(onInteracted: () -> Unit) {
    val view = LocalView.current
    var locked by remember { mutableStateOf(true) }
    var sweep by remember { mutableFloatStateOf(0f) }

    val shieldAlpha by animateFloatAsState(if (locked) 1f else 0f, tween(220), label = "shieldAlpha")
    val noteAlpha by animateFloatAsState(
        targetValue = if (locked) 1f else (1f - (sweep * 1.15f).coerceIn(0f, 0.85f)),
        animationSpec = spring(stiffness = 380f),
        label = "noteFade",
    )
    val bounceOffset by animateFloatAsState(
        targetValue = if (locked && sweep > 0.35f) -18f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "eraserBounce",
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(14.dp),
        ) {
            // Sticky Note target
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(194.dp)
                    .height(110.dp)
                    .alpha(noteAlpha)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF176))
                    .border(
                        width = if (locked) 2.5.dp else 1.dp,
                        color = if (locked) Color(0xFFF59E0B) else Color(0x66000000),
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        locked = !locked
                        onInteracted()
                    }
                    .padding(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (locked) "Pinned Sticky Note" else "Unprotected Note",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3E3004),
                        )
                        Icon(
                            imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (locked) Color(0xFFD97706) else Color(0xFF78716C),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = if (locked) "Tap or toggle Lock below — erasers bounce off!" else "Slide the eraser below to wipe me away!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF57450A),
                    )
                }
            }

            // Shield badge when eraser hits locked note
            if (locked && sweep > 0.25f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .alpha(shieldAlpha)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF78350F))
                        .border(1.dp, Color(0xFFFBBF24), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = Color(0xFFFCD34D), modifier = Modifier.size(14.dp))
                    Text(
                        "Immune to Eraser!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFEF3C7),
                    )
                }
            }

            // Moving Eraser Puck
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .graphicsLayer {
                        translationX = sweep * 460f
                        translationY = bounceOffset
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(GMagenta.copy(alpha = 0.92f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.CleaningServices, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("Eraser", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaygroundActionChip(
                label = if (locked) "Locked" else "Unlocked",
                icon = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                tint = if (locked) GGold else Color(0xFF94A3B8),
                selected = locked,
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                locked = !locked
                onInteracted()
            }

            Column(Modifier.weight(1f)) {
                Text(
                    "Drag to test eraser sweep",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                )
                AppSlider(
                    value = sweep,
                    onValueChange = {
                        sweep = it
                        onInteracted()
                    },
                    accentColor = GGold,
                )
            }
        }
    }
}

@Composable
private fun TableChartPlayground(
    accentA: Color,
    accentB: Color,
    onInteracted: () -> Unit,
) {
    val view = LocalView.current
    var task1Done by remember { mutableStateOf(true) }
    var task2Done by remember { mutableStateOf(false) }
    var q4Value by remember { mutableFloatStateOf(78f) }

    val donePoints = (if (task1Done) 25 else 0) + (if (task2Done) 25 else 0)
    val totalScore = donePoints + q4Value.toInt()
    val chartBars = listOf(44f, 68f, 56f, q4Value)
    val barColors = listOf(GBlue, GPurple, GMagenta, accentA)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live Mini Interactive Table
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, accentA.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentA.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Sprint", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Pts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFD1FAE5))
                }

                MiniCheckTableRow("Design", task1Done, 25) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    task1Done = !task1Done
                    onInteracted()
                }
                MiniCheckTableRow("Polish", task2Done, 25) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    task2Done = !task2Done
                    onInteracted()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GBlue.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("=SUM(A1:B3)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD))
                    Text("$totalScore", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }

            // Live Morphing Chart
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.03f))
                    .padding(10.dp),
            ) {
                val animatedQ4 by animateFloatAsState(q4Value, spring(dampingRatio = 0.65f, stiffness = 360f), label = "q4Bar")
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bars = listOf(44f, 68f, 56f, animatedQ4)
                    val base = size.height - 10f
                    val gap = 10f
                    val barW = ((size.width - gap * 3f) / 4f).coerceAtLeast(12f)
                    val trend = Path()
                    bars.forEachIndexed { idx, v ->
                        val frac = (v / 100f).coerceIn(0.12f, 1f)
                        val bh = (size.height - 28f) * frac
                        val bx = idx * (barW + gap)
                        val by = base - bh
                        drawRoundRect(
                            color = barColors[idx],
                            topLeft = Offset(bx, by),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                        val pt = Offset(bx + barW / 2f, by - 9f)
                        if (idx == 0) trend.moveTo(pt.x, pt.y) else trend.lineTo(pt.x, pt.y)
                        drawCircle(Color.White, radius = 3.5f, center = pt)
                    }
                    drawPath(trend, GGold, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(Color.White.copy(alpha = 0.2f), Offset(0f, base), Offset(size.width, base), 1.5f)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Q4 Boost (${q4Value.toInt()})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE2E8F0),
            )
            AppSlider(
                value = q4Value,
                onValueChange = {
                    q4Value = it
                    onInteracted()
                },
                valueRange = 20f..100f,
                modifier = Modifier.weight(1f),
                accentColor = accentA,
            )
        }
    }
}

@Composable
private fun MiniCheckTableRow(
    title: String,
    checked: Boolean,
    points: Int,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
            contentDescription = null,
            tint = if (checked) GGreen else Color(0xFF94A3B8),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (checked) Color(0xFF94A3B8) else Color.White,
            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (checked) "+$points" else "0",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (checked) GGreen else Color(0xFF64748B),
        )
    }
}

@Composable
private fun StickyReaderPlayground(onInteracted: () -> Unit) {
    val view = LocalView.current
    var folded by remember { mutableStateOf(false) }
    var nightWarmth by remember { mutableStateOf(true) }
    var pinned by remember { mutableStateOf(true) }

    val pageBg by animateColorAsState(
        targetValue = if (nightWarmth) Color(0xFF1B1610) else Color(0xFFF8FAFC),
        animationSpec = tween(260),
        label = "readerBg",
    )
    val inkLineColor by animateColorAsState(
        targetValue = if (nightWarmth) Color(0xFFFDE68A) else Color(0xFF334155),
        animationSpec = tween(260),
        label = "readerInk",
    )
    val stickyWidth by animateDpAsState(
        targetValue = if (folded) 44.dp else 132.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "stickyFoldW",
    )
    val stickyHeight by animateDpAsState(
        targetValue = if (folded) 44.dp else 112.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "stickyFoldH",
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Reading Page Card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pageBg)
                    .border(1.dp, Color(0xFFFBBF24).copy(alpha = if (nightWarmth) 0.35f else 0.15f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (nightWarmth) "Night Warmth Active" else "Crisp Daylight Paper",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = inkLineColor,
                    )
                    repeat(3) { i ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (i == 2) 0.62f else 0.92f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(inkLineColor.copy(alpha = 0.42f)),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(if (nightWarmth) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.08f))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(GGold, GPink))),
                    )
                }
            }

            // Foldable Classic Sticky Note
            Box(
                modifier = Modifier.width(136.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .width(stickyWidth)
                        .height(stickyHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFFF176))
                        .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(16.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            folded = !folded
                            onInteracted()
                        }
                        .padding(if (folded) 8.dp else 12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = if (folded) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    if (folded) {
                        Text("📝", fontSize = 18.sp)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Sticky", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF422006))
                            Icon(
                                Icons.Rounded.PushPin,
                                null,
                                tint = if (pinned) GPink else Color(0xFF92400E),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap me to fold into a compact tab!",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF713F12),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlaygroundActionChip(
                label = if (folded) "Unfold Sticky" else "Fold Sticky",
                icon = Icons.Rounded.PushPin,
                tint = GGold,
                selected = !folded,
                modifier = Modifier.weight(1f),
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                folded = !folded
                onInteracted()
            }
            PlaygroundActionChip(
                label = if (nightWarmth) "Night Warmth" else "Day Paper",
                icon = if (nightWarmth) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                tint = if (nightWarmth) GGold else GCyan,
                selected = nightWarmth,
                modifier = Modifier.weight(1f),
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                nightWarmth = !nightWarmth
                onInteracted()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EraserTargetPlayground(
    accentA: Color,
    onInteracted: () -> Unit,
) {
    val view = LocalView.current
    var eraseInk by remember { mutableStateOf(true) }
    var eraseHl by remember { mutableStateOf(true) }
    var eraseChart by remember { mutableStateOf(false) }
    var wiped by remember { mutableStateOf(false) }

    val inkAlpha by animateFloatAsState(if (wiped && eraseInk) 0.14f else 1f, tween(250), label = "eInk")
    val hlAlpha by animateFloatAsState(if (wiped && eraseHl) 0.14f else 1f, tween(250), label = "eHl")
    val chartAlpha by animateFloatAsState(if (wiped && eraseChart) 0.14f else 1f, tween(250), label = "eChart")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TargetPreviewTile("Ink Stroke", GBlue, inkAlpha, Modifier.weight(1f))
            TargetPreviewTile("Highlighter", GGold, hlAlpha, Modifier.weight(1f))
            TargetPreviewTile("Chart", GGreen, chartAlpha, Modifier.weight(1f))
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterToggleChip("Ink", eraseInk, GBlue) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                eraseInk = !eraseInk
                onInteracted()
            }
            FilterToggleChip("Highlighter", eraseHl, GGold) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                eraseHl = !eraseHl
                onInteracted()
            }
            FilterToggleChip("Charts", eraseChart, GGreen) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                eraseChart = !eraseChart
                onInteracted()
            }
            PlaygroundActionChip(
                label = if (wiped) "Restore All" else "Sweep Eraser",
                icon = if (wiped) Icons.Rounded.Refresh else Icons.Rounded.CleaningServices,
                tint = accentA,
                selected = wiped,
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                wiped = !wiped
                onInteracted()
            }
        }
    }
}

@Composable
private fun TargetPreviewTile(
    title: String,
    color: Color,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .alpha(alpha)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.2.dp, color.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FilterToggleChip(
    label: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) color.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (active) color else Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) color else Color(0xFF64748B)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else Color(0xFF94A3B8),
        )
    }
}

@Composable
private fun ProCraftWavePlayground(onInteracted: () -> Unit) {
    val view = LocalView.current
    val items = remember { listOf("Pen", "HL", "Eraser", "Lasso", "Chart") }
    var activeIndex by remember { mutableIntStateOf(0) }
    val swatches = remember { listOf(GBlue, GMagenta, GGreen, GGold, GPurple) }
    var barTint by remember { mutableStateOf(GBlue) }
    val animatedBarTint by animateColorAsState(barTint, tween(240), label = "barTint")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Spring-Wave Mini Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0F1B))
                .border(1.dp, animatedBarTint.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(animatedBarTint.copy(alpha = 0.16f))
                    .border(1.2.dp, animatedBarTint.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { idx, name ->
                    val dist = abs(idx - activeIndex)
                    val targetScale = when (dist) {
                        0 -> 1.15f
                        1 -> 0.94f
                        else -> 0.98f
                    }
                    val targetShiftY = when (dist) {
                        0 -> -4f
                        1 -> 2f
                        else -> 0f
                    }
                    val scale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
                        label = "waveS$idx",
                    )
                    val shiftY by animateFloatAsState(
                        targetValue = targetShiftY,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
                        label = "waveY$idx",
                    )
                    val selected = idx == activeIndex
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationY = shiftY
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) animatedBarTint else Color.White.copy(alpha = 0.08f))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                activeIndex = idx
                                onInteracted()
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else Color(0xFFCBD5E1),
                        )
                    }
                }
            }
        }

        // ProCraft Color Palette Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Palette, null, tint = animatedBarTint, modifier = Modifier.size(16.dp))
                Text(
                    "ProCraft Color Palette",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE2E8F0),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { col ->
                    val selected = barTint == col
                    Box(
                        modifier = Modifier
                            .size(if (selected) 26.dp else 21.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(if (selected) 2.2.dp else 1.dp, Color.White.copy(alpha = if (selected) 0.95f else 0.35f), CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                barTint = col
                                onInteracted()
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaygroundActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) tint.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (selected) tint else Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}
