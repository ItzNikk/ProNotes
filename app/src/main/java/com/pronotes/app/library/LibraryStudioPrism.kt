package com.pronotes.app.library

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.pronotes.app.ui.GradientTitle
import com.pronotes.app.ui.ProFontVoice
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.StudioPrismDotMatrix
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

internal enum class QuickShapeKind { SQUARE, CIRCLE, TRIANGLE, HEXAGON }

private data class GeometricQuickAction(
    val title: String,
    val subtitle: String,
    val shapeKind: QuickShapeKind,
    val icon: ImageVector,
    val fillStart: Color,
    val fillEnd: Color,
    val borderColor: Color,
    val iconTint: Color,
)

/**
 * Editorial multi-font workspace hero for the Library Documents home screen.
 * Features:
 *  - Clean Serif greeting + Monospace day-of-week & count (zero glowing underline)
 *  - Continue Writing spotlight card
 *  - Sculptural geometric shape quick actions (Square, Circle, Triangle, Hexagon) with titles cleanly below
 *  - Interactive in-app Progress Tracker dashboard card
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
    onNewNotebook: () -> Unit,
    onQuickNote: () -> Unit,
    onWhiteboard: () -> Unit,
    onImportPdf: () -> Unit,
    onNewFolder: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val eggStore = remember(context) { EasterEggStore.get(context) }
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

    val summary = remember(totalNotebooks, totalFolders) {
        buildList {
            add(if (totalNotebooks == 1) "01 NOTEBOOK" else "${totalNotebooks.toString().padStart(2, '0')} NOTEBOOKS")
            if (totalFolders > 0) add(if (totalFolders == 1) "01 FOLDER" else "${totalFolders.toString().padStart(2, '0')} FOLDERS")
        }.joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Clean Editorial Serif Greeting + Small Monospace Day-of-Week + Folder Button (no glowing line underneath)
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                        greetingTapCount++
                        if (greetingTapCount >= 5) {
                            greetingTapCount = 0
                            eggStore.trigger(EasterEggCatalog.GREETING_SECRET)
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                        contentDescription = if (isDaytime) "Daytime" else "Evening",
                        tint = scheme.onSurface.copy(alpha = 0.80f),
                        modifier = Modifier.size(20.dp),
                    )
                    GradientTitle(
                        text = greeting,
                        style = ProFontVoice.heroDisplay(),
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
                Text(
                    text = summary,
                    style = ProFontVoice.microMeta(),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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

        // Geometric Shape Quick Actions (Square, Circle, Triangle, Hexagon) with clean title below each shape
        GeometricQuickActionsStrip(
            dark = dark,
            wide = wide,
            onNewNotebook = onNewNotebook,
            onQuickNote = onQuickNote,
            onWhiteboard = onWhiteboard,
            onImportPdf = onImportPdf,
            onSecretLongPress = { eggStore.trigger(EasterEggCatalog.SHAPE_GEOMETRY_SECRET) },
        )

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

/**
 * Reusable Geometric Shape Quick Actions strip (Rounded Square, Circle, Triangle, Hexagon)
 * with each action's crisp title cleanly positioned underneath its shape.
 */
