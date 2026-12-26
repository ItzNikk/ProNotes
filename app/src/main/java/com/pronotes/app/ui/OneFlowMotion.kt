package com.pronotes.app.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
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
    const val ONE_FLOW_DURATION_MS = 210
    const val ONE_FLOW_POP_DURATION_MS = 180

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
        if (reduceMotion) return fadeIn(tween(90, easing = FastOutSlowInEasing))
        val slideSpec = spring<IntOffset>(
            dampingRatio = 0.92f,
            stiffness = if (mode == PerformanceMode.MAXIMUM) 680f else 520f,
        )
        return fadeIn(tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing)) +
            slideInHorizontally(animationSpec = slideSpec) { (it * 0.05f).toInt() } +
            scaleIn(
                initialScale = 0.976f,
                transformOrigin = TransformOrigin(0.5f, 0.48f),
                animationSpec = tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }

    fun continuousExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(tween(85, easing = FastOutSlowInEasing))
        return fadeOut(tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing)) +
            scaleOut(
                targetScale = 0.962f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }

    fun continuousPopEnter(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
    ): EnterTransition {
        if (reduceMotion) return fadeIn(tween(85, easing = FastOutSlowInEasing))
        return fadeIn(tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.962f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }

    fun continuousPopExit(
        reduceMotion: Boolean,
        mode: PerformanceMode = PerformanceMode.BALANCED,
    ): ExitTransition {
        if (reduceMotion) return fadeOut(tween(80, easing = FastOutSlowInEasing))
        return fadeOut(tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(animationSpec = tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing)) { (it * 0.05f).toInt() } +
            scaleOut(
                targetScale = 0.978f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(ONE_FLOW_POP_DURATION_MS, easing = FastOutSlowInEasing),
            )
    }
}

/**
 * Wraps each destination screen inside the One-Flow NavHost so switching between ANY screens
 * creates a single continuous shot where the background screen gently recedes in depth with a
 * hardware-composited scrim veil while the incoming screen glides cleanly into focus at 120Hz+.
 */
@Composable
fun AnimatedContentScope.OneFlowScreenStage(
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
        return
    }
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    val liveBlur = LocalLiveBlur.current
    val darkUi = MaterialTheme.colorScheme.background.luminance() < 0.4f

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

    val blurEnabled = android.os.Build.VERSION.SDK_INT >= 31 && !reduceMotion && !reduceEffects && liveBlur
    val motionBlurDp by transition.animateDp(
        transitionSpec = { tween(durationMillis = OneFlowMotion.ONE_FLOW_DURATION_MS, easing = FastOutSlowInEasing) },
        label = "oneFlowMotionBlur",
    ) { state ->
        if (!blurEnabled) 0.dp else when (state) {
            EnterExitState.Visible -> 0.dp
            EnterExitState.PostExit -> 12.dp
            EnterExitState.PreEnter -> 9.dp
        }
    }

    val isSettled = transition.currentState == EnterExitState.Visible &&
        transition.targetState == EnterExitState.Visible

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!isSettled) {
                    Modifier
                        .graphicsLayer {
                            scaleX = depthScale
                            scaleY = depthScale
                        }
                        .appMotionBlur(
                            enabled = blurEnabled && motionBlurDp > 0.35.dp,
                            radiusXDp = motionBlurDp * 1.35f,
                            radiusYDp = motionBlurDp * 0.40f,
                        )
                } else {
                    Modifier
                },
            ),
    ) {
        content()
        if (!isSettled && scrimAlpha > 0.005f) {
            val veil = if (darkUi) Color(0xFF070912) else Color(0xFFF6F7FB)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(veil.copy(alpha = (scrimAlpha * 1.15f).coerceAtMost(0.34f))),
            )
        }
    }
}
