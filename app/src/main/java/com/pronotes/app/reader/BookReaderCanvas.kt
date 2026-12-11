package com.pronotes.app.reader

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.appPillShape
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes realistic physical paper-flip swish & page-settle acoustic waves in real time.
 * Zero external audio files required; works offline with ultra-low latency.
 */
internal object BookFlipSoundEngine {
    private const val SAMPLE_RATE = 22050
    private val audioExecutor = Executors.newSingleThreadExecutor()
    @Volatile
    private var lastRustleAt = 0L

    private val forwardWave: FloatArray by lazy { synthesizeSwish(forward = true, seed = 4109L) }
    private val backwardWave: FloatArray by lazy { synthesizeSwish(forward = false, seed = 7321L) }
    private val rustleWave: FloatArray by lazy { synthesizeRustle(seed = 1847L) }

    private fun synthesizeSwish(forward: Boolean, seed: Long): FloatArray {
        val totalSamples = (SAMPLE_RATE * 0.25f).toInt()
        val wave = FloatArray(totalSamples)
        val rng = Random(seed)
        var lp1 = 0f
        var lp2 = 0f
        var prev = 0f
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / totalSamples
            val liftEnv = exp(-((t - 0.14f) * (t - 0.14f)) / 0.008f) * 0.45f
            val swishEnv = sin(t * PI).toFloat().let { it * it } * 0.85f
            val settleEnv = exp(-((t - 0.86f) * (t - 0.86f)) / 0.0018f) * 0.52f

            val white = rng.nextFloat() * 2f - 1f
            val cutoff = if (forward) (0.18f + 0.34f * sin(t * PI).toFloat()) else (0.15f + 0.28f * sin(t * PI).toFloat())
            lp1 += cutoff * (white - lp1)
            lp2 += cutoff * (lp1 - lp2)
            val bandNoise = (lp1 - lp2 * 0.55f) + (white - prev) * 0.22f
            prev = white

            val settleThud = sin(2.0 * PI * (if (forward) 105.0 else 92.0) * (i.toDouble() / SAMPLE_RATE)).toFloat() * settleEnv
            wave[i] = (bandNoise * (liftEnv + swishEnv) + settleThud) * 0.82f
        }
        return wave
    }

    private fun synthesizeRustle(seed: Long): FloatArray {
        val totalSamples = (SAMPLE_RATE * 0.045f).toInt()
        val wave = FloatArray(totalSamples)
        val rng = Random(seed)
        var lp = 0f
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / totalSamples
            val env = sin(t * PI).toFloat()
            val w = rng.nextFloat() * 2f - 1f
            lp += 0.28f * (w - lp)
            wave[i] = lp * env * 0.55f
        }
        return wave
    }

    private fun scaleToPcm(wave: FloatArray, vol: Float): ShortArray {
        val pcm = ShortArray(wave.size)
        for (i in wave.indices) {
            val s = (wave[i] * vol).coerceIn(-1f, 1f)
            pcm[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    fun playPageTurnSwish(volume: Float = 0.72f, forward: Boolean = true) {
        val vol = volume.coerceIn(0.05f, 1f)
        audioExecutor.execute {
            runCatching {
                val base = if (forward) forwardWave else backwardWave
                playPcm(scaleToPcm(base, vol))
            }
        }
    }

    fun playDragRustleTick(speedPx: Float, volume: Float = 0.45f) {
        val now = System.currentTimeMillis()
        if (now - lastRustleAt < 65L) return
        lastRustleAt = now
        val vol = (volume * (abs(speedPx) / 48f).coerceIn(0.2f, 0.85f)).coerceIn(0.04f, 0.65f)
        audioExecutor.execute {
            runCatching {
                playPcm(scaleToPcm(rustleWave, vol))
            }
        }
    }

    private fun playPcm(pcm: ShortArray) {
        val byteCount = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(byteCount, AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 35L)
        runCatching {
            track.stop()
            track.release()
        }
    }
}

/**
 * 3D cylindrical page-curl geometry starting strictly from the bottom corner
 * (`(w, h)` for forward turns, `(0, h)` for backward turns).
 *
 * The sheet wraps smoothly around a virtual 3D cylinder of radius [radius] whose tangent axis
 * sweeps diagonally upward and across the turning leaf. Every vertex `(px, py)` with signed
 * distance `d = (P · n) - lineOffset` maps smoothly over the cylinder:
 * - `d <= 0`: flat front page
 * - `0 < d <= πR/2`: front curving crest up to silhouette `f = +R`
 * - `πR/2 < d <= πR`: back curving cylinder tube (`f = R * sin(d / R)`)
 * - `d > πR`: flipped flat underside (`f = πR - d`)
 */
private data class CylindricalCurlGeometry(
    val sheetLeft: Float,
    val sheetRight: Float,
    val sheetHeight: Float,
    val normal: Offset,          // Unit normal pointing from flat remaining page toward lifted corner
    val tangent: Offset,         // Unit tangent along the cylinder axis (-ny, nx)
    val lineOffset: Float,       // Signed coordinate of cylinder tangent line L along normal
    val radius: Float,           // 3D cylinder radius R
    val halfPiR: Float,          // π * R / 2 (silhouette crest arc distance)
    val piR: Float,              // π * R (full half-turn around cylinder)
    val maxD: Float,             // Maximum signed distance d reached on the turning leaf
    val arcSin: Float,
    val keptFrontPoly: List<Offset>,   // Flat + crest-clipped region of current sheet (`P · n <= lineOffset + R`)
    val revealedPoly: List<Offset>,    // Exposed region of next sheet (`P · n >= lineOffset + R`)
    val backSilhouettePts: List<Offset>, // Exact 3D curved outer boundary of the rolled back leaf
    val crestMid: Offset,        // Midpoint along the cylinder crest line `P · n = lineOffset + R`
    val crestStart: Offset,
    val crestEnd: Offset,
    val hasValidCrest: Boolean,
) {
    /** Monotone projection for back-side `drawBitmapMesh` (zero self-folding). */
    fun projectBack(px: Float, py: Float): Offset {
        val d = px * normal.x + py * normal.y - lineOffset
        val f = when {
            d < halfPiR -> radius + (halfPiR - d)
            d <= piR -> radius * sin((d / radius).toDouble()).toFloat()
            else -> piR - d
        }
        val delta = f - d
        return Offset(px + delta * normal.x, py + delta * normal.y)
    }
}

private fun clipPolygonHalfPlane(
    poly: List<Offset>,
    origin: Offset,
    normal: Offset,
    keepNonPositive: Boolean,
): List<Offset> {
    if (poly.isEmpty()) return emptyList()
    fun signedDist(p: Offset) = (p.x - origin.x) * normal.x + (p.y - origin.y) * normal.y
    fun inside(d: Float) = if (keepNonPositive) d <= 1e-3f else d >= -1e-3f
    val out = ArrayList<Offset>(poly.size + 2)
    var prev = poly.last()
    var prevD = signedDist(prev)
    var prevIn = inside(prevD)
    for (cur in poly) {
        val curD = signedDist(cur)
        val curIn = inside(curD)
        if (curIn != prevIn) {
            val denom = (prevD - curD)
            val t = if (abs(denom) > 1e-5f) (prevD / denom).coerceIn(0f, 1f) else 0.5f
            out += Offset(prev.x + (cur.x - prev.x) * t, prev.y + (cur.y - prev.y) * t)
        }
        if (curIn) out += cur
        prev = cur
        prevD = curD
        prevIn = curIn
    }
    return out
}

/**
 * Intersects the infinite line `P · n = targetProj` with rectangle `[left..right, 0..height]`.
 * Returns the two extreme endpoints sorted along tangent `t = (-ny, nx)`, or `null` if disjoint.
 */
private fun intersectLineWithRect(
    left: Float,
    right: Float,
    height: Float,
    nx: Float,
    ny: Float,
    tx: Float,
    ty: Float,
    targetProj: Float,
): Pair<Offset, Offset>? {
    var minS = Float.POSITIVE_INFINITY
    var maxS = Float.NEGATIVE_INFINITY
    var minPt: Offset? = null
    var maxPt: Offset? = null

    fun consider(x: Float, y: Float) {
        val s = x * tx + y * ty
        if (s < minS) {
            minS = s
            minPt = Offset(x, y)
        }
        if (s > maxS) {
            maxS = s
            maxPt = Offset(x, y)
        }
    }

    val eps = 1e-4f
    // Top edge y = 0, Bottom edge y = height
    if (abs(nx) > eps) {
        val xTop = targetProj / nx
        if (xTop in (left - 0.5f)..(right + 0.5f)) consider(xTop.coerceIn(left, right), 0f)
        val xBot = (targetProj - height * ny) / nx
        if (xBot in (left - 0.5f)..(right + 0.5f)) consider(xBot.coerceIn(left, right), height)
    }
    // Left edge x = left, Right edge x = right
    if (abs(ny) > eps) {
        val yLeft = (targetProj - left * nx) / ny
        if (yLeft in -0.5f..(height + 0.5f)) consider(left, yLeft.coerceIn(0f, height))
        val yRight = (targetProj - right * nx) / ny
        if (yRight in -0.5f..(height + 0.5f)) consider(right, yRight.coerceIn(0f, height))
    }
    val a = minPt ?: return null
    val b = maxPt ?: return null
    return a to b
}

private fun computeCylindricalCurl(
    w: Float,
    h: Float,
    spread: Boolean,
    turnDir: Int,
    progress: Float,
    touchY: Float,
): CylindricalCurlGeometry {
    val p = progress.coerceIn(0.001f, 1f)
    val arcSin = sin(p * PI).toFloat().coerceAtLeast(0f)
    val clampedTouch = touchY.coerceIn(0.06f, 0.94f)

    // In 2-page spread mode, only the active right (forward) or left (backward) leaf turns across the spine.
    val sheetL = if (spread && turnDir > 0) w * 0.5f else 0f
    val sheetR = if (spread && turnDir < 0) w * 0.5f else w
    val sheetW = (sheetR - sheetL).coerceAtLeast(1f)

    // Deep, lush 3D paper roll radius: swells generously during the turn for an unmistakably curly real-book feel.
    val swell = Math.pow(arcSin.coerceIn(0f, 1f).toDouble(), 0.42).toFloat()
    val radius = (sheetW * (if (spread) (0.026f + 0.225f * swell) else (0.022f + 0.195f * swell))).coerceAtLeast(6f)
    val halfPiR = (PI * 0.5).toFloat() * radius
    val piR = PI.toFloat() * radius

    // Truly adaptive flip angle: dragging from the top corner curls downward diagonally,
    // dragging from the bottom corner curls upward diagonally, and middle-edge drags roll gracefully sideways.
    // Smoothly straightens toward the spine near settlement so the turned page lands flat.
    val signedFromMid = (clampedTouch - 0.5f) * 2f // -0.88 (top) .. +0.88 (bottom)
    val baseTilt = (signedFromMid * 0.92f).coerceIn(-0.82f, 0.82f)
    // Smoothly reach 0 tilt at p = 1 so no diagonal corner sliver ever remains at turn settlement.
    val oneMinusP = (1f - p).coerceIn(0f, 1f)
    val settleEase = oneMinusP * oneMinusP
    val tilt = baseTilt * settleEase
    val cosA = kotlin.math.cos(tilt.toDouble()).toFloat()
    val sinA = sin(tilt.toDouble()).toFloat()
    val nx = if (turnDir > 0) cosA else -cosA
    val ny = sinA
    val tx = -ny
    val ty = nx

    val sheetCorners = listOf(
        Offset(sheetL, 0f),
        Offset(sheetR, 0f),
        Offset(sheetR, h),
        Offset(sheetL, h),
    )
    val projs = sheetCorners.map { it.x * nx + it.y * ny }
    // Automatically picks the exact active outer corner (top-right, bottom-right, top-left, or bottom-left)!
    val maxProj = projs.maxOrNull() ?: 0f
    val minProj = projs.minOrNull() ?: 0f

    // Start with crest exactly at maxProj (zero sudden corner bite at p -> 0), sweep cleanly across to full turn.
    val startOffset = maxProj - radius
    val endOffset = if (spread) {
        val spineProj = (w * 0.5f) * nx + (h * 0.5f) * ny
        spineProj - halfPiR - 2f
    } else {
        minProj - piR - sheetW * 0.08f
    }
    val lineOffset = startOffset + (endOffset - startOffset) * p

    val crestOffset = lineOffset + radius
    val crestOrigin = Offset(nx * crestOffset, ny * crestOffset)

    // Clip full book stage: keep flat current pages on `P · n <= crestOffset`, reveal next pages on `P · n >= crestOffset`.
    val fullRect = listOf(Offset(0f, 0f), Offset(w, 0f), Offset(w, h), Offset(0f, h))
    val keptFrontPoly = if (spread) {
        clipPolygonHalfPlane(sheetCorners, crestOrigin, Offset(nx, ny), keepNonPositive = true)
    } else {
        clipPolygonHalfPlane(fullRect, crestOrigin, Offset(nx, ny), keepNonPositive = true)
    }

    val revealedPoly = clipPolygonHalfPlane(sheetCorners, crestOrigin, Offset(nx, ny), keepNonPositive = false)

    // Find crest segment on turning sheet; track validity so shadows never snap to off-page origin when p -> 1.
    val crestSeg = intersectLineWithRect(sheetL, sheetR, h, nx, ny, tx, ty, lineOffset + halfPiR)
        ?: intersectLineWithRect(sheetL, sheetR, h, nx, ny, tx, ty, crestOffset)
    val hasValidCrest = crestSeg != null
    val crestStart = crestSeg?.first?.let {
        val d = it.x * nx + it.y * ny - lineOffset
        Offset(it.x + (radius - d) * nx, it.y + (radius - d) * ny)
    } ?: crestOrigin
    val crestEnd = crestSeg?.second?.let {
        val d = it.x * nx + it.y * ny - lineOffset
        Offset(it.x + (radius - d) * nx, it.y + (radius - d) * ny)
    } ?: crestOrigin
    val crestMid = Offset((crestStart.x + crestEnd.x) * 0.5f, (crestStart.y + crestEnd.y) * 0.5f)

    val maxD = (maxProj - lineOffset).coerceAtLeast(halfPiR)

    // Trace exact 3D curved outer silhouette of the rolled back leaf (`d` in `[halfPiR .. maxD]`).
    val backSilhouettePts = ArrayList<Offset>(68)
    if (maxD > halfPiR + 1.5f) {
        val samples = ArrayList<Float>(32)
        val arcEnd = minOf(maxD, piR)
        val arcSteps = 18
        for (i in 0..arcSteps) {
            samples += halfPiR + (arcEnd - halfPiR) * (i.toFloat() / arcSteps)
        }
        if (maxD > piR + 1f) {
            val flatSteps = 10
            for (i in 1..flatSteps) {
                samples += piR + (maxD - piR) * (i.toFloat() / flatSteps)
            }
        }
        val sideA = ArrayList<Offset>(samples.size)
        val sideB = ArrayList<Offset>(samples.size)
        for (d in samples) {
            val seg = intersectLineWithRect(sheetL, sheetR, h, nx, ny, tx, ty, lineOffset + d) ?: continue
            val f = if (d <= piR) radius * sin((d / radius).toDouble()).toFloat() else piR - d
            val delta = f - d
            sideA += Offset(seg.first.x + delta * nx, seg.first.y + delta * ny)
            sideB += Offset(seg.second.x + delta * nx, seg.second.y + delta * ny)
        }
        backSilhouettePts.addAll(sideA)
        for (i in sideB.lastIndex downTo 0) {
            backSilhouettePts.add(sideB[i])
        }
    }

    return CylindricalCurlGeometry(
        sheetLeft = sheetL,
        sheetRight = sheetR,
        sheetHeight = h,
        normal = Offset(nx, ny),
        tangent = Offset(tx, ty),
        lineOffset = lineOffset,
        radius = radius,
        halfPiR = halfPiR,
        piR = piR,
        maxD = maxD,
        arcSin = arcSin,
        keptFrontPoly = keptFrontPoly,
        revealedPoly = revealedPoly,
        backSilhouettePts = backSilhouettePts,
        crestMid = crestMid,
        crestStart = crestStart,
        crestEnd = crestEnd,
        hasValidCrest = hasValidCrest,
    )
}

private fun fillPolygonPath(pts: List<Offset>, out: Path): Path {
    out.rewind()
    if (pts.size < 3) return out
    out.moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) {
        out.lineTo(pts[i].x, pts[i].y)
    }
    out.close()
    return out
}

/**
 * Per-stage reusable scratch state so 60/120Hz curl frames share one geometry solve between the
 * hardware clip shape and the Canvas curl overlay while avoiding per-frame Path allocations.
 */
private class CurlFrameCache {
    private var cachedW = -1f
    private var cachedH = -1f
    private var cachedSpread = false
    private var cachedDir = 0
    private var cachedProgress = -1f
    private var cachedTouchY = -1f
    private var cachedGeometry: CylindricalCurlGeometry? = null

    val revealedPath = Path()
    val keptPath = Path()
    val backPath = Path()
    val clipKeptPath = Path()
    val clipStationaryPath = Path()
    val clipCombinedPath = Path()

    fun getOrCompute(
        w: Float,
        h: Float,
        spread: Boolean,
        turnDir: Int,
        progress: Float,
        touchY: Float,
    ): CylindricalCurlGeometry {
        val prev = cachedGeometry
        if (
            prev != null &&
            cachedW == w &&
            cachedH == h &&
            cachedSpread == spread &&
            cachedDir == turnDir &&
            cachedProgress == progress &&
            cachedTouchY == touchY
        ) {
            return prev
        }
        val next = computeCylindricalCurl(w, h, spread, turnDir, progress, touchY)
        cachedW = w
        cachedH = h
        cachedSpread = spread
        cachedDir = turnDir
        cachedProgress = progress
        cachedTouchY = touchY
        cachedGeometry = next
        return next
    }
}

private fun drawCylindricalBackBitmapMesh(
    nativeCanvas: android.graphics.Canvas,
    bmp: Bitmap,
    curl: CylindricalCurlGeometry,
    mirrorHorizontal: Boolean,
    alpha: Int,
    colorFilter: ColorFilter?,
    verts: FloatArray,
    paint: android.graphics.Paint,
) {
    val cols = ((curl.sheetRight - curl.sheetLeft) / 36f).toInt().coerceIn(18, 36)
    val rows = (curl.sheetHeight / 40f).toInt().coerceIn(18, 40)
    val sheetW = curl.sheetRight - curl.sheetLeft
    val sheetH = curl.sheetHeight
    val scale = minOf(sheetW / bmp.width, sheetH / bmp.height)
    val contentWidth = bmp.width * scale
    val contentHeight = bmp.height * scale
    val insetX = (sheetW - contentWidth) / 2f
    val insetY = (sheetH - contentHeight) / 2f
    var idx = 0
    for (r in 0..rows) {
        val v = r.toFloat() / rows
        val py = insetY + v * contentHeight
        for (c in 0..cols) {
            val u = c.toFloat() / cols
            val px = if (mirrorHorizontal) {
                curl.sheetRight - insetX - u * contentWidth
            } else {
                curl.sheetLeft + insetX + u * contentWidth
            }
            val projected = curl.projectBack(px, py)
            verts[idx++] = projected.x
            verts[idx++] = projected.y
        }
    }
    paint.alpha = alpha
    paint.colorFilter = colorFilter?.asAndroidColorFilter()
    nativeCanvas.drawBitmapMesh(bmp, cols, rows, verts, 0, null, 0, paint)
}

/**
 * Interactive 3D cylindrical bottom-corner page-curl stage:
 * 1) Target next sheet underneath with a wide directional cast shadow inside the peeled region
 * 2) Current sheet clipped cleanly along the 3D cylinder crest silhouette with subtle roll shading
 * 3) True 3D cylindrical curved backside leaf rendered via `Canvas.drawBitmapMesh` (26×26 mesh)
 *    with real back-side page content (two-page spread) or faint mirrored bleed-through (single page),
 *    lush glossy cylindrical specular lighting, deep valley crease shadow, and soft floating cast shadow
 */
@Composable
internal fun BookCurlStage(
    theme: BookTheme,
    flipStyle: BookFlipStyle,
    spread: Boolean,
    title: String,
    totalPages: Int,
    curPageNum: Int,
    nextPageNum: Int,
    curLeftBmp: Bitmap?,
    curRightBmp: Bitmap?,
    nextLeftBmp: Bitmap?,
    nextRightBmp: Bitmap?,
    curLeftBookmarked: Boolean = false,
    curRightBookmarked: Boolean = false,
    nextLeftBookmarked: Boolean = false,
    nextRightBookmarked: Boolean = false,
    turnDir: Int,
    curlProgressProvider: () -> Float,
    curlTouchYProvider: () -> Float,
    colorFilter: ColorFilter?,
    shimmer: Float,
    immersive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val meshVertices = remember { FloatArray((36 + 1) * (40 + 1) * 2) }
    val meshPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    }
    val frameCache = remember { CurlFrameCache() }
    val stageShape = remember(immersive) {
        if (immersive) RectangleShape else RoundedCornerShape(14.dp)
    }
    val showUnderlying = turnDir != 0 && flipStyle != BookFlipStyle.INSTANT

    Box(
        modifier = modifier.graphicsLayer {
            clip = !immersive || showUnderlying
            shape = stageShape
        },
    ) {
        // Underlying destination sheet stays mounted throughout the entire turn (zero mount/unmount flash).
        if (showUnderlying) {
            BookSheetFrame(
                theme = theme,
                spread = spread,
                leftBmp = nextLeftBmp,
                rightBmp = nextRightBmp,
                leftPageNum = nextPageNum,
                rightPageNum = if (spread && nextPageNum < totalPages) nextPageNum + 1 else null,
                totalPages = totalPages,
                title = title,
                colorFilter = colorFilter,
                shimmer = shimmer,
                leftBookmarked = nextLeftBookmarked,
                rightBookmarked = nextRightBookmarked,
                immersive = immersive,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = curlProgressProvider().coerceIn(0f, 1f)
                        if (flipStyle == BookFlipStyle.CRISP_SLIDE) {
                            // Subtle parallax glide-in for crisp slide transitions
                            val dir = if (turnDir > 0) 1f else -1f
                            translationX = dir * size.width * 0.14f * (1f - p)
                            val sc = 0.982f + 0.018f * p
                            scaleX = sc
                            scaleY = sc
                        } else if (flipStyle == BookFlipStyle.SPINE_FLIP) {
                            val sc = 0.985f + 0.015f * p
                            scaleX = sc
                            scaleY = sc
                        } else {
                            translationX = 0f
                            scaleX = 1f
                            scaleY = 1f
                        }
                    },
            )
        }

        // Front sheet uses ONE persistent graphicsLayer node that NEVER tears down or swaps modifier identity.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = if (turnDir == 0 || flipStyle == BookFlipStyle.INSTANT) 0f else curlProgressProvider().coerceIn(0f, 1f)
                    if (turnDir == 0 || p <= 0.001f || flipStyle == BookFlipStyle.INSTANT) {
                        alpha = 1f
                        translationX = 0f
                        rotationY = 0f
                        clip = false
                        shape = stageShape
                    } else {
                        when (flipStyle) {
                            BookFlipStyle.REALISTIC_CURL -> {
                                translationX = 0f
                                rotationY = 0f
                                if (p >= 0.992f) {
                                    // Pixel-exact handoff: completely hide peeled front leaf right before atomic commit
                                    alpha = 0f
                                    clip = false
                                } else {
                                    alpha = 1f
                                    clip = true
                                    val touchY = curlTouchYProvider()
                                    shape = CurvedPageClipShape(
                                        spread = spread,
                                        turnDir = turnDir,
                                        progress = p,
                                        touchY = touchY,
                                        cache = frameCache,
                                    )
                                }
                            }
                            BookFlipStyle.SPINE_FLIP -> {
                                clip = false
                                translationX = 0f
                                cameraDistance = 28f * density
                                transformOrigin = TransformOrigin(if (turnDir > 0) 0f else 1f, 0.5f)
                                rotationY = if (turnDir > 0) -102f * p else 102f * p
                                alpha = (1f - ((p - 0.52f) / 0.38f).coerceIn(0f, 1f))
                            }
                            BookFlipStyle.CRISP_SLIDE -> {
                                clip = false
                                rotationY = 0f
                                translationX = (if (turnDir > 0) -1f else 1f) * size.width * p
                                alpha = if (p >= 0.995f) 0f else 1f
                            }
                            BookFlipStyle.INSTANT -> {
                                alpha = 1f
                                translationX = 0f
                                rotationY = 0f
                                clip = false
                            }
                        }
                    }
                },
        ) {
            BookSheetFrame(
                theme = theme,
                spread = spread,
                leftBmp = curLeftBmp,
                rightBmp = curRightBmp,
                leftPageNum = curPageNum,
                rightPageNum = if (spread && curPageNum < totalPages) curPageNum + 1 else null,
                totalPages = totalPages,
                title = title,
                colorFilter = colorFilter,
                shimmer = shimmer,
                leftBookmarked = curLeftBookmarked,
                rightBookmarked = curRightBookmarked,
                immersive = immersive,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle moving edge shadow during CRISP_SLIDE so the sliding leaf feels tactile
        if (showUnderlying && flipStyle == BookFlipStyle.CRISP_SLIDE) {
            Canvas(Modifier.fillMaxSize()) {
                val p = curlProgressProvider().coerceIn(0f, 1f)
                if (p <= 0.002f || p >= 0.995f) return@Canvas
                val w = size.width
                val h = size.height
                val edgeX = if (turnDir > 0) w * (1f - p) else w * p
                val shadowW = 28.dp.toPx()
                val fade = (kotlin.math.sin(p * kotlin.math.PI.toFloat())).coerceIn(0f, 1f)
                if (turnDir > 0) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.24f * fade), Color.Transparent),
                            startX = edgeX,
                            endX = edgeX + shadowW,
                        ),
                        topLeft = Offset(edgeX, 0f),
                        size = Size(shadowW, h),
                    )
                } else {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.24f * fade)),
                            startX = edgeX - shadowW,
                            endX = edgeX,
                        ),
                        topLeft = Offset(edgeX - shadowW, 0f),
                        size = Size(shadowW, h),
                    )
                }
            }
        }

        if (showUnderlying && flipStyle == BookFlipStyle.REALISTIC_CURL) {
            // On 2-page spreads, the underside of the turning leaf displays the real next facing page.
            // On single-page sheets, the underside displays warm paper with subtle mirrored bleed-through.
            val backBmp = when {
                spread && turnDir > 0 -> nextLeftBmp
                spread && turnDir < 0 -> nextRightBmp
                else -> curLeftBmp
            }
            val mirrorBackUv = spread
            val backAlpha = when {
                spread && backBmp != null -> 248
                theme.isDark -> 34
                else -> 46
            }

            Canvas(Modifier.fillMaxSize()) {
                val p = curlProgressProvider().coerceIn(0f, 1f)
                if (p <= 0.002f || p >= 0.992f) return@Canvas
                val touchY = curlTouchYProvider()
                val w = size.width
                val h = size.height
                if (w < 4f || h < 4f) return@Canvas
                val curl = frameCache.getOrCompute(w, h, spread, turnDir, p, touchY)
                val nx = curl.normal.x
                val ny = curl.normal.y
                val arcSin = curl.arcSin
                val r = curl.radius
                // Smooth fade envelope: reaches 0 cleanly at p = 0 and p = 1 so shadows/rims never flash or snap.
                val edgeFade = (arcSin * 2.2f).coerceIn(0f, 1f)

                // 1) Cast shadow onto the REVEALED next page underneath the lifted cylinder crest
                if (curl.hasValidCrest && edgeFade > 0.01f && curl.revealedPoly.size >= 3) {
                    val revealedPath = fillPolygonPath(curl.revealedPoly, frameCache.revealedPath)
                    val shadowReach = (r * 3.1f + 26f).coerceAtMost(w * 0.36f)
                    val s0 = curl.crestMid
                    val s1 = Offset(s0.x + nx * shadowReach, s0.y + ny * shadowReach)
                    clipPath(revealedPath) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black.copy(alpha = 0.44f * edgeFade),
                                    0.28f to Color.Black.copy(alpha = 0.20f * edgeFade),
                                    0.68f to Color.Black.copy(alpha = 0.05f * edgeFade),
                                    1.00f to Color.Transparent,
                                ),
                                start = s0,
                                end = s1,
                            ),
                        )
                    }
                }

                // 2) Subtle curved roll-off shading on the front cylinder lip (`lineOffset .. lineOffset + R`)
                if (curl.hasValidCrest && edgeFade > 0.01f && curl.keptFrontPoly.size >= 3) {
                    val keptPath = fillPolygonPath(curl.keptFrontPoly, frameCache.keptPath)
                    val lipStart = Offset(curl.crestMid.x - nx * r, curl.crestMid.y - ny * r)
                    val lipEnd = curl.crestMid
                    clipPath(keptPath) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Transparent,
                                    0.55f to Color.Black.copy(alpha = 0.06f * edgeFade),
                                    1.00f to Color.Black.copy(alpha = 0.20f * edgeFade),
                                ),
                                start = lipStart,
                                end = lipEnd,
                            ),
                        )
                    }
                }

                // 3) True 3D cylindrical rolled back-side paper sheet with drawBitmapMesh & specular tube lighting
                if (curl.hasValidCrest && edgeFade > 0.01f && curl.backSilhouettePts.size >= 3) {
                    val backPath = fillPolygonPath(curl.backSilhouettePts, frameCache.backPath)

                    if (curl.keptFrontPoly.size >= 3) {
                        val keptPath = fillPolygonPath(curl.keptFrontPoly, frameCache.keptPath)
                        val backReach = ((curl.maxD - curl.halfPiR) + r * 1.4f).coerceAtLeast(r * 2f)
                        val k0 = curl.crestMid
                        val k1 = Offset(k0.x - nx * backReach, k0.y - ny * backReach)
                        clipPath(keptPath) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Black.copy(alpha = 0.26f * edgeFade),
                                        0.35f to Color.Black.copy(alpha = 0.13f * edgeFade),
                                        0.75f to Color.Black.copy(alpha = 0.04f * edgeFade),
                                        1.00f to Color.Transparent,
                                    ),
                                    start = k0,
                                    end = k1,
                                ),
                            )
                        }
                    }

                    drawPath(
                        path = backPath,
                        color = Color.Black.copy(alpha = 0.16f * edgeFade),
                        style = Stroke(width = 18f),
                    )
                    drawPath(
                        path = backPath,
                        color = Color.Black.copy(alpha = 0.06f * edgeFade),
                        style = Stroke(width = 34f),
                    )

                    clipPath(backPath) {
                        drawRect(theme.pageBg)

                        if (backBmp != null && !backBmp.isRecycled) {
                            drawIntoCanvas { canvas ->
                                drawCylindricalBackBitmapMesh(
                                    nativeCanvas = canvas.nativeCanvas,
                                    bmp = backBmp,
                                    curl = curl,
                                    mirrorHorizontal = mirrorBackUv,
                                    alpha = backAlpha,
                                    colorFilter = colorFilter,
                                    verts = meshVertices,
                                    paint = meshPaint,
                                )
                            }
                        }

                        val tubeStart = curl.crestMid
                        val tubeSpan = (r * 1.85f).coerceAtLeast(30f)
                        val tubeEnd = Offset(tubeStart.x - nx * tubeSpan, tubeStart.y - ny * tubeSpan)
                        val hiAlpha = if (theme.isDark) 0.28f else 0.82f
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black.copy(alpha = 0.36f * edgeFade),
                                    0.14f to Color.Black.copy(alpha = 0.13f * edgeFade),
                                    0.34f to Color.White.copy(alpha = hiAlpha * edgeFade),
                                    0.52f to Color.White.copy(alpha = hiAlpha * 0.45f * edgeFade),
                                    0.72f to Color.Black.copy(alpha = 0.25f * edgeFade),
                                    0.90f to Color.Black.copy(alpha = 0.08f * edgeFade),
                                    1.00f to Color.Transparent,
                                ),
                                start = tubeStart,
                                end = tubeEnd,
                            ),
                        )
                    }

                    drawPath(
                        path = backPath,
                        color = theme.mutedText.copy(alpha = 0.24f * edgeFade),
                        style = Stroke(width = 1.4f),
                    )
                    drawLine(
                        color = Color.White.copy(alpha = (if (theme.isDark) 0.14f else 0.40f) * edgeFade),
                        start = curl.crestStart,
                        end = curl.crestEnd,
                        strokeWidth = 1.8f,
                    )
                }
            }
        }
    }
}

