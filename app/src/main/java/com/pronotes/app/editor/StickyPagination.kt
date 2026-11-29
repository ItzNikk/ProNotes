package com.pronotes.app.editor

import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.graphics.Typeface

/**
 * Shared sticky note geometry, hit-zone bounds, and multi-page pagination helpers.
 * Keeps canvas drawing, finger gestures, stylus taps, checklist toggles, and inline editing
 * pixel-aligned so buttons and page controls always hit exactly where drawn.
 */
object StickyHitZones {
    const val HEADER_HIT_HEIGHT = 44f
    const val FOOTER_HEIGHT = 30f
    const val RESIZE_ZONE = 46f

    fun headerButtonsWidth(stickyWidth: Float): Float = if (stickyWidth >= 220f) 166f else 106f

    fun foldHitRect(r: RectF): RectF =
        RectF(r.right - 56f, r.top, r.right, r.top + HEADER_HIT_HEIGHT)

    fun editHitRect(r: RectF): RectF =
        RectF(r.right - 106f, r.top, r.right - 56f, r.top + HEADER_HIT_HEIGHT)

    fun pinHitRect(r: RectF): RectF? = if (r.width() >= 220f) {
        RectF(r.right - 168f, r.top, r.right - 106f, r.top + HEADER_HIT_HEIGHT)
    } else null

    fun prevPageHitRect(r: RectF, pageCount: Int): RectF? = if (pageCount > 1 && r.width() >= 180f) {
        RectF(r.left + 6f, r.bottom - FOOTER_HEIGHT - 8f, r.left + 44f, r.bottom)
    } else null

    fun nextPageHitRect(r: RectF, pageCount: Int): RectF? = if (pageCount > 1 && r.width() >= 180f) {
        RectF(r.left + 84f, r.bottom - FOOTER_HEIGHT - 8f, r.left + 124f, r.bottom)
    } else null

    fun addPageHitRect(r: RectF): RectF? = if (r.width() >= 240f && r.height() >= 140f) {
        RectF(r.right - 104f, r.bottom - FOOTER_HEIGHT - 8f, r.right - 34f, r.bottom)
    } else null

    fun resizeHitRect(r: RectF): RectF =
        RectF(r.right - RESIZE_ZONE, r.bottom - RESIZE_ZONE, r.right + 10f, r.bottom + 10f)
}

object StickyPagination {

    fun resolveTypeface(font: String): Typeface = when (font.uppercase()) {
        "SERIF" -> Typeface.SERIF
        "MONO" -> Typeface.MONOSPACE
        "HAND" -> Typeface.create("cursive", Typeface.NORMAL)
        else -> Typeface.SANS_SERIF
    }

    /**
     * Splits [fullText] across separate sticky pages whenever text overflows the usable body
     * height of a sticky note of size ([stickyW], [stickyH]), respecting word/newline boundaries.
     */
    fun paginateText(
        fullText: String,
        stickyW: Float,
        stickyH: Float,
        fontSize: Float,
        font: String,
    ): List<String> {
        if (fullText.isEmpty()) return listOf("")
        val barH = minOf(stickyH, 36f)
        val footerH = 30f
        val availW = (stickyW - 26f).toInt().coerceAtLeast(80)
        val availH = (stickyH - barH - footerH - 14f).coerceAtLeast(56f)
        val scaledFont = fontSize.coerceIn(12f, 48f) * (stickyW / 440f).coerceIn(0.65f, 1.45f)

        val paint = TextPaint().apply {
            typeface = resolveTypeface(font)
            textSize = scaledFont
        }

        val layout = StaticLayout.Builder
            .obtain(fullText, 0, fullText.length, paint, availW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1f, 1.08f)
            .build()

        if (layout.lineCount == 0 || layout.height <= availH) {
            return listOf(fullText)
        }

        val pages = ArrayList<String>()
        var lineIdx = 0
        var pageStartChar = 0
        var pageTopY = layout.getLineTop(0)

        while (lineIdx < layout.lineCount) {
            val lineBottom = layout.getLineBottom(lineIdx)
            val usedH = lineBottom - pageTopY
            if (usedH > availH && layout.getLineStart(lineIdx) > pageStartChar) {
                val cutChar = layout.getLineStart(lineIdx)
                val slice = fullText.substring(pageStartChar, cutChar).trimEnd('\n')
                pages += slice
                pageStartChar = cutChar
                while (pageStartChar < fullText.length && fullText[pageStartChar] == '\n') {
                    pageStartChar++
                }
                if (pageStartChar >= fullText.length) break
                pageTopY = layout.getLineTop(lineIdx)
            } else {
                lineIdx++
            }
        }
        if (pageStartChar < fullText.length) {
            pages += fullText.substring(pageStartChar)
        }
        return if (pages.isEmpty()) listOf(fullText) else pages
    }

    /**
     * Merges [pages] and auto-splits any single page that overflows the sticky bounds while
     * preserving existing intentional page breaks.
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
            val split = paginateText(raw, stickyW, stickyH, fontSize, font)
            out += split
        }
        return out.ifEmpty { listOf("") }
    }
}
