package com.pronotes.app.editor

import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.Swatch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Ready-made Diagram & Chart presets. */
data class DiagramPreset(
    val kind: DiagramKind,
    val title: String,
    val labels: List<String>,
    val values: List<Float>,
    val color: Int,
)

val BUILT_IN_DIAGRAM_PRESETS = listOf(
    DiagramPreset(
        kind = DiagramKind.BAR,
        title = "Quarterly Progress",
        labels = listOf("Q1", "Q2", "Q3", "Q4"),
        values = listOf(38f, 64f, 52f, 88f),
        color = 0xFF2563EB.toInt(),
    ),
    DiagramPreset(
        kind = DiagramKind.LINE,
        title = "Study Hours Trend",
        labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri"),
        values = listOf(2.5f, 3.8f, 3.2f, 5.0f, 4.6f),
        color = 0xFF7C3AED.toInt(),
    ),
    DiagramPreset(
        kind = DiagramKind.PIE,
        title = "Time Breakdown",
        labels = listOf("Study", "Projects", "Reading", "Review"),
        values = listOf(40f, 28f, 18f, 14f),
        color = 0xFF0D9488.toInt(),
    ),
    DiagramPreset(
        kind = DiagramKind.FLOWCHART,
        title = "Workflow Steps",
        labels = listOf("Start", "Research", "Review?", "Publish"),
        values = listOf(1f, 1f, 1f, 1f),
        color = 0xFF2563EB.toInt(),
    ),
    DiagramPreset(
        kind = DiagramKind.VENN,
        title = "Concept Overlap",
        labels = listOf("Theory", "Practice", "Design"),
        values = listOf(1f, 1f, 1f),
        color = 0xFFEC4899.toInt(),
    ),
    DiagramPreset(
        kind = DiagramKind.TIMELINE,
        title = "Project Roadmap",
        labels = listOf("Kickoff", "Draft", "Review", "Launch"),
        values = listOf(1f, 1f, 1f, 1f),
        color = 0xFFEA580C.toInt(),
    ),
)

val DIAGRAM_ACCENT_PALETTE = listOf(
    0xFF2563EB.toInt(),
    0xFF7C3AED.toInt(),
    0xFF0D9488.toInt(),
    0xFFEA580C.toInt(),
    0xFFDB2777.toInt(),
    0xFF15803D.toInt(),
    0xFF0284C7.toInt(),
    0xFF334155.toInt(),
)

private val SERIES_PALETTE = intArrayOf(
    0xFF4285F4.toInt(),
    0xFF8B5CF6.toInt(),
    0xFFEC4899.toInt(),
    0xFF10B981.toInt(),
    0xFFF59E0B.toInt(),
    0xFF06B6D4.toInt(),
    0xFFEF4444.toInt(),
    0xFF6366F1.toInt(),
)

