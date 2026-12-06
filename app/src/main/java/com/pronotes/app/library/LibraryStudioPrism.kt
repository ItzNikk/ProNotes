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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.Folder
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.GradientTitle
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.StudioPrism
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
 * Editorial Studio Prism workspace hero for the Library Documents home screen.
 * Replaces the classic flat header with a calm greeting, Continue Writing spotlight,
 * and a playful 4-card Quick Create strip.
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
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val greeting = remember { studioPrismGreeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    val summary = remember(totalNotebooks, totalFolders) {
        buildList {
            add(if (totalNotebooks == 1) "1 notebook" else "$totalNotebooks notebooks")
            if (totalFolders > 0) add(if (totalFolders == 1) "1 folder" else "$totalFolders folders")
        }.joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Editorial Greeting Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                GradientTitle(
                    text = greeting,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onOpenTemplates,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Templates",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioPrism.cobalt(dark),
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

        // Playful 4-Action Quick Create Strip
        val actions = remember(dark) {
            listOf(
                QuickStudioAction("Notebook", "Custom cover", Icons.Rounded.AutoStories, StudioPrism.cobalt(dark)),
                QuickStudioAction("Quick Note", "Instant page", Icons.Rounded.Bolt, StudioPrism.periwinkle(dark)),
                QuickStudioAction("Whiteboard", "Infinite canvas", Icons.Rounded.Gesture, StudioPrism.emerald(dark)),
                QuickStudioAction("Import PDF", "Docs & books", Icons.Rounded.UploadFile, StudioPrism.amber(dark)),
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
                        modifier = Modifier.width(142.dp),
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
    val accent: Color,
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
    val relTime = remember(note.modified) { studioPrismRelativeTime(note.modified) }
    val metaLine = remember(note.pageCount, note.isWhiteboard, note.fromPdf, relTime) {
        val kind = when {
            note.isWhiteboard -> "Whiteboard"
            note.fromPdf -> if (note.pageCount == 1) "PDF · 1 page" else "PDF · ${note.pageCount} pages"
            else -> if (note.pageCount == 1) "1 page" else "${note.pageCount} pages"
        }
        "$kind · $relTime"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface.copy(alpha = if (dark) 0.90f else 0.96f),
        border = BorderStroke(1.dp, StudioPrism.energyBorderBrush(dark, alpha = if (dark) 0.44f else 0.34f)),
        shadowElevation = if (dark) 2.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = 0.985f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            StudioPrism.cobalt(dark).copy(alpha = if (dark) 0.12f else 0.06f),
                            StudioPrism.periwinkle(dark).copy(alpha = if (dark) 0.07f else 0.03f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Live cover thumbnail
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 76.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .border(0.75.dp, scheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                ) {
                    CoverArt(
                        spec = note.coverSpec,
                        title = note.title,
                        noteDir = repo.noteDirPath(note.id),
                        cacheKey = note.modified,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                // Editorial details
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Continue writing",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioPrism.cobalt(dark),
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
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Crisp open affordance
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(StudioPrism.cobalt(dark)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${note.title}",
                        tint = if (dark) Color(0xFF0B0D14) else Color.White,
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface.copy(alpha = if (dark) 0.86f else 0.94f),
        border = BorderStroke(1.dp, action.accent.copy(alpha = if (dark) 0.30f else 0.22f)),
        modifier = modifier
            .tactilePressScale(src, pressedScale = 0.968f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(action.accent.copy(alpha = if (dark) 0.11f else 0.06f))
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(action.accent.copy(alpha = if (dark) 0.24f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = action.accent,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = action.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Horizontal Folder Shelf separating folders cleanly from the Notebooks gallery below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StudioPrismFolderShelf(
    folders: List<Entry.F>,
    actions: TileActions,
    onNewFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Folders",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = scheme.onSurface,
                )
                Text(
                    text = "${folders.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onNewFolder,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Rounded.CreateNewFolder, null, Modifier.size(16.dp), tint = StudioPrism.periwinkle(dark))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "New folder",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioPrism.periwinkle(dark),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            folders.forEach { entry ->
                StudioPrismFolderCard(
                    entry = entry,
                    dark = dark,
                    actions = actions,
                )
            }
            // Trailing compact "+ Folder" card
            val addSrc = remember { MutableInteractionSource() }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surfaceContainer.copy(alpha = if (dark) 0.55f else 0.70f),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier
                    .width(126.dp)
                    .height(82.dp)
                    .tactilePressScale(addSrc, pressedScale = 0.968f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(interactionSource = addSrc, indication = null, onClick = onNewFolder),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "New folder",
                        tint = StudioPrism.periwinkle(dark),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "New folder",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioPrismFolderCard(
    entry: Entry.F,
    dark: Boolean,
    actions: TileActions,
) {
    val scheme = MaterialTheme.colorScheme
    val folderColor = Color(entry.folder.color)
    val src = remember { MutableInteractionSource() }
    var dropHover by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface.copy(alpha = if (dark) 0.88f else 0.96f),
        border = BorderStroke(
            width = if (dropHover) 2.dp else 1.dp,
            color = if (dropHover) ProButtonPalette.ElectricBlue else folderColor.copy(alpha = if (dark) 0.36f else 0.26f),
        ),
        modifier = Modifier
            .width(172.dp)
            .height(82.dp)
            .tactilePressScale(src, pressedScale = 0.968f)
            .libraryDragSource("folder:${entry.folder.id}", entry.folder.name)
            .libraryDropTarget(onHover = { dropHover = it }) { payload -> actions.onDrop(payload, entry.folder.id) }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = src,
                indication = null,
                onClick = { actions.onOpenFolder(entry.folder) },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(folderColor.copy(alpha = if (dark) 0.14f else 0.08f))
                .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(folderColor.copy(alpha = if (dark) 0.28f else 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                if (entry.folder.emoji.isNotBlank()) {
                    Text(
                        text = entry.folder.emoji,
                        style = MaterialTheme.typography.titleMedium,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = folderColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = entry.folder.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (entry.count == 1) "1 item" else "${entry.count} items",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            AppMenuButton(
                items = folderMenuItems(entry, actions),
                contentDescription = "Folder options",
                role = SurfaceRole.Control,
                shape = CircleShape,
                contentPadding = PaddingValues(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Options",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Clean editorial bar directly above the Notebooks grid in Studio Prism mode,
 * grouping Sort, Grid/List switch, and Selection without cluttered pill islands.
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
            .padding(top = 4.dp, bottom = 2.dp),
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
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                ),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
        }

        if (showSelect) {
            TextButton(
                onClick = onToggleSelection,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (selectionMode) "Done ($selectedCount)" else "Select",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectionMode) StudioPrism.cobalt(dark) else scheme.onSurfaceVariant,
                )
            }
        }

        AppMenuButton(
            contentPadding = PaddingValues(0.dp),
            items = sortItems,
            contentDescription = "Sort notebooks",
            role = SurfaceRole.Control,
            shape = RoundedCornerShape(12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(15.dp), tint = scheme.onSurfaceVariant)
            }
        }

        // Single clean segmented Grid / List toggle
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = scheme.surfaceContainer.copy(alpha = if (dark) 0.72f else 0.85f),
            border = BorderStroke(0.75.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (!listView) scheme.surface else Color.Transparent)
                        .clickable { onListViewChange(false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.GridView,
                        contentDescription = "Grid view",
                        modifier = Modifier.size(16.dp),
                        tint = if (!listView) StudioPrism.cobalt(dark) else scheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (listView) scheme.surface else Color.Transparent)
                        .clickable { onListViewChange(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ViewList,
                        contentDescription = "List view",
                        modifier = Modifier.size(16.dp),
                        tint = if (listView) StudioPrism.cobalt(dark) else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
