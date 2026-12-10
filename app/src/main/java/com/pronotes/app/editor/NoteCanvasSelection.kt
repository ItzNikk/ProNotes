package com.pronotes.app.editor

import android.graphics.Matrix
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

internal fun NoteCanvasView.select(page: Int, lasso: Lasso, outline: List<Pt>? = null) {
    val p = pages.getOrNull(page) ?: return
    val rawMatchedIds = p.items.filter { lassoAllows(it) && lasso.selects(it) }.map { it.id }.toSet()
    val matchedIds = LassoShapeEditEngine.expandWithCompanionShapeParts(p.items, rawMatchedIds)
    if (matchedIds.isNotEmpty()) {
        selectItems(page, matchedIds, outline)
        return
    }
    // Allow empty-region lasso on both PDFs and notebooks (crop, copy image, sticker, screenshot, or flashcard)
    run {
        val raw = RectF(lasso.bounds)
        val clamped = RectF(
            raw.left.coerceIn(0f, p.width),
            raw.top.coerceIn(0f, p.height),
            raw.right.coerceIn(0f, p.width),
            raw.bottom.coerceIn(0f, p.height),
        )
        if (clamped.width() >= 20f && clamped.height() >= 20f) {
            clearSelection()
            val screenRect = pageToScreen(page, clamped) ?: return
            host.onPdfLassoRegion(page, clamped, screenRect, outline)
            return
        }
    }
    selectItems(page, emptySet(), null)
}

internal fun NoteCanvasView.selectionPageBounds(): RectF? {
    val p = pages.getOrNull(selectionPage) ?: return null
    val items = p.items.filter { it.id in selection }
    if (items.isEmpty()) return null
    val r = RectF(items.first().bounds)
    items.drop(1).forEach { r.union(it.bounds) }
    r.inset(-12f, -12f)
    liveMatrix?.let { if (grab != NoteCanvasView.Grab.ROTATE && grab != NoteCanvasView.Grab.PEN_TRANSFORM) it.mapRect(r) }
    return r
}

/** Selection box without live transform, for hit testing and rotate drawing. */
internal fun NoteCanvasView.selectionBaseBounds(): RectF? {
    val keep = liveMatrix
    liveMatrix = null
    val r = selectionPageBounds()
    liveMatrix = keep
    return r
}

internal fun NoteCanvasView.handleRadius() = 24f * density
internal fun NoteCanvasView.rotateHandleOffset() = 36f * density

