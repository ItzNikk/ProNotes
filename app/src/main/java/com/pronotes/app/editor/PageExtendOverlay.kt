package com.pronotes.app.editor

import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.LocalAppStrings
import kotlin.math.roundToInt

enum class PageExtendEdge {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    BOTH_HORIZONTAL,
}

/**
 * Interactive manual Page Extend overlay:
 * - Renders 4 draggable edge grips anchored directly to the current page's Left, Right, Top,
 *   and Bottom edges so users can manually pull or trim margins in real time.
 * - Shows a Material 3 control dock at the bottom for precision slider tuning, +/-10% steps,
 *   symmetric Left+Right adjustment, quick +Pages L&R, and Reset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageExtendOverlay(
    vm: EditorViewModel,
    canvas: NoteCanvasView?,
    areaSize: IntSize,
    viewportTick: () -> Int,
    modifier: Modifier = Modifier,
) {
    val current = vm.currentPage
    val visible = vm.manualExtendMode && !vm.readOnly && current != null && !current.isWhiteboard
    LaunchedEffect(vm.readOnly, current?.isWhiteboard) {
        if (vm.manualExtendMode && (vm.readOnly || current?.isWhiteboard == true)) {
            vm.manualExtendMode = false
        }
    }

    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var selectedEdge by remember { mutableStateOf(PageExtendEdge.RIGHT) }
    var draggingEdge by remember { mutableStateOf<PageExtendEdge?>(null) }
    var sliderEditing by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 6 },
        exit = fadeOut() + slideOutVertically { it / 6 },
        modifier = modifier.fillMaxSize(),
    ) {
        val page = vm.currentPage ?: return@AnimatedVisibility
        // Reading viewportTick + page geometry guarantees live handle tracking during pan, zoom, and drag.
        val tick = viewportTick()
        val pageScreenRect = remember(
            canvas,
            vm.pageIndex,
            tick,
            page.width,
            page.height,
            page.extLeft,
            page.extRight,
            page.extTop,
            page.extBottom,
        ) {
            canvas?.pageToScreen(vm.pageIndex, RectF(0f, 0f, page.width, page.height))
        }
        val baseScreenRect = remember(
            canvas,
            vm.pageIndex,
            tick,
            page.width,
            page.height,
            page.extLeft,
            page.extRight,
            page.extTop,
            page.extBottom,
        ) {
            canvas?.pageToScreen(
                vm.pageIndex,
                RectF(page.extLeft, page.extTop, page.extLeft + page.baseWidth, page.extTop + page.baseHeight),
            )
        }

        val currentCanvas by rememberUpdatedState(canvas)
        val currentVm by rememberUpdatedState(vm)

        Box(modifier = Modifier.fillMaxSize()) {
            // Dashed canvas boundary + original base page guide
            if (pageScreenRect != null) {
                val primaryCol = scheme.primary
                val secondaryCol = scheme.tertiary
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerStroke = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    )
                    drawRoundRect(
                        color = primaryCol.copy(alpha = 0.85f),
                        topLeft = Offset(pageScreenRect.left, pageScreenRect.top),
                        size = Size(pageScreenRect.width(), pageScreenRect.height()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = outerStroke,
                    )
                    if (page.hasExtension && baseScreenRect != null) {
                        val innerStroke = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
                        )
                        drawRect(
                            color = secondaryCol.copy(alpha = 0.65f),
                            topLeft = Offset(baseScreenRect.left, baseScreenRect.top),
                            size = Size(baseScreenRect.width(), baseScreenRect.height()),
                            style = innerStroke,
                        )
                    }
                }

                // 4 direct draggable edge handles anchored on Left, Right, Top, Bottom page edges
                if (areaSize.width > 0 && areaSize.height > 0) {
                    val padH = with(density) { 26.dp.toPx() }
                    val padTop = with(density) { 88.dp.toPx() }
                    val padBottom = with(density) { 220.dp.toPx() }
                    val minX = padH
                    val maxX = (areaSize.width - padH).coerceAtLeast(minX)
                    val minY = padTop
                    val maxY = (areaSize.height - padBottom).coerceAtLeast(minY)

                    val centerX = pageScreenRect.centerX().coerceIn(minX, maxX)
                    val centerY = pageScreenRect.centerY().coerceIn(minY, maxY)
                    val leftX = pageScreenRect.left.coerceIn(minX, maxX)
                    val rightX = pageScreenRect.right.coerceIn(minX, maxX)
                    val topY = pageScreenRect.top.coerceIn(minY, maxY)
                    val bottomY = pageScreenRect.bottom.coerceIn(minY, maxY)

                    val pctLeft = ((page.extLeft / page.baseWidth) * 100f).roundToInt()
                    val pctRight = ((page.extRight / page.baseWidth) * 100f).roundToInt()
                    val pctTop = ((page.extTop / page.baseHeight) * 100f).roundToInt()
                    val pctBottom = ((page.extBottom / page.baseHeight) * 100f).roundToInt()

                    EdgeDragHandle(
                        edge = PageExtendEdge.LEFT,
                        anchorPx = Offset(leftX, centerY),
                        isHorizontalEdge = false,
                        active = draggingEdge == PageExtendEdge.LEFT || selectedEdge == PageExtendEdge.LEFT,
                        dragging = draggingEdge == PageExtendEdge.LEFT,
                        badge = if (draggingEdge == PageExtendEdge.LEFT || pctLeft > 0) "+$pctLeft%" else null,
                        contentDescription = strings.extendPageLeft,
                        onDragStart = {
                            selectedEdge = PageExtendEdge.LEFT
                            draggingEdge = PageExtendEdge.LEFT
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentVm.beginManualExtendEdit()
                        },
                        onDragDelta = { drag ->
                            val sc = (currentCanvas?.currentZoomScale() ?: 1f).coerceAtLeast(0.15f)
                            currentVm.adjustPageExtension(PageExtendEdge.LEFT, -drag.x / sc, recordUndo = false)
                        },
                        onDragEnd = { draggingEdge = null },
                    )

                    EdgeDragHandle(
                        edge = PageExtendEdge.RIGHT,
                        anchorPx = Offset(rightX, centerY),
                        isHorizontalEdge = false,
                        active = draggingEdge == PageExtendEdge.RIGHT || selectedEdge == PageExtendEdge.RIGHT,
                        dragging = draggingEdge == PageExtendEdge.RIGHT,
                        badge = if (draggingEdge == PageExtendEdge.RIGHT || pctRight > 0) "+$pctRight%" else null,
                        contentDescription = strings.extendPageRight,
                        onDragStart = {
                            selectedEdge = PageExtendEdge.RIGHT
                            draggingEdge = PageExtendEdge.RIGHT
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentVm.beginManualExtendEdit()
                        },
                        onDragDelta = { drag ->
                            val sc = (currentCanvas?.currentZoomScale() ?: 1f).coerceAtLeast(0.15f)
                            currentVm.adjustPageExtension(PageExtendEdge.RIGHT, drag.x / sc, recordUndo = false)
                        },
                        onDragEnd = { draggingEdge = null },
                    )

                    EdgeDragHandle(
                        edge = PageExtendEdge.TOP,
                        anchorPx = Offset(centerX, topY),
                        isHorizontalEdge = true,
                        active = draggingEdge == PageExtendEdge.TOP || selectedEdge == PageExtendEdge.TOP,
                        dragging = draggingEdge == PageExtendEdge.TOP,
                        badge = if (draggingEdge == PageExtendEdge.TOP || pctTop > 0) "+$pctTop%" else null,
                        contentDescription = strings.extendPageTop,
                        onDragStart = {
                            selectedEdge = PageExtendEdge.TOP
                            draggingEdge = PageExtendEdge.TOP
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentVm.beginManualExtendEdit()
                        },
                        onDragDelta = { drag ->
                            val sc = (currentCanvas?.currentZoomScale() ?: 1f).coerceAtLeast(0.15f)
                            currentVm.adjustPageExtension(PageExtendEdge.TOP, -drag.y / sc, recordUndo = false)
                        },
                        onDragEnd = { draggingEdge = null },
                    )

                    EdgeDragHandle(
                        edge = PageExtendEdge.BOTTOM,
                        anchorPx = Offset(centerX, bottomY),
                        isHorizontalEdge = true,
                        active = draggingEdge == PageExtendEdge.BOTTOM || selectedEdge == PageExtendEdge.BOTTOM,
                        dragging = draggingEdge == PageExtendEdge.BOTTOM,
                        badge = if (draggingEdge == PageExtendEdge.BOTTOM || pctBottom > 0) "+$pctBottom%" else null,
                        contentDescription = strings.extendPageBottom,
                        onDragStart = {
                            selectedEdge = PageExtendEdge.BOTTOM
                            draggingEdge = PageExtendEdge.BOTTOM
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentVm.beginManualExtendEdit()
                        },
                        onDragDelta = { drag ->
                            val sc = (currentCanvas?.currentZoomScale() ?: 1f).coerceAtLeast(0.15f)
                            currentVm.adjustPageExtension(PageExtendEdge.BOTTOM, drag.y / sc, recordUndo = false)
                        },
                        onDragEnd = { draggingEdge = null },
                    )
                }
            }

            // Bottom Material 3 Manual Page Extend Control Card
            ElevatedCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header: Title + Reset + Done
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.manualPageExtend,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = strings.manualPageExtendDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (page.hasExtension) {
                            TextButton(
                                onClick = { vm.resetPageExtensions() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(strings.reset, color = scheme.error)
                            }
                        }
                        Button(
                            onClick = { vm.manualExtendMode = false },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.done)
                        }
                    }

                    // Edge selector (Official Material 3 SingleChoiceSegmentedButtonRow)
                    val edges = listOf(
                        PageExtendEdge.LEFT to strings.extendLeft,
                        PageExtendEdge.RIGHT to strings.extendRight,
                        PageExtendEdge.TOP to strings.extendTop,
                        PageExtendEdge.BOTTOM to strings.extendBottom,
                        PageExtendEdge.BOTH_HORIZONTAL to strings.extendBothSides,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        edges.forEachIndexed { idx, (edge, label) ->
                            SegmentedButton(
                                selected = selectedEdge == edge,
                                onClick = { selectedEdge = edge },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = edges.size),
                                icon = {},
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }

                    // Precision Slider + +/-10% step buttons
                    val maxPct = if (selectedEdge == PageExtendEdge.BOTH_HORIZONTAL) 200f else 300f
                    val currentPct = when (selectedEdge) {
                        PageExtendEdge.LEFT -> (page.extLeft / page.baseWidth) * 100f
                        PageExtendEdge.RIGHT -> (page.extRight / page.baseWidth) * 100f
                        PageExtendEdge.TOP -> (page.extTop / page.baseHeight) * 100f
                        PageExtendEdge.BOTTOM -> (page.extBottom / page.baseHeight) * 100f
                        PageExtendEdge.BOTH_HORIZONTAL -> ((page.extLeft + page.extRight) / (2f * page.baseWidth)) * 100f
                    }.coerceIn(0f, maxPct)

                    fun applyPercent(pct: Float, recordUndo: Boolean) {
                        val clamped = pct.coerceIn(0f, maxPct)
                        val factor = clamped / 100f
                        when (selectedEdge) {
                            PageExtendEdge.LEFT -> vm.setPageExtensions(
                                extLeft = page.baseWidth * factor,
                                extRight = page.extRight,
                                extTop = page.extTop,
                                extBottom = page.extBottom,
                                recordUndo = recordUndo,
                            )
                            PageExtendEdge.RIGHT -> vm.setPageExtensions(
                                extLeft = page.extLeft,
                                extRight = page.baseWidth * factor,
                                extTop = page.extTop,
                                extBottom = page.extBottom,
                                recordUndo = recordUndo,
                            )
                            PageExtendEdge.TOP -> vm.setPageExtensions(
                                extLeft = page.extLeft,
                                extRight = page.extRight,
                                extTop = page.baseHeight * factor,
                                extBottom = page.extBottom,
                                recordUndo = recordUndo,
                            )
                            PageExtendEdge.BOTTOM -> vm.setPageExtensions(
                                extLeft = page.extLeft,
                                extRight = page.extRight,
                                extTop = page.extTop,
                                extBottom = page.baseHeight * factor,
                                recordUndo = recordUndo,
                            )
                            PageExtendEdge.BOTH_HORIZONTAL -> vm.setPageExtensions(
                                extLeft = page.baseWidth * factor,
                                extRight = page.baseWidth * factor,
                                extTop = page.extTop,
                                extBottom = page.extBottom,
                                recordUndo = recordUndo,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { applyPercent((currentPct - 10f).coerceAtLeast(0f), recordUndo = true) },
                            enabled = currentPct > 0.5f,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Slider(
                            value = currentPct,
                            onValueChange = { v ->
                                if (!sliderEditing) {
                                    sliderEditing = true
                                    vm.beginManualExtendEdit()
                                }
                                applyPercent(v, recordUndo = false)
                            },
                            onValueChangeFinished = { sliderEditing = false },
                            valueRange = 0f..maxPct,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = scheme.primary,
                                activeTrackColor = scheme.primary,
                                inactiveTrackColor = scheme.surfaceContainerHighest,
                            ),
                        )
                        FilledTonalIconButton(
                            onClick = { applyPercent((currentPct + 10f).coerceAtMost(maxPct), recordUndo = true) },
                            enabled = currentPct < maxPct - 0.5f,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer,
                        ) {
                            Text(
                                text = "+${currentPct.roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Bottom quick action chips: live margin summary + +Pages L&R
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val lP = ((page.extLeft / page.baseWidth) * 100f).roundToInt()
                        val rP = ((page.extRight / page.baseWidth) * 100f).roundToInt()
                        val tP = ((page.extTop / page.baseHeight) * 100f).roundToInt()
                        val bP = ((page.extBottom / page.baseHeight) * 100f).roundToInt()
                        Text(
                            text = "${strings.extendLeft} +$lP% · ${strings.extendRight} +$rP% · ${strings.extendTop} +$tP% · ${strings.extendBottom} +$bP%",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        AssistChip(
                            onClick = { vm.addPagesBothSides() },
                            label = { Text(strings.extendPagesLR, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EdgeDragHandle(
    edge: PageExtendEdge,
    anchorPx: Offset,
    isHorizontalEdge: Boolean,
    active: Boolean,
    dragging: Boolean,
    badge: String?,
    contentDescription: String,
    onDragStart: () -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    val pillW = if (isHorizontalEdge) 56.dp else 30.dp
    val pillH = if (isHorizontalEdge) 30.dp else 56.dp
    val halfW = with(density) { (pillW / 2).toPx() }
    val halfH = with(density) { (pillH / 2).toPx() }

    val startCb by rememberUpdatedState(onDragStart)
    val deltaCb by rememberUpdatedState(onDragDelta)
    val endCb by rememberUpdatedState(onDragEnd)

    val containerColor = when {
        dragging -> scheme.primary
        active -> scheme.primaryContainer
        else -> scheme.surfaceContainerHigh
    }
    val contentColor = when {
        dragging -> scheme.onPrimary
        active -> scheme.onPrimaryContainer
        else -> scheme.primary
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (anchorPx.x - halfW).roundToInt(),
                    y = (anchorPx.y - halfH).roundToInt(),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = if (dragging) 8.dp else 4.dp,
            border = BorderStroke(
                width = if (dragging) 2.dp else 1.25.dp,
                color = if (dragging) scheme.onPrimary.copy(alpha = 0.7f) else scheme.primary.copy(alpha = 0.75f),
            ),
            modifier = Modifier
                .size(width = pillW, height = pillH)
                .pointerInput(edge) {
                    detectDragGestures(
                        onDragStart = { startCb() },
                        onDragEnd = { endCb() },
                        onDragCancel = { endCb() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            deltaCb(dragAmount)
                        },
                    )
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                val icon = when (edge) {
                    PageExtendEdge.LEFT -> Icons.Outlined.KeyboardArrowLeft
                    PageExtendEdge.RIGHT -> Icons.Outlined.KeyboardArrowRight
                    PageExtendEdge.TOP -> Icons.Outlined.KeyboardArrowUp
                    PageExtendEdge.BOTTOM -> Icons.Outlined.KeyboardArrowDown
                    PageExtendEdge.BOTH_HORIZONTAL -> Icons.Outlined.DragHandle
                }
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (badge != null) {
            val badgeOffsetX = when (edge) {
                PageExtendEdge.LEFT -> 38.dp
                PageExtendEdge.RIGHT -> (-38).dp
                else -> 0.dp
            }
            val badgeOffsetY = when (edge) {
                PageExtendEdge.TOP -> 30.dp
                PageExtendEdge.BOTTOM -> (-30).dp
                else -> 0.dp
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = scheme.inverseSurface,
                contentColor = scheme.inverseOnSurface,
                shadowElevation = 3.dp,
                modifier = Modifier.offset(x = badgeOffsetX, y = badgeOffsetY),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}
