package com.pronotes.app.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import com.pronotes.app.ui.LocalReduceMotion
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pronotes.app.data.LibraryShelfTheme
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.EasterEggCatalog
import com.pronotes.app.ui.EasterEggStore
import com.pronotes.app.ui.ProFontVoice
import com.pronotes.app.ui.StudioPrism
import androidx.compose.ui.draw.drawWithCache
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.tactilePressScale
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun studioPrismGreeting(hourOfDay: Int): String = when (hourOfDay) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

internal fun studioPrismRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diff = (nowMs - timestampMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        mins < 2L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMs))
    }
}

/** Smooth soft-cornered equilateral triangle shape for geometric quick actions. */
internal val SoftTriangleShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val topX = w * 0.50f
    val topY = h * 0.08f
    val rightX = w * 0.92f
    val rightY = h * 0.88f
    val leftX = w * 0.08f
    val leftY = h * 0.88f
    val r = 0.16f

    moveTo(topX + (rightX - topX) * r, topY + (rightY - topY) * r)
    lineTo(rightX - (rightX - topX) * r, rightY - (rightY - topY) * r)
    quadraticTo(rightX, rightY, rightX - (rightX - leftX) * r, rightY)
    lineTo(leftX + (rightX - leftX) * r, leftY)
    quadraticTo(leftX, leftY, leftX + (topX - leftX) * r, leftY - (leftY - topY) * r)
    lineTo(topX - (topX - leftX) * r, topY + (leftY - topY) * r)
    quadraticTo(topX, topY, topX + (rightX - topX) * r, topY + (rightY - topY) * r)
    close()
}

/** Smooth soft-cornered 6-sided hexagon shape for geometric quick actions. */
internal val SoftHexagonShape: Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val rx = size.width * 0.45f
    val ry = size.height * 0.45f
    val pts = (0 until 6).map { i ->
        val angle = (-90.0 + i * 60.0) * (PI / 180.0)
        Pair(cx + (rx * cos(angle)).toFloat(), cy + (ry * sin(angle)).toFloat())
    }
    val corner = 0.20f
    for (i in pts.indices) {
        val prev = pts[(i + 5) % 6]
        val cur = pts[i]
        val next = pts[(i + 1) % 6]
        val startX = cur.first + (prev.first - cur.first) * corner
        val startY = cur.second + (prev.second - cur.second) * corner
        val endX = cur.first + (next.first - cur.first) * corner
        val endY = cur.second + (next.second - cur.second) * corner
        if (i == 0) moveTo(startX, startY) else lineTo(startX, startY)
        quadraticTo(cur.first, cur.second, endX, endY)
    }
    close()
}

/**
 * Editorial multi-font workspace hero for the Library Documents home screen.
 * Features:
 *  - Clean Serif greeting + Monospace day-of-week & count (zero glowing underline)
 *  - Continue Writing spotlight card
 *  - Optional in-app Progress Tracker dashboard card
 */
