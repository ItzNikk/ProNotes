package com.pronotes.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pronotes.app.data.LibraryPet

@Composable
internal fun SproutArt(modifier: Modifier, pet: LibraryPet, reaction: Int, still: Boolean) {
    RenderedPet(modifier, pet, reaction, still)
}
