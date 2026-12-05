package com.pronotes.app.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class CommentSidebarEntry(
    val pageIndex: Int,
    val sticky: StickyItem,
    val mainText: String,
    val replies: List<String>,
    val inkCount: Int,
)

/**
 * Exact Notein-style right-sidebar Comments panel:
 * slides in cleanly along the right edge, lists every comment across the notebook
 * with color-coded left bars, page badges, threaded reply previews, search & color filtering,
 * and 1-tap jump to the comment's page + pop open its floating card.
 */
@Composable
fun StickyBoard(
    visible: Boolean,
    vm: EditorViewModel,
    darkUi: Boolean,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var colorFilter by remember { mutableStateOf<Int?>(null) }

    val allEntries = remember(visible, vm.pages.toList()) {
        if (!visible) emptyList()
        else vm.pages.flatMapIndexed { pageIdx, page ->
            val inks = page.items.filterIsInstance<InkItem>()
            page.items.filterIsInstance<StickyItem>().map { s ->
                val pagesList = s.resolvedPages()
                val mainText = pagesList.firstOrNull().orEmpty()
                val replies = pagesList.drop(1).filter { it.isNotBlank() }
                val paper = s.paperBounds
                val count = inks.count { ink ->
                    paper.contains(ink.bounds.centerX(), ink.bounds.centerY())
                }
                CommentSidebarEntry(
                    pageIndex = pageIdx,
                    sticky = s,
                    mainText = mainText,
                    replies = replies,
                    inkCount = count,
                )
            }
        }
    }

    val filtered = remember(allEntries, query, colorFilter) {
        val q = query.trim().lowercase()
        allEntries.filter { entry ->
            val colorOk = colorFilter == null || entry.sticky.color == colorFilter
            val queryOk = q.isEmpty() ||
                entry.mainText.lowercase().contains(q) ||
                entry.replies.any { it.lowercase().contains(q) } ||
                entry.sticky.title.lowercase().contains(q)
            colorOk && queryOk
        }
    }

    val hasExpanded = remember(allEntries) { allEntries.any { !it.sticky.collapsed } }
    val filterColors = remember(allEntries) {
        val extras = allEntries.map { it.sticky.color }.distinct().filter { it !in NoteinCommentColors }
        NoteinCommentColors + extras
    }

    val panelBg = if (darkUi) Color(0xFF1B2028) else Color(0xFFFFFFFF)
    val itemBg = if (darkUi) Color(0xFF232934) else Color(0xFFF8FAFC)
    val searchBg = if (darkUi) Color(0xFF252B36) else Color(0xFFF1F5F9)
    val borderCol = if (darkUi) Color.White.copy(alpha = 0.09f) else Color(0xFFE2E8F0)
    val textPrimary = if (darkUi) Color(0xFFF3F4F6) else Color(0xFF1E293B)
    val textMuted = if (darkUi) Color(0xFF9CA3AF) else Color(0xFF64748B)
    val accentBlue = Color(0xFF3B82F6)

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle tap-to-dismiss scrim on the left
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150, easing = FastOutLinearInEasing)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (darkUi) 0.36f else 0.16f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        // Right-docked Notein Comments sidebar
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                initialOffsetX = { it },
            ) + fadeIn(tween(140, easing = FastOutSlowInEasing)),
            exit = slideOutHorizontally(
                animationSpec = tween(175, easing = FastOutLinearInEasing),
                targetOffsetX = { it },
            ) + fadeOut(tween(130, easing = FastOutLinearInEasing)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 280.dp, max = 336.dp)
                    .fillMaxWidth(0.84f)
                    .shadow(18.dp)
                    .background(panelBg)
                    .border(width = 0.75.dp, color = borderCol)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Header bar: Comments (N)  +  [Fold all]  [+]  [X]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Comments",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(searchBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${allEntries.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = textMuted,
                            )
                        }
                    }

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
                                    contentDescription = "Collapse all comments to pins",
                                    tint = textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val idx = vm.pageIndex
                                val p = vm.pages.getOrNull(idx)
                                if (p != null) {
                                    vm.openSticky(idx, p.width * 0.5f, p.height * 0.35f, null)
                                }
                                onDismiss()
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Add comment",
                                tint = accentBlue,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Close comments",
                                tint = textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = borderCol, thickness = 0.75.dp)

                if (allEntries.isNotEmpty()) {
                    // Search + 5-color dot filter bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(searchBg)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = null,
                                tint = textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search comments…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textMuted,
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = textPrimary),
                                    cursorBrush = SolidColor(accentBlue),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (query.isNotEmpty()) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = textMuted,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { query = "" },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val allSelected = colorFilter == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (allSelected) accentBlue.copy(alpha = 0.14f) else searchBg)
                                    .border(
                                        width = if (allSelected) 1.dp else 0.dp,
                                        color = if (allSelected) accentBlue else Color.Transparent,
                                        shape = RoundedCornerShape(7.dp),
                                    )
                                    .clickable { colorFilter = null }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "All",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (allSelected) accentBlue else textMuted,
                                )
                            }

                            filterColors.forEach { c ->
                                val selected = colorFilter == c
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(
                                            width = if (selected) 2.2.dp else 1.dp,
                                            color = if (selected) textPrimary else Color.Black.copy(alpha = 0.16f),
                                            shape = CircleShape,
                                        )
                                        .clickable { colorFilter = if (selected) null else c },
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = textMuted.copy(alpha = 0.55f),
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = if (allEntries.isEmpty()) "No comments yet" else "No matching comments",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary,
                            )
                            Text(
                                text = if (allEntries.isEmpty()) {
                                    "Tap + above or tap on any page with the comment tool to add a pin."
                                } else {
                                    "Try clearing the search or color filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = textMuted,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.sticky.id }) { entry ->
                            val sticky = entry.sticky
                            val accent = Color(sticky.color)
                            val isActive = vm.stickyEdit?.item?.id == sticky.id

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(itemBg)
                                    .border(
                                        width = if (isActive) 1.4.dp else 0.75.dp,
                                        color = if (isActive) accent else borderCol,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable {
                                        vm.onScrollTo?.invoke(entry.pageIndex)
                                        vm.openSticky(entry.pageIndex, sticky.x, sticky.y, sticky)
                                        onDismiss()
                                    },
                            ) {
                                // Notein signature colored left accent bar
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(accent),
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 11.dp, end = 8.dp, top = 9.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "Page ${entry.pageIndex + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textMuted,
                                            )
                                            if (entry.replies.isNotEmpty()) {
                                                Text(
                                                    text = "· ${entry.replies.size} ${if (entry.replies.size == 1) "reply" else "replies"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accentBlue,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                            if (entry.inkCount > 0) {
                                                Text(
                                                    text = "· ${entry.inkCount} ink",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = textMuted,
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { vm.deleteStickyItem(entry.pageIndex, sticky) },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete comment",
                                                tint = textMuted.copy(alpha = 0.8f),
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }

                                    val hasMain = entry.mainText.isNotBlank()
                                    Text(
                                        text = when {
                                            hasMain -> entry.mainText
                                            entry.inkCount > 0 -> "Handwritten comment"
                                            else -> "Empty comment"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            fontStyle = if (hasMain) FontStyle.Normal else FontStyle.Italic,
                                        ),
                                        color = if (hasMain) textPrimary else textMuted,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )

                                    // Show latest threaded reply preview cleanly indented
                                    entry.replies.lastOrNull()?.let { lastReply ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(14.dp)
                                                    .clip(RoundedCornerShape(1.dp))
                                                    .background(accent.copy(alpha = 0.65f)),
                                            )
                                            Text(
                                                text = lastReply,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                                color = textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
