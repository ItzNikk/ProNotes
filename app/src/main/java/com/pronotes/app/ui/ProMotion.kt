package com.pronotes.app.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import com.pronotes.app.data.MotionStyle
import com.pronotes.app.data.PerformanceMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Unified crisp spring motion language for Pro Notes, calibrated for 60Hz–120Hz displays.
 * Automatically adapts to [LocalReduceMotion], [LocalMotionStyle], and [LocalPerformanceMode].
 */
object ProMotion {

    private fun stiffnessMultiplier(mode: PerformanceMode, style: MotionStyle): Float = when {
        style == MotionStyle.MINIMAL_CRISP -> 1.45f
        mode == PerformanceMode.MAXIMUM -> 1.35f
        else -> 1.18f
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
                expressive -> 0.66f
                style == MotionStyle.MINIMAL_CRISP -> 0.90f
                else -> 0.80f
            },
            stiffness = when {
                expressive -> 540f
                else -> 640f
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
                expressive -> 0.72f
                style == MotionStyle.MINIMAL_CRISP -> 0.92f
                else -> 0.84f
            },
            stiffness = when {
                expressive -> 480f
                else -> 560f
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
                expressive -> 0.68f
                style == MotionStyle.MINIMAL_CRISP -> 0.90f
                else -> 0.78f
            },
            stiffness = 520f * stiffnessMultiplier(mode, style),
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
                expressive -> 0.80f
                style == MotionStyle.MINIMAL_CRISP -> Spring.DampingRatioNoBouncy
                else -> 0.94f
            },
            stiffness = when {
                expressive -> 480f
                else -> 580f
            } * stiffnessMultiplier(mode, style),
        )

    /** Fast non-blocking color/opacity transition. */
    fun <T> quickTween(reduceMotion: Boolean, durationMs: Int = 145): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = FastOutSlowInEasing)

    /** Exponential ease-out: snappy immediate response with a butter-smooth 120Hz glide to rest. */
    private val DocumentOpenEasing = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)
    private val DocumentCloseEasing = CubicBezierEasing(0.22f, 0f, 0.16f, 1f)

    private var lastDocumentOrigin: androidx.compose.ui.graphics.TransformOrigin =
        androidx.compose.ui.graphics.TransformOrigin.Center

    private fun captureDocumentOrigin(): androidx.compose.ui.graphics.TransformOrigin {
        val pos = WindowAnchorTracker.lastTapWindow
        val size = WindowAnchorTracker.windowSize
        val origin = if (pos != null && size.width > 0 && size.height > 0) {
            androidx.compose.ui.graphics.TransformOrigin(
                pivotFractionX = (pos.x / size.width.toFloat()).coerceIn(0.08f, 0.92f),
                pivotFractionY = (pos.y / size.height.toFloat()).coerceIn(0.08f, 0.92f),
            )
        } else {
            androidx.compose.ui.graphics.TransformOrigin.Center
        }
        lastDocumentOrigin = origin
        return origin
    }

    /** Fast tap-anchored unfold when opening a notebook from Documents or Recent notes tabs. */
    fun documentEnter(
        reduceMotion: Boolean,
        reduceEffects: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
    ): EnterTransition {
        if (reduceMotion) return EnterTransition.None
        val origin = captureDocumentOrigin()
        val fast = mode == PerformanceMode.MAXIMUM || style == MotionStyle.MINIMAL_CRISP
        val fadeMs = if (fast) 70 else 90
        val scaleMs = if (fast) 120 else 150
        val fade = fadeIn(tween(fadeMs, easing = FastOutSlowInEasing))
        return if (reduceEffects) {
            fade
        } else {
            fade + scaleIn(
                initialScale = 0.92f,
                transformOrigin = origin,
                animationSpec = tween(scaleMs, easing = DocumentOpenEasing),
            )
        }
    }

    /** Smoothly tucks an open notebook or book back into the cover card or tab it opened from. */
    fun documentPopExit(reduceMotion: Boolean, reduceEffects: Boolean): ExitTransition {
        if (reduceMotion) return ExitTransition.None
        val origin = lastDocumentOrigin
        val fade = fadeOut(tween(95, easing = FastOutSlowInEasing))
        return if (reduceEffects) {
            fade
        } else {
            fade + scaleOut(
                targetScale = 0.92f,
                transformOrigin = origin,
                animationSpec = tween(130, easing = DocumentCloseEasing),
            )
        }
    }

    /** Subtle forward optical zoom on Library while a notebook expands out of the tapped card/tab. */
    fun libraryToDocumentExit(reduceMotion: Boolean, reduceEffects: Boolean): ExitTransition {
        if (reduceMotion) return ExitTransition.None
        val origin = captureDocumentOrigin()
        val fade = fadeOut(tween(105, easing = FastOutSlowInEasing))
        return if (reduceEffects) fade else fade + scaleOut(
            targetScale = 1.032f,
            transformOrigin = origin,
            animationSpec = tween(140, easing = DocumentOpenEasing),
        )
    }

    /** Smooth optical settle back onto Library as an open notebook folds back into its card/tab. */
    fun libraryFromDocumentPopEnter(
        reduceMotion: Boolean,
        reduceEffects: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
    ): EnterTransition {
        if (reduceMotion) return EnterTransition.None
        val fast = mode == PerformanceMode.MAXIMUM || style == MotionStyle.MINIMAL_CRISP
        val fade = fadeIn(tween(if (fast) 85 else 105, easing = FastOutSlowInEasing))
        return if (reduceEffects) fade else fade + scaleIn(
            initialScale = 1.032f,
            transformOrigin = lastDocumentOrigin,
            animationSpec = tween(if (fast) 115 else 140, easing = DocumentOpenEasing),
        )
    }

    /** Ultra-fast crossfade lift when switching directly between recent/open note tabs. */
    fun noteTabEnter(reduceMotion: Boolean, reduceEffects: Boolean): EnterTransition {
        if (reduceMotion) return EnterTransition.None
        val fade = fadeIn(tween(80, easing = FastOutSlowInEasing))
        return if (reduceEffects) {
            fade
        } else {
            fade + scaleIn(
                initialScale = 0.982f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.14f),
                animationSpec = tween(110, easing = DocumentOpenEasing),
            )
        }
    }

    fun noteTabExit(reduceMotion: Boolean, reduceEffects: Boolean): ExitTransition {
        if (reduceMotion) return ExitTransition.None
        return fadeOut(tween(75, easing = FastOutLinearInEasing))
    }

    /** Forward screen navigation enter. */
    fun screenEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): EnterTransition {
        if (reduceMotion) return fadeIn(tween(70, easing = FastOutSlowInEasing))
        return fadeIn(tween(95, easing = FastOutSlowInEasing))
    }

    /** Forward screen navigation exit (zero-lag fade). */
    fun screenExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(tween(60, easing = FastOutLinearInEasing))
        return fadeOut(tween(80, easing = FastOutLinearInEasing))
    }

    /** Back navigation re-enter (instant connected fade). */
    fun screenPopEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): EnterTransition {
        if (reduceMotion) return fadeIn(tween(70, easing = FastOutSlowInEasing))
        return fadeIn(tween(90, easing = FastOutSlowInEasing))
    }

    /** Back navigation exit (crisp zero-delay fade). */
    fun screenPopExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        expressive: Boolean = false,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(tween(60, easing = FastOutLinearInEasing))
        return fadeOut(tween(80, easing = FastOutLinearInEasing))
    }

    /** Instant connected content swap for Library views, Settings categories, and sub-panels. */
    fun contentSwap(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
        horizontalShiftFraction: Float = 0.025f,
    ): ContentTransform {
        if (reduceMotion) return fadeIn(tween(70, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(55, easing = FastOutLinearInEasing))
        val spec = spring<IntOffset>(dampingRatio = 0.94f, stiffness = 1080f * stiffnessMultiplier(mode, style))
        val enter = fadeIn(tween(90, easing = FastOutSlowInEasing)) +
            slideInHorizontally(animationSpec = spec) { (it * horizontalShiftFraction).toInt() }
        val exit = fadeOut(tween(65, easing = FastOutLinearInEasing))
        return enter togetherWith exit
    }

    /** Smooth spring top/bottom bar chrome reveal for Reader & Editor overlays. */
    fun barEnter(fromTop: Boolean, reduceMotion: Boolean, mode: PerformanceMode = PerformanceMode.BALANCED): EnterTransition {
        if (reduceMotion) return fadeIn(tween(75, easing = FastOutSlowInEasing))
        return fadeIn(tween(135, easing = FastOutSlowInEasing)) +
            slideInVertically(animationSpec = navOffsetSpring(false, mode)) { if (fromTop) -(it / 2) else (it / 2) }
    }

    fun barExit(fromTop: Boolean, reduceMotion: Boolean): ExitTransition {
        if (reduceMotion) return fadeOut(tween(65, easing = FastOutLinearInEasing))
        return fadeOut(tween(110, easing = FastOutLinearInEasing)) +
            slideOutVertically(animationSpec = tween(125, easing = FastOutLinearInEasing)) { if (fromTop) -(it / 2) else (it / 2) }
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
        if (reduceMotion) return fadeIn(tween(70, easing = FastOutSlowInEasing))
        val origin = androidx.compose.ui.graphics.TransformOrigin(
            pivotFractionX = pivotX.coerceIn(0f, 1f),
            pivotFractionY = pivotY.coerceIn(0f, 1f),
        )
        var t = fadeIn(tween(115, easing = FastOutSlowInEasing)) +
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
        if (reduceMotion) return fadeOut(tween(60, easing = FastOutLinearInEasing))
        val origin = androidx.compose.ui.graphics.TransformOrigin(
            pivotFractionX = pivotX.coerceIn(0f, 1f),
            pivotFractionY = pivotY.coerceIn(0f, 1f),
        )
        var t = fadeOut(tween(90, easing = FastOutLinearInEasing)) +
            scaleOut(
                targetScale = targetScale,
                transformOrigin = origin,
                animationSpec = tween(105, easing = FastOutLinearInEasing),
            )
        if (shiftXFraction != 0f) {
            t += slideOutHorizontally(animationSpec = tween(105, easing = FastOutLinearInEasing)) { (it * shiftXFraction).toInt() }
        }
        if (shiftYFraction != 0f) {
            t += slideOutVertically(animationSpec = tween(105, easing = FastOutLinearInEasing)) { (it * shiftYFraction).toInt() }
        }
        return t
    }
}

