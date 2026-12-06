package com.pronotes.app.editor

import android.animation.ValueAnimator
import android.graphics.RectF
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.animation.DecelerateInterpolator
import com.pronotes.app.data.ScrollDirection
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

internal fun NoteCanvasView.handleFingers(e: MotionEvent, action: Int) {
    if (velocity == null) velocity = VelocityTracker.obtain()
    velocity?.addMovement(e)
    when (action) {
        MotionEvent.ACTION_DOWN -> {
            stopScrollAnimations()
            zoomAnim?.cancel()
            mode = NoteCanvasView.Mode.PAN
            panLastX = e.x
            panLastY = e.y
            fingerContactPointer = e.getPointerId(0)
            fingerStartX = e.x
            fingerStartY = e.y
            maxFingers = 1
            fingerDownTime = SystemClock.uptimeMillis()
            fingerMoved = false
            pinched = false
            textSelecting = false
            clearStickyDrag()
            clearCardResizeDrag()
            // Notein 1:1 sticky finger interaction + direct bottom-right table/diagram resize corner
            val hitStickyGesture = if (!readOnly && pages.isNotEmpty()) {
                val (ddx, ddy) = toDoc(e.x, e.y)
                val pi = pageAt(ddx, ddy)
                val (lx, ly) = toLocal(e.x, e.y, pi)
                val stickies = pages.getOrNull(pi)?.items?.filterIsInstance<StickyItem>().orEmpty()
                val resizeHit = stickies.lastOrNull { s ->
                    !s.collapsed && !s.pinned && StickyHitZones.resizeHitRect(s.raw).contains(lx, ly)
                }
                if (resizeHit != null) {
                    Triple(pi, resizeHit, Triple(lx, ly, true))
                } else {
                    val s = stickies.lastOrNull {
                        if (it.collapsed) {
                            StickyHitZones.collapsedHitRect(it.raw, scale).contains(lx, ly)
                        } else {
                            val headerButtonsW = StickyHitZones.headerButtonsWidth(it.raw.width())
                            it.bounds.contains(lx, ly) && ly <= it.raw.top + StickyHitZones.HEADER_HIT_HEIGHT && lx < it.raw.right - headerButtonsW
                        }
                    }
                    if (s != null) Triple(pi, s, Triple(lx, ly, false)) else null
                }
            } else null
            val hitCardResize = if (hitStickyGesture == null && !readOnly && pages.isNotEmpty()) {
                val (ddx, ddy) = toDoc(e.x, e.y)
                val pi = pageAt(ddx, ddy)
                val (lx, ly) = toLocal(e.x, e.y, pi)
                hitCardResizeCorner(pi, lx, ly)?.let { Triple(pi, it, lx to ly) }
            } else null
            removeCallbacks(textPressRunnable)
            if (hitStickyGesture != null) {
                val (pi, s, info) = hitStickyGesture
                val (lx, ly, isResize) = info
                dragStickyId = s.id
                dragStickyPage = pi
                dragStickyOrigX = s.x
                dragStickyOrigY = s.y
                dragStickyOrigW = s.w
                dragStickyOrigH = s.h
                dragStickyOrigFontSize = s.fontSize
                dragStickyDownWx = lx
                dragStickyDownWy = ly
                dragStickyFromFinger = true
                dragStickyWasExpanded = !s.collapsed
                if (isResize) {
                    dragStickyResize = true
                    dragStickyActive = true
                    captureStickyResizeSnapshot()
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.beginEdit(pi)
                } else {
                    dragStickyResize = false
                    dragStickyActive = false
                    postDelayed(stickyHoldRunnable, 175L)
                }
            } else if (hitCardResize != null) {
                val (pi, info, pt) = hitCardResize
                val (cid, isDiag, origSize) = info
                startCardResize(pi, cid, isDiag, origSize.first, origSize.second, pt.first, pt.second)
            } else {
                // Long-press on PDF text selects it.
                postDelayed(textPressRunnable, 450)
            }
        }
        MotionEvent.ACTION_POINTER_DOWN -> {
            removeCallbacks(textPressRunnable)
            clearStickyDrag()
            clearCardResizeDrag()
            if (textSelecting) return
            mode = NoteCanvasView.Mode.PAN
            maxFingers = max(maxFingers, e.pointerCount)
            if (fingerDownTime == 0L) fingerDownTime = SystemClock.uptimeMillis()
            if (e.pointerCount >= 2) {
                if (!pinched) gestureFit = fitScale(pageAtGestureStart.coerceIn(0, max(0, pages.size - 1)))
                pinched = true
                scroller.forceFinished(true)
                pinchStartDist = spacing(e)
                pinchStartScale = scale
            }
            val (cx, cy) = focus(e)
            panLastX = cx
            panLastY = cy
        }
        MotionEvent.ACTION_MOVE -> {
            if (dragStickyActive && dragStickyFromFinger) {
                moveDraggedSticky(e.x, e.y)
                return
            }
            if (dragCardResizeId != -1L) {
                moveDraggedCardResize(e.x, e.y)
                return
            }
            if (textSelecting) {
                val (lx, ly) = toLocal(e.x, e.y, textPage)
                host.onTextDrag(lx, ly)
                layer.invalidate()
                return
            }
            val (cx, cy) = focus(e)
            if (hypot(cx - fingerStartX, cy - fingerStartY) > effectiveTouchSlop * 2f) {
                fingerMoved = true
                removeCallbacks(textPressRunnable)
                if (dragStickyFromFinger && !dragStickyActive) clearStickyDrag()
            }
            if (e.pointerCount >= 2 && pinchStartDist > 0f) {
                val minScale = if (isWhiteboard) 0.16f else gestureFit * 0.9f
                val maxScale = if (isWhiteboard) 8f else 6f
                val newScale = (pinchStartScale * spacing(e) / pinchStartDist).coerceIn(minScale, maxScale)
                if (abs(newScale - scale) > 0.001f) {
                    fingerMoved = true
                    host.onZoom((newScale / gestureFit * 100f).toInt())
                    val (fx, fy) = toDoc(cx, cy)
                    scale = newScale
                    transX = cx - fx * effScaleX
                    transY = cy - fy * effScaleY
                }
            }
            var dx = cx - panLastX
            var dy = cy - panLastY
            if (pull > 0f) {
                dx *= 0.45f
                dy *= 0.45f
            }
            val horizontal = settings.scroll == ScrollDirection.HORIZONTAL
            val atFitNow = scale <= fitScale(pageAtGestureStart.coerceIn(0, max(0, pages.size - 1))) * 1.06f
            val paging = !isWhiteboard && !pinched && horizontal && e.pointerCount == 1 && atFitNow
            if (paging) {
                dy = 0f
                val totalDx = abs(cx - fingerStartX)
                val totalDy = abs(cy - fingerStartY)
                val recentStylus = stylusHovering || (SystemClock.uptimeMillis() - lastStylusTime < 420L)
                // Guard against accidental page swipes: ignore touches right after stylus lift,
                // ignore vertical/diagonal brushes, require a deliberate horizontal dead-zone,
                // and gently dampen tracking speed so swiping feels calm and controlled.
                if (recentStylus || totalDx < effectiveTouchSlop * 2.4f || totalDy > totalDx * 0.72f) {
                    dx = 0f
                } else {
                    dx *= 0.85f
                }
            }
            if (horizontal && !paging && !isWhiteboard && e.pointerCount == 1 && pages.isNotEmpty()) {
                val pIdx = pageAtGestureStart.coerceIn(0, pages.size - 1)
                val (lo, hi) = pageXRange(pIdx)
                val canPrev = pIdx > 0
                val canNext = pIdx < pages.lastIndex
                val maxOver = 135f * density
                val proposedX = transX + dx
                // Allow natural elastic overswipe past the left/right edge of a zoomed-in page so users
                // can swipe to the next/previous PDF or note page without zooming back out first.
                transX = when {
                    proposedX < lo -> {
                        if (canNext) {
                            val resist = if (transX < lo) 0.42f else 1f
                            (transX + dx * resist).coerceAtLeast(lo - maxOver)
                        } else {
                            (transX + dx * 0.25f).coerceAtLeast(lo - 48f * density)
                        }
                    }
                    proposedX > hi -> {
                        if (canPrev) {
                            val resist = if (transX > hi) 0.42f else 1f
                            (transX + dx * resist).coerceAtMost(hi + maxOver)
                        } else {
                            (transX + dx * 0.25f).coerceAtMost(hi + 48f * density)
                        }
                    }
                    else -> proposedX
                }
            } else if (paging && pages.isNotEmpty()) {
                val startIdx = pageAtGestureStart.coerceIn(0, pages.size - 1)
                val last = startIdx >= pages.size - 1
                val first = startIdx <= 0
                var lo = pageCenterX((startIdx + 1).coerceAtMost(pages.size - 1))
                var hi = pageCenterX((startIdx - 1).coerceAtLeast(0))
                if (last && settings.pullToAddPage) lo -= 220f * density
                val proposed = transX + dx
                // Soft rubber-band resistance at the first page edge instead of a hard brick wall
                transX = if (first && proposed > hi) {
                    (transX + dx * 0.30f).coerceAtMost(hi + 64f * density)
                } else {
                    proposed.coerceIn(min(lo, hi), max(lo, hi))
                }
            } else {
                transX += dx
            }
            transY += dy
            panLastX = cx
            panLastY = cy
            // When zoomed in horizontal mode with active edge overswipe, avoid clamp() snapping transX back mid-drag
            val allowEdgeOverswipe = horizontal && !paging && !isWhiteboard && e.pointerCount == 1
            if (allowEdgeOverswipe) {
                val savedX = transX
                clamp(allowPull = false)
                transX = savedX
            } else {
                clamp(allowPull = e.pointerCount == 1)
            }
            updateMatrix()
        }
        MotionEvent.ACTION_POINTER_UP -> {
            val remaining = (0 until e.pointerCount).filter { it != e.actionIndex }
            if (remaining.isNotEmpty()) {
                panLastX = remaining.map { e.getX(it) }.average().toFloat()
                panLastY = remaining.map { e.getY(it) }.average().toFloat()
            }
            pinchStartDist = 0f
            if (e.pointerCount - 1 >= 2) {
                pinchStartDist = spacing(e, skip = e.actionIndex)
                pinchStartScale = scale
            }
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            removeCallbacks(textPressRunnable)
            if (dragStickyActive && dragStickyFromFinger) {
                val sp = pages.getOrNull(dragStickyPage)
                if (sp != null) updatePage(dragStickyPage, sp.items)
                clearStickyDrag()
                mode = NoteCanvasView.Mode.NONE
                maxFingers = 0
                fingerDownTime = 0L
                velocity?.recycle()
                velocity = null
                return
            }
            clearStickyDrag()
            if (dragCardResizeId != -1L) {
                finishCardResize()
                mode = NoteCanvasView.Mode.NONE
                maxFingers = 0
                fingerDownTime = 0L
                velocity?.recycle()
                velocity = null
                return
            }
            if (textSelecting) {
                textSelecting = false
                val rects = host.textSelection(textPage)
                val sb = if (rects.isEmpty()) null else RectF(rects.first()).also { r ->
                    rects.drop(1).forEach { r.union(it) }
                    pageMatrix(textPage, tmpMatrix).mapRect(r)
                }
                host.onTextEnd(sb)
                mode = NoteCanvasView.Mode.NONE
                maxFingers = 0
                fingerDownTime = 0L
                velocity?.recycle()
                velocity = null
                return
            }
            val quick = SystemClock.uptimeMillis() - fingerDownTime < 300
            if (action == MotionEvent.ACTION_UP && quick && !fingerMoved && maxFingers == 1) host.onTextClear()
            if (action == MotionEvent.ACTION_UP && quick && !fingerMoved && settings.fingerTapUndo && !readOnly) {
                when (maxFingers) {
                    2 -> {
                        host.undo()
                        syncFeel()
                        feel.cue(PaperFeel.Cue.UNDO)
                    }
                    3 -> {
                        host.redo()
                        syncFeel()
                        feel.cue(PaperFeel.Cue.UNDO)
                    }
                }
            }
            val link = if (action == MotionEvent.ACTION_UP && maxFingers == 1 && quick && !fingerMoved) linkBoxAt(e.x, e.y) else null
            val webCard = if (link == null && action == MotionEvent.ACTION_UP && maxFingers == 1 && quick && !fingerMoved) {
                val (dx, dy) = toDoc(e.x, e.y)
                val pi = pageAt(dx, dy)
                val (lx, ly) = toLocal(e.x, e.y, pi)
                val pItems = pages.getOrNull(pi)?.items.orEmpty()
                val taskSticky = if (!readOnly) pItems.lastOrNull {
                    it is StickyItem && (if (it.collapsed) StickyHitZones.collapsedHitRect(it.raw, scale).contains(lx, ly) else it.bounds.contains(lx, ly))
                } as StickyItem? else null
                val hitCollapse = taskSticky != null && !taskSticky.collapsed && StickyHitZones.foldHitRect(taskSticky.raw).contains(lx, ly)
                val hitEdit = taskSticky != null && !taskSticky.collapsed && !hitCollapse &&
                    StickyHitZones.editHitRect(taskSticky.raw).contains(lx, ly)
                val hitPin = taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit &&
                    (StickyHitZones.pinHitRect(taskSticky.raw)?.contains(lx, ly) == true)
                val hitPrevPage = taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit && !hitPin &&
                    (StickyHitZones.prevPageHitRect(taskSticky.raw)?.contains(lx, ly) == true)
                val hitNextPage = taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit && !hitPin && !hitPrevPage &&
                    (StickyHitZones.nextPageHitRect(taskSticky.raw)?.contains(lx, ly) == true)
                val hitAddPage = taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit && !hitPin && !hitPrevPage && !hitNextPage &&
                    (StickyHitZones.addPageHitRect(taskSticky.raw)?.contains(lx, ly) == true)
                val hitPrevNote = taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit && !hitPin && !hitPrevPage && !hitNextPage && !hitAddPage &&
                    (StickyHitZones.prevNoteHitRect(taskSticky.raw)?.contains(lx, ly) == true)
                val hitNextNote = taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit && !hitPin && !hitPrevPage && !hitNextPage && !hitAddPage && !hitPrevNote &&
                    (StickyHitZones.nextNoteHitRect(taskSticky.raw)?.contains(lx, ly) == true)
                val taskIdx = if (taskSticky != null && !taskSticky.collapsed && !hitCollapse && !hitEdit && !hitPin && !hitPrevPage && !hitNextPage && !hitAddPage && !hitPrevNote && !hitNextNote) {
                    findStickyChecklistLine(taskSticky, lx, ly)
                } else null
                if (taskSticky != null && taskSticky.collapsed) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyToggleCollapse(pi, taskSticky)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitCollapse) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyToggleCollapse(pi, taskSticky)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitEdit) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyTap(pi, lx, ly, taskSticky)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitPin) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyTogglePin(pi, taskSticky)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitPrevPage) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyFlipPage(pi, taskSticky, -1)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitNextPage) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyFlipPage(pi, taskSticky, 1)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitAddPage) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyAddPage(pi, taskSticky)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitPrevNote) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyJumpNote(pi, taskSticky, -1)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && hitNextNote) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyJumpNote(pi, taskSticky, 1)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && taskIdx != null) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyChecklistToggle(pi, taskSticky, taskIdx)
                    lastTapTime = 0L
                    null
                } else if (taskSticky != null && !taskSticky.collapsed && !readOnly) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyTap(pi, lx, ly, taskSticky)
                    lastTapTime = 0L
                    null
                } else {
                    pItems.lastOrNull { it is WebLinkItem && it.bounds.contains(lx, ly) } as WebLinkItem?
                }
            } else {
                null
            }
            if (link != null) {
                jumpTo(link)
                lastTapTime = 0L
            } else if (webCard != null) {
                buzz()
                host.onOpenUrl(webCard.url)
                lastTapTime = 0L
            } else if (action == MotionEvent.ACTION_UP && maxFingers == 1 && quick && !fingerMoved) {
                val now = SystemClock.uptimeMillis()
                if (now - lastTapTime < 320 && hypot(e.x - lastTapX, e.y - lastTapY) < effectiveTouchSlop * 3f) {
                    val (dx, dy) = toDoc(e.x, e.y)
                    val pi = pageAt(dx, dy)
                    val (lx, ly) = toLocal(e.x, e.y, pi)
                    val writeBox = pages.getOrNull(pi)?.items?.filterIsInstance<WriteBoxItem>()?.lastOrNull { it.bounds.contains(lx, ly) }
                    if (writeBox != null && !readOnly) {
                        buzz(HapticFeedbackConstants.CONTEXT_CLICK)
                        host.onWriteBoxDoubleTap(pi, writeBox)
                        lastTapTime = 0L
                    } else if (settings.doubleTapZoom) {
                        toggleZoom(e.x, e.y)
                        lastTapTime = 0L
                    }
                } else {
                    lastTapTime = now
                    lastTapX = e.x
                    lastTapY = e.y
                    if (selection.isNotEmpty()) clearSelection()
                    clearCircleCandidate()
                    val (dx, dy) = toDoc(e.x, e.y)
                    val pi = pageAt(dx, dy)
                    val (lx, ly) = toLocal(e.x, e.y, pi)
                    if (!readOnly) host.onStickyAutoCollapseOutside(pi, lx, ly)
                    val hitPad = (12f / scale).coerceIn(8f, 24f)
                    val hitText = if (!readOnly) {
                        pages.getOrNull(pi)?.items?.filterIsInstance<TextItem>()?.lastOrNull { t ->
                            val b = t.bounds
                            lx >= b.left - hitPad && lx <= b.right + hitPad &&
                                ly >= b.top - hitPad && ly <= b.bottom + hitPad
                        }
                    } else null
                    if (hitText != null) {
                        buzz(HapticFeedbackConstants.CLOCK_TICK)
                        lastTapTime = 0L
                        host.onTextTap(pi, lx, ly, hitText)
                    } else {
                        val hitTable = if (!readOnly) {
                            pages.getOrNull(pi)?.items?.filterIsInstance<TableItem>()?.lastOrNull { t ->
                                t.bounds.contains(lx, ly)
                            }
                        } else null
                        if (hitTable != null) {
                            val (r, c) = hitTable.cellAt(lx, ly) ?: (0 to 0)
                            buzz(HapticFeedbackConstants.CLOCK_TICK)
                            layer.pulseTouch(e.x, e.y, hitTable.color)
                            lastTapTime = 0L
                            if (isTableCheckboxHit(hitTable, r, c, lx)) {
                                host.onTableCheckboxToggle(pi, hitTable, r, c)
                            } else {
                                host.onTableTap(pi, hitTable, r, c)
                            }
                        } else {
                            val hitDiagram = if (!readOnly) {
                                pages.getOrNull(pi)?.items?.filterIsInstance<DiagramItem>()?.lastOrNull { d ->
                                    d.bounds.contains(lx, ly)
                                }
                            } else null
                            if (hitDiagram != null) {
                                buzz(HapticFeedbackConstants.CLOCK_TICK)
                                layer.pulseTouch(e.x, e.y, hitDiagram.color)
                                lastTapTime = 0L
                                host.onDiagramTap(pi, hitDiagram)
                            } else if (host.isKeyboardMode()) {
                                host.onPageTap(pi, lx, ly)
                            }
                        }
                    }
                }
            }
            host.onZoom(null)
            val pulled = pull >= pullTrigger
            if (pulled) {
                buzz()
                syncFeel()
                feel.cue(PaperFeel.Cue.ADD)
                host.onPullAddPage()
            }
            pull = 0f
            releaseFling(pulled)
            mode = NoteCanvasView.Mode.NONE
            maxFingers = 0
            fingerDownTime = 0L
            pinchStartDist = 0f
            velocity?.recycle()
            velocity = null
        }
    }
}

