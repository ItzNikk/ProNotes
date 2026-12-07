package com.pronotes.app.library

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    val greeting = remember { studioPrismGreeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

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
        // Editorial Serif Greeting with underline + Nothing-style Monospace Counter + Orange-Pink Gradient Folder Button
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
                    GradientTitle(
                        text = greeting,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    )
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
                                Color(0xFFFF7A18).copy(alpha = if (dark) 0.20f else 0.12f),
                                Color(0xFFFF3D8B).copy(alpha = if (dark) 0.20f else 0.12f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.8.dp,
                        brush = com.pronotes.app.ui.orangePinkGradientBrush(),
                        shape = CircleShape,
                    )
                    .clickable(interactionSource = folderSrc, indication = null, onClick = onNewFolder)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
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

        // Playful Multi-Color 4-Action Quick Create Strip (Coral, Berry, Mint, Tangerine — never monochrome blue!)
        val actions = remember(dark) {
            listOf(
                QuickStudioAction("Notebook", "CUSTOM COVER", Icons.Rounded.AutoStories, StudioPrism.coral(dark)),
                QuickStudioAction("Quick Note", "INSTANT PAGE", Icons.Rounded.Bolt, StudioPrism.berry(dark)),
                QuickStudioAction("Whiteboard", "INFINITE", Icons.Rounded.Gesture, StudioPrism.mint(dark)),
                QuickStudioAction("Import PDF", "DOCS & BOOKS", Icons.Rounded.UploadFile, StudioPrism.tangerine(dark)),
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
        color = scheme.surface.copy(alpha = if (dark) 0.92f else 0.98f),
        border = BorderStroke(1.35.dp, StudioPrism.aiEnergyAuraBrush(dark, alpha = if (dark) 0.62f else 0.48f)),
        shadowElevation = if (dark) 3.dp else 5.dp,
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
                            StudioPrism.coral(dark).copy(alpha = if (dark) 0.14f else 0.07f),
                            StudioPrism.berry(dark).copy(alpha = if (dark) 0.10f else 0.05f),
                            StudioPrism.amber(dark).copy(alpha = if (dark) 0.08f else 0.04f),
                        ),
                    ),
                ),
        ) {
            // Subtle Nothing-style dot-matrix accent on right side
            StudioPrismDotMatrix(
                color = (if (dark) Color.White else StudioPrism.BerryLight).copy(alpha = if (dark) 0.06f else 0.06f),
                modifier = Modifier.matchParentSize(),
                spacingDp = 11f,
                radiusDp = 1.1f,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 60.dp, height = 78.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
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
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surface.copy(alpha = if (dark) 0.88f else 0.96f),
        border = BorderStroke(1.15.dp, action.accent.copy(alpha = if (dark) 0.36f else 0.28f)),
        modifier = modifier
            .tactilePressScale(src, pressedScale = 0.965f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(action.accent.copy(alpha = if (dark) 0.13f else 0.08f))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(action.accent.copy(alpha = if (dark) 0.26f else 0.15f))
                    .border(1.dp, action.accent.copy(alpha = if (dark) 0.34f else 0.22f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = action.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = action.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = action.accent.copy(alpha = if (dark) 0.88f else 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
                    .border(1.2.dp, selectBorder.copy(alpha = 0.75f), CircleShape)
                    .clickable(interactionSource = selectSrc, indication = null, onClick = onToggleSelection)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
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
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = scheme.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(15.dp), tint = StudioPrism.tangerine(dark))
            }
        }

        // Extra-round capsule Grid / List toggle with playful Mint & Berry active tints
        Surface(
            shape = CircleShape,
            color = scheme.surfaceContainer.copy(alpha = if (dark) 0.78f else 0.90f),
            border = BorderStroke(1.dp, StudioPrism.energyBorderBrush(dark, alpha = 0.34f)),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (!listView) StudioPrism.mint(dark).copy(alpha = if (dark) 0.28f else 0.18f) else Color.Transparent)
                        .clickable { onListViewChange(false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.GridView,
                        contentDescription = "Grid view",
                        modifier = Modifier.size(16.dp),
                        tint = if (!listView) StudioPrism.mint(dark) else scheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (listView) StudioPrism.berry(dark).copy(alpha = if (dark) 0.28f else 0.18f) else Color.Transparent)
                        .clickable { onListViewChange(true) },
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
