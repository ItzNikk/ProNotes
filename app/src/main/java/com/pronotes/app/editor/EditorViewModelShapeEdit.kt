package com.pronotes.app.editor

import android.graphics.Matrix
import android.graphics.RectF
import androidx.ink.strokes.Stroke
import kotlin.math.abs

/**
 * Snapshot of the style and bounds of the currently lasso-selected shape (outline ink and/or fill).
 */
data class SelectedShapeInfo(
    val hasOutline: Boolean,
    val hasFill: Boolean,
    val strokeColor: Int,
    val strokeSize: Float,
    val strokeOpacity: Float,
    val isDashed: Boolean,
    val fillColor: Int,
    val fillOpacity: Float,
    val bounds: RectF,
)

/**
 * Pure, testable shape-editing engine for lasso selections.
 * Handles cohesive outline+fill pairing, style updates (stroke color, thickness, opacity, dashed,
 * fill toggle, fill color & opacity), morphing into any [ShapeKind], and 1:1 square snapping.
 */
object LassoShapeEditEngine {

    /**
     * If a lasso selection captures a shape's fill without its outline (or vice versa),
     * automatically pulls in the matching unlocked companion item so the whole shape moves & edits together.
     */
    fun expandWithCompanionShapeParts(allItems: List<PageItem>, selectedIds: Set<Long>): Set<Long> {
        if (selectedIds.isEmpty()) return selectedIds
        val out = LinkedHashSet<Long>(selectedIds)
        val byId = allItems.associateBy { it.id }
        val selectedFills = selectedIds.mapNotNull { byId[it] as? FillItem }.filterNot { it.isLocked }
        val selectedInks = selectedIds.mapNotNull { byId[it] as? InkItem }.filterNot { it.isLocked }

        if (selectedFills.isNotEmpty()) {
            for (item in allItems) {
                if (item !is InkItem || item.isLocked || item.id in out) continue
                val ib = item.bounds
                val tol = maxOf(18f, item.stroke.brush.size * 1.75f)
                if (selectedFills.any { f -> boundsClose(ib, f.bounds, tol) }) {
                    out += item.id
                }
            }
        }
        if (selectedInks.isNotEmpty()) {
            for (item in allItems) {
                if (item !is FillItem || item.isLocked || item.id in out) continue
                val fb = item.bounds
                if (selectedInks.any { ink ->
                        val tol = maxOf(18f, ink.stroke.brush.size * 1.75f)
                        boundsClose(ink.bounds, fb, tol)
                    }
                ) {
                    out += item.id
                }
            }
        }
        return out
    }

    private fun boundsClose(a: RectF, b: RectF, tol: Float): Boolean =
        abs(a.left - b.left) <= tol &&
            abs(a.top - b.top) <= tol &&
            abs(a.right - b.right) <= tol &&
            abs(a.bottom - b.bottom) <= tol

    /** Returns true if the selection contains at least one unlocked outline [InkItem] or [FillItem]. */
    fun hasEditableShape(allItems: List<PageItem>, selectedIds: Set<Long>): Boolean {
        if (selectedIds.isEmpty()) return false
        return allItems.any { it.id in selectedIds && !it.isLocked && (it is InkItem || it is FillItem) }
    }

    /** Inspects the currently selected ink/fill items to drive the Lasso Shape Editor controls. */
    fun inspectSelection(
        allItems: List<PageItem>,
        selectedIds: Set<Long>,
        defaultStrokeColor: Int,
        defaultStrokeSize: Float,
        defaultFillColor: Int,
    ): SelectedShapeInfo? {
        val selected = allItems.filter { it.id in selectedIds && !it.isLocked && (it is InkItem || it is FillItem) }
        if (selected.isEmpty()) return null
        val inks = selected.filterIsInstance<InkItem>()
        val fills = selected.filterIsInstance<FillItem>()
        val primaryInk = inks.firstOrNull()
        val primaryFill = fills.firstOrNull()

        val bounds = RectF(selected.first().bounds)
        selected.drop(1).forEach { bounds.union(it.bounds) }

        val rawStrokeColor = primaryInk?.stroke?.brush?.colorIntArgb ?: defaultStrokeColor
        val strokeOpacity = (((rawStrokeColor ushr 24) and 0xFF) / 255f).coerceIn(0.15f, 1f)
        val strokeColor = (rawStrokeColor and 0x00FFFFFF) or (0xFF shl 24)
        val strokeSize = (primaryInk?.stroke?.brush?.size ?: defaultStrokeSize).coerceIn(0.5f, 24f)
        val isDashed = primaryInk?.brushFamily == Brushes.DASHED

        val fillColor = primaryFill?.color ?: defaultFillColor
        val fillOpacity = (((fillColor ushr 24) and 0xFF) / 255f).coerceIn(0.1f, 1f)

        return SelectedShapeInfo(
            hasOutline = inks.isNotEmpty(),
            hasFill = fills.isNotEmpty(),
            strokeColor = strokeColor,
            strokeSize = strokeSize,
            strokeOpacity = strokeOpacity,
            isDashed = isDashed,
            fillColor = fillColor,
            fillOpacity = fillOpacity,
            bounds = bounds,
        )
    }