/** Crisp Android Canvas vector renderer for Charts & Diagrams on note/PDF pages and live preview. */
internal object DiagramRenderer {
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fillGradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
    }
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT
    }

    fun seriesColor(idx: Int, baseAccent: Int): Int =
        if (idx == 0) baseAccent else SERIES_PALETTE[idx % SERIES_PALETTE.size]

    fun drawDiagram(
        canvas: Canvas,
        item: DiagramItem,
        isDark: Boolean,
        highlightIdx: Int = -1,
        showResizeGrip: Boolean = true,
    ) {
        val r = item.raw
        val accent = item.color
        val cardBg = if (isDark) 0xE8141923.toInt() else 0xF6FFFFFF.toInt()
        val borderCol = (accent and 0x00FFFFFF) or (if (isDark) 0x99 shl 24 else 0x88 shl 24)
        val textCol = if (isDark) 0xFFF1F5F9.toInt() else 0xFF0F172A.toInt()
        val mutedCol = if (isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
        val gridCol = if (isDark) 0x28CBD5E1 else 0x200F172A

        canvas.save()
        if (item.rot != 0f) canvas.rotate(item.rot, r.centerX(), r.centerY())

        val radius = 18f
        bgPaint.color = cardBg
        canvas.drawRoundRect(r, radius, radius, bgPaint)

        val pad = (minOf(r.width(), r.height()) * 0.055f).coerceIn(14f, 24f)
        var contentTop = r.top + pad
        if (item.title.isNotBlank()) {
            titlePaint.color = textCol
            titlePaint.textSize = (r.height() * 0.072f).coerceIn(15f, 28f)
            titlePaint.textAlign = Paint.Align.LEFT
            canvas.drawText(item.title, r.left + pad, contentTop + titlePaint.textSize * 0.85f, titlePaint)
            contentTop += titlePaint.textSize + 14f
        }

        val plot = RectF(r.left + pad, contentTop, r.right - pad, r.bottom - pad)
        if (plot.width() > 54f && plot.height() > 46f) {
            when (item.kind) {
                DiagramKind.BAR -> drawBarChart(canvas, plot, item, textCol, mutedCol, gridCol, highlightIdx)
                DiagramKind.LINE -> drawLineChart(canvas, plot, item, textCol, mutedCol, gridCol, highlightIdx)
                DiagramKind.PIE -> drawPieChart(canvas, plot, item, textCol, highlightIdx)
                DiagramKind.FLOWCHART -> drawFlowchart(canvas, plot, item, textCol, isDark, highlightIdx)
                DiagramKind.VENN -> drawVenn(canvas, plot, item, textCol, highlightIdx)
                DiagramKind.TIMELINE -> drawTimeline(canvas, plot, item, textCol, mutedCol, isDark, highlightIdx)
            }
        }

        strokePaint.color = borderCol
        strokePaint.strokeWidth = 2.2f
        canvas.drawRoundRect(r, radius, radius, strokePaint)

        // Subtle bottom-right drag resize grip on unlocked page cards
        if (showResizeGrip && !item.locked && r.width() > 140f && r.height() > 120f) {
            strokePaint.color = (accent and 0x00FFFFFF) or (0x88 shl 24)
            strokePaint.strokeWidth = 2.2f
            canvas.drawLine(r.right - 16f, r.bottom - 6f, r.right - 6f, r.bottom - 16f, strokePaint)
            canvas.drawLine(r.right - 10f, r.bottom - 6f, r.right - 6f, r.bottom - 10f, strokePaint)
        }
        canvas.restore()
    }

    /** Maps a tap at (px, py) in the item's coordinate frame back to an entry index if hit. */
    fun hitTestEntry(item: DiagramItem, px: Float, py: Float): Int? {
        val r = item.raw
        if (!r.contains(px, py)) return null
        val count = max(item.labels.size, item.values.size).coerceAtLeast(1)
        val pad = (minOf(r.width(), r.height()) * 0.055f).coerceIn(14f, 24f)
        val titleOffset = if (item.title.isNotBlank()) ((r.height() * 0.072f).coerceIn(15f, 28f) + 14f) else 0f
        val plot = RectF(r.left + pad, r.top + pad + titleOffset, r.right - pad, r.bottom - pad)
        if (!plot.contains(px, py)) return null

        return when (item.kind) {
            DiagramKind.BAR -> {
                val gap = (plot.width() * 0.06f).coerceIn(8f, 24f)
                val barW = ((plot.width() - gap * (count + 1)) / count).coerceAtLeast(14f)
                for (i in 0 until count) {
                    val bx = plot.left + gap + i * (barW + gap)
                    if (px in (bx - gap * 0.45f)..(bx + barW + gap * 0.45f)) return i
                }
                null
            }
            DiagramKind.LINE, DiagramKind.TIMELINE, DiagramKind.FLOWCHART -> {
                val slot = (plot.width() / count.coerceAtLeast(1)).coerceAtLeast(1f)
                ((px - plot.left) / slot).toInt().coerceIn(0, count - 1)
            }
            DiagramKind.PIE -> {
                val dia = minOf(plot.height(), plot.width() * 0.56f).coerceAtLeast(60f)
                val cx = plot.left + dia * 0.54f
                val cy = plot.centerY()
                val rad = dia * 0.44f
                val dx = px - cx
                val dy = py - cy
                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                if (dist <= rad * 1.12f) {
                    val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0.1f) }
                    val total = vals.sum().coerceAtLeast(1f)
                    var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    // Angle starts at top (-90 deg)
                    angleDeg = (angleDeg + 90f + 360f) % 360f
                    var acc = 0f
                    for (i in 0 until count) {
                        val sweep = (vals[i] / total) * 360f
                        if (angleDeg <= acc + sweep || i == count - 1) return i
                        acc += sweep
                    }
                    0
                } else {
                    // Legend row tap
                    val rowH = (plot.height() / count.coerceAtLeast(1)).coerceIn(22f, 38f)
                    val legTop = cy - (rowH * count) / 2f
                    (((py - legTop) / rowH).toInt()).coerceIn(0, count - 1)
                }
            }
            DiagramKind.VENN -> {
                val n = item.labels.size.coerceIn(2, 3)
                val rad = (minOf(plot.width(), plot.height()) * 0.34f).coerceAtLeast(36f)
                val cx = plot.centerX()
                val cy = plot.centerY() + if (n == 3) 10f else 0f
                val centers = if (n == 2) {
                    listOf((cx - rad * 0.56f) to cy, (cx + rad * 0.56f) to cy)
                } else {
                    listOf((cx - rad * 0.52f) to (cy + rad * 0.32f), (cx + rad * 0.52f) to (cy + rad * 0.32f), cx to (cy - rad * 0.46f))
                }
                centers.indices.minByOrNull { i ->
                    hypot((px - centers[i].first).toDouble(), (py - centers[i].second).toDouble())
                }
            }
        }
    }

    private fun drawBarChart(
        canvas: Canvas,
        plot: RectF,
        item: DiagramItem,
        textCol: Int,
        mutedCol: Int,
        gridCol: Int,
        highlightIdx: Int,
    ) {
        val count = max(item.labels.size, item.values.size).coerceAtLeast(1)
        val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0f) }
        val maxVal = (vals.maxOrNull() ?: 10f).coerceAtLeast(1f)
        val labelH = 26f
        val topPad = 24f
        val chartBottom = plot.bottom - labelH
        val chartTop = plot.top + topPad
        val chartH = (chartBottom - chartTop).coerceAtLeast(20f)

        strokePaint.color = gridCol
        strokePaint.strokeWidth = 1.4f
        for (i in 0..3) {
            val y = chartBottom - chartH * (i / 3f)
            canvas.drawLine(plot.left, y, plot.right, y, strokePaint)
        }

        val gap = (plot.width() * 0.06f).coerceIn(8f, 24f)
        val barW = ((plot.width() - gap * (count + 1)) / count).coerceAtLeast(14f)
        labelPaint.textSize = (barW * 0.28f).coerceIn(12f, 19f)
        labelPaint.textAlign = Paint.Align.CENTER

        for (i in 0 until count) {
            val v = vals[i]
            val frac = (v / maxVal).coerceIn(0.04f, 1f)
            val bh = chartH * frac
            val bx = plot.left + gap + i * (barW + gap)
            val by = chartBottom - bh
            val col = seriesColor(i, item.color)
            val rect = RectF(bx, by, bx + barW, chartBottom)

            bgPaint.color = if (highlightIdx >= 0 && highlightIdx != i) (col and 0x00FFFFFF) or (0x88 shl 24) else col
            canvas.drawRoundRect(rect, 10f, 10f, bgPaint)

            if (i == highlightIdx) {
                strokePaint.color = textCol
                strokePaint.strokeWidth = 2.6f
                canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
            }

            labelPaint.color = if (i == highlightIdx) col else textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            val vTxt = if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
            canvas.drawText(vTxt, bx + barW / 2f, by - 6f, labelPaint)

            labelPaint.color = if (i == highlightIdx) textCol else mutedCol
            labelPaint.typeface = if (i == highlightIdx) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            val lbl = item.labels.getOrElse(i) { "S${i + 1}" }.take(10)
            canvas.drawText(lbl, bx + barW / 2f, plot.bottom - 3f, labelPaint)
        }
    }

    private fun drawLineChart(
        canvas: Canvas,
        plot: RectF,
        item: DiagramItem,
        textCol: Int,
        mutedCol: Int,
        gridCol: Int,
        highlightIdx: Int,
    ) {
        val count = max(item.labels.size, item.values.size).coerceAtLeast(2)
        val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0f) }
        val maxVal = (vals.maxOrNull() ?: 10f).coerceAtLeast(1f)
        val labelH = 26f
        val topPad = 24f
        val chartBottom = plot.bottom - labelH
        val chartTop = plot.top + topPad
        val chartH = (chartBottom - chartTop).coerceAtLeast(20f)

        strokePaint.color = gridCol
        strokePaint.strokeWidth = 1.4f
        for (i in 0..3) {
            val y = chartBottom - chartH * (i / 3f)
            canvas.drawLine(plot.left, y, plot.right, y, strokePaint)
        }

        val padX = 24f
        val spanW = (plot.width() - padX * 2f).coerceAtLeast(20f)
        val pts = List(count) { i ->
            val px = plot.left + padX + spanW * (i.toFloat() / (count - 1).coerceAtLeast(1))
            val py = chartBottom - chartH * (vals[i] / maxVal).coerceIn(0f, 1f)
            px to py
        }

        // Smooth cubic Bezier spline
        val linePath = Path().apply {
            moveTo(pts[0].first, pts[0].second)
            for (i in 1 until pts.size) {
                val (x0, y0) = pts[i - 1]
                val (x1, y1) = pts[i]
                val cx = (x0 + x1) * 0.5f
                cubicTo(cx, y0, cx, y1, x1, y1)
            }
        }
        val fillPath = Path(linePath).apply {
            lineTo(pts.last().first, chartBottom)
            lineTo(pts.first().first, chartBottom)
            close()
        }

        fillGradientPaint.shader = LinearGradient(
            0f, chartTop, 0f, chartBottom,
            (item.color and 0x00FFFFFF) or (0x48 shl 24),
            (item.color and 0x00FFFFFF) or (0x04 shl 24),
            Shader.TileMode.CLAMP,
        )
        canvas.drawPath(fillPath, fillGradientPaint)
        fillGradientPaint.shader = null

        strokePaint.color = item.color
        strokePaint.strokeWidth = 4.4f
        canvas.drawPath(linePath, strokePaint)

        labelPaint.textSize = 14.5f
        labelPaint.textAlign = Paint.Align.CENTER
        pts.forEachIndexed { i, (px, py) ->
            val selected = i == highlightIdx
            if (selected) {
                bgPaint.color = (item.color and 0x00FFFFFF) or (0x33 shl 24)
                canvas.drawCircle(px, py, 14f, bgPaint)
            }
            bgPaint.color = item.color
            canvas.drawCircle(px, py, if (selected) 8.8f else 7f, bgPaint)
            bgPaint.color = AColor.WHITE
            canvas.drawCircle(px, py, 3.2f, bgPaint)

            labelPaint.color = if (selected) item.color else textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            val v = vals[i]
            val vTxt = if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
            canvas.drawText(vTxt, px, py - 12f, labelPaint)

            labelPaint.color = if (selected) textCol else mutedCol
            labelPaint.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            canvas.drawText(item.labels.getOrElse(i) { "P${i + 1}" }.take(8), px, plot.bottom - 3f, labelPaint)
        }
    }

    private fun drawPieChart(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, highlightIdx: Int) {
        val count = max(item.labels.size, item.values.size).coerceAtLeast(1)
        val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0.1f) }
        val total = vals.sum().coerceAtLeast(1f)

        val dia = minOf(plot.height(), plot.width() * 0.56f).coerceAtLeast(60f)
        val cx = plot.left + dia * 0.54f
        val cy = plot.centerY()
        val rad = dia * 0.44f

        var startDeg = -90f
        for (i in 0 until count) {
            val sweep = (vals[i] / total) * 360f
            val midRad = Math.toRadians((startDeg + sweep * 0.5f).toDouble())
            val explode = if (i == highlightIdx) 7f else 0f
            val ox = (cos(midRad) * explode).toFloat()
            val oy = (sin(midRad) * explode).toFloat()
            val oval = RectF(cx - rad + ox, cy - rad + oy, cx + rad + ox, cy + rad + oy)
            val col = seriesColor(i, item.color)
            bgPaint.color = if (highlightIdx >= 0 && highlightIdx != i) (col and 0x00FFFFFF) or (0x99 shl 24) else col
            canvas.drawArc(oval, startDeg, sweep, true, bgPaint)
            startDeg += sweep
        }

        // Crisp inner cutout
        bgPaint.color = if (AColor.luminance(textCol) > 0.5f) 0xFF141923.toInt() else AColor.WHITE
        canvas.drawCircle(cx, cy, rad * 0.52f, bgPaint)

        labelPaint.color = textCol
        labelPaint.typeface = Typeface.DEFAULT_BOLD
        labelPaint.textSize = (rad * 0.25f).coerceIn(13f, 22f)
        labelPaint.textAlign = Paint.Align.CENTER
        val totalTxt = if (total % 1f == 0f) total.toInt().toString() else "%.1f".format(total)
        canvas.drawText(totalTxt, cx, cy + labelPaint.textSize * 0.35f, labelPaint)

        val legX = cx + rad + 26f
        val rowH = (plot.height() / count.coerceAtLeast(1)).coerceIn(22f, 36f)
        val legTop = cy - (rowH * count) / 2f + rowH * 0.6f
        labelPaint.textAlign = Paint.Align.LEFT
        labelPaint.textSize = 15f
        for (i in 0 until count) {
            val ly = legTop + i * rowH
            val col = seriesColor(i, item.color)
            bgPaint.color = col
            canvas.drawCircle(legX, ly - 5f, if (i == highlightIdx) 8f else 6.5f, bgPaint)
            val pct = ((vals[i] / total) * 100f).toInt()
            labelPaint.color = if (i == highlightIdx) col else textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            val lbl = item.labels.getOrElse(i) { "Part ${i + 1}" }.take(12)
            canvas.drawText("$lbl · $pct%", legX + 15f, ly, labelPaint)
        }
    }

    private fun drawFlowchart(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, isDark: Boolean, highlightIdx: Int) {
        val steps = item.labels.map { it.ifBlank { "Step" } }.ifEmpty { listOf("Start", "Process", "Check?", "Done") }
        val count = steps.size.coerceAtMost(6)
        val gap = (plot.width() * 0.045f).coerceIn(16f, 28f)
        val boxW = ((plot.width() - gap * (count - 1)) / count).coerceIn(64f, 180f)
        val boxH = (plot.height() * 0.44f).coerceIn(52f, 108f)
        val totalW = boxW * count + gap * (count - 1)
        val startX = plot.centerX() - totalW / 2f
        val cy = plot.centerY()

        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = (boxW * 0.16f).coerceIn(12f, 19f)
        labelPaint.typeface = Typeface.DEFAULT_BOLD

        for (i in 0 until count) {
            val bx = startX + i * (boxW + gap)
            val rect = RectF(bx, cy - boxH / 2f, bx + boxW, cy + boxH / 2f)
            val col = seriesColor(i, item.color)
            val selected = i == highlightIdx
            val fillAlpha = if (selected) (if (isDark) 0x55 else 0x36) else (if (isDark) 0x3A else 0x22)
            val fill = (col and 0x00FFFFFF) or (fillAlpha shl 24)
            val isDecision = steps[i].endsWith("?")
            val isTerminal = i == 0 || i == count - 1

            bgPaint.color = fill
            strokePaint.color = col
            strokePaint.strokeWidth = if (selected) 3.4f else 2.4f

            if (isDecision) {
                val p = Path().apply {
                    moveTo(rect.centerX(), rect.top - 8f)
                    lineTo(rect.right + 4f, rect.centerY())
                    lineTo(rect.centerX(), rect.bottom + 8f)
                    lineTo(rect.left - 4f, rect.centerY())
                    close()
                }
                canvas.drawPath(p, bgPaint)
                canvas.drawPath(p, strokePaint)
            } else {
                val r = if (isTerminal) boxH / 2f else 14f
                canvas.drawRoundRect(rect, r, r, bgPaint)
                canvas.drawRoundRect(rect, r, r, strokePaint)
            }

            labelPaint.color = textCol
            canvas.drawText(steps[i].take(12), rect.centerX(), rect.centerY() + labelPaint.textSize * 0.35f, labelPaint)

            if (i < count - 1) {
                val ax1 = rect.right + 3f
                val ax2 = rect.right + gap - 3f
                strokePaint.color = textCol and 0xAAFFFFFF.toInt()
                strokePaint.strokeWidth = 2.2f
                canvas.drawLine(ax1, cy, ax2, cy, strokePaint)
                canvas.drawLine(ax2 - 7f, cy - 5f, ax2, cy, strokePaint)
                canvas.drawLine(ax2 - 7f, cy + 5f, ax2, cy, strokePaint)
            }
        }
    }

    private fun drawVenn(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, highlightIdx: Int) {
        val labels = item.labels.map { it.ifBlank { "Set" } }.ifEmpty { listOf("Set A", "Set B", "Set C") }
        val count = labels.size.coerceIn(2, 3)
        val rad = (minOf(plot.width(), plot.height()) * 0.34f).coerceAtLeast(36f)
        val cx = plot.centerX()
        val cy = plot.centerY() + if (count == 3) 10f else 0f

        val centers = if (count == 2) {
            listOf(Pair(cx - rad * 0.56f, cy), Pair(cx + rad * 0.56f, cy))
        } else {
            listOf(
                Pair(cx - rad * 0.52f, cy + rad * 0.32f),
                Pair(cx + rad * 0.52f, cy + rad * 0.32f),
                Pair(cx, cy - rad * 0.46f),
            )
        }

        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = (rad * 0.24f).coerceIn(13f, 21f)
        labelPaint.typeface = Typeface.DEFAULT_BOLD

        centers.forEachIndexed { idx, (px, py) ->
            val col = seriesColor(idx, item.color)
            val selected = idx == highlightIdx
            bgPaint.color = (col and 0x00FFFFFF) or ((if (selected) 0x52 else 0x34) shl 24)
            canvas.drawCircle(px, py, rad, bgPaint)
            strokePaint.color = col
            strokePaint.strokeWidth = if (selected) 3.8f else 2.6f
            canvas.drawCircle(px, py, rad, strokePaint)
        }
        centers.forEachIndexed { idx, (px, py) ->
            labelPaint.color = textCol
            val dy = when {
                count == 3 && idx == 2 -> -rad * 0.22f
                count == 3 -> rad * 0.22f
                else -> 0f
            }
            val dx = when {
                idx == 0 -> -rad * 0.18f
                idx == 1 -> rad * 0.18f
                else -> 0f
            }
            canvas.drawText(labels[idx].take(12), px + dx, py + dy + labelPaint.textSize * 0.35f, labelPaint)
        }
    }

    private fun drawTimeline(
        canvas: Canvas,
        plot: RectF,
        item: DiagramItem,
        textCol: Int,
        mutedCol: Int,
        isDark: Boolean,
        highlightIdx: Int,
    ) {
        val steps = item.labels.map { it.ifBlank { "Phase" } }.ifEmpty { listOf("Phase 1", "Phase 2", "Phase 3", "Phase 4") }
        val count = steps.size.coerceAtMost(6)
        val cy = plot.centerY()
        val padX = 44f
        val leftX = plot.left + padX
        val rightX = plot.right - padX

        strokePaint.color = item.color
        strokePaint.strokeWidth = 4f
        canvas.drawLine(leftX, cy, rightX, cy, strokePaint)

        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = 15f
        for (i in 0 until count) {
            val frac = if (count == 1) 0.5f else i.toFloat() / (count - 1)
            val px = leftX + (rightX - leftX) * frac
            val col = seriesColor(i, item.color)
            val selected = i == highlightIdx
            val above = i % 2 == 0
            val stemY = if (above) cy - 40f else cy + 40f

            strokePaint.color = col
            strokePaint.strokeWidth = 2.2f
            canvas.drawLine(px, cy, px, stemY, strokePaint)

            bgPaint.color = col
            canvas.drawCircle(px, cy, if (selected) 11.5f else 9.5f, bgPaint)
            bgPaint.color = if (isDark) 0xFF141923.toInt() else AColor.WHITE
            canvas.drawCircle(px, cy, 4.5f, bgPaint)

            val pillW = (plot.width() / count * 0.84f).coerceIn(78f, 114f)
            val pillH = 32f
            val pillTop = if (above) stemY - pillH else stemY
            val pillRect = RectF(px - pillW / 2f, pillTop, px + pillW / 2f, pillTop + pillH)
            bgPaint.color = (col and 0x00FFFFFF) or ((if (selected) 0x48 else if (isDark) 0x38 else 0x20) shl 24)
            canvas.drawRoundRect(pillRect, 12f, 12f, bgPaint)
            strokePaint.color = col
            strokePaint.strokeWidth = if (selected) 2.8f else 1.8f
            canvas.drawRoundRect(pillRect, 12f, 12f, strokePaint)

            labelPaint.color = textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(steps[i].take(11), px, pillRect.centerY() + 5.5f, labelPaint)

            labelPaint.color = mutedCol
            labelPaint.typeface = Typeface.DEFAULT
            labelPaint.textSize = 12.5f
            canvas.drawText("0${i + 1}", px, if (above) cy + 24f else cy - 15f, labelPaint)
            labelPaint.textSize = 15f
        }
    }
}

