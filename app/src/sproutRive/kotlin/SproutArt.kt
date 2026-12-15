package com.pronotes.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pronotes.app.data.LibraryPet
import androidx.compose.ui.viewinterop.AndroidView
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.core.Rive
import com.pronotes.app.R

@Composable
internal fun SproutArt(modifier: Modifier, pet: LibraryPet, reaction: Int, still: Boolean) {
    if (still) {
        RenderedPet(modifier, pet, 0, true)
        return
    }
    val lastReaction = androidx.compose.runtime.remember { intArrayOf(reaction) }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            Rive.init(context.applicationContext)
            RiveAnimationView(context).apply {
                setRiveResource(R.raw.sprout, artboardName = pet.label, stateMachineName = "Greeting")
                isClickable = false
            }
        },
        update = { view ->
            if (lastReaction[0] != reaction) {
                view.fireState("Greeting", "Pet")
                lastReaction[0] = reaction
            }
        },
    )
}