    /**
     * Updates style attributes (outline color, thickness, opacity, dashed/solid, fill toggle,
     * fill color/opacity) on all unlocked selected shape items without losing their geometry.
     */
    fun applyShapeStyle(
        allItems: List<PageItem>,
        selectedIds: Set<Long>,
        strokeColor: Int? = null,
        strokeSize: Float? = null,
        strokeOpacity: Float? = null,
        dashed: Boolean? = null,
        fillEnabled: Boolean? = null,
        fillColor: Int? = null,
    ): Pair<List<PageItem>, Set<Long>> {
        if (selectedIds.isEmpty()) return allItems to selectedIds
        val selectedShapeItems = allItems.filter { it.id in selectedIds && !it.isLocked && (it is InkItem || it is FillItem) }
        if (selectedShapeItems.isEmpty()) return allItems to selectedIds

        val nextSelection = LinkedHashSet<Long>(selectedIds)
        val hasExistingFill = selectedShapeItems.any { it is FillItem }
        val updated = ArrayList<PageItem>(allItems.size + 1)

        var addedFillForSelection = false
        val wantFillOn = fillEnabled == true || (fillEnabled == null && fillColor != null && !hasExistingFill)
        val wantFillOff = fillEnabled == false

        for (item in allItems) {
            if (item.id !in selectedIds || item.isLocked) {
                updated += item
                continue
            }
            when (item) {
                is FillItem -> {
                    if (wantFillOff) {
                        nextSelection.remove(item.id)
                    } else if (fillColor != null) {
                        updated += item.recolored(fillColor)
                    } else {
                        updated += item
                    }
                }
                is InkItem -> {
                    // When turning fill ON for an outline-only shape, insert the generated FillItem right beneath the first outline stroke.
                    if (wantFillOn && !hasExistingFill && !addedFillForSelection) {
                        val poly = extractFillPolygon(selectedShapeItems.filterIsInstance<InkItem>())
                        if (poly != null && poly.size >= 6) {
                            val newFill = FillItem(ItemIds.next(), poly, fillColor ?: 0xFFCDE2FB.toInt())
                            updated += newFill
                            nextSelection += newFill.id
                            addedFillForSelection = true
                        }
                    }
                    val needInkUpdate = strokeColor != null || strokeSize != null || strokeOpacity != null || dashed != null
                    if (!needInkUpdate) {
                        updated += item
                    } else {
                        val curBrush = item.stroke.brush
                        val curColor = curBrush.colorIntArgb
                        val baseRgb = (strokeColor ?: curColor) and 0x00FFFFFF
                        val alpha = strokeOpacity?.coerceIn(0.15f, 1f)
                            ?: (((curColor ushr 24) and 0xFF) / 255f).coerceIn(0.15f, 1f)
                        val newSize = (strokeSize ?: curBrush.size).coerceIn(0.5f, 24f)
                        val family = when (dashed) {
                            true -> Brushes.DASHED
                            false -> if (item.brushFamily == Brushes.DASHED) Brushes.PEN else item.brushFamily
                            null -> item.brushFamily
                        }
                        val newBrush = Brushes.create(family, baseRgb or (0xFF shl 24), newSize, alpha)
                        updated += InkItem(
                            id = item.id,
                            stroke = Stroke(newBrush, item.stroke.inputs),
                            dx = item.dx,
                            dy = item.dy,
                            familyHint = family,
                            locked = item.locked,
                        )
                    }
                }
                else -> updated += item
            }
        }
        return updated to nextSelection
    }

