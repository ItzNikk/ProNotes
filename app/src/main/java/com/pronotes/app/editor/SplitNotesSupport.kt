package com.pronotes.app.editor

import android.app.Application
import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HorizontalSplit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.PageSize
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.library.CoverArt
import com.pronotes.app.library.NotebookShape
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalStudioPrismUi
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.rememberProHaptics
import com.pronotes.app.ui.tactilePressScale
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SplitPickerFilter(val label: String) {
    ALL("All"),
    NOTES("Notebooks"),
    PDFS("PDFs"),
    STARRED("Starred"),
}

private fun formatSplitRelativeTime(epochMs: Long): String {
    val diff = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        mins < 2L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMs))
    }
}

/**
 * Studio Prism visual picker for opening a second note or PDF in Split Notes
 * with real notebook cover / PDF first-page thumbnails, filter counts, grid & list layouts,
 * and 1-tap New Blank Split Note creation.
 */
@Composable
internal fun SplitNotesPickerDialog(
    currentNoteId: String,
    activeSplitNoteId: String?,
    settings: AppSettings,
    darkUi: Boolean,
    onSelectNote: (String) -> Unit,
    onCloseSplit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember(context) { Repository.get(context) }
    val library by repo.library.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val haptics = rememberProHaptics()
    val studioPrism = LocalStudioPrismUi.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SplitPickerFilter.ALL) }
    var gridView by remember { mutableStateOf(true) }
    var creatingBlank by remember { mutableStateOf(false) }

    val availableDocs = remember(library.notebooks, currentNoteId) {
        library.notebooks
            .filter { it.deletedAt == null && it.id != currentNoteId }
            .sortedByDescending { it.modified }
    }
    val filterCounts = remember(availableDocs) {
        mapOf(
            SplitPickerFilter.ALL to availableDocs.size,
            SplitPickerFilter.NOTES to availableDocs.count { !it.fromPdf },
            SplitPickerFilter.PDFS to availableDocs.count { it.fromPdf },
            SplitPickerFilter.STARRED to availableDocs.count { it.favorite },
        )
    }
    val candidates = remember(availableDocs, query, filter) {
        val q = query.trim().lowercase()
        availableDocs
            .asSequence()
            .filter { nb ->
                when (filter) {
                    SplitPickerFilter.ALL -> true
                    SplitPickerFilter.NOTES -> !nb.fromPdf
                    SplitPickerFilter.PDFS -> nb.fromPdf
                    SplitPickerFilter.STARRED -> nb.favorite
                }
            }
            .filter { nb ->
                q.isEmpty() || nb.title.lowercase().contains(q) || nb.shelfCategory.lowercase().contains(q)
            }
            .toList()
    }

    val naturalPicker = com.pronotes.app.ui.LocalNatural.current && !darkUi
    val cardBg = if (naturalPicker) MaterialTheme.colorScheme.background else if (studioPrism) {
        if (darkUi) StudioPrism.DarkSurface else StudioPrism.LightSurface
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardSubBg = if (naturalPicker) MaterialTheme.colorScheme.surface else if (studioPrism) {
        if (darkUi) StudioPrism.DarkContainer else StudioPrism.LightContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = if (studioPrism) {
        if (darkUi) StudioPrism.DarkInk else StudioPrism.LightInk
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val muted = if (studioPrism) {
        if (darkUi) StudioPrism.DarkInkMuted else StudioPrism.LightInkMuted
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val periwinkle = if (naturalPicker) MaterialTheme.colorScheme.primary else StudioPrism.periwinkle(darkUi)
    val mint = StudioPrism.mint(darkUi)
    val coral = if (naturalPicker) Color(0xFF983A42) else StudioPrism.coral(darkUi)
    val tangerine = StudioPrism.tangerine(darkUi)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 600.dp)
                .heightIn(max = 680.dp)
                .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = periwinkle.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(28.dp))
                .border(
                    width = if (studioPrism) 1.5.dp else 1.dp,
                    brush = if (studioPrism) {
                        StudioPrism.aiEnergyAuraBrush(darkUi, alpha = if (darkUi) 0.72f else 0.56f)
                    } else {
                        Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
                    },
                    shape = RoundedCornerShape(28.dp),
                ),
            color = cardBg,
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(periwinkle.copy(alpha = 0.24f), mint.copy(alpha = 0.22f)),
                                    ),
                                )
                                .border(1.dp, periwinkle.copy(alpha = 0.40f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.VerticalSplit,
                                contentDescription = null,
                                tint = periwinkle,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Split Notes",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = if (studioPrism) FontFamily.Serif else MaterialTheme.typography.titleLarge.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = fg,
                            )
                            Text(
                                text = "PICK A SECOND NOTEBOOK OR PDF",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.7.sp,
                                ),
                                color = muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (activeSplitNoteId != null) {
                            val exitInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .tactilePressScale(exitInteraction, pressedScale = 0.92f)
                                    .clip(CircleShape)
                                    .background(coral.copy(alpha = 0.16f))
                                    .border(1.dp, coral.copy(alpha = 0.36f), CircleShape)
                                    .clickable(
                                        interactionSource = exitInteraction,
                                        indication = null,
                                        role = Role.Button,
                                    ) {
                                        haptics.release()
                                        onCloseSplit()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "Exit Split",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = coral,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cardSubBg)
                                .clickable(role = Role.Button) {
                                    haptics.tick()
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = muted, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Quick-create blank split note CTA
                val newNoteInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePressScale(newNoteInteraction, pressedScale = 0.97f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    periwinkle.copy(alpha = if (darkUi) 0.24f else 0.14f),
                                    mint.copy(alpha = if (darkUi) 0.20f else 0.12f),
                                ),
                            ),
                        )
                        .border(1.1.dp, periwinkle.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                        .clickable(
                            enabled = !creatingBlank,
                            interactionSource = newNoteInteraction,
                            indication = null,
                            role = Role.Button,
                        ) {
                            creatingBlank = true
                            haptics.confirm()
                            scope.launch {
                                val nextIndex = (library.notebooks.count { it.title.startsWith("Split Note") } + 1)
                                val newId = repo.createNotebook(
                                    title = "Split Note $nextIndex",
                                    folderId = null,
                                    cover = 0xFF6B5CFF.toInt(),
                                    paper = settings.defaultPaper,
                                    width = PageSize.WIDTH,
                                    height = PageSize.HEIGHT,
                                )
                                creatingBlank = false
                                onSelectNote(newId)
                                onDismiss()
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 40.dp)
                            .clip(NotebookShape)
                            .background(Brush.linearGradient(listOf(periwinkle, mint)))
                            .border(1.dp, Color.White.copy(alpha = 0.32f), NotebookShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (creatingBlank) "Creating blank split note…" else "New Blank Split Note",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                        )
                        Text(
                            text = "Open a fresh notebook side-by-side in one tap",
                            style = MaterialTheme.typography.bodySmall,
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(periwinkle.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "NEW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                            ),
                            color = periwinkle,
                        )
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search notebooks or PDFs…", color = muted) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = muted, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = muted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { query = "" },
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = periwinkle,
                        unfocusedBorderColor = fg.copy(alpha = 0.14f),
                        focusedContainerColor = cardSubBg,
                        unfocusedContainerColor = cardSubBg,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Filter chips + Grid/List view toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SplitPickerFilter.entries.forEach { tab ->
                            val selected = filter == tab
                            val count = filterCounts[tab] ?: 0
                            val chipInteraction = remember { MutableInteractionSource() }
                            val accent = when (tab) {
                                SplitPickerFilter.ALL -> periwinkle
                                SplitPickerFilter.NOTES -> mint
                                SplitPickerFilter.PDFS -> coral
                                SplitPickerFilter.STARRED -> tangerine
                            }
                            Row(
                                modifier = Modifier
                                    .tactilePressScale(chipInteraction, pressedScale = 0.92f)
                                    .clip(CircleShape)
                                    .background(if (selected) accent.copy(alpha = 0.20f) else cardSubBg)
                                    .border(
                                        width = if (selected) 1.2.dp else 0.8.dp,
                                        color = if (selected) accent.copy(alpha = 0.65f) else fg.copy(alpha = 0.10f),
                                        shape = CircleShape,
                                    )
                                    .clickable(
                                        interactionSource = chipInteraction,
                                        indication = null,
                                        role = Role.Tab,
                                    ) {
                                        haptics.tick()
                                        filter = tab
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else muted,
                                )
                                if (count > 0) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = if (selected) accent else muted.copy(alpha = 0.72f),
                                    )
                                }
                            }
                        }
                    }

                    // Toggle between Thumbnail Grid and Compact Thumbnail List
                    val viewToggleSrc = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .tactilePressScale(viewToggleSrc, pressedScale = 0.90f)
                            .clip(CircleShape)
                            .background(cardSubBg)
                            .border(0.9.dp, fg.copy(alpha = 0.12f), CircleShape)
                            .clickable(
                                interactionSource = viewToggleSrc,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = if (gridView) "Switch to list view" else "Switch to thumbnail grid",
                            ) {
                                haptics.tick()
                                gridView = !gridView
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (gridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                            contentDescription = if (gridView) "List view" else "Grid view",
                            tint = periwinkle,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                // Candidate gallery / list with real cover & PDF thumbnails
                if (candidates.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(cardSubBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("No matching documents", style = MaterialTheme.typography.titleSmall, color = fg)
                            Text(
                                "Tap \"New Blank Split Note\" above to create one instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = muted,
                            )
                        }
                    }
                } else if (gridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 128.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(max = 360.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(candidates, key = { it.id }, contentType = { it.fromPdf }) { nb ->
                            SplitPickerThumbnailCard(
                                nb = nb,
                                repo = repo,
                                isActiveSplit = nb.id == activeSplitNoteId,
                                darkUi = darkUi,
                                cardSubBg = cardSubBg,
                                fg = fg,
                                muted = muted,
                                accent = periwinkle,
                                coral = coral,
                                tangerine = tangerine,
                                onClick = {
                                    haptics.confirm()
                                    onSelectNote(nb.id)
                                    onDismiss()
                                },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(candidates, key = { it.id }, contentType = { it.fromPdf }) { nb ->
                            SplitPickerNotebookRow(
                                nb = nb,
                                repo = repo,
                                isActiveSplit = nb.id == activeSplitNoteId,
                                darkUi = darkUi,
                                cardSubBg = cardSubBg,
                                fg = fg,
                                muted = muted,
                                accent = periwinkle,
                                coral = coral,
                                onClick = {
                                    haptics.confirm()
                                    onSelectNote(nb.id)
                                    onDismiss()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPickerThumbnailCard(
    nb: NotebookMeta,
    repo: Repository,
    isActiveSplit: Boolean,
    darkUi: Boolean,
    cardSubBg: Color,
    fg: Color,
    muted: Color,
    accent: Color,
    coral: Color,
    tangerine: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val relTime = remember(nb.modified) { formatSplitRelativeTime(nb.modified) }
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interaction, pressedScale = 0.95f)
            .clip(cardShape)
            .background(if (isActiveSplit) accent.copy(alpha = if (darkUi) 0.22f else 0.12f) else cardSubBg)
            .border(
                width = if (isActiveSplit) 1.6.dp else 0.85.dp,
                color = if (isActiveSplit) accent.copy(alpha = 0.82f) else fg.copy(alpha = 0.09f),
                shape = cardShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Real cover / PDF first-page thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .clip(NotebookShape)
                .border(
                    width = 0.85.dp,
                    color = if (darkUi) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f),
                    shape = NotebookShape,
                ),
        ) {
            CoverArt(
                spec = nb.coverSpec,
                title = nb.title,
                noteDir = repo.noteDirPath(nb.id),
                cacheKey = nb.modified,
                modifier = Modifier.fillMaxSize(),
                showTitle = false,
                drawShadow = false,
                explicitWidth = 128.dp,
                explicitHeight = 164.dp,
                thumbnailLimitPx = 216,
            )
            // Soft bottom scrim for legible badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.44f)),
                        ),
                    ),
            )
            // Top-left type badge (PDF / active)
            if (nb.fromPdf) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(coral.copy(alpha = 0.92f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Outlined.PictureAsPdf,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp),
                    )
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        ),
                        color = Color.White,
                    )
                }
            }
            // Top-right favorite or active OPEN badge
            if (isActiveSplit) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp),
                    )
                    Text(
                        text = "OPEN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        ),
                        color = Color.White,
                    )
                }
            } else if (nb.favorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = null,
                        tint = tangerine,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            // Bottom-right page count badge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.54f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${nb.pageCount}P",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                    ),
                    color = Color.White,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = nb.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(if (nb.fromPdf) "PDF" else nb.paper.label)
                    append(" · ")
                    append(relTime)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                ),
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SplitPickerNotebookRow(
    nb: NotebookMeta,
    repo: Repository,
    isActiveSplit: Boolean,
    darkUi: Boolean,
    cardSubBg: Color,
    fg: Color,
    muted: Color,
    accent: Color,
    coral: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val relTime = remember(nb.modified) { formatSplitRelativeTime(nb.modified) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePressScale(interaction, pressedScale = 0.97f)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActiveSplit) accent.copy(alpha = if (darkUi) 0.20f else 0.12f) else cardSubBg)
            .border(
                width = if (isActiveSplit) 1.35.dp else 0.8.dp,
                color = if (isActiveSplit) accent.copy(alpha = 0.65f) else fg.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Real cover / PDF thumbnail in list view too
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 56.dp)

                .clip(NotebookShape)
                .border(0.8.dp, fg.copy(alpha = 0.14f), NotebookShape),
        ) {
            CoverArt(
                spec = nb.coverSpec,
                title = nb.title,
                noteDir = repo.noteDirPath(nb.id),
                cacheKey = nb.modified,
                modifier = Modifier.fillMaxSize(),
                showTitle = false,
                drawShadow = false,
                explicitWidth = 44.dp,
                explicitHeight = 56.dp,
                thumbnailLimitPx = 100,
            )
            if (nb.fromPdf) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(coral.copy(alpha = 0.90f))
                        .padding(vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = nb.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (nb.favorite) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = null,
                        tint = StudioPrism.tangerine(darkUi),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = buildString {
                    append(if (nb.fromPdf) "PDF" else nb.paper.label.uppercase())
                    append(" · ")
                    append("${nb.pageCount} ${if (nb.pageCount == 1) "PAGE" else "PAGES"}")
                    append(" · ")
                    append(relTime.uppercase())
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.4.sp,
                ),
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isActiveSplit) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "OPEN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent,
                )
            }
        }
    }
}

