package com.pronotes.app.editor

import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppDialog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Ready-made Table presets selectable in one tap from the Table tool & dialog. */
data class TablePreset(
    val id: String,
    val label: String,
    val rows: Int,
    val cols: Int,
    val headerRow: Boolean,
    val color: Int,
    val cells: List<String>,
)

val BUILT_IN_TABLE_PRESETS = listOf(
    TablePreset(
        id = "blank",
        label = "Blank Grid",
        rows = 3,
        cols = 3,
        headerRow = true,
        color = 0xFF2563EB.toInt(),
        cells = listOf("Column 1", "Column 2", "Column 3", "", "", "", "", "", ""),
    ),
    TablePreset(
        id = "weekly",
        label = "Weekly Plan",
        rows = 6,
        cols = 3,
        headerRow = true,
        color = 0xFF0D9488.toInt(),
        cells = listOf(
            "Day", "Focus", "Key Tasks",
            "Mon", "", "",
            "Tue", "", "",
            "Wed", "", "",
            "Thu", "", "",
            "Fri", "", "",
        ),
    ),
    TablePreset(
        id = "cornell",
        label = "Cornell Study",
        rows = 5,
        cols = 2,
        headerRow = true,
        color = 0xFF7C3AED.toInt(),
        cells = listOf(
            "Cue / Question", "Notes & Explanations",
            "", "",
            "", "",
            "", "",
            "Summary", "",
        ),
    ),
    TablePreset(
        id = "compare",
        label = "Comparison",
        rows = 4,
        cols = 3,
        headerRow = true,
        color = 0xFFEA580C.toInt(),
        cells = listOf(
            "Criteria", "Option A", "Option B",
            "Pros", "", "",
            "Cons", "", "",
            "Verdict", "", "",
        ),
    ),
    TablePreset(
        id = "tasks",
        label = "Task Tracker",
        rows = 5,
        cols = 3,
        headerRow = true,
        color = 0xFF15803D.toInt(),
        cells = listOf(
            "Task", "Priority", "Status",
            "", "High", "Todo",
            "", "Med", "In Progress",
            "", "Low", "Done",
            "", "", "",
        ),
    ),
    TablePreset(
        id = "budget",
        label = "Data / Budget",
        rows = 5,
        cols = 3,
        headerRow = true,
        color = 0xFFDB2777.toInt(),
        cells = listOf(
            "Item", "Category", "Amount",
            "", "", "$",
            "", "", "$",
            "", "", "$",
            "Total", "", "$",
        ),
    ),
)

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
    0xFF4285F4.toInt(), // Google Blue
    0xFF8B5CF6.toInt(), // Violet
    0xFFEC4899.toInt(), // Pink
    0xFF10B981.toInt(), // Emerald
    0xFFF59E0B.toInt(), // Amber
    0xFF06B6D4.toInt(), // Cyan
    0xFFEF4444.toInt(), // Coral Red
    0xFF6366F1.toInt(), // Indigo
)

/** Crisp Android Canvas vector renderer for Charts & Diagrams on note/PDF pages. */
internal object DiagramRenderer {
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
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