    /**
     * Rebuilds the selected ink/fill shape into [kind] inside its existing bounding box while
     * preserving outline style (color, width, opacity, dashed) and fill settings.
     */
    fun morphSelectionToShape(
        allItems: List<PageItem>,
        selectedIds: Set<Long>,
        kind: ShapeKind,
        strokeColor: Int,
        strokeSize: Float,
        strokeOpacity: Float,
        dashed: Boolean,
        fillEnabled: Boolean,
        fillColor: Int,
    ): Pair<List<PageItem>, Set<Long>> {
        if (selectedIds.isEmpty() || kind == ShapeKind.AUTO) return allItems to selectedIds
        val shapeTargets = allItems.filter { it.id in selectedIds && !it.isLocked && (it is InkItem || it is FillItem) }
        if (shapeTargets.isEmpty()) return allItems to selectedIds

        val bounds = RectF(shapeTargets.first().bounds)
        shapeTargets.drop(1).forEach { bounds.union(it.bounds) }
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val minW = bounds.width().coerceAtLeast(48f)
        val minH = bounds.height().coerceAtLeast(48f)
        val rect = RectF(cx - minW / 2f, cy - minH / 2f, cx + minW / 2f, cy + minH / 2f)

        val polylines = runCatching {
            ShapeBuilder.build(kind, rect.left, rect.top, rect.right, rect.bottom)
        }.getOrNull()?.filter { it.size > 1 }.orEmpty()
        if (polylines.isEmpty()) return allItems to selectedIds

        val family = if (dashed) Brushes.DASHED else Brushes.PEN
        val brush = Brushes.create(family, strokeColor, strokeSize.coerceIn(0.5f, 24f), strokeOpacity.coerceIn(0.15f, 1f))
        val replacement = ArrayList<PageItem>(polylines.size + 1)

        if (kind.closed && fillEnabled) {
            val outline = polylines.first()
            if (outline.size > 2) {
                val arr = FloatArray(outline.size * 2)
                outline.forEachIndexed { idx, (x, y) ->
                    arr[idx * 2] = x
                    arr[idx * 2 + 1] = y
                }
                replacement += FillItem(ItemIds.next(), arr, fillColor)
            }
        }
        for (line in polylines) {
            replacement += InkItem(
                id = ItemIds.next(),
                stroke = InkCodec.strokeFromPoints(line, brush),
                familyHint = family,
            )
        }

        val targetIds = shapeTargets.map { it.id }.toSet()
        val insertIndex = allItems.indexOfFirst { it.id in targetIds }.coerceAtLeast(0)
        val result = ArrayList<PageItem>(allItems.size - targetIds.size + replacement.size)
        var inserted = false
        for (i in allItems.indices) {
            val item = allItems[i]
            if (i == insertIndex && !inserted) {
                result.addAll(replacement)
                inserted = true
            }
            if (item.id !in targetIds) {
                result += item
            }
        }
        if (!inserted) result.addAll(replacement)

        val nextSelection = LinkedHashSet<Long>()
        for (id in selectedIds) {
            if (id !in targetIds) nextSelection += id
        }
        replacement.forEach { nextSelection += it.id }
        return result to nextSelection
    }

