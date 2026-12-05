package com.pronotes.app.editor

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import androidx.ink.brush.Brush
import androidx.ink.brush.InputToolType
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import kotlin.math.abs

/**
 * Hardware compatibility detector and smooth quadratic-Bezier ink renderer for devices whose GPU/driver
 * (notably Lenovo Legion Y900 / Tab Extreme TB570FU / ZUI tablets on MediaTek Dimensity + Mali-G710)
 * corrupts Jetpack Ink's `Canvas.drawMesh` and OpenGL ES `InProgressStrokesView` feather triangles,
 * producing vertical stretched ribbon artifacts on pen strokes.
 *
 * Bypasses GPU mesh rendering for BOTH live wet strokes and dry page strokes while still committing
 * standard [androidx.ink.strokes.Stroke] objects with full pressure & timing data.
 */
object CompatibleInkDevice {
    private val lenovoMarkers = listOf(
        "lenovo",
        "zui",
        "tb570",   // Lenovo Legion Y900 / Tab Extreme
        "tb371",   // Lenovo Tab P12 / Xiaoxin Pad Pro 12.7
        "tb350",   // Lenovo Tab P11 / Xiaoxin Pad
        "tb320",   // Lenovo Legion Y700
        "y900",
        "tab extreme",
        "xiaoxin",
    )

    private val maliMeshBugSocs = listOf(
        "mt6983",  // MediaTek Dimensity 9000 (Mali-G710 MC10 - Legion Y900 / Tab Extreme)
        "mt6985",  // MediaTek Dimensity 9200
        "mt6895",  // MediaTek Dimensity 8100/8200
    )

    internal fun matchesHardware(
        manufacturer: String,
        brand: String,
        model: String,
        device: String,
        product: String,
        board: String,
        hardware: String,
        socModel: String,
    ): Boolean {
        val identity = "$manufacturer $brand $model $device $product".lowercase()
        if (lenovoMarkers.any { it in identity }) return true
        val silicon = "$board $hardware $socModel".lowercase()
        return maliMeshBugSocs.any { it in silicon }
    }

    val needsCompatibleInkPaths: Boolean by lazy {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.orEmpty() else ""
        matchesHardware(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            product = Build.PRODUCT.orEmpty(),
            board = Build.BOARD.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            socModel = soc,
        )
    }
}

internal class CompatibleDryStrokePaths(
    val isConstantWidth: Boolean,
    val isDashed: Boolean,
    val isBrushWash: Boolean,
    val tiers: Array<Path?>,
    val tierWidths: FloatArray,
    val washPath: Path?,
    val washWidth: Float,
)

internal object CompatibleDryInkRenderer {
    private const val TIER_COUNT = 5

    fun buildCache(item: InkItem): CompatibleDryStrokePaths {
        val inputs = item.stroke.inputs
        val n = inputs.size
        val fam = item.familyHint?.takeIf { it.isNotBlank() } ?: Brushes.nameOf(item.stroke.brush)
        val baseW = item.stroke.brush.size.coerceAtLeast(1.0f)
        val isDashed = fam == Brushes.DASHED
        val isConstant = isDashed || fam == Brushes.FINELINER || fam == Brushes.MARKER || fam == Brushes.HIGHLIGHTER
        val isBrush = fam == Brushes.BRUSH
        val isBall = fam == Brushes.BALL
        val isCalligraphy = fam == Brushes.CALLIGRAPHY

        val tiers = arrayOfNulls<Path>(TIER_COUNT)
        val tierWidths = FloatArray(TIER_COUNT) { t ->
            val pr = 0.10f + t * 0.21f
            when {
                isConstant -> baseW
                isBall -> baseW * (0.64f + 0.56f * pr)
                isBrush -> baseW * (0.24f + 1.48f * pr)
                isCalligraphy -> baseW * (0.56f + 0.88f * pr)
                else -> baseW * (0.34f + 1.18f * pr) // Fountain / Lettering / Pen
            }.coerceAtLeast(0.75f)
        }

        if (n < 2) {
            return CompatibleDryStrokePaths(isConstant, isDashed, isBrush, tiers, tierWidths, null, baseW * 1.45f)
        }

        if (isConstant) {
            val path = Path()
            val p0 = inputs.get(0)
            path.moveTo(p0.x, p0.y)
            var prevX = p0.x
            var prevY = p0.y
            for (i in 1 until n) {
                val cur = inputs.get(i)
                val dx = cur.x - prevX
                val dy = cur.y - prevY
                if (i < n - 1 && dx * dx + dy * dy < 0.8f) continue
                path.quadTo(prevX, prevY, (prevX + cur.x) * 0.5f, (prevY + cur.y) * 0.5f)
                prevX = cur.x
                prevY = cur.y
            }
            val last = inputs.get(n - 1)
            path.lineTo(last.x, last.y)
            tiers[0] = path
            return CompatibleDryStrokePaths(true, isDashed, false, tiers, tierWidths, null, baseW)
        }

        // Smooth continuous quadratic-Bezier paths per pressure tier (with 1-segment overlap on tier switches).
        val wash = if (isBrush) Path() else null
        var prev = inputs.get(0)
        var prevX = prev.x
        var prevY = prev.y
        var lastTier = -1
        var lastMidX = prevX
        var lastMidY = prevY
        wash?.moveTo(prevX, prevY)

        for (i in 1 until n) {
            val cur = inputs.get(i)
            val dx = cur.x - prevX
            val dy = cur.y - prevY
            if (i < n - 1 && dx * dx + dy * dy < 0.9f) continue

            val midX = (prevX + cur.x) * 0.5f
            val midY = (prevY + cur.y) * 0.5f
            wash?.quadTo(prevX, prevY, midX, midY)

            val pA = if (prev.pressure in 0.01f..1.5f) prev.pressure.coerceIn(0.05f, 1f) else 0.55f
            val pB = if (cur.pressure in 0.01f..1.5f) cur.pressure.coerceIn(0.05f, 1f) else 0.55f
            val pr = if (isCalligraphy) {
                // Emulate crisp flat-chisel angle contrast along stroke direction
                val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(0.001f)
                val sinA = abs((dx * 0.669f - dy * 0.743f) / len).coerceIn(0.18f, 1f)
                ((pA + pB) * 0.25f + sinA * 0.75f).coerceIn(0.05f, 1f)
            } else {
                (pA + pB) * 0.5f
            }
            val tier = (pr * (TIER_COUNT - 0.01f)).toInt().coerceIn(0, TIER_COUNT - 1)
            val path = tiers[tier] ?: Path().also { tiers[tier] = it }

            if (tier != lastTier) {
                path.moveTo(lastMidX, lastMidY)
            }
            path.quadTo(prevX, prevY, midX, midY)
            if (i == n - 1) {
                path.lineTo(cur.x, cur.y)
            }
            lastTier = tier
            lastMidX = midX
            lastMidY = midY
            prev = cur
            prevX = cur.x
            prevY = cur.y
        }
        wash?.lineTo(inputs.get(n - 1).x, inputs.get(n - 1).y)

        return CompatibleDryStrokePaths(
            isConstantWidth = false,
            isDashed = false,
            isBrushWash = isBrush,
            tiers = tiers,
            tierWidths = tierWidths,
            washPath = wash,
            washWidth = baseW * 1.48f,
        )
    }

