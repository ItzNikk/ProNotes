package com.pronotes.app.editor

import android.graphics.Path
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.runtime.Immutable
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.pillStar
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.ScribbleSensitivity
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

typealias Pt = Pair<Float, Float>

/** Tunable thresholds for hold gestures, loop selection, scribble-to-erase, and palm rejection. */
@Immutable
data class GestureConfig(
    val holdDelayMs: Long = 380L,
    val holdSlopDp: Float = 14f,
    val circleWindowMs: Long = 12_000L,
    val circleHoldDelayMs: Long = 680L,
    val circleEndRadiusDp: Float = 36f,
    val loopClosingRatio: Float = 0.38f,
    val overlapLoopClosingRatio: Float = 0.28f,
    val overlapMinLengthRatio: Float = 2.0f,
    val minLoopSizePx: Float = 26f,
    val minLoopScreenWdp: Float = 36f,
    val minLoopScreenHdp: Float = 26f,
    val scribbleSensitivity: ScribbleSensitivity = ScribbleSensitivity.BALANCED,
    val scribbleMinLengthPx: Float = 84f,
    val scribbleMaxNetDispRatio: Float = 0.34f,
    val palmRejectionWindowMs: Long = 300L,
) {
    companion object {
        fun fromSensitivity(sensitivity: ScribbleSensitivity): GestureConfig = when (sensitivity) {
            ScribbleSensitivity.GENTLE -> GestureConfig(
                scribbleSensitivity = sensitivity,
                scribbleMinLengthPx = 115f,
                scribbleMaxNetDispRatio = 0.26f,
            )
            ScribbleSensitivity.BALANCED -> GestureConfig(
                scribbleSensitivity = sensitivity,
                scribbleMinLengthPx = 84f,
                scribbleMaxNetDispRatio = 0.34f,
            )
            ScribbleSensitivity.INSTANT -> GestureConfig(
                scribbleSensitivity = sensitivity,
                scribbleMinLengthPx = 54f,
                scribbleMaxNetDispRatio = 0.40f,
            )
        }

        fun fromSettings(settings: AppSettings): GestureConfig =
            fromSensitivity(settings.scribbleSensitivity).copy(
                loopClosingRatio = if (settings.lassoTouching) 0.42f else 0.38f,
            )
    }
}

private fun dist(a: Pt, b: Pt) = hypot(a.first - b.first, a.second - b.second)

fun pathLength(pts: List<Pt>): Float {
    var l = 0f
    for (i in 1 until pts.size) l += dist(pts[i - 1], pts[i])
    return l
}

private data class Box(val l: Float, val t: Float, val r: Float, val b: Float) {
    val w get() = r - l
    val h get() = b - t
    val cx get() = (l + r) / 2f
    val cy get() = (t + b) / 2f
    val diag get() = hypot(w, h)
}

private fun box(pts: List<Pt>): Box {
    var l = Float.MAX_VALUE; var t = Float.MAX_VALUE
    var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
    for ((x, y) in pts) {
        l = min(l, x); t = min(t, y); r = max(r, x); b = max(b, y)
    }
    return Box(l, t, r, b)
}

/** Single closing rule shared by shape recognition, lasso candidate checks, and circle selection. */
fun isClosedLoop(pts: List<Pt>, config: GestureConfig = GestureConfig()): Boolean {
    if (pts.size < 8) return false
    val bx = box(pts)
    val size = max(bx.w, bx.h)
    if (size <= config.minLoopSizePx) return false
    if (dist(pts.first(), pts.last()) < size * config.loopClosingRatio) return true
    val end = pts.last()
    val early = pts.subList(0, pts.size / 3)
    return early.any { dist(it, end) < size * config.overlapLoopClosingRatio } &&
        pathLength(pts) > size * config.overlapMinLengthRatio
}

/**
 * Unified state machine for circle-to-select (both live hold before lift and quick press-and-hold
 * immediately after drawing a closed loop).
 */
class CircleDetector {
    data class Candidate(
        val strokeKey: Any,
        val page: Int,
        val targetIds: Set<Long>,
        val loop: List<Pt>,
        val endX: Float,
        val endY: Float,
        val createdAtMs: Long,
        var itemId: Long = -1L,
        var pendingRemoval: Boolean = false,
    )

    sealed interface State {
        data object Idle : State
        data class CandidateReady(val candidate: Candidate) : State
        data class HoldArmed(
            val candidate: Candidate,
            val downX: Float,
            val downY: Float,
            val armedAtMs: Long,
        ) : State
    }

    var state: State = State.Idle
        private set

    fun isValidLoopCandidate(
        pts: List<Pt>,
        scale: Float,
        density: Float,
        config: GestureConfig = GestureConfig(),
    ): Boolean {
        if (pts.size < 8 || !isClosedLoop(pts, config)) return false
        val bx = box(pts)
        return bx.w * scale > config.minLoopScreenWdp * density &&
            bx.h * scale > config.minLoopScreenHdp * density
    }

    fun offerCandidate(
        strokeKey: Any,
        page: Int,
        targetIds: Set<Long>,
        loop: List<Pt>,
        nowMs: Long,
    ): Candidate? {
        if (loop.isEmpty() || targetIds.isEmpty()) return null
        val end = loop.last()
        val candidate = Candidate(
            strokeKey = strokeKey,
            page = page,
            targetIds = targetIds,
            loop = ArrayList(loop),
            endX = end.first,
            endY = end.second,
            createdAtMs = nowMs,
        )
        state = State.CandidateReady(candidate)
        return candidate
    }

    /**
     * Associates the asynchronously persisted [itemId] with the active candidate (if matching [strokeKey]).
     * Returns true if the user already triggered circle-select before persistence finished, meaning the
     * item should be removed instead of kept on the page.
     */
    fun attachItemId(strokeKey: Any, itemId: Long): Boolean {
        val candidate = activeCandidateUnchecked() ?: return false
        if (candidate.strokeKey != strokeKey) return false
        candidate.itemId = itemId
        return candidate.pendingRemoval
    }

    fun activeCandidate(nowMs: Long, config: GestureConfig): Candidate? {
        val c = activeCandidateUnchecked() ?: return null
        if (state is State.CandidateReady && nowMs - c.createdAtMs > config.circleWindowMs) {
            state = State.Idle
            return null
        }
        return c
    }

    fun isHoldArmed(): Boolean = state is State.HoldArmed

    fun tryArmHold(
        px: Float,
        py: Float,
        nowMs: Long,
        isPen: Boolean,
        density: Float,
        config: GestureConfig,
        mapPagePointToScreen: (page: Int, x: Float, y: Float) -> Pt,
    ): Boolean {
        val candidate = activeCandidate(nowMs, config) ?: return false
        if (!isPen && candidate.loop.size < 4) {
            reset()
            return false
        }
        val thresh = config.circleEndRadiusDp * density
        val loop = candidate.loop
        var minD = Float.MAX_VALUE
        if (loop.size == 1) {
            val s = mapPagePointToScreen(candidate.page, loop[0].first, loop[0].second)
            minD = hypot(px - s.first, py - s.second)
        } else if (loop.size >= 2) {
            // Check distance to ANY part along the raw shape perimeter (step sub-sampled for O(1)-feel speed)
            val step = (loop.size / 48).coerceAtLeast(1)
            var prev = mapPagePointToScreen(candidate.page, loop[0].first, loop[0].second)
            var idx = step
            while (idx < loop.size) {
                val cur = mapPagePointToScreen(candidate.page, loop[idx].first, loop[idx].second)
                val d = segDist(px to py, prev, cur)
                if (d < minD) minD = d
                prev = cur
                idx += step
            }
            val lastScreen = mapPagePointToScreen(candidate.page, loop.last().first, loop.last().second)
            val dLast = segDist(px to py, prev, lastScreen)
            if (dLast < minD) minD = dLast
        }
        val near = minD <= thresh
        if (!near) {
            return false
        }
        state = State.HoldArmed(candidate, px, py, nowMs)
        return true
    }

    fun shouldCancelHoldOnMove(px: Float, py: Float, slopPx: Float): Boolean {
        val armed = state as? State.HoldArmed ?: return false
        return hypot(px - armed.downX, py - armed.downY) > slopPx
    }

    /** Fires selection from the armed post-lift hold and clears detector state. */
    fun triggerArmedHold(): Pair<Candidate, Pt>? {
        val armed = state as? State.HoldArmed ?: return null
        armed.candidate.pendingRemoval = true
        state = State.Idle
        return armed.candidate to (armed.downX to armed.downY)
    }

    fun cancelHold() {
        if (state is State.HoldArmed) state = State.Idle
    }

    fun reset() {
        state = State.Idle
    }

    private fun activeCandidateUnchecked(): Candidate? = when (val s = state) {
        is State.Idle -> null
        is State.CandidateReady -> s.candidate
        is State.HoldArmed -> s.candidate
    }
}

/** Ramer-Douglas-Peucker simplification of an open polyline. */
private fun simplify(pts: List<Pt>, eps: Float): List<Pt> {
    if (pts.size < 3) return pts
    val a = pts.first(); val b = pts.last()
    var maxD = 0f; var idx = 0
    for (i in 1 until pts.size - 1) {
        val d = segDist(pts[i], a, b)
        if (d > maxD) { maxD = d; idx = i }
    }
    return if (maxD > eps) {
        val left = simplify(pts.subList(0, idx + 1), eps)
        val right = simplify(pts.subList(idx, pts.size), eps)
        left.dropLast(1) + right
    } else listOf(a, b)
}

/** Distance from [p] to the segment a-b (works when a == b). */
private fun segDist(p: Pt, a: Pt, b: Pt): Float {
    val vx = b.first - a.first; val vy = b.second - a.second
    val len2 = vx * vx + vy * vy
    if (len2 < 1e-6f) return dist(p, a)
    val t = (((p.first - a.first) * vx + (p.second - a.second) * vy) / len2).coerceIn(0f, 1f)
    return hypot(p.first - (a.first + vx * t), p.second - (a.second + vy * t))
}

private fun turnAngle(prev: Pt, cur: Pt, next: Pt): Double {
    val a1 = atan2((cur.second - prev.second).toDouble(), (cur.first - prev.first).toDouble())
    val a2 = atan2((next.second - cur.second).toDouble(), (next.first - cur.first).toDouble())
    var d = Math.toDegrees(abs(a2 - a1))
    if (d > 180) d = 360 - d
    return d   // 0 = straight on, 180 = full reversal
}

/**
 * Corners of a closed hand-drawn loop. The loop is cut at the point farthest from the
 * start so both halves are open polylines, then each half is simplified.
 */
private fun closedCorners(raw: List<Pt>, eps: Float): List<Pt> {
    val start = raw.first()
    val far = raw.indices.maxByOrNull { dist(raw[it], start) } ?: return emptyList()
    if (far == 0) return emptyList()
    val a = simplify(raw.subList(0, far + 1), eps)
    val b = simplify(raw.subList(far, raw.size) + listOf(start), eps)
    val corners = (a.dropLast(1) + b.dropLast(1)).toMutableList()
    // Drop near-duplicates and corners that are really straight lines.
    var changed = true
    while (changed && corners.size > 3) {
        changed = false
        for (i in corners.indices) {
            val prev = corners[(i - 1 + corners.size) % corners.size]
            val cur = corners[i]
            val next = corners[(i + 1) % corners.size]
            if (dist(prev, cur) < eps * 1.15f || turnAngle(prev, cur, next) < 24.0) {
                corners.removeAt(i); changed = true; break
            }
        }
    }
    return corners
}

/** Mean distance from the stroke to a closed polygon, relative to its size. */
private fun polygonError(raw: List<Pt>, poly: List<Pt>, diag: Float): Float {
    if (poly.size < 3) return Float.MAX_VALUE
    var sum = 0f
    for (p in raw) {
        var best = Float.MAX_VALUE
        for (i in poly.indices) best = min(best, segDist(p, poly[i], poly[(i + 1) % poly.size]))
        sum += best
    }
    return sum / raw.size / diag
}

/**
 * Turns a hand-drawn stroke into a clean shape: line, arrow, elbow/zig-zag, triangle,
 * rectangle, square, diamond, pentagon, hexagon, star, circle, or ellipse.
 *
 * Uses uniform arc-length resampling, loop overshoot trimming, and head-to-head geometric
 * fitting across canonical shape templates so common shapes (circle, square, rectangle,
 * triangle) snap reliably instead of collapsing into irregular polygons.
 */