/** transX range that keeps page [i] filling the screen sideways (or centred when narrower). */
internal fun NoteCanvasView.pageXRange(i: Int): Pair<Float, Float> {
    val p = pages[i]
    val left = -ox(i) * scale
    val w = p.width * scale
    if (w <= width) {
        val c = (width - w) / 2f + left
        return c to c
    }
    return (width - w + left) to left
}

internal fun NoteCanvasView.releaseFling(pulled: Boolean) {
    if (pinched) {
        pinched = false
        settleAfterPinch()
        return
    }
    val vt = velocity ?: return
    vt.computeCurrentVelocity(1000)
    val vx = vt.xVelocity
    val vy = vt.yVelocity
    val horizontal = settings.scroll == ScrollDirection.HORIZONTAL
    if (!fingerMoved || pulled) return
    if (isWhiteboard) {
        scroller.fling(
            transX.toInt(), transY.toInt(), vx.toInt(), vy.toInt(),
            -1_000_000, 1_000_000, -1_000_000, 1_000_000,
        )
        postInvalidateOnAnimation()
        return
    }
    val start = pageAtGestureStart.coerceIn(0, max(0, pages.size - 1))
    val atFit = scale <= fitScale(start) * 1.06f
    val recentStylus = stylusHovering || (SystemClock.uptimeMillis() - lastStylusTime < 420L)
    if (horizontal && !atFit && pages.isNotEmpty()) {
        val (lo, hi) = pageXRange(start)
        val overNext = lo - transX
        val overPrev = transX - hi
        val edgeTurnDist = 115f * density
        val edgeFlickVel = 1100f * density
        // Zoomed-in edge overswipe requires a deliberate pull past the edge so panning never triggers accidental flips
        if (!recentStylus && (overNext > edgeTurnDist || (overNext > 32f * density && vx < -edgeFlickVel))) {
            if (start < pages.lastIndex) {
                animateToPage(start + 1, animate = true, velocityX = vx, fitTargetScale = true)
                return
            }
        } else if (!recentStylus && (overPrev > edgeTurnDist || (overPrev > 32f * density && vx > edgeFlickVel))) {
            if (start > 0) {
                animateToPage(start - 1, animate = true, velocityX = vx, fitTargetScale = true)
                return
            }
        }
        // Spring back smoothly if nudged slightly past the edge, otherwise fling within the zoomed page
        val clampedX = transX.coerceIn(lo, hi)
        if (abs(clampedX - transX) > 1f) {
            scroller.startScroll(transX.toInt(), transY.toInt(), (clampedX - transX).toInt(), 0, 260)
            postInvalidateOnAnimation()
            return
        }
        val pad = if (isFullPageMode) 0f else 24f * density
        val ch = docH * effScaleY
        scroller.fling(
            transX.toInt(), transY.toInt(), (vx * 0.72f).toInt(), (vy * 0.85f).toInt(), lo.toInt(), hi.toInt(),
            min(0f, height - ch - pad).toInt(), pad.toInt(),
        )
        postInvalidateOnAnimation()
        return
    }
    if (horizontal && atFit && !pulled && pages.isNotEmpty()) {
        val startCenterX = pageCenterX(start)
        val dragDeltaX = transX - startCenterX
        val turnThresholdPx = (width * 0.34f).coerceIn(100f * density, 260f * density)
        val flickVelPx = 560f * density
        val minFlickTravelPx = 38f * density
        val verticalDominant = abs(vy) > abs(vx) * 1.10f && abs(dragDeltaX) < turnThresholdPx
        val target = when {
            recentStylus || verticalDominant -> start
            vx < -flickVelPx && dragDeltaX < -minFlickTravelPx -> (start + 1).coerceAtMost(pages.lastIndex)
            vx > flickVelPx && dragDeltaX > minFlickTravelPx -> (start - 1).coerceAtLeast(0)
            dragDeltaX < -turnThresholdPx -> (start + 1).coerceAtMost(pages.lastIndex)
            dragDeltaX > turnThresholdPx -> (start - 1).coerceAtLeast(0)
            else -> start
        }
        animateToPage(target, animate = true, velocityX = if (target == start) 0f else vx, fitTargetScale = true)
        return
    }
    val pad = if (isFullPageMode) 0f else 24f * density
    val cw = docW * effScaleX
    val ch = docH * effScaleY
    scroller.fling(
        transX.toInt(), transY.toInt(), vx.toInt(), vy.toInt(),
        min(0f, width - cw - pad).toInt(), pad.toInt(),
        min(0f, height - ch - pad).toInt(), pad.toInt(),
    )
    clamp()
    updateMatrix()
    postInvalidateOnAnimation()
}

