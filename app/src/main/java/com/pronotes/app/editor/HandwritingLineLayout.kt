package com.pronotes.app.editor

import android.graphics.RectF
import com.pronotes.app.data.PaperStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Groups handwritten ink strokes into horizontal reading lines sorted top-to-bottom,
 * with strokes inside each line ordered left-to-right.
 */
internal fun handwritingLines(strokes: List<InkItem>): List<List<InkItem>> {
    if (strokes.isEmpty()) return emptyList()
    if (strokes.size == 1) return listOf(strokes)

    val heights = strokes.map { it.bounds.height() }.filter { it >= 10f }.sorted()
    val medianH = if (heights.isNotEmpty()) heights[heights.size / 2] else 32f
    val (smallMarks, mainStrokes) = strokes.partition { s ->
        s.bounds.width() < medianH * 0.55f && s.bounds.height() < medianH * 0.48f
    }
    val base = if (mainStrokes.isNotEmpty()) mainStrokes else strokes
    val sorted = base.sortedWith(compareBy<InkItem> { it.bounds.left }.thenBy { it.bounds.centerY() })
    val groups = ArrayList<MutableList<InkItem>>()
    val groupBounds = ArrayList<RectF>()
    val groupAnchorY = ArrayList<Float>()
    val groupAnchorH = ArrayList<Float>()

    for (stroke in sorted) {
        val sb = stroke.bounds
        val sHeight = sb.height().coerceAtLeast(12f)
        var bestIdx = -1
        var bestScore = Float.MAX_VALUE
        for (i in groupBounds.indices) {
            val gb = groupBounds[i]
            val localY = groupAnchorY[i]
            val localH = groupAnchorH[i]
            val overlap = min(sb.bottom, gb.bottom) - max(sb.top, gb.top)
            val threshold = max(max(sHeight, localH), medianH) * 0.68f
            val localCenterDist = abs(sb.centerY() - localY)
            val groupCenterDist = abs(sb.centerY() - gb.centerY())
            val effectiveDist = min(localCenterDist, groupCenterDist)
            // Allow gentle writing slant along horizontally continuing strokes without merging distinct stacked lines.
            val horizGap = (sb.left - gb.right).coerceAtLeast(0f)
            val slantBonus = if (horizGap <= medianH * 3.5f) 1.12f else 0.92f
            if (overlap > -threshold * 0.22f || effectiveDist <= threshold * slantBonus) {
                val score = effectiveDist + horizGap * 0.04f
                if (score < bestScore) {
                    bestScore = score
                    bestIdx = i
                }
            }
        }
        if (bestIdx >= 0) {
            groups[bestIdx].add(stroke)
            groupBounds[bestIdx].union(sb)
            // Exponentially blend local anchor baseline so slanted lines track smoothly left-to-right.
            groupAnchorY[bestIdx] = groupAnchorY[bestIdx] * 0.45f + sb.centerY() * 0.55f
            groupAnchorH[bestIdx] = groupAnchorH[bestIdx] * 0.5f + sHeight * 0.5f
        } else {
            groups.add(mutableListOf(stroke))
            groupBounds.add(RectF(sb))
            groupAnchorY.add(sb.centerY())
            groupAnchorH.add(sHeight)
        }
    }

    // Attach dots, accents, t-crossbars, punctuation, and small symbol marks to their nearest parent line
    if (mainStrokes.isNotEmpty()) {
        for (mark in smallMarks) {
            val mb = mark.bounds
            var bestIdx = 0
            var bestCost = Float.MAX_VALUE
            for (i in groupBounds.indices) {
                val gb = groupBounds[i]
                val dy = when {
                    mb.centerY() < gb.top -> gb.top - mb.centerY()
                    mb.centerY() > gb.bottom -> mb.centerY() - gb.bottom
                    else -> 0f
                }
                val dx = when {
                    mb.centerX() < gb.left -> gb.left - mb.centerX()
                    mb.centerX() > gb.right -> mb.centerX() - gb.right
                    else -> 0f
                }
                // Strongly prefer a line horizontally overlapping this dot/accent/crossbar.
                val horizOverlapPenalty = if (dx <= medianH * 0.8f) 0f else dx * 0.9f
                val cost = dy * 2.1f + horizOverlapPenalty + abs(mb.centerY() - gb.centerY()) * 0.25f
                if (cost < bestCost) {
                    bestCost = cost
                    bestIdx = i
                }
            }
            groups[bestIdx].add(mark)
            groupBounds[bestIdx].union(mb)
        }
    }

    // Preserve original stroke creation order (via index in input) within each line for accurate ML Kit temporal decoding
    val orderMap = strokes.withIndex().associate { (idx, item) -> item.id to idx }
    return groups.indices
        .sortedBy { groupBounds[it].top }
        .map { idx -> groups[idx].sortedBy { orderMap[it.id] ?: Int.MAX_VALUE } }
}