    fun drawDiagram(canvas: Canvas, item: DiagramItem, isDark: Boolean) {
        val r = item.raw
        val accent = item.color
        val cardBg = if (isDark) 0xE6141923.toInt() else 0xF4FFFFFF.toInt()
        val borderCol = (accent and 0x00FFFFFF) or (if (isDark) 0x99 shl 24 else 0x88 shl 24)
        val textCol = if (isDark) 0xFFF1F5F9.toInt() else 0xFF0F172A.toInt()
        val mutedCol = if (isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
        val gridCol = if (isDark) 0x26CBD5E1 else 0x220F172A

        canvas.save()
        if (item.rot != 0f) canvas.rotate(item.rot, r.centerX(), r.centerY())

        val radius = 18f
        bgPaint.color = cardBg
        canvas.drawRoundRect(r, radius, radius, bgPaint)

        // Title header
        val pad = 24f
        var contentTop = r.top + pad
        if (item.title.isNotBlank()) {
            titlePaint.color = textCol
            titlePaint.textSize = (r.height() * 0.068f).coerceIn(18f, 30f)
            titlePaint.textAlign = Paint.Align.LEFT
            canvas.drawText(item.title, r.left + pad, contentTop + titlePaint.textSize * 0.85f, titlePaint)
            contentTop += titlePaint.textSize + 18f
        }

        val plot = RectF(r.left + pad, contentTop, r.right - pad, r.bottom - pad)
        if (plot.width() > 60f && plot.height() > 50f) {
            when (item.kind) {
                DiagramKind.BAR -> drawBarChart(canvas, plot, item, textCol, mutedCol, gridCol)
                DiagramKind.LINE -> drawLineChart(canvas, plot, item, textCol, mutedCol, gridCol)
                DiagramKind.PIE -> drawPieChart(canvas, plot, item, textCol, mutedCol)
                DiagramKind.FLOWCHART -> drawFlowchart(canvas, plot, item, textCol, isDark)
                DiagramKind.VENN -> drawVenn(canvas, plot, item, textCol)
                DiagramKind.TIMELINE -> drawTimeline(canvas, plot, item, textCol, mutedCol, isDark)
            }
        }

        strokePaint.color = borderCol
        strokePaint.strokeWidth = 2.2f
        canvas.drawRoundRect(r, radius, radius, strokePaint)
        canvas.restore()
    }

    private fun seriesColor(idx: Int, baseAccent: Int): Int =
        if (idx == 0) baseAccent else SERIES_PALETTE[idx % SERIES_PALETTE.size]

    private fun drawBarChart(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, mutedCol: Int, gridCol: Int) {
        val count = max(item.labels.size, item.values.size).coerceAtLeast(1)
        val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0f) }
        val maxVal = (vals.maxOrNull() ?: 10f).coerceAtLeast(1f)
        val labelH = 28f
        val topPad = 24f
        val chartBottom = plot.bottom - labelH
        val chartTop = plot.top + topPad
        val chartH = (chartBottom - chartTop).coerceAtLeast(20f)

        // Subtle horizontal gridlines
        strokePaint.color = gridCol
        strokePaint.strokeWidth = 1.4f
        for (i in 0..3) {
            val y = chartBottom - chartH * (i / 3f)
            canvas.drawLine(plot.left, y, plot.right, y, strokePaint)
        }

        val gap = (plot.width() * 0.06f).coerceIn(10f, 26f)
        val barW = ((plot.width() - gap * (count + 1)) / count).coerceAtLeast(16f)
        labelPaint.textSize = (barW * 0.30f).coerceIn(13f, 20f)
        labelPaint.textAlign = Paint.Align.CENTER