@Composable
internal fun StudioPrismHeroDesk(
    totalNotebooks: Int,
    totalFolders: Int,
    recentNote: NotebookMeta?,
    pdfBooks: List<NotebookMeta>,
    repo: Repository,
    wide: Boolean,
    showProgressTracker: Boolean = false,
    onHideProgressTracker: () -> Unit = {},
    onOpenRecent: (NotebookMeta) -> Unit,
    onNewFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val eggStore = remember(context) { EasterEggStore.get(context) }
    val proHaptics = com.pronotes.app.ui.rememberProHaptics()
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentHour) { studioPrismGreeting(currentHour) }
    val isDaytime = currentHour in 5..17
    val dayOfWeek = remember(wide) {
        SimpleDateFormat(if (wide) "EEEE" else "EEE", Locale.getDefault())
            .format(Date())
            .uppercase(Locale.getDefault())
    }
    var greetingTapCount by remember { mutableIntStateOf(0) }
    var waveNonce by remember { mutableIntStateOf(0) }
    var iconSpinTarget by remember { mutableIntStateOf(0) }

    val reduceMotion = LocalReduceMotion.current
    var greetingRevealed by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        greetingRevealed = true
    }

    // Playful rotating studio subtitle that softly cross-fades every few seconds
    val studioPrompts = remember(currentHour) {
        when (currentHour) {
            in 5..11 -> listOf("Fresh pages waiting", "Sketch a bright idea", "Swipe left for PDFs & Favorites")
            in 12..16 -> listOf("Keep your momentum flowing", "Ready for your next note", "Swipe left for PDFs & Favorites")
            in 17..20 -> listOf("Unwind & capture today's thoughts", "Your quiet studio desk", "Swipe left for PDFs & Favorites")
            else -> listOf("Late-night inspiration", "Calm canvas, sharp ideas", "Swipe left for PDFs & Favorites")
        }
    }
    var promptIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(reduceMotion, studioPrompts) {
        if (reduceMotion) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(5200L)
            promptIndex = (promptIndex + 1) % studioPrompts.size
        }
    }

    val headerAlpha by animateFloatAsState(
        targetValue = if (greetingRevealed) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else tween(320, easing = FastOutSlowInEasing),
        label = "greetingAlpha",
    )
    val headerLiftPx by animateFloatAsState(
        targetValue = if (greetingRevealed) 0f else 18f,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "greetingLift",
    )
    val iconSpinDeg by animateFloatAsState(
        targetValue = iconSpinTarget * 360f,
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.62f, stiffness = 240f),
        label = "greetingIconSpin",
    )
    val animatedNotebooks by animateIntAsState(
        targetValue = totalNotebooks,
        animationSpec = if (reduceMotion) tween(0) else tween(420, easing = FastOutSlowInEasing),
        label = "notebooksCount",
    )
    val animatedFolders by animateIntAsState(
        targetValue = totalFolders,
        animationSpec = if (reduceMotion) tween(0) else tween(420, easing = FastOutSlowInEasing),
        label = "foldersCount",
    )
    val infiniteGreeting = rememberInfiniteTransition(label = "greetingMotion")
    val iconBreath by if (reduceMotion) {
        remember { mutableStateOf(1f) }
    } else {
        infiniteGreeting.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(2100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "greetingIconBreath",
        )
    }
    val iconRock by if (reduceMotion) {
        remember { mutableStateOf(0f) }
    } else {
        infiniteGreeting.animateFloat(
            initialValue = if (isDaytime) -12f else -9f,
            targetValue = if (isDaytime) 12f else 9f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isDaytime) 3000 else 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "greetingIconRock",
        )
    }
    val greetingGradient = remember(dark) {
        Brush.horizontalGradient(
            if (dark) listOf(Color(0xFFF5F2FF), Color(0xFFBDB3FF), Color(0xFF97DCFF))
            else listOf(Color(0xFF171932), Color(0xFF403595), Color(0xFF5844C1)),
        )
    }

    val summary = remember(animatedNotebooks, animatedFolders) {
        buildList {
            add(if (animatedNotebooks == 1) "01 NOTEBOOK" else "${animatedNotebooks.toString().padStart(2, '0')} NOTEBOOKS")
            if (animatedFolders > 0) add(if (animatedFolders == 1) "01 FOLDER" else "${animatedFolders.toString().padStart(2, '0')} FOLDERS")
        }.joinToString(" · ")
    }

    val orbAccent = if (isDaytime) StudioPrism.amber(dark) else StudioPrism.berry(dark)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Kinetic Animated Editorial Serif Greeting + Radiant Orb + Monospace Meta + Folder Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = headerAlpha
                    translationY = headerLiftPx
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        proHaptics.tap()
                        waveNonce++
                        iconSpinTarget++
                        promptIndex = (promptIndex + 1) % studioPrompts.size
                        greetingTapCount++
                        if (greetingTapCount >= 5) {
                            greetingTapCount = 0
                            proHaptics.confirm()
                            eggStore.trigger(EasterEggCatalog.GREETING_SECRET)
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    // Floating radiant sun/moon badge
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(orbAccent.copy(alpha = if (dark) 0.22f else 0.14f))
                            .border(1.dp, orbAccent.copy(alpha = if (dark) 0.45f else 0.30f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                            contentDescription = if (isDaytime) "Daytime" else "Evening",
                            tint = orbAccent,
                            modifier = Modifier
                                .size(19.dp)
                                .graphicsLayer {
                                    scaleX = iconBreath
                                    scaleY = iconBreath
                                    rotationZ = iconRock + iconSpinDeg
                                },
                        )
                    }
                    KineticGreetingHeadline(
                        text = greeting,
                        brush = greetingGradient,
                        waveNonce = if (reduceMotion) 0 else waveNonce,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (wide) Text(
                        text = "· $dayOfWeek",
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant.copy(alpha = 0.88f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = summary,
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = "•",
                        style = ProFontVoice.microMeta(),
                        color = orbAccent.copy(alpha = 0.72f),
                    )
                    AnimatedContent(
                        targetState = studioPrompts[promptIndex],
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(260)) + slideInVertically(tween(280)) { it / 2 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 })
                            }
                        },
                        label = "studioPromptCycle",
                        modifier = Modifier.weight(1f, fill = false),
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = scheme.onSurfaceVariant.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            val folderSrc = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .tactilePressScale(folderSrc, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .background(scheme.primary.copy(alpha = if (dark) 0.18f else 0.11f))
                    .border(
                        width = 1.2.dp,
                        color = scheme.primary.copy(alpha = if (dark) 0.48f else 0.34f),
                        shape = CircleShape,
                    )
                    .clickable(interactionSource = folderSrc, indication = null, onClick = onNewFolder)
                    .padding(horizontal = if (wide) 14.dp else 12.dp, vertical = if (wide) 9.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.CreateNewFolder,
                    contentDescription = "New folder",
                    modifier = Modifier.size(if (wide) 16.dp else 22.dp),
                    tint = scheme.primary,
                )
                if (wide) Text(
                    text = "Folder",
                    style = ProFontVoice.actionLabel(),
                    color = scheme.onSurface,
                )
            }
        }

        // Continue Writing Spotlight Card
        if (recentNote != null) {
            StudioPrismSpotlightCard(
                note = recentNote,
                repo = repo,
                dark = dark,
                onClick = { onOpenRecent(recentNote) },
            )
        }

        // Optional Interactive In-App Progress Tracker Card (OFF by default; toggle in Settings or hide directly)
        if (showProgressTracker) {
            ProgressTrackerDashboardCard(
                pdfBooks = pdfBooks,
                onHideTracker = onHideProgressTracker,
            )
        }
    }
}