/**
 * Splits a single line of handwritten strokes into left-to-right word clusters using adaptive
 * horizontal gap thresholds, so search highlighting can pinpoint individual handwritten words.
 */
internal fun handwritingWordClusters(lineStrokes: List<InkItem>): List<List<InkItem>> {
    if (lineStrokes.size <= 1) return if (lineStrokes.isEmpty()) emptyList() else listOf(lineStrokes)
    val sorted = lineStrokes.sortedBy { it.bounds.left }
    val heights = sorted.map { it.bounds.height() }.filter { it >= 8f }.sorted()
    val medianH = if (heights.isNotEmpty()) heights[heights.size / 2] else 28f
    val wordGap = (medianH * 0.56f).coerceIn(14f, 64f)

    val clusters = ArrayList<MutableList<InkItem>>()
    var cur = mutableListOf(sorted.first())
    var curRight = sorted.first().bounds.right
    for (i in 1 until sorted.size) {
        val s = sorted[i]
        val gap = s.bounds.left - curRight
        if (gap > wordGap) {
            clusters.add(cur)
            cur = mutableListOf(s)
            curRight = s.bounds.right
        } else {
            cur.add(s)
            if (s.bounds.right > curRight) curRight = s.bounds.right
        }
    }
    clusters.add(cur)
    return clusters
}

/** Smartly joins newly converted handwriting onto an existing line of text with natural spacing or sub-word stitching. */
internal fun smartJoinInlineText(
    existing: String,
    addition: String,
    stitchWithoutSpace: Boolean = false,
): String {
    val left = existing.trimEnd()
    val right = addition.trimStart()
    if (left.isEmpty()) return right
    if (right.isEmpty()) return left
    val noSpaceBefore = setOf('.', ',', '!', '?', ':', ';', ')', ']', '}', '%', '°')
    val noSpaceAfter = setOf('(', '[', '{', '-', '/', '$', '#', '£', '€', '₹')
    return when {
        right.first() in noSpaceBefore -> left + right
        left.last() in noSpaceAfter -> left + right
        stitchWithoutSpace && left.last().isLetter() && right.first().isLowerCase() -> left + right
        else -> "$left $right"
    }
}

/** Measures the horizontal right edge of the last visual line inside a (potentially multi-line) [TextItem]. */
internal fun lastLineRightEdge(item: TextItem): Float {
    val r = item.raw
    if (!item.text.contains('\n')) return r.right
    val lastLine = item.text.substringAfterLast('\n')
    if (lastLine.isBlank()) return item.x
    val lineCount = item.text.count { it == '\n' } + 1
    val singleLineH = (r.height() / lineCount.coerceAtLeast(1)).coerceAtLeast(item.size * 1.05f)
    val lastLineTop = r.bottom - singleLineH
    return measureText(lastLine, item.size, item.x, lastLineTop, item.style).right
}

/**
 * Finds an existing [TextItem] on [page] whose last visual line sits immediately to the left of [union]
 * on the same horizontal baseline so newly converted words continue seamlessly in one straight line
 * (including on lines 2+ of wrapped paragraphs) instead of creating disconnected overlapping boxes.
 */