object ShapeRecognizer {
    /**
     * Recognizes a hand-drawn stroke and returns one or more crisp strokes (e.g. two strokes for a
     * single-stroke hand-drawn arrow: shaft + arrowhead).
     */
    fun recognizeMulti(
        rawInput: List<Pt>,
        forceNearest: Boolean = false,
        isHoldSnap: Boolean = false,
    ): List<List<Pt>>? {
        if (rawInput.size < 4) return null
        val bxRaw = box(rawInput)
        val diagRaw = bxRaw.diag.coerceAtLeast(1f)
        if ((forceNearest || isHoldSnap) && diagRaw < 16f) return null

        // Strip stationary stylus hold-dwell tremor points at the stroke end & gently smooth micro-jitter
        val cleaned = trimHoldDwellTail(rawInput, diagRaw)
        val raw = smoothPreserveEnds(cleaned)
        if (raw.size < 4) return null
        val len = pathLength(raw)
        if (len < 20f) return null
        val bx0 = box(raw)
        val diag0 = bx0.diag.coerceAtLeast(1f)

        val start = raw.first()
        val end = raw.last()
        val endDist = dist(start, end)
        val straightRatio = endDist / len

        // 1. Straight line (with 90th-percentile perpendicular deviation check + 8° axis snapping).
        val p90LineDev = percentileLineDeviation(raw, start, end, 0.90f)
        val lineRatioThresh = if (isHoldSnap) 0.87f else 0.90f
        val lineSoftRatio = if (isHoldSnap) 0.80f else 0.84f
        val lineSoftDev = if (isHoldSnap) max(diag0 * 0.062f, 13f) else max(diag0 * 0.048f, 10f)
        if (straightRatio > lineRatioThresh || (straightRatio > lineSoftRatio && p90LineDev < lineSoftDev)) {
            return listOf(densify(listOf(start, snapAxisEnd(start, end))))
        }

        // 2. Single-stroke hand-drawn arrow: straight shaft + acute V/chevron tip at the end.
        detectSingleStrokeArrow(raw, len, diag0)?.let { return it }

        val closed = isClosedLoop(raw)
        val gapFactor = if (isHoldSnap || forceNearest) 0.65f else 0.58f
        val minPerimFactor = if (isHoldSnap || forceNearest) 1.62f else 1.75f
        val nearlyClosed = closed || (endDist < max(bx0.w, bx0.h) * gapFactor && len > max(bx0.w, bx0.h) * minPerimFactor)

        if (!nearlyClosed) {
            // Open elbow or zig-zag made of 2–3 straight segments.
            val pts = simplify(raw, diag0 * 0.06f)
            if (pts.size in 3..4 && abs(pathLength(pts) - len) / len < 0.14f) return listOf(densify(pts))
            // Smooth open circular arc (curved line / parenthesis / dome) when user deliberately holds
            if (isHoldSnap || forceNearest) {
                fitCircularArc(raw, diag0)?.let { return listOf(it) }
            }
            if (forceNearest || isHoldSnap) {
                if (straightRatio >= 0.72f && endDist >= 20f) {
                    return listOf(densify(listOf(start, snapAxisEnd(start, end))))
                }
                val relaxedPts = simplify(raw, diag0 * 0.08f)
                if (relaxedPts.size in 3..4 && abs(pathLength(relaxedPts) - len) / len < 0.24f) {
                    return listOf(densify(relaxedPts))
                }
            }
            return null
        }

        // 3. Clean closed loop: trim small overshoot tail and resample uniformly by arc length
        //    so slow dwell points while holding the stylus never bias centroids or fit errors.
        val trimmed = trimLoopOvershoot(raw, diag0)
        val sample = resampleUniform(trimmed, 96)
        val bx = box(sample)
        val diag = bx.diag.coerceAtLeast(1f)
        if (bx.w < 6f || bx.h < 6f) {
            return listOf(densify(listOf(start, snapAxisEnd(start, end))))
        }

        // Compute loop area & isoperimetric circularity (circle = 1.0, square = 0.785, triangle <= 0.605)
        val area = polygonAreaAbs(sample)
        val perim = pathLength(sample) + dist(sample.last(), sample.first())
        val circularity = if (perim > 1f) (4f * Math.PI.toFloat() * area) / (perim * perim) else 0f

        // --- Candidate 1: Five-pointed star (check via corners OR radial peak/valley cadence) ---
        val rawCorners = closedCorners(sample, diag * 0.055f)
        val rawPolyErr = polygonError(sample, rawCorners, diag)
        if (rawCorners.size in 9..11 && rawPolyErr < if (forceNearest) 0.085f else 0.055f) {
            val d = rawCorners.map { hypot(it.first - bx.cx, it.second - bx.cy) }
            val n = rawCorners.size
            val alternates = d.indices.count { i -> (d[i] > d[(i + 1) % n]) != (d[(i + 1) % n] > d[(i + 2) % n]) } >= n - 2
            if (alternates) return ShapeBuilder.build(ShapeKind.STAR, bx.l, bx.t, bx.r, bx.b)
        }
        detectRadialStar(sample, bx, diag, forceNearest)?.let { return it }

        // --- Candidate 2: Circle / Ellipse (centroid + axis-aligned semi-axes fit) ---
        var meanX = 0f
        var meanY = 0f
        for ((x, y) in sample) {
            meanX += x
            meanY += y
        }
        meanX /= sample.size
        meanY /= sample.size
        // Blend centroid with bounding-box center so slight asymmetry doesn't shift the circle off the ink
        val ecx = meanX * 0.55f + bx.cx * 0.45f
        val ecy = meanY * 0.55f + bx.cy * 0.45f
        val erx = bx.w * 0.5f
        val ery = bx.h * 0.5f
        val ellipseOutline = ellipse(ecx, ecy, erx, ery, snapCircleRatio = 0.22f)
        val ellipseErr = meanCurveDist(sample, ellipseOutline, diag)

        // --- Candidate 3: Axis-aligned Square / Rectangle ---
        val rectPoly = axisAlignedRectCorners(bx, snapSquareRatio = 0.20f)
        val rectErr = polygonError(sample, rectPoly, diag)
        val rectCornerCoverage = cornerNeighborhoodCoverage(sample, rectPoly, diag * 0.24f)

        // --- Candidate 4: Diamond (45° rhombus) ---
        val diamondPoly = listOf(bx.cx to bx.t, bx.r to bx.cy, bx.cx to bx.b, bx.l to bx.cy)
        val diamondErr = polygonError(sample, diamondPoly, diag)
        val diamondCoverage = cornerNeighborhoodCoverage(sample, diamondPoly, diag * 0.24f)

        // --- Candidate 5: Oriented (rotated) Rectangle (only when user drew a clearly tilted box) ---
        val obbPoly = orientedBoundingRect(sample)
        val obbErr = if (obbPoly != null) polygonError(sample, obbPoly, diag) else Float.MAX_VALUE
        val obbCoverage = if (obbPoly != null) cornerNeighborhoodCoverage(sample, obbPoly, diag * 0.24f) else 0

        // --- Candidate 6: Best 3-vertex Triangle ---
        val triPoly = fitBestTriangle(sample)
        val triErr = if (triPoly != null) polygonError(sample, triPoly, diag) else Float.MAX_VALUE
        val triCoverage = if (triPoly != null) cornerNeighborhoodCoverage(sample, triPoly, diag * 0.24f) else 0

        // --- Candidate 7: Clean Pentagon / Hexagon (strict corner sharpness required) ---
        val strictCorners = closedCorners(sample, diag * 0.075f)
        val sharpPolyCandidate: Pair<List<Pt>, Float>? = if (strictCorners.size in 5..6) {
            val allSharp = strictCorners.indices.all { i ->
                val prev = strictCorners[(i - 1 + strictCorners.size) % strictCorners.size]
                val cur = strictCorners[i]
                val next = strictCorners[(i + 1) % strictCorners.size]
                turnAngle(prev, cur, next) >= 42.0
            }
            if (allSharp) {
                val err = polygonError(sample, strictCorners, diag)
                strictCorners to err
            } else null
        } else null

        // Sharp-corner peak counter using multi-step chord tangents (0-1 for smooth ovals/circles, 3 for triangles, 4 for rects/diamonds)
        val sharpCornerCount = countSharpCorners(sample)
        val orientedEllipseOutline = fitOrientedEllipse(sample, diag)
        val orientedEllipseErr = if (orientedEllipseOutline != null) meanCurveDist(sample, orientedEllipseOutline, diag) else Float.MAX_VALUE

        // Score every candidate cleanly (lower is better).
        // Combine geometric fit error with corner coverage, circularity, and sharp-corner peak counts.
        data class Candidate(val score: Float, val rawErr: Float, val build: () -> List<Pt>)

        val candidates = ArrayList<Candidate>(7)

        // Circle / Axis-Aligned Ellipse score
        val circleBonus = when {
            sharpCornerCount <= 1 && circularity >= 0.78f -> -0.018f
            circularity >= 0.85f && rectCornerCoverage <= 2 -> -0.015f
            circularity >= 0.80f && rectCornerCoverage <= 2 -> -0.009f
            sharpCornerCount >= 3 && rectCornerCoverage >= 4 && circularity < 0.84f -> +0.018f
            rectCornerCoverage >= 4 && circularity < 0.82f -> +0.015f
            else -> 0f
        }
        candidates += Candidate(
            score = ellipseErr + circleBonus,
            rawErr = ellipseErr,
            build = { ellipseOutline },
        )

        // Tilted / Oriented Ellipse score (for diagonal ovals)
        if (orientedEllipseOutline != null && orientedEllipseErr < ellipseErr * 0.86f) {
            val tiltOvalBonus = if (sharpCornerCount <= 1) -0.014f else +0.006f
            candidates += Candidate(
                score = orientedEllipseErr + tiltOvalBonus,
                rawErr = orientedEllipseErr,
                build = { orientedEllipseOutline },
            )
        }

        // Axis-aligned Square / Rectangle score
        val rectPenalty = when {
            rectCornerCoverage == 4 && sharpCornerCount in 3..5 -> -0.011f
            rectCornerCoverage == 4 -> -0.006f
            rectCornerCoverage == 3 -> +0.009f
            else -> +0.048f // Empty corners => definitely not an axis-aligned rectangle!
        }
        candidates += Candidate(
            score = rectErr + rectPenalty,
            rawErr = rectErr,
            build = { densify(rectPoly + rectPoly.first()) },
        )

        // Diamond score (require all 4 vertices visited & clearly better than circle)
        val diamondPenalty = when {
            diamondCoverage == 4 && sharpCornerCount in 3..5 -> +0.002f
            diamondCoverage == 4 -> +0.006f
            diamondCoverage == 3 -> +0.024f
            else -> +0.062f
        }
        candidates += Candidate(
            score = diamondErr + diamondPenalty,
            rawErr = diamondErr,
            build = { densify(diamondPoly + diamondPoly.first()) },
        )

        // Rotated Rectangle score (only win if clearly better than axis-aligned rect & diamond)
        if (obbPoly != null && obbCoverage >= 3) {
            val obbPenalty = if (obbCoverage == 4 && sharpCornerCount in 3..5) +0.008f else if (obbCoverage == 4) +0.012f else +0.030f
            candidates += Candidate(
                score = obbErr + obbPenalty,
                rawErr = obbErr,
                build = { densify(obbPoly + obbPoly.first()) },
            )
        }

        // Triangle score
        if (triPoly != null && triCoverage == 3) {
            val triBias = when {
                sharpCornerCount in 2..3 && circularity < 0.74f -> -0.010f
                circularity < 0.72f -> -0.005f
                else -> +0.025f
            }
            candidates += Candidate(
                score = triErr + triBias,
                rawErr = triErr,
                build = { densify(snapTriangleBase(triPoly).let { it + it.first() }) },
            )
        }

        // Pentagon / Hexagon score (must beat circle AND square by a real margin)
        if (sharpPolyCandidate != null) {
            val (polyPts, pErr) = sharpPolyCandidate
            if (pErr < ellipseErr * 0.72f && pErr < rectErr * 0.80f) {
                candidates += Candidate(
                    score = pErr + 0.008f,
                    rawErr = pErr,
                    build = { densify(polyPts + polyPts.first()) },
                )
            }
        }

        // --- Candidate 8: Heart (top cleft + twin lobes + pointed bottom apex) ---
        if (hasHeartSignature(sample, bx)) {
            val heartOutline = ShapeBuilder.build(ShapeKind.HEART, bx.l, bx.t, bx.r, bx.b).first()
            val heartErr = meanCurveDist(sample, heartOutline, diag)
            if (heartErr < ellipseErr * 0.96f && heartErr < if (forceNearest) 0.115f else 0.088f) {
                candidates += Candidate(
                    score = heartErr - 0.015f,
                    rawErr = heartErr,
                    build = { heartOutline },
                )
            }
        }

        // --- Candidate 9: Decorative Heading Cloud Border & Puffy Cloud (scalloped multi-lobe perimeter) ---
        val scallopLobes = countScallopLobes(sample, bx)
        if (scallopLobes >= 5 && circularity < 0.86f) {
            val aspect = bx.w / bx.h.coerceAtLeast(1f)
            val cloudBorderOutline = ShapeBuilder.build(ShapeKind.CLOUD_BORDER, bx.l, bx.t, bx.r, bx.b).first()
            val cloudBorderErr = meanCurveDist(sample, cloudBorderOutline, diag)
            val cloudOutline = ShapeBuilder.build(ShapeKind.CLOUD, bx.l, bx.t, bx.r, bx.b).first()
            val cloudErr = meanCurveDist(sample, cloudOutline, diag)

            if ((aspect >= 1.45f || scallopLobes >= 8) &&
                cloudBorderErr < (if (forceNearest) 0.125f else 0.098f) &&
                cloudBorderErr < rectErr * 0.98f
            ) {
                candidates += Candidate(
                    score = cloudBorderErr - 0.018f,
                    rawErr = cloudBorderErr,
                    build = { cloudBorderOutline },
                )
            }
            if (cloudErr < (if (forceNearest) 0.120f else 0.092f) && cloudErr < ellipseErr * 0.96f) {
                candidates += Candidate(
                    score = cloudErr - 0.014f,
                    rawErr = cloudErr,
                    build = { cloudOutline },
                )
            }
        }

        // --- Candidate 10: Speech Bubble (upper body + distinct bottom callout tail) ---
        if (hasSpeechTailSignature(sample, bx)) {
            val speechOutline = ShapeBuilder.build(ShapeKind.SPEECH, bx.l, bx.t, bx.r, bx.b).first()
            val speechErr = meanCurveDist(sample, speechOutline, diag)
            if (speechErr < rectErr * 0.90f && speechErr < ellipseErr * 0.90f && speechErr < if (forceNearest) 0.115f else 0.086f) {
                candidates += Candidate(
                    score = speechErr - 0.010f,
                    rawErr = speechErr,
                    build = { speechOutline },
                )
            }
        }

        val best = candidates.minByOrNull { it.score } ?: return null
        val maxErr = when {
            forceNearest -> 0.135f
            isHoldSnap -> 0.112f
            else -> 0.088f
        }
        if (best.rawErr <= maxErr) {
            return listOf(best.build())
        }
        return null
    }