internal fun NoteCanvasView.settleAfterPinch() {
    if (pages.isEmpty() || width == 0) return
    if (isWhiteboard) {
        updateMatrix()
        return
    }
    val horizontal = settings.scroll == ScrollDirection.HORIZONTAL
    val page = pageAtGestureStart.coerceIn(0, pages.size - 1)
    val fromS = scale
    val fromX = transX
    val fromY = transY
    when {
        horizontal && scale <= gestureFit * 1.3f -> {
            scale = fitScale(page)
            centerOn(page)
            lastTarget = page
        }
        scale < gestureFit -> {
            val (fx, fy) = toDoc(width / 2f, height / 2f)
            scale = gestureFit
            transX = width / 2f - fx * effScaleX
            transY = height / 2f - fy * effScaleY
            clamp()
        }
        else -> {
            clamp()
            updateMatrix()
            return
        }
    }
    val toS = scale
    val toX = transX
    val toY = transY
    zoomAnim?.cancel()
    scale = fromS
    transX = fromX
    transY = fromY
    zoomAnim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = if (settings.animationsRemoved()) 160L else 240L
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            val t = it.animatedValue as Float
            scale = fromS + (toS - fromS) * t
            transX = fromX + (toX - fromX) * t
            transY = fromY + (toY - fromY) * t
            updateMatrix()
        }
        start()
    }
}