internal fun findSameLineTextTarget(
    page: Page,
    union: RectF,
    excludeIds: Set<Long>,
): TextItem? {
    val lineTol = max(union.height() * 0.85f, 26f)
    var best: TextItem? = null
    var bestGap = Float.MAX_VALUE
    for (item in page.items) {
        if (item !is TextItem || item.id in excludeIds || item.rot != 0f) continue
        val r = item.raw
        // Compare against the last line's vertical band and actual last-line right edge of the existing TextItem
        val lineCount = item.text.count { it == '\n' } + 1
        val singleLineH = (r.height() / lineCount.coerceAtLeast(1)).coerceAtLeast(item.size * 1.05f)
        val lastLineTop = r.bottom - singleLineH
        val lastLineCenterY = (lastLineTop + r.bottom) * 0.5f
        val yDiff = abs(union.centerY() - lastLineCenterY)
        val tol = max(lineTol, singleLineH * 0.85f)
        if (yDiff > tol) continue

        val lastRight = lastLineRightEdge(item)
        val maxHorizGap = max(item.size * 8.5f, page.width * 0.34f)
        val gap = union.left - lastRight
        if (union.left >= r.left - item.size * 0.6f && gap in (-item.size * 1.4f)..maxHorizGap) {
            val score = abs(gap) + yDiff * 1.5f
            if (score < bestGap) {
                bestGap = score
                best = item
            }
        }
    }
    return best
}

/**
 * Finds the nearest [TextItem] directly above [union] so a new converted line aligns neatly to the
 * same left margin, font size, and uniform line rhythm.
 */
internal fun findParagraphAboveTarget(
    page: Page,
    union: RectF,
    excludeIds: Set<Long>,
): TextItem? {
    var best: TextItem? = null
    var bestDy = Float.MAX_VALUE
    for (item in page.items) {
        if (item !is TextItem || item.id in excludeIds || item.rot != 0f) continue
        val r = item.raw
        val dy = union.top - r.bottom
        val maxGap = max(item.size * 3.4f, 110f)
        val xDiff = abs(union.left - r.left)
        if (dy in (-item.size * 0.4f)..maxGap && xDiff <= max(item.size * 6.5f, 180f)) {
            if (dy < bestDy) {
                bestDy = dy
                best = item
            }
        }
    }
    return best
}

/**
 * Computes (x, y, fontSize) for cleanly aligned linear text conversion, snapping to an existing
 * paragraph margin/size when writing line-by-line, or snapping onto ruled paper baselines so
 * converted text always sits in crisp, straight lines rather than scattered positions.
 */
internal fun singleLineLayout(
    page: Page,
    text: String,
    font: TextFont,
    x: Float,
    union: RectF,
    estimatedSize: Float,
    alignToLines: Boolean,
): Pair<Float, Float>? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    val availWidth = (page.width - x - 28f).coerceAtLeast(100f)
    var size = estimatedSize.coerceIn(20f, 56f)
    val style = TextStyleSpec(font = font)
    val measured = measureText(clean, size, x, union.top, style)
    if (measured.width() > availWidth && measured.width() > 1f) {
        size = (size * (availWidth / measured.width())).coerceIn(16f, size)
    }
    var y = union.top.coerceIn(0f, (page.height - size * 1.4f).coerceAtLeast(0f))
    if (alignToLines && (page.paper == PaperStyle.RULED || page.paper == PaperStyle.CORNELL || page.paper == PaperStyle.GRID)) {
        val spacing = (48f * page.lineScale).coerceIn(24f, 120f)
        val baselineOffset = size * 0.95f
        val snappedLine = ((union.bottom) / spacing).roundToInt().coerceAtLeast(1) * spacing
        y = (snappedLine - baselineOffset).coerceIn(0f, (page.height - size * 1.4f).coerceAtLeast(0f))
    }
    return size to y
}