    fun recognize(raw: List<Pt>, forceNearest: Boolean = false): List<Pt>? =
        recognizeMulti(raw, forceNearest)?.firstOrNull()

    /**
     * Fits a smooth circular arc through an open curved stroke using the circumcircle of
     * (start, arc-length midpoint, end). Rejects S-curves, jagged strokes, and nearly straight lines.
     */
    private fun fitCircularArc(raw: List<Pt>, diag: Float): List<Pt>? {
        if (raw.size < 8 || diag < 28f) return null
        val sample = resampleUniform(raw, 48)
        val p1 = sample.first()
        val p2 = sample[sample.size / 2]
        val p3 = sample.last()
        val chord = dist(p1, p3)
        if (chord < diag * 0.30f) return null

        // Check sagitta (perpendicular bow height of midpoint from chord): must be a noticeable curve
        val sagitta = segDist(p2, p1, p3)
        if (sagitta < chord * 0.10f) return null

        // Circumcenter of (p1, p2, p3)
        val ax = p1.first.toDouble(); val ay = p1.second.toDouble()
        val bx = p2.first.toDouble(); val by = p2.second.toDouble()
        val cx = p3.first.toDouble(); val cy = p3.second.toDouble()
        val d = 2.0 * (ax * (by - cy) + bx * (cy - ay) + cx * (ay - by))
        if (abs(d) < 1e-3) return null
        val a2 = ax * ax + ay * ay
        val b2 = bx * bx + by * by
        val c2 = cx * cx + cy * cy
        val ux = (a2 * (by - cy) + b2 * (cy - ay) + c2 * (ay - by)) / d
        val uy = (a2 * (cx - bx) + b2 * (ax - cx) + c2 * (bx - ax)) / d
        val r = hypot(ax - ux, ay - uy)
        if (r < diag * 0.25 || r > diag * 6.5) return null

        // Verify all sampled points lie close to the fitted circle & sweep monotonically in one angular direction
        var errSum = 0.0
        for ((x, y) in sample) {
            errSum += abs(hypot(x - ux, y - uy) - r)
        }
        val meanRadialErr = (errSum / sample.size) / diag
        if (meanRadialErr > 0.055) return null

        val aStart = atan2(ay - uy, ax - ux)
        val aMid = atan2(by - uy, bx - ux)
        val aEnd = atan2(cy - uy, cx - ux)

        fun normPos(a: Double): Double {
            var v = a % (2.0 * Math.PI)
            if (v < 0.0) v += 2.0 * Math.PI
            return v
        }
        val ccwMid = normPos(aMid - aStart)
        val ccwEnd = normPos(aEnd - aStart)
        val sweep = if (ccwMid < ccwEnd) ccwEnd else ccwEnd - 2.0 * Math.PI
        if (abs(sweep) < Math.toRadians(28.0) || abs(sweep) > Math.toRadians(315.0)) return null

        // Verify curve doesn't zig-zag backwards along the arc
        val steps = 48
        val arcPts = List(steps + 1) { i ->
            val ang = aStart + sweep * (i.toDouble() / steps)
            (ux + r * cos(ang)).toFloat() to (uy + r * sin(ang)).toFloat()
        }
        val curveErr = meanCurveDist(sample, arcPts, diag)
        return if (curveErr <= 0.062f) arcPts else null
    }

    /** Trims clustered stationary stylus-hold dwell jitter at the stroke tail so Hold-to-Snap sees clean geometry. */
    private fun trimHoldDwellTail(raw: List<Pt>, diag: Float): List<Pt> {
        if (raw.size < 8) return raw
        val dwellRadius = max(diag * 0.022f, 4.5f)
        val tail = raw.last()
        var cut = raw.lastIndex
        var sumX = tail.first
        var sumY = tail.second
        var count = 1
        while (cut > 3 && dist(raw[cut - 1], tail) <= dwellRadius) {
            cut--
            sumX += raw[cut].first
            sumY += raw[cut].second
            count++
        }
        if (count <= 2) return raw
        val out = ArrayList<Pt>(cut + 2)
        for (i in 0 until cut) out += raw[i]
        out += (sumX / count) to (sumY / count)
        return out
    }

    /** Light 3-point binomial smoothing preserving exact endpoints so stylus tremor doesn't distort turns. */
    private fun smoothPreserveEnds(pts: List<Pt>): List<Pt> {
        if (pts.size < 5) return pts
        val out = ArrayList<Pt>(pts.size)
        out += pts.first()
        for (i in 1 until pts.lastIndex) {
            val p = pts[i - 1]
            val c = pts[i]
            val n = pts[i + 1]
            out += (p.first * 0.25f + c.first * 0.5f + n.first * 0.25f) to (p.second * 0.25f + c.second * 0.5f + n.second * 0.25f)
        }
        out += pts.last()
        return out
    }

    /** Computes the [percentile] perpendicular distance of stroke points from the chord [a]->[b]. */
    private fun percentileLineDeviation(pts: List<Pt>, a: Pt, b: Pt, percentile: Float): Float {
        if (pts.size < 3) return 0f
        val dists = FloatArray(pts.size) { segDist(pts[it], a, b) }
        dists.sort()
        val idx = ((dists.size - 1) * percentile.coerceIn(0f, 1f)).toInt()
        return dists[idx]
    }

    /** Counts distinct sharp corner peaks along a uniformly resampled closed loop using multi-step chord tangents. */
    private fun countSharpCorners(sample: List<Pt>): Int {
        val n = sample.size
        if (n < 24) return 0
        val step = (n / 18).coerceIn(3, 6)
        val angles = DoubleArray(n) { i ->
            val prev = sample[(i - step + n) % n]
            val cur = sample[i]
            val next = sample[(i + step) % n]
            turnAngle(prev, cur, next)
        }
        val minSep = (n / 10).coerceAtLeast(6)
        val peaks = ArrayList<Int>()
        for (i in 0 until n) {
            val a = angles[i]
            if (a < 44.0) continue
            var isLocalMax = true
            for (d in -3..3) {
                if (d != 0 && angles[(i + d + n) % n] > a) {
                    isLocalMax = false
                    break
                }
            }
            if (isLocalMax) {
                val tooClose = peaks.any { p ->
                    val diff = abs(p - i)
                    min(diff, n - diff) < minSep
                }
                if (!tooClose) peaks += i
            }
        }
        return peaks.size
    }

    /** PCA-aligned oriented ellipse for clearly tilted ovals (>16° from axes). */
    private fun fitOrientedEllipse(pts: List<Pt>, diag: Float): List<Pt>? {
        if (pts.size < 16) return null
        var mx = 0.0; var my = 0.0
        for ((x, y) in pts) { mx += x; my += y }
        mx /= pts.size; my /= pts.size
        var sxx = 0.0; var syy = 0.0; var sxy = 0.0
        for ((x, y) in pts) {
            val dx = x - mx; val dy = y - my
            sxx += dx * dx; syy += dy * dy; sxy += dx * dy
        }
        val theta = 0.5 * atan2(2.0 * sxy, sxx - syy)
        val degMod = ((Math.toDegrees(theta) % 90.0) + 90.0) % 90.0
        if (degMod < 16.0 || degMod > 74.0) return null
        val ux = cos(theta).toFloat(); val uy = sin(theta).toFloat()
        val vx = -uy; val vy = ux
        var minU = Float.MAX_VALUE; var maxU = -Float.MAX_VALUE
        var minV = Float.MAX_VALUE; var maxV = -Float.MAX_VALUE
        for ((x, y) in pts) {
            val dx = x - mx.toFloat(); val dy = y - my.toFloat()
            val u = dx * ux + dy * uy
            val v = dx * vx + dy * vy
            if (u < minU) minU = u; if (u > maxU) maxU = u
            if (v < minV) minV = v; if (v > maxV) maxV = v
        }
        val rx = (maxU - minU) * 0.5f
        val ry = (maxV - minV) * 0.5f
        if (rx < diag * 0.12f || ry < diag * 0.12f) return null
        // Must have a real aspect difference so circles stay circles
        val ratio = max(rx, ry) / min(rx, ry).coerceAtLeast(1f)
        if (ratio < 1.24f) return null
        val cu = (minU + maxU) * 0.5f
        val cv = (minV + maxV) * 0.5f
        val cx = mx.toFloat() + cu * ux + cv * vx
        val cy = my.toFloat() + cu * uy + cv * vy
        val n = 72
        return List(n + 1) { i ->
            val a = 2.0 * Math.PI * i / n
            val lu = (rx * cos(a)).toFloat()
            val lv = (ry * sin(a)).toFloat()
            (cx + lu * ux + lv * vx) to (cy + lu * uy + lv * vy)
        }
    }

