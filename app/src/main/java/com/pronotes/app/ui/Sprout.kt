package com.pronotes.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.pronotes.app.R
import com.pronotes.app.data.PerformanceMode

/** Decorative companion. Only the graphics layer observes animation frames. */
@Composable
internal fun Sprout(size: Dp, greeting: Int = 0) {
    val still = LocalReduceMotion.current || LocalReduceEffects.current ||
        LocalPerformanceMode.current == PerformanceMode.MAXIMUM
    val lift = remember { Animatable(0f) }
    LaunchedEffect(greeting, still) {
        lift.snapTo(0f)
        if (!still) {
            lift.animateTo(1f, tween(170))
            lift.animateTo(0f, spring(dampingRatio = .48f, stiffness = 310f))
        }
    }
    Box(Modifier.size(size).graphicsLayer {
        translationY = -this.size.height * .10f * lift.value
        rotationZ = -10f * lift.value
        scaleY = 1f + .06f * lift.value
        scaleX = 1f - .04f * lift.value
    }) {
        SproutArt(Modifier.fillMaxSize(), still)
    }
}

@Composable
internal fun StaticSprout(modifier: Modifier) {
    Image(painterResource(R.drawable.sprout), contentDescription = null,
        modifier = modifier.graphicsLayer { scaleX = 1.55f; scaleY = 1.55f })
}