        for (i in 0 until count) {
            val v = vals[i]
            val frac = (v / maxVal).coerceIn(0.03f, 1f)
            val bh = chartH * frac
            val bx = plot.left + gap + i * (barW + gap)
            val by = chartBottom - bh
            bgPaint.color = seriesColor(i, item.color)
            canvas.drawRoundRect(RectF(bx, by, bx + barW, chartBottom), 10f, 10f, bgPaint)

            // Value above bar
            labelPaint.color = textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            val vTxt = if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
            canvas.drawText(vTxt, bx + barW / 2f, by - 7f, labelPaint)

            // X label
            labelPaint.color = mutedCol
            labelPaint.typeface = Typeface.DEFAULT
            val lbl = item.labels.getOrElse(i) { "S${i + 1}" }.take(10)
            canvas.drawText(lbl, bx + barW / 2f, plot.bottom - 4f, labelPaint)
        }
    }

    private fun drawLineChart(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, mutedCol: Int, gridCol: Int) {
        val count = max(item.labels.size, item.values.size).coerceAtLeast(2)
        val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0f) }
        val maxVal = (vals.maxOrNull() ?: 10f).coerceAtLeast(1f)
        val labelH = 28f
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
        val linePath = Path()
        val fillPath = Path()
        val pts = ArrayList<Pair<Float, Float>>(count)
        for (i in 0 until count) {
            val px = plot.left + padX + spanW * (i.toFloat() / (count - 1).coerceAtLeast(1))
            val py = chartBottom - chartH * (vals[i] / maxVal).coerceIn(0f, 1f)
            pts += px to py
            if (i == 0) {
                linePath.moveTo(px, py)
                fillPath.moveTo(px, chartBottom)
                fillPath.lineTo(px, py)
            } else {
                linePath.lineTo(px, py)
                fillPath.lineTo(px, py)
            }
        }
        fillPath.lineTo(pts.last().first, chartBottom)
        fillPath.close()

        bgPaint.color = (item.color and 0x00FFFFFF) or (0x24 shl 24)
        canvas.drawPath(fillPath, bgPaint)

        strokePaint.color = item.color
        strokePaint.strokeWidth = 4.5f
        canvas.drawPath(linePath, strokePaint)

        labelPaint.textSize = 15f
        labelPaint.textAlign = Paint.Align.CENTER
        pts.forEachIndexed { i, (px, py) ->
            bgPaint.color = item.color
            canvas.drawCircle(px, py, 7.5f, bgPaint)
            bgPaint.color = AColor.WHITE
            canvas.drawCircle(px, py, 3.2f, bgPaint)

            labelPaint.color = textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            val v = vals[i]
            val vTxt = if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
            canvas.drawText(vTxt, px, py - 12f, labelPaint)

            labelPaint.color = mutedCol
            labelPaint.typeface = Typeface.DEFAULT
            canvas.drawText(item.labels.getOrElse(i) { "P${i + 1}" }.take(8), px, plot.bottom - 4f, labelPaint)
        }
    }

    private fun drawPieChart(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, mutedCol: Int) {
        val count = max(item.labels.size, item.values.size).coerceAtLeast(1)
        val vals = List(count) { i -> item.values.getOrElse(i) { 10f }.coerceAtLeast(0.1f) }
        val total = vals.sum().coerceAtLeast(1f)

        val dia = minOf(plot.height(), plot.width() * 0.56f).coerceAtLeast(60f)
        val cx = plot.left + dia * 0.54f
        val cy = plot.centerY()
        val rad = dia * 0.44f
        val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)

        var startDeg = -90f
        for (i in 0 until count) {
            val sweep = (vals[i] / total) * 360f
            bgPaint.color = seriesColor(i, item.color)
            canvas.drawArc(oval, startDeg, sweep, true, bgPaint)
            startDeg += sweep
        }
        // Donut cutout
        bgPaint.color = if (AColor.luminance(textCol) > 0.5f) 0xFF141923.toInt() else AColor.WHITE
        canvas.drawCircle(cx, cy, rad * 0.52f, bgPaint)

        labelPaint.color = textCol
        labelPaint.typeface = Typeface.DEFAULT_BOLD
        labelPaint.textSize = (rad * 0.25f).coerceIn(14f, 24f)
        labelPaint.textAlign = Paint.Align.CENTER
        val totalTxt = if (total % 1f == 0f) total.toInt().toString() else "%.1f".format(total)
        canvas.drawText(totalTxt, cx, cy + labelPaint.textSize * 0.35f, labelPaint)

        // Legend on right
        val legX = cx + rad + 28f
        val rowH = (plot.height() / count.coerceAtLeast(1)).coerceIn(24f, 38f)
        val legTop = cy - (rowH * count) / 2f + rowH * 0.6f
        labelPaint.textAlign = Paint.Align.LEFT
        labelPaint.textSize = 16f
        for (i in 0 until count) {
            val ly = legTop + i * rowH
            bgPaint.color = seriesColor(i, item.color)
            canvas.drawCircle(legX, ly - 5f, 7f, bgPaint)
            val pct = ((vals[i] / total) * 100f).toInt()
            labelPaint.color = textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            val lbl = item.labels.getOrElse(i) { "Part ${i + 1}" }.take(12)
            canvas.drawText("$lbl · $pct%", legX + 16f, ly, labelPaint)
        }
    }

    private fun drawFlowchart(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, isDark: Boolean) {
        val steps = item.labels.filter { it.isNotBlank() }.ifEmpty { listOf("Start", "Process", "Check?", "Done") }
        val count = steps.size.coerceAtMost(6)
        val gap = 30f
        val boxW = ((plot.width() - gap * (count - 1)) / count).coerceIn(72f, 180f)
        val boxH = (plot.height() * 0.44f).coerceIn(58f, 110f)
        val totalW = boxW * count + gap * (count - 1)
        val startX = plot.centerX() - totalW / 2f
        val cy = plot.centerY()

        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = (boxW * 0.16f).coerceIn(13f, 20f)
        labelPaint.typeface = Typeface.DEFAULT_BOLD

        for (i in 0 until count) {
            val bx = startX + i * (boxW + gap)
            val rect = RectF(bx, cy - boxH / 2f, bx + boxW, cy + boxH / 2f)
            val col = seriesColor(i, item.color)
            val fill = (col and 0x00FFFFFF) or (if (isDark) 0x3A shl 24 else 0x22 shl 24)
            val isDecision = steps[i].endsWith("?")
            val isTerminal = i == 0 || i == count - 1

            bgPaint.color = fill
            strokePaint.color = col
            strokePaint.strokeWidth = 2.6f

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

            // Arrow to next node
            if (i < count - 1) {
                val ax1 = rect.right + 4f
                val ax2 = rect.right + gap - 4f
                strokePaint.color = textCol and 0xAAFFFFFF.toInt()
                strokePaint.strokeWidth = 2.4f
                canvas.drawLine(ax1, cy, ax2, cy, strokePaint)
                canvas.drawLine(ax2 - 8f, cy - 6f, ax2, cy, strokePaint)
                canvas.drawLine(ax2 - 8f, cy + 6f, ax2, cy, strokePaint)
            }
        }
    }

    private fun drawVenn(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int) {
        val labels = item.labels.filter { it.isNotBlank() }.ifEmpty { listOf("Set A", "Set B", "Set C") }
        val count = labels.size.coerceIn(2, 3)
        val rad = (minOf(plot.width(), plot.height()) * 0.34f).coerceAtLeast(36f)
        val cx = plot.centerX()
        val cy = plot.centerY() + if (count == 3) 10f else 0f

        val centers = if (count == 2) {
            listOf(
                Pair(cx - rad * 0.56f, cy),
                Pair(cx + rad * 0.56f, cy),
            )
        } else {
            listOf(
                Pair(cx - rad * 0.52f, cy + rad * 0.32f),
                Pair(cx + rad * 0.52f, cy + rad * 0.32f),
                Pair(cx, cy - rad * 0.46f),
            )
        }

        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = (rad * 0.24f).coerceIn(14f, 22f)
        labelPaint.typeface = Typeface.DEFAULT_BOLD

        centers.forEachIndexed { idx, (px, py) ->
            val col = seriesColor(idx, item.color)
            bgPaint.color = (col and 0x00FFFFFF) or (0x36 shl 24)
            canvas.drawCircle(px, py, rad, bgPaint)
            strokePaint.color = col
            strokePaint.strokeWidth = 2.8f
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

    private fun drawTimeline(canvas: Canvas, plot: RectF, item: DiagramItem, textCol: Int, mutedCol: Int, isDark: Boolean) {
        val steps = item.labels.filter { it.isNotBlank() }.ifEmpty { listOf("Phase 1", "Phase 2", "Phase 3", "Phase 4") }
        val count = steps.size.coerceAtMost(6)
        val cy = plot.centerY()
        val padX = 48f
        val leftX = plot.left + padX
        val rightX = plot.right - padX

        // Spine line
        strokePaint.color = item.color
        strokePaint.strokeWidth = 4f
        canvas.drawLine(leftX, cy, rightX, cy, strokePaint)

        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.textSize = 16f
        for (i in 0 until count) {
            val frac = if (count == 1) 0.5f else i.toFloat() / (count - 1)
            val px = leftX + (rightX - leftX) * frac
            val col = seriesColor(i, item.color)
            val above = i % 2 == 0
            val stemY = if (above) cy - 42f else cy + 42f

            strokePaint.color = col
            strokePaint.strokeWidth = 2.2f
            canvas.drawLine(px, cy, px, stemY, strokePaint)

            bgPaint.color = col
            canvas.drawCircle(px, cy, 10f, bgPaint)
            bgPaint.color = if (isDark) 0xFF141923.toInt() else AColor.WHITE
            canvas.drawCircle(px, cy, 4.5f, bgPaint)

            val pillW = 112f
            val pillH = 34f
            val pillTop = if (above) stemY - pillH else stemY
            val pillRect = RectF(px - pillW / 2f, pillTop, px + pillW / 2f, pillTop + pillH)
            bgPaint.color = (col and 0x00FFFFFF) or (if (isDark) 0x38 shl 24 else 0x20 shl 24)
            canvas.drawRoundRect(pillRect, 12f, 12f, bgPaint)
            strokePaint.color = col
            strokePaint.strokeWidth = 1.8f
            canvas.drawRoundRect(pillRect, 12f, 12f, strokePaint)

            labelPaint.color = textCol
            labelPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(steps[i].take(12), px, pillRect.centerY() + 6f, labelPaint)

            labelPaint.color = mutedCol
            labelPaint.typeface = Typeface.DEFAULT
            labelPaint.textSize = 13f
            canvas.drawText("0${i + 1}", px, if (above) cy + 26f else cy - 16f, labelPaint)
            labelPaint.textSize = 16f
        }
    }
}

/** Interactive Diagram & Chart Studio dialog for creating or editing graphs, charts, flowcharts, Venn, and timelines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiagramBuilderDialog(
    initial: DiagramItem? = null,
    defaultColor: Int = 0xFF2563EB.toInt(),
    onSave: (kind: DiagramKind, title: String, labels: List<String>, values: List<Float>, color: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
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
        mutableStateListOf<String>().apply {
            if (initial != null && initial.values.isNotEmpty()) {
                addAll(initial.values.map { if (it % 1f == 0f) it.toInt().toString() else "%.1f".format(it) })
            } else {
                addAll(listOf("38", "64", "52", "88"))
            }
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val needsValues = kind == DiagramKind.BAR || kind == DiagramKind.LINE || kind == DiagramKind.PIE

    fun applyPreset(p: DiagramPreset) {
        kind = p.kind
        title = p.title
        color = p.color
        labels.clear()
        labels.addAll(p.labels)
        values.clear()
        values.addAll(p.values.map { if (it % 1f == 0f) it.toInt().toString() else "%.1f".format(it) })
    }

    if (confirmDelete && onDelete != null) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete diagram?") },
            text = { Text("This diagram will be removed from the page. You can restore it with Undo.") },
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
                Text(if (initial == null) "Insert Diagram & Chart" else "Edit Diagram", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                if (onDelete != null) {
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete diagram", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Diagram / Chart Type Picker
                Text("Type & starter templates", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BUILT_IN_DIAGRAM_PRESETS.forEach { preset ->
                        AppChip(
                            selected = kind == preset.kind,
                            onClick = {
                                if (initial == null) applyPreset(preset) else kind = preset.kind
                            },
                            label = preset.kind.label,
                            tint = Color(preset.color),
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Accent color swatches
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DIAGRAM_ACCENT_PALETTE.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    width = if (c == color) 2.5.dp else 1.dp,
                                    color = if (c == color) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { color = c },
                        )
                    }
                }

                // Entries editor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (needsValues) "Data points" else "Nodes / steps",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (labels.size < 8) {
                        TextButton(onClick = {
                            labels.add(if (needsValues) "Item ${labels.size + 1}" else "Step ${labels.size + 1}")
                            values.add("25")
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                labels.indices.forEach { idx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = labels[idx],
                            onValueChange = { labels[idx] = it },
                            label = { Text(if (needsValues) "Label ${idx + 1}" else "Node ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (needsValues) {
                            OutlinedTextField(
                                value = values.getOrElse(idx) { "10" },
                                onValueChange = { next ->
                                    while (values.size <= idx) values.add("0")
                                    values[idx] = next
                                },
                                label = { Text("Val") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(84.dp),
                            )
                        }
                        if (labels.size > 2) {
                            IconButton(
                                onClick = {
                                    labels.removeAt(idx)
                                    if (idx < values.size) values.removeAt(idx)
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Remove entry", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanLabels = labels.mapIndexed { i, s -> s.trim().ifBlank { "Item ${i + 1}" } }
                val cleanValues = cleanLabels.indices.map { i -> values.getOrElse(i) { "10" }.toFloatOrNull()?.coerceAtLeast(0f) ?: 10f }
                onSave(kind, title.trim(), cleanLabels, cleanValues, color)
            }) {
                Text(if (initial == null) "Insert Diagram" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