    /** Trims small overshoot tail at the end of a hand-drawn closed loop so it doesn't skew bounds or corners. */
    private fun trimLoopOvershoot(raw: List<Pt>, diag: Float): List<Pt> {
        if (raw.size < 14) return raw
        val start = raw.first()
        val half = raw.size / 2
        var bestIdx = raw.lastIndex
        var bestDist = dist(start, raw.last())
        for (i in half until raw.size) {
            val d = dist(start, raw[i])
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        // Only trim if the closest pass to start is genuinely close and leaves most of the loop intact
        return if (bestIdx >= (raw.size * 0.65f).toInt() && bestIdx < raw.lastIndex && bestDist < diag * 0.14f) {
            raw.subList(0, bestIdx + 1)
        } else raw
    }

    /** Resamples a polyline to [count] points spaced evenly by arc length. */
    private fun resampleUniform(pts: List<Pt>, count: Int): List<Pt> {
        if (pts.size <= 2 || count <= 2) return pts
        val total = pathLength(pts)
        if (total < 1e-3f) return pts
        val step = total / (count - 1)
        val out = ArrayList<Pt>(count)
        out += pts.first()
        var accum = 0f
        var prev = pts.first()
        var i = 1
        while (i < pts.size && out.size < count - 1) {
            val cur = pts[i]
            val seg = dist(prev, cur)
            if (accum + seg >= step && seg > 1e-4f) {
                val t = ((step - accum) / seg).coerceIn(0f, 1f)
                val nx = prev.first + (cur.first - prev.first) * t
                val ny = prev.second + (cur.second - prev.second) * t
                val np = nx to ny
                out += np
                prev = np
                accum = 0f
            } else {
                accum += seg
                prev = cur
                i++
            }
        }
        while (out.size < count) out += pts.last()
        return out
    }

    private fun polygonAreaAbs(pts: List<Pt>): Float {
        if (pts.size < 3) return 0f
        var sum = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            sum += a.first * b.second - b.first * a.second
        }
        return abs(sum) * 0.5f
    }

    /** Mean Euclidean distance from each sample point to the nearest point on a dense closed curve, normalized by [diag]. */
    private fun meanCurveDist(sample: List<Pt>, curve: List<Pt>, diag: Float): Float {
        if (sample.isEmpty() || curve.isEmpty()) return Float.MAX_VALUE
        var sum = 0f
        for (p in sample) {
            var best = Float.MAX_VALUE
            for (q in curve) {
                val d = hypot(p.first - q.first, p.second - q.second)
                if (d < best) best = d
            }
            sum += best
        }
        return sum / sample.size / diag
    }

    /** Counts how many polygon corners have at least one sample point within [radius]. */
    private fun cornerNeighborhoodCoverage(sample: List<Pt>, corners: List<Pt>, radius: Float): Int {
        var count = 0
        for (c in corners) {
            if (sample.any { dist(it, c) <= radius }) count++
        }
        return count
    }

    private fun axisAlignedRectCorners(bx: Box, snapSquareRatio: Float): List<Pt> {
        var l = bx.l
        var t = bx.t
        var r = bx.r
        var b = bx.b
        if (abs(bx.w - bx.h) / max(bx.w, bx.h).coerceAtLeast(1f) < snapSquareRatio) {
            val s = (bx.w + bx.h) * 0.5f
            l = bx.cx - s * 0.5f
            r = bx.cx + s * 0.5f
            t = bx.cy - s * 0.5f
            b = bx.cy + s * 0.5f
        }
        return listOf(l to t, r to t, r to b, l to b)
    }

    /** PCA-aligned oriented bounding rectangle (snapped to square if aspect ratio is near 1:1). */
    private fun orientedBoundingRect(pts: List<Pt>): List<Pt>? {
        if (pts.size < 8) return null
        var mx = 0.0; var my = 0.0
        for ((x, y) in pts) { mx += x; my += y }
        mx /= pts.size; my /= pts.size
        var sxx = 0.0; var syy = 0.0; var sxy = 0.0
        for ((x, y) in pts) {
            val dx = x - mx; val dy = y - my
            sxx += dx * dx; syy += dy * dy; sxy += dx * dy
        }
        val theta = 0.5 * atan2(2.0 * sxy, sxx - syy)
        val degMod = ((Math.toDegrees(theta) % 90.0) + 90.0) % 90.0
        // If already near axis-aligned (within 15°), let the axis-aligned rect candidate handle it cleanly
        if (degMod < 15.0 || degMod > 75.0) return null
        val ux = cos(theta).toFloat(); val uy = sin(theta).toFloat()
        val vx = -uy; val vy = ux
        var minU = Float.MAX_VALUE; var maxU = -Float.MAX_VALUE
        var minV = Float.MAX_VALUE; var maxV = -Float.MAX_VALUE
        for ((x, y) in pts) {
            val dx = x - mx.toFloat(); val dy = y - my.toFloat()
            val u = dx * ux + dy * uy
            val v = dx * vx + dy * vy
            if (u < minU) minU = u; if (u > maxU) maxU = u
            if (v < minV) minV = v; if (v > maxV) maxV = v
        }
        var w = maxU - minU
        var h = maxV - minV
        if (w < 8f || h < 8f) return null
        val cu = (minU + maxU) * 0.5f
        val cv = (minV + maxV) * 0.5f
        if (abs(w - h) / max(w, h) < 0.16f) {
            val s = (w + h) * 0.5f
            w = s; h = s
        }
        val hw = w * 0.5f; val hh = h * 0.5f
        fun toPt(u: Float, v: Float): Pt = (mx.toFloat() + u * ux + v * vx) to (my.toFloat() + u * uy + v * vy)
        return listOf(
            toPt(cu - hw, cv - hh),
            toPt(cu + hw, cv - hh),
            toPt(cu + hw, cv + hh),
            toPt(cu - hw, cv + hh),
        )
    }

    /** Finds the best-fitting 3 vertices of a closed loop via 2-pass maximum-area coordinate ascent. */
    private fun fitBestTriangle(pts: List<Pt>): List<Pt>? {
        if (pts.size < 6) return null
        var cx = 0f; var cy = 0f
        for ((x, y) in pts) { cx += x; cy += y }
        cx /= pts.size; cy /= pts.size
        var idxA = 0
        var bestD = -1f
        for (i in pts.indices) {
            val d = hypot(pts[i].first - cx, pts[i].second - cy)
            if (d > bestD) { bestD = d; idxA = i }
        }
        var a = pts[idxA]
        var idxB = idxA
        bestD = -1f
        for (i in pts.indices) {
            val d = dist(a, pts[i])
            if (d > bestD) { bestD = d; idxB = i }
        }
        var b = pts[idxB]
        var idxC = idxA
        var bestArea = -1f
        for (i in pts.indices) {
            val ar = abs(orient2d(a, b, pts[i]))
            if (ar > bestArea) { bestArea = ar; idxC = i }
        }
        var c = pts[idxC]
        // 2-pass coordinate ascent maximizing triangle area over A, B, and C so mid-edge starts converge cleanly
        repeat(2) {
            var bestA = -1f
            for (p in pts) {
                val ar = abs(orient2d(b, c, p))
                if (ar > bestA) { bestA = ar; a = p }
            }
            var bestB = -1f
            for (p in pts) {
                val ar = abs(orient2d(a, c, p))
                if (ar > bestB) { bestB = ar; b = p }
            }
            var bestC = -1f
            for (p in pts) {
                val ar = abs(orient2d(a, b, p))
                if (ar > bestC) { bestC = ar; c = p }
            }
        }
        if (dist(a, b) < 12f || dist(b, c) < 12f || dist(c, a) < 12f) return null
        return listOf(a, b, c)
    }

    /** Gently levels a nearly horizontal triangle base (within 9°) so hand-drawn triangles sit neat and flat. */
    private fun snapTriangleBase(tri: List<Pt>): List<Pt> {
        if (tri.size != 3) return tri
        val out = tri.toMutableList()
        for (i in 0 until 3) {
            val j = (i + 1) % 3
            val p1 = out[i]
            val p2 = out[j]
            val dx = p2.first - p1.first
            val dy = p2.second - p1.second
            val ang = abs(Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())))
            if (ang < 9.0 || ang > 171.0) {
                val midY = (p1.second + p2.second) * 0.5f
                out[i] = p1.first to midY
                out[j] = p2.first to midY
                break
            }
        }
        return out
    }

    /** Snaps nearly horizontal or vertical lines (within 8°) to dead-level / dead-plumb. */
    private fun snapAxisEnd(a: Pt, b: Pt): Pt {
        val dx = b.first - a.first
        val dy = b.second - a.second
        val angDeg = abs(Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())))
        return when {
            angDeg < 8.0 || angDeg > 172.0 -> b.first to a.second
            abs(angDeg - 90.0) < 8.0 -> a.first to b.second
            else -> b
        }
    }

    /** Detects a single-stroke arrow (long straight shaft ending with a sharp acute hook/chevron). */
    private fun detectSingleStrokeArrow(raw: List<Pt>, len: Float, diag: Float): List<List<Pt>>? {
        if (raw.size < 8 || diag < 42f) return null
        val simp = simplify(raw, diag * 0.045f)
        if (simp.size !in 3..4) return null
        val tail = simp.first()
        val tip = simp[1]
        val shaftLen = dist(tail, tip)
        if (shaftLen < len * 0.50f || shaftLen < 36f) return null
        // Verify the shaft portion was drawn fairly straight.
        val tipIdx = raw.indices.minByOrNull { dist(raw[it], tip) } ?: return null
        if (tipIdx < 3 || tipIdx >= raw.lastIndex) return null
        val shaftPath = pathLength(raw.subList(0, tipIdx + 1))
        if (shaftLen / shaftPath.coerceAtLeast(1f) < 0.84f) return null
        val wing1 = simp[2]
        val wingLen = dist(tip, wing1)
        if (wingLen !in (shaftLen * 0.12f)..(shaftLen * 0.50f)) return null
        // Turn angle at the tip must reverse sharply (acute arrowhead barb: 115°..172° turn).
        val turn = turnAngle(tail, tip, wing1)
        if (turn !in 115.0..172.0) return null
        val snappedTip = snapAxisEnd(tail, tip)
        return ShapeBuilder.build(ShapeKind.ARROW, tail.first, tail.second, snappedTip.first, snappedTip.second)
    }

    private fun detectRadialStar(sample: List<Pt>, bx: Box, diag: Float, forceNearest: Boolean): List<List<Pt>>? {
        val n = sample.size
        if (n < 24) return null
        val radii = FloatArray(n) { i -> hypot(sample[i].first - bx.cx, sample[i].second - bx.cy) }
        val smooth = FloatArray(n) { i ->
            (radii[(i - 1 + n) % n] + radii[i] * 2f + radii[(i + 1) % n]) * 0.25f
        }
        val peaks = ArrayList<Float>()
        val valleys = ArrayList<Float>()
        for (i in 0 until n) {
            val prev = smooth[(i - 2 + n) % n]
            val cur = smooth[i]
            val next = smooth[(i + 2) % n]
            if (cur > prev && cur >= next && cur > smooth[(i - 1 + n) % n] && cur >= smooth[(i + 1) % n]) {
                peaks += cur
            } else if (cur < prev && cur <= next && cur < smooth[(i - 1 + n) % n] && cur <= smooth[(i + 1) % n]) {
                valleys += cur
            }
        }
        if (peaks.size !in 4..6 || valleys.size !in 4..6) return null
        val avgPeak = peaks.average().toFloat().coerceAtLeast(1f)
        val avgValley = valleys.average().toFloat()
        if (avgValley / avgPeak > 0.70f) return null
        val starOutline = ShapeBuilder.build(ShapeKind.STAR, bx.l, bx.t, bx.r, bx.b).first()
        val starErr = meanCurveDist(sample, starOutline, diag)
        return if (starErr < if (forceNearest) 0.125f else 0.095f) listOf(starOutline) else null
    }

    private fun hasHeartSignature(sample: List<Pt>, bx: Box): Boolean {
        val aspect = bx.w / bx.h.coerceAtLeast(1f)
        if (aspect !in 0.58f..1.70f) return false
        val upperHalf = sample.filter { it.second < bx.cy }
        if (upperHalf.size < 10) return false
        val leftLobe = upperHalf.filter { it.first < bx.cx - bx.w * 0.08f }
        val rightLobe = upperHalf.filter { it.first > bx.cx + bx.w * 0.08f }
        val centerTop = upperHalf.filter { abs(it.first - bx.cx) <= bx.w * 0.16f }
        if (leftLobe.isEmpty() || rightLobe.isEmpty() || centerTop.isEmpty()) return false
        val leftTopY = leftLobe.minOf { it.second }
        val rightTopY = rightLobe.minOf { it.second }
        val lobeTopAvg = (leftTopY + rightTopY) * 0.5f
        val cleftDipY = centerTop.maxOf { it.second }
        // Must have a genuine inward top cleft between the two upper lobes
        if (cleftDipY - lobeTopAvg < bx.h * 0.075f) return false
        // Bottom apex must narrow toward the horizontal center
        val bottomBand = sample.filter { it.second >= bx.b - bx.h * 0.16f }
        if (bottomBand.isEmpty()) return false
        val bottomSpan = bottomBand.maxOf { it.first } - bottomBand.minOf { it.first }
        val bottomMidX = (bottomBand.maxOf { it.first } + bottomBand.minOf { it.first }) * 0.5f
        return bottomSpan < bx.w * 0.54f && abs(bottomMidX - bx.cx) < bx.w * 0.24f
    }

    private fun countScallopLobes(sample: List<Pt>, bx: Box): Int {
        val n = sample.size
        if (n < 32) return 0
        val rx = (bx.w * 0.5f).coerceAtLeast(1f)
        val ry = (bx.h * 0.5f).coerceAtLeast(1f)
        // Normalized elliptic radius so wide rectangular cloud frames and round clouds both show clear lobe ripples
        val normR = FloatArray(n) { i ->
            val dx = (sample[i].first - bx.cx) / rx
            val dy = (sample[i].second - bx.cy) / ry
            hypot(dx, dy)
        }
        val smooth = FloatArray(n) { i ->
            (normR[(i - 1 + n) % n] + normR[i] * 2f + normR[(i + 1) % n]) * 0.25f
        }
        var lobes = 0
        var lastPeakIdx = -10
        for (i in 0 until n) {
            val cur = smooth[i]
            val p1 = smooth[(i - 1 + n) % n]
            val n1 = smooth[(i + 1) % n]
            val p2 = smooth[(i - 3 + n) % n]
            val n2 = smooth[(i + 3) % n]
            if (cur >= p1 && cur >= n1 && cur > p2 + 0.025f && cur > n2 + 0.025f) {
                if (i - lastPeakIdx >= 4) {
                    lobes++
                    lastPeakIdx = i
                }
            }
        }
        return lobes
    }

    private fun hasSpeechTailSignature(sample: List<Pt>, bx: Box): Boolean {
        val aspect = bx.w / bx.h.coerceAtLeast(1f)
        if (aspect !in 0.75f..2.6f) return false
        val tailBand = sample.filter { it.second >= bx.t + bx.h * 0.76f }
        val bodyBand = sample.filter { it.second <= bx.t + bx.h * 0.72f }
        if (tailBand.size < 3 || bodyBand.size < 16) return false
        val tailSpan = tailBand.maxOf { it.first } - tailBand.minOf { it.first }
        val bodySpan = bodyBand.maxOf { it.first } - bodyBand.minOf { it.first }
        // Speech bubble has a broad upper body and a narrow pointer tail in the bottom quarter
        return bodySpan > bx.w * 0.72f && tailSpan < bx.w * 0.42f && tailBand.minOf { it.first } < bx.cx
    }

    private fun ellipse(cx: Float, cy: Float, rx0: Float, ry0: Float, snapCircleRatio: Float = 0.22f): List<Pt> {
        var rx = rx0
        var ry = ry0
        if (abs(rx - ry) / max(rx, ry).coerceAtLeast(1f) < snapCircleRatio) {
            val r = (rx + ry) * 0.5f
            rx = r
            ry = r
        }
        val n = 96
        return List(n + 1) { i ->
            val a = (i / n.toFloat()) * 2.0 * Math.PI
            (cx + rx * cos(a).toFloat()) to (cy + ry * sin(a).toFloat())
        }
    }
}