    fun draw(canvas: Canvas, item: InkItem, cache: CompatibleDryStrokePaths, paint: Paint) {
        val inputs = item.stroke.inputs
        if (inputs.size == 0) return
        val brush = item.stroke.brush
        val color = brush.colorIntArgb
        val origAlpha = (color ushr 24) and 0xFF
        val rgb = color and 0x00FFFFFF

        paint.style = Paint.Style.STROKE
        paint.strokeCap = if (item.isHighlighter) Paint.Cap.SQUARE else Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.pathEffect = if (cache.isDashed) {
            val w = brush.size.coerceAtLeast(1.5f)
            DashPathEffect(floatArrayOf(w * 2.6f, w * 2.1f), 0f)
        } else {
            null
        }

        if (inputs.size == 1) {
            val pt = inputs.get(0)
            paint.color = color
            paint.strokeWidth = brush.size.coerceAtLeast(1.2f)
            canvas.drawPoint(pt.x, pt.y, paint)
            paint.pathEffect = null
            return
        }

        if (cache.isConstantWidth) {
            val path = cache.tiers[0] ?: return
            paint.color = color
            paint.strokeWidth = cache.tierWidths[0]
            canvas.drawPath(path, paint)
            paint.pathEffect = null
            return
        }

        if (cache.isBrushWash && cache.washPath != null) {
            paint.color = rgb or (((origAlpha * 0.22f).toInt().coerceIn(14, 72)) shl 24)
            paint.strokeWidth = cache.washWidth
            canvas.drawPath(cache.washPath, paint)
        }

        val layer = if (origAlpha < 250) canvas.saveLayerAlpha(null, origAlpha) else null
        paint.color = rgb or (0xFF shl 24)
        for (t in 0 until TIER_COUNT) {
            val p = cache.tiers[t] ?: continue
            paint.strokeWidth = cache.tierWidths[t]
            canvas.drawPath(p, paint)
        }
        if (layer != null) canvas.restoreToCount(layer)
        paint.pathEffect = null
    }
}

/**
 * Live wet-ink stroke accumulator & renderer used on compatible-path devices (Lenovo Legion Y900, etc.)
 * so wet strokes draw smoothly on Canvas without touching OpenGL ES `InProgressStrokesView` meshes.
 */
