package com.pronotes.app.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.pronotes.app.data.MotionStyle
import com.pronotes.app.data.PerformanceMode

/**
 * Unified crisp spring motion language for Pro Notes, calibrated for 60Hz–120Hz displays.
 * Automatically adapts to [LocalReduceMotion], [LocalMotionStyle], and [LocalPerformanceMode].
 */
object ProMotion {

    private fun stiffnessMultiplier(mode: PerformanceMode, style: MotionStyle): Float = when {
        style == MotionStyle.MINIMAL_CRISP -> 1.25f
        mode == PerformanceMode.MAXIMUM -> 1.15f
        else -> 1.0f
    }

    /** Snappy fluid spring for pills, chips, segmented indicators, and toolbar buttons. */
    fun <T> snappySpring(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap()
        else spring(
            dampingRatio = when {
                expressive -> 0.58f
                style == MotionStyle.MINIMAL_CRISP -> 0.88f
                else -> 0.74f
            },
            stiffness = when {
                expressive -> 420f
                else -> 480f
            } * stiffnessMultiplier(mode, style),
        )

    /** Silky connected spring for dialogs, floating popovers, and sheets. */
    fun <T> sheetSpring(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap()
        else spring(
            dampingRatio = when {
                expressive -> 0.64f
                style == MotionStyle.MINIMAL_CRISP -> 0.90f
                else -> 0.78f
            },
            stiffness = when {
                expressive -> 360f
                else -> 400f
            } * stiffnessMultiplier(mode, style),
        )

    /** Expressive yet controlled spring for cards, reorder lifts, and selection pops. */
    fun <T> cardSpring(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap()
        else spring(
            dampingRatio = when {
                expressive -> 0.60f
                style == MotionStyle.MINIMAL_CRISP -> 0.88f
                else -> 0.72f
            },
            stiffness = 380f * stiffnessMultiplier(mode, style),
        )

    /** Smooth directional slide spring for screen and section transitions. */
    fun navOffsetSpring(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): FiniteAnimationSpec<IntOffset> =
        if (reduceMotion) snap()
        else spring(
            dampingRatio = when {
                expressive -> 0.74f
                style == MotionStyle.MINIMAL_CRISP -> Spring.DampingRatioNoBouncy
                else -> 0.92f
            },
            stiffness = when {
                expressive -> 360f
                else -> 420f
            } * stiffnessMultiplier(mode, style),
        )

    /** Fast non-blocking color/opacity transition. */
    fun <T> quickTween(reduceMotion: Boolean, durationMs: Int = 210): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = FastOutSlowInEasing)

    /** Forward screen navigation enter (butter-smooth directional glide + optional M3 Expressive spatial bounce). */
    fun screenEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): EnterTransition {
        if (reduceMotion) return EnterTransition.None
        val shift = if (expressive) 0.06f else 0.04f
        val spec = spring<IntOffset>(dampingRatio = 0.90f, stiffness = 740f * stiffnessMultiplier(mode, style))
        val base = fadeIn(tween(135, easing = FastOutSlowInEasing)) +
            slideInHorizontally(animationSpec = spec) { (it * shift).toInt() }
        return if (expressive) {
            base + scaleIn(
                initialScale = 0.985f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 680f),
            )
        } else {
            base
        }
    }