internal fun NoteCanvasView.toggleZoom(x: Float, y: Float) {
    if (pages.isEmpty()) return
    zoomAnim?.cancel()
    scroller.forceFinished(true)
    val page = currentIndex
    val fit = fitScale(page)
    val zoomIn = scale <= fit * 1.3f
    val fromS = scale
    val fromX = transX
    val fromY = transY
    val (fx, fy) = toDoc(x, y)
    if (zoomIn) {
        scale = fit * 2f
        transX = x - fx * effScaleX
        transY = y - fy * effScaleY
        clamp()
    } else {
        scale = fit
        if (isWhiteboard) {
            val p = pages[page]
            transX = (width - p.width * scale) / 2f - ox(page) * scale
            transY = (height - p.height * scale) / 2f - oy(page) * scale
        } else if (settings.scroll == ScrollDirection.VERTICAL) {
            transY = y - fy * effScaleY
            transX = (width - docW * effScaleX) / 2f
            clamp()
        } else {
            centerOn(page)
        }
        lastTarget = page
    }
    val toS = scale
    val toX = transX
    val toY = transY
    scale = fromS
    transX = fromX
    transY = fromY
    zoomAnim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = if (settings.animationsRemoved()) 180L else 260L
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            val t = it.animatedValue as Float
            scale = fromS + (toS - fromS) * t
            transX = fromX + (toX - fromX) * t
            transY = fromY + (toY - fromY) * t
            updateMatrix()
        }
        start()
    }
}