@Composable
internal fun GeometricQuickActionsStrip(
    dark: Boolean,
    wide: Boolean,
    onNewNotebook: () -> Unit,
    onQuickNote: () -> Unit,
    onWhiteboard: () -> Unit,
    onImportPdf: () -> Unit,
    onSecretLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = remember(dark) {
        listOf(
            GeometricQuickAction(
                title = "Notebook",
                subtitle = "COVERED",
                shapeKind = QuickShapeKind.SQUARE,
                icon = Icons.Rounded.AutoStories,
                fillStart = if (dark) Color(0xFF453615) else Color(0xFFFFF0A8),
                fillEnd = if (dark) Color(0xFF2C220D) else Color(0xFFFDE067),
                borderColor = if (dark) Color(0xFFD9A62E) else Color(0xFFE0B22B),
                iconTint = if (dark) Color(0xFFFDE68A) else Color(0xFF6B4200),
            ),
            GeometricQuickAction(
                title = "Quick Note",
                subtitle = "INSTANT",
                shapeKind = QuickShapeKind.CIRCLE,
                icon = Icons.Rounded.Bolt,
                fillStart = if (dark) Color(0xFF4B1E33) else Color(0xFFFFD6E7),
                fillEnd = if (dark) Color(0xFF311121) else Color(0xFFFBB3D2),
                borderColor = if (dark) Color(0xFFEC4899) else Color(0xFFE06C9F),
                iconTint = if (dark) Color(0xFFFBCFE8) else Color(0xFF831843),
            ),
            GeometricQuickAction(
                title = "Whiteboard",
                subtitle = "INFINITE",
                shapeKind = QuickShapeKind.TRIANGLE,
                icon = Icons.Rounded.Gesture,
                fillStart = if (dark) Color(0xFF133A2C) else Color(0xFFC5F9E0),
                fillEnd = if (dark) Color(0xFF0C261D) else Color(0xFF8EEAC1),
                borderColor = if (dark) Color(0xFF34D399) else Color(0xFF2FA877),
                iconTint = if (dark) Color(0xFFA7F3D0) else Color(0xFF065F46),
            ),
            GeometricQuickAction(
                title = "Import PDF",
                subtitle = "READ & INK",
                shapeKind = QuickShapeKind.HEXAGON,
                icon = Icons.Rounded.UploadFile,
                fillStart = if (dark) Color(0xFF1A2F54) else Color(0xFFD2E7FF),
                fillEnd = if (dark) Color(0xFF111E38) else Color(0xFFA8CEFF),
                borderColor = if (dark) Color(0xFF60A5FA) else Color(0xFF4B8CE8),
                iconTint = if (dark) Color(0xFFBFDBFE) else Color(0xFF1E3A8A),
            ),
        )
    }
    val callbacks = listOf(onNewNotebook, onQuickNote, onWhiteboard, onImportPdf)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!wide) Modifier else Modifier),
        horizontalArrangement = Arrangement.spacedBy(if (wide) 18.dp else 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        actions.forEachIndexed { idx, act ->
            GeometricActionButton(
                action = act,
                dark = dark,
                wide = wide,
                onClick = callbacks[idx],
                onLongClick = onSecretLongPress,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GeometricActionButton(
    action: GeometricQuickAction,
    dark: Boolean,
    wide: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val shape: Shape = when (action.shapeKind) {
        QuickShapeKind.SQUARE -> RoundedCornerShape(20.dp)
        QuickShapeKind.CIRCLE -> CircleShape
        QuickShapeKind.TRIANGLE -> SoftTriangleShape
        QuickShapeKind.HEXAGON -> SoftHexagonShape
    }
    val shapeSize = if (wide) 74.dp else 66.dp
    // Slight vertical optical centering inside triangle so icon rests visually in the centroid
    val iconTopPad = if (action.shapeKind == QuickShapeKind.TRIANGLE) 10.dp else 0.dp

    Column(
        modifier = modifier
            .tactilePressScale(src, pressedScale = 0.93f)
            .combinedClickable(
                interactionSource = src,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(shapeSize)
                .shadow(
                    elevation = if (dark) 4.dp else 6.dp,
                    shape = shape,
                    ambientColor = action.borderColor.copy(alpha = 0.25f),
                    spotColor = action.borderColor.copy(alpha = 0.25f),
                )
                .clip(shape)
                .background(Brush.linearGradient(listOf(action.fillStart, action.fillEnd)))
                .border(1.4.dp, action.borderColor.copy(alpha = if (dark) 0.72f else 0.78f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.title,
                tint = action.iconTint,
                modifier = Modifier
                    .padding(top = iconTopPad)
                    .size(if (wide) 27.dp else 24.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = action.title,
                style = ProFontVoice.actionLabel().copy(fontSize = if (wide) 13.sp else 12.sp),
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = action.subtitle,
                style = ProFontVoice.microMeta().copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                color = scheme.onSurfaceVariant.copy(alpha = 0.80f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
        color = scheme.surface.copy(alpha = if (dark) 0.94f else 0.99f),
        border = BorderStroke(1.2.dp, StudioPrism.aiEnergyAuraBrush(dark, alpha = if (dark) 0.54f else 0.40f)),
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
                            StudioPrism.coral(dark).copy(alpha = if (dark) 0.14f else 0.07f),
                            StudioPrism.berry(dark).copy(alpha = if (dark) 0.09f else 0.045f),
                            StudioPrism.amber(dark).copy(alpha = if (dark) 0.07f else 0.035f),
                        ),
                    ),
                ),
        ) {
            StudioPrismDotMatrix(
                color = (if (dark) Color.White else StudioPrism.BerryLight).copy(alpha = if (dark) 0.05f else 0.045f),
                modifier = Modifier.matchParentSize(),
                spacingDp = 11f,
                radiusDp = 1.1f,
            )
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
                        text = "CONTINUE WRITING",
                        style = ProFontVoice.microMeta(),
                        color = StudioPrism.coral(dark),
                        maxLines = 1,
                    )
                    Text(
                        text = note.title.ifBlank { "Untitled notebook" },
                        style = ProFontVoice.sectionEditorial().copy(fontSize = 19.sp),
                        color = scheme.onSurface,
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
                        .background(StudioPrism.sculpturalFabContainer(dark))
                        .border(1.dp, StudioPrism.sculpturalFabBorder(dark), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${note.title}",
                        tint = StudioPrism.sculpturalFabContent(dark),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Editorial bar directly above the Library grid / list / bookshelf view, including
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
    val shelfItems = remember(shelfTheme) {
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
                style = ProFontVoice.metricMono(),
                color = StudioPrism.berry(dark),
            )
        }

        if (showSelect) {
            val selectBg = if (selectionMode) scheme.primary else scheme.primary.copy(alpha = if (dark) 0.20f else 0.12f)
            val selectFg = if (selectionMode) Color.White else scheme.primary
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