private class CurvedPageClipShape(
    private val spread: Boolean,
    private val turnDir: Int,
    private val progress: Float,
    private val touchY: Float,
    private val cache: CurlFrameCache,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val curl = cache.getOrCompute(w, h, spread, turnDir, progress, touchY)
        val keptPath = fillPolygonPath(curl.keptFrontPoly, cache.clipKeptPath)
        if (!spread) return Outline.Generic(keptPath)
        val sp = cache.clipStationaryPath
        sp.rewind()
        if (turnDir > 0) {
            sp.moveTo(0f, 0f)
            sp.lineTo(w * 0.5f, 0f)
            sp.lineTo(w * 0.5f, h)
            sp.lineTo(0f, h)
        } else {
            sp.moveTo(w * 0.5f, 0f)
            sp.lineTo(w, 0f)
            sp.lineTo(w, h)
            sp.lineTo(w * 0.5f, h)
        }
        sp.close()
        return if (curl.keptFrontPoly.size >= 3) {
            cache.clipCombinedPath.rewind()
            cache.clipCombinedPath.op(sp, keptPath, PathOperation.Union)
            Outline.Generic(cache.clipCombinedPath)
        } else {
            Outline.Generic(sp)
        }
    }
}

@Composable
internal fun BookSheetFrame(
    theme: BookTheme,
    spread: Boolean,
    leftBmp: Bitmap?,
    rightBmp: Bitmap?,
    leftPageNum: Int,
    rightPageNum: Int?,
    totalPages: Int,
    title: String,
    colorFilter: ColorFilter?,
    shimmer: Float,
    modifier: Modifier = Modifier,
    leftBookmarked: Boolean = false,
    rightBookmarked: Boolean = false,
    immersive: Boolean = false,
) {
    Box(modifier.background(theme.pageBg)) {
        Column(Modifier.fillMaxSize()) {
            if (spread) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (immersive) 0.dp else 2.dp),
                ) {
                    BookPageSurface(
                        bmp = leftBmp,
                        pageNum = leftPageNum,
                        bookmarked = leftBookmarked,
                        colorFilter = colorFilter,
                        theme = theme,
                        shimmer = shimmer,
                        immersive = immersive,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    Box(
                        Modifier
                            .width(if (immersive) 10.dp else 14.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = if (theme.isDark) 0.42f else 0.14f),
                                        Color.Black.copy(alpha = if (theme.isDark) 0.25f else 0.07f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    if (rightPageNum != null) {
                        BookPageSurface(
                            bmp = rightBmp,
                            pageNum = rightPageNum,
                            bookmarked = rightBookmarked,
                            colorFilter = colorFilter,
                            theme = theme,
                            shimmer = shimmer,
                            immersive = immersive,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    } else {
                        Box(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else {
                BookPageSurface(
                    bmp = leftBmp,
                    pageNum = leftPageNum,
                    bookmarked = leftBookmarked,
                    colorFilter = colorFilter,
                    theme = theme,
                    shimmer = shimmer,
                    immersive = immersive,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BookPageSurface(
    bmp: Bitmap?,
    pageNum: Int,
    bookmarked: Boolean,
    colorFilter: ColorFilter?,
    theme: BookTheme,
    shimmer: Float,
    immersive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(bmp) {
        bmp?.takeUnless { it.isRecycled }?.asImageBitmap()
    }
    Box(
        modifier = modifier
            .then(if (immersive) Modifier else Modifier.clip(RoundedCornerShape(8.dp)))
            .background(theme.pageBg),
        contentAlignment = Alignment.Center,
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Book page $pageNum",
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (bookmarked) {
            Spacer(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp)
                    .width(12.dp)
                    .fillMaxHeight(0.045f)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height.coerceAtLeast(18.dp.toPx()).coerceAtMost(26.dp.toPx())
                        val notch = w * 0.42f
                        val dx = 1.2.dp.toPx()
                        val dy = 2.dp.toPx()
                        val topLipH = 2.dp.toPx()
                        val shadowPath = Path().apply {
                            moveTo(dx, dy)
                            lineTo(w + dx, dy)
                            lineTo(w + dx, h + dy)
                            lineTo(w * 0.5f + dx, h - notch + dy)
                            lineTo(dx, h + dy)
                            close()
                        }
                        val ribbonPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h)
                            lineTo(w * 0.5f, h - notch)
                            lineTo(0f, h)
                            close()
                        }
                        val ribbonBrush = Brush.verticalGradient(
                            0.0f to Color(0xFFB91C1C),
                            0.15f to Color(0xFFEF4444),
                            0.75f to Color(0xFFDC2626),
                            1.0f to Color(0xFF991B1B),
                            startY = 0f,
                            endY = h,
                        )
                        val shadowColor = Color.Black.copy(alpha = if (theme.isDark) 0.45f else 0.22f)
                        val crestColor = Color.Black.copy(alpha = 0.24f)
                        val sheenColor = Color.White.copy(alpha = 0.24f)
                        val sheenLeft = w * 0.18f
                        val sheenW = w * 0.16f
                        val sheenH = (h - notch * 0.72f - topLipH).coerceAtLeast(2f)
                        onDrawBehind {
                            drawPath(shadowPath, color = shadowColor)
                            drawPath(path = ribbonPath, brush = ribbonBrush)
                            drawRect(color = crestColor, topLeft = Offset.Zero, size = Size(w, topLipH))
                            drawRect(color = sheenColor, topLeft = Offset(sheenLeft, topLipH), size = Size(sheenW, sheenH))
                        }
                    },
            )
        }
    }
}