    /** Snaps the selected unlocked shape items to an exact 1:1 square centered on their current bounds. */
    fun squareSelectionBounds(allItems: List<PageItem>, selectedIds: Set<Long>): Pair<List<PageItem>, Set<Long>> {
        if (selectedIds.isEmpty()) return allItems to selectedIds
        val targets = allItems.filter { it.id in selectedIds && !it.isLocked }
        if (targets.isEmpty()) return allItems to selectedIds
        val base = RectF(targets.first().bounds)
        targets.drop(1).forEach { base.union(it.bounds) }
        val w = base.width().coerceAtLeast(1f)
        val h = base.height().coerceAtLeast(1f)
        if (abs(w - h) < 1f) return allItems to selectedIds
        val side = (w + h) * 0.5f
        val cx = base.centerX()
        val cy = base.centerY()
        val dest = RectF(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
        val updated = allItems.map { item ->
            if (item.id in selectedIds && !item.isLocked) item.stretched(base, dest) else item
        }
        return updated to selectedIds
    }

    private fun extractFillPolygon(inks: List<InkItem>): FloatArray? {
        val primary = inks.maxByOrNull { it.bounds.width() * it.bounds.height() } ?: return null
        val inputs = primary.stroke.inputs
        if (inputs.size >= 3) {
            val step = (inputs.size / 180).coerceAtLeast(1)
            val coords = ArrayList<Float>((inputs.size / step + 2) * 2)
            var i = 0
            while (i < inputs.size) {
                val pt = inputs.get(i)
                coords += pt.x + primary.dx
                coords += pt.y + primary.dy
                i += step
            }
            if ((inputs.size - 1) % step != 0) {
                val last = inputs.get(inputs.size - 1)
                coords += last.x + primary.dx
                coords += last.y + primary.dy
            }
            if (coords.size >= 6) return coords.toFloatArray()
        }
        val b = primary.bounds
        return floatArrayOf(b.left, b.top, b.right, b.top, b.right, b.bottom, b.left, b.bottom)
    }
}

/** Returns true if the current lasso selection includes any editable shape outline or fill. */
fun EditorViewModel.selectionHasEditableShape(): Boolean {
    val p = pages.getOrNull(selectionPage) ?: return false
    if (readOnly || selection.isEmpty()) return false
    return LassoShapeEditEngine.hasEditableShape(p.items, selection)
}

/** Returns style and bounds metadata for the current lasso selection's shape items. */
fun EditorViewModel.selectionShapeInfo(): SelectedShapeInfo? {
    val p = pages.getOrNull(selectionPage) ?: return null
    if (selection.isEmpty()) return null
    return LassoShapeEditEngine.inspectSelection(
        allItems = p.items,
        selectedIds = selection,
        defaultStrokeColor = shapeStyle.color,
        defaultStrokeSize = shapeStyle.size,
        defaultFillColor = shapeFillColor,
    )
}

/** Applies stroke/fill style updates to the lasso-selected shape and returns the updated selection IDs. */
fun EditorViewModel.updateSelectedShapeStyle(
    strokeColor: Int? = null,
    strokeSize: Float? = null,
    strokeOpacity: Float? = null,
    dashed: Boolean? = null,
    fillEnabled: Boolean? = null,
    fillColor: Int? = null,
): Set<Long> {
    val p = pages.getOrNull(selectionPage) ?: return selection
    if (readOnly || selection.isEmpty()) return selection
    val (nextItems, nextIds) = LassoShapeEditEngine.applyShapeStyle(
        allItems = p.items,
        selectedIds = selection,
        strokeColor = strokeColor,
        strokeSize = strokeSize,
        strokeOpacity = strokeOpacity,
        dashed = dashed,
        fillEnabled = fillEnabled,
        fillColor = fillColor,
    )
    if (nextItems === p.items) return selection
    beginEdit(selectionPage)
    applyItems(selectionPage, nextItems)
    onSelection(selectionPage, nextIds, selectionBounds)
    return nextIds
}

/** Morphs the lasso-selected shape into [kind] in place and returns the updated selection IDs. */
fun EditorViewModel.morphSelectedShape(kind: ShapeKind): Set<Long> {
    val p = pages.getOrNull(selectionPage) ?: return selection
    if (readOnly || selection.isEmpty() || kind == ShapeKind.AUTO) return selection
    val info = selectionShapeInfo() ?: return selection
    val (nextItems, nextIds) = LassoShapeEditEngine.morphSelectionToShape(
        allItems = p.items,
        selectedIds = selection,
        kind = kind,
        strokeColor = info.strokeColor,
        strokeSize = info.strokeSize,
        strokeOpacity = info.strokeOpacity,
        dashed = info.isDashed,
        fillEnabled = info.hasFill,
        fillColor = info.fillColor,
    )
    if (nextItems === p.items) return selection
    beginEdit(selectionPage)
    applyItems(selectionPage, nextItems)
    onSelection(selectionPage, nextIds, selectionBounds)
    return nextIds
}

/** Snaps the lasso-selected shape to a centered 1:1 square proportion. */
fun EditorViewModel.squareSelectedShape(): Set<Long> {
    val p = pages.getOrNull(selectionPage) ?: return selection
    if (readOnly || selection.isEmpty()) return selection
    val (nextItems, nextIds) = LassoShapeEditEngine.squareSelectionBounds(p.items, selection)
    if (nextItems === p.items) return selection
    beginEdit(selectionPage)
    applyItems(selectionPage, nextItems)
    onSelection(selectionPage, nextIds, selectionBounds)
    return nextIds
}
