package com.pronotes.app.editor

import kotlin.math.ceil
import kotlin.math.min

data class PlannedImageRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/**
 * Pure, unit-testable geometry planner for:
 *  - Multi-select image insertion onto a canvas page (tidy non-overlapping grid placement)
 *  - "Add Image as Page" sizing (preserving natural aspect ratio or fitting the notebook page)
 */
object ImageLayoutPlanner {

    fun planMultiImageRects(
        imageSizes: List<Pair<Float, Float>>,
        pageWidth: Float,
        pageHeight: Float,
        widthRatio: Float = 0.55f,
        lockAspect: Boolean = true,
    ): List<PlannedImageRect> {
        if (imageSizes.isEmpty()) return emptyList()
        val safeW = pageWidth.coerceAtLeast(300f)
        val safeH = pageHeight.coerceAtLeast(300f)
        val margin = 36f
        val gap = 24f

        if (imageSizes.size == 1) {
            val (bw, bh) = imageSizes.first()
            val w = (safeW * widthRatio.coerceIn(0.2f, 0.95f)).coerceAtMost(bw.coerceAtLeast(220f))
            val h = if (lockAspect && bw > 0f) w * (bh / bw) else w * 0.75f
            val clampedH = h.coerceAtMost(safeH - margin * 2f)
            val finalW = if (lockAspect && bh > 0f && h > clampedH) clampedH * (bw / bh) else w
            val x = ((safeW - finalW) / 2f).coerceAtLeast(margin)
            val y = ((safeH - clampedH) / 3f).coerceAtLeast(margin)
            return listOf(PlannedImageRect(x, y, finalW, clampedH))
        }

        val cols = when {
            imageSizes.size <= 4 -> 2
            else -> 3
        }
        val rows = ceil(imageSizes.size.toDouble() / cols.toDouble()).toInt().coerceAtLeast(1)
        val usableW = (safeW - margin * 2f - gap * (cols - 1)).coerceAtLeast(120f)
        val usableH = (safeH - margin * 2f - gap * (rows - 1)).coerceAtLeast(120f)
        val cellW = usableW / cols
        val cellH = (usableH / rows).coerceAtMost(cellW * 1.35f)

        return imageSizes.mapIndexed { index, (bw, bh) ->
            val col = index % cols
            val row = index / cols
            val safeBw = bw.coerceAtLeast(1f)
            val safeBh = bh.coerceAtLeast(1f)
            val (w, h) = if (lockAspect) {
                val scale = min(cellW / safeBw, cellH / safeBh)
                (safeBw * scale) to (safeBh * scale)
            } else {
                cellW to cellH
            }
            val cellLeft = margin + col * (cellW + gap)
            val cellTop = margin + row * (cellH + gap)
            val x = (cellLeft + (cellW - w) / 2f).coerceIn(16f, (safeW - w - 16f).coerceAtLeast(16f))
            val y = (cellTop + (cellH - h) / 2f).coerceIn(16f, (safeH - h - 16f).coerceAtLeast(16f))
            PlannedImageRect(x, y, w, h)
        }
    }

    /**
     * Computes clean page dimensions for "Image as Page".
     * When [matchImageAspect] is true, scales the page so the photo fills it edge-to-edge
     * without stretching or cropping, normalized cleanly around [basePageWidth].
     */
    fun computeImagePageSize(
        imgWidth: Float,
        imgHeight: Float,
        basePageWidth: Float,
        basePageHeight: Float,
        matchImageAspect: Boolean,
    ): Pair<Float, Float> {
        val safeBaseW = basePageWidth.coerceAtLeast(600f)
        val safeBaseH = basePageHeight.coerceAtLeast(600f)
        if (!matchImageAspect || imgWidth <= 1f || imgHeight <= 1f) {
            return safeBaseW to safeBaseH
        }
        val aspect = (imgHeight / imgWidth).coerceIn(0.35f, 3.0f)
        return if (imgWidth >= imgHeight) {
            // Landscape photo: use the taller base dimension as width so horizontal slides/photos feel spacious
            val targetW = maxOf(safeBaseW, safeBaseH * 0.92f)
            targetW to (targetW * aspect).coerceIn(480f, 3200f)
        } else {
            val targetW = safeBaseW
            targetW to (targetW * aspect).coerceIn(480f, 3600f)
        }
    }
}
