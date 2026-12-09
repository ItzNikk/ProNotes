package com.pronotes.app.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.GradientTitle
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.StudioPrismDotMatrix
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.tactilePressScale
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

/**
 * Playful, multi-color Studio Prism workspace hero for the Library Documents home screen.
 * Combines mixed Fold/Nothing typography (Editorial Serif greeting + crisp Monospace telemetry-free counts),
 * a plush rounded Continue Writing spotlight with dot-matrix texture, and a vibrant 4-hue Quick Create strip.
 * Folders remain unified in the main Library grid directly below.
 */
@Composable
internal fun StudioPrismHeroDesk(
    totalNotebooks: Int,
    totalFolders: Int,
    recentNote: NotebookMeta?,
    repo: Repository,
    wide: Boolean,
    onOpenRecent: (NotebookMeta) -> Unit,
    onNewNotebook: () -> Unit,
    onQuickNote: () -> Unit,
    onWhiteboard: () -> Unit,
    onImportPdf: () -> Unit,
    onNewFolder: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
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

    val summary = remember(totalNotebooks, totalFolders) {
        buildList {
            add(if (totalNotebooks == 1) "01 NOTEBOOK" else "${totalNotebooks.toString().padStart(2, '0')} NOTEBOOKS")
            if (totalFolders > 0) add(if (totalFolders == 1) "01 FOLDER" else "${totalFolders.toString().padStart(2, '0')} FOLDERS")
        }.joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Editorial Serif Greeting with monochrome sun/moon, small day of week & underline + Monospace Counter + Folder Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                            contentDescription = if (isDaytime) "Daytime" else "Evening",
                            tint = scheme.onSurface.copy(alpha = 0.80f),
                            modifier = Modifier.size(21.dp),
                        )
                        GradientTitle(
                            text = greeting,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = "· $dayOfWeek",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    // Stylish orange-pink-violet gradient underline directly beneath the greeting
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .padding(start = 1.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFF7A18),
                                        Color(0xFFFF3D8B),
                                        StudioPrism.periwinkle(dark),
                                    ),
                                ),
                            )
                            .size(width = 126.dp, height = 3.5.dp),
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val folderSrc = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .tactilePressScale(folderSrc, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFF7A18).copy(alpha = if (dark) 0.22f else 0.13f),
                                Color(0xFFFF3D8B).copy(alpha = if (dark) 0.22f else 0.13f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.8.dp,
                        brush = com.pronotes.app.ui.orangePinkGradientBrush(),
                        shape = CircleShape,
                    )
                    .clickable(interactionSource = folderSrc, indication = null, onClick = onNewFolder)
                    .padding(horizontal = 15.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.CreateNewFolder,
                    contentDescription = "New folder",
                    modifier = Modifier.size(17.dp),
                    tint = Color(0xFFFF6B2B),
                )
                Text(
                    text = "Folder",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onSurface,
                )
            }
        }

        // Plush Rounded Continue Writing Spotlight Card
        if (recentNote != null) {
            StudioPrismSpotlightCard(
                note = recentNote,
                repo = repo,
                dark = dark,
                onClick = { onOpenRecent(recentNote) },
            )
        }

        // Colorful Sticky-Note Quick Create Boxes (Sunny Yellow, Blush Pink, Fresh Mint, Sky Blue)
        val actions = remember(dark) {
            listOf(
                QuickStudioAction(
                    title = "Notebook",
                    subtitle = "CUSTOM COVER",
                    icon = Icons.Rounded.AutoStories,
                    paperColor = if (dark) Color(0xFF3E3415) else Color(0xFFFFF3A8),
                    tapeColor = if (dark) Color(0xFF56471B) else Color(0xFFFDE067),
                    foldColor = if (dark) Color(0xFF6B5921) else Color(0xFFF3C63F),
                    inkColor = if (dark) Color(0xFFFDE68A) else Color(0xFF6B4200),
                    borderColor = if (dark) Color(0xFF856B24) else Color(0xFFE7BD3F),
                ),
                QuickStudioAction(
                    title = "Quick Note",
                    subtitle = "INSTANT PAGE",
                    icon = Icons.Rounded.Bolt,
                    paperColor = if (dark) Color(0xFF421C2F) else Color(0xFFFFD8E8),
                    tapeColor = if (dark) Color(0xFF5E2542) else Color(0xFFFDB5D4),
                    foldColor = if (dark) Color(0xFF773054) else Color(0xFFF48FB9),
                    inkColor = if (dark) Color(0xFFFBCFE8) else Color(0xFF831843),
                    borderColor = if (dark) Color(0xFF8E3965) else Color(0xFFEA84B0),
                ),
                QuickStudioAction(
                    title = "Whiteboard",
                    subtitle = "INFINITE",
                    icon = Icons.Rounded.Gesture,
                    paperColor = if (dark) Color(0xFF133629) else Color(0xFFCCFBE4),
                    tapeColor = if (dark) Color(0xFF1A4B38) else Color(0xFF9DF2CA),
                    foldColor = if (dark) Color(0xFF23644B) else Color(0xFF62DFA9),
                    inkColor = if (dark) Color(0xFFA7F3D0) else Color(0xFF065F46),
                    borderColor = if (dark) Color(0xFF2C7A5C) else Color(0xFF52CE98),
                ),
                QuickStudioAction(
                    title = "Import PDF",
                    subtitle = "DOCS & BOOKS",
                    icon = Icons.Rounded.UploadFile,
                    paperColor = if (dark) Color(0xFF192B4A) else Color(0xFFD6E9FF),
                    tapeColor = if (dark) Color(0xFF223C69) else Color(0xFFB3D5FF),
                    foldColor = if (dark) Color(0xFF2E508B) else Color(0xFF84BBFF),
                    inkColor = if (dark) Color(0xFFBFDBFE) else Color(0xFF1E3A8A),
                    borderColor = if (dark) Color(0xFF3A64AD) else Color(0xFF74AEF7),
                ),
            )
        }
        val callbacks = listOf(onNewNotebook, onQuickNote, onWhiteboard, onImportPdf)

        if (wide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                actions.forEachIndexed { idx, act ->
                    QuickStudioTile(
                        action = act,
                        dark = dark,
                        onClick = callbacks[idx],
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                actions.forEachIndexed { idx, act ->
                    QuickStudioTile(
                        action = act,
                        dark = dark,
                        onClick = callbacks[idx],
                        modifier = Modifier.width(146.dp),
                    )
                }
            }
        }
    }
}