private fun densify(corners: List<Pt>, step: Float = 6f): List<Pt> = densifyPublic(corners, step)

/** True when a stroke is nearly straight: tolerant of 1-2 digitizer outliers while rejecting curves and loops. */
fun isNearlyStraight(pts: List<Pt>, tolerance: Float): Boolean {
    if (pts.size < 2) return false
    val a = pts.first(); val b = pts.last()
    val chord = dist(a, b)
    if (chord < 14f) return false
    val len = pathLength(pts).coerceAtLeast(1f)
    if (chord / len < 0.88f) return false
    val dists = pts.map { segDist(it, a, b) }.sorted()
    val p92 = dists[((dists.size - 1) * 0.92f).toInt().coerceIn(0, dists.lastIndex)]
    return p92 <= tolerance
}

/**
 * Evaluates a highlighter stroke for AUTO or STRAIGHT mode.
 * - Trims tiny landing/lift-off hook jitter before fitting so wrist flicks don't skew the line.
 * - Keeps intentional curves, loops, brackets, and L-shapes freehand in AUTO mode.
 * - Uses the median Y / X across the stroke body (not just start/end average) and snaps within ~12.4 deg to level axes.
 */
fun straightenHighlighterLine(
    pts: List<Pt>,
    forceStraight: Boolean,
    brushSize: Float = 24f,
    config: GestureConfig = GestureConfig(),
): Pair<Pt, Pt>? {
    if (pts.size < 2) return null
    val trim = if (pts.size >= 12) (pts.size / 18).coerceIn(1, 3) else 0
    val core = if (trim > 0 && pts.size - trim * 2 >= 4) pts.subList(trim, pts.size - trim) else pts
    val a = core.first()
    val b = core.last()
    val chord = dist(a, b)
    if (chord < 12f) return null

    if (!forceStraight) {
        if (isClosedLoop(pts, config)) return null
        val len = pathLength(core).coerceAtLeast(1f)
        val straightness = chord / len
        if (straightness < 0.88f) return null
        val dists = core.map { segDist(it, a, b) }.sorted()
        val p92 = dists[((dists.size - 1) * 0.92f).toInt().coerceIn(0, dists.lastIndex)]
        val maxDev = max(max(13f, brushSize * 0.56f), min(30f, chord * 0.085f))
        if (p92 > maxDev) return null
    }

    val dx = b.first - a.first
    val dy = b.second - a.second
    // Preserve full horizontal/vertical span of original stroke while centering on trimmed median axis.
    val rawFirst = pts.first()
    val rawLast = pts.last()
    return when {
        abs(dx) > 12f && abs(dy) <= abs(dx) * 0.22f -> {
            val ys = core.map { it.second }.sorted()
            val medY = ys[ys.size / 2]
            val x0 = if (abs(rawFirst.first - a.first) <= brushSize * 1.1f) rawFirst.first else a.first
            val x1 = if (abs(rawLast.first - b.first) <= brushSize * 1.1f) rawLast.first else b.first
            (x0 to medY) to (x1 to medY)
        }
        abs(dy) > 12f && abs(dx) <= abs(dy) * 0.22f -> {
            val xs = core.map { it.first }.sorted()
            val medX = xs[xs.size / 2]
            val y0 = if (abs(rawFirst.second - a.second) <= brushSize * 1.1f) rawFirst.second else a.second
            val y1 = if (abs(rawLast.second - b.second) <= brushSize * 1.1f) rawLast.second else b.second
            (medX to y0) to (medX to y1)
        }
        else -> a to b
    }
}

private data class ScribbleThresholds(
    val minPts: Int,
    val minLen: Float,
    val maxNetRatio: Float,
    val minRev: Int,
    val minAxisRatio: Float,
    val minSharp: Int,
    val minZigRatio: Float,
    val minLoopTurns: Float,
    val minLoopRatio: Float,
)

private fun scribbleThresholds(config: GestureConfig): ScribbleThresholds = when (config.scribbleSensitivity) {
    ScribbleSensitivity.GENTLE -> ScribbleThresholds(
        minPts = 12,
        minLen = config.scribbleMinLengthPx.coerceIn(52f, 80f),
        maxNetRatio = config.scribbleMaxNetDispRatio.coerceAtMost(0.44f).coerceAtLeast(0.32f),
        minRev = 5,
        minAxisRatio = 2.15f,
        minSharp = 5,
        minZigRatio = 2.20f,
        minLoopTurns = 1.85f,
        minLoopRatio = 2.45f,
    )
    ScribbleSensitivity.BALANCED -> ScribbleThresholds(
        minPts = 8,
        minLen = config.scribbleMinLengthPx.coerceIn(32f, 52f),
        maxNetRatio = config.scribbleMaxNetDispRatio.coerceAtMost(0.54f).coerceAtLeast(0.42f),
        minRev = 4,
        minAxisRatio = 1.75f,
        minSharp = 4,
        minZigRatio = 1.85f,
        minLoopTurns = 1.45f,
        minLoopRatio = 2.05f,
    )
    ScribbleSensitivity.INSTANT -> ScribbleThresholds(
        minPts = 7,
        minLen = config.scribbleMinLengthPx.coerceIn(26f, 44f),
        maxNetRatio = config.scribbleMaxNetDispRatio.coerceAtMost(0.58f).coerceAtLeast(0.44f),
        minRev = 4,
        minAxisRatio = 1.60f,
        minSharp = 4,
        minZigRatio = 1.70f,
        minLoopTurns = 1.30f,
        minLoopRatio = 1.90f,
    )
}

/**
 * Returns true when the user is actively in a continuous handwriting cadence (just finished a normal
 * writing stroke moments ago and is continuing forward along the writing line rather than lifting
 * and scratching back over existing ink).
 * Scribble-to-erase is strictly suppressed whenever this returns true.
 */
internal fun isActiveWritingCadence(
    strokePoints: List<Pt>,
    downTimeMs: Long,
    lastInkUpTimeMs: Long,
    lastInkLeft: Float,
    lastInkTop: Float,
    lastInkRight: Float,
    lastInkBottom: Float,
    pageToDp: Float,
): Boolean {
    if (lastInkUpTimeMs <= 0L || strokePoints.isEmpty()) return false
    val gapMs = downTimeMs - lastInkUpTimeMs
    // A brief deliberate pause (>= 400ms) indicates the user stopped writing and intends to erase.
    if (gapMs < 0L || gapMs >= 400L) return false
    val start = strokePoints.first()
    val startX = start.first * pageToDp
    val startY = start.second * pageToDp
    val prevL = lastInkLeft * pageToDp
    val prevT = lastInkTop * pageToDp
    val prevR = lastInkRight * pageToDp
    val prevB = lastInkBottom * pageToDp
    val prevCenterY = (prevT + prevB) * 0.5f
    val prevHeight = (prevB - prevT).coerceAtLeast(14f)
    val sameLineBand = abs(startY - prevCenterY) <= max(28f, prevHeight * 1.5f)
    // If the user lifted the pen and immediately placed it BACK directly onto the previous stroke
    // to scratch out a mistake, allow scribble-to-erase instead of treating it as forward writing.
    val backtrackingOntoLastInk = sameLineBand && startX >= prevL - 14f && startX <= prevR - 2f
    if (backtrackingOntoLastInk) return false
    // Within 190ms of finishing a writing stroke while advancing forward, the user is actively mid-word.
    if (gapMs < 190L) return true
    // Between 190ms and 400ms: still writing if the new stroke begins forward along the same writing line
    // or drops cleanly onto the next line, rather than backtracking directly onto existing ink.
    val advancingRight = startX >= prevR - 4f && startX <= prevR + 68f
    val startingNextLine = startY > prevB + 4f && startY <= prevB + 72f
    return (sameLineBand && advancingRight) || startingNextLine
}

/**
 * Returns true when a stroke marches progressively across the page like normal handwriting
 * (e.g. "m", "w", "M", "W", "minimum", cursive words, or zig-zag baselines) rather than
 * folding back and forth over the same localized spot to erase it.
 */
