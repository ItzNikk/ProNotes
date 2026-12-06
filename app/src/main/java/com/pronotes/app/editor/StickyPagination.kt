package com.pronotes.app.editor

import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/**
 * Shared sticky note geometry, hit-zone bounds, and smart multi-page pagination helpers.
 * Keeps canvas drawing, finger gestures, stylus taps, checklist toggles, and inline editing
 * pixel-aligned so buttons and page controls always hit exactly where drawn.
 */
object StickyHitZones {
    const val HEADER_HIT_HEIGHT = 44f
    const val FOOTER_HEIGHT = 34f
    const val RESIZE_ZONE = 46f

    fun headerButtonsWidth(stickyWidth: Float): Float = if (stickyWidth >= 195f) 118f else 82f

    /** Generous zoom-aware hit area around the compact 48x48 collapsed Notein pin so it stays effortless to tap at any zoom. */
    fun collapsedHitRect(r: RectF, zoomScale: Float = 1f): RectF {
        val pad = (14f / zoomScale.coerceIn(0.35f, 3f)).coerceIn(8f, 28f)
        return RectF(r.left - pad, r.top - pad, r.right + pad, r.bottom + pad)
    }

    fun foldHitRect(r: RectF): RectF =
        RectF(r.right - 40f, r.top, r.right, r.top + HEADER_HIT_HEIGHT)

    fun editHitRect(r: RectF): RectF =
        RectF(r.right - 78f, r.top, r.right - 40f, r.top + HEADER_HIT_HEIGHT)

    fun pinHitRect(r: RectF): RectF? = if (r.width() >= 195f) {
        RectF(r.right - 116f, r.top, r.right - 78f, r.top + HEADER_HIT_HEIGHT)
    } else null

    fun prevPageHitRect(r: RectF): RectF? = if (r.width() >= 165f && r.height() >= 110f) {
        RectF(r.left + 4f, r.bottom - FOOTER_HEIGHT, r.left + 38f, r.bottom)
    } else null

    fun nextPageHitRect(r: RectF): RectF? = if (r.width() >= 165f && r.height() >= 110f) {
        RectF(r.left + 84f, r.bottom - FOOTER_HEIGHT, r.left + 118f, r.bottom)
    } else null

    fun addPageHitRect(r: RectF): RectF? = if (r.width() >= 210f && r.height() >= 110f) {
        RectF(r.left + 120f, r.bottom - FOOTER_HEIGHT, r.left + 156f, r.bottom)
    } else null

    fun prevNoteHitRect(r: RectF): RectF? = if (r.width() >= 298f && r.height() >= 110f) {
        RectF(r.right - 138f, r.bottom - FOOTER_HEIGHT, r.right - 108f, r.bottom)
    } else null

    fun nextNoteHitRect(r: RectF): RectF? = if (r.width() >= 298f && r.height() >= 110f) {
        RectF(r.right - 76f, r.bottom - FOOTER_HEIGHT, r.right - 46f, r.bottom)
    } else null

    fun resizeHitRect(r: RectF): RectF =
        RectF(r.right - RESIZE_ZONE, r.bottom - RESIZE_ZONE, r.right + 10f, r.bottom + 10f)
}

data class PaginatedCursorResult(
    val pages: List<String>,
    val pageIndex: Int,
    val cursorInPage: Int,
)

object StickyPagination {

    private val headingPattern = Regex("^\\s*(#{1,4}\\s+\\S.*|[A-Z][\\w\\s]{1,34}:)\\s*$")
    private val listItemPattern = Regex("^\\s*(-\\s*\\[[ xX]?]\\s+|[-*•]\\s+|\\d+[.)]\\s+).*")

    fun resolveTypeface(font: String): Typeface = when (font.uppercase()) {
        "SERIF" -> Typeface.SERIF
        "MONO" -> Typeface.MONOSPACE
        "HAND" -> Typeface.create("cursive", Typeface.NORMAL)
        else -> Typeface.SANS_SERIF
    }

    private val optimalFontCache = android.util.LruCache<String, Float>(256)

