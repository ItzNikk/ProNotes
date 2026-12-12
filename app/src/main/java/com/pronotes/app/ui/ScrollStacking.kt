package com.pronotes.app.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout

/**
 * Reusable, zero-recomposition GPU scroll-stacking modifiers shared across Pro Notes.
 *
 * Placement-only dynamic [zIndex] inside [layout] + GPU-only transforms inside [graphicsLayer]
 * read [LazyListState.layoutInfo] / [LazyGridState.layoutInfo] strictly during placement and draw,
 * maintaining locked 120Hz scrolling with zero recompositions and zero re-measures.
 *
 * Alpha fade thresholds are derived dynamically from the exact recycle distance at each edge so
 * cards always fade smoothly to 0f before the lazy container recycles them (zero pop-out).
 */
// The visible slot usually stays the same across frames and between layout and draw.
// Always validate its key: scrolling, inserts and reordering may change the slot.
private class VisibleSlot {
    private var slot = -1

    fun <T> find(items: List<T>, key: Any, keyOf: (T) -> Any): T? {
        if (slot in items.indices) {
            val candidate = items[slot]
            if (keyOf(candidate) == key) return candidate
        }
        for (i in items.indices) {
            val item = items[i]
            if (keyOf(item) == key) {
                slot = i
                return item
            }
        }
        slot = -1
        return null
    }
}

fun Modifier.verticalLazyStackCard(
    listState: LazyListState,
    itemKey: Any,
    enabled: Boolean,
    topAnchorPx: Float,
    bottomInsetPx: Float,
    itemGapPx: Float,
    peekStepPx: Float,
    minScale: Float = 0.84f,
): Modifier {
    if (!enabled) return this
    val visibleSlot = VisibleSlot()
    return this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                val info = listState.layoutInfo
                val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key }
                var dynamicZ = 100f
                if (itemInfo != null) {
                    val itemY = itemInfo.offset.toFloat()
                    val itemH = itemInfo.size.toFloat().coerceAtLeast(1f)
                    val topOverflow = (topAnchorPx - itemY).coerceAtLeast(0f)
                    val bottomAnchorOffset = (info.viewportEndOffset.toFloat() - bottomInsetPx - itemH)
                        .coerceAtLeast(topAnchorPx + itemH + itemGapPx)
                    val bottomOverflow = (itemY - bottomAnchorOffset).coerceAtLeast(0f)
                    dynamicZ = when {
                        topOverflow > 0f -> 100f - topOverflow * 0.01f
                        bottomOverflow > 0f -> 100f - bottomOverflow * 0.01f
                        else -> 100f
                    }
                }
                placeable.place(0, 0, zIndex = dynamicZ)
            }
        }
        .graphicsLayer {
            val info = listState.layoutInfo
            val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key } ?: return@graphicsLayer
            val itemY = itemInfo.offset.toFloat()
            val itemH = itemInfo.size.toFloat().coerceAtLeast(1f)
            val bottomAnchorOffset = (info.viewportEndOffset.toFloat() - bottomInsetPx - itemH)
                .coerceAtLeast(topAnchorPx + itemH + itemGapPx)
            if (itemY >= topAnchorPx && itemY <= bottomAnchorOffset) return@graphicsLayer

            val step = (itemH + itemGapPx).coerceAtLeast(1f)
            val beforePadPx = info.beforeContentPadding.toFloat().coerceAtLeast(0f)

            if (itemY < topAnchorPx) {
                val passed = topAnchorPx - itemY
                val depth = passed / step
                val clampedDepth = depth.coerceIn(0f, 2.5f)
                val peekLift = (clampedDepth - 0.10f * clampedDepth * clampedDepth) * peekStepPx
                translationY = passed - peekLift
                val s = (1f - clampedDepth * 0.048f).coerceAtLeast(minScale)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
                val maxPassed = (topAnchorPx + beforePadPx + itemH).coerceAtLeast(step * 0.9f)
                alpha = stackEdgeAlpha(passed, maxPassed)
            } else {
                val passed = itemY - bottomAnchorOffset
                val depth = passed / step
                val clampedDepth = depth.coerceIn(0f, 2.5f)
                val peekDrop = (clampedDepth - 0.10f * clampedDepth * clampedDepth) * peekStepPx
                translationY = -passed + peekDrop
                val s = (1f - clampedDepth * 0.048f).coerceAtLeast(minScale)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 1f)
                val maxPassed = (info.viewportEndOffset.toFloat() - bottomAnchorOffset).coerceAtLeast(step * 0.9f)
                alpha = stackEdgeAlpha(passed, maxPassed)
            }
        }
}