// Estimate the baseline from similarly sized strokes, excluding dots and long underlines.
internal fun levelInkLine(page: Page, line: List<InkItem>): Map<Long, PageItem>? {
    if (line.isEmpty() || line.size > 240 || line.any { it !in page.items }) return null
    if (line.size == 1) {
        if (page.paper != PaperStyle.RULED && page.paper != PaperStyle.CORNELL && page.paper != PaperStyle.GRID) return null
        val single = line.first()
        val spacing = (48f * page.lineScale).coerceIn(24f, 120f)
        val baseline = single.bounds.bottom
        val snapped = kotlin.math.round(baseline / spacing) * spacing
        val dy = (snapped - baseline).coerceIn(-spacing * 0.45f, spacing * 0.45f)
        if (abs(dy) <= 1f) return null
        val trans = android.graphics.Matrix().apply { setTranslate(0f, dy) }
        val moved = single.transformed(trans, 1f, 0f)
        val mb = moved.bounds
        return if (mb.top >= 0f && mb.bottom <= page.height) mapOf(single.id to moved) else null
    }
    val sorted = line.sortedBy { it.bounds.centerX() }
    val heights = sorted.map { it.bounds.height().coerceAtLeast(1f) }.sorted()
    val medHeight = heights[heights.size / 2]
    if (medHeight < 4f) return null

    // Linear regression over stroke baselines to detect overall line slant.
    val pts = sorted.map { it.bounds.centerX() to it.bounds.bottom }
    val meanX = pts.map { it.first }.average().toFloat()
    val meanY = pts.map { it.second }.average().toFloat()
    var num = 0f
    var den = 0f
    for ((x, y) in pts) {
        val dx = x - meanX
        num += dx * (y - meanY)
        den += dx * dx
    }
    val slope = if (den > 16f) (num / den).coerceIn(-0.35f, 0.35f) else 0f
    val degrees = if (abs(slope) > 0.008f) {
        -Math.toDegrees(kotlin.math.atan(slope.toDouble())).toFloat()
    } else 0f

    val pivotX = sorted.first().bounds.left
    val targetBaseline = sorted.map { it.bounds.bottom }.sorted()[sorted.size / 2]

    val rotMatrix = android.graphics.Matrix().apply { setRotate(degrees, pivotX, targetBaseline) }
    val corrected = HashMap<Long, PageItem>(sorted.size)
    for (item in sorted) {
        val rotated = if (abs(degrees) > 0.25f) item.transformed(rotMatrix, 1f, degrees) else item
        val rb = rotated.bounds
        // Pull each stroke smoothly onto the shared horizontal baseline while preserving punctuation/dots relative height.
        val isTinyDot = rb.height() < medHeight * 0.42f && rb.width() < medHeight * 0.55f
        val dy = if (isTinyDot) 0f else (targetBaseline - rb.bottom).coerceIn(-medHeight * 0.85f, medHeight * 0.85f)
        val aligned = if (abs(dy) > 0.5f) {
            val trans = android.graphics.Matrix().apply { setTranslate(0f, dy) }
            rotated.transformed(trans, 1f, 0f)
        } else {
            rotated
        }
        val ab = aligned.bounds
        if (ab.left >= 0f && ab.top >= 0f && ab.right <= page.width && ab.bottom <= page.height) {
            corrected[item.id] = aligned
        } else {
            corrected[item.id] = rotated
        }
    }
    return corrected.takeIf { it.isNotEmpty() }
}

/** Separate equations in neighboring columns while retaining the pen order used by recognition. */
internal fun equationGroups(strokes: List<InkItem>): List<List<InkItem>> =
    handwritingLines(strokes).flatMap { line ->
        val heights = line.map { it.bounds.height() }.sorted()
        val maxGap = (heights[heights.size / 2] * 2.5f).coerceAtLeast(48f)
        val columns = mutableListOf<MutableSet<Long>>()
        var right = Float.NEGATIVE_INFINITY
        for (stroke in line.sortedBy { it.bounds.left }) {
            if (stroke.bounds.left - right > maxGap) columns.add(mutableSetOf())
            columns.last().add(stroke.id)
            right = maxOf(right, stroke.bounds.right)
        }
        columns.map { ids -> line.filter { it.id in ids } }
    }