private data class QuickStudioAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val paperColor: Color,
    val tapeColor: Color,
    val foldColor: Color,
    val inkColor: Color,
    val borderColor: Color,
)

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
        shape = RoundedCornerShape(28.dp),
        color = scheme.surface.copy(alpha = if (dark) 0.94f else 0.99f),
        border = BorderStroke(1.35.dp, StudioPrism.aiEnergyAuraBrush(dark, alpha = if (dark) 0.66f else 0.50f)),
        shadowElevation = if (dark) 4.dp else 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = 0.985f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            StudioPrism.coral(dark).copy(alpha = if (dark) 0.16f else 0.08f),
                            StudioPrism.berry(dark).copy(alpha = if (dark) 0.11f else 0.055f),
                            StudioPrism.amber(dark).copy(alpha = if (dark) 0.09f else 0.045f),
                        ),
                    ),
                ),
        ) {
            // Subtle Nothing-style dot-matrix accent on right side
            StudioPrismDotMatrix(
                color = (if (dark) Color.White else StudioPrism.BerryLight).copy(alpha = if (dark) 0.06f else 0.055f),
                modifier = Modifier.matchParentSize(),
                spacingDp = 11f,
                radiusDp = 1.1f,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 62.dp, height = 80.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.1.dp, (if (dark) Color.White else Color.Black).copy(alpha = if (dark) 0.16f else 0.10f), RoundedCornerShape(16.dp)),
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
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = StudioPrism.coral(dark),
                        maxLines = 1,
                    )
                    Text(
                        text = note.title.ifBlank { "Untitled notebook" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Sleek sculptural high-contrast circular open button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StudioPrism.sculpturalFabContainer(dark))
                        .border(1.dp, StudioPrism.sculpturalFabBorder(dark), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${note.title}",
                        tint = StudioPrism.sculpturalFabContent(dark),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStudioTile(
    action: QuickStudioAction,
    dark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val stickyShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 3.dp)
    val pageMaskColor = scheme.background

    Surface(
        shape = stickyShape,
        color = action.paperColor,
        border = BorderStroke(1.2.dp, action.borderColor.copy(alpha = if (dark) 0.72f else 0.78f)),
        shadowElevation = if (dark) 2.dp else 4.dp,
        modifier = modifier
            .tactilePressScale(src, pressedScale = 0.96f)
            .clip(stickyShape)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Sticky-note top adhesive header strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(action.tapeColor),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 16.dp, top = 11.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(action.tapeColor.copy(alpha = if (dark) 0.90f else 0.78f))
                            .border(1.dp, action.borderColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = action.inkColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = action.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = action.inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = action.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = action.inkColor.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Bottom-right folded sticky-note dog-ear corner (Paths cached once per size for 120Hz scroll)
            Spacer(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cutCorner = Path().apply {
                            moveTo(w, 0f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        val flapShadow = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, 3f)
                            lineTo(w - 3f, 0f)
                            close()
                        }
                        val foldFlap = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, 0f)
                            lineTo(w, 0f)
                            close()
                        }
                        val shadowColor = Color.Black.copy(alpha = if (dark) 0.24f else 0.10f)
                        val creaseColor = action.borderColor.copy(alpha = 0.85f)
                        val creaseWidth = 1.dp.toPx()
                        onDrawBehind {
                            drawPath(cutCorner, color = pageMaskColor)
                            drawPath(flapShadow, color = shadowColor)
                            drawPath(foldFlap, color = action.foldColor)
                            drawLine(
                                color = creaseColor,
                                start = Offset(0f, h),
                                end = Offset(w, 0f),
                                strokeWidth = creaseWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                    },
            )
        }
    }
}