/**
 * Horizontal bidirectional iOS card-deck stacking for [androidx.compose.foundation.lazy.LazyRow].
 *
 * Cards scrolling past the start (left) edge stack neatly leftward with peeking vertical ridges;
 * cards approaching from or scrolling past the end (right) edge stack neatly rightward behind
 * active center cards, scaling and fading smoothly before recycling.
 */
fun Modifier.horizontalLazyStackCard(
    listState: LazyListState,
    itemKey: Any,
    enabled: Boolean,
    startAnchorPx: Float,
    endInsetPx: Float,
    itemGapPx: Float,
    peekStepPx: Float,
    minScale: Float = 0.85f,
): Modifier {
    if (!enabled) return this
    val visibleSlot = VisibleSlot()
    return this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                val info = listState.layoutInfo
                val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key }
                var dynamicZ = 100f
                if (itemInfo != null) {
                    val itemX = itemInfo.offset.toFloat()
                    val itemW = itemInfo.size.toFloat().coerceAtLeast(1f)
                    val startOverflow = (startAnchorPx - itemX).coerceAtLeast(0f)
                    val endAnchorOffset = (info.viewportEndOffset.toFloat() - endInsetPx - itemW)
                        .coerceAtLeast(startAnchorPx + itemW + itemGapPx)
                    val endOverflow = (itemX - endAnchorOffset).coerceAtLeast(0f)
                    dynamicZ = when {
                        startOverflow > 0f -> 100f - startOverflow * 0.01f
                        endOverflow > 0f -> 100f - endOverflow * 0.01f
                        else -> 100f
                    }
                }
                placeable.place(0, 0, zIndex = dynamicZ)
            }
        }
        .graphicsLayer {
            val info = listState.layoutInfo
            val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key } ?: return@graphicsLayer
            val itemX = itemInfo.offset.toFloat()
            val itemW = itemInfo.size.toFloat().coerceAtLeast(1f)
            val endAnchorOffset = (info.viewportEndOffset.toFloat() - endInsetPx - itemW)
                .coerceAtLeast(startAnchorPx + itemW + itemGapPx)
            if (itemX >= startAnchorPx && itemX <= endAnchorOffset) return@graphicsLayer

            val step = (itemW + itemGapPx).coerceAtLeast(1f)
            val beforePadPx = info.beforeContentPadding.toFloat().coerceAtLeast(0f)

            if (itemX < startAnchorPx) {
                val passed = startAnchorPx - itemX
                val depth = passed / step
                val clampedDepth = depth.coerceIn(0f, 2.4f)
                val peekLeft = (clampedDepth - 0.11f * clampedDepth * clampedDepth) * peekStepPx
                translationX = passed - peekLeft
                val s = (1f - clampedDepth * 0.052f).coerceAtLeast(minScale)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 0.5f)
                val maxPassed = (startAnchorPx + beforePadPx + itemW).coerceAtLeast(step * 0.85f)
                alpha = stackEdgeAlpha(passed, maxPassed)
            } else {
                val passed = itemX - endAnchorOffset
                val depth = passed / step
                val clampedDepth = depth.coerceIn(0f, 2.4f)
                val peekRight = (clampedDepth - 0.11f * clampedDepth * clampedDepth) * peekStepPx
                translationX = -passed + peekRight
                val s = (1f - clampedDepth * 0.052f).coerceAtLeast(minScale)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(1f, 0.5f)
                val maxPassed = (info.viewportEndOffset.toFloat() - endAnchorOffset).coerceAtLeast(step * 0.85f)
                alpha = stackEdgeAlpha(passed, maxPassed)
            }
        }
}

/**
 * Subtle GPU depth tuck for [androidx.compose.foundation.lazy.grid.LazyVerticalGrid] tiles
 * as they glide under top and bottom soft-blur edges.
 */