/** GPU-only tactile press scale micro-interaction implemented as a zero-overhead Modifier.Node. */
fun Modifier.tactilePressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier = if (!enabled) this else this then TactilePressScaleElement(interactionSource, pressedScale)

private data class TactilePressScaleElement(
    val interactionSource: InteractionSource,
    val pressedScale: Float,
) : ModifierNodeElement<TactilePressScaleNode>() {
    override fun create(): TactilePressScaleNode = TactilePressScaleNode(interactionSource, pressedScale)
    override fun update(node: TactilePressScaleNode) {
        node.updateParams(interactionSource, pressedScale)
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "tactilePressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class TactilePressScaleNode(
    private var interactionSource: InteractionSource,
    private var pressedScale: Float,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private var scaleAnim: Animatable<Float, *>? = null
    private var depthAnim: Animatable<Float, *>? = null
    private var collectJob: Job? = null
    private var animJob: Job? = null
    private var isPressed = false

    fun updateParams(newSource: InteractionSource, newPressedScale: Float) {
        pressedScale = newPressedScale
        if (interactionSource !== newSource) {
            interactionSource = newSource
            if (isAttached) startCollecting()
        }
    }

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
        animJob?.cancel()
        animJob = null
        isPressed = false
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            var activePresses = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> activePresses = (activePresses - 1).coerceAtLeast(0)
                }
                val nextPressed = activePresses > 0
                if (nextPressed != isPressed) {
                    isPressed = nextPressed
                    animateToState(nextPressed)
                }
            }
        }
    }

    private fun animateToState(pressed: Boolean) {
        if (!isAttached) return
        val reduceMotion = currentValueOf(LocalReduceMotion)
        if (reduceMotion) {
            animJob?.cancel()
            val s = scaleAnim
            val d = depthAnim
            if (s != null || d != null) {
                animJob = coroutineScope.launch {
                    s?.snapTo(1f)
                    d?.snapTo(0f)
                }
            }
            return
        }
        val mode = currentValueOf(LocalPerformanceMode)
        val style = currentValueOf(LocalMotionStyle)
        val expressive = currentValueOf(LocalMaterial3Expressive)
        val target = if (pressed) {
            if (expressive) (pressedScale - 0.03f).coerceAtLeast(0.87f) else pressedScale
        } else 1f
        val scaleSpec = if (pressed) {
            spring<Float>(dampingRatio = 0.88f, stiffness = 980f)
        } else if (expressive) {
            spring<Float>(dampingRatio = 0.62f, stiffness = 560f)
        } else {
            ProMotion.snappySpring(false, mode, style)
        }
        val sAnim = scaleAnim ?: Animatable(1f).also { scaleAnim = it }
        val dAnim = depthAnim ?: Animatable(0f).also { depthAnim = it }
        animJob?.cancel()
        animJob = coroutineScope.launch {
            launch { sAnim.animateTo(targetValue = target, animationSpec = scaleSpec) }
            launch { dAnim.animateTo(targetValue = if (pressed) 1f else 0f, animationSpec = tween(if (pressed) 50 else 110)) }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val s = scaleAnim?.value ?: 1f
            val d = depthAnim?.value ?: 0f
            if (s == 1f && d == 0f) {
                placeable.place(0, 0)
            } else {
                placeable.placeWithLayer(0, 0) {
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.05f * d
                }
            }
        }
    }
}