/**
 * Interactive Tactile Diagram & Chart Studio:
 * - Live vector preview at top: tap any bar, line node, pie slice, flowchart step, Venn set, or timeline item to select & tweak it!
 * - Interactive Slider scrubber for effortless, fun value adjustment (no tedious form typing).
 * - Quick Morph strip (Bar ↔ Line ↔ Pie ↔ Flowchart ↔ Venn ↔ Timeline) preserves your data live.
 * - One-tap Sort ↑/↓, Normalize to 100%, Reverse, and Accent Swatches.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiagramBuilderDialog(
    initial: DiagramItem? = null,
    defaultColor: Int = 0xFF2563EB.toInt(),
    onSave: (kind: DiagramKind, title: String, labels: List<String>, values: List<Float>, color: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    var kind by remember(initial) { mutableStateOf(initial?.kind ?: DiagramKind.BAR) }
    var title by remember(initial) { mutableStateOf(initial?.title ?: "Quarterly Progress") }
    var color by remember(initial) { mutableIntStateOf(initial?.color ?: defaultColor) }
    val labels = remember(initial) {
        mutableStateListOf<String>().apply {
            if (initial != null && initial.labels.isNotEmpty()) addAll(initial.labels)
            else addAll(listOf("Q1", "Q2", "Q3", "Q4"))
        }
    }
    val values = remember(initial) {
        mutableStateListOf<Float>().apply {
            if (initial != null && initial.values.isNotEmpty()) {
                addAll(initial.values.map { it.coerceAtLeast(0f) })
            } else {
                addAll(listOf(38f, 64f, 52f, 88f))
            }
        }
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var sortDesc by remember { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }

    val safeIdx = selectedIdx.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
    val needsValues = kind == DiagramKind.BAR || kind == DiagramKind.LINE || kind == DiagramKind.PIE
    val accent by animateColorAsState(Color(color), spring(stiffness = 460f), label = "diagAccent")
    val isDarkSurface = MaterialTheme.colorScheme.surface.let {
        (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) < 0.45f
    }

    val maxVal = (values.maxOrNull() ?: 100f).coerceAtLeast(10f)
    val sliderMax = remember(maxVal) {
        when {
            maxVal <= 10f -> 15f
            maxVal <= 100f -> 120f
            else -> ((maxVal * 1.4f) / 10f).roundToInt() * 10f
        }
    }

    fun applyPreset(p: DiagramPreset) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        kind = p.kind
        title = p.title
        color = p.color
        labels.clear()
        labels.addAll(p.labels)
        values.clear()
        values.addAll(p.values)
        selectedIdx = 0
    }

    fun sortEntries() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val pairs = labels.indices.map { i -> labels[i] to values.getOrElse(i) { 0f } }
        val sorted = if (sortDesc) pairs.sortedByDescending { it.second } else pairs.sortedBy { it.second }
        sortDesc = !sortDesc
        labels.clear(); values.clear()
        sorted.forEach { (l, v) -> labels += l; values += v }
        selectedIdx = 0
    }

    fun normalizeTo100() {
        val sum = values.sum().takeIf { it > 0.001f } ?: return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        for (i in values.indices) {
            values[i] = ((values[i] / sum) * 100f).roundToInt().toFloat()
        }
    }

    if (confirmDelete && onDelete != null) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete chart?") },
            text = { Text("This chart will be removed from the page. You can restore it with Undo.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ShowChart, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Text(if (initial == null) "Interactive Chart Studio" else "Chart Studio", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                if (onDelete != null) {
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete chart", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 1. LIVE INTERACTIVE PREVIEW: tap any bar/slice/point/node directly!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(kind, labels.size, values.toList(), title, color) {
                            detectTapGestures { offset ->
                                val previewItem = DiagramItem(
                                    id = 0L,
                                    x = 0f,
                                    y = 0f,
                                    w = size.width.toFloat(),
                                    h = size.height.toFloat(),
                                    kind = kind,
                                    title = title,
                                    labels = labels.toList(),
                                    values = values.toList(),
                                    color = color,
                                )
                                DiagramRenderer.hitTestEntry(previewItem, offset.x, offset.y)?.let { hit ->
                                    selectedIdx = hit.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        },
                ) {
                    ComposeCanvas(Modifier.fillMaxSize()) {
                        val previewItem = DiagramItem(
                            id = 0L,
                            x = 0f,
                            y = 0f,
                            w = size.width,
                            h = size.height,
                            kind = kind,
                            title = title,
                            labels = labels.toList(),
                            values = values.toList(),
                            color = color,
                        )
                        DiagramRenderer.drawDiagram(
                            canvas = drawContext.canvas.nativeCanvas,
                            item = previewItem,
                            isDark = isDarkSurface,
                            highlightIdx = safeIdx,
                            showResizeGrip = false,
                        )
                    }
                }
                Text(
                    "Tap any bar, point, slice, or node above to select & adjust it",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // 2. CHART TYPE MORPHING + TEMPLATES
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BUILT_IN_DIAGRAM_PRESETS.forEach { preset ->
                        AppChip(
                            selected = kind == preset.kind,
                            onClick = {
                                if (initial == null && labels.toList() == listOf("Q1", "Q2", "Q3", "Q4")) {
                                    applyPreset(preset)
                                } else {
                                    kind = preset.kind
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            },
                            label = preset.kind.label,
                            tint = Color(preset.color),
                        )
                    }
                }

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Chart title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // 3. DATA POINT SELECTOR STRIP + FUN UTILITIES
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    labels.indices.forEach { idx ->
                        val isSel = idx == safeIdx
                        val chipColor = Color(DiagramRenderer.seriesColor(idx, color))
                        val valTxt = if (needsValues) {
                            val v = values.getOrElse(idx) { 0f }
                            " · " + (if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v))
                        } else ""
                        AppChip(
                            selected = isSel,
                            onClick = {
                                selectedIdx = idx
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            },
                            label = labels[idx].ifBlank { "#${idx + 1}" }.take(10) + valTxt,
                            tint = chipColor,
                        )
                    }
                    if (labels.size < 8) {
                        AppChip(
                            selected = false,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                labels.add(if (needsValues) "Item ${labels.size + 1}" else "Step ${labels.size + 1}")
                                values.add(35f)
                                selectedIdx = labels.lastIndex
                            },
                            label = "+ Add",
                            tint = accent,
                        )
                    }
                }

                // 4. SELECTED ENTRY INTERACTIVE SCRUBBER CARD
                if (labels.isNotEmpty()) {
                    val activeColor = Color(DiagramRenderer.seriesColor(safeIdx, color))
                    val curVal = values.getOrElse(safeIdx) { 10f }
                    var valText by remember(safeIdx, values.size) {
                        mutableStateOf(if (curVal % 1f == 0f) curVal.toInt().toString() else "%.1f".format(curVal))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(activeColor.copy(alpha = 0.08f))
                            .border(1.dp, activeColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(activeColor))
                            OutlinedTextField(
                                value = labels[safeIdx],
                                onValueChange = { labels[safeIdx] = it },
                                label = { Text(if (needsValues) "Label #${safeIdx + 1}" else "Step #${safeIdx + 1}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            if (needsValues) {
                                OutlinedTextField(
                                    value = valText,
                                    onValueChange = { next ->
                                        valText = next
                                        next.toFloatOrNull()?.coerceAtLeast(0f)?.let { parsed ->
                                            while (values.size <= safeIdx) values.add(0f)
                                            values[safeIdx] = parsed
                                        }
                                    },
                                    label = { Text("Val") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.width(80.dp),
                                )
                            }
                            if (labels.size > 2) {
                                IconButton(
                                    onClick = {
                                        labels.removeAt(safeIdx)
                                        if (safeIdx < values.size) values.removeAt(safeIdx)
                                        selectedIdx = (safeIdx - 1).coerceAtLeast(0)
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (needsValues) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = (curVal - (sliderMax / 24f)).coerceAtLeast(0f).roundToInt().toFloat()
                                        while (values.size <= safeIdx) values.add(0f)
                                        values[safeIdx] = next
                                        valText = next.toInt().toString()
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                                }
                                Slider(
                                    value = curVal.coerceIn(0f, sliderMax),
                                    onValueChange = { v ->
                                        val snapped = if (sliderMax <= 20f) (v * 2f).roundToInt() / 2f else v.roundToInt().toFloat()
                                        while (values.size <= safeIdx) values.add(0f)
                                        values[safeIdx] = snapped
                                        valText = if (snapped % 1f == 0f) snapped.toInt().toString() else "%.1f".format(snapped)
                                    },
                                    valueRange = 0f..sliderMax,
                                    colors = SliderDefaults.colors(thumbColor = activeColor, activeTrackColor = activeColor),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        val next = (curVal + (sliderMax / 24f)).roundToInt().toFloat()
                                        while (values.size <= safeIdx) values.add(0f)
                                        values[safeIdx] = next
                                        valText = next.toInt().toString()
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 5. QUICK FUN TOOLS: Sort, 100% Share, Presets, Accent Color
                if (needsValues) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StudioMiniChip(Icons.Outlined.SwapVert, "Sort Values") { sortEntries() }
                        StudioMiniChip(Icons.Outlined.PieChart, "Make 100% Share") { normalizeTo100() }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DIAGRAM_ACCENT_PALETTE.forEach { c -> Swatch(c, c == color, 22) { color = c } }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanLabels = labels.mapIndexed { i, s -> s.trim().ifBlank { "Item ${i + 1}" } }
                val cleanValues = cleanLabels.indices.map { i -> values.getOrElse(i) { 10f }.coerceAtLeast(0f) }
                onSave(kind, title.trim(), cleanLabels, cleanValues, color)
            }) {
                Text(if (initial == null) "Insert Chart" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
    )
}

@Composable
private fun StudioMiniChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