internal fun NoteCanvasView.focus(e: MotionEvent): Pair<Float, Float> {
    var sx = 0f
    var sy = 0f
    for (i in 0 until e.pointerCount) {
        sx += e.getX(i)
        sy += e.getY(i)
    }
    return sx / e.pointerCount to sy / e.pointerCount
}

internal fun NoteCanvasView.spacing(e: MotionEvent, skip: Int = -1): Float {
    val idx = (0 until e.pointerCount).filter { it != skip }
    if (idx.size < 2) return 0f
    return hypot(e.getX(idx[0]) - e.getX(idx[1]), e.getY(idx[0]) - e.getY(idx[1]))
}

internal fun NoteCanvasView.trackPenButton(e: MotionEvent) {
    val action = e.actionMasked
    if (action == MotionEvent.ACTION_HOVER_EXIT || action == 216 || action == 218) return
    val now = SystemClock.uptimeMillis()
    val name = e.device?.name?.takeIf { it.isNotBlank() } ?: lastStylusDeviceName
    val prof = host.penProfile(name)
    // Older Tab S6/S7+ EMR firmware can signal a hovering side-button press via TOOL_TYPE_ERASER
    // or Samsung action 215/217 without setting BUTTON_STYLUS_PRIMARY.
    val held = sideButtonHeld(e, 0) ||
        (e.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER && action != MotionEvent.ACTION_BUTTON_RELEASE)
    val outcome = stylusButtons.onHoverOrButtonEvent(
        nowMs = now,
        heldNow = held,
        isExplicitRelease = action == MotionEvent.ACTION_BUTTON_RELEASE,
        isTouchingCanvas = touchActive,
        suppressClick = selection.isNotEmpty() || penBtnTransformActive,
        lastPenTouchAtMs = lastPenTouchAt,
        doubleClickWindowMs = settings.penClickDelay.ms,
        hasDoubleClickAction = prof.doubleClick != com.pronotes.app.data.PenAction.NONE,
    )
    dispatchPenButtonOutcome(outcome, e.x, e.y, name)
}

