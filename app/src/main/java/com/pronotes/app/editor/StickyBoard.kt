package com.pronotes.app.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.AppDialog

private data class StickyBoardEntry(
    val pageIndex: Int,
    val sticky: StickyItem,
    val inkCount: Int,
)

/**
 * Notein-inspired Notes & Comments manager across the notebook:
 * search, status & color filters, Fold All / Expand All actions, quick Copy/Lock/Fold/Delete,
 * and 1-tap jump to page + open floating pop-up note card.
 */
@Composable
fun StickyBoard(vm: EditorViewModel, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var colorFilter by remember { mutableStateOf<Int?>(null) }
    // 0 = All, 1 = Pins (collapsed), 2 = On page (expanded)
    var stateFilter by remember { mutableIntStateOf(0) }

    val allEntries = remember(vm.pages.toList()) {
        vm.pages.flatMapIndexed { pageIdx, page ->
            val inks = page.items.filterIsInstance<InkItem>()
            page.items.filterIsInstance<StickyItem>().map { s ->
                val paper = s.paperBounds
                val count = inks.count { ink ->
                    paper.contains(ink.bounds.centerX(), ink.bounds.centerY())
                }
                StickyBoardEntry(pageIdx, s, count)
            }
        }
    }

    val filtered = remember(allEntries, query, colorFilter, stateFilter) {
        val q = query.trim().lowercase()
        allEntries.filter { entry ->
            val colorOk = colorFilter == null || entry.sticky.color == colorFilter
            val stateOk = when (stateFilter) {
                1 -> entry.sticky.collapsed
                2 -> !entry.sticky.collapsed
                else -> true
            }
            val queryOk = q.isEmpty() ||
                entry.sticky.title.lowercase().contains(q) ||
                entry.sticky.allText().lowercase().contains(q)
            colorOk && stateOk && queryOk
        }
    }

    val hasExpanded = remember(allEntries) { allEntries.any { !it.sticky.collapsed } }
    val hasCollapsed = remember(allEntries) { allEntries.any { it.sticky.collapsed } }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Notes & Comments (${allEntries.size})", fontWeight = FontWeight.SemiBold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (hasExpanded) {
                        IconButton(
                            onClick = { vm.collapseAllStickies() },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.UnfoldLess,
                                contentDescription = "Fold all notes to pins",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (hasCollapsed) {
                        IconButton(
                            onClick = { vm.expandAllStickies() },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.UnfoldMore,
                                contentDescription = "Expand all notes on page",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            val idx = vm.pageIndex
                            val p = vm.pages.getOrNull(idx)
                            if (p != null) {
                                vm.openSticky(idx, p.width * 0.5f, p.height * 0.35f, null)
                            }
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("New")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (allEntries.isNotEmpty()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Search notes & comments…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Status + color filter bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(0 to "All", 1 to "Pins", 2 to "On page").forEach { (idx, label) ->
                            val sel = stateFilter == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                    .border(
                                        width = if (sel) 1.4.dp else 0.dp,
                                        color = if (sel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { stateFilter = idx }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        StickyColors.forEach { c ->
                            val sel = colorFilter == c
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        width = if (sel) 2.2.dp else 1.dp,
                                        color = if (sel) MaterialTheme.colorScheme.onSurface else Color.Black.copy(alpha = 0.22f),
                                        shape = CircleShape,
                                    )
                                    .clickable { colorFilter = if (sel) null else c },
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (allEntries.isEmpty()) "No collapsible notes or comments yet."
                            else "No matching notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.sticky.id }) { entry ->
                            val sticky = entry.sticky
                            val lum = android.graphics.Color.luminance(sticky.color)
                            val fg = if (lum < 0.38f) Color.White else Color(0xFF1F2937)
                            val fgMuted = fg.copy(alpha = 0.65f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(sticky.color))
                                    .border(1.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        vm.onScrollTo?.invoke(entry.pageIndex)
                                        vm.openSticky(entry.pageIndex, sticky.x, sticky.y, sticky)
                                        onDismiss()
                                    }
                                    .padding(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        sticky.title.ifBlank { "Note" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(sticky.allText()))
                                            vm.showHint("Copied note text")
                                        },
                                        modifier = Modifier.size(22.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy note text",
                                            tint = fgMuted,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { vm.toggleStickyPin(entry.pageIndex, sticky) },
                                        modifier = Modifier.size(22.dp),
                                    ) {
                                        Icon(
                                            if (sticky.pinned) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                            contentDescription = if (sticky.pinned) "Unlock" else "Lock",
                                            tint = if (sticky.pinned) fg else fgMuted,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { vm.toggleStickyCollapse(entry.pageIndex, sticky) },
                                        modifier = Modifier.size(22.dp),
                                    ) {
                                        Icon(
                                            if (sticky.collapsed) Icons.Outlined.UnfoldMore else Icons.Outlined.UnfoldLess,
                                            contentDescription = if (sticky.collapsed) "Show on page" else "Fold to pin",
                                            tint = fg,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { vm.deleteStickyItem(entry.pageIndex, sticky) },
                                        modifier = Modifier.size(22.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete note",
                                            tint = fgMuted,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                val preview = sticky.allText().ifBlank { sticky.text }
                                Text(
                                    preview.ifBlank {
                                        if (entry.inkCount > 0) "Handwritten note" else "Empty note"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (preview.isBlank()) fgMuted else fg,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.heightIn(min = 38.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "P.${entry.pageIndex + 1} · " + if (sticky.collapsed) "Pin" else "On page",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fgMuted,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (entry.inkCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(fg.copy(alpha = 0.12f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                "${entry.inkCount} ink",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = fg,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
