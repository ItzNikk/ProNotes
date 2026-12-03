package com.pronotes.app.editor

import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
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
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.SurfaceRole
import kotlin.math.roundToInt

enum class PageExtendEdge {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    BOTH_HORIZONTAL,
}

/**
 * Redesigned studio Page Extend overlay:
 * - Subtle outer canvas dim mask highlighting the live extendable paper area + dashed original page bounds.
 * - Sleek glowing edge drag grips on Left, Right, Top, and Bottom with live floating percentage badges.
 * - Compact floating tonal studio dock with edge selector chips, quick +25% / +Pages L&R chips,
 *   and precision slider.
 */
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
            if (pageScreenRect != null) {
                val primaryCol = ProButtonPalette.ElectricBlue
                val secondaryCol = scheme.tertiary
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle focus vignette outside the extended page bounds
                    val maskPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = pageScreenRect.left,
                                top = pageScreenRect.top,
                                right = pageScreenRect.right,
                                bottom = pageScreenRect.bottom,
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            ),
                        )
                    }
                    drawPath(maskPath, color = Color.Black.copy(alpha = 0.24f))

                    // Outer active canvas border with crisp studio glow
                    drawRoundRect(
                        color = primaryCol.copy(alpha = 0.22f),
                        topLeft = Offset(pageScreenRect.left - 3.dp.toPx(), pageScreenRect.top - 3.dp.toPx()),
                        size = Size(pageScreenRect.width() + 6.dp.toPx(), pageScreenRect.height() + 6.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 6.dp.toPx()),
                    )
                    drawRoundRect(
                        color = primaryCol,
                        topLeft = Offset(pageScreenRect.left, pageScreenRect.top),
                        size = Size(pageScreenRect.width(), pageScreenRect.height()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f),
                        ),
                    )
                    if (page.hasExtension && baseScreenRect != null) {
                        drawRect(
                            color = secondaryCol.copy(alpha = 0.72f),
                            topLeft = Offset(baseScreenRect.left, baseScreenRect.top),
                            size = Size(baseScreenRect.width(), baseScreenRect.height()),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f),
                            ),
                        )
                    }
                }

                if (areaSize.width > 0 && areaSize.height > 0) {
                    val padH = with(density) { 26.dp.toPx() }
                    val padTop = with(density) { 84.dp.toPx() }
                    val padBottom = with(density) { 232.dp.toPx() }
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
                        active = draggingEdge == PageExtendEdge.LEFT || selectedEdge == PageExtendEdge.LEFT || selectedEdge == PageExtendEdge.BOTH_HORIZONTAL,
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
                        active = draggingEdge == PageExtendEdge.RIGHT || selectedEdge == PageExtendEdge.RIGHT || selectedEdge == PageExtendEdge.BOTH_HORIZONTAL,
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

            // Sleek Studio Dock hidden in favor of TopBar Done tick
            if (false) AppSurface(
                role = SurfaceRole.Sheet,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 14.dp,
                borderColor = scheme.outlineVariant.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header row: Icon + Title + Live badge + Reset + Done
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            ProButtonPalette.ElectricBlue.copy(alpha = 0.22f),
                                            ProButtonPalette.Violet.copy(alpha = 0.20f),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AspectRatio,
                                contentDescription = null,
                                tint = ProButtonPalette.ElectricBlue,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.manualPageExtend,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val wPct = (((page.width - page.baseWidth) / page.baseWidth) * 100f).roundToInt()
                            val hPct = (((page.height - page.baseHeight) / page.baseHeight) * 100f).roundToInt()
                            Text(
                                text = if (page.hasExtension) "Canvas +$wPct% W · +$hPct% H" else "Drag any edge handle or tune below",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (page.hasExtension) ProButtonPalette.ElectricBlue else scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (page.hasExtension) {
                            IconButton(
                                onClick = { vm.resetPageExtensions() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(scheme.errorContainer.copy(alpha = 0.5f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = strings.reset,
                                    tint = scheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Button(
                            onClick = { vm.manualExtendMode = false },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ProButtonPalette.ElectricBlue,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(strings.done, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Pill Edge Selector Strip
                    val edges = listOf(
                        Triple(PageExtendEdge.LEFT, strings.extendLeft, Icons.Outlined.KeyboardArrowLeft),
                        Triple(PageExtendEdge.RIGHT, strings.extendRight, Icons.Outlined.KeyboardArrowRight),
                        Triple(PageExtendEdge.TOP, strings.extendTop, Icons.Outlined.KeyboardArrowUp),
                        Triple(PageExtendEdge.BOTTOM, strings.extendBottom, Icons.Outlined.KeyboardArrowDown),
                        Triple(PageExtendEdge.BOTH_HORIZONTAL, strings.extendBothSides, Icons.Outlined.ViewColumn),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainerHigh.copy(alpha = 0.65f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        edges.forEach { (edge, label, icon) ->
                            val isSelected = selectedEdge == edge
                            val chipBg by animateColorAsState(
                                targetValue = if (isSelected) ProButtonPalette.ElectricBlue else Color.Transparent,
                                label = "edgeChipBg",
                            )
                            val chipFg = if (isSelected) Color.White else scheme.onSurfaceVariant
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(chipBg)
                                    .clickable { selectedEdge = edge }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, contentDescription = null, tint = chipFg, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = chipFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Precision Slider + Step Controls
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
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHigh)
                                .clickable(enabled = currentPct > 0.5f) {
                                    applyPercent((currentPct - 10f).coerceAtLeast(0f), recordUndo = true)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Remove,
                                contentDescription = "Decrease",
                                tint = scheme.onSurface.copy(alpha = if (currentPct > 0.5f) 1f else 0.35f),
                                modifier = Modifier.size(17.dp),
                            )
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
                                thumbColor = ProButtonPalette.ElectricBlue,
                                activeTrackColor = ProButtonPalette.ElectricBlue,
                                inactiveTrackColor = scheme.surfaceContainerHighest,
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHigh)
                                .clickable(enabled = currentPct < maxPct - 0.5f) {
                                    applyPercent((currentPct + 10f).coerceAtMost(maxPct), recordUndo = true)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Increase",
                                tint = scheme.onSurface.copy(alpha = if (currentPct < maxPct - 0.5f) 1f else 0.35f),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ProButtonPalette.ElectricBlue.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "+${currentPct.roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ProButtonPalette.ElectricBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Quick Action Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(25f, 50f, 100f).forEach { presetPct ->
                            val isAtPreset = kotlin.math.abs(currentPct - presetPct) < 2f
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isAtPreset) ProButtonPalette.ElectricBlue.copy(alpha = 0.16f) else scheme.surfaceContainerHigh.copy(alpha = 0.7f))
                                    .border(
                                        1.dp,
                                        if (isAtPreset) ProButtonPalette.ElectricBlue.copy(alpha = 0.5f) else scheme.outlineVariant.copy(alpha = 0.35f),
                                        CircleShape,
                                    )
                                    .clickable { applyPercent(presetPct.coerceAtMost(maxPct), recordUndo = true) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "+${presetPct.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isAtPreset) ProButtonPalette.ElectricBlue else scheme.onSurface,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ProButtonPalette.Emerald.copy(alpha = 0.14f))
                                .border(1.dp, ProButtonPalette.Emerald.copy(alpha = 0.42f), CircleShape)
                                .clickable { vm.addPagesBothSides() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = ProButtonPalette.Emerald, modifier = Modifier.size(14.dp))
                            Text(
                                strings.extendPagesLR,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ProButtonPalette.Emerald,
                            )
                        }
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
    val pillW by animateDpAsState(
        targetValue = if (isHorizontalEdge) (if (dragging) 64.dp else 56.dp) else (if (dragging) 34.dp else 28.dp),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "pillW",
    )
    val pillH by animateDpAsState(
        targetValue = if (isHorizontalEdge) (if (dragging) 34.dp else 28.dp) else (if (dragging) 64.dp else 56.dp),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "pillH",
    )
    val halfW = with(density) { (pillW / 2).toPx() }
    val halfH = with(density) { (pillH / 2).toPx() }

    val startCb by rememberUpdatedState(onDragStart)
    val deltaCb by rememberUpdatedState(onDragDelta)
    val endCb by rememberUpdatedState(onDragEnd)

    val containerColor = when {
        dragging -> ProButtonPalette.ElectricBlue
        active -> scheme.primaryContainer
        else -> scheme.surfaceContainerHigh
    }
    val contentColor = when {
        dragging -> Color.White
        active -> scheme.onPrimaryContainer
        else -> ProButtonPalette.ElectricBlue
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
            border = BorderStroke(
                width = if (dragging) 2.dp else 1.4.dp,
                color = if (dragging) Color.White.copy(alpha = 0.85f) else ProButtonPalette.ElectricBlue.copy(alpha = 0.8f),
            ),
            modifier = Modifier
                .size(width = pillW, height = pillH)
                .shadow(if (dragging) 12.dp else 5.dp, CircleShape)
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
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = badge != null,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
        ) {
            if (badge != null) {
                val badgeOffsetX = when (edge) {
                    PageExtendEdge.LEFT -> 42.dp
                    PageExtendEdge.RIGHT -> (-42).dp
                    else -> 0.dp
                }
                val badgeOffsetY = when (edge) {
                    PageExtendEdge.TOP -> 34.dp
                    PageExtendEdge.BOTTOM -> (-34).dp
                    else -> 0.dp
                }
                Surface(
                    shape = CircleShape,
                    color = ProButtonPalette.ElectricBlue,
                    contentColor = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.offset(x = badgeOffsetX, y = badgeOffsetY),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