    /**
     * Computes the optimal, Notein-inspired font size automatically for [text] inside a sticky note
     * of size ([stickyW], [stickyH]), keeping on-page text comfortably readable without microscopic shrinking.
     */
    fun optimalFontSize(
        text: String,
        stickyW: Float,
        stickyH: Float,
        font: String,
    ): Float {
        val idealBase = ((minOf(stickyW, stickyH) * 0.056f)).coerceIn(20f, 26f)
        if (text.isBlank()) return idealBase
        val key = "${text.hashCode()}:${text.length}:${stickyW.toInt()}:${stickyH.toInt()}:$font"
        optimalFontCache.get(key)?.let { return it }
        return adaptiveFontSize(text, stickyW, stickyH, idealBase, font).also {
            optimalFontCache.put(key, it)
        }
    }

    /**
     * Computes an adaptive font size for [text] inside a sticky note of size ([stickyW], [stickyH]).
     * Never crushes text below a comfortable 16f floor — longer notes cleanly show an overflow cue
     * and scroll smoothly in the floating pop-up card.
     */
    fun adaptiveFontSize(
        text: String,
        stickyW: Float,
        stickyH: Float,
        baseFontSize: Float,
        font: String,
    ): Float {
        val clampedBase = baseFontSize.coerceIn(16f, 34f)
        if (text.isBlank()) return clampedBase
        val barH = minOf(stickyH, 38f)
        val availW = (stickyW - 26f).toInt().coerceAtLeast(64)
        val availH = (stickyH - barH - 16f).coerceAtLeast(48f)
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(font)
            textSize = clampedBase
        }
        val initialLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, availW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1f, 1.12f)
            .build()
        if (initialLayout.height <= availH) {
            return clampedBase
        }
        val minAdaptive = 16f
        var lo = minAdaptive
        var hi = clampedBase
        var best = minAdaptive
        repeat(6) {
            val mid = (lo + hi) * 0.5f
            paint.textSize = mid
            val lay = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, availW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1f, 1.12f)
                .build()
            if (lay.height <= availH) {
                best = mid
                lo = mid
            } else {
                hi = mid
            }
        }
        return best.coerceIn(16f, 34f)
    }

    /**
     * Re-adapts and re-paginates a sticky note's pages when the sticky note is resized to ([newW], [newH])
     * with [newFontSize], so text split across pages automatically merges when expanded or splits when shrunk.
     */
    fun reflowPagesForResize(
        item: StickyItem,
        newW: Float,
        newH: Float,
        newFontSize: Float,
    ): Pair<List<String>, Int> {
        val currentPages = item.resolvedPages()
        if (currentPages.isEmpty()) return listOf("") to 0
        val nonBlank = currentPages.filter { it.isNotBlank() }
        if (nonBlank.isEmpty()) return currentPages to item.activePageIndex()
        val combined = nonBlank.joinToString("\n\n")
        val adaptedFont = adaptiveFontSize(combined, newW, newH, newFontSize, item.font)
        val reflowed = paginateText(combined, newW, newH, adaptedFont, item.font)
        val ratio = if (currentPages.size <= 1) 0f else item.activePageIndex().toFloat() / currentPages.lastIndex.toFloat()
        val nextIdx = (ratio * reflowed.lastIndex).toInt().coerceIn(0, reflowed.lastIndex.coerceAtLeast(0))
        return reflowed to nextIdx
    }

    private fun buildLayout(
        text: String,
        stickyW: Float,
        stickyH: Float,
        fontSize: Float,
        font: String,
    ): Pair<StaticLayout, Float> {
        val barH = minOf(stickyH, 36f)
        val footerH = 30f
        val availW = (stickyW - 26f).toInt().coerceAtLeast(80)
        val availH = (stickyH - barH - footerH - 14f).coerceAtLeast(56f)
        val scaledFont = fontSize.coerceIn(10f, 72f)

        val paint = TextPaint().apply {
            typeface = resolveTypeface(font)
            textSize = scaledFont
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, availW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1f, 1.08f)
            .build()
        return layout to availH
    }

    private fun lineText(fullText: String, layout: StaticLayout, line: Int): String {
        val s = layout.getLineStart(line).coerceIn(0, fullText.length)
        val e = layout.getLineEnd(line).coerceIn(s, fullText.length)
        return fullText.substring(s, e)
    }

    /**
     * Scores a candidate break occurring right before [candidateLine] so long text splits at the
     * most readable semantic boundary rather than cutting mid-sentence or leaving orphaned headings.
     */
    private fun breakScore(
        fullText: String,
        layout: StaticLayout,
        candidateLine: Int,
        overflowLine: Int,
    ): Int {
        val distFromOverflow = overflowLine - candidateLine
        if (candidateLine <= 0 || candidateLine >= layout.lineCount) return Int.MIN_VALUE
        val prevLine = lineText(fullText, layout, candidateLine - 1)
        val currLine = lineText(fullText, layout, candidateLine)
        val prevTrim = prevLine.trimEnd()
        val currTrim = currLine.trim()

        var score = -distFromOverflow * 12 // gentle preference for fuller pages
        // Strongest: blank-line paragraph break
        if (prevTrim.isEmpty()) score += 120
        // Very strong: starting a new heading on the next page (prevents orphaned headings!)
        if (headingPattern.matches(currTrim)) score += 95
        // Penalize heavily if previous line is a heading (never orphan a heading at bottom of page)
        if (headingPattern.matches(prevTrim)) score -= 110
        // Strong: starting a checklist or bullet item
        if (listItemPattern.matches(currLine)) score += 62
        // Good: natural line break / sentence end
        if (prevLine.endsWith("\n")) score += 45
        if (prevTrim.endsWith(".") || prevTrim.endsWith("!") || prevTrim.endsWith("?")) score += 52
        else if (prevTrim.endsWith(";") || prevTrim.endsWith(":") || prevTrim.endsWith(",")) score += 20
        return score
    }

    /**
     * Splits [fullText] across separate sticky pages whenever text overflows the usable body
     * height of a sticky note of size ([stickyW], [stickyH]).
     *
     * Smart boundary rules:
     * 1. Prefers paragraph breaks (`\n\n`), headings, checklists/bullets, and sentence endings within
     *    the last 3 lines before overflow.
     * 2. Never cuts mid-word (always aligns to [StaticLayout] line boundaries or whitespace).
     * 3. Avoids orphaned headings at the bottom of a page and tiny trailing 1-line orphan pages.
     */
    fun paginateText(
        fullText: String,
        stickyW: Float,
        stickyH: Float,
        fontSize: Float,
        font: String,
    ): List<String> {
        if (fullText.isEmpty()) return listOf("")
        val (layout, availH) = buildLayout(fullText, stickyW, stickyH, fontSize, font)

        if (layout.lineCount == 0 || layout.height <= availH) {
            return listOf(fullText)
        }

        val cutOffsets = computeSmartCutOffsets(fullText, layout, availH)
        if (cutOffsets.isEmpty()) return listOf(fullText)

        val pages = ArrayList<String>(cutOffsets.size + 1)
        var start = 0
        for (cut in cutOffsets) {
            val safeCut = cut.coerceIn(start, fullText.length)
            val slice = fullText.substring(start, safeCut).trimEnd('\n')
            pages += slice
            start = safeCut
            while (start < fullText.length && fullText[start] == '\n') {
                start++
            }
        }
        if (start < fullText.length) {
            pages += fullText.substring(start).trimStart('\n')
        }
        return if (pages.isEmpty()) listOf(fullText) else pages
    }

    private fun computeSmartCutOffsets(
        fullText: String,
        layout: StaticLayout,
        availH: Float,
    ): List<Int> {
        val cuts = ArrayList<Int>()
        var pageStartLine = 0
        var lineIdx = 0

        while (lineIdx < layout.lineCount) {
            val pageTopY = layout.getLineTop(pageStartLine)
            val usedH = layout.getLineBottom(lineIdx) - pageTopY
            if (usedH > availH && lineIdx > pageStartLine) {
                val minCandidate = (lineIdx - 3).coerceAtLeast(pageStartLine + 1)
                var bestLine = lineIdx
                var bestScore = Int.MIN_VALUE

                for (cand in minCandidate..lineIdx) {
                    val s = breakScore(fullText, layout, cand, lineIdx)
                    if (s > bestScore) {
                        bestScore = s
                        bestLine = cand
                    }
                }

                // If the remainder after bestLine is only 1 tiny line and we have >= 4 lines on this page,
                // pull back 1 line so the last page feels balanced instead of a 1-word orphan.
                val remainingLines = layout.lineCount - bestLine
                if (remainingLines == 1 && (bestLine - pageStartLine) >= 4) {
                    val pullLine = bestLine - 1
                    val pullPrev = lineText(fullText, layout, pullLine - 1).trim()
                    if (!headingPattern.matches(pullPrev)) {
                        bestLine = pullLine
                    }
                }

                var cutChar = layout.getLineStart(bestLine)
                // If the cut falls inside a sentence on the same wrapped paragraph, check if a sentence
                // boundary exists right inside the previous line's second half for cleaner flow.
                if (bestLine == lineIdx && bestLine > pageStartLine + 1) {
                    val prevStart = layout.getLineStart(bestLine - 1)
                    val prevEnd = layout.getLineEnd(bestLine - 1)
                    val prevSlice = fullText.substring(prevStart, prevEnd)
                    val lastSentenceIdx = maxOf(
                        prevSlice.lastIndexOf(". "),
                        prevSlice.lastIndexOf("! "),
                        prevSlice.lastIndexOf("? "),
                    )
                    if (lastSentenceIdx >= prevSlice.length / 2) {
                        val sentenceCut = prevStart + lastSentenceIdx + 2
                        if (sentenceCut > layout.getLineStart(pageStartLine) && sentenceCut < fullText.length) {
                            cutChar = sentenceCut
                        }
                    }
                }

                cuts += cutChar
                pageStartLine = bestLine
                lineIdx = bestLine
            } else {
                lineIdx++
            }
        }
        return cuts
    }

    /**
     * Paginates [fullText] while tracking [cursorOffset] so live auto-splitting during typing or
     * pasting moves the cursor seamlessly onto the newly created page without losing focus.
     */
    fun paginateWithCursor(
        fullText: String,
        cursorOffset: Int,
        stickyW: Float,
        stickyH: Float,
        fontSize: Float,
        font: String,
    ): PaginatedCursorResult {
        if (fullText.isEmpty()) return PaginatedCursorResult(listOf(""), 0, 0)
        val (layout, availH) = buildLayout(fullText, stickyW, stickyH, fontSize, font)
        if (layout.lineCount == 0 || layout.height <= availH) {
            return PaginatedCursorResult(
                pages = listOf(fullText),
                pageIndex = 0,
                cursorInPage = cursorOffset.coerceIn(0, fullText.length),
            )
        }

        val cuts = computeSmartCutOffsets(fullText, layout, availH)
        if (cuts.isEmpty()) {
            return PaginatedCursorResult(listOf(fullText), 0, cursorOffset.coerceIn(0, fullText.length))
        }

        val clampedCursor = cursorOffset.coerceIn(0, fullText.length)
        val pages = ArrayList<String>(cuts.size + 1)
        var targetPage = 0
        var targetCursor = 0
        var cursorAssigned = false
        var start = 0

        for (cut in cuts) {
            val safeCut = cut.coerceIn(start, fullText.length)
            val slice = fullText.substring(start, safeCut).trimEnd('\n')
            val pageIdx = pages.size
            pages += slice
            if (!cursorAssigned && clampedCursor <= safeCut) {
                targetPage = pageIdx
                targetCursor = (clampedCursor - start).coerceIn(0, slice.length)
                cursorAssigned = true
            }
            start = safeCut
            while (start < fullText.length && fullText[start] == '\n') {
                start++
            }
        }
        if (start < fullText.length || pages.isEmpty()) {
            val tail = if (start < fullText.length) fullText.substring(start).trimStart('\n') else ""
            val pageIdx = pages.size
            pages += tail
            if (!cursorAssigned) {
                targetPage = pageIdx
                targetCursor = (clampedCursor - start).coerceIn(0, tail.length)
                cursorAssigned = true
            }
        }
        if (!cursorAssigned) {
            targetPage = pages.lastIndex
            targetCursor = pages.last().length
        }
        return PaginatedCursorResult(pages, targetPage, targetCursor)
    }

    /**
     * Auto-splits any single page that overflows the sticky bounds while preserving intentional page breaks.
     */
    fun autoPaginatePages(
        pages: List<String>,
        stickyW: Float,
        stickyH: Float,
        fontSize: Float,
        font: String,
    ): List<String> {
        val out = ArrayList<String>()
        for (raw in pages.ifEmpty { listOf("") }) {
            out += paginateText(raw, stickyW, stickyH, fontSize, font)
        }
        return out.ifEmpty { listOf("") }
    }
}