@Composable
private fun StudioPrismSpotlightCard(
    note: NotebookMeta,
    repo: Repository,
    dark: Boolean,
    onClick: () -> Unit,
) {
    val entrance = rememberDocumentEntrance()
    val reduced = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val push by animateFloatAsState(if (pressed) 1f else 0f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = .62f, stiffness = 380f),
        label = "Resume press")
    val relTime = remember(note.modified) { studioPrismRelativeTime(note.modified).uppercase() }
    val metaLine = remember(note.pageCount, note.isWhiteboard, note.fromPdf, relTime) {
        val kind = when {
            note.isWhiteboard -> "WHITEBOARD"
            note.fromPdf -> if (note.pageCount == 1) "PDF · 01 PAGE" else "PDF · ${note.pageCount.toString().padStart(2, '0')} PAGES"
            else -> if (note.pageCount == 1) "01 PAGE" else "${note.pageCount.toString().padStart(2, '0')} PAGES"
        }
        "$kind · $relTime"
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF222043),
        border = BorderStroke(1.dp, Color(0x408F86FA)),
        shadowElevation = if (dark) 3.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = 0.985f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF222043),
                            Color(0xFF383075),
                            Color(0xFF6352C3),
                        ),
                    ),
                ),
        ) {
            Box(Modifier.matchParentSize().drawWithCache {
                val w = size.width
                val h = size.height
                val contours = androidx.compose.ui.graphics.Path().apply {
                    repeat(14) { i ->
                        val y = h * (.36f + i * .059f)
                        moveTo(w * .24f, h * 1.15f)
                        cubicTo(w * .62f, y + h * .6f, w * .66f, y - h * .52f, w * 1.06f, y)
                    }
                }
                val tint = Color(0xFF9CE6FF)
                val wash = Brush.radialGradient(
                    listOf(tint.copy(alpha = .44f), Color.Transparent),
                    center = Offset(w * .89f, h), radius = maxOf(1f, w * .48f),
                )
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(.85.dp.toPx())
                onDrawBehind {
                    val shift = (1f - entrance.value) * w * .23f
                    drawContext.canvas.save()
                    drawContext.canvas.translate(shift, 0f)
                    drawRect(wash)
                    drawPath(contours, tint.copy(alpha = .23f), style = stroke)
                    drawContext.canvas.restore()
                }
            })
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 19.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 60.dp, height = 78.dp)
                        .graphicsLayer {
                            val left = 1f - entrance.value
                            rotationZ = -6f - 13f * left + push * 6f
                            translationY = 20.dp.toPx() * left
                        }
                        .shadow(8.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, (if (dark) Color.White else Color.Black).copy(alpha = if (dark) 0.16f else 0.10f), RoundedCornerShape(14.dp)),
                ) {
                    CoverArt(
                        spec = note.coverSpec,
                        title = note.title,
                        noteDir = repo.noteDirPath(note.id),
                        cacheKey = note.modified,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (note.fromPdf) "RESUME PDF" else "CONTINUE WRITING",
                        style = ProFontVoice.microMeta(),
                        color = Color(0xFFB7E9FF),
                        maxLines = 1,
                    )
                    Text(
                        text = note.title.ifBlank { "Untitled notebook" },
                        style = ProFontVoice.sectionEditorial().copy(fontSize = 21.sp),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        style = ProFontVoice.microMeta(),
                        color = Color(0xFFE0E0FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, StudioPrism.sculpturalFabBorder(dark), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${note.title}",
                        tint = Color(0xFF423395),
                        modifier = Modifier.size(20.dp).graphicsLayer {
                            translationX = push * 5.dp.toPx()
                        },
                    )
                }
            }
        }
    }
}

