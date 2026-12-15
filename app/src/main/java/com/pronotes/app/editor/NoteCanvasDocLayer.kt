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
import android.graphics.RadialGradient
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal class LaserStroke(
    val pts: ArrayList<Pt>,
    val color: Int = 0xFFFF1744.toInt(),
    val isDot: Boolean = false,
    var end: Long = Long.MAX_VALUE,
)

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
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                val src = android.graphics.ImageDecoder.createSource(f)
                android.graphics.ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    val longest = maxOf(info.size.width, info.size.height)
                    if (longest > 512) {
                        val sc = 512f / longest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * sc).toInt().coerceAtLeast(1),
                            (info.size.height * sc).toInt().coerceAtLeast(1),
                        )
                    }
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, opts)
                var sample = 1
                while (opts.outWidth / (sample * 2) >= 512 || opts.outHeight / (sample * 2) >= 512) sample *= 2
                BitmapFactory.decodeFile(
                    f.absolutePath,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    },
                )
            }
        }.getOrNull()
        return cachedHoverBmp
    }

    fun clearLasers() {
        lasers.clear()
        invalidate()
    }

    private val lassoHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.2f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xCCFFFFFF.toInt()
    }
    private val lassoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.1f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF155E64.toInt()
    }
    private val lassoFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0E000000 }
    private val selHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.2f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xCCFFFFFF.toInt()
        pathEffect = DashPathEffect(floatArrayOf(9f * owner.density, 6f * owner.density), 0f)
    }
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.1f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF155E64.toInt()
        pathEffect = DashPathEffect(floatArrayOf(9f * owner.density, 6f * owner.density), 0f)
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF155E64.toInt() }
    private val handleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFDB58.toInt()
        setShadowLayer(2.5f * owner.density, 0f, 1f * owner.density, 0x30000000)
    }
    private val handleActiveFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF155E64.toInt()
        setShadowLayer(3.5f * owner.density, 0f, 1.5f * owner.density, 0x42000000)
    }
    private val selRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.35f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF155E64.toInt()
    }
    private val handleGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF155E64.toInt()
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
    private val laserDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val touchPulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.0f * owner.density
    }
    private val touchPulseFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private var touchPulseX = 0f
    private var touchPulseY = 0f
    private var touchPulseColor = 0xFF3D6CF4.toInt()
    private var touchPulseStart = 0L
    private var antsPhase = 0f
    private var antsAnim: ValueAnimator? = null
    private var selScale = 1f
    private var selPopAnim: ValueAnimator? = null
    private var flashAlpha = 0f
    private val tmpPath = Path()
    private val m = Matrix()

    fun pulseTouch(sx: Float, sy: Float, color: Int = 0xFF3D6CF4.toInt()) {
        if (owner.settings.reduceEffects || owner.settings.animationsRemoved()) return
        touchPulseX = sx
        touchPulseY = sy
        touchPulseColor = color
        touchPulseStart = SystemClock.uptimeMillis()
        postInvalidateOnAnimation()
    }

    fun startAnts() {
        if (owner.settings.animationsRemoved()) {
            stopAnts()
            antsPhase = 0f
            invalidate()
            return
        }
        // Never restart from phase 0 if already smoothly flowing.
        if (antsAnim?.isRunning == true) return
        antsAnim?.cancel()
        val period = (7f + 5f) * density
        antsAnim = ValueAnimator.ofFloat(antsPhase % period, antsPhase % period - period).apply {
            duration = 680L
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
        morphAnimator?.cancel()
        morphAnimator = null
        morph = null
        selPopAnim?.cancel()
        selPopAnim = null
        selScale = 1f
    }

    fun popSelection() {
        selPopAnim?.cancel()
        if (owner.settings.animationsRemoved()) {
            selScale = 1f
            selPopAnim = null
            invalidate()
            return
        }
        selPopAnim = ValueAnimator.ofFloat(0.96f, 1f).apply {
            duration = 160L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                selScale = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    selScale = 1f
                    selPopAnim = null
                }
            })
            start()
        }
    }

    fun flashErase() {
        if (owner.settings.animationsRemoved()) {
            flashAlpha = 0f
            invalidate()
            return
        }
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
        if (owner.settings.animationsRemoved() || (items.isEmpty() && words.isEmpty())) return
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
    private var puffAnimator: ValueAnimator? = null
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
        if (owner.settings.animationsRemoved() || rects.isEmpty()) return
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

        puffAnimator?.cancel()
        puffAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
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
                    puffAnimator = null
                    invalidate()
                }
                override fun onAnimationCancel(animation: Animator) {
                    puffs = emptyList()
                    activeParticleCount = 0
                    puffAnimator = null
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
    private var convertingInk = emptyList<InkItem>()
    private val convertingBounds = RectF()
    private var revealT = 0f

    private fun drawTextRevealEffect(canvas: Canvas, r: PageRenderer, m: Matrix) {
        if (convertingInk.isEmpty() || convertingBounds.isEmpty) return
        // Source ink fades out smoothly over the first 60% with a subtle settle shrink
        val fadeProgress = (revealT / 0.60f).coerceIn(0f, 1f)
        val easedOut = fadeProgress * fadeProgress * (3f - 2f * fadeProgress)
        val sourceAlpha = ((1f - easedOut) * 255f).roundToInt().coerceIn(0, 255)
        if (sourceAlpha <= 3) return
        val save = canvas.save()
        if (!owner.settings.reduceEffects) {
            val s = 1f - 0.04f * easedOut
            canvas.scale(s, s, convertingBounds.centerX(), convertingBounds.centerY())
        }
        val layerSave = canvas.saveLayerAlpha(convertingBounds, sourceAlpha)
        r.drawItems(canvas, convertingInk, m)
        canvas.restoreToCount(layerSave)
        canvas.restoreToCount(save)
    }

    /** Clean, fast fade + gentle pop animation when converting handwritten ink into typed text. */
    fun playTextReveal(itemId: Long, totalChars: Int, convertedInk: List<InkItem>): Boolean {
        if (totalChars <= 0) return false
        val r = owner.renderer ?: return false
        val page = owner.pages.firstOrNull { p -> p.items.any { it.id == itemId } } ?: return false
        textRevealAnimator?.cancel()
        if (owner.settings.animationsRemoved()) {
            revealPage = null
            revealItemId = null
            convertingInk = emptyList()
            r.textRevealAlpha.remove(itemId)
            r.textRevealProgress.remove(itemId)
            invalidate()
            return false
        }
        convertingInk = convertedInk
        revealPage = page.id
        revealItemId = itemId
        convertingBounds.setEmpty()
        convertingInk.forEach { convertingBounds.union(it.bounds) }
        revealT = 0f
        r.textRevealAlpha[itemId] = 0
        r.textRevealProgress[itemId] = 0f
        invalidate()
        val reduced = owner.settings.reduceEffects
        textRevealAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (reduced) 100L else 220L
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { anim ->
                revealT = anim.animatedValue as Float
                val textT = if (convertingInk.isNotEmpty() && !reduced) {
                    ((revealT - 0.15f) / 0.85f).coerceIn(0f, 1f)
                } else {
                    revealT
                }
                val easedAlpha = textT * textT * (3f - 2f * textT)
                r.textRevealAlpha[itemId] = (255 * easedAlpha).roundToInt()
                r.textRevealProgress[itemId] = if (reduced) 1f else textT
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    revealPage = null
                    revealItemId = null
                    convertingInk = emptyList()
                    r.textRevealAlpha.remove(itemId)
                    r.textRevealProgress.remove(itemId)
                    textRevealAnimator = null
                    invalidate()
                }
                override fun onAnimationCancel(animation: Animator) {
                    revealPage = null
                    revealItemId = null
                    convertingInk = emptyList()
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
        textRevealAnimator = null
        morphAnimator?.cancel()
        morphAnimator = null
        selPopAnim?.cancel()
        selPopAnim = null
        puffAnimator?.cancel()
        puffAnimator = null
        stopAnts()
        cachedHoverBmp?.let { if (!it.isRecycled) it.recycle() }
        cachedHoverBmp = null
        cachedHoverPath = ""
        super.onDetachedFromWindow()
    }

    fun playLassoMorph(screen: List<Pt>, onDone: () -> Unit) {
        morphAnimator?.cancel()
        if (owner.settings.animationsRemoved() || owner.selection.isEmpty()) {
            morph = null
            morphAnimator = null
            invalidate()
            onDone()
            return
        }
        morph = screen
        morphT = 0f
        morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 200L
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
        if (pts.size < 2 || owner.selection.isEmpty()) {
            morph = null
            return
        }
        buildSmoothContourPath(pts, tmpPath, closeLoop = true)
        val t = morphT.coerceIn(0f, 1f)
        // Smooth lock-in glow over the full closed contour (no jarring 0% perimeter wipe-and-retrace)
        lassoFill.color = 0x123D6CF4
        lassoFill.alpha = (18f * (0.4f + 0.6f * t)).toInt().coerceIn(6, 22)
        canvas.drawPath(tmpPath, lassoFill)

        val glowFade = (1f - t) * (1f - t)
        if (glowFade > 0.03f) {
            morphGlowPaint.strokeWidth = (4.2f * density) * (0.7f + 0.3f * glowFade)
            morphGlowPaint.alpha = (glowFade * 110f).toInt().coerceIn(0, 255)
            canvas.drawPath(tmpPath, morphGlowPaint)
        }
        drawDashedLasso(canvas, tmpPath)
        lassoFill.alpha = 0x0E
    }

    fun laserBegin(p: Pt, color: Int = 0xFFFF1744.toInt(), isDot: Boolean = false) {
        if (isDot) lasers.removeAll { it.isDot }
        lasers += LaserStroke(arrayListOf(p), color = color, isDot = isDot)
        invalidate()
    }

    fun laserAdd(p: Pt) {
        val last = lasers.lastOrNull() ?: return
        if (last.isDot) {
            if (last.pts.isEmpty()) last.pts.add(p) else last.pts[0] = p
        } else {
            last.pts.add(p)
        }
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
            r.pdfDisplayMode = owner.settings.pdfDisplayMode
            if (p.isWhiteboard) {
                r.drawInfiniteBackdrop(canvas, m, width.toFloat(), height.toFloat(), p)
            }
            canvas.save()
            canvas.concat(m)
            val pdf = if (p.pdfPage >= 0) owner.host.pdfBitmap(p, (p.baseWidth * owner.scale).toInt().coerceAtLeast(1)) { postInvalidate() } else null
            if (p.pdfPage >= 0 && pdf == null) anyPdfLoading = true
            if (!p.isWhiteboard) {
                r.drawPaper(canvas, p, pdf, shadow = !owner.isFullPageMode, loaderPhase = loaderPhase)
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
                owner.replayState.active -> r.drawItems(canvas, p.items, m, dimmedIds = owner.replayState.futureIds)
                p.id == revealPage && owner.liveMatrix == null -> r.drawItems(canvas, p.items, m)
                i != owner.selectionPage || owner.liveMatrix == null -> r.drawPageItemsCached(canvas, p, p.items, m)
                sourceItems != null -> r.drawPageItemsCached(canvas, p, remainingItems, m)
                else -> r.drawItems(canvas, p.items, m, transform = owner.liveMatrix, transformIds = owner.selection)
            }
            owner.compatLiveStroke?.takeIf { it.pageIndex == i }?.draw(canvas, compatLivePaint)
            if (p.id == revealPage && convertingInk.isNotEmpty() && p.items.any { it.id == revealItemId }) {
                drawTextRevealEffect(canvas, r, m)
            }
            if (owner.replayState.active && owner.replayState.activeIds.isNotEmpty()) {
                drawReplayHighlights(canvas, p, SystemClock.uptimeMillis())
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
            if (!p.isWhiteboard && p.bookmarked) {
                drawPhysicalBookmarkRibbon(canvas, p)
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
        if (touchPulseStart > 0L) {
            val age = SystemClock.uptimeMillis() - touchPulseStart
            val dur = 210L
            if (age in 0L..dur) {
                val t = age / dur.toFloat()
                val ease = 1f - (1f - t) * (1f - t)
                val alpha = (1f - ease).coerceIn(0f, 1f)
                val r = (7f + 20f * ease) * density
                val cr = Color.red(touchPulseColor)
                val cg = Color.green(touchPulseColor)
                val cb = Color.blue(touchPulseColor)
                touchPulseFill.color = Color.argb((alpha * 34).toInt(), cr, cg, cb)
                canvas.drawCircle(touchPulseX, touchPulseY, r, touchPulseFill)
                touchPulsePaint.color = Color.argb((alpha * 115).toInt(), cr, cg, cb)
                touchPulsePaint.strokeWidth = (2.1f - 1.1f * ease) * density
                canvas.drawCircle(touchPulseX, touchPulseY, r, touchPulsePaint)
                postInvalidateOnAnimation()
            } else {
                touchPulseStart = 0L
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

    // Physical small bookmark ribbon indicator (satin crimson swallowtail tab on top-right corner)
    private val bookmarkRibbonPath = Path()
    private val bookmarkShadowPath = Path()
    private val bookmarkShaderMatrix = Matrix()
    private val bookmarkUnitGradient = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0xFFB91C1C.toInt(), 0xFFEF4444.toInt(), 0xFFDC2626.toInt(), 0xFF991B1B.toInt()),
        floatArrayOf(0f, 0.14f, 0.72f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val bookmarkShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x34000000 }
    private val bookmarkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bookmarkUnitGradient }
    private val bookmarkCreasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x45000000 }
    private val bookmarkHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFFFFF }
    private val bookmarkRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = 0x447F1D1D
    }

    private fun drawPhysicalBookmarkRibbon(canvas: Canvas, page: Page) {
        val invScale = 1f / owner.scale.coerceAtLeast(0.35f)
        val unit = density * invScale
        val rw = (11f * unit).coerceIn(12f, page.width * 0.045f)
        val rh = (21f * unit).coerceIn(22f, page.height * 0.045f)
        val rightInset = (18f * unit).coerceIn(18f, page.width * 0.06f)
        val left = page.width - rightInset - rw
        val right = left + rw
        val top = -1.6f * unit
        val bottom = top + rh
        val notch = rw * 0.42f
        val cx = (left + right) * 0.5f

        val shadowDx = 1.2f * unit
        val shadowDy = 2.0f * unit
        bookmarkShadowPath.reset()
        bookmarkShadowPath.moveTo(left + shadowDx, top + shadowDy)
        bookmarkShadowPath.lineTo(right + shadowDx, top + shadowDy)
        bookmarkShadowPath.lineTo(right + shadowDx, bottom + shadowDy)
        bookmarkShadowPath.lineTo(cx + shadowDx, bottom - notch + shadowDy)
        bookmarkShadowPath.lineTo(left + shadowDx, bottom + shadowDy)
        bookmarkShadowPath.close()
        canvas.drawPath(bookmarkShadowPath, bookmarkShadowPaint)

        bookmarkRibbonPath.reset()
        bookmarkRibbonPath.moveTo(left, top)
        bookmarkRibbonPath.lineTo(right, top)
        bookmarkRibbonPath.lineTo(right, bottom)
        bookmarkRibbonPath.lineTo(cx, bottom - notch)
        bookmarkRibbonPath.lineTo(left, bottom)
        bookmarkRibbonPath.close()

        bookmarkShaderMatrix.reset()
        bookmarkShaderMatrix.setScale(1f, rh.coerceAtLeast(1f))
        bookmarkShaderMatrix.postTranslate(left, top)
        bookmarkUnitGradient.setLocalMatrix(bookmarkShaderMatrix)
        canvas.drawPath(bookmarkRibbonPath, bookmarkFillPaint)

        // Fold-over crease shadow along the paper's top edge + subtle satin left highlight stripe
        canvas.drawRect(left, top, right, top + 2.0f * unit, bookmarkCreasePaint)
        canvas.drawRect(left + rw * 0.18f, top + 2.0f * unit, left + rw * 0.34f, bottom - notch * 0.72f, bookmarkHighlightPaint)
        bookmarkRimPaint.strokeWidth = (0.85f * unit).coerceIn(0.6f, 2f)
        canvas.drawPath(bookmarkRibbonPath, bookmarkRimPaint)
    }

    private val replayGlowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3DF59E0B }
    private val replayGlowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xDDF59E0B.toInt()
    }
    private val replayRectScratch = RectF()

    private fun drawReplayHighlights(canvas: Canvas, page: Page, nowMs: Long) {
        val st = owner.replayState
        if (!st.active || st.activeIds.isEmpty()) return
        val noAnim = owner.settings.animationsRemoved()
        val pulse = if (st.isPlaying && !noAnim) (0.72f + 0.28f * kotlin.math.sin(nowMs / 190.0).toFloat()) else 0.85f
        val pad = 8f
        replayGlowFillPaint.alpha = (54 * pulse).toInt().coerceIn(28, 78)
        replayGlowStrokePaint.alpha = (210 * pulse).toInt().coerceIn(130, 235)
        replayGlowStrokePaint.strokeWidth = (2.6f / owner.scale.coerceAtLeast(0.4f)).coerceIn(1.5f, 4.5f)
        var drewAny = false
        for (item in page.items) {
            if (item.id !in st.activeIds) continue
            replayRectScratch.set(item.bounds)
            replayRectScratch.inset(-pad, -pad)
            val corner = (minOf(replayRectScratch.width(), replayRectScratch.height()) * 0.24f).coerceIn(6f, 16f)
            canvas.drawRoundRect(replayRectScratch, corner, corner, replayGlowFillPaint)
            canvas.drawRoundRect(replayRectScratch, corner, corner, replayGlowStrokePaint)
            drewAny = true
        }
        if (drewAny && st.isPlaying && !noAnim) postInvalidateOnAnimation()
    }

    // Editorial Read Aloud highlight: subtle sentence wash + gliding fluid word pill + clean sweep underline
    private val readSentenceWashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x0F2563EB
    }
    private val readSpokenLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0x522563EB
    }
    private val readIdleLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0x1E2563EB
    }
    private val readWordPillFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x263B82F6
    }
    private val readWordSweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x1E2563EB
    }
    private val readWordPillRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x482563EB
    }
    private val readWordUnderlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0xE62563EB.toInt()
    }
    private val readMarginCaretPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xD82563EB.toInt()
    }
    private val readWordScratch = RectF()
    private val readLineScratch = RectF()
    private var readCachedKey: String = ""
    private var readCachedTrack: ReadAloudLetterTrack? = null
    private var lastReadWordKey: String = ""
    private var readWordChangeAtMs: Long = 0L
    private var readSmoothSentenceKey: String = ""
    private var readLastFrameMs: Long = 0L
    private var readSmoothWL: Float = Float.NaN
    private var readSmoothWT: Float = Float.NaN
    private var readSmoothWR: Float = Float.NaN
    private var readSmoothWB: Float = Float.NaN
    private var readSmoothBeaconTop: Float = Float.NaN
    private var readSmoothBeaconBottom: Float = Float.NaN

    private fun resolveReadAloudTrack(pageIndex: Int, page: Page, st: ReadAloudCanvasState): ReadAloudLetterTrack? {
        val key = "$pageIndex:${st.sentenceIndex}:${st.sentence.hashCode()}"
        if (key == readCachedKey && readCachedTrack != null) return readCachedTrack

        val hostTrack = owner.host.readAloudLetterTrack(pageIndex, st.sentence)
        if (hostTrack != null && hostTrack.lineRects.isNotEmpty()) {
            readCachedKey = key
            readCachedTrack = hostTrack
            return hostTrack
        }

        val hostLines = owner.host.readAloudLineRects(pageIndex, st.sentence)
        val fallbackLines = if (hostLines.isNotEmpty()) {
            hostLines
        } else {
            val total = st.totalSentences.coerceAtLeast(1)
            val frac = (st.sentenceIndex.toFloat() / total.toFloat()).coerceIn(0f, 0.94f)
            val marginX = (page.width * 0.08f).coerceAtLeast(16f)
            val topMargin = (page.height * 0.08f).coerceAtLeast(24f)
            val usableH = (page.height * 0.80f).coerceAtLeast(120f)
            val bandH = (usableH / total.coerceIn(6, 22)).coerceIn(28f, 52f)
            val y = topMargin + frac * (usableH - bandH).coerceAtLeast(0f)
            listOf(RectF(marginX, y, (page.width - marginX).coerceAtLeast(marginX + 60f), y + bandH))
        }
        val band = fallbackLines.first()
        val len = st.sentence.length.coerceAtLeast(1)
        val charW = (band.width() / len.toFloat()).coerceAtLeast(2f)
        val chars = List(st.sentence.length) { idx ->
            if (st.sentence[idx].isWhitespace()) null
            else {
                val cl = band.left + charW * idx
                val cr = (cl + charW).coerceAtMost(band.right)
                RectF(cl, band.top, cr, band.bottom)
            }
        }
        return ReadAloudLetterTrack(charRects = chars, lineRects = fallbackLines).also {
            readCachedKey = key
            readCachedTrack = it
        }
    }

    private fun drawReadAloudHighlight(canvas: Canvas, pageIndex: Int, page: Page, nowMs: Long) {
        val st = owner.readAloudState
        if (!st.active || st.pageIndex != pageIndex) return
        val track = resolveReadAloudTrack(pageIndex, page, st) ?: return
        val lineRects = track.lineRects
        val charRects = track.charRects
        if (lineRects.isEmpty()) return

        val noAnim = owner.settings.animationsRemoved()
        val sentence = st.sentence
        val sentenceLen = sentence.length.coerceAtLeast(1)
        val s = st.wordStart.coerceIn(0, sentenceLen)
        val e = st.wordEnd.coerceIn(s, sentenceLen)

        val wordKey = "$pageIndex:${st.sentenceIndex}:$s:$e:${st.wordStartedAtMs}"
        if (wordKey != lastReadWordKey) {
            lastReadWordKey = wordKey
            readWordChangeAtMs = nowMs
        }

        // Resolve exact target bounding box for the currently spoken word (or first visible token if none yet)
        var targetWL = Float.MAX_VALUE
        var targetWT = Float.MAX_VALUE
        var targetWR = -Float.MAX_VALUE
        var targetWB = -Float.MAX_VALUE
        var foundWordRect = false
        if (e > s) {
            var anchorY = Float.NaN
            for (ci in s until e) {
                val cr = charRects.getOrNull(ci) ?: continue
                if (cr.width() <= 0.4f || cr.height() <= 0.4f) continue
                if (anchorY.isNaN()) anchorY = cr.centerY()
                if (abs(cr.centerY() - anchorY) > cr.height().coerceAtLeast(12f) * 0.9f) continue
                targetWL = minOf(targetWL, cr.left)
                targetWT = minOf(targetWT, cr.top)
                targetWR = maxOf(targetWR, cr.right)
                targetWB = maxOf(targetWB, cr.bottom)
                foundWordRect = true
            }
        }
        if (!foundWordRect) {
            var fallbackRect: RectF? = null
            for (i in s until charRects.size) {
                val cr = charRects.getOrNull(i)
                if (cr != null && cr.width() > 0.4f) { fallbackRect = cr; break }
            }
            if (fallbackRect == null) {
                for (i in (s - 1).coerceAtMost(charRects.lastIndex) downTo 0) {
                    val cr = charRects.getOrNull(i)
                    if (cr != null && cr.width() > 0.4f) { fallbackRect = cr; break }
                }
            }
            val r = fallbackRect ?: lineRects.first()
            targetWL = r.left
            targetWT = r.top
            targetWR = if (fallbackRect != null) r.right else (r.left + minOf(r.width() * 0.25f, 48f))
            targetWB = r.bottom
        }

        val targetMidY = (targetWT + targetWB) * 0.5f
        val wordH = (targetWB - targetWT).coerceIn(10f, 76f)
        var activeLine = lineRects.first()
        var bestDist = Float.MAX_VALUE
        for (lr in lineRects) {
            val d = abs(lr.centerY() - targetMidY)
            if (d < bestDist) {
                bestDist = d
                activeLine = lr
            }
        }

        val sentKey = "$pageIndex:${st.sentenceIndex}:${st.sentence.hashCode()}"
        val dtSec = if (readLastFrameMs > 0L) ((nowMs - readLastFrameMs).coerceIn(1L, 50L) / 1000f) else 0.016f
        readLastFrameMs = nowMs

        if (noAnim || sentKey != readSmoothSentenceKey || readSmoothWL.isNaN()) {
            readSmoothSentenceKey = sentKey
            readSmoothWL = targetWL
            readSmoothWT = targetWT
            readSmoothWR = targetWR
            readSmoothWB = targetWB
            readSmoothBeaconTop = activeLine.top
            readSmoothBeaconBottom = activeLine.bottom
        } else {
            val slideAlpha = 1f - exp(-23f * dtSec)
            val lineAlpha = 1f - exp(-18f * dtSec)
            val curMidY = (readSmoothWT + readSmoothWB) * 0.5f
            if (abs(targetMidY - curMidY) > wordH * 0.9f) {
                // Wrapped to a new line: snap vertically and slide cleanly from word's left edge
                readSmoothWL = targetWL
                readSmoothWT = targetWT
                readSmoothWR = targetWL + (targetWR - targetWL) * 0.35f
                readSmoothWB = targetWB
            } else {
                readSmoothWL += (targetWL - readSmoothWL) * slideAlpha
                readSmoothWT += (targetWT - readSmoothWT) * slideAlpha
                readSmoothWR += (targetWR - readSmoothWR) * slideAlpha
                readSmoothWB += (targetWB - readSmoothWB) * slideAlpha
            }
            readSmoothBeaconTop += (activeLine.top - readSmoothBeaconTop) * lineAlpha
            readSmoothBeaconBottom += (activeLine.bottom - readSmoothBeaconBottom) * lineAlpha
        }

        val invScale = 1f / owner.scale.coerceAtLeast(0.4f)
        val unit = density * invScale
        val padX = (3.5f * unit).coerceIn(2.5f, 9f)
        val padY = (2.0f * unit).coerceIn(1.5f, 6f)
        val barW = (2.6f * unit).coerceIn(2.0f, 5.0f)
        val underlineStroke = (2.2f * unit).coerceIn(1.6f, 4.2f)
        val guideStroke = (1.25f * unit).coerceIn(1.0f, 2.5f)

        // 1. Quiet sentence backdrop wash so current spoken paragraph stays grounded without boxiness
        for (lr in lineRects) {
            readLineScratch.set(lr.left - padX, lr.top - padY * 0.6f, lr.right + padX, lr.bottom + padY * 0.6f)
            val lrRad = (minOf(readLineScratch.height() * 0.28f, 7f * unit)).coerceAtLeast(3f)
            canvas.drawRoundRect(readLineScratch, lrRad, lrRad, readSentenceWashPaint)

            val ly = lr.bottom + padY
            val lineMidY = lr.centerY()
            val isSpokenLine = lineMidY < targetMidY - wordH * 0.85f
            val isActiveLine = abs(lineMidY - targetMidY) <= wordH * 0.85f
            when {
                isSpokenLine -> {
                    readSpokenLinePaint.strokeWidth = guideStroke
                    canvas.drawLine(lr.left, ly, lr.right, ly, readSpokenLinePaint)
                }
                isActiveLine -> {
                    val splitX = readSmoothWL.coerceIn(lr.left, lr.right)
                    if (splitX > lr.left + 1f) {
                        readSpokenLinePaint.strokeWidth = guideStroke
                        canvas.drawLine(lr.left, ly, splitX, ly, readSpokenLinePaint)
                    }
                    if (lr.right > splitX + 1f) {
                        readIdleLinePaint.strokeWidth = guideStroke
                        canvas.drawLine(splitX, ly, lr.right, ly, readIdleLinePaint)
                    }
                }
                else -> {
                    readIdleLinePaint.strokeWidth = guideStroke
                    canvas.drawLine(lr.left, ly, lr.right, ly, readIdleLinePaint)
                }
            }
        }

        // 2. Crisp gliding left margin caret aligned with active line
        val bLeft = activeLine.left - barW - 5.5f * unit
        val bTop = readSmoothBeaconTop + 1f
        val bBottom = (readSmoothBeaconBottom - 1f).coerceAtLeast(bTop + 8f)
        readMarginCaretPaint.alpha = if (st.isPlaying) 215 else 155
        canvas.drawRoundRect(bLeft, bTop, bLeft + barW, bBottom, barW * 0.5f, barW * 0.5f, readMarginCaretPaint)

        // 3. Fluid gliding word highlighter pill + subtle progressive sweep fill + crisp underline
        readWordScratch.set(readSmoothWL - padX, readSmoothWT - padY, readSmoothWR + padX, readSmoothWB + padY)
        val pillCorner = (minOf(readWordScratch.height() * 0.28f, 8f * unit)).coerceAtLeast(3.5f)
        readWordPillFillPaint.alpha = if (st.isPlaying) 40 else 30
        canvas.drawRoundRect(readWordScratch, pillCorner, pillCorner, readWordPillFillPaint)

        if (st.isPlaying && !noAnim && e > s) {
            val spanLen = (e - s).coerceAtLeast(1)
            val estWordMs = ((spanLen * 54f + 70f) / st.speed.coerceIn(0.75f, 2.0f)).coerceIn(130f, 820f)
            val rawProg = ((nowMs - readWordChangeAtMs).coerceAtLeast(0L).toFloat() / estWordMs).coerceIn(0f, 1f)
            val sweepProg = 1f - (1f - rawProg) * (1f - rawProg)
            if (sweepProg > 0.02f) {
                val sweepRight = readWordScratch.left + readWordScratch.width() * sweepProg
                val save = canvas.save()
                canvas.clipRect(readWordScratch.left, readWordScratch.top, sweepRight, readWordScratch.bottom)
                readWordSweepPaint.alpha = 30
                canvas.drawRoundRect(readWordScratch, pillCorner, pillCorner, readWordSweepPaint)
                canvas.restoreToCount(save)
            }
        }

        readWordPillRimPaint.strokeWidth = (1.0f * unit).coerceIn(0.75f, 2.0f)
        readWordPillRimPaint.alpha = if (st.isPlaying) 76 else 52
        canvas.drawRoundRect(readWordScratch, pillCorner, pillCorner, readWordPillRimPaint)

        val ulY = readWordScratch.bottom + 0.6f * unit
        readWordUnderlinePaint.strokeWidth = underlineStroke
        readWordUnderlinePaint.alpha = if (st.isPlaying) 232 else 175
        canvas.drawLine(readSmoothWL, ulY, readSmoothWR, ulY, readWordUnderlinePaint)

        val stillSettling = abs(readSmoothWL - targetWL) > 0.35f ||
            abs(readSmoothWR - targetWR) > 0.35f ||
            abs(readSmoothBeaconTop - activeLine.top) > 0.35f
        if ((st.isPlaying || stillSettling) && !noAnim) {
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
        if (owner.settings.animationsRemoved()) {
            owner.linkFlash = null
            return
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
                lassoFill.color = 0x1924BFA0
                canvas.drawPath(outlinePath, lassoFill)
                drawDashedLasso(canvas, outlinePath)
            } else {
                val bounds = owner.selectionPageBounds() ?: return
                owner.pageMatrix(owner.selectionPage, m).mapRect(bounds)
                outlinePath.reset()
                outlinePath.addRoundRect(bounds, 12f * density, 12f * density, Path.Direction.CW)
                lassoFill.color = 0x1924BFA0
                canvas.drawPath(outlinePath, lassoFill)
                drawDashedLasso(canvas, outlinePath)
            }
        }
        val selItems = owner.pages.getOrNull(owner.selectionPage)?.items?.filter { it.id in owner.selection }.orEmpty()
        val allLocked = selItems.isNotEmpty() && selItems.all { it.isLocked }
        val anyLocked = selItems.any { it.isLocked }
        if (anyLocked) {
            val wbLock = owner.selectionPageBounds()
            if (wbLock != null) {
                val sbLock = tmpSelRect
                sbLock.set(wbLock)
                owner.pageMatrix(owner.selectionPage, m).mapRect(sbLock)
                val badgeTxt = if (allLocked) "\uD83D\uDD12 Locked" else "\uD83D\uDD12 Protected"
                val pad = 8f * density
                val tw = transformLabelText.measureText(badgeTxt)
                val bw = tw + pad * 2f
                val bh = 24f * density
                val bx = (sbLock.right - bw).coerceAtLeast(sbLock.left)
                val by = (sbLock.top - bh - 6f * density).coerceAtLeast(6f * density)
                transformLabelBounds.set(bx, by, bx + bw, by + bh)
                val oldColor = transformLabelFill.color
                transformLabelFill.color = 0xEBF59E0B.toInt()
                canvas.drawRoundRect(transformLabelBounds, bh * 0.5f, bh * 0.5f, transformLabelFill)
                transformLabelFill.color = oldColor
                canvas.drawText(badgeTxt, bx + pad, by + bh * 0.68f, transformLabelText)
            }
        }
        if (!owner.selectionTransformEnabled || allLocked) return
        val rotating = owner.grab == NoteCanvasView.Grab.ROTATE && owner.liveMatrix != null
        val wb = (if (rotating) owner.selectionBaseBounds() else owner.selectionPageBounds()) ?: return
        val sb = tmpSelRect
        sb.set(wb)
        owner.pageMatrix(owner.selectionPage, m).mapRect(sb)
        canvas.save()
        canvas.scale(selScale, selScale, sb.centerX(), sb.centerY())
        if (rotating) canvas.rotate(owner.liveDeg, sb.centerX(), sb.centerY())
        val rad = 12f * density
        if (antsPhase != cachedLassoPhase || cachedLassoDash == null) {
            cachedLassoPhase = antsPhase
            cachedLassoDash = DashPathEffect(floatArrayOf(7f * density, 5f * density), antsPhase)
        }
        selHaloPaint.pathEffect = cachedLassoDash
        selPaint.pathEffect = cachedLassoDash
        canvas.drawRoundRect(sb, rad, rad, selHaloPaint)
        canvas.drawRoundRect(sb, rad, rad, selPaint)

        // Compact rotate handle button with curved arrow
        val rotR = 10f * density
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
        if (antsPhase != cachedLassoPhase || cachedLassoDash == null) {
            cachedLassoPhase = antsPhase
            cachedLassoDash = DashPathEffect(floatArrayOf(7f * density, 5f * density), antsPhase)
        }
        lassoHaloPaint.pathEffect = cachedLassoDash
        lassoPaint.pathEffect = cachedLassoDash
        canvas.drawPath(path, lassoHaloPaint)
        canvas.drawPath(path, lassoPaint)
    }
    private val lassoAuraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6.0f * owner.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0x2924BFA0
    }
    private val lassoBounds = RectF()
    private fun drawLasso(canvas: Canvas, pts: List<Pt>) {
        if (pts.size < 2) return
        buildSmoothContourPath(pts, tmpPath, closeLoop = false)
        lassoFill.color = 0x1924BFA0
        canvas.drawPath(tmpPath, lassoFill)
        canvas.drawPath(tmpPath, lassoAuraPaint)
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
            val dotHold = if (s.isDot) 180L else hold
            val dotFade = if (s.isDot) 280L else fade
            val linearLife = (if (age <= dotHold) 1f else 1f - (age - dotHold) / dotFade.toFloat()).coerceIn(0f, 1f)
            // Cubic smoothstep ease-out fade for silky disappearance
            val life = linearLife * linearLife * (3f - 2f * linearLife)
            val count = s.pts.size
            if (life <= 0.005f) continue
            val baseR = Color.red(s.color)
            val baseG = Color.green(s.color)
            val baseB = Color.blue(s.color)
            val midR = (baseR + (255 - baseR) * 0.25f).toInt().coerceIn(0, 255)
            val midG = (baseG + (255 - baseG) * 0.25f).toInt().coerceIn(0, 255)
            val midB = (baseB + (255 - baseB) * 0.25f).toInt().coerceIn(0, 255)
            val coreR = (baseR + (255 - baseR) * 0.88f).toInt().coerceIn(0, 255)
            val coreG = (baseG + (255 - baseG) * 0.88f).toInt().coerceIn(0, 255)
            val coreB = (baseB + (255 - baseB) * 0.88f).toInt().coerceIn(0, 255)

            if (s.isDot) {
                val p = s.pts.lastOrNull() ?: continue
                tmpPt2[0] = p.first
                tmpPt2[1] = p.second
                owner.viewMatrix.mapPoints(tmpPt2)
                val sx = tmpPt2[0]
                val sy = tmpPt2[1]
                val pulse = 1f + 0.12f * kotlin.math.sin(now / 110.0).toFloat()
                // Soft outer pointer bloom
                laserDotPaint.color = Color.argb((life * 44).toInt(), baseR, baseG, baseB)
                canvas.drawCircle(sx, sy, 22f * density * pulse, laserDotPaint)
                // Luminous mid halo
                laserDotPaint.color = Color.argb((life * 112).toInt(), midR, midG, midB)
                canvas.drawCircle(sx, sy, 12.5f * density * pulse, laserDotPaint)
                // Saturated pointer bead
                laserDotPaint.color = Color.argb((life * 248).toInt(), baseR, baseG, baseB)
                canvas.drawCircle(sx, sy, 6.2f * density, laserDotPaint)
                // Crisp incandescent white core
                laserDotPaint.color = Color.argb((life * 245).toInt(), coreR, coreG, coreB)
                canvas.drawCircle(sx, sy, 2.7f * density, laserDotPaint)
                continue
            }

            if (count < 2) continue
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
