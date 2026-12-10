package com.pronotes.app.ui

import android.os.Build
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.MotionStyle
import com.pronotes.app.data.PerformanceMode

/**
 * Pure, unit-testable One-Flow transition curve calculator.
 *
 * The "One-Flow" concept keeps every screen transition flowing in one continuous spatial shot:
 *  - Outgoing / background screens remain smoothly alive while receding in depth and progressively
 *    blurring into a frosted glass backdrop (`0.dp -> maxBlurDp`) instead of cutting abruptly.
 *  - Incoming screens glide forward into focus and settle crisply with zero idle blur cost once active.
 */
object OneFlowMotion {
    const val ONE_FLOW_DURATION_MS = 320
    const val ONE_FLOW_POP_DURATION_MS = 280

    fun backdropBlurDp(
        state: EnterExitState,
        reduceMotion: Boolean,
        reduceEffects: Boolean,
    ): Dp {
        if (reduceMotion || reduceEffects) return 0.dp
        return when (state) {
            EnterExitState.Visible -> 0.dp
            EnterExitState.PostExit -> 20.dp
            EnterExitState.PreEnter -> 10.dp
        }
    }

    fun backdropScale(
        state: EnterExitState,
        reduceMotion: Boolean,
    ): Float {
        if (reduceMotion) return 1f
        return when (state) {
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> 0.955f
            EnterExitState.PreEnter -> 0.985f
        }
    }

    fun backdropScrimAlpha(
        state: EnterExitState,
        reduceMotion: Boolean,
        darkUi: Boolean,
    ): Float {
        if (reduceMotion) return 0f
        return when (state) {
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> if (darkUi) 0.24f else 0.14f
            EnterExitState.PreEnter -> if (darkUi) 0.08f else 0.05f
        }
    }

    fun continuousEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
        style: MotionStyle = MotionStyle.SPRING,
    ): EnterTransition {
        if (reduceMotion) return fadeIn(tween(110, easing = FastOutSlowInEasing))
        val slideSpec = spring<IntOffset>(
            dampingRatio = 0.90f,
            stiffness = if (mode == PerformanceMode.MAXIMUM) 520f else 390f,
        )
        return fadeIn(tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing)) +
            slideInHorizontally(animationSpec = slideSpec) { (it * 0.06f).toInt() } +
            scaleIn(
                initialScale = 0.972f,
                transformOrigin = TransformOrigin(0.5f, 0.48f),
                animationSpec = tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }

    fun continuousExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(tween(100, easing = FastOutSlowInEasing))
        return fadeOut(tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing)) +
            scaleOut(
                targetScale = 0.955f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }

    fun continuousPopEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
    ): EnterTransition {
        if (reduceMotion) return fadeIn(tween(100, easing = FastOutSlowInEasing))
        return fadeIn(tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.955f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }

    fun continuousPopExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(tween(95, easing = FastOutSlowInEasing))
        return fadeOut(tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(animationSpec = tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing)) { (it * 0.055f).toInt() } +
            scaleOut(
                targetScale = 0.975f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }
}

/**
 * Wraps each destination screen inside the One-Flow NavHost so switching between ANY screens
 * creates a single continuous shot where the background screen progressively blurs and gently
 * recedes in depth while the incoming screen glides cleanly into focus.
 *
 * When settled (`Visible -> Visible`), zero blur modifier is attached so runtime performance
 * stays completely at native 120Hz with zero extra GPU passes.
 */
@Composable
fun AnimatedContentScope.OneFlowScreenStage(
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val darkUi = MaterialTheme.colorScheme.background.luminance() < 0.4f

    val blurDp by transition.animateDp(
        transitionSpec = { tween(durationMillis = OneFlowMotion.ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing) },
        label = "oneFlowBlur",
    ) { state ->
        OneFlowMotion.backdropBlurDp(state, reduceMotion, reduceEffects)
    }

    val depthScale by transition.animateFloat(
        transitionSpec = { tween(durationMillis = OneFlowMotion.ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing) },
        label = "oneFlowScale",
    ) { state ->
        OneFlowMotion.backdropScale(state, reduceMotion)
    }

    val scrimAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = OneFlowMotion.ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing) },
        label = "oneFlowScrim",
    ) { state ->
        OneFlowMotion.backdropScrimAlpha(state, reduceMotion, darkUi)
    }

    val isSettled = transition.currentState == EnterExitState.Visible &&
        transition.targetState == EnterExitState.Visible

    val applyBlur = !isSettled && blurDp > 0.5.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!isSettled) {
                    Modifier.graphicsLayer {
                        scaleX = depthScale
                        scaleY = depthScale
                    }
                } else {
                    Modifier
                },
            )
            .then(if (applyBlur) Modifier.blur(blurDp) else Modifier),
    ) {
        content()
        if (!isSettled && scrimAlpha > 0.005f) {
            val veil = if (darkUi) Color(0xFF070912) else Color(0xFFF6F7FB)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(veil.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) scrimAlpha else (scrimAlpha * 1.6f).coerceAtMost(0.45f))),
            )
        }
    }
}