    /** Forward screen navigation exit (zero-lag parallax exit). */
    fun screenExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): ExitTransition {
        if (reduceMotion) return ExitTransition.None
        val spec = spring<IntOffset>(dampingRatio = 0.92f, stiffness = 760f * stiffnessMultiplier(mode, style))
        val base = fadeOut(tween(110, easing = FastOutLinearInEasing)) +
            slideOutHorizontally(animationSpec = spec) { -(it * 0.04f).toInt() }
        return if (expressive) {
            base + scaleOut(targetScale = 0.99f, animationSpec = tween(115, easing = FastOutLinearInEasing))
        } else {
            base
        }
    }

    /** Back navigation re-enter (instant connected glide). */
    fun screenPopEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): EnterTransition {
        if (reduceMotion) return EnterTransition.None
        val spec = spring<IntOffset>(dampingRatio = 0.90f, stiffness = 740f * stiffnessMultiplier(mode, style))
        val base = fadeIn(tween(130, easing = FastOutSlowInEasing)) +
            slideInHorizontally(animationSpec = spec) { -(it * 0.045f).toInt() }
        return if (expressive) {
            base + scaleIn(
                initialScale = 0.985f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 680f),
            )
        } else {
            base
        }
    }

    /** Back navigation exit (crisp zero-delay slide-out + fade). */
    fun screenPopExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): ExitTransition {
        if (reduceMotion) return ExitTransition.None
        val shift = if (expressive) 0.06f else 0.04f
        val spec = spring<IntOffset>(dampingRatio = 0.92f, stiffness = 760f * stiffnessMultiplier(mode, style))
        val base = fadeOut(tween(110, easing = FastOutLinearInEasing)) +
            slideOutHorizontally(animationSpec = spec) { (it * shift).toInt() }
        return if (expressive) {
            base + scaleOut(targetScale = 0.99f, animationSpec = tween(115, easing = FastOutLinearInEasing))
        } else {
            base
        }
    }

    /** Instant connected content swap for Library views, Settings categories, and sub-panels. */
    fun contentSwap(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        horizontalShiftFraction: Float = 0.03f,
    ): ContentTransform {
        if (reduceMotion) return fadeIn(snap()) togetherWith fadeOut(snap())
        val spec = spring<IntOffset>(dampingRatio = 0.90f, stiffness = 760f * stiffnessMultiplier(mode, style))
        val enter = fadeIn(tween(140, easing = FastOutSlowInEasing)) +
            slideInHorizontally(animationSpec = spec) { (it * horizontalShiftFraction).toInt() } +
            scaleIn(initialScale = 0.99f, animationSpec = spring(dampingRatio = 0.88f, stiffness = 700f))
        val exit = fadeOut(tween(105, easing = FastOutLinearInEasing))
        return enter togetherWith exit
    }

    /** Smooth spring top/bottom bar chrome reveal for Reader & Editor overlays. */
    fun barEnter(fromTop: Boolean, reduceMotion: Boolean, mode: PerformanceMode = PerformanceMode.BALANCED): EnterTransition {
        if (reduceMotion) return fadeIn(snap())
        return fadeIn(tween(200, easing = FastOutSlowInEasing)) +
            slideInVertically(animationSpec = navOffsetSpring(false, mode)) { if (fromTop) -(it / 2) else (it / 2) }
    }

    fun barExit(fromTop: Boolean, reduceMotion: Boolean): ExitTransition {
        if (reduceMotion) return fadeOut(snap())
        return fadeOut(tween(160, easing = FastOutLinearInEasing)) +
            slideOutVertically(animationSpec = tween(180, easing = FastOutLinearInEasing)) { if (fromTop) -(it / 2) else (it / 2) }
    }

    /** Crisp GPU scale + fade opening animation anchored to its edge so it opens from & returns to the same position. */
    fun elementPopEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        fromBottom: Boolean = false,
        fromTop: Boolean = false,
    ): EnterTransition {
        val py = when {
            fromBottom -> 1f
            fromTop -> 0f
            else -> 0.5f
        }
        val sy = when {
            fromBottom -> 0.28f
            fromTop -> -0.28f
            else -> 0f
        }
        return anchoredPopEnter(
            reduceMotion = reduceMotion,
            pivotX = 0.5f,
            pivotY = py,
            mode = mode,
            style = style,
            shiftYFraction = sy,
            initialScale = 0.86f,
        )
    }

    /** Crisp GPU scale + fade closing animation returning symmetrically to the exact opening origin. */
    fun elementPopExit(
        reduceMotion: Boolean,
        fromBottom: Boolean = false,
        fromTop: Boolean = false,
    ): ExitTransition {
        val py = when {
            fromBottom -> 1f
            fromTop -> 0f
            else -> 0.5f
        }
        val sy = when {
            fromBottom -> 0.28f
            fromTop -> -0.28f
            else -> 0f
        }
        return anchoredPopExit(
            reduceMotion = reduceMotion,
            pivotX = 0.5f,
            pivotY = py,
            shiftYFraction = sy,
            targetScale = 0.86f,
        )
    }

    /**
     * Origin-anchored opening animation: springs out directly from ([pivotX], [pivotY])
     * and pairs with [anchoredPopExit] so closing collapses smoothly back into the same anchor.
     */
    fun anchoredPopEnter(
        reduceMotion: Boolean,
        pivotX: Float = 0.5f,
        pivotY: Float = 0.5f,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        shiftXFraction: Float = 0f,
        shiftYFraction: Float = 0f,
        initialScale: Float = 0.84f,
    ): EnterTransition {
        if (reduceMotion) return fadeIn(snap())
        val origin = androidx.compose.ui.graphics.TransformOrigin(
            pivotFractionX = pivotX.coerceIn(0f, 1f),
            pivotFractionY = pivotY.coerceIn(0f, 1f),
        )
        var t = fadeIn(tween(165, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = initialScale,
                transformOrigin = origin,
                animationSpec = snappySpring(false, mode, style),
            )
        if (shiftXFraction != 0f) {
            t += slideInHorizontally(animationSpec = navOffsetSpring(false, mode, style)) { (it * shiftXFraction).toInt() }
        }
        if (shiftYFraction != 0f) {
            t += slideInVertically(animationSpec = navOffsetSpring(false, mode, style)) { (it * shiftYFraction).toInt() }
        }
        return t
    }

    /**
     * Origin-anchored closing animation: collapses back toward ([pivotX], [pivotY])
     * with matched scale & slide return into the triggering element.
     */
    fun anchoredPopExit(
        reduceMotion: Boolean,
        pivotX: Float = 0.5f,
        pivotY: Float = 0.5f,
        shiftXFraction: Float = 0f,
        shiftYFraction: Float = 0f,
        targetScale: Float = 0.84f,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(snap())
        val origin = androidx.compose.ui.graphics.TransformOrigin(
            pivotFractionX = pivotX.coerceIn(0f, 1f),
            pivotFractionY = pivotY.coerceIn(0f, 1f),
        )
        var t = fadeOut(tween(130, easing = FastOutLinearInEasing)) +
            scaleOut(
                targetScale = targetScale,
                transformOrigin = origin,
                animationSpec = tween(145, easing = FastOutLinearInEasing),
            )
        if (shiftXFraction != 0f) {
            t += slideOutHorizontally(animationSpec = tween(145, easing = FastOutLinearInEasing)) { (it * shiftXFraction).toInt() }
        }
        if (shiftYFraction != 0f) {
            t += slideOutVertically(animationSpec = tween(145, easing = FastOutLinearInEasing)) { (it * shiftYFraction).toInt() }
        }
        return t
    }
}

/** GPU-only tactile press scale micro-interaction (zero layout invalidation or per-frame recomposition). */
fun Modifier.tactilePressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val mode = LocalPerformanceMode.current
    val style = LocalMotionStyle.current
    val expressive = LocalMaterial3Expressive.current
    if (!enabled || reduceMotion) {
        this
    } else {
        val pressed by interactionSource.collectIsPressedAsState()
        val targetScale = if (pressed) (if (expressive) (pressedScale - 0.035f).coerceAtLeast(0.86f) else pressedScale) else 1f
        val scaleState = animateFloatAsState(
            targetValue = targetScale,
            animationSpec = if (expressive) {
                spring(dampingRatio = 0.50f, stiffness = 400f)
            } else {
                ProMotion.snappySpring(false, mode, style)
            },
            label = "tactilePress",
        )
        this.graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
    }
}