internal fun isHandwritingProgression(pts: List<Pt>): Boolean {
    if (pts.size < 9) return false
    val bx = box(pts)
    val majorSpan = max(bx.w, bx.h)
    if (majorSpan < 14f) return false

    val n = pts.size
    val t1 = (n / 3).coerceAtLeast(1)
    val t2 = ((n * 2) / 3).coerceAtLeast(t1 + 1)

    fun centroid(from: Int, to: Int): Pt {
        var sx = 0f
        var sy = 0f
        var count = 0
        for (i in from until to.coerceAtMost(n)) {
            sx += pts[i].first
            sy += pts[i].second
            count++
        }
        if (count == 0) return pts.first()
        return (sx / count) to (sy / count)
    }

    val c0 = centroid(0, t1)
    val c1 = centroid(t1, t2)
    val c2 = centroid(t2, n)

    // Project centroids onto the stroke's major axis so gentle perpendicular row-stepping
    // during a horizontal/vertical scrub doesn't look like forward writing progression.
    val horizontal = bx.w >= bx.h
    val c0Maj = if (horizontal) c0.first else c0.second
    val c1Maj = if (horizontal) c1.first else c1.second
    val c2Maj = if (horizontal) c2.first else c2.second
    val d1 = c1Maj - c0Maj
    val d2 = c2Maj - c1Maj
    val majorDrift = abs(c2Maj - c0Maj)

    // Steady forward march along the writing line (first -> middle -> last third advance consistently)
    if (d1 * d2 > 0f && majorDrift >= majorSpan * 0.36f) return true

    // In normal writing ("m", "w", cursive words), the first half and second half occupy mostly
    // disjoint regions along the major axis. A true scribble-to-erase retraces the SAME region
    // repeatedly, so first-half and second-half spans overlap heavily (>= 45%).
    val midIdx = n / 2
    var min1 = Float.MAX_VALUE; var max1 = -Float.MAX_VALUE
    var min2 = Float.MAX_VALUE; var max2 = -Float.MAX_VALUE
    for (i in 0 until midIdx) {
        val v = if (horizontal) pts[i].first else pts[i].second
        if (v < min1) min1 = v
        if (v > max1) max1 = v
    }
    for (i in midIdx until n) {
        val v = if (horizontal) pts[i].first else pts[i].second
        if (v < min2) min2 = v
        if (v > max2) max2 = v
    }
    val overlap = (min(max1, max2) - max(min1, min2)).coerceAtLeast(0f)
    if (majorSpan > 22f && overlap < majorSpan * 0.45f) return true

    return false
}

/**
 * Counts how many distinct passes cross back and forth through the central band of the stroke's
 * principal axis. True scribbles cross their own center repeatedly; normal letters do not.
 */
private fun coreAxisPasses(pts: List<Pt>): Int {
    if (pts.size < 6) return 0
    var mx = 0.0
    var my = 0.0
    for ((x, y) in pts) { mx += x; my += y }
    mx /= pts.size
    my /= pts.size
    var sxx = 0.0
    var syy = 0.0
    var sxy = 0.0
    for ((x, y) in pts) {
        val dx = x - mx
        val dy = y - my
        sxx += dx * dx
        syy += dy * dy
        sxy += dx * dy
    }
    val theta = 0.5 * atan2(2 * sxy, sxx - syy)
    val ux = cos(theta).toFloat()
    val uy = sin(theta).toFloat()
    val proj = pts.map { (x, y) -> x * ux + y * uy }
    val minP = proj.minOrNull() ?: return 0
    val maxP = proj.maxOrNull() ?: return 0
    val extent = maxP - minP
    if (extent < 16f) return 0
    val mid = (minP + maxP) * 0.5f
    val deadBand = extent * 0.14f
    var side = 0
    var passes = 0
    for (v in proj) {
        when {
            v > mid + deadBand -> {
                if (side == -1) passes++
                side = 1
            }
            v < mid - deadBand -> {
                if (side == 1) passes++
                side = -1
            }
        }
    }
    return passes
}

/**
 * Recognizes deliberate horizontal, diagonal, vertical, zig-zag, or dense swirl scrub gestures at screen scale.
 * Strictly guards against accidental triggering during normal handwriting (m, w, 8, B, S, cursive words,
 * slow shading, or tiny letters) by enforcing minimum energetic scrub speed, localized core-band overlap,
 * sharp hairpin reversals, and forward-progression rejection.
 */
internal fun isDeliberateScribble(
    points: List<Pt>,
    pageToDp: Float,
    durationMs: Long,
    config: GestureConfig,
    activeWritingCadence: Boolean = false,
): Boolean {
    if (activeWritingCadence) return false
    val t = scribbleThresholds(config)
    if (durationMs !in 75L..4500L || points.size < t.minPts) return false
    val path = points.map { (x, y) -> x * pageToDp to y * pageToDp }
    val width = path.maxOf { it.first } - path.minOf { it.first }
    val height = path.maxOf { it.second } - path.minOf { it.second }
    val span = maxOf(width, height)
    // Reject tiny dots/ticks or giant whole-page strokes while allowing compact word scrub-outs
    if (span !in 20f..900f) return false
    val length = pathLength(path)
    // A deliberate scrub covers multiple back-and-forth passes across its own bounding span
    if (length < maxOf(t.minLen, span * t.minAxisRatio * 0.84f)) return false

    // Careful writing or shading moves slower than an energetic deliberate scrub-out
    val minSpeedDpPerSec = when (config.scribbleSensitivity) {
        ScribbleSensitivity.GENTLE -> 95f
        ScribbleSensitivity.BALANCED -> 78f
        ScribbleSensitivity.INSTANT -> 52f
    }
    val speedDpPerSec = length * 1000f / durationMs.coerceAtLeast(1L)
    if (speedDpPerSec < minSpeedDpPerSec) return false

    val minLoopCrossings = when (config.scribbleSensitivity) {
        ScribbleSensitivity.GENTLE -> 3
        ScribbleSensitivity.BALANCED -> 2
        ScribbleSensitivity.INSTANT -> 2
    }

    fun countSharpReversals(pts: List<Pt>, diag: Float, minTurnDeg: Double = 114.0): Int {
        val eps = max(1.6f, diag * 0.036f)
        val s = simplify(pts, eps)
        if (s.size < 3) return 0
        var count = 0
        for (i in 1 until s.size - 1) {
            val a = s[i - 1]; val b = s[i]; val c = s[i + 1]
            val abx = b.first - a.first; val aby = b.second - a.second
            val bcx = c.first - b.first; val bcy = c.second - b.second
            val la = hypot(abx, aby); val lb = hypot(bcx, bcy)
            if (la < 5f || lb < 5f) continue
            val cosT = ((abx * bcx + aby * bcy) / (la * lb)).coerceIn(-1f, 1f)
            val turnDeg = Math.toDegrees(kotlin.math.acos(cosT.toDouble()))
            if (turnDeg >= minTurnDeg) count++
        }
        return count
    }

    fun checkCandidate(sub: List<Pt>, allowSlightlyFewerRev: Boolean): Boolean {
        if (sub.size < t.minPts) return false
        val subLen = pathLength(sub)
        if (subLen < t.minLen * 0.85f) return false
        if (isHandwritingProgression(sub)) return false
        val netDisp = dist(sub.first(), sub.last())
        if (netDisp / subLen > t.maxNetRatio) return false
        val subBox = box(sub)
        val major = maxOf(subBox.w, subBox.h).coerceAtLeast(1f)
        val minor = minOf(subBox.w, subBox.h)
        val isElongatedScratch = (minor / major) <= 0.48f
        val sharpTurns = countSharpReversals(sub, subBox.diag, minTurnDeg = 114.0)

        val deliberateMinRev = when (config.scribbleSensitivity) {
            ScribbleSensitivity.GENTLE -> 4
            ScribbleSensitivity.BALANCED -> 3
            ScribbleSensitivity.INSTANT -> if (allowSlightlyFewerRev) 2 else 3
        }
        val passes = coreAxisPasses(sub)
        // Guard rounded figure-8 / letter "B" strokes (3 passes, wide non-elongated aspect ratio):
        // flat elongated back-and-forth scratches trigger at deliberateMinRev passes, while wide/boxy
        // shapes need one extra center pass so single letters never erase accidentally.
        val requiredPasses = if (isElongatedScratch) deliberateMinRev else deliberateMinRev + 1
        val requiredSharp = if (isElongatedScratch) maxOf(2, deliberateMinRev - 1) else maxOf(3, deliberateMinRev)
        val axisMatched = passes >= requiredPasses &&
            axisScribble(sub, deliberateMinRev, t.minAxisRatio * 0.94f) &&
            (passes >= 5 || sharpTurns >= 2 || isElongatedScratch)
        val zigMatched = passes >= requiredPasses &&
            sharpTurns >= requiredSharp &&
            zigZagScribble(sub, requiredSharp, t.minZigRatio * 0.92f, minTurnDeg = 112.0)
        val loopMatched = loopScrubScribble(sub, t.minLoopTurns, t.minLoopRatio) &&
            selfCrossingScribble(sub, minCrossings = minLoopCrossings, minDensityRatio = t.minAxisRatio * 0.85f)
        return axisMatched || zigMatched || loopMatched
    }

    if (checkCandidate(path, allowSlightlyFewerRev = config.scribbleSensitivity == ScribbleSensitivity.INSTANT)) {
        return true
    }
    // Check trimmed/trailing sub-slices so a quick entry or lift-off tail does not block a clean scribble
    if (path.size >= t.minPts + 4) {
        val trimLead = path.subList((path.size / 6).coerceAtLeast(1), path.size)
        if (checkCandidate(trimLead, allowSlightlyFewerRev = false)) return true
        val trimTail = path.subList(0, (path.size - path.size / 6).coerceAtLeast(t.minPts))
        if (checkCandidate(trimTail, allowSlightlyFewerRev = false)) return true
    }
    return false
}

/** Detects dense scratch-outs that cross over their own path repeatedly within a compact region. */
private fun selfCrossingScribble(pts: List<Pt>, minCrossings: Int, minDensityRatio: Float = 2.5f): Boolean {
    val bx = box(pts)
    val diag = bx.diag
    if (diag < 16f || pathLength(pts) < diag * minDensityRatio) return false
    val s = simplify(pts, 4.0f)
    if (s.size < 7) return false
    var crossings = 0
    for (i in 0 until s.size - 3) {
        val a = s[i]; val b = s[i + 1]
        for (j in i + 2 until s.size - 1) {
            if (segmentsIntersect(a, b, s[j], s[j + 1])) {
                crossings++
                if (crossings >= minCrossings) return true
            }
        }
    }
    return false
}

private fun matchesAnyScribblePattern(pts: List<Pt>, t: ScribbleThresholds): Boolean {
    if (isHandwritingProgression(pts)) return false
    val passes = coreAxisPasses(pts)
    return (passes >= t.minRev && axisScribble(pts, t.minRev, t.minAxisRatio)) ||
        (passes >= t.minRev && zigZagScribble(pts, t.minSharp, t.minZigRatio, minTurnDeg = 118.0)) ||
        (loopScrubScribble(pts, t.minLoopTurns, t.minLoopRatio) && selfCrossingScribble(pts, minCrossings = maxOf(4, t.minRev), minDensityRatio = t.minAxisRatio))
}

/**
 * A fast back-and-forth zig-zag, diagonal cross-out, or tight circular scrub means "erase this".
 * Normal handwriting advances along a baseline and is filtered by net-displacement, progression,
 * core-band overlap, and canvas-ink-underneath checks.
 */
fun isScribble(
    pts: List<Pt>,
    config: GestureConfig = GestureConfig(),
): Boolean {
    val t = scribbleThresholds(config)
    if (pts.size < t.minPts) return false
    val totalLen = pathLength(pts)
    if (totalLen < t.minLen) return false
    if (isHandwritingProgression(pts)) return false
    val netDisp = dist(pts.first(), pts.last())
    if (netDisp / totalLen > t.maxNetRatio) return false

    if (matchesAnyScribblePattern(pts, t)) return true
    for (w in intArrayOf(20, 36, 60)) {
        if (pts.size > w) {
            val sub = pts.subList(pts.size - w, pts.size)
            val subLen = pathLength(sub)
            val subDisp = dist(sub.first(), sub.last())
            if (subLen >= t.minLen && (subDisp / subLen) <= t.maxNetRatio) {
                if (matchesAnyScribblePattern(sub, t)) return true
            }
        }
    }
    return false
}

fun isScribble(
    pts: List<Pt>,
    sensitivity: ScribbleSensitivity,
): Boolean = isScribble(pts, GestureConfig.fromSensitivity(sensitivity))

/**
 * Live continuous scribble detection called while moving: inspects multi-scale trailing windows
 * so users can scrub back and forth (horizontally, diagonally, or in tight circular swirls)
 * and erase without lifting.
 */