/**
 * Plush rounded editorial bar directly above the unified Library grid (folders + notebooks together).
 */
@Composable
internal fun StudioPrismGalleryHeader(
    title: String,
    count: Int,
    sortLabel: String,
    sortItems: List<AppMenuItem>,
    listView: Boolean,
    onListViewChange: (Boolean) -> Unit,
    selectionMode: Boolean,
    selectedCount: Int,
    onToggleSelection: () -> Unit,
    showSelect: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                ),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = count.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                ),
                color = StudioPrism.berry(dark),
            )
        }

        if (showSelect) {
            val selectYellow = Color(0xFFFFE14D)
            val selectBorder = Color(0xFFF59E0B)
            val selectSrc = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .tactilePressScale(selectSrc, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .background(if (selectionMode) Color(0xFFFFC300) else selectYellow)
                    .border(1.2.dp, selectBorder.copy(alpha = 0.78f), CircleShape)
                    .clickable(interactionSource = selectSrc, indication = null, onClick = onToggleSelection)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (selectionMode) "Done ($selectedCount)" else "Select",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF151624),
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
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(16.dp), tint = StudioPrism.tangerine(dark))
            }
        }

        // Extra-round capsule Grid / List toggle with playful Mint & Berry active tints and comfortable touch targets
        val gridSrc = remember { MutableInteractionSource() }
        val listSrc = remember { MutableInteractionSource() }
        Surface(
            shape = CircleShape,
            color = scheme.surfaceContainer.copy(alpha = if (dark) 0.84f else 0.94f),
            border = BorderStroke(1.dp, StudioPrism.energyBorderBrush(dark, alpha = 0.36f)),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .tactilePressScale(gridSrc, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .background(if (!listView) StudioPrism.mint(dark).copy(alpha = if (dark) 0.28f else 0.18f) else Color.Transparent)
                        .clickable(interactionSource = gridSrc, indication = null) { onListViewChange(false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.GridView,
                        contentDescription = "Grid view",
                        modifier = Modifier.size(17.dp),
                        tint = if (!listView) StudioPrism.mint(dark) else scheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .tactilePressScale(listSrc, pressedScale = 0.92f)
                        .clip(CircleShape)
                        .background(if (listView) StudioPrism.berry(dark).copy(alpha = if (dark) 0.28f else 0.18f) else Color.Transparent)
                        .clickable(interactionSource = listSrc, indication = null) { onListViewChange(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ViewList,
                        contentDescription = "List view",
                        modifier = Modifier.size(17.dp),
                        tint = if (listView) StudioPrism.berry(dark) else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