/**
 * One text layout preserves shaping and kerning. Only replay the lift on tap.
 */
@Composable
private fun KineticGreetingHeadline(
    text: String,
    brush: Brush,
    waveNonce: Int,
    modifier: Modifier = Modifier,
) {
    val lift = remember { Animatable(0f) }
    LaunchedEffect(waveNonce) {
        if (waveNonce == 0) {
            lift.snapTo(0f)
        } else {
            lift.animateTo(1f, tween(100))
            lift.animateTo(0f, tween(200))
        }
    }
    Text(
        text = text,
        style = ProFontVoice.heroDisplay().copy(brush = brush,
            fontSize = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 440) 25.sp else 36.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.graphicsLayer {
            translationY = -4.dp.toPx() * lift.value
        }.clearAndSetSemantics {
            this.text = androidx.compose.ui.text.AnnotatedString(text)
            heading()
        },
    )
}

/**
 * Gallery controls include sorting, selection and
 * the Library Theme switcher (Gallery Grid, List, Oak / Mahogany / Nordic / Midnight Bookshelves).
 */
@Composable
internal fun StudioPrismGalleryHeader(
    title: String,
    count: Int,
    sortLabel: String,
    sortItems: List<AppMenuItem>,
    listView: Boolean,
    shelfTheme: LibraryShelfTheme,
    onListViewChange: (Boolean) -> Unit,
    onShelfThemeChange: (LibraryShelfTheme) -> Unit,
    selectionMode: Boolean,
    selectedCount: Int,
    onToggleSelection: () -> Unit,
    showSelect: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val shelfItems = remember(shelfTheme, listView) {
        LibraryShelfTheme.entries.map { theme ->
            AppMenuItem(
                label = theme.label,
                selected = shelfTheme == theme && !listView,
            ) {
                onListViewChange(false)
                onShelfThemeChange(theme)
            }
        }
    }

    val heading: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f, fill = false),
                style = ProFontVoice.sectionEditorial(),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = count.toString().padStart(2, '0'),
                style = ProFontVoice.metricMono().copy(fontSize = 12.sp),
                modifier = Modifier.background(
                    if (dark) Color(0xFF35304D) else Color(0xFFEFEDFF), CircleShape,
                ).padding(horizontal = 9.dp, vertical = 4.dp),
                color = StudioPrism.berry(dark),
            )
        }

        if (showSelect) {
            val selectBg = if (selectionMode) scheme.primary else scheme.primary.copy(alpha = if (dark) 0.20f else 0.12f)
            val selectFg = if (selectionMode) scheme.onPrimary else scheme.primary
            val selectSrc = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .tactilePressScale(selectSrc, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .background(selectBg)
                    .border(1.dp, scheme.primary.copy(alpha = 0.45f), CircleShape)
                    .clickable(interactionSource = selectSrc, indication = null, onClick = onToggleSelection)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (selectionMode) "Done ($selectedCount)" else "Select",
                    style = ProFontVoice.actionLabel().copy(fontSize = 12.sp),
                    color = selectFg,
                )
            }
        }

    }
    val controls: @Composable () -> Unit = {
        // Bookshelf / Theme picker pill
        AppMenuButton(
            contentPadding = PaddingValues(0.dp),
            items = shelfItems,
            contentDescription = "Library theme",
            role = SurfaceRole.Control,
            shape = CircleShape,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Rounded.AutoStories,
                    contentDescription = "Shelf theme",
                    modifier = Modifier.size(15.dp),
                    tint = if (shelfTheme.isBookshelf && !listView) StudioPrism.amber(dark) else scheme.onSurfaceVariant,
                )
                Text(
                    text = if (shelfTheme.isBookshelf && !listView) "Shelf" else "Theme",
                    style = ProFontVoice.microMeta(),
                    color = scheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        AppMenuButton(
            contentPadding = PaddingValues(0.dp),
            items = sortItems,
            contentDescription = "Sort notebooks",
            role = SurfaceRole.Control,
            shape = CircleShape,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sortLabel,
                    style = ProFontVoice.microMeta(),
                    color = scheme.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(15.dp), tint = StudioPrism.tangerine(dark))
            }
        }

        // Grid / List toggle
        val gridSrc = remember { MutableInteractionSource() }
        val listSrc = remember { MutableInteractionSource() }
        Surface(
            shape = CircleShape,
            color = scheme.surfaceContainer.copy(alpha = if (dark) 0.84f else 0.94f),
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .tactilePressScale(gridSrc, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .background(if (!listView && !shelfTheme.isBookshelf) StudioPrism.mint(dark).copy(alpha = if (dark) 0.28f else 0.18f) else Color.Transparent)
                        .clickable(interactionSource = gridSrc, indication = null) {
                            onListViewChange(false)
                            onShelfThemeChange(LibraryShelfTheme.GALLERY_GRID)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.GridView,
                        contentDescription = "Grid view",
                        modifier = Modifier.size(16.dp),
                        tint = if (!listView && !shelfTheme.isBookshelf) StudioPrism.mint(dark) else scheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .tactilePressScale(listSrc, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .background(if (listView) StudioPrism.berry(dark).copy(alpha = if (dark) 0.28f else 0.18f) else Color.Transparent)
                        .clickable(interactionSource = listSrc, indication = null) { onListViewChange(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ViewList,
                        contentDescription = "List view",
                        modifier = Modifier.size(16.dp),
                        tint = if (listView) StudioPrism.berry(dark) else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        if (maxWidth < 580.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { heading() }
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) { controls() }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                heading()
                controls()
            }
        }
    }
}