fun isLiveScribble(
    pts: List<Pt>,
    config: GestureConfig = GestureConfig(),
): Boolean {
    val t = scribbleThresholds(config)
    if (pts.size < t.minPts) return false
    for (w in intArrayOf(18, 32, 54)) {
        val win = if (pts.size > w) pts.subList(pts.size - w, pts.size) else pts
        if (win.size < t.minPts) continue
        val bx = box(win)
        val diag = bx.diag
        if (diag < 16f) continue
        val len = pathLength(win)
        if (len < t.minLen * 0.90f || len < diag * t.minAxisRatio) continue
        val netDisp = dist(win.first(), win.last())
        if (netDisp / len > t.maxNetRatio) continue

        if (matchesAnyScribblePattern(win, t)) return true
    }
    return false
}

fun isLiveScribble(
    pts: List<Pt>,
    sensitivity: ScribbleSensitivity,
): Boolean = isLiveScribble(pts, GestureConfig.fromSensitivity(sensitivity))

/** Dense scrubbing that does not follow a single axis, e.g. diagonal zig-zags over a word. */
private fun zigZagScribble(
    pts: List<Pt>,
    minSharp: Int = 4,
    minRatio: Float = 2.40f,
    minTurnDeg: Double = 118.0,
): Boolean {
    val bx = box(pts)
    val diag = bx.diag
    if (diag < 16f) return false
    if (pathLength(pts) < diag * minRatio) return false
    val s = simplify(pts, max(1.6f, diag * 0.038f))
    if (s.size < 5) return false
    var sharp = 0
    for (i in 1 until s.size - 1) if (turnAngle(s[i - 1], s[i], s[i + 1]) > minTurnDeg) sharp++
    return sharp >= minSharp
}

/** Tight circular/oval swirling scrub over a word or symbol to erase it. */
private fun loopScrubScribble(pts: List<Pt>, minTurns: Float = 1.90f, minRatio: Float = 2.50f): Boolean {
    val bx = box(pts)
    val diag = bx.diag
    if (diag < 18f) return false
    if (pathLength(pts) < diag * minRatio) return false
    val minSide = min(bx.w, bx.h)
    if (minSide < diag * 0.18f) return false
    val cx = bx.cx
    val cy = bx.cy
    var accum = 0.0
    var prevAng = atan2((pts[0].second - cy).toDouble(), (pts[0].first - cx).toDouble())
    for (i in 1 until pts.size) {
        val (x, y) = pts[i]
        if (hypot(x - cx, y - cy) < diag * 0.06f) continue
        val ang = atan2((y - cy).toDouble(), (x - cx).toDouble())
        var delta = ang - prevAng
        while (delta > Math.PI) delta -= 2.0 * Math.PI
        while (delta < -Math.PI) delta += 2.0 * Math.PI
        accum += delta
        prevAng = ang
    }
    val revolutions = abs(accum) / (2.0 * Math.PI)
    return revolutions >= minTurns
}

private fun axisScribble(pts: List<Pt>, minReversals: Int = 4, minRatio: Float = 2.05f): Boolean {
    var mx = 0.0; var my = 0.0
    for ((x, y) in pts) { mx += x; my += y }
    mx /= pts.size; my /= pts.size
    var sxx = 0.0; var syy = 0.0; var sxy = 0.0
    for ((x, y) in pts) { val dx = x - mx; val dy = y - my; sxx += dx * dx; syy += dy * dy; sxy += dx * dy }
    val theta = 0.5 * atan2(2 * sxy, sxx - syy)
    val ux = cos(theta).toFloat(); val uy = sin(theta).toFloat()
    val proj = pts.map { (x, y) -> x * ux + y * uy }
    val extent = (proj.maxOrNull() ?: 0f) - (proj.minOrNull() ?: 0f)
    if (extent < 16f) return false
    if (pathLength(pts) < extent * minRatio) return false
    val thresh = max(4.2f, extent * 0.18f)
    var dir = 0; var anchor = proj[0]; var reversals = 0
    for (v in proj) {
        when (dir) {
            0 -> if (v - anchor > thresh) { dir = 1; anchor = v } else if (anchor - v > thresh) { dir = -1; anchor = v }
            1 -> if (v > anchor) anchor = v else if (anchor - v > thresh) { reversals++; dir = -1; anchor = v }
            else -> if (v < anchor) anchor = v else if (v - anchor > thresh) { reversals++; dir = 1; anchor = v }
        }
    }
    return reversals >= minReversals
}

private fun orient2d(a: Pt, b: Pt, c: Pt): Float =
    (b.first - a.first) * (c.second - a.second) - (b.second - a.second) * (c.first - a.first)

private fun segmentsIntersect(a: Pt, b: Pt, c: Pt, d: Pt): Boolean {
    if (max(a.first, b.first) < min(c.first, d.first) || max(c.first, d.first) < min(a.first, b.first)) return false
    if (max(a.second, b.second) < min(c.second, d.second) || max(c.second, d.second) < min(a.second, b.second)) return false
    val o1 = orient2d(a, b, c)
    val o2 = orient2d(a, b, d)
    val o3 = orient2d(c, d, a)
    val o4 = orient2d(c, d, b)
    return ((o1 > 0f && o2 < 0f) || (o1 < 0f && o2 > 0f)) &&
        ((o3 > 0f && o4 < 0f) || (o3 < 0f && o4 > 0f))
}

/**
 * High-accuracy polygon lasso selector backed by Android [Region] plus fast AABB rejection,
 * segment-vs-edge boundary crossing (so long straight strokes passing through a small lasso
 * are reliably caught in touching mode), and inner-box containment for large cards/images.
 */
class Lasso(points: List<Pt>, private val touching: Boolean = false, private val minInside: Float = 0.55f) {
    private val region = Region()
    private val poly: List<Pt>
    private val polyBox: Box

    init {
        val bx = box(points)
        polyBox = bx
        // Simplify lasso outline for fast segment-intersection tests while keeping full-res Region
        poly = if (points.size > 48) simplify(points, max(2f, bx.diag * 0.012f)) else points
        val path = Path()
        points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close()
        region.setPath(path, Region(bx.l.toInt() - 2, bx.t.toInt() - 2, bx.r.toInt() + 2, bx.b.toInt() + 2))
    }

    val bounds: RectF get() = RectF(polyBox.l, polyBox.t, polyBox.r, polyBox.b)

    fun contains(x: Float, y: Float) = region.contains(x.toInt(), y.toInt())

    private fun crossesBoundary(a: Pt, b: Pt): Boolean {
        if (poly.size < 3) return false
        for (i in poly.indices) {
            val c = poly[i]
            val d = poly[(i + 1) % poly.size]
            if (segmentsIntersect(a, b, c, d)) return true
        }
        return false
    }

    fun selects(item: PageItem): Boolean {
        val ib = item.bounds
        // Fast O(1) AABB reject
        if (ib.right < polyBox.l - 4f || ib.left > polyBox.r + 4f ||
            ib.bottom < polyBox.t - 4f || ib.top > polyBox.b + 4f
        ) return false

        return when (item) {
            is InkItem -> {
                val pts = item.worldPoints()
                if (pts.isEmpty()) false
                else if (pts.size <= 3) {
                    pts.any { (x, y) -> contains(x, y) } ||
                        (touching && pts.zipWithNext().any { (a, b) -> crossesBoundary(a, b) })
                } else {
                    val step = max(1, pts.size / 48)
                    var inside = 0
                    var total = 0
                    var prev = pts[0]
                    for (i in pts.indices step step) {
                        val cur = pts[i]
                        total++
                        if (contains(cur.first, cur.second)) {
                            inside++
                            if (touching) return true
                        } else if (touching && i > 0 && crossesBoundary(prev, cur)) {
                            return true
                        }
                        prev = cur
                    }
                    // Check last point as well so short tails are never skipped
                    val last = pts.last()
                    if (touching && (contains(last.first, last.second) || crossesBoundary(prev, last))) return true
                    inside >= total * minInside
                }
            }
            else -> {
                val cx = ib.centerX(); val cy = ib.centerY()
                if (contains(cx, cy)) return true
                if (!touching) {
                    // Also allow selecting a large box/image if most of the lasso lies inside its bounds
                    val insideBoxCount = poly.count { (x, y) -> ib.contains(x, y) }
                    return poly.isNotEmpty() && insideBoxCount >= poly.size * 0.7f
                }
                val probes = listOf(
                    ib.left to ib.top, ib.right to ib.top, ib.left to ib.bottom, ib.right to ib.bottom,
                    cx to ib.top, cx to ib.bottom, ib.left to cy, ib.right to cy,
                )
                probes.any { (x, y) -> contains(x, y) } || poly.any { (x, y) -> ib.contains(x, y) }
            }
        }
    }
}

/** Shapes in the shape picker. AUTO turns a freehand drawing into the closest shape. */
enum class ShapeKind(val label: String) {
    AUTO("Auto"), LINE("Line"), ARROW("Arrow"), DOUBLE_ARROW("Double arrow"), RECT("Rectangle"),
    ROUNDED("Rounded"), ELLIPSE("Ellipse"), TRIANGLE("Triangle"), RIGHT_TRIANGLE("Right triangle"),
    DIAMOND("Diamond"), PENTAGON("Pentagon"), HEXAGON("Hexagon"), STAR("Star"), HEART("Heart"),
    CLOUD("Cloud"), CLOUD_BORDER("Heading cloud"), SPEECH("Speech"),
    // Shapes below come from androidx.graphics:graphics-shapes.
    OCTAGON("Octagon"), SOFT_TRIANGLE("Soft triangle"), SQUIRCLE("Squircle"), PILL("Pill"),
    SOFT_STAR("Soft star"), SUNNY("Sunny"), BURST("Burst"), COOKIE("Cookie"), CLOVER("Clover"),
    FLOWER("Flower"), GEM("Gem"), PILL_STAR("Pill star"), BADGE("Badge"), SPARKLE("Sparkle");

    /** Closed outlines can be filled. */
    val closed: Boolean get() = this !in setOf(AUTO, LINE, ARROW, DOUBLE_ARROW)
}

/**
 * Builds the outline of [kind] for a drag from (x0, y0) to (x1, y1).
 * Returns one or more polylines (arrows need separate heads).
 */
