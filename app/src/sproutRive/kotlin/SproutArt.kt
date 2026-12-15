package com.pronotes.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.core.Rive
import com.pronotes.app.R

@Composable
internal fun SproutArt(modifier: Modifier, still: Boolean) {
    if (still) {
        StaticSprout(modifier)
        return
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            Rive.init(context.applicationContext)
            RiveAnimationView(context).apply {
                setRiveResource(R.raw.sprout, stateMachineName = "Greeting")
            }
        },
    )
}