private fun pointInOutline(x: Float, y: Float, poly: List<Pt>): Boolean {
    if (poly.size < 3) return false
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val xi = poly[i].first; val yi = poly[i].second
        val xj = poly[j].first; val yj = poly[j].second
        val intersect = ((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

/** Starts move / resize / stretch / rotate when the pen lands on the selection or one of its handles. */
internal fun NoteCanvasView.beginGrab(px: Float, py: Float, allowPenFreeTransform: Boolean = false): Boolean {
    val base = selectionBaseBounds() ?: return false
    val p = pages.getOrNull(selectionPage)
    if (p != null && selection.isNotEmpty() && p.items.filter { it.id in selection }.all { it.isLocked }) {
        return false
    }
    val sb = RectF(base)
    pageMatrix(selectionPage, tmpMatrix).mapRect(sb)
    val (lx, ly) = toLocal(px, py, selectionPage)
    val corners = listOf(sb.left to sb.top, sb.right to sb.top, sb.right to sb.bottom, sb.left to sb.bottom)
    val baseCorners = listOf(base.left to base.top, base.right to base.top, base.right to base.bottom, base.left to base.bottom)
    val hit = corners.indexOfFirst { (cx, cy) -> hypot(px - cx, py - cy) < handleRadius() }
    val midHit = listOf(
        (sb.left to sb.centerY()) to NoteCanvasView.Grab.STRETCH_L,
        (sb.right to sb.centerY()) to NoteCanvasView.Grab.STRETCH_R,
        (sb.centerX() to sb.top) to NoteCanvasView.Grab.STRETCH_T,
        (sb.centerX() to sb.bottom) to NoteCanvasView.Grab.STRETCH_B,
    ).firstOrNull { (pt, _) -> hypot(px - pt.first, py - pt.second) < handleRadius() * 0.85f }?.second
    val insideOutline = selectionOutline?.let { pointInOutline(lx, ly, it) } == true
    val expandedSb = RectF(sb).apply { inset(-42f * density, -42f * density) }
    grab = when {
        selectionTransformEnabled && hit >= 0 -> {
            val opp = baseCorners[(hit + 2) % 4]
            anchorX = opp.first
            anchorY = opp.second
            NoteCanvasView.Grab.SCALE
        }
        selectionTransformEnabled && midHit != null -> midHit
        selectionTransformEnabled && hypot(px - sb.centerX(), py - (sb.top - rotateHandleOffset())) < handleRadius() -> {
            anchorX = base.centerX()
            anchorY = base.centerY()
            NoteCanvasView.Grab.ROTATE
        }
        allowPenFreeTransform && (insideOutline || expandedSb.contains(px, py)) -> {
            anchorX = base.centerX()
            anchorY = base.centerY()
            NoteCanvasView.Grab.PEN_TRANSFORM
        }
        insideOutline || sb.contains(px, py) -> NoteCanvasView.Grab.MOVE
        else -> return false
    }
    activePage = selectionPage
    mode = NoteCanvasView.Mode.MOVE
    grabStartX = lx
    grabStartY = ly
    grabBase.set(base)
    liveBox.set(base)
    liveScale = 1f
    liveScaleX = 1f
    liveScaleY = 1f
    liveDeg = 0f
    liveMatrix = Matrix()
    if (grab == NoteCanvasView.Grab.MOVE) {
        startEdgeScroll(px, py)
    } else {
        stopEdgeScroll()
    }
    return true
}

internal fun NoteCanvasView.updateGrab(x: Float, y: Float, scrollAtEdge: Boolean = true) {
    val m = Matrix()
    when (grab) {
        NoteCanvasView.Grab.MOVE -> {
            var moveX = x
            var moveY = y
            if (scrollAtEdge && width > 0 && height > 0) {
                val pt = floatArrayOf(x, y)
                pageMatrix(selectionPage, tmpMatrix).mapPoints(pt)
                val sx = pt[0]
                val sy = pt[1]
                val edge = 84f * density
                val step = 16f * density
                var scrolled = false
                if (sy < edge) { transY += step; scrolled = true }
                else if (sy > height - edge) { transY -= step; scrolled = true }
                if (sx < edge) { transX += step; scrolled = true }
                else if (sx > width - edge) { transX -= step; scrolled = true }
                if (scrolled) {
                    clamp(allowPull = true)
                    updateMatrix()
                    val local = toLocal(sx, sy, selectionPage)
                    moveX = local.first
                    moveY = local.second
                }
            }
            m.setTranslate(moveX - grabStartX, moveY - grabStartY)
        }
        NoteCanvasView.Grab.SCALE -> {
            val d0 = hypot(grabStartX - anchorX, grabStartY - anchorY).coerceAtLeast(1f)
            liveScale = (hypot(x - anchorX, y - anchorY) / d0).coerceIn(0.1f, 12f)
            m.setScale(liveScale, liveScale, anchorX, anchorY)
        }
        NoteCanvasView.Grab.STRETCH_L,
        NoteCanvasView.Grab.STRETCH_R,
        NoteCanvasView.Grab.STRETCH_T,
        NoteCanvasView.Grab.STRETCH_B -> {
            val dx = x - grabStartX
            val dy = y - grabStartY
            liveBox.set(grabBase)
            when (grab) {
                NoteCanvasView.Grab.STRETCH_L -> liveBox.left = (grabBase.left + dx).coerceAtMost(grabBase.right - 36f)
                NoteCanvasView.Grab.STRETCH_R -> liveBox.right = (grabBase.right + dx).coerceAtLeast(grabBase.left + 36f)
                NoteCanvasView.Grab.STRETCH_T -> liveBox.top = (grabBase.top + dy).coerceAtMost(grabBase.bottom - 36f)
                NoteCanvasView.Grab.STRETCH_B -> liveBox.bottom = (grabBase.bottom + dy).coerceAtLeast(grabBase.top + 36f)
                else -> Unit
            }
            liveScaleX = (liveBox.width() / grabBase.width().coerceAtLeast(1f)).coerceIn(0.15f, 8f)
            liveScaleY = (liveBox.height() / grabBase.height().coerceAtLeast(1f)).coerceIn(0.15f, 8f)
            m.setRectToRect(grabBase, liveBox, Matrix.ScaleToFit.FILL)
        }
        NoteCanvasView.Grab.ROTATE -> {
            val a0 = Math.toDegrees(atan2((grabStartY - anchorY).toDouble(), (grabStartX - anchorX).toDouble()))
            val a1 = Math.toDegrees(atan2((y - anchorY).toDouble(), (x - anchorX).toDouble()))
            var deg = (a1 - a0).toFloat()
            val snapped = (Math.round(deg / 15f) * 15).toFloat()
            if (abs(deg - snapped) < 4f) deg = snapped // snap to 15° steps
            liveDeg = deg
            m.setRotate(deg, anchorX, anchorY)
        }
        NoteCanvasView.Grab.PEN_TRANSFORM -> {
            val d0 = hypot(grabStartX - anchorX, grabStartY - anchorY).coerceAtLeast(28f)
            val d1 = hypot(x - anchorX, y - anchorY).coerceAtLeast(10f)
            liveScale = (d1 / d0).coerceIn(0.15f, 8f)
            val a0 = Math.toDegrees(atan2((grabStartY - anchorY).toDouble(), (grabStartX - anchorX).toDouble()))
            val a1 = Math.toDegrees(atan2((y - anchorY).toDouble(), (x - anchorX).toDouble()))
            var deg = (a1 - a0).toFloat()
            val snapped = (Math.round(deg / 15f) * 15).toFloat()
            if (abs(deg - snapped) < 3.5f) deg = snapped
            liveDeg = deg
            m.setScale(liveScale, liveScale, anchorX, anchorY)
            m.postRotate(liveDeg, anchorX, anchorY)
        }
    }
    liveMatrix = m
}

internal fun NoteCanvasView.reportSelection() {
    val wb = if (selection.isEmpty()) null else selectionPageBounds()
    if (wb == null) {
        host.onSelectionChanged(selectionPage, emptySet(), null)
        return
    }
    val sb = RectF(wb)
    pageMatrix(selectionPage, tmpMatrix).mapRect(sb)
    host.onSelectionChanged(selectionPage, selection, sb)
}

internal fun NoteCanvasView.commitMove() {
    stopEdgeScroll()
    val initialPage = pages.getOrNull(selectionPage) ?: return
    val m = liveMatrix
    liveMatrix = null
    if (m != null && !m.isIdentity) {
        if (grab == NoteCanvasView.Grab.MOVE) {
            val v = FloatArray(9)
            m.getValues(v)
            val dx = v[Matrix.MTRANS_X]
            val dy = v[Matrix.MTRANS_Y]
            val movedBounds = selectionBaseBounds()?.also { m.mapRect(it) }
            val vertical = settings.scroll == com.pronotes.app.data.ScrollDirection.VERTICAL
            val wasPulledPastEnd = pull > pullTrigger * 0.45f
            pull = 0f

            var addedNewPage = false
            val targetPage = if (movedBounds != null) {
                val docCx = ox(selectionPage) + movedBounds.centerX()
                val docCy = oy(selectionPage) + movedBounds.centerY()
                val (ptrDocX, ptrDocY) = toDoc(dragScreenX, dragScreenY)
                val lastIdx = pages.lastIndex
                val pastEnd = lastIdx >= 0 && (
                    wasPulledPastEnd ||
                        (vertical && (docCy > oy(lastIdx) + pages[lastIdx].height - 12f || ptrDocY > oy(lastIdx) + pages[lastIdx].height + 16f)) ||
                        (!vertical && (docCx > ox(lastIdx) + pages[lastIdx].width - 12f || ptrDocX > ox(lastIdx) + pages[lastIdx].width + 16f))
                    )
                if (pastEnd && !initialPage.isWhiteboard) {
                    host.onAddPageForDrop()
                    addedNewPage = true
                    pages.lastIndex
                } else {
                    val centerPage = pageAt(docCx, docCy)
                    val ptrPage = pageAt(ptrDocX, ptrDocY)
                    // If the user explicitly dragged their finger/pen onto another page, prefer that page
                    // when the selection overlaps or approaches it.
                    if (centerPage != selectionPage) {
                        centerPage
                    } else if (ptrPage != selectionPage && ptrPage in pages.indices) {
                        val tp = pages[ptrPage]
                        val ptrOnTarget = ptrDocX in ox(ptrPage)..(ox(ptrPage) + tp.width) &&
                            ptrDocY in oy(ptrPage)..(oy(ptrPage) + tp.height)
                        if (ptrOnTarget) ptrPage else centerPage
                    } else {
                        centerPage
                    }
                }
            } else selectionPage

            val srcPage = pages.getOrNull(selectionPage) ?: return
            if (targetPage != selectionPage && targetPage in pages.indices) {
                val tp = pages[targetPage]
                var totalDx = dx + (ox(selectionPage) - ox(targetPage))
                var totalDy = dy + (oy(selectionPage) - oy(targetPage))
                // Ensure items dropped in the gap or onto a brand-new page land cleanly inside the target page.
                if (movedBounds != null && !tp.isWhiteboard) {
                    val destL = movedBounds.left + (ox(selectionPage) - ox(targetPage))
                    val destT = movedBounds.top + (oy(selectionPage) - oy(targetPage))
                    val destR = movedBounds.right + (ox(selectionPage) - ox(targetPage))
                    val destB = movedBounds.bottom + (oy(selectionPage) - oy(targetPage))
                    val pad = 32f
                    var nudgeX = 0f
                    var nudgeY = 0f
                    if (destR < pad) nudgeX = pad - destL
                    else if (destL > tp.width - pad) nudgeX = (tp.width - pad) - destR
                    if (destB < pad) nudgeY = pad - destT
                    else if (destT > tp.height - pad) nudgeY = (tp.height - pad) - destB
                    if (addedNewPage) {
                        if (destT < pad) nudgeY = pad - destT
                        if (destL < pad) nudgeX = pad - destL
                        else if (destR > tp.width - pad) nudgeX = ((tp.width - pad) - destR).coerceAtLeast(pad - destL)
                    }
                    totalDx += nudgeX
                    totalDy += nudgeY
                }
                val movableIds = srcPage.items.filter { it.id in selection && !it.isLocked }.map { it.id }.toSet()
                val movedToTarget = srcPage.items.filter { it.id in movableIds }.map { item ->
                    val movedItem = item.translated(totalDx, totalDy)
                    if (movedItem is MindNodeItem && !tp.isWhiteboard) {
                        val maxX = (tp.width - movedItem.w - 56f).coerceAtLeast(56f)
                        val maxY = (tp.height - movedItem.h - 56f).coerceAtLeast(56f)
                        movedItem.copy(x = movedItem.x.coerceIn(56f, maxX), y = movedItem.y.coerceIn(56f, maxY))
                    } else {
                        movedItem
                    }
                }
                updatePages(mapOf(
                    selectionPage to srcPage.items.filterNot { it.id in movableIds },
                    targetPage to (tp.items + movedToTarget),
                ))
                selectionOutline = selectionOutline?.map { (x, y) -> (x + totalDx) to (y + totalDy) }
                selectionPage = targetPage
                activePage = targetPage
                host.onCurrentPage(targetPage)
                clamp()
                updateMatrix()
                if (!vertical || addedNewPage) {
                    scrollToPage(targetPage, animate = true)
                }
            } else {
                host.beginEdit(selectionPage)
                val items = srcPage.items.map {
                    if (it.id in selection) {
                        val movedItem = it.translated(dx, dy)
                        if (movedItem is MindNodeItem && !srcPage.isWhiteboard) {
                            val maxX = (srcPage.width - movedItem.w - 56f).coerceAtLeast(56f)
                            val maxY = (srcPage.height - movedItem.h - 56f).coerceAtLeast(56f)
                            movedItem.copy(x = movedItem.x.coerceIn(56f, maxX), y = movedItem.y.coerceIn(56f, maxY))
                        } else {
                            movedItem
                        }
                    } else {
                        it
                    }
                }
                updatePage(selectionPage, items)
                selectionOutline = selectionOutline?.map { (x, y) ->
                    val a = floatArrayOf(x, y)
                    m.mapPoints(a)
                    a[0] to a[1]
                }
                clamp()
                updateMatrix()
            }
        } else {
            host.beginEdit(selectionPage)
            val items = when (grab) {
                NoteCanvasView.Grab.SCALE -> initialPage.items.map { if (it.id in selection) it.transformed(m, liveScale, 0f) else it }
                NoteCanvasView.Grab.STRETCH_L,
                NoteCanvasView.Grab.STRETCH_R,
                NoteCanvasView.Grab.STRETCH_T,
                NoteCanvasView.Grab.STRETCH_B -> initialPage.items.map {
                    if (it.id in selection) it.stretched(grabBase, liveBox) else it
                }
                NoteCanvasView.Grab.ROTATE -> initialPage.items.map { if (it.id in selection) it.transformed(m, 1f, liveDeg) else it }
                NoteCanvasView.Grab.PEN_TRANSFORM -> initialPage.items.map { if (it.id in selection) it.transformed(m, liveScale, liveDeg) else it }
                NoteCanvasView.Grab.MOVE -> initialPage.items
            }
            updatePage(selectionPage, items)
            // The lasso loop follows the content.
            selectionOutline = selectionOutline?.map { (x, y) ->
                val a = floatArrayOf(x, y)
                m.mapPoints(a)
                a[0] to a[1]
            }
        }
    }
    liveScale = 1f
    liveScaleX = 1f
    liveScaleY = 1f
    liveDeg = 0f
    reportSelection()
}

/** Returns the line index in active sticky page text when (wx, wy) hits a checklist checkbox gutter, else null. */
internal fun NoteCanvasView.findStickyChecklistLine(item: StickyItem, wx: Float, wy: Float): Int? {
    val activeText = item.activePageText().ifBlank { item.text }
    if (item.collapsed || activeText.isBlank()) return null
    val r = item.raw
    val barH = minOf(r.height(), 38f)
    if (wx > r.left + 64f || wy < r.top + barH || wy > r.bottom - StickyHitZones.FOOTER_HEIGHT - 4f) return null
    val fSize = StickyPagination.optimalFontSize(activeText, r.width(), r.height(), item.font)
    val lineStep = (fSize * 1.38f).coerceAtLeast(22f)
    var cy = r.top + barH + 7f
    activeText.split('\n').forEachIndexed { idx, line ->
        val tr = line.trimStart()
        val isTask = tr.startsWith("- [ ] ") || tr.startsWith("- [x] ", ignoreCase = true) || tr.startsWith("☐ ") || tr.startsWith("☑ ")
        if (wy >= cy - 4f && wy <= cy + lineStep + 6f) {
            return if (isTask) idx else null
        }
        cy += lineStep
    }
    return null
}