object ShapeBuilder {
    fun build(kind: ShapeKind, x0: Float, y0: Float, x1: Float, y1: Float): List<List<Pt>> {
        var ex1 = x1
        var ey1 = y1
        // Gentle 5° horizontal/vertical axis snap for lines and arrows
        if (kind == ShapeKind.AUTO || kind == ShapeKind.LINE || kind == ShapeKind.ARROW || kind == ShapeKind.DOUBLE_ARROW) {
            val dx = x1 - x0
            val dy = y1 - y0
            if (hypot(dx, dy) > 16f) {
                val ang = abs(Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())))
                when {
                    ang < 5.0 || ang > 175.0 -> ey1 = y0
                    abs(ang - 90.0) < 5.0 -> ex1 = x0
                }
            }
        }
        var l = min(x0, ex1); var r = max(x0, ex1); var t = min(y0, ey1); var b = max(y0, ey1)
        var rx = (r - l) / 2f; var ry = (b - t) / 2f
        val cx = (l + r) / 2f; val cy = (t + b) / 2f
        // Gentle 8% aspect-ratio snap to exact Square / Circle for common geometric shapes
        if (kind in setOf(ShapeKind.RECT, ShapeKind.ROUNDED, ShapeKind.ELLIPSE, ShapeKind.DIAMOND) && max(rx, ry) > 12f) {
            if (abs(rx - ry) / max(rx, ry) < 0.08f) {
                val s = (rx + ry) * 0.5f
                rx = s; ry = s
                l = cx - s; r = cx + s; t = cy - s; b = cy + s
            }
        }
        fun closed(vararg p: Pt) = densifyPublic(p.toList() + p.first())
        return when (kind) {
            ShapeKind.AUTO, ShapeKind.LINE -> listOf(densifyPublic(listOf(x0 to y0, ex1 to ey1)))
            ShapeKind.ARROW -> listOf(densifyPublic(listOf(x0 to y0, ex1 to ey1)), arrowHead(x0, y0, ex1, ey1))
            ShapeKind.DOUBLE_ARROW -> listOf(
                densifyPublic(listOf(x0 to y0, ex1 to ey1)), arrowHead(x0, y0, ex1, ey1), arrowHead(ex1, ey1, x0, y0),
            )
            ShapeKind.RECT -> listOf(closed(l to t, r to t, r to b, l to b))
            ShapeKind.ROUNDED -> listOf(roundedRect(l, t, r, b, min(rx, ry) * 0.35f))
            ShapeKind.ELLIPSE -> listOf(polar(cx, cy, 96) { rx to ry })
            ShapeKind.TRIANGLE -> listOf(closed(cx to t, r to b, l to b))
            ShapeKind.RIGHT_TRIANGLE -> listOf(closed(l to t, r to b, l to b))
            ShapeKind.DIAMOND -> listOf(closed(cx to t, r to cy, cx to b, l to cy))
            ShapeKind.PENTAGON -> listOf(regular(cx, cy, rx, ry, 5))
            ShapeKind.HEXAGON -> listOf(regular(cx, cy, rx, ry, 6))
            ShapeKind.STAR -> listOf(star(cx, cy, rx, ry))
            ShapeKind.HEART -> listOf(heart(cx, cy, rx, ry))
            ShapeKind.CLOUD -> listOf(cloud(cx, cy, rx, ry))
            ShapeKind.CLOUD_BORDER -> listOf(cloudBorder(l, t, r, b))
            ShapeKind.SPEECH -> listOf(speech(l, t, r, b))
            else -> listOf(LibShapes.outline(kind, l, t, r, b))
        }
    }

    private fun arrowHead(x0: Float, y0: Float, x1: Float, y1: Float): List<Pt> {
        val ang = atan2(y1 - y0, x1 - x0)
        val len = (hypot(x1 - x0, y1 - y0) * 0.18f).coerceIn(14f, 60f)
        val a1 = ang + Math.PI.toFloat() * 0.82f
        val a2 = ang - Math.PI.toFloat() * 0.82f
        return densifyPublic(
            listOf(
                (x1 + len * cos(a1)) to (y1 + len * sin(a1)),
                x1 to y1,
                (x1 + len * cos(a2)) to (y1 + len * sin(a2)),
            ),
        )
    }

    private fun polar(cx: Float, cy: Float, n: Int, radius: (Double) -> Pair<Float, Float>): List<Pt> = List(n + 1) { i ->
        val a = i / n.toDouble() * 2 * Math.PI
        val (rx, ry) = radius(a)
        (cx + rx * cos(a).toFloat()) to (cy + ry * sin(a).toFloat())
    }

    private fun regular(cx: Float, cy: Float, rx: Float, ry: Float, n: Int): List<Pt> {
        val pts = List(n) { i ->
            val a = -Math.PI / 2 + i * 2 * Math.PI / n
            (cx + rx * cos(a).toFloat()) to (cy + ry * sin(a).toFloat())
        }
        return densifyPublic(pts + pts.first())
    }

    private fun star(cx: Float, cy: Float, rx: Float, ry: Float): List<Pt> {
        val pts = List(10) { i ->
            val a = -Math.PI / 2 + i * Math.PI / 5
            val k = if (i % 2 == 0) 1f else 0.42f
            (cx + rx * k * cos(a).toFloat()) to (cy + ry * k * sin(a).toFloat())
        }
        return densifyPublic(pts + pts.first())
    }

    private fun heart(cx: Float, cy: Float, rx: Float, ry: Float): List<Pt> = List(121) { i ->
        val t = i / 120.0 * 2 * Math.PI
        val x = 16 * sin(t) * sin(t) * sin(t)
        val y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
        (cx + (x / 17.0 * rx).toFloat()) to (cy - (y / 17.0 * ry).toFloat() - ry * 0.1f)
    }

    private fun cloud(cx: Float, cy: Float, rx: Float, ry: Float): List<Pt> = List(181) { i ->
        val a = i / 180.0 * 2 * Math.PI
        val bump = 1 + 0.12 * abs(sin(a * 4))
        (cx + (rx * 0.9 * bump * cos(a)).toFloat()) to (cy + (ry * 0.9 * bump * sin(a)).toFloat())
    }

    /**
     * Decorative scalloped cloud frame crafted for headings & section banners.
     * Places smooth outward cloud puffs evenly along all four sides of an inner rounded frame
     * so handwritten or typed titles sit cleanly inside the airy border.
     */
    private fun cloudBorder(l: Float, t: Float, r: Float, b: Float): List<Pt> {
        val w = (r - l).coerceAtLeast(16f)
        val h = (b - t).coerceAtLeast(16f)
        val minDim = min(w, h)
        val puffDepth = (minDim * 0.16f).coerceIn(5f, minDim * 0.24f)
        val il = l + puffDepth
        val ir = r - puffDepth
        val it = t + puffDepth
        val ib = b - puffDepth
        val iw = (ir - il).coerceAtLeast(8f)
        val ih = (ib - it).coerceAtLeast(8f)

        val targetDiameter = (puffDepth * 2.25f).coerceAtLeast(10f)
        val nx = (iw / targetDiameter).toInt().coerceIn(3, 12)
        val ny = (ih / targetDiameter).toInt().coerceIn(1, 6)
        val stepX = iw / nx
        val stepY = ih / ny
        val rxPuff = stepX * 0.52f
        val ryPuffTop = min(puffDepth, stepX * 0.44f)
        val ryPuffSide = stepY * 0.52f
        val rxPuffSide = min(puffDepth, stepY * 0.44f)

        val out = ArrayList<Pt>(256)
        val segs = 10

        fun addArc(cx: Float, cy: Float, radX: Float, radY: Float, startDeg: Double, sweepDeg: Double) {
            for (k in 0..segs) {
                val deg = startDeg + sweepDeg * (k.toDouble() / segs)
                val rad = Math.toRadians(deg)
                val px = cx + radX * cos(rad).toFloat()
                val py = cy + radY * sin(rad).toFloat()
                if (out.isEmpty() || hypot(px - out.last().first, py - out.last().second) > 0.5f) {
                    out += px to py
                }
            }
        }

        // Top edge (left -> right, puffing upward)
        for (i in 0 until nx) {
            val cx = il + stepX * (i + 0.5f)
            addArc(cx, it, rxPuff, ryPuffTop, 180.0, 180.0)
        }
        // Top-right corner puff
        addArc(ir, it, rxPuffSide * 0.72f, ryPuffTop * 0.72f, -90.0, 90.0)
        // Right edge (top -> bottom, puffing right)
        for (i in 0 until ny) {
            val cy = it + stepY * (i + 0.5f)
            addArc(ir, cy, rxPuffSide, ryPuffSide, -90.0, 180.0)
        }
        // Bottom-right corner puff
        addArc(ir, ib, rxPuffSide * 0.72f, ryPuffTop * 0.72f, 0.0, 90.0)
        // Bottom edge (right -> left, puffing downward)
        for (i in nx - 1 downTo 0) {
            val cx = il + stepX * (i + 0.5f)
            addArc(cx, ib, rxPuff, ryPuffTop, 0.0, 180.0)
        }
        // Bottom-left corner puff
        addArc(il, ib, rxPuffSide * 0.72f, ryPuffTop * 0.72f, 90.0, 90.0)
        // Left edge (bottom -> top, puffing left)
        for (i in ny - 1 downTo 0) {
            val cy = it + stepY * (i + 0.5f)
            addArc(il, cy, rxPuffSide, ryPuffSide, 90.0, 180.0)
        }
        // Top-left corner puff
        addArc(il, it, rxPuffSide * 0.72f, ryPuffTop * 0.72f, 180.0, 90.0)

        if (out.isNotEmpty()) out += out.first()
        return out
    }

    private fun roundedRect(l: Float, t: Float, r: Float, b: Float, rad: Float): List<Pt> {
        val out = ArrayList<Pt>()
        fun arc(cx: Float, cy: Float, start: Double) {
            for (k in 0..12) {
                val a = start + k / 12.0 * Math.PI / 2
                out += (cx + rad * cos(a).toFloat()) to (cy + rad * sin(a).toFloat())
            }
        }
        arc(r - rad, t + rad, -Math.PI / 2)
        arc(r - rad, b - rad, 0.0)
        arc(l + rad, b - rad, Math.PI / 2)
        arc(l + rad, t + rad, Math.PI)
        out += out.first()
        return densifyPublic(out)
    }

    private fun speech(l: Float, t: Float, r: Float, b: Float): List<Pt> {
        val tailTop = t + (b - t) * 0.75f
        val w = r - l
        return densifyPublic(
            listOf(
                l to t, r to t, r to tailTop, l + w * 0.45f to tailTop, l + w * 0.2f to b,
                l + w * 0.25f to tailTop, l to tailTop, l to t,
            ),
        )
    }
}

fun densifyPublic(corners: List<Pt>, step: Float = 6f): List<Pt> {
    if (corners.size < 2) return corners
    val out = ArrayList<Pt>()
    for (i in 0 until corners.size - 1) {
        val a = corners[i]; val b = corners[i + 1]
        val n = max(1, (hypot(b.first - a.first, b.second - a.second) / step).toInt())
        for (k in 0 until n) {
            val t = k / n.toFloat()
            out += (a.first + (b.first - a.first) * t) to (a.second + (b.second - a.second) * t)
        }
    }
    out += corners.last()
    return out
}

/** Rounded polygons, stars and blobs from Jetpack Graphics Shapes, sampled into points. */
object LibShapes {
    private fun poly(kind: ShapeKind): androidx.graphics.shapes.RoundedPolygon {
        val rp = androidx.graphics.shapes.RoundedPolygon
        fun r(radius: Float, smoothing: Float = 0f) = androidx.graphics.shapes.CornerRounding(radius, smoothing)
        return when (kind) {
            ShapeKind.OCTAGON -> androidx.graphics.shapes.RoundedPolygon(8)
            ShapeKind.SOFT_TRIANGLE -> androidx.graphics.shapes.RoundedPolygon(3, rounding = r(0.25f, 0.4f))
            ShapeKind.SQUIRCLE -> rp.rectangle(2f, 2f, rounding = r(0.6f, 1f))
            ShapeKind.PILL -> rp.pill(2f, 1f)
            ShapeKind.SOFT_STAR -> rp.star(5, innerRadius = 0.5f, rounding = r(0.12f))
            ShapeKind.SUNNY -> rp.star(8, innerRadius = 0.8f, rounding = r(0.15f))
            ShapeKind.BURST -> rp.star(12, innerRadius = 0.78f)
            ShapeKind.COOKIE -> rp.star(9, innerRadius = 0.8f, rounding = r(0.5f))
            ShapeKind.CLOVER -> rp.star(4, innerRadius = 0.25f, rounding = r(0.45f))
            ShapeKind.FLOWER -> rp.star(8, innerRadius = 0.6f, rounding = r(0.35f))
            ShapeKind.GEM -> androidx.graphics.shapes.RoundedPolygon(6, rounding = r(0.2f, 0.6f))
            ShapeKind.PILL_STAR -> rp.pillStar(2f, 1f, numVerticesPerRadius = 10, innerRadiusRatio = 0.7f)
            ShapeKind.BADGE -> rp.star(16, innerRadius = 0.86f, rounding = r(0.1f))
            ShapeKind.SPARKLE -> rp.star(4, innerRadius = 0.32f, rounding = r(0.05f))
            else -> androidx.graphics.shapes.RoundedPolygon(6)
        }
    }

    fun outline(kind: ShapeKind, l: Float, t: Float, r: Float, b: Float): List<Pt> {
        val path = poly(kind).normalized().toPath()
        val m = android.graphics.Matrix().apply { setScale(max(r - l, 1f), max(b - t, 1f)); postTranslate(l, t) }
        path.transform(m)
        val measure = android.graphics.PathMeasure(path, true)
        val out = ArrayList<Pt>()
        val pos = FloatArray(2)
        do {
            val len = measure.length
            var d = 0f
            while (d <= len) { measure.getPosTan(d, pos, null); out += pos[0] to pos[1]; d += 4f }
            measure.getPosTan(len, pos, null); out += pos[0] to pos[1]
        } while (measure.nextContour())
        if (out.isNotEmpty()) out += out.first()
        return out
    }
}