fun Modifier.gridEdgeDepthCard(
    gridState: LazyGridState,
    itemKey: Any,
    enabled: Boolean,
    topEdgePx: Float,
    bottomInsetPx: Float,
): Modifier {
    if (!enabled) return this
    val visibleSlot = VisibleSlot()
    return graphicsLayer {
        val info = gridState.layoutInfo
        val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key } ?: return@graphicsLayer
        val itemY = itemInfo.offset.y.toFloat()
        val itemH = itemInfo.size.height.toFloat().coerceAtLeast(1f)
        val bottomEdge = info.viewportEndOffset.toFloat() - bottomInsetPx
        if (itemY < topEdgePx) {
            val p = ((topEdgePx - itemY) / itemH).coerceIn(0f, 1f)
            val s = 1f - p * 0.058f
            scaleX = s
            scaleY = s
            alpha = 1f - p * 0.38f
            transformOrigin = TransformOrigin(0.5f, 0f)
        } else if (itemY + itemH > bottomEdge) {
            val p = (((itemY + itemH) - bottomEdge) / itemH).coerceIn(0f, 1f)
            val s = 1f - p * 0.058f
            scaleX = s
            scaleY = s
            alpha = 1f - p * 0.38f
            transformOrigin = TransformOrigin(0.5f, 1f)
        }
    }
}

/**
 * Bottom-only GPU card stacking strictly for dropdown menu items.
 *
 * Top items always scroll normally with zero top stacking; items near the bottom edge
 * of a dropdown tuck smoothly behind active rows above with gentle scale,
 * z-ordering, and feathered alpha fade at 120Hz (zero recompositions).
 */
fun Modifier.bottomOnlyDropdownStack(
    listState: LazyListState,
    itemKey: Any,
    enabled: Boolean,
    bottomInsetPx: Float,
    itemGapPx: Float,
    peekStepPx: Float,
    minScale: Float = 0.87f,
): Modifier {
    if (!enabled) return this
    val visibleSlot = VisibleSlot()
    return this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                val info = listState.layoutInfo
                val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key }
                var dynamicZ = 100f
                if (itemInfo != null) {
                    val itemY = itemInfo.offset.toFloat()
                    val itemH = itemInfo.size.toFloat().coerceAtLeast(1f)
                    val bottomAnchorOffset = (info.viewportEndOffset.toFloat() - bottomInsetPx - itemH * 1.18f)
                        .coerceAtLeast(itemH * 0.85f)
                    val bottomOverflow = (itemY - bottomAnchorOffset).coerceAtLeast(0f)
                    if (bottomOverflow > 0f) {
                        dynamicZ = 100f - bottomOverflow * 0.025f
                    }
                }
                placeable.place(0, 0, zIndex = dynamicZ)
            }
        }
        .graphicsLayer {
            val info = listState.layoutInfo
            val itemInfo = visibleSlot.find(info.visibleItemsInfo, itemKey) { it.key } ?: return@graphicsLayer
            val itemY = itemInfo.offset.toFloat()
            val itemH = itemInfo.size.toFloat().coerceAtLeast(1f)
            val step = (itemH + itemGapPx).coerceAtLeast(1f)
            val viewportEnd = info.viewportEndOffset.toFloat()
            val bottomAnchorOffset = (viewportEnd - bottomInsetPx - itemH * 1.18f)
                .coerceAtLeast(itemH * 0.85f)
            // Strictly bottom-only stacking: top edge never stacks!
            if (itemY > bottomAnchorOffset) {
                val passed = itemY - bottomAnchorOffset
                val depth = passed / step
                val clampedDepth = depth.coerceIn(0f, 2.5f)
                val peekDrop = (clampedDepth - 0.11f * clampedDepth * clampedDepth) * peekStepPx
                translationY = -passed * 0.78f + peekDrop
                val s = (1f - clampedDepth * 0.055f).coerceAtLeast(minScale)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 1f)
                val maxPassed = (viewportEnd - bottomAnchorOffset + itemH * 0.35f).coerceAtLeast(step * 0.9f)
                alpha = stackEdgeAlpha(passed, maxPassed)
            }
        }
}

private fun stackEdgeAlpha(passed: Float, maxPassed: Float): Float {
    val ratio = (passed / maxPassed.coerceAtLeast(1f)).coerceIn(0f, 1f)
    return when {
        ratio <= 0.58f -> 1f - ratio * 0.36f
        ratio < 0.92f -> (1f - 0.58f * 0.36f) * (1f - (ratio - 0.58f) / 0.34f)
        else -> 0f
    }.coerceIn(0f, 1f)
}