/**
 * Tactile draggable Split Notes divider inspired by GoodNotes / Flexcil.
 * Drag to smoothly resize the ratio (24%..76%) with magnetic haptic detents at 33%, 50%, 67%.
 * Double-tap the grip to snap back to 50/50. Includes quick Swap, Flip Layout, Switch Note & Close controls.
 */
@Composable
internal fun SplitDividerHandle(
    vertical: Boolean,
    ratio: Float,
    containerExtentPx: Float,
    darkUi: Boolean,
    onRatioChange: (Float) -> Unit,
    onSwapPanes: () -> Unit,
    onToggleOrientation: () -> Unit,
    onPickSecondNote: () -> Unit,
    onCloseSplit: () -> Unit,
) {
    val haptics = rememberProHaptics()
    val studioPrism = LocalStudioPrismUi.current
    val periwinkle = StudioPrism.periwinkle(darkUi)
    val mint = StudioPrism.mint(darkUi)
    val coral = StudioPrism.coral(darkUi)

    var dragging by remember { mutableStateOf(false) }
    var rawRatio by remember { mutableFloatStateOf(ratio) }
    var lastDetent by remember { mutableIntStateOf(-1) }
    LaunchedEffect(ratio, dragging) {
        if (!dragging) rawRatio = ratio
    }

    val pillBg = if (studioPrism) {
        if (darkUi) StudioPrism.DarkSurface.copy(alpha = 0.96f) else StudioPrism.LightSurface.copy(alpha = 0.97f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = if (studioPrism) {
        if (darkUi) StudioPrism.DarkInk else StudioPrism.LightInk
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val railColor by animateColorAsState(
        targetValue = if (dragging) periwinkle else fg.copy(alpha = if (darkUi) 0.18f else 0.14f),
        label = "splitRailColor",
    )
    val gripThickness by animateDpAsState(
        targetValue = if (dragging) 5.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "splitGripThick",
    )

    val detents = floatArrayOf(0.333f, 0.50f, 0.667f)
    val detentTolerance = 0.018f

    val dragModifier = Modifier
        .pointerInput(vertical, containerExtentPx) {
            detectTapGestures(
                onDoubleTap = {
                    haptics.confirm()
                    rawRatio = 0.5f
                    onRatioChange(0.5f)
                },
            )
        }
        .pointerInput(vertical, containerExtentPx) {
            detectDragGestures(
                onDragStart = {
                    dragging = true
                    rawRatio = ratio
                    lastDetent = -1
                    haptics.tick()
                },
                onDragEnd = {
                    dragging = false
                    haptics.release()
                },
                onDragCancel = {
                    dragging = false
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val extent = containerExtentPx.coerceAtLeast(240f)
                    val deltaPx = if (vertical) dragAmount.y else dragAmount.x
                    rawRatio = (rawRatio + deltaPx / extent).coerceIn(0.24f, 0.76f)
                    var snapped = rawRatio
                    var hitDetent = -1
                    for (i in detents.indices) {
                        if (abs(rawRatio - detents[i]) <= detentTolerance) {
                            snapped = detents[i]
                            hitDetent = i
                            break
                        }
                    }
                    if (hitDetent != -1 && hitDetent != lastDetent) {
                        haptics.snap()
                    }
                    lastDetent = hitDetent
                    onRatioChange(snapped)
                },
            )
        }

    val pctA = (ratio * 100f).roundToInt()
    val pctB = 100 - pctA

    Box(
        modifier = Modifier
            .then(if (vertical) Modifier.fillMaxWidth().height(34.dp) else Modifier.fillMaxHeight().width(34.dp))
            .then(dragModifier),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle continuous divider line
        Box(
            modifier = Modifier
                .then(
                    if (vertical) Modifier.fillMaxWidth().height(if (dragging) 2.5.dp else 1.dp)
                    else Modifier.fillMaxHeight().width(if (dragging) 2.5.dp else 1.dp),
                )
                .background(railColor),
        )

        // Floating Studio Prism handle & quick actions capsule
        val capsuleModifier = Modifier
            .shadow(if (dragging) 10.dp else 5.dp, CircleShape, ambientColor = periwinkle.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(pillBg)
            .border(
                width = if (dragging || studioPrism) 1.25.dp else 0.9.dp,
                brush = if (dragging || studioPrism) {
                    StudioPrism.aiEnergyAuraBrush(darkUi, alpha = if (dragging) 0.95f else 0.52f)
                } else {
                    Brush.linearGradient(listOf(fg.copy(alpha = 0.16f), fg.copy(alpha = 0.16f)))
                },
                shape = CircleShape,
            )
            .padding(
                horizontal = if (vertical) 8.dp else 3.dp,
                vertical = if (vertical) 3.dp else 8.dp,
            )

        if (vertical) {
            Row(
                modifier = capsuleModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SplitHandleActionButton(
                    icon = Icons.Outlined.SwapVert,
                    label = "Swap panes",
                    tint = periwinkle,
                    onClick = { haptics.tap(); onSwapPanes() },
                )
                SplitHandleActionButton(
                    icon = Icons.Outlined.VerticalSplit,
                    label = "Side-by-side split",
                    tint = mint,
                    onClick = { haptics.tap(); onToggleOrientation() },
                )
                // Tactile drag bar / live ratio readout
                if (dragging) {
                    Text(
                        text = "$pctA·$pctB",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = periwinkle,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(gripThickness)
                            .clip(CircleShape)
                            .background(periwinkle.copy(alpha = 0.72f)),
                    )
                }
                SplitHandleActionButton(
                    icon = Icons.Outlined.Description,
                    label = "Switch split note",
                    tint = fg.copy(alpha = 0.85f),
                    onClick = { haptics.tap(); onPickSecondNote() },
                )
                SplitHandleActionButton(
                    icon = Icons.Outlined.Close,
                    label = "Close split",
                    tint = coral,
                    onClick = { haptics.release(); onCloseSplit() },
                )
            }
        } else {
            Column(
                modifier = capsuleModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SplitHandleActionButton(
                    icon = Icons.Outlined.SwapHoriz,
                    label = "Swap panes",
                    tint = periwinkle,
                    onClick = { haptics.tap(); onSwapPanes() },
                )
                SplitHandleActionButton(
                    icon = Icons.Outlined.HorizontalSplit,
                    label = "Top-bottom split",
                    tint = mint,
                    onClick = { haptics.tap(); onToggleOrientation() },
                )
                if (dragging) {
                    Text(
                        text = "$pctA%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        ),
                        color = periwinkle,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(gripThickness)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(periwinkle.copy(alpha = 0.72f)),
                    )
                }
                SplitHandleActionButton(
                    icon = Icons.Outlined.Description,
                    label = "Switch split note",
                    tint = fg.copy(alpha = 0.85f),
                    onClick = { haptics.tap(); onPickSecondNote() },
                )
                SplitHandleActionButton(
                    icon = Icons.Outlined.Close,
                    label = "Close split",
                    tint = coral,
                    onClick = { haptics.release(); onCloseSplit() },
                )
            }
        }
    }
}

@Composable
private fun SplitHandleActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(24.dp)
            .tactilePressScale(interaction, pressedScale = 0.86f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
    }
}

/**
 * Compact floating Studio Prism pill shown at the top of each pane while Split Notes is active,
 * showing active editing focus, note title, page counter, and 1-tap "+ Page" button.
 */
@Composable
internal fun SplitPaneFocusBadge(
    title: String,
    pageIndex: Int,
    pageCount: Int,
    focused: Boolean,
    accent: Color,
    darkUi: Boolean,
    readOnly: Boolean,
    onFocus: () -> Unit,
    onAddPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberProHaptics()
    val studioPrism = LocalStudioPrismUi.current
    val bg = if (studioPrism) {
        if (darkUi) StudioPrism.DarkSurface.copy(alpha = if (focused) 0.94f else 0.78f)
        else StudioPrism.LightSurface.copy(alpha = if (focused) 0.95f else 0.82f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (focused) 0.94f else 0.78f)
    }
    val fg = if (studioPrism) {
        if (darkUi) StudioPrism.DarkInk else StudioPrism.LightInk
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor by animateColorAsState(
        targetValue = if (focused) accent.copy(alpha = 0.80f) else fg.copy(alpha = 0.12f),
        label = "splitBadgeBorder",
    )
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .tactilePressScale(interaction, pressedScale = 0.95f)
            .shadow(if (focused) 6.dp else 2.dp, CircleShape, ambientColor = accent.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(bg)
            .border(if (focused) 1.35.dp else 0.8.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Focus $title",
            ) {
                haptics.tick()
                onFocus()
            }
            .padding(start = 10.dp, end = if (readOnly) 10.dp else 5.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (focused) accent else fg.copy(alpha = 0.26f)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (studioPrism) FontFamily.Serif else MaterialTheme.typography.labelMedium.fontFamily,
                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg.copy(alpha = if (focused) 1f else 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 136.dp),
        )
        Text(
            text = "${(pageIndex + 1).coerceAtLeast(1)}/${pageCount.coerceAtLeast(1)}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
            ),
            color = if (focused) accent else fg.copy(alpha = 0.55f),
        )
        if (!readOnly) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2755CC))
                    .clickable(role = Role.Button, onClickLabel = "Add page to $title") {
                        haptics.tap()
                        onFocus()
                        onAddPage()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add page", tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
    }
}

/**
 * Fully interactive secondary note/PDF pane for Split Notes.
 * Supports full stylus/finger ink, erasing, scribble-to-erase, shapes, lasso, inline text, sticky notes,
 * undo/redo, page navigation, and seamless focus handoff to the shared toolbar.
 */
@Composable
internal fun SplitSecondaryCanvasPane(
    splitNoteId: String,
    primaryVm: EditorViewModel,
    settings: AppSettings,
    darkUi: Boolean,
    focused: Boolean,
    onFocus: () -> Unit,
    onBindVm: (EditorViewModel?, NoteCanvasView?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val density = LocalDensity.current.density
    val store = remember(context) { SettingsStore.get(context) }
    val reduceMotion = LocalReduceMotion.current
    val splitVm: EditorViewModel = viewModel(
        key = "split_$splitNoteId",
        factory = viewModelFactory { initializer { EditorViewModel(app, splitNoteId) } },
    )
    val splitSettings by splitVm.settingsFlow.collectAsStateWithLifecycle()
    var splitCanvas by remember(splitNoteId) { mutableStateOf<NoteCanvasView?>(null) }
    var paneSize by remember { mutableStateOf(IntSize.Zero) }

    // Mirror primary pen/tool choice on initial open so writing across panes feels effortless.
    LaunchedEffect(splitNoteId) {
        splitVm.tool = primaryVm.tool
        splitVm.penType = primaryVm.penType
        splitVm.penStyle = primaryVm.penStyle
        splitVm.highlighterStyle = primaryVm.highlighterStyle
        splitVm.crayonStyle = primaryVm.crayonStyle
        splitVm.shapeStyle = primaryVm.shapeStyle
        splitVm.shapeKind = primaryVm.shapeKind
        splitVm.eraserSize = primaryVm.eraserSize
        splitVm.eraserCustomDp = primaryVm.eraserCustomDp
    }

    LaunchedEffect(splitVm, splitCanvas) {
        onBindVm(splitVm, splitCanvas)
    }

    DisposableEffect(splitVm) {
        onDispose {
            splitVm.onRequestCommitText?.invoke()
            splitVm.saveNow()
            splitVm.onPagesChanged = null
            splitVm.onScrollTo = null
            splitVm.onRedraw = null
            splitVm.onFocusRect = null
            onBindVm(null, null)
        }
    }

    LaunchedEffect(splitCanvas) {
        val c = splitCanvas ?: return@LaunchedEffect
        splitVm.onPagesChanged = {
            c.startPage = splitVm.pageIndex
            c.setPages(splitVm.pages.toList())
        }
        splitVm.onScrollTo = { i -> c.scrollToPage(i, animate = true) }
        splitVm.onRedraw = { c.redraw() }
        splitVm.toScreen = { pg, r -> c.pageToScreen(pg, r) }
        splitVm.fitMindMapOnCanvas = { pg, r -> c.fitRect(pg, r) }
        splitVm.onFocusRect = { pg, r, anim -> c.focusStickyRect(pg, r, animate = anim) }
        c.settings = splitVm.settingsFlow.value
        c.startPage = splitVm.pageIndex
        c.setPages(splitVm.pages.toList())
    }
    LaunchedEffect(splitVm.tool, splitCanvas) { splitCanvas?.tool = splitVm.tool }
    LaunchedEffect(splitSettings, settings, splitCanvas) { splitCanvas?.settings = splitSettings }
    LaunchedEffect(darkUi, splitCanvas) { splitCanvas?.darkUi = darkUi }
    LaunchedEffect(splitVm.textEdit, splitVm.stickyEdit, splitCanvas) {
        splitCanvas?.editingTextItemId = splitVm.textEdit?.existing?.id
        splitCanvas?.editingStickyItemId = splitVm.stickyEdit?.item?.takeIf { !it.collapsed }?.id
    }

    val mint = StudioPrism.mint(darkUi)
    val borderColor by animateColorAsState(
        targetValue = if (focused) mint.copy(alpha = 0.72f) else Color.Transparent,
        label = "splitPaneBorder",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { paneSize = it }
            .pointerInput(splitNoteId) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed && !it.previousPressed }) {
                            onFocus()
                        }
                    }
                }
            }
            .border(if (focused) 2.dp else 0.dp, borderColor, RoundedCornerShape(10.dp)),
    ) {
        if (splitVm.loaded) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    NoteCanvasView(ctx, object : CanvasHost {
                        override fun brush(tool: Tool) = splitVm.brushFor(tool)
                        override fun activePenType() = splitVm.penType
                        override fun shapeKind() = splitVm.shapeKind
                        override fun eraserRadius() = splitVm.eraserRadiusPx(density)
                        override fun tapeColor() = splitVm.tapeColor
                        override fun tapeFreehand() = splitVm.tapeFreehand
                        override fun tapeMode() = splitVm.tapeMode
                        override fun onFreshInk(page: Int, ink: List<InkItem>) = splitVm.queueHandwriting(page, ink)
                        override fun beginEdit(page: Int) = splitVm.beginEdit(page)
                        override fun setItems(page: Int, items: List<PageItem>) = splitVm.setItems(page, items)
                        override fun commitPageItemsEdit(changes: Map<Int, List<PageItem>>) =
                            splitVm.commitPageItemsEdit(changes)
                        override fun onSelectionChanged(page: Int, ids: Set<Long>, screenBounds: RectF?) =
                            splitVm.onSelection(page, ids, screenBounds)
                        override fun onPdfLassoRegion(page: Int, rect: RectF, screenBounds: RectF, outline: List<Pt>?) =
                            splitVm.onPdfLassoRegion(page, rect, screenBounds, outline)
                        override fun onTextTap(page: Int, x: Float, y: Float, existing: TextItem?) {
                            splitVm.openInlineTextBox(page, x, y, existing)
                        }
                        override fun onTextBoxPlace(page: Int, x: Float, y: Float, w: Float, h: Float) {
                            splitVm.openInlineTextBox(page, x, y, existing = null, boxWidth = w, boxHeight = h)
                        }
                        override fun isKeyboardMode(): Boolean = splitVm.keyboardMode
                        override fun onPageTap(page: Int, x: Float, y: Float) {
                            if (splitVm.keyboardMode) splitVm.tapToTypeOnPage(page, x, y)
                        }
                        override fun onStickyTap(page: Int, x: Float, y: Float, existing: StickyItem?) =
                            splitVm.openSticky(page, x, y, existing)
                        override fun onStickyToggleCollapse(page: Int, sticky: StickyItem) =
                            splitVm.toggleStickyCollapse(page, sticky)
                        override fun onStickyAutoCollapseOutside(page: Int, x: Float, y: Float) =
                            splitVm.collapseExpandedStickiesOutside(page, x, y)
                        override fun onStickyTogglePin(page: Int, sticky: StickyItem) =
                            splitVm.toggleStickyPin(page, sticky)
                        override fun onStickyChecklistToggle(page: Int, sticky: StickyItem, lineIndex: Int) =
                            splitVm.toggleStickyCheckLine(page, sticky, lineIndex)
                        override fun onStickyFlipPage(page: Int, sticky: StickyItem, delta: Int) =
                            splitVm.flipStickyPage(page, sticky, delta)
                        override fun onStickyJumpNote(page: Int, sticky: StickyItem, delta: Int) {
                            splitVm.jumpToAdjacentSticky(page, sticky.id, delta, openPopup = false)
                        }
                        override fun stickyNavStatus(stickyId: Long): Pair<Int, Int>? =
                            splitVm.stickyNavStatus(stickyId)
                        override fun onStickyAddPage(page: Int, sticky: StickyItem) =
                            splitVm.addStickyPage(page, sticky)
                        override fun onWebLinkTap(page: Int, x: Float, y: Float, existing: WebLinkItem?) =
                            splitVm.openWebLink(page, x, y, existing)
                        override fun onTableTap(page: Int, item: TableItem, row: Int, col: Int) =
                            splitVm.openTableEditor(page, item, row, col)
                        override fun onTableCheckboxToggle(page: Int, item: TableItem, row: Int, col: Int) =
                            splitVm.toggleTableCheckbox(page, item, row, col)
                        override fun onTableToolTap(page: Int, x: Float, y: Float) =
                            splitVm.openAddTable(page, x, y)
                        override fun onDiagramTap(page: Int, item: DiagramItem) =
                            splitVm.openDiagramEditor(page, item)
                        override fun onDiagramToolTap(page: Int, x: Float, y: Float) =
                            splitVm.openAddDiagram(page, x, y)
                        override fun onMindMapTap(page: Int, x: Float, y: Float, existing: MindNodeItem?) =
                            splitVm.onMindMapTap(page, x, y, existing)
                        override fun onCurrentPage(index: Int) = splitVm.onCurrentPage(index)
                        override fun onPullAddPage() = splitVm.addPage(atEnd = true)
                        override fun onAddPageForDrop() = splitVm.addPage(atEnd = true, autoScroll = false)
                        override fun undo() = splitVm.undo()
                        override fun redo() = splitVm.redo()
                        override fun pdfBitmap(page: Page, widthPx: Int, onReady: () -> Unit) =
                            splitVm.pdfBitmap(page, widthPx, onReady)
                        override fun pdfCachedWidth(pdfPage: Int) = splitVm.pdfCachedWidth(pdfPage)
                        override fun pdfDetail(page: Int) = splitVm.pdfDetail(page)
                        override fun tapePattern() = splitVm.tapePattern
                        override fun onPenActive(active: Boolean) { splitVm.penActive = active }
                        override fun requestDetail(wants: List<Triple<Int, RectF, Float>>, onReady: () -> Unit) =
                            splitVm.requestDetail(wants, onReady)
                        override fun highlights(page: Int) = splitVm.highlights(page)
                        override fun activeHighlight() = splitVm.activeHighlight()
                        override fun shapeFill() = splitVm.shapeFill()
                        override fun onCircleCandidate(screenBounds: RectF?) = Unit
                        override fun onCircleSelect(active: Boolean) = splitVm.circleSelect(active)
                        override fun linkEnds() = splitVm.linkEnds()
                        override fun onAreaPicked(page: Int, rect: RectF) = splitVm.onAreaPicked(page, rect)
                        override fun onLinkTarget(page: Int, x: Float, y: Float) = splitVm.finishLink(page, x, y)
                        override fun onLinkLongPress(id: String) { splitVm.linkToDelete = id }
                        override fun onTextPress(page: Int, x: Float, y: Float) = splitVm.textPress(page, x, y)
                        override fun onTextDrag(x: Float, y: Float) = splitVm.textDrag(x, y)
                        override fun onTextEnd(screen: RectF?) = splitVm.textEnd(screen)
                        override fun onTextClear() { if (splitVm.textSel != null) splitVm.clearTextSel() }
                        override fun textSelection(page: Int) = splitVm.textSelection(page)
                        override fun onOpenUrl(url: String) = splitVm.openExternalUrl(url)
                        override fun onEraserLifted() = splitVm.onEraserLifted()
                        override fun onZoom(percent: Int?) = splitVm.onZoom(percent)
                        override fun penProfile(deviceName: String) = store.registerPen(deviceName)
                        override fun onPenButton(doubleClick: Boolean, x: Float, y: Float, deviceName: String, directAction: com.pronotes.app.data.PenAction?) {
                            if (splitVm.readOnly) return
                            val prof = store.registerPen(deviceName)
                            when (directAction ?: if (doubleClick) prof.doubleClick else prof.click) {
                                com.pronotes.app.data.PenAction.UNDO -> splitVm.undo()
                                com.pronotes.app.data.PenAction.TOGGLE_ERASER ->
                                    splitVm.tool = if (splitVm.tool == Tool.ERASER) Tool.PEN else Tool.ERASER
                                com.pronotes.app.data.PenAction.LAST_TOOL -> splitVm.swapToPrevious()
                                else -> Unit
                            }
                        }
                        override fun hoverInk(): Pair<Int, Float>? = splitVm.hoverInk()
                        override fun onWriteBoxDoubleTap(page: Int, item: WriteBoxItem) =
                            splitVm.toggleWriteBox(page, item)
                        override fun onPlaceWriteBox(page: Int, x: Float, y: Float, w: Float, h: Float) =
                            splitVm.placeWriteBox(page, x, y, w, h)
                        override fun onAutoConvertWriteBox(page: Int, boxId: Long) =
                            splitVm.autoConvertWriteBox(page, boxId)
                        override fun onSelectWriteBox(page: Int, boxId: Long?) =
                            splitVm.selectWriteBox(page, boxId)
                        override fun readAloudLineRects(page: Int, sentence: String) =
                            splitVm.readAloudLineRects(page, sentence)
                        override fun readAloudLetterTrack(page: Int, sentence: String) =
                            splitVm.readAloudLetterTrack(page, sentence)
                        override fun onHint(message: String) = splitVm.showHint(message)
                        override fun onScribbleErased() = splitVm.onScribbleErased()
                        override fun onQuickConvertInk(page: Int, ids: Set<Long>) {
                            splitVm.convertSelectionToText()
                        }
                        override fun onEmptyPageLongPress(page: Int, x: Float, y: Float, screenX: Float, screenY: Float) = Unit
                    }).also {
                        it.renderer = splitVm.renderer().apply {
                            stickyNavLookup = { id -> splitVm.stickyNavStatus(id) }
                        }
                        it.settings = splitSettings
                        it.tool = splitVm.tool
                        it.darkUi = darkUi
                        splitCanvas = it
                    }
                },
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Opening split note…",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Serif),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Inline text & sticky editors inside the secondary split pane
        splitVm.textEdit?.let { edit ->
            androidx.compose.runtime.key(edit) {
                InlinePageTextEditor(
                    vm = splitVm,
                    edit = edit,
                    canvas = splitCanvas,
                    areaSize = paneSize,
                    darkUi = darkUi,
                )
            }
        }
        splitVm.stickyEdit?.let { edit ->
            androidx.compose.runtime.key(edit.item.id) {
                InlineStickyNoteEditor(
                    vm = splitVm,
                    edit = edit,
                    canvas = splitCanvas,
                    areaSize = paneSize,
                    darkUi = darkUi,
                )
            }
        }

        // Floating pane focus & page badge
        AnimatedVisibility(
            visible = !splitVm.penActive,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp, start = 8.dp, end = 8.dp),
        ) {
            SplitPaneFocusBadge(
                title = splitVm.title,
                pageIndex = splitVm.pageIndex,
                pageCount = splitVm.pages.size,
                focused = focused,
                accent = mint,
                darkUi = darkUi,
                readOnly = splitVm.readOnly,
                onFocus = onFocus,
                onAddPage = { splitVm.addPage(atEnd = true) },
            )
        }

        // Selection menu for lasso inside the secondary pane
        EditorSelectionMenuOverlay(
            vm = splitVm,
            canvas = splitCanvas,
            areaSize = paneSize,
            density = density,
            reduceMotion = reduceMotion,
            onShareImage = {},
        )
    }
}