internal fun NoteCanvasView.dispatchPenButtonOutcome(
    outcome: StylusButtonTracker.ReleaseOutcome,
    x: Float,
    y: Float,
    deviceName: String,
) {
    when (outcome.action) {
        StylusButtonTracker.ReleaseAction.NONE -> Unit
        StylusButtonTracker.ReleaseAction.DOUBLE_CLICK -> {
            pendingClick?.let { removeCallbacks(it) }
            pendingClick = null
            buzz(android.view.HapticFeedbackConstants.CLOCK_TICK)
            host.onPenButton(true, x, y, deviceName)
        }
        StylusButtonTracker.ReleaseAction.SINGLE_CLICK_NOW -> {
            pendingClick?.let { removeCallbacks(it) }
            pendingClick = null
            buzz(android.view.HapticFeedbackConstants.CLOCK_TICK)
            host.onPenButton(false, x, y, deviceName)
        }
        StylusButtonTracker.ReleaseAction.SINGLE_CLICK_DELAYED -> {
            pendingClick?.let { removeCallbacks(it) }
            pendingClick = Runnable {
                pendingClick = null
                buzz(android.view.HapticFeedbackConstants.CLOCK_TICK)
                host.onPenButton(false, x, y, deviceName)
            }.also { postDelayed(it, outcome.delayMs) }
        }
    }
}

internal fun NoteCanvasView.clearHover() {
    removeCallbacks(hoverTimeout)
    if (layer.hoverDot != null || layer.hoverAt != null) {
        layer.hoverDot = null
        layer.hoverAt = null
        layer.invalidate()
    }
}