internal class CompatibleLiveStroke(
    val id: String,
    val pageIndex: Int,
    val tool: Tool,
    val familyHint: String,
    val brush: Brush,
    val toolType: InputToolType,
) {
    private val xs = FloatArrayList()
    private val ys = FloatArrayList()
    private val pressures = FloatArrayList()
    private val times = LongArrayList()
    private var startTimeMs = -1L

    private val tiers = arrayOfNulls<Path>(5)
    private var lastTier = -1
    private var lastX = Float.NaN
    private var lastY = Float.NaN
    private var lastMidX = Float.NaN
    private var lastMidY = Float.NaN
    private var lastP = 0.5f

    private val isDashed = familyHint == Brushes.DASHED
    private val isConstant = isDashed ||
        familyHint == Brushes.FINELINER ||
        familyHint == Brushes.MARKER ||
        familyHint == Brushes.HIGHLIGHTER

    private val tierWidths = FloatArray(5) { t ->
        val pr = 0.10f + t * 0.21f
        val baseW = brush.size.coerceAtLeast(1.0f)
        when {
            isConstant -> baseW
            familyHint == Brushes.BALL -> baseW * (0.64f + 0.56f * pr)
            familyHint == Brushes.BRUSH -> baseW * (0.24f + 1.48f * pr)
            familyHint == Brushes.CALLIGRAPHY -> baseW * (0.56f + 0.88f * pr)
            else -> baseW * (0.34f + 1.18f * pr)
        }.coerceAtLeast(0.75f)
    }

    fun addSample(x: Float, y: Float, pressure: Float, eventTimeMs: Long) {
        if (!x.isFinite() || !y.isFinite()) return
        if (startTimeMs < 0L) startTimeMs = eventTimeMs
        val elapsed = (eventTimeMs - startTimeMs).coerceAtLeast(if (times.size == 0) 0L else times.last() + 1L)
        val p = if (pressure.isFinite() && pressure in 0.01f..1.5f) pressure.coerceIn(0.05f, 1f) else 0.55f

        if (xs.size > 0) {
            val dx = x - lastX
            val dy = y - lastY
            if (dx * dx + dy * dy < 0.35f) return
        }

        xs.add(x)
        ys.add(y)
        pressures.add(p)
        times.add(elapsed)

        if (xs.size == 1) {
            lastX = x; lastY = y; lastMidX = x; lastMidY = y; lastP = p
            return
        }

        val midX = (lastX + x) * 0.5f
        val midY = (lastY + y) * 0.5f
        val tier = if (isConstant) 0 else (((lastP + p) * 0.5f) * 4.99f).toInt().coerceIn(0, 4)
        val path = tiers[tier] ?: Path().also { tiers[tier] = it }
        if (tier != lastTier) {
            path.moveTo(lastMidX, lastMidY)
        }
        path.quadTo(lastX, lastY, midX, midY)
        lastTier = tier
        lastX = x
        lastY = y
        lastMidX = midX
        lastMidY = midY
        lastP = p
    }

    fun draw(canvas: Canvas, paint: Paint) {
        if (xs.size == 0) return
        val color = brush.colorIntArgb
        val origAlpha = (color ushr 24) and 0xFF
        val rgb = color and 0x00FFFFFF

        paint.style = Paint.Style.STROKE
        paint.strokeCap = if (familyHint == Brushes.HIGHLIGHTER) Paint.Cap.SQUARE else Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.pathEffect = if (isDashed) {
            val w = brush.size.coerceAtLeast(1.5f)
            DashPathEffect(floatArrayOf(w * 2.6f, w * 2.1f), 0f)
        } else {
            null
        }

        if (xs.size == 1) {
            paint.color = color
            paint.strokeWidth = brush.size.coerceAtLeast(1.2f)
            canvas.drawPoint(xs[0], ys[0], paint)
            paint.pathEffect = null
            return
        }

        val layer = if (!isConstant && origAlpha < 250) canvas.saveLayerAlpha(null, origAlpha) else null
        paint.color = if (layer != null) (rgb or (0xFF shl 24)) else color
        for (t in 0 until 5) {
            val path = tiers[t] ?: continue
            paint.strokeWidth = tierWidths[t]
            canvas.drawPath(path, paint)
        }
        // Draw final trailing tip so wet ink stays locked to the nib
        if (!lastMidX.isNaN() && !lastX.isNaN()) {
            paint.strokeWidth = tierWidths[lastTier.coerceIn(0, 4)]
            canvas.drawLine(lastMidX, lastMidY, lastX, lastY, paint)
        }
        if (layer != null) canvas.restoreToCount(layer)
        paint.pathEffect = null
    }

    fun toFinishedStroke(): Stroke? {
        if (xs.size == 0) return null
        val batch = MutableStrokeInputBatch()
        for (i in 0 until xs.size) {
            runCatching {
                batch.add(
                    type = toolType,
                    x = xs[i],
                    y = ys[i],
                    elapsedTimeMillis = times[i],
                    pressure = pressures[i],
                )
            }
        }
        if (batch.size == 0) return null
        return Stroke(brush, batch)
    }

    private class FloatArrayList(initial: Int = 64) {
        private var data = FloatArray(initial)
        var size = 0
            private set

        fun add(v: Float) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size++] = v
        }

        operator fun get(i: Int): Float = data[i]
    }

    private class LongArrayList(initial: Int = 64) {
        private var data = LongArray(initial)
        var size = 0
            private set

        fun add(v: Long) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size++] = v
        }

        operator fun get(i: Int): Long = data[i]
        fun last(): Long = data[size - 1]
    }
}
