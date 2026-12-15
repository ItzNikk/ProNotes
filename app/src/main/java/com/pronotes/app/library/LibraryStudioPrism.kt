package com.pronotes.app.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.DarkMode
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
import androidx.compose.ui.input.pointer.pointerInput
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
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val greeting = remember(currentHour) { studioPrismGreeting(currentHour) }
    val dayOfWeek = remember(wide) {
        SimpleDateFormat(if (wide) "EEEE" else "EEE", Locale.getDefault())
            .format(Date())
            .uppercase(Locale.getDefault())
    }
    var greetingTapCount by remember { mutableIntStateOf(0) }
    var waveNonce by remember { mutableIntStateOf(0) }

    val reduceMotion = LocalReduceMotion.current
    var greetingRevealed by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        greetingRevealed = true
    }

    // Local prompts remain available without a network connection.
    val studioPrompts = remember(currentHour) {
        when (currentHour) {
            in 5..11 -> listOf("What do you want to learn today?", "Sketch one idea before breakfast", "Star a note to find it faster")
            in 12..16 -> listOf("What’s the next small step?", "Summarize a page in one sentence", "Star a note to find it faster")
            in 17..20 -> listOf("What surprised you today?", "Save one question for tomorrow", "Star a note to find it faster")
            else -> listOf("What’s still on your mind?", "Leave a note for tomorrow", "Star a note to find it faster")
        }
    }
    var promptIndex by remember { mutableIntStateOf(0) }

    var quote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val cache = context.getSharedPreferences("studio-quotes", 0)
        while (true) {
            currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val slot = System.currentTimeMillis() / 600000L
            quote = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val saved = cache.getString("lines", "").orEmpty()
                val lines = if (saved.isNotBlank() && cache.getLong("day", -1) == slot / 144) saved else {
                    runCatching {
                        val url = java.net.URL("https://dummyjson.com/quotes?limit=100&select=quote,author")
                        val connection = url.openConnection().apply { connectTimeout = 3500; readTimeout = 3500 }
                        val raw = connection.getInputStream().bufferedReader().use { it.readText() }
                        val entries = org.json.JSONObject(raw).getJSONArray("quotes")
                        val positive = Regex("learn|practice|dream|success|effort|courage|begin|work|improve|believe|progress", RegexOption.IGNORE_CASE)
                        (0 until entries.length()).mapNotNull { i ->
                            val entry = entries.getJSONObject(i)
                            val line = entry.getString("quote").trim()
                            if (line.length in 12..105 && positive.containsMatchIn(line))
                                line + " — " + entry.optString("author") else null
                        }.joinToString("\n").also {
                            if (it.isNotBlank()) cache.edit().putString("lines", it).putLong("day", slot / 144).apply()
                        }
                    }.getOrDefault(saved)
                }
                val pool = lines.lines().filter { it.isNotBlank() }
                if (pool.isEmpty()) null else pool[(slot % pool.size).toInt()]
            }
            if (quote == null) promptIndex = (slot % studioPrompts.size).toInt()
            kotlinx.coroutines.delay(600000L - System.currentTimeMillis() % 600000L)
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
    val natural = com.pronotes.app.ui.LocalNatural.current
    val greetingGradient = remember(dark, natural) {
        Brush.horizontalGradient(
            if (dark) listOf(Color(0xFFFFE468), Color(0xFFFFAC50), Color(0xFFFF915A))
            else listOf(Color(0xFF935100), Color(0xFFC37800), Color(0xFFAA3C09)),
        )
    }

    val summary = remember(animatedNotebooks, animatedFolders) {
        buildList {
            add(if (animatedNotebooks == 1) "01 NOTEBOOK" else "${animatedNotebooks.toString().padStart(2, '0')} NOTEBOOKS")
            if (animatedFolders > 0) add(if (animatedFolders == 1) "01 FOLDER" else "${animatedFolders.toString().padStart(2, '0')} FOLDERS")
        }.joinToString(" · ")
    }


    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val hover = remember { mutableStateOf(Offset.Zero) }
        // Greeting + Sprout + Monospace Meta + Folder Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(reduceMotion) {
                    hover.value = Offset.Zero
                    if (!reduceMotion) awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pen = event.changes.firstOrNull {
                                it.type == androidx.compose.ui.input.pointer.PointerType.Stylus
                            } ?: continue
                            hover.value = if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Exit || pen.pressed) {
                                Offset.Zero
                            } else Offset(
                                ((pen.position.x - size.width + 30.dp.toPx()) / 120.dp.toPx()).coerceIn(-1f, 1f),
                                (pen.position.y / size.height.coerceAtLeast(1) * 2f - 1f).coerceIn(-1f, 1f)
                            )
                        }
                    }
                }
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
                        quote = null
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
                    Icon(if (currentHour in 6..17) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (currentHour in 6..17) "Day" else "Night",
                        tint = if (currentHour in 6..17) Color(0xFFDA8100) else if (dark) Color(0xFFFFD778) else Color(0xFF57488F),
                        modifier = Modifier.size(24.dp))
                    KineticGreetingHeadline(
                        text = greeting,
                        brush = greetingGradient,
                        waveNonce = if (reduceMotion) 0 else waveNonce,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "· $dayOfWeek",
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant.copy(alpha = 0.88f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = summary,
                        style = ProFontVoice.microMeta(),
                        color = if (natural) scheme.secondary else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnimatedContent(
                        targetState = quote ?: studioPrompts[promptIndex],
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(260)) + slideInVertically(tween(280)) { it / 2 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 })
                            }
                        },
                        label = "studioPromptCycle",
                        modifier = Modifier.fillMaxWidth(),
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = scheme.onSurfaceVariant.copy(alpha = 0.82f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.graphicsLayer {
                    translationX = hover.value.x * 7.dp.toPx()
                    translationY = hover.value.y * 4.dp.toPx()
                    rotationZ = hover.value.x * 9f
                }) {
                    com.pronotes.app.ui.Sprout(58.dp, waveNonce, encourage = true)
                }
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
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Rounded.CreateNewFolder,
                        contentDescription = "New folder",
                        modifier = Modifier.size(16.dp),
                        tint = scheme.primary,
                    )
                    Text(
                        text = "Folder",
                        style = ProFontVoice.actionLabel(),
                        color = scheme.onSurface,
                    )
                }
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
    val scheme = MaterialTheme.colorScheme
    val natural = com.pronotes.app.ui.LocalNatural.current && !dark
    val interactionSource = remember { MutableInteractionSource() }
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
        color = if (natural) Color(0xFFFFEDA2) else scheme.surface.copy(alpha = if (dark) 0.94f else 0.99f),
        border = BorderStroke(1.dp, if (natural) Color(0xFFECC159) else if (dark) Color(0xFF433F60) else Color(0xFFE0DEFA)),
        shadowElevation = if (com.pronotes.app.ui.LocalReduceEffects.current) 0.dp else if (dark) 3.dp else 5.dp,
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
                        colors = if (natural) listOf(Color(0xFFFFE16A), Color(0xFFFFF3C2), Color(0xFFFFD5BB)) else listOf(
                            Color(0xFF82BCFF).copy(alpha = if (dark) 0.14f else 0.10f),
                            StudioPrism.berry(dark).copy(alpha = if (dark) 0.09f else 0.045f),
                            Color(0xFFAE91FF).copy(alpha = .09f),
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
                val tint = if (natural) Color(0xFFD38B17) else if (dark) Color(0xFFB9AAFF) else Color(0xFF6246BD)
                val wash = Brush.radialGradient(
                    listOf(tint.copy(alpha = if (dark) .22f else .13f), Color.Transparent),
                    center = Offset(w * .89f, h), radius = maxOf(1f, w * .48f),
                )
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(.85.dp.toPx())
                onDrawBehind {
                    drawRect(wash)
                    drawPath(contours, tint.copy(alpha = if (dark) .16f else .105f), style = stroke)
                }
            })
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 76.dp)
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
                        text = if (note.fromPdf) "CONTINUE READING" else "CONTINUE WRITING",
                        style = ProFontVoice.microMeta(),
                        color = if (natural) Color(0xFF87401B) else if (dark) Color(0xFFC7BAFF) else Color(0xFF503DA9),
                        maxLines = 1,
                    )
                    Text(
                        text = note.title.ifBlank { "Untitled notebook" },
                        style = ProFontVoice.sectionEditorial().copy(fontSize = 19.sp),
                        color = if (natural) Color(0xFF124F44) else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        style = ProFontVoice.microMeta(),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (natural) Color(0xFF184D42) else if (dark) Color(0xFFE8E4FF) else Color(0xFF252044))
                        .border(1.dp, StudioPrism.sculpturalFabBorder(dark), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${note.title}",
                        tint = if (dark) Color(0xFF252044) else Color.White,
                        modifier = Modifier.size(18.dp),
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
        style = if (com.pronotes.app.ui.LocalNatural.current) MaterialTheme.typography.headlineLarge.copy(brush = brush)
            else ProFontVoice.heroDisplay().copy(brush = brush),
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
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
}
