package com.pronotes.app.editor

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import java.io.File
import android.os.SystemClock
import android.text.TextPaint
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.pronotes.app.R
import com.pronotes.app.data.ScrollDirection
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal class LaserStroke(val pts: ArrayList<Pt>, val color: Int = 0xFFFF1744.toInt(), var end: Long = Long.MAX_VALUE)

@SuppressLint("ViewConstructor")
internal class NoteCanvasDocLayer(
    context: Context,
    private val owner: NoteCanvasView,
) : View(context) {
    private val density get() = owner.density

    var lasso: List<Pt>? = null
    var eraserAt: Pair<Float, Float>? = null
    var hoverAt: Pair<Float, Float>? = null
    var shapePreview: List<List<Pt>>? = null
    var tapePreview: RectF? = null
    var tapeFree: List<Pt>? = null
    var writeBoxPreview: RectF? = null

    /** Hover preview: x, y, and (colour, radius in px). */
    var hoverDot: Triple<Float, Float, Pair<Int, Float>>? = null

    private val hoverPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hoverBmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val hoverRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * owner.density
        color = 0x66000000
    }
    private var cachedHoverPath = ""
    private var cachedHoverBmp: Bitmap? = null
    private val hoverDestRect = RectF()

    private fun customHoverBitmap(): Bitmap? {
        val path = owner.settings.customHoverIconPath
        if (path == cachedHoverPath) return cachedHoverBmp
        cachedHoverPath = path
        cachedHoverBmp?.recycle()
        cachedHoverBmp = null
        if (path.isBlank()) return null
        val f = File(path)
        if (!f.exists()) return null
        cachedHoverBmp = runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > 256 || opts.outHeight / sample > 256) sample *= 2
            BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
        return cachedHoverBmp
    }

    fun clearLasers() {
        lasers.clear()
        invalidate()
    }

    private val lassoHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.4f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xCCFFFFFF.toInt()
    }
    private val lassoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.85f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.BLACK
    }
    private val lassoFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0E000000 }
    private val selHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.4f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xCCFFFFFF.toInt()
        pathEffect = DashPathEffect(floatArrayOf(9f * owner.density, 6f * owner.density), 0f)
    }
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.85f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.BLACK
        pathEffect = DashPathEffect(floatArrayOf(9f * owner.density, 6f * owner.density), 0f)
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val handleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        setShadowLayer(2.5f * owner.density, 0f, 1f * owner.density, 0x30000000)
    }
    private val handleActiveFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        setShadowLayer(3.5f * owner.density, 0f, 1.5f * owner.density, 0x42000000)
    }
    private val selRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.35f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.BLACK
    }
    private val handleGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.BLACK
    }
    private val handleGlyphActive = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val handleGlyphFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.BLACK
    }
    private val handleGlyphActiveFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val rotateArrowPath = Path()
    private val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * owner.density
        color = 0x99000000.toInt()
    }
    private val eraserFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
    private val previewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * owner.density
        color = 0xFF3D6CF4.toInt()
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val previewFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val tapePreviewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x993D6CF4.toInt() }
    private val laserCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val tmpViewRect = RectF()
    private val tmpPageRect = RectF()
    private val tmpPullRect = RectF()
    private val tmpLinkRect = RectF()
    private val tmpSelRect = RectF()
    private val tmpArcRect = RectF()
    private val tmpHandleRect = RectF()
    private val tmpPt2 = FloatArray(2)
    private var cachedLassoPhase = Float.NaN
    private var cachedLassoDash: DashPathEffect? = null
    private var liftSource: List<PageItem>? = null
    private var liftIds: Set<Long> = emptySet()
    private var liftedItems: List<PageItem> = emptyList()
    private var remainingItems: List<PageItem> = emptyList()
    private val pullPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3D6CF4.toInt() }
    private val pullText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 14f * owner.density
        color = 0xFF5B6475.toInt()
        textAlign = Paint.Align.CENTER
    }
    private val pagePaintBg = Paint().apply { color = 0xFFE9ECF1.toInt() }
    private val pageNumberPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f * owner.density
        textAlign = Paint.Align.CENTER
    }
    private val lasers = ArrayList<LaserStroke>()
    private var antsPhase = 0f
    private var antsAnim: ValueAnimator? = null
    private var selScale = 1f
    private var flashAlpha = 0f
    private val tmpPath = Path()
    private val m = Matrix()

    fun startAnts() {
        // Never restart from phase 0 if already smoothly flowing.
        if (antsAnim?.isRunning == true) return
        antsAnim?.cancel()
        val period = (9f + 6f) * density
        antsAnim = ValueAnimator.ofFloat(0f, period).apply {
            duration = 620L
            interpolator = android.view.animation.LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            addUpdateListener {
                antsPhase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stopAnts() {
        antsAnim?.cancel()
        antsAnim = null
    }

    fun popSelection() {
        ValueAnimator.ofFloat(0.92f, 1f).apply {
            duration = 220
            interpolator = OvershootInterpolator(2f)
            addUpdateListener {
                selScale = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun flashErase() {
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 350
            addUpdateListener {
                flashAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private var morph: List<Pt>? = null
    private var morphT = 0f

    private class FadingEraseGroup(
        val pageIndex: Int,
        val items: List<PageItem>,
        val words: List<FadingErasedWord>,
        val bounds: RectF,
        val startMs: Long,
        val durationMs: Long = 260L,
    )

    private val fadingErases = ArrayList<FadingEraseGroup>()
    private val fadeWordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

    /** Smoothly fades out scribble-erased ink strokes and text words in place over ~260ms. */
    fun fadeOutErased(
        pageIndex: Int,
        items: List<PageItem>,
        words: List<FadingErasedWord>,
    ) {
        if (items.isEmpty() && words.isEmpty()) return
        val union = RectF()
        var first = true
        items.forEach { item ->
            if (first) { union.set(item.bounds); first = false } else union.union(item.bounds)
        }
        words.forEach { w ->
            if (first) { union.set(w.bounds); first = false } else union.union(w.bounds)
        }
        union.inset(-24f, -24f)
        fadingErases += FadingEraseGroup(
            pageIndex = pageIndex,
            items = items,
            words = words,
            bounds = union,
            startMs = SystemClock.uptimeMillis(),
        )
        postInvalidateOnAnimation()
    }

    private fun drawFadingErasedForPage(canvas: Canvas, pageIndex: Int, r: PageRenderer, pageMatrix: Matrix, nowMs: Long): Boolean {
        if (fadingErases.isEmpty()) return false
        var anyActive = false
        val iter = fadingErases.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            val elapsed = nowMs - g.startMs
            if (elapsed >= g.durationMs) {
                iter.remove()
                continue
            }
            anyActive = true
            if (g.pageIndex != pageIndex) continue
            val t = (elapsed.toFloat() / g.durationMs.toFloat()).coerceIn(0f, 1f)
            val easeAlpha = ((1f - t) * (1f - t)).coerceIn(0f, 1f)
            val alphaInt = (easeAlpha * 255f).toInt().coerceIn(0, 255)
            if (alphaInt <= 1) continue
            if (g.items.isNotEmpty()) {
                val saveCount = canvas.saveLayerAlpha(g.bounds, alphaInt)
                r.drawItems(canvas, g.items, pageMatrix)
                canvas.restoreToCount(saveCount)
            }
            if (g.words.isNotEmpty()) {
                for (w in g.words) {
                    applyTextStyle(fadeWordPaint, w.size, w.style)
                    fadeWordPaint.color = w.color
                    fadeWordPaint.alpha = ((Color.alpha(w.color) * easeAlpha)).toInt().coerceIn(0, 255)
                    if (w.rot != 0f) {
                        canvas.save()
                        canvas.rotate(w.rot, w.pivotX, w.pivotY)
                        canvas.drawText(w.text, w.x, w.baselineY, fadeWordPaint)
                        canvas.restore()
                    } else {
                        canvas.drawText(w.text, w.x, w.baselineY, fadeWordPaint)
                    }
                }
            }
        }
        return anyActive
    }

    private class EraseParticle {
        var active: Boolean = false
        var startX: Float = 0f
        var startY: Float = 0f
        var vx: Float = 0f
        var vy: Float = 0f
        var radius: Float = 0f
        var color: Int = 0
        var secondaryColor: Int = 0
    }

    private val particlePool = Array(128) { EraseParticle() }
    private var activeParticleCount = 0
    private var puffs: List<RectF> = emptyList()
    private var puffT = 0f
    private val puffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val puffRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val puffSeeds = FloatArray(64) { kotlin.random.Random(it * 17 + 11).nextFloat() }

    private val luminousAccentGradient = intArrayOf(
        0xFF818CF8.toInt(), // Indigo
        0xFF38BDF8.toInt(), // Sky blue
        0xFFA78BFA.toInt(), // Violet
        0xFFF472B6.toInt(), // Rose
        0xFF34D399.toInt(), // Emerald
    )

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val r0 = ratio.coerceIn(0f, 1f)
        val inv = 1f - r0
        val a = (Color.alpha(c1) * inv + Color.alpha(c2) * r0).toInt().coerceIn(0, 255)
        val r = (Color.red(c1) * inv + Color.red(c2) * r0).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * inv + Color.green(c2) * r0).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * inv + Color.blue(c2) * r0).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    /** Scribble-erase: vibrant gradient particles dispersing from erased ink into theme accents. */
    fun puff(
        rects: List<RectF>,
        strokeColors: List<Int> = emptyList(),
        themeAccent: Int = 0xFF6366F1.toInt(),
    ) {
        if (rects.isEmpty()) return
        puffs = rects
        activeParticleCount = 0

        // Populate pre-allocated particle pool (zero allocations during animation)
        val particlesPerRect = (particlePool.size / rects.size).coerceIn(10, 24)
        for ((rIdx, r) in rects.withIndex()) {
            val rw = r.width().coerceAtLeast(12f * density)
            val rh = r.height().coerceAtLeast(12f * density)
            val baseColor = if (strokeColors.isNotEmpty()) {
                val sc = strokeColors[rIdx % strokeColors.size]
                // If the stroke color is very dark or near black, brighten it slightly for luminous burst
                if (Color.red(sc) < 40 && Color.green(sc) < 40 && Color.blue(sc) < 40) {
                    blendColors(sc, themeAccent, 0.45f)
                } else sc
            } else luminousAccentGradient[rIdx % luminousAccentGradient.size]

            val accent = if (themeAccent != 0) themeAccent else luminousAccentGradient[(rIdx + 1) % luminousAccentGradient.size]

            for (k in 0 until particlesPerRect) {
                if (activeParticleCount >= particlePool.size) break
                val p = particlePool[activeParticleCount++]
                p.active = true
                val s1 = puffSeeds[(k + rIdx * 7) % 64]
                val s2 = puffSeeds[(k * 3 + 13 + rIdx) % 64]
                val s3 = puffSeeds[(k * 5 + 29) % 64]
                val ang = (k.toDouble() * (2.0 * Math.PI / particlesPerRect.toDouble()) + s1 * 0.6)
                val speed = (18f + 38f * s2) * density
                p.startX = r.left + s1 * rw
                p.startY = r.top + s2 * rh
                p.vx = cos(ang).toFloat() * speed
                p.vy = sin(ang).toFloat() * speed
                p.radius = (2.4f + 3.8f * s3) * density
                p.color = baseColor
                p.secondaryColor = blendColors(baseColor, accent, 0.55f + 0.35f * s3)
            }
        }

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 440
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                puffT = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    puffs = emptyList()
                    activeParticleCount = 0
                    invalidate()
                }
            })
            start()
        }
    }

    private fun drawPuffs(canvas: Canvas) {
        if (puffs.isEmpty() || activeParticleCount == 0) return
        val t = puffT
        val ease = 1f - (1f - t) * (1f - t)
        val fade = (1f - t).coerceIn(0f, 1f)

        // Draw soft expanding shockwave rings around erased bounds
        puffs.forEachIndexed { rIdx, r ->
            val cx = r.centerX()
            val cy = r.centerY()
            val span = max(r.width(), r.height()).coerceAtLeast(22f * density)
            val ringRadius = (6f * density) + (span.coerceAtMost(120f * density) * 0.45f) * ease
            val ringColor = if (activeParticleCount > 0) particlePool[(rIdx * 12) % activeParticleCount].secondaryColor else 0xFF818CF8.toInt()
            puffRingPaint.color = ringColor
            puffRingPaint.strokeWidth = 1.6f * density * fade
            puffRingPaint.alpha = (fade * 110f).toInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, ringRadius, puffRingPaint)
        }

        // Draw gradient particles
        for (i in 0 until activeParticleCount) {
            val p = particlePool[i]
            if (!p.active) continue
            val px = p.startX + p.vx * ease
            val py = p.startY + p.vy * ease - (12f * density * ease) // slight upward buoyancy
            val currentRadius = p.radius * (1f - t * 0.42f)
            val currentColor = blendColors(p.color, p.secondaryColor, t)
            puffPaint.color = currentColor
            puffPaint.alpha = (fade * 240f).toInt().coerceIn(0, 255)
            canvas.drawCircle(px, py, currentRadius, puffPaint)
        }
    }

    private val morphMeasure = android.graphics.PathMeasure()
    private val morphSegmentPath = Path()
    private val morphGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF3D6CF4.toInt()
    }
    private var morphAnimator: ValueAnimator? = null

    /** Smooth quadratic contour shared by Lasso, Circle-to-Lasso, and dot-hold morphing so all look identical. */
    private fun buildSmoothContourPath(pts: List<Pt>, out: Path, closeLoop: Boolean) {
        out.reset()
        if (pts.size < 2) return
        var prevX = pts[0].first
        var prevY = pts[0].second
        val firstX = prevX
        val firstY = prevY
        out.moveTo(firstX, firstY)
        for (i in 1 until pts.size) {
            val sx = pts[i].first
            val sy = pts[i].second
            out.quadTo(prevX, prevY, (prevX + sx) * 0.5f, (prevY + sy) * 0.5f)
            prevX = sx
            prevY = sy
        }
        if (closeLoop) {
            out.quadTo(prevX, prevY, firstX, firstY)
            out.close()
        } else {
            out.lineTo(prevX, prevY)
        }
    }

    /**
     * Unified line-appear animation for both Circle-to-Lasso (dot hold) and regular Lasso selection:
     * progressively traces the dashed contour around the loop with a subtle accent sweep, then settles cleanly.
     */
    private val compatLivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var textRevealAnimator: ValueAnimator? = null

    private var revealPage: String? = null
    private var revealItemId: Long? = null
    private var equationInk = emptyList<InkItem>()
    private val equationBounds = RectF()
    private val revealTargetBounds = RectF()
    private var sweep = 0f
    private var fadingSourceInk = false

    // Zero-allocation paints & particle pool for the handwriting convert / math solve shimmer
    private val orangeInk = Paint().apply {
        colorFilter = android.graphics.PorterDuffColorFilter(
            0xFFFF9500.toInt(), android.graphics.PorterDuff.Mode.SRC_IN,
        )
    }
    private val convertInkTint = Paint().apply {
        colorFilter = android.graphics.PorterDuffColorFilter(
            0xFF6366F1.toInt(), android.graphics.PorterDuff.Mode.SRC_IN,
        )
    }
    private val convertGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val convertSparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val convertBeamMatrix = Matrix()
    private val convertBeamRect = RectF()
    private val convertBeamShader = LinearGradient(
        0f, 0f, 1f, 0f,
        intArrayOf(0x00FF9500, 0x38FF9500, 0x88FFD580.toInt(), 0x558B5CF6, 0x006366F1),
        floatArrayOf(0f, 0.25f, 0.52f, 0.78f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val mathBeamShader = LinearGradient(
        0f, 0f, 1f, 0f,
        intArrayOf(0x00FF9500, 0x30FF9500, 0x8CFFBE4F.toInt(), 0x44FF9500, 0x00FF9500),
        floatArrayOf(0f, 0.28f, 0.55f, 0.80f, 1f),
        Shader.TileMode.CLAMP,
    )

    private val sparkMaxCount = 44
    private var sparkCount = 0
    private val sparkX = FloatArray(sparkMaxCount)
    private val sparkY = FloatArray(sparkMaxCount)
    private val sparkTriggerT = FloatArray(sparkMaxCount)
    private val sparkVx = FloatArray(sparkMaxCount)
    private val sparkVy = FloatArray(sparkMaxCount)
    private val sparkRadius = FloatArray(sparkMaxCount)
    private val sparkPhase = FloatArray(sparkMaxCount)
    private val sparkColor = IntArray(sparkMaxCount)
    private val sparkStar = BooleanArray(sparkMaxCount)

    private fun seedConvertSparkles(bounds: RectF, ink: List<InkItem>, isHandwritingConvert: Boolean) {
        sparkCount = 0
        if (bounds.isEmpty || owner.settings.reduceEffects) return
        val w = bounds.width().coerceAtLeast(16f)
        val h = bounds.height().coerceAtLeast(12f)
        val targetCount = ((w / 14f).roundToInt()).coerceIn(14, sparkMaxCount)
        val palette = if (isHandwritingConvert) {
            intArrayOf(0xFFFFB74D.toInt(), 0xFFA78BFA.toInt(), 0xFF60A5FA.toInt(), 0xFFFFF3C4.toInt(), 0xFF34D399.toInt())
        } else {
            intArrayOf(0xFFFF9500.toInt(), 0xFFFFC15E.toInt(), 0xFFFFE0A3.toInt(), 0xFFFF7A00.toInt())
        }
        val scratch = androidx.ink.strokes.StrokeInput()
        var seed = (bounds.left.toBits() * 31) xor (bounds.top.toBits() * 17) xor (ink.size * 131)
        fun nextFloat(): Float {
            seed = seed * 1664525 + 1013904223
            return ((seed ushr 8) and 0xFFFFFF) / 16777216f
        }
        for (i in 0 until targetCount) {
            var px = bounds.left + nextFloat() * w
            var py = bounds.top + nextFloat() * h
            // Anchor most sparkles directly on actual handwritten stroke points for an organic dissolve
            if (ink.isNotEmpty() && i % 4 != 0) {
                val strokeItem = ink[(nextFloat() * ink.size).toInt().coerceIn(0, ink.lastIndex)]
                val inputCount = strokeItem.stroke.inputs.size
                if (inputCount > 0) {
                    val sampleIdx = (nextFloat() * inputCount).toInt().coerceIn(0, inputCount - 1)
                    strokeItem.stroke.inputs.populate(sampleIdx, scratch)
                    px = scratch.x + strokeItem.dx + (nextFloat() - 0.5f) * 6f
                    py = scratch.y + strokeItem.dy + (nextFloat() - 0.5f) * 6f
                }
            }
            val normX = ((px - bounds.left) / w).coerceIn(0f, 1f)
            sparkX[i] = px
            sparkY[i] = py
            sparkTriggerT[i] = (normX * 0.62f + nextFloat() * 0.08f).coerceIn(0.02f, 0.72f)
            sparkVx[i] = (nextFloat() - 0.25f) * (h * 0.26f).coerceIn(8f, 26f)
            sparkVy[i] = -(0.22f + nextFloat() * 0.55f) * (h * 0.42f).coerceIn(12f, 36f)
            sparkRadius[i] = (1.3f + nextFloat() * 2.2f) * (h / 36f).coerceIn(0.7f, 1.5f)
            sparkPhase[i] = nextFloat() * 6.283185f
            sparkColor[i] = palette[(nextFloat() * palette.size).toInt().coerceIn(0, palette.lastIndex)]
            sparkStar[i] = (i % 5 == 0)
        }
        sparkCount = targetCount
    }

    private fun drawStarGlint(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val arm = r * 2.15f
        val inner = r * 0.42f
        tmpPath.reset()
        tmpPath.moveTo(cx, cy - arm)
        tmpPath.lineTo(cx + inner, cy - inner)
        tmpPath.lineTo(cx + arm, cy)
        tmpPath.lineTo(cx + inner, cy + inner)
        tmpPath.lineTo(cx, cy + arm)
        tmpPath.lineTo(cx - inner, cy + inner)
        tmpPath.lineTo(cx - arm, cy)
        tmpPath.lineTo(cx - inner, cy - inner)
        tmpPath.close()
        canvas.drawPath(tmpPath, paint)
    }

    private fun drawTextRevealEffect(canvas: Canvas, r: PageRenderer, m: Matrix) {
        val hasBounds = !equationBounds.isEmpty
        if (!hasBounds) return
        val reduced = owner.settings.reduceEffects
        val t = sweep.coerceIn(0f, 1f)
        val waveT = (t / 0.72f).coerceIn(0f, 1f)
        val easedWave = 1f - (1f - waveT) * (1f - waveT)
        val edgeX = equationBounds.left + equationBounds.width() * easedWave
        val revealAlphaVal = revealItemId?.let(r.textRevealAlpha::get) ?: 255
        val remaining = (255 - revealAlphaVal).coerceIn(0, 255)

        val save = canvas.save()
        if (fadingSourceInk) {
            // Unconverted right side fades out smoothly as the luminous wave crosses it
            val undissolvedSave = canvas.save()
            val tailFadeStart = (edgeX - equationBounds.width() * 0.14f).coerceAtLeast(equationBounds.left - 8f)
            canvas.clipRect(
                tailFadeStart,
                equationBounds.top - 12f,
                equationBounds.right + 12f,
                equationBounds.bottom + 12f,
            )
            val sourceAlpha = ((1f - (t - 0.18f).coerceAtLeast(0f) / 0.62f).coerceIn(0f, 1f) * 255f).roundToInt()
            if (sourceAlpha > 4) {
                val sourceLayer = canvas.saveLayerAlpha(equationBounds, sourceAlpha)
                r.drawItems(canvas, equationInk, m)
                canvas.restoreToCount(sourceLayer)
            }
            canvas.restoreToCount(undissolvedSave)

            // Active shimmering ink crest along the sweep band
            val bandW = (equationBounds.width() * 0.34f).coerceIn(28f, 140f)
            val bandLeft = (edgeX - bandW).coerceAtLeast(equationBounds.left - 8f)
            val bandRight = (edgeX + bandW * 0.35f).coerceAtMost(equationBounds.right + 8f)
            if (bandRight > bandLeft && remaining > 4) {
                val bandSave = canvas.save()
                canvas.clipRect(bandLeft, equationBounds.top - 12f, bandRight, equationBounds.bottom + 12f)
                convertInkTint.alpha = (remaining * 0.92f).roundToInt().coerceIn(0, 255)
                val tintLayer = canvas.saveLayer(equationBounds, convertInkTint)
                r.drawItems(canvas, equationInk, m)
                canvas.restoreToCount(tintLayer)
                canvas.restoreToCount(bandSave)
            }
        } else {
            // Math equation ink: warm Apple-Notes orange sweep over the handwritten equation
            val clipSave = canvas.save()
            canvas.clipRect(equationBounds.left - 6f, equationBounds.top - 6f, edgeX, equationBounds.bottom + 6f)
            val glowAlpha = if (t < 0.72f) 245 else ((1f - (t - 0.72f) / 0.28f).coerceIn(0f, 1f) * 245f).roundToInt()
            if (glowAlpha > 4) {
                orangeInk.alpha = glowAlpha
                val orangeLayer = canvas.saveLayer(equationBounds, orangeInk)
                r.drawItems(canvas, equationInk, m)
                canvas.restoreToCount(orangeLayer)
            }
            canvas.restoreToCount(clipSave)
        }

        // Luminous feathered sweep beam + shimmering micro-sparkles (skipped in reduced motion/effects)
        if (!reduced) {
            val beamW = (equationBounds.width() * 0.32f).coerceIn(32f, 132f)
            val padY = (equationBounds.height() * 0.22f).coerceIn(6f, 22f)
            val beamAlpha = when {
                t < 0.10f -> t / 0.10f
                t > 0.72f -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }
            if (beamAlpha > 0.02f) {
                val bx = edgeX - beamW * 0.55f
                convertBeamRect.set(
                    bx,
                    equationBounds.top - padY,
                    bx + beamW,
                    equationBounds.bottom + padY,
                )
                convertBeamMatrix.reset()
                convertBeamMatrix.setScale(beamW, 1f)
                convertBeamMatrix.postTranslate(bx, 0f)
                val shader = if (fadingSourceInk) convertBeamShader else mathBeamShader
                shader.setLocalMatrix(convertBeamMatrix)
                convertGlowPaint.shader = shader
                convertGlowPaint.alpha = (beamAlpha * if (fadingSourceInk) 185f else 155f).roundToInt().coerceIn(0, 255)
                val corner = (convertBeamRect.height() * 0.38f).coerceAtMost(28f)
                canvas.drawRoundRect(convertBeamRect, corner, corner, convertGlowPaint)
                convertGlowPaint.shader = null
            }

            // Pooled micro-sparkle particles emerging along the converting ink
            for (i in 0 until sparkCount) {
                val localT = (t - sparkTriggerT[i]) / 0.38f
                if (localT <= 0f || localT >= 1f) continue
                val easeOut = 1f - (1f - localT) * (1f - localT)
                val px = sparkX[i] + sparkVx[i] * easeOut
                val py = sparkY[i] + sparkVy[i] * easeOut
                val twinkle = 0.65f + 0.35f * sin(localT * 11f + sparkPhase[i])
                val env = if (localT < 0.22f) localT / 0.22f else ((1f - localT) / 0.78f)
                val alpha = (env * twinkle * 235f).roundToInt().coerceIn(0, 255)
                if (alpha <= 4) continue
                val rad = sparkRadius[i] * (0.55f + 0.55f * (1f - localT * 0.45f))
                convertSparkPaint.color = sparkColor[i]
                convertSparkPaint.alpha = alpha
                if (sparkStar[i]) {
                    drawStarGlint(canvas, px, py, rad, convertSparkPaint)
                } else {
                    canvas.drawCircle(px, py, rad, convertSparkPaint)
                }
            }
        }
        canvas.restoreToCount(save)
    }

    /** Luminous sweep + sparkle reveal for handwriting-to-text conversion and Write-to-Math answers. */
    fun playTextReveal(itemId: Long, totalChars: Int, convertedInk: List<InkItem>): Boolean {
        if (totalChars <= 0) return false
        val r = owner.renderer ?: return false
        val page = owner.pages.firstOrNull { p -> p.items.any { it.id == itemId } } ?: return false
        val answer = page.items.firstOrNull { it.id == itemId } as? TextItem ?: return false
        textRevealAnimator?.cancel()
        val sources = answer.equationInkIds.toHashSet()
        equationInk = if (sources.isEmpty()) convertedInk else
            page.items.filterIsInstance<InkItem>().filter { it.id in sources }
        revealPage = page.id
        revealItemId = itemId
        revealTargetBounds.set(answer.bounds)
        equationBounds.setEmpty()
        equationInk.forEach { equationBounds.union(it.bounds) }
        val hasInk = equationInk.isNotEmpty()
        val converted = convertedInk.isNotEmpty()
        fadingSourceInk = converted
        sweep = 0f
        seedConvertSparkles(
            bounds = if (hasInk) equationBounds else revealTargetBounds,
            ink = equationInk,
            isHandwritingConvert = converted,
        )
        r.textRevealAlpha[itemId] = 0
        r.textRevealProgress[itemId] = 0f
        invalidate()
        val reduced = owner.settings.reduceEffects
        textRevealAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = when {
                reduced -> 120L
                converted -> (360L + 10L * convertedInk.size).coerceAtMost(540L)
                hasInk -> (340L + 14L * sources.size).coerceAtMost(700L)
                else -> 220L
            }
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { anim ->
                sweep = anim.animatedValue as Float
                val revealAt = when {
                    reduced -> 0f
                    converted -> 0.22f
                    else -> 0.48f
                }
                val shown = if (hasInk && !reduced) {
                    ((sweep - revealAt) / (1f - revealAt)).coerceIn(0f, 1f)
                } else {
                    sweep
                }
                val eased = shown * shown * (3f - 2f * shown)
                r.textRevealAlpha[itemId] = (255 * eased).roundToInt()
                r.textRevealProgress[itemId] = if (reduced) 1f else shown
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    revealPage = null
                    revealItemId = null
                    equationInk = emptyList()
                    fadingSourceInk = false
                    sparkCount = 0
                    r.textRevealAlpha.remove(itemId)
                    r.textRevealProgress.remove(itemId)
                    textRevealAnimator = null
                    invalidate()
                }
                override fun onAnimationCancel(animation: Animator) {
                    revealPage = null
                    revealItemId = null
                    equationInk = emptyList()
                    fadingSourceInk = false
                    sparkCount = 0
                    r.textRevealAlpha.remove(itemId)
                    r.textRevealProgress.remove(itemId)
                    textRevealAnimator = null
                }
            })
            start()
        }
        return true
    }

    override fun onDetachedFromWindow() {
        textRevealAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    fun playLassoMorph(screen: List<Pt>, onDone: () -> Unit) {
        morphAnimator?.cancel()
        morph = screen
        morphT = 0f
        morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                morphT = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    morph = null
                    morphAnimator = null
                    invalidate()
                    onDone()
                }
            })
            start()
        }
    }

    fun drawMorph(canvas: Canvas) {
        val pts = morph ?: return
        if (pts.size < 2) return
        buildSmoothContourPath(pts, tmpPath, closeLoop = true)
        val t = morphT.coerceIn(0f, 1f)
        // Soft fill fades in smoothly as the dashed line finishes tracing the loop
        lassoFill.alpha = (0x0E * t).toInt().coerceIn(0, 0x18)
        canvas.drawPath(tmpPath, lassoFill)

        // Progressive line-appear trace along the contour perimeter
        morphMeasure.setPath(tmpPath, false)
        val totalLen = morphMeasure.length
        if (totalLen > 1f) {
            morphSegmentPath.reset()
            morphMeasure.getSegment(0f, totalLen * t, morphSegmentPath, true)
            // Subtle luminous leading glow that fades out as the dashed contour locks in
            val glowFade = (1f - t).coerceIn(0f, 1f)
            if (glowFade > 0.04f) {
                morphGlowPaint.strokeWidth = (4.8f * density) * (0.65f + 0.35f * glowFade)
                morphGlowPaint.alpha = (glowFade * 115f).toInt()
                canvas.drawPath(morphSegmentPath, morphGlowPaint)
            }
            drawDashedLasso(canvas, morphSegmentPath)
        } else {
            drawDashedLasso(canvas, tmpPath)
        }
        lassoFill.alpha = 0x0E
    }

    fun laserBegin(p: Pt, color: Int = 0xFFFF1744.toInt()) {
        lasers += LaserStroke(arrayListOf(p), color = color)
        invalidate()
    }

    fun laserAdd(p: Pt) {
        lasers.lastOrNull()?.pts?.add(p)
        invalidate()
    }

    fun laserEnd(): List<Pt>? {
        val s = lasers.lastOrNull() ?: return null
        s.end = SystemClock.uptimeMillis()
        invalidate()
        return s.pts
    }

    fun laserDropLast() {
        if (lasers.isNotEmpty()) lasers.removeAt(lasers.size - 1)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val r = owner.renderer ?: return
        val desk = owner.deskArgb()
        val transparentDarkDesk = owner.darkUi &&
            !owner.settings.reduceEffects &&
            owner.settings.deskColor == com.pronotes.app.data.DeskColor.AUTO
        if (!transparentDarkDesk) {
            pagePaintBg.color = desk
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), pagePaintBg)
        }
        r.paperColor = owner.settings.paperTint.argb
        r.highlighterBehind = owner.settings.highlighterBehind
        pageNumberPaint.color = if (transparentDarkDesk || Color.luminance(desk) < 0.4f) 0xFFB0B6C0.toInt() else 0xFF7B8391.toInt()
        val viewMargin = 36f * density
        tmpViewRect.set(-viewMargin, -viewMargin, width.toFloat() + viewMargin, height.toFloat() + viewMargin)
        val active = owner.host.activeHighlight()
        val loaderPhase = ((SystemClock.uptimeMillis() % 1200L) / 1200f)
        var anyPdfLoading = false
        val lift = owner.liveMatrix?.takeIf {
            owner.mode == NoteCanvasView.Mode.MOVE && owner.grab == NoteCanvasView.Grab.MOVE && !it.isIdentity
        }
        val sourceItems = lift?.let { owner.pages.getOrNull(owner.selectionPage)?.items }
        if (sourceItems != null && (sourceItems !== liftSource || owner.selection != liftIds)) {
            liftSource = sourceItems
            liftIds = owner.selection
            val (selected, remaining) = sourceItems.partition { it.id in liftIds }
            liftedItems = selected
            remainingItems = remaining
        } else if (sourceItems == null && liftSource != null) {
            liftSource = null
            liftIds = emptySet()
            liftedItems = emptyList()
            remainingItems = emptyList()
        }
        owner.visiblePageRange().forEach { i ->
            val p = owner.pages[i]
            tmpPageRect.set(0f, 0f, p.width, p.height)
            owner.pageMatrix(i, m).mapRect(tmpPageRect)
            if (!p.isWhiteboard && !RectF.intersects(tmpPageRect, tmpViewRect)) return@forEach
            if (p.isWhiteboard && i != owner.currentIndex && !RectF.intersects(tmpPageRect, tmpViewRect)) return@forEach
            r.darkPdf = owner.settings.darkPdf
            if (p.isWhiteboard) {
                r.drawInfiniteBackdrop(canvas, m, width.toFloat(), height.toFloat(), p)
            }
            canvas.save()
            canvas.concat(m)
            val pdf = if (p.pdfPage >= 0) owner.host.pdfBitmap(p, (p.width * owner.scale).toInt()) { postInvalidate() } else null
            if (p.pdfPage >= 0 && pdf == null) anyPdfLoading = true
            if (!p.isWhiteboard) {
                r.drawPaper(canvas, p, pdf, shadow = true, loaderPhase = loaderPhase)
                owner.host.pdfDetail(i)?.let { d -> r.drawPdfDetail(canvas, d.bmp, d.region) }
            }
            val hl = owner.host.highlights(i)
            if (hl.isNotEmpty()) r.drawHighlights(canvas, hl, active?.takeIf { it.first == i }?.second)
            val tsel = owner.host.textSelection(i)
            if (tsel.isNotEmpty()) {
                val clip = canvas.clipBounds
                val cull = !clip.isEmpty
                val cl = clip.left.toFloat() - 24f; val ct = clip.top.toFloat() - 24f
                val cr = clip.right.toFloat() + 24f; val cb = clip.bottom.toFloat() + 24f
                for (tr in tsel) {
                    if (cull && (tr.right < cl || tr.left > cr || tr.bottom < ct || tr.top > cb)) continue
                    canvas.drawRoundRect(tr, 4f, 4f, textSelPaint)
                }
            }
            when {
                p.id == revealPage && owner.liveMatrix == null -> r.drawItems(canvas, p.items, m)
                i != owner.selectionPage || owner.liveMatrix == null -> r.drawPageItemsCached(canvas, p, p.items, m)
                sourceItems != null -> r.drawPageItemsCached(canvas, p, remainingItems, m)
                else -> r.drawItems(canvas, p.items, m, transform = owner.liveMatrix, transformIds = owner.selection)
            }
            owner.compatLiveStroke?.takeIf { it.pageIndex == i }?.draw(canvas, compatLivePaint)
            if (p.id == revealPage && equationInk.isNotEmpty() && p.items.any { it.id == revealItemId }) {
                drawTextRevealEffect(canvas, r, m)
            }
            if (owner.readAloudState.active && owner.readAloudState.pageIndex == i) {
                drawReadAloudHighlight(canvas, i, p, SystemClock.uptimeMillis())
            }
            if (fadingErases.isNotEmpty()) {
                if (drawFadingErasedForPage(canvas, i, r, m, SystemClock.uptimeMillis())) {
                    postInvalidateOnAnimation()
                }
            }
            tapePreview?.takeIf { i == owner.activePage }?.let { canvas.drawRoundRect(it, 6f, 6f, tapePreviewPaint) }
            tapeFree?.takeIf { i == owner.activePage && it.size > 1 }?.let { pts ->
                tmpPath.reset()
                pts.forEachIndexed { k, (x, y) -> if (k == 0) tmpPath.moveTo(x, y) else tmpPath.lineTo(x, y) }
                tapePreviewPaint.style = Paint.Style.STROKE
                tapePreviewPaint.strokeWidth = 46f
                tapePreviewPaint.strokeJoin = Paint.Join.ROUND
                canvas.drawPath(tmpPath, tapePreviewPaint)
                tapePreviewPaint.style = Paint.Style.FILL
            }
            shapePreview?.takeIf { i == owner.activePage && it.isNotEmpty() }?.let { lines ->
                val previewTool = if (owner.mode == NoteCanvasView.Mode.HOLD_SHAPE_ADJUST) owner.holdShapeBrushTool else Tool.SHAPE
                val shapeBrush = owner.host.brush(previewTool)
                val fillable = if (owner.mode == NoteCanvasView.Mode.HOLD_SHAPE_ADJUST) owner.holdShapeFillable else owner.host.shapeKind().closed
                val fill = if (fillable) owner.host.shapeFill() else null
                if (fill != null) {
                    val outline = lines.first()
                    if (outline.size > 2) {
                        tmpPath.reset()
                        outline.forEachIndexed { k, (x, y) -> if (k == 0) tmpPath.moveTo(x, y) else tmpPath.lineTo(x, y) }
                        tmpPath.close()
                        previewFillPaint.color = fill
                        canvas.drawPath(tmpPath, previewFillPaint)
                    }
                }
                previewPaint.color = shapeBrush.colorIntArgb
                previewPaint.strokeWidth = max(shapeBrush.size, 2f * density / owner.scale.coerceAtLeast(0.25f))
                lines.forEach { line ->
                    if (line.size > 1) {
                        tmpPath.reset()
                        line.forEachIndexed { k, (x, y) -> if (k == 0) tmpPath.moveTo(x, y) else tmpPath.lineTo(x, y) }
                        canvas.drawPath(tmpPath, previewPaint)
                    }
                }
            }
            writeBoxPreview?.takeIf { i == owner.activePage }?.let { wb ->
                canvas.drawRoundRect(wb, 12f, 12f, linkBoxFill)
                canvas.drawRoundRect(wb, 12f, 12f, selPaint)
            }
            canvas.restore()
            if (!p.isWhiteboard && owner.settings.pageNumbers && owner.pages.size > 1) {
                canvas.drawText("${i + 1}", tmpPageRect.centerX(), tmpPageRect.bottom + 18f * density, pageNumberPaint)
            }
        }

        if (lift != null && sourceItems != null) {
            canvas.save()
            canvas.concat(owner.pageMatrix(owner.selectionPage, m))
            r.drawItems(canvas, liftedItems, m, transform = lift, transformIds = liftIds)
            canvas.restore()
        }
        drawLinks(canvas)
        drawPuffs(canvas)
        drawPull(canvas)
        drawSelection(canvas)
        lasso?.let { drawLasso(canvas, it) }
        drawMorph(canvas)
        drawArmedRawLoopHighlight(canvas)
        (eraserAt ?: hoverAt)?.let { (x, y) ->
            val rad = owner.host.eraserRadius()
            canvas.drawCircle(x, y, rad, eraserFill)
            canvas.drawCircle(x, y, rad, eraserPaint)
        }
        drawLaser(canvas)
        hoverDot?.let { (x, y, cs) ->
            val customBmp = customHoverBitmap()
            if (customBmp != null && !customBmp.isRecycled) {
                val half = (owner.settings.hoverIconSizeDp.coerceIn(14f, 64f) * density) / 2f
                hoverDestRect.set(x - half, y - half, x + half, y + half)
                canvas.drawBitmap(customBmp, null, hoverDestRect, hoverBmpPaint)
            } else {
                val rad = (cs.second / 2f).coerceIn(2f * density, 40f * density)
                hoverPaint.color = (cs.first and 0x00FFFFFF) or (0x99 shl 24)
                canvas.drawCircle(x, y, rad, hoverPaint)
                canvas.drawCircle(x, y, rad + 1.5f * density, hoverRing)
            }
        }
        if (flashAlpha > 0f) canvas.drawColor(Color.argb((flashAlpha * 40).toInt(), 61, 108, 244))
        if (anyPdfLoading) postInvalidateDelayed(33L)
    }

    private fun drawPull(canvas: Canvas) {
        if (owner.pull <= 0f || owner.pages.isEmpty()) return
        val progress = (owner.pull / owner.pullTrigger).coerceIn(0f, 1f)
        val vertical = owner.settings.scroll == ScrollDirection.VERTICAL
        val last = owner.pages.size - 1
        tmpPullRect.set(0f, 0f, owner.pages[last].width, owner.pages[last].height)
        owner.pageMatrix(last, m).mapRect(tmpPullRect)
        val cx = if (vertical) width / 2f else tmpPullRect.right + owner.pull / 2f
        val cy = if (vertical) tmpPullRect.bottom + owner.pull / 2f else height / 2f
        val rad = 22f * density * (0.6f + 0.4f * progress)
        pullPaint.alpha = (90 + 165 * progress).toInt()
        canvas.drawCircle(cx, cy, rad, pullPaint)
        val arm = rad * 0.45f
        handleFill.strokeWidth = 3f * density
        canvas.save()
        canvas.rotate(progress * 180f, cx, cy)
        canvas.drawLine(cx - arm, cy, cx + arm, cy, handleFill.apply { style = Paint.Style.STROKE })
        canvas.drawLine(cx, cy - arm, cx, cy + arm, handleFill)
        canvas.restore()
        handleFill.style = Paint.Style.FILL
        val label = context.getString(if (progress >= 1f) R.string.release_to_add_page else R.string.pull_to_add_page)
        canvas.drawText(label, cx, cy + rad + 22f * density, pullText)
    }

    private val outlinePath = Path()
    private val textSelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x553D6CF4 }
    private val linkFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3D6CF4.toInt()
        setShadowLayer(6f, 0f, 2f, 0x40000000)
    }
    private val linkGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = 1.8f * owner.density
        strokeCap = Paint.Cap.ROUND
    }
    private val linkBoxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0D2563EB }
    private val linkUnderlineGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5.5f * owner.density
        strokeCap = Paint.Cap.ROUND
    }
    private val linkUnderlineStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.35f * owner.density
        strokeCap = Paint.Cap.ROUND
    }
    private val linkRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFF3D6CF4.toInt()
        strokeWidth = 3f * owner.density
    }

    // Animated on-screen Read Aloud line & active-word highlight state
    private val readLineFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2B3D6CF4 }
    private val readLineBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3B82F6.toInt() }
    private val readWordSweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x4E60A5FA }
    private val readUnderlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0xCC3B82F6.toInt()
    }
    private var readAnimRect: RectF? = null
    private var readAnimPage: Int = -1
    private var readCachedKey: String = ""
    private var readCachedRects: List<RectF> = emptyList()

    private fun resolveReadAloudLineRects(pageIndex: Int, page: Page, st: ReadAloudCanvasState): List<RectF> {
        val key = "$pageIndex:${st.sentenceIndex}:${st.sentence.hashCode()}"
        if (key == readCachedKey && readCachedRects.isNotEmpty()) return readCachedRects

        // 1) Exact PDF text line bounds (when reading a PDF page)
        val pdfRects = owner.host.readAloudLineRects(pageIndex, st.sentence)
        if (pdfRects.isNotEmpty()) {
            readCachedKey = key
            readCachedRects = pdfRects
            return pdfRects
        }

        // 2) Match TextItem or StickyItem on the page
        val needle = st.sentence.trim().replace(Regex("\\s+"), " ").lowercase()
        val probe = needle.split(' ').take(5).joinToString(" ").take(36)
        if (probe.length >= 3) {
            for (item in page.items) {
                when (item) {
                    is TextItem -> {
                        val hay = item.text.replace(Regex("\\s+"), " ").lowercase()
                        val idx = hay.indexOf(probe)
                        if (idx >= 0) {
                            val b = item.bounds
                            val ratio = (idx.toFloat() / hay.length.coerceAtLeast(1)).coerceIn(0f, 0.9f)
                            val lineH = (item.size * 1.32f).coerceIn(24f, b.height().coerceAtLeast(28f))
                            val topY = (b.top + ratio * (b.height() - lineH).coerceAtLeast(0f)).coerceIn(b.top, (b.bottom - lineH).coerceAtLeast(b.top))
                            val rect = RectF(b.left - 6f, topY - 3f, b.right + 6f, topY + lineH + 3f)
                            readCachedKey = key
                            readCachedRects = listOf(rect)
                            return readCachedRects
                        }
                    }
                    is StickyItem -> {
                        if (item.collapsed) continue
                        val hay = item.activePageText().replace(Regex("\\s+"), " ").lowercase()
                        val idx = hay.indexOf(probe)
                        if (idx >= 0) {
                            val b = item.raw
                            val barH = minOf(b.height(), 36f)
                            val bodyH = (b.height() - barH - StickyHitZones.FOOTER_HEIGHT - 12f).coerceAtLeast(24f)
                            val ratio = (idx.toFloat() / hay.length.coerceAtLeast(1)).coerceIn(0f, 0.88f)
                            val lineH = (item.fontSize * 1.38f).coerceIn(22f, bodyH)
                            val topY = b.top + barH + 6f + ratio * (bodyH - lineH).coerceAtLeast(0f)
                            val rect = RectF(b.left + 10f, topY, b.right - 10f, topY + lineH)
                            readCachedKey = key
                            readCachedRects = listOf(rect)
                            return readCachedRects
                        }
                    }
                    else -> Unit
                }
            }
        }

        // 3) Smooth vertical reading band proportional to sentence progress across the page
        val total = st.totalSentences.coerceAtLeast(1)
        val frac = (st.sentenceIndex.toFloat() / total.toFloat()).coerceIn(0f, 0.94f)
        val marginX = page.width * 0.08f
        val topMargin = page.height * 0.09f
        val usableH = (page.height * 0.80f).coerceAtLeast(120f)
        val bandH = (usableH / total.coerceIn(6, 22)).coerceIn(28f, 52f)
        val y = topMargin + frac * (usableH - bandH).coerceAtLeast(0f)
        val fallback = listOf(RectF(marginX, y, page.width - marginX, y + bandH))
        readCachedKey = key
        readCachedRects = fallback
        return fallback
    }

    private fun drawReadAloudHighlight(canvas: Canvas, pageIndex: Int, page: Page, nowMs: Long) {
        val st = owner.readAloudState
        if (!st.active || st.pageIndex != pageIndex) return
        val targets = resolveReadAloudLineRects(pageIndex, page, st)
        if (targets.isEmpty()) return

        val primary = RectF(targets.first()).apply { inset(-6f, -4f) }
        val existingAnim = if (readAnimPage == pageIndex) readAnimRect else null
        val currentAnim = existingAnim ?: RectF(primary).also {
            readAnimRect = it
            readAnimPage = pageIndex
        }

        // Smooth glide animation from previous line to current line
        val lerp = 0.24f
        currentAnim.left += (primary.left - currentAnim.left) * lerp
        currentAnim.top += (primary.top - currentAnim.top) * lerp
        currentAnim.right += (primary.right - currentAnim.right) * lerp
        currentAnim.bottom += (primary.bottom - currentAnim.bottom) * lerp

        val pulse = if (st.isPlaying) (0.78f + 0.22f * kotlin.math.sin(nowMs / 240.0).toFloat()) else 0.72f
        val cornerR = (currentAnim.height() * 0.26f).coerceIn(6f, 14f)

        // Draw any additional wrapped lines of the same sentence softly
        for (idx in 1 until targets.size) {
            val extra = RectF(targets[idx]).apply { inset(-5f, -3f) }
            readLineFillPaint.alpha = (34 * pulse).toInt().coerceIn(20, 56)
            canvas.drawRoundRect(extra, cornerR, cornerR, readLineFillPaint)
        }

        // Primary animated line glow highlight
        readLineFillPaint.alpha = (46 * pulse).toInt().coerceIn(26, 72)
        canvas.drawRoundRect(currentAnim, cornerR, cornerR, readLineFillPaint)

        // Active word sweep pill interpolated across the active line
        val sentenceLen = st.sentence.length.coerceAtLeast(1)
        val startFrac = (st.wordStart.toFloat() / sentenceLen).coerceIn(0f, 0.92f)
        val endFrac = (st.wordEnd.toFloat() / sentenceLen).coerceIn((startFrac + 0.08f).coerceAtMost(1f), 1f)
        val lineW = currentAnim.width().coerceAtLeast(24f)
        val wordLeft = currentAnim.left + lineW * startFrac
        val wordRight = (currentAnim.left + lineW * endFrac).coerceAtLeast(wordLeft + 22f).coerceAtMost(currentAnim.right)
        readWordSweepPaint.alpha = (84 * pulse).toInt().coerceIn(48, 120)
        canvas.drawRoundRect(
            wordLeft,
            currentAnim.top + 1.5f,
            wordRight,
            currentAnim.bottom - 1.5f,
            cornerR * 0.8f,
            cornerR * 0.8f,
            readWordSweepPaint,
        )

        // Crisp glowing underline directly beneath the spoken word
        readUnderlinePaint.strokeWidth = (3.0f / owner.scale.coerceAtLeast(0.4f)).coerceIn(2.2f, 5.5f)
        readUnderlinePaint.alpha = (210 * pulse).toInt().coerceIn(130, 240)
        canvas.drawLine(wordLeft + 2f, currentAnim.bottom + 1.5f, wordRight - 2f, currentAnim.bottom + 1.5f, readUnderlinePaint)

        // Left active reading rail indicator
        val barW = (4.5f / owner.scale.coerceAtLeast(0.4f)).coerceIn(3.5f, 7.5f)
        readLineBarPaint.alpha = (230 * pulse).toInt().coerceIn(150, 255)
        canvas.drawRoundRect(
            currentAnim.left - barW - 3f,
            currentAnim.top + 2f,
            currentAnim.left - 3f,
            currentAnim.bottom - 2f,
            barW / 2f,
            barW / 2f,
            readLineBarPaint,
        )

        val stillMoving = kotlin.math.abs(primary.top - currentAnim.top) > 0.6f ||
            kotlin.math.abs(primary.left - currentAnim.left) > 0.6f ||
            kotlin.math.abs(primary.bottom - currentAnim.bottom) > 0.6f
        if (st.isPlaying || stillMoving) {
            postInvalidateOnAnimation()
        }
    }

    private fun drawLinks(canvas: Canvas) {
        val ends = owner.host.linkEnds()
        if (ends.isEmpty() && owner.linkFlash == null) return
        val visRange = owner.visiblePageRange()
        val a = tmpPt2
        for (e in ends) {
            if (e.page !in visRange || e.page !in owner.pages.indices) continue
            val isWeb = !e.url.isNullOrBlank()
            val accent = if (isWeb) 0xFF2563EB.toInt() else 0xFF4F46E5.toInt()
            val pageMat = owner.pageMatrix(e.page, m)
            val box = e.box
            if (box != null) {
                tmpLinkRect.set(box)
                pageMat.mapRect(tmpLinkRect)
                if (!RectF.intersects(tmpLinkRect, tmpViewRect)) continue

                // Subtle soft tint behind linked content + crisp styled colored underline beneath it
                linkBoxFill.color = (accent and 0x00FFFFFF) or (0x0E shl 24)
                canvas.drawRoundRect(tmpLinkRect, 6f * density, 6f * density, linkBoxFill)

                val underlineY = tmpLinkRect.bottom + 2.5f * density
                val ulLeft = tmpLinkRect.left + 1f * density
                val ulRight = tmpLinkRect.right - 1f * density
                linkUnderlineGlow.color = (accent and 0x00FFFFFF) or (0x34 shl 24)
                canvas.drawLine(ulLeft, underlineY, ulRight, underlineY, linkUnderlineGlow)
                linkUnderlineStroke.color = accent
                canvas.drawLine(ulLeft, underlineY, ulRight, underlineY, linkUnderlineStroke)

                // Compact inline link badge neatly tucked at the end of the underline
                val badgeR = 7.5f * density
                val bx = tmpLinkRect.right + badgeR + 2f * density
                val by = underlineY
                linkFill.color = accent
                canvas.drawCircle(bx, by, badgeR, linkFill)
                canvas.save()
                canvas.rotate(-45f, bx, by)
                val w = 2.7f * density
                val h = 1.65f * density
                linkGlyph.strokeWidth = 1.35f * density
                canvas.drawRoundRect(bx - w - 0.8f * density, by - h, bx + 0.8f * density, by + h, h, h, linkGlyph)
                canvas.drawRoundRect(bx - 0.8f * density, by - h, bx + w + 0.8f * density, by + h, h, h, linkGlyph)
                canvas.restore()
            } else {
                val r = 10.5f * density
                a[0] = e.x
                a[1] = e.y
                pageMat.mapPoints(a)
                if (a[0] < -r || a[1] < -r || a[0] > width + r || a[1] > height + r) continue
                linkFill.color = accent
                canvas.drawCircle(a[0], a[1], r, linkFill)
                canvas.save()
                canvas.rotate(-45f, a[0], a[1])
                val w = 3.8f * density
                val h = 2.3f * density
                linkGlyph.strokeWidth = 1.7f * density
                canvas.drawRoundRect(a[0] - w - 1.0f * density, a[1] - h, a[0] + 1.0f * density, a[1] + h, h, h, linkGlyph)
                canvas.drawRoundRect(a[0] - 1.0f * density, a[1] - h, a[0] + w + 1.0f * density, a[1] + h, h, h, linkGlyph)
                canvas.restore()
            }
        }
        val f = owner.linkFlash ?: return
        val age = SystemClock.uptimeMillis() - owner.linkFlashAt
        if (age > 1400 || f.first !in owner.pages.indices) {
            owner.linkFlash = null
            return
        }
        a[0] = f.second
        a[1] = f.third
        owner.pageMatrix(f.first, m).mapPoints(a)
        val t = (age % 700) / 700f
        linkRing.alpha = ((1f - t) * 255).toInt()
        canvas.drawCircle(a[0], a[1], (14f + 26f * t) * density, linkRing)
        postInvalidateOnAnimation()
    }

    private val circleGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6.5f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0x5538BDF8
    }
    private val circleRibbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF3B82F6.toInt()
    }
    private val circleFillTint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x123B82F6
    }
    private val circleGlowRect = RectF()
    private val circleMappedPts = ArrayList<Pt>()
    private val circleMeasure = android.graphics.PathMeasure()
    private val circleSegPath = Path()

    /** Subtle Circle-to-Search progress sweep drawn ONLY while holding any part of a raw closed shape (zero blue dot). */
    private fun drawArmedRawLoopHighlight(canvas: Canvas) {
        val armed = owner.circleDetector.state as? CircleDetector.State.HoldArmed ?: return
        val pc = armed.candidate
        if (pc.loop.size < 3 || pc.page !in owner.pages.indices) return
        val ageNow = SystemClock.uptimeMillis()
        val prog = ((ageNow - armed.armedAtMs).toFloat() / owner.gestureConfig.circleHoldDelayMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        owner.pageMatrix(pc.page, m)
        circleMappedPts.clear()
        val pt = tmpPt2
        for (i in pc.loop.indices) {
            pt[0] = pc.loop[i].first
            pt[1] = pc.loop[i].second
            m.mapPoints(pt)
            circleMappedPts += pt[0] to pt[1]
        }
        buildSmoothContourPath(circleMappedPts, tmpPath, closeLoop = true)
        tmpPath.computeBounds(circleGlowRect, true)
        circleFillTint.alpha = (10 + 18 * prog).toInt()
        canvas.drawPath(tmpPath, circleFillTint)
        circleMeasure.setPath(tmpPath, false)
        val total = circleMeasure.length
        if (total > 1f) {
            circleSegPath.reset()
            circleMeasure.getSegment(0f, (total * prog).coerceAtLeast(1f), circleSegPath, true)
            circleGlowPaint.shader = android.graphics.SweepGradient(
                circleGlowRect.centerX(),
                circleGlowRect.centerY(),
                intArrayOf(0x44000000, 0x4427272A, 0x4452525B, 0x44000000, 0x44000000),
                null,
            )
            circleRibbonPaint.shader = android.graphics.SweepGradient(
                circleGlowRect.centerX(),
                circleGlowRect.centerY(),
                intArrayOf(0xFF000000.toInt(), 0xFF27272A.toInt(), 0xFF52525B.toInt(), 0xFF18181B.toInt(), 0xFF000000.toInt()),
                null,
            )
            canvas.drawPath(circleSegPath, circleGlowPaint)
            canvas.drawPath(circleSegPath, circleRibbonPaint)
        }
        postInvalidateOnAnimation()
    }

    private val outlineMatrix = Matrix()

    private fun drawSelection(canvas: Canvas) {
        if (owner.selection.isEmpty()) return
        // While progressive line-appear morph is playing, let drawMorph own the contour so there's no double-draw
        if (morph == null) {
            val outline = owner.selectionOutline
            if (outline != null && outline.size >= 3) {
                owner.pageMatrix(owner.selectionPage, outlineMatrix)
                owner.liveMatrix?.let { outlineMatrix.preConcat(it) }
                val mapped = ArrayList<Pt>(outline.size)
                val pt = tmpPt2
                for (i in outline.indices) {
                    pt[0] = outline[i].first
                    pt[1] = outline[i].second
                    outlineMatrix.mapPoints(pt)
                    mapped += pt[0] to pt[1]
                }
                buildSmoothContourPath(mapped, outlinePath, closeLoop = true)
                outlinePath.computeBounds(lassoBounds, true)
                val sweepRot = Matrix().apply { setRotate(antsPhase * 8f, lassoBounds.centerX(), lassoBounds.centerY()) }
                val selAuraGrad = android.graphics.SweepGradient(
                    lassoBounds.centerX(),
                    lassoBounds.centerY(),
                    intArrayOf(0x36000000, 0x3627272A, 0x3652525B, 0x3618181B, 0x36000000),
                    null,
                ).apply { setLocalMatrix(sweepRot) }
                val selCoreGrad = android.graphics.SweepGradient(
                    lassoBounds.centerX(),
                    lassoBounds.centerY(),
                    intArrayOf(0xFF000000.toInt(), 0xFF27272A.toInt(), 0xFF52525B.toInt(), 0xFF18181B.toInt(), 0xFF000000.toInt()),
                    null,
                ).apply { setLocalMatrix(sweepRot) }
                canvas.drawPath(outlinePath, lassoFill)
                lassoAuraPaint.shader = selAuraGrad
                canvas.drawPath(outlinePath, lassoAuraPaint)
                lassoCoreGlowPaint.shader = selCoreGrad
                canvas.drawPath(outlinePath, lassoCoreGlowPaint)
                drawDashedLasso(canvas, outlinePath)
                postInvalidateOnAnimation()
            } else {
                val bounds = owner.selectionPageBounds() ?: return
                owner.pageMatrix(owner.selectionPage, m).mapRect(bounds)
                outlinePath.reset()
                outlinePath.addRoundRect(bounds, 12f * density, 12f * density, Path.Direction.CW)
                val sweepRot = Matrix().apply { setRotate(antsPhase * 8f, bounds.centerX(), bounds.centerY()) }
                lassoAuraPaint.shader = android.graphics.SweepGradient(
                    bounds.centerX(),
                    bounds.centerY(),
                    intArrayOf(0x36000000, 0x3627272A, 0x3652525B, 0x3618181B, 0x36000000),
                    null,
                ).apply { setLocalMatrix(sweepRot) }
                lassoCoreGlowPaint.shader = android.graphics.SweepGradient(
                    bounds.centerX(),
                    bounds.centerY(),
                    intArrayOf(0xFF000000.toInt(), 0xFF27272A.toInt(), 0xFF52525B.toInt(), 0xFF18181B.toInt(), 0xFF000000.toInt()),
                    null,
                ).apply { setLocalMatrix(sweepRot) }
                canvas.drawPath(outlinePath, lassoFill)
                canvas.drawPath(outlinePath, lassoAuraPaint)
                canvas.drawPath(outlinePath, lassoCoreGlowPaint)
                drawDashedLasso(canvas, outlinePath)
                postInvalidateOnAnimation()
            }
        }
        if (!owner.selectionTransformEnabled) return
        val rotating = owner.grab == NoteCanvasView.Grab.ROTATE && owner.liveMatrix != null
        val wb = (if (rotating) owner.selectionBaseBounds() else owner.selectionPageBounds()) ?: return
        val sb = tmpSelRect
        sb.set(wb)
        owner.pageMatrix(owner.selectionPage, m).mapRect(sb)
        canvas.save()
        canvas.scale(selScale, selScale, sb.centerX(), sb.centerY())
        if (rotating) canvas.rotate(owner.liveDeg, sb.centerX(), sb.centerY())
        val rad = 7f * density
        if (antsPhase != cachedLassoPhase || cachedLassoDash == null) {
            cachedLassoPhase = antsPhase
            cachedLassoDash = DashPathEffect(floatArrayOf(9f * density, 6f * density), antsPhase)
        }
        selHaloPaint.pathEffect = cachedLassoDash
        selPaint.pathEffect = cachedLassoDash
        canvas.drawRoundRect(sb, rad, rad, selHaloPaint)
        canvas.drawRoundRect(sb, rad, rad, selPaint)

        // Compact rotate handle button with curved arrow
        val rotR = 8.2f * density
        val rx = sb.centerX()
        val ry = sb.top - owner.rotateHandleOffset()
        canvas.drawLine(rx, sb.top, rx, ry + rotR, handlePaint.apply { strokeWidth = 1.3f * density })
        val rotActive = owner.liveMatrix != null && owner.grab == NoteCanvasView.Grab.ROTATE
        canvas.drawCircle(rx, ry, rotR, if (rotActive) handleActiveFill else handleFill)
        if (!rotActive) canvas.drawCircle(rx, ry, rotR, selRing)
        val iconR = rotR * 0.46f
        val rStroke = if (rotActive) handleGlyphActive else handleGlyph
        val rFill = if (rotActive) handleGlyphActiveFill else handleGlyphFill
        tmpArcRect.set(rx - iconR, ry - iconR, rx + iconR, ry + iconR)
        canvas.drawArc(tmpArcRect, -62f, 268f, false, rStroke)
        val tipAngle = Math.toRadians(-62.0)
        val tipX = rx + (iconR * cos(tipAngle)).toFloat()
        val tipY = ry + (iconR * sin(tipAngle)).toFloat()
        val ah = 2.4f * density
        rotateArrowPath.reset()
        rotateArrowPath.moveTo(tipX + ah * 0.55f, tipY + ah * 0.65f)
        rotateArrowPath.lineTo(tipX - ah * 0.85f, tipY + ah * 0.35f)
        rotateArrowPath.lineTo(tipX + ah * 0.25f, tipY - ah * 0.85f)
        rotateArrowPath.close()
        canvas.drawPath(rotateArrowPath, rFill)

        // Compact corner resize handles
        val hr = 5.0f * density
        val scaleActive = owner.liveMatrix != null && owner.grab == NoteCanvasView.Grab.SCALE
        val cFill = if (scaleActive) handleActiveFill else handleFill
        val cGlyph = if (scaleActive) handleGlyphActive else handleGlyph
        fun drawCornerHandle(cx: Float, cy: Float, diagSign: Float) {
            canvas.drawCircle(cx, cy, hr, cFill)
            if (!scaleActive) canvas.drawCircle(cx, cy, hr, selRing)
            val d = hr * 0.32f
            canvas.drawLine(cx - d, cy - d * diagSign, cx + d, cy + d * diagSign, cGlyph)
        }
        drawCornerHandle(sb.left, sb.top, 1f)
        drawCornerHandle(sb.right, sb.top, -1f)
        drawCornerHandle(sb.left, sb.bottom, -1f)
        drawCornerHandle(sb.right, sb.bottom, 1f)

        // Slim edge stretch bars (thin black-outlined pills)
        val pw = 6.2f * density
        val ph = 2.1f * density
        fun drawEdgeHandle(l: Float, t: Float, r: Float, b: Float, active: Boolean) {
            tmpHandleRect.set(l, t, r, b)
            canvas.drawRoundRect(tmpHandleRect, ph, ph, if (active) handleActiveFill else handleFill)
            if (!active) canvas.drawRoundRect(tmpHandleRect, ph, ph, selRing)
        }
        val activeGrab = if (owner.liveMatrix != null) owner.grab else null
        drawEdgeHandle(sb.centerX() - pw, sb.top - ph, sb.centerX() + pw, sb.top + ph, activeGrab == NoteCanvasView.Grab.STRETCH_T)
        drawEdgeHandle(sb.centerX() - pw, sb.bottom - ph, sb.centerX() + pw, sb.bottom + ph, activeGrab == NoteCanvasView.Grab.STRETCH_B)
        drawEdgeHandle(sb.left - ph, sb.centerY() - pw, sb.left + ph, sb.centerY() + pw, activeGrab == NoteCanvasView.Grab.STRETCH_L)
        drawEdgeHandle(sb.right - ph, sb.centerY() - pw, sb.right + ph, sb.centerY() + pw, activeGrab == NoteCanvasView.Grab.STRETCH_R)
        canvas.restore()
        val label = when {
            rotating -> "${owner.liveDeg.roundToInt()}\u00B0"
            owner.liveMatrix == null -> null
            owner.grab == NoteCanvasView.Grab.SCALE -> "${(owner.liveScale * 100).roundToInt()}%"
            owner.grab in setOf(NoteCanvasView.Grab.STRETCH_L, NoteCanvasView.Grab.STRETCH_R,
                NoteCanvasView.Grab.STRETCH_T, NoteCanvasView.Grab.STRETCH_B) ->
                "${(owner.liveScaleX * 100).roundToInt()}% \u00D7 ${(owner.liveScaleY * 100).roundToInt()}%"
            else -> null
        }
        if (label != null) drawTransformLabel(canvas, label, sb)
    }

    private val transformLabelBounds = RectF()
    private val transformLabelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEB000000.toInt() }
    private val transformLabelText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 13f * density
        textAlign = Paint.Align.LEFT
    }

    /** Keep transform feedback beside the selection, clear of its center and handles. */
    private fun drawTransformLabel(canvas: Canvas, label: String, selectionBounds: RectF) {
        val margin = 8f * density
        val pad = 10f * density
        val badgeWidth = transformLabelText.measureText(label) + pad * 2
        val badgeHeight = 30f * density
        val maxX = (width - margin - badgeWidth).coerceAtLeast(margin)
        val maxY = (height - margin - badgeHeight).coerceAtLeast(margin)
        val right = selectionBounds.right + margin
        val left = selectionBounds.left - margin - badgeWidth
        val x = when {
            right <= maxX -> right
            left >= margin -> left
            else -> selectionBounds.right - badgeWidth
        }.coerceIn(margin, maxX)
        val y = (selectionBounds.bottom + margin).coerceIn(margin, maxY)
        transformLabelBounds.set(x, y, x + badgeWidth, y + badgeHeight)
        canvas.drawRoundRect(transformLabelBounds, 10f * density, 10f * density, transformLabelFill)
        val baseline = y + (badgeHeight - transformLabelText.ascent() - transformLabelText.descent()) / 2f
        canvas.drawText(label, x + pad, baseline, transformLabelText)
    }
    private fun drawDashedLasso(canvas: Canvas, path: Path) {
        // Keep the entire contour dashed, including circle-to-lasso conversion.
        if (antsPhase != cachedLassoPhase || cachedLassoDash == null) {
            cachedLassoPhase = antsPhase
            cachedLassoDash = DashPathEffect(floatArrayOf(9f * density, 6f * density), antsPhase)
        }
        lassoHaloPaint.pathEffect = cachedLassoDash
        lassoPaint.pathEffect = cachedLassoDash
        canvas.drawPath(path, lassoHaloPaint)
        canvas.drawPath(path, lassoPaint)
    }
    private val lassoAuraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 8.5f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val lassoCoreGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val lassoBounds = RectF()
    private fun drawLasso(canvas: Canvas, pts: List<Pt>) {
        if (pts.size < 2) return
        buildSmoothContourPath(pts, tmpPath, closeLoop = false)
        tmpPath.computeBounds(lassoBounds, true)
        val cx = lassoBounds.centerX()
        val cy = lassoBounds.centerY()
        val grad = android.graphics.SweepGradient(
            cx,
            cy,
            intArrayOf(0xFF000000.toInt(), 0xFF27272A.toInt(), 0xFF52525B.toInt(), 0xFF18181B.toInt(), 0xFF000000.toInt()),
            null,
        )
        val softGrad = android.graphics.SweepGradient(
            cx,
            cy,
            intArrayOf(0x36000000, 0x3627272A, 0x3652525B, 0x3618181B, 0x36000000),
            null,
        )
        lassoFill.color = 0x12000000
        canvas.drawPath(tmpPath, lassoFill)
        lassoAuraPaint.shader = softGrad
        canvas.drawPath(tmpPath, lassoAuraPaint)
        lassoCoreGlowPaint.shader = grad
        canvas.drawPath(tmpPath, lassoCoreGlowPaint)
        drawDashedLasso(canvas, tmpPath)
    }

    private fun drawLaser(canvas: Canvas) {
        if (lasers.isEmpty()) return
        val now = SystemClock.uptimeMillis()
        val hold = (owner.settings.laserSeconds * 1000).toLong()
        val fade = 520L
        if (owner.touchActive) lasers.forEach { if (it.end != Long.MAX_VALUE && now - it.end <= hold + fade) it.end = now }
        lasers.removeAll { it.end != Long.MAX_VALUE && now - it.end > hold + fade }
        for (s in lasers) {
            val age = if (s.end == Long.MAX_VALUE) 0L else now - s.end
            val linearLife = (if (age <= hold) 1f else 1f - (age - hold) / fade.toFloat()).coerceIn(0f, 1f)
            // Cubic smoothstep ease-out fade for silky disappearance
            val life = linearLife * linearLife * (3f - 2f * linearLife)
            val count = s.pts.size
            if (count < 2 || life <= 0.005f) continue
            tmpPath.reset()
            var prevX = 0f
            var prevY = 0f
            for (i in 0 until count) {
                val p = s.pts[i]
                tmpPt2[0] = p.first
                tmpPt2[1] = p.second
                owner.viewMatrix.mapPoints(tmpPt2)
                val sx = tmpPt2[0]
                val sy = tmpPt2[1]
                when (i) {
                    0 -> tmpPath.moveTo(sx, sy)
                    1 -> tmpPath.lineTo((prevX + sx) * 0.5f, (prevY + sy) * 0.5f)
                    else -> tmpPath.quadTo(prevX, prevY, (prevX + sx) * 0.5f, (prevY + sy) * 0.5f)
                }
                prevX = sx
                prevY = sy
            }
            tmpPath.lineTo(prevX, prevY)
            // Custom luminous laser beam derived cleanly from user-selected laser color
            val baseR = Color.red(s.color)
            val baseG = Color.green(s.color)
            val baseB = Color.blue(s.color)
            val midR = (baseR + (255 - baseR) * 0.22f).toInt().coerceIn(0, 255)
            val midG = (baseG + (255 - baseG) * 0.22f).toInt().coerceIn(0, 255)
            val midB = (baseB + (255 - baseB) * 0.22f).toInt().coerceIn(0, 255)
            val coreR = (baseR + (255 - baseR) * 0.86f).toInt().coerceIn(0, 255)
            val coreG = (baseG + (255 - baseG) * 0.86f).toInt().coerceIn(0, 255)
            val coreB = (baseB + (255 - baseB) * 0.86f).toInt().coerceIn(0, 255)
            // 1. Wide soft outer bloom
            laserCore.color = Color.argb((life * 44).toInt(), baseR, baseG, baseB)
            laserCore.strokeWidth = 17.0f * density
            canvas.drawPath(tmpPath, laserCore)
            // 2. Luminous mid-glow aura
            laserCore.color = Color.argb((life * 114).toInt(), midR, midG, midB)
            laserCore.strokeWidth = 9.0f * density
            canvas.drawPath(tmpPath, laserCore)
            // 3. Saturated laser core beam
            laserCore.color = Color.argb((life * 248).toInt(), baseR, baseG, baseB)
            laserCore.strokeWidth = 4.0f * density
            canvas.drawPath(tmpPath, laserCore)
            // 4. Clean luminous white-tinted inner filament
            laserCore.color = Color.argb((life * 235).toInt(), coreR, coreG, coreB)
            laserCore.strokeWidth = 1.5f * density
            canvas.drawPath(tmpPath, laserCore)
        }
        if (lasers.isNotEmpty()) postInvalidateOnAnimation()
    }
}
