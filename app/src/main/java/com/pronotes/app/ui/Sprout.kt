package com.pronotes.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.LibraryPet
import com.pronotes.app.data.PerformanceMode
import com.pronotes.app.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun selectedPet(store: SettingsStore): LibraryPet {
    val pet by remember(store) { store.select { it.companionPet } }
        .collectAsStateWithLifecycle(initialValue = store.settings.value.companionPet)
    return pet
}

@Composable
internal fun CompanionPrompt(store: SettingsStore) {
    if (selectedPet(store) != LibraryPet.ASK) return
    fun choose(pet: LibraryPet) = store.update { it.copy(companionPet = pet) }
    AppDialog(
        title = { Text("Choose a library pet") },
        text = {
            Column {
                Text("Tap a pet to choose it. Your companion stays outside your notes. Change it anytime in Appearance.")
                PetChoices(LibraryPet.ASK) { choose(it) }
            }
        },
        onDismissRequest = { choose(LibraryPet.OFF) },
        confirmButton = { TextButton(onClick = { choose(LibraryPet.OFF) }) { Text("No pet") } },
    )
}

@Composable
internal fun PetChoices(selected: LibraryPet, onPick: (LibraryPet) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(LibraryPet.DOG, LibraryPet.CAT, LibraryPet.DRAGON).forEach { pet ->
                Surface(
                    selected = selected == pet, onClick = { onPick(pet) },
                    modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                    color = if (selected == pet) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                ) {
                    Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        RenderedPet(Modifier.size(48.dp), pet, 0, true)
                        Text(pet.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (selected != LibraryPet.ASK) {
            TextButton(onClick = { onPick(LibraryPet.OFF) }, enabled = selected != LibraryPet.OFF) {
                Text(if (selected == LibraryPet.OFF) "Pet is off" else "Turn off pet")
            }
        }
    }
}

@Composable
internal fun Sprout(size: Dp, greeting: Int = 0, encourage: Boolean = false) {
    val context = LocalContext.current
    val pet = selectedPet(remember(context) { SettingsStore.get(context) })
    if (pet == LibraryPet.ASK || pet == LibraryPet.OFF) return
    val still = LocalReduceMotion.current || LocalReduceEffects.current ||
        LocalPerformanceMode.current == PerformanceMode.MAXIMUM
    var taps by remember(pet) { mutableIntStateOf(0) }
    val haptics = rememberProHaptics()
    val modifier = Modifier.size(size.coerceAtLeast(48.dp))
        .semantics { contentDescription = pet.label }
        .clickable(onClickLabel = "Pet the " + pet.label.lowercase()) {
            haptics.tap()
            taps++
        }
    var cheer by remember(pet) { mutableIntStateOf(0) }
    LaunchedEffect(pet, encourage, still) {
        if (encourage && !still) {
            kotlinx.coroutines.delay(4500)
            cheer++
        }
    }
    val reaction = greeting + taps + cheer
    var talking by remember(pet) { mutableStateOf(false) }
    LaunchedEffect(reaction, encourage) {
        if (encourage && reaction > 0) {
            talking = true
            kotlinx.coroutines.delay(2400)
            talking = false
        }
    }
    Box {
        key(pet) { SproutArt(modifier, pet, reaction, still) }
        if (talking) androidx.compose.ui.window.Popup(
            alignment = Alignment.TopEnd,
            offset = androidx.compose.ui.unit.IntOffset(0, with(androidx.compose.ui.platform.LocalDensity.current) { (-28).dp.roundToPx() })
        ) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp, 16.dp, 3.dp, 16.dp),
                color = androidx.compose.ui.graphics.Color(0xFFFFEDAF),
                contentColor = androidx.compose.ui.graphics.Color(0xFF562D44),
                shadowElevation = 2.dp
            ) {
                Text(when (reaction % 3) {
                    1 -> "You've got this!"
                    2 -> "One page at a time"
                    else -> "Keep going!"
                }, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// Offline frames come directly from the Rive artboard. Decode away from the UI thread.
@Composable
internal fun RenderedPet(modifier: Modifier, pet: LibraryPet, reaction: Int, still: Boolean) {
    val assets = LocalContext.current.assets
    val frames by produceState<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList(), pet, still) {
        fun load(index: Int) = assets.open("companions/" + pet.label + index + ".png").use {
            checkNotNull(android.graphics.BitmapFactory.decodeStream(it)).asImageBitmap()
        }
        val rest = withContext(Dispatchers.IO) { load(19) }
        value = listOf(rest)
        if (!still) value = withContext(Dispatchers.IO) { List(19) { load(it) } + rest }
    }
    val frame = remember(pet) { androidx.compose.animation.core.Animatable(19f) }
    LaunchedEffect(reaction, frames.size, still) {
        if (still || frames.size < 20) return@LaunchedEffect
        frame.snapTo(0f)
        frame.animateTo(19f, androidx.compose.animation.core.tween(660, easing = androidx.compose.animation.core.LinearEasing))
    }
    Canvas(modifier) {
        if (frames.isNotEmpty()) drawImage(
            image = frames[frame.value.toInt().coerceIn(0, frames.lastIndex)],
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        )
    }
}
