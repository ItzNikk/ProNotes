package com.pronotes.app.editor

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val tabColors = listOf(
    "Orange" to Color(0xFFFFAF69), "Mint" to Color(0xFF99E3B7),
    "Blue" to Color(0xFFB6D6FF), "Rose" to Color(0xFFFFB8CE),
)

private fun EditorViewModel.tabKey(id: String) = "tabColor_" + noteId + "_" + id

@Composable
internal fun StudyToolsDialog(
    vm: EditorViewModel, taps: Boolean, showingTabs: Boolean,
    dismiss: () -> Unit, scratch: () -> Unit, tabs: () -> Unit,
    startFocus: () -> Unit, search: () -> Unit, wheel: () -> Unit,
    pen: () -> Unit, gestures: (Boolean) -> Unit,
) {
    val page = vm.currentPage
    fun launchTool(action: () -> Unit) { dismiss(); action() }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Study tools") },
        confirmButton = { TextButton(onClick = dismiss) { Text("Done") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Button(onClick = { launchTool(startFocus) }) { Text("Focus with timer") }
                TextButton(onClick = { launchTool(scratch) }) { Text("Floating scratchpad") }
                TextButton(onClick = { launchTool(search) }) { Text("Search text and handwriting") }
                TextButton(onClick = { launchTool(tabs) }) {
                    Text(if (showingTabs) "Hide bookmark tabs" else "Show bookmark tabs")
                }
                if (page != null && !vm.readOnly) {
                    Text("Bookmark page " + (vm.pageIndex + 1))
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        tabColors.forEachIndexed { index, (label, color) ->
                            Surface(
                                onClick = {
                                    vm.store.setPref(vm.tabKey(page.id), index.toString())
                                    if (!page.bookmarked) vm.toggleBookmark()
                                    if (!showingTabs) tabs()
                                    dismiss()
                                },
                                color = color, contentColor = Color.Black,
                                shape = RoundedCornerShape(12.dp), modifier = Modifier.padding(3.dp),
                            ) { Text(label, Modifier.padding(12.dp)) }
                        }
                    }
                    if (page.bookmarked) TextButton(onClick = { vm.toggleBookmark() }) { Text("Remove bookmark") }
                    HorizontalDivider()
                    TextButton(onClick = { launchTool(wheel) }) { Text("Open radial menu") }
                    TextButton(onClick = { launchTool(pen) }) { Text("Pen and stylus buttons") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Two fingers to undo, three to redo", Modifier.weight(1f))
                        Switch(checked = taps, onCheckedChange = gestures)
                    }
                    Button(enabled = vm.selection.isNotEmpty(), onClick = {
                        dismiss()
                        vm.studyCardsFromSelection()
                    }) { Text("Make cards from selection") }
                    Text("Lasso term: definition lines for multiple cards, or select ink for an image card.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        },
    )
}

@Composable
internal fun StudyTabs(vm: EditorViewModel, modifier: Modifier, close: () -> Unit) {
    val marked by remember(vm) { derivedStateOf {
        vm.pages.mapIndexedNotNull { index, page ->
            if (page.bookmarked) index to page.id else null
        }
    } }
    Surface(modifier.padding(6.dp).widthIn(max = 480.dp), shape = RoundedCornerShape(16.dp), shadowElevation = 3.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (marked.isEmpty()) Text("No bookmarks", Modifier.padding(12.dp))
            else LazyRow(Modifier.weight(1f, fill = false)) {
                items(marked, key = { it.second }) { (index, id) ->
                    val tint = vm.store.pref(vm.tabKey(id)).toIntOrNull() ?: 0
                    val title = vm.pages.getOrNull(index)?.bookmarkTitle.orEmpty()
                    Surface(onClick = { vm.goToPage(index) },
                        modifier = Modifier.padding(3.dp), shape = RoundedCornerShape(10.dp),
                        color = tabColors[tint.coerceIn(tabColors.indices)].second,
                        contentColor = Color.Black,
                        border = if (index == vm.pageIndex) BorderStroke(2.dp, Color.Black) else null,
                    ) { Text((index + 1).toString() + if (title.isBlank()) "" else " " + title.take(18),
                        Modifier.padding(12.dp), maxLines = 1) }
                }
            }
            TextButton(onClick = close) { Text("Hide") }
        }
    }
}

@Composable
internal fun StudyScratchpad(vm: EditorViewModel, area: IntSize, find: () -> Unit, close: () -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var x by remember { mutableFloatStateOf(.5f) }
    var y by remember { mutableFloatStateOf(.25f) }
    var compact by remember { mutableStateOf(false) }
    val dx = (area.width - size.width).coerceAtLeast(0)
    val dy = (area.height - size.height).coerceAtLeast(0)
    Surface(
        Modifier.offset { IntOffset((x * dx).roundToInt(), (y * dy).roundToInt()) }
            .onSizeChanged { size = it }.widthIn(max = if (compact) 164.dp else 310.dp),
        shape = RoundedCornerShape(18.dp), shadowElevation = 8.dp,
    ) {
        Column {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(48.dp).pointerInput(dx, dy) {
                    detectDragGestures { change, delta ->
                        change.consume()
                        if (dx > 0) x = (x + delta.x / dx).coerceIn(0f, 1f)
                        if (dy > 0) y = (y + delta.y / dy).coerceIn(0f, 1f)
                    }
                }, contentAlignment = Alignment.Center) {
                    Text(if (compact) "Drag" else "Drag scratchpad", color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                TextButton(onClick = { compact = !compact }) { Text(if (compact) "Open" else "Fold") }
                if (!compact) TextButton(onClick = close) { Text("Hide") }
            }
            if (!compact) Column(Modifier.verticalScroll(rememberScrollState()).padding(10.dp)) {
                OutlinedTextField(value = vm.scratchText, onValueChange = { vm.scratchText = it.take(2400) },
                    label = { Text("Session draft · " + vm.scratchText.length + "/2400") },
                    minLines = 3, maxLines = 6)
                Text("Insert before leaving this notebook to keep your draft.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton(enabled = !vm.readOnly && vm.scratchText.isNotBlank() && vm.currentPage != null,
                        onClick = { vm.insertTextToPage(vm.scratchText) }) { Text("Insert on page") }
                    TextButton(enabled = !vm.readOnly && vm.scratchText.isNotBlank() && vm.currentPage != null,
                        onClick = { vm.studyCardsFromDraft() }) { Text("Make cards") }
                    TextButton(enabled = vm.scratchText.isNotBlank(),
                        onClick = { find(); close() }) { Text("Find") }
                }
            }
        }
    }
}
