package com.pronotes.app.ui

import android.content.SharedPreferences
import com.pronotes.app.data.LibraryDockAction

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import org.json.JSONObject

private data class ElementStyle(
    val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f,
    val tint: Long = 0L, val hidden: Boolean = false,
)

private class CraftScreen(val prefs: SharedPreferences, val route: String, val legacy: com.pronotes.app.data.AppSettings) {
    val elements = mutableStateMapOf<String, ElementStyle>()
    private val instances = mutableMapOf<String, Int>()
    var editing by mutableStateOf(false)
    var selected by mutableStateOf("")
    var dockOrder by mutableStateOf(prefs.getString("$route/dock-order", legacy.proCraftDockOrder.takeIf { legacy.proCraftEnabled }.orEmpty()).orEmpty())
    fun moveDockAction(name: String, delta: Int) {
        val order = LibraryDockAction.ordered(dockOrder).toMutableList()
        val action = order.firstOrNull { it.title == name } ?: return
        val available = order.filter { it.title in elements }
        val other = available.getOrNull(available.indexOf(action) + delta) ?: return
        java.util.Collections.swap(order, order.indexOf(action), order.indexOf(other))
        dockOrder = order.joinToString(",") { it.name }
        prefs.edit().putString("$route/dock-order", dockOrder).apply()
    }
    private fun key(name: String) = "$route/$name"

    fun register(name: String) {
        instances[name] = (instances[name] ?: 0) + 1
        if (name in elements) return
        val json = prefs.getString(key(name), null)?.let { runCatching { JSONObject(it) }.getOrNull() }
        val oldKey = when (name) {
            "Reader" -> "library_reader_tab"
            "Create" -> "library_fab_btn"
            "Pages" -> "editor_pages_btn"
            "Extend page" -> "editor_extend_btn"
            else -> null
        }
        val styled = name == "Extend page" || LibraryDockAction.entries.any { it.title == name }
        elements[name] = if (json == null && legacy.proCraftEnabled) ElementStyle(
            hidden = oldKey != null && oldKey in legacy.proCraftHiddenElements.split(','),
            scale = if (styled) legacy.proCraftControlSize.scale else 1f,
            tint = if (styled) legacy.proCraftAccent?.argb ?: 0L else 0L,
        ) else if (json == null) ElementStyle() else ElementStyle(
            json.optDouble("x", 0.0).toFloat(), json.optDouble("y", 0.0).toFloat(),
            json.optDouble("scale", 1.0).toFloat().coerceIn(0.65f, 1.5f),
            json.optLong("tint"), json.optBoolean("hidden"),
        )
    }

    fun unregister(name: String) {
        val count = (instances[name] ?: 1) - 1
        if (count > 0) instances[name] = count else {
            instances.remove(name)
            elements.remove(name)
        }
    }

    fun save(name: String, value: ElementStyle) {
        elements[name] = value
        val json = JSONObject().put("x", value.x.toDouble()).put("y", value.y.toDouble())
            .put("scale", value.scale.toDouble()).put("tint", value.tint).put("hidden", value.hidden)
        prefs.edit().putString(key(name), json.toString()).apply()
    }
}

private val LocalCraft = staticCompositionLocalOf<CraftScreen?> { null }

@Composable
internal fun craftDockActions(actions: List<LibraryDockAction>): List<LibraryDockAction> {
    val screen = LocalCraft.current ?: return actions
    DisposableEffect(screen, actions) {
        actions.forEach { screen.register(it.title) }
        onDispose { actions.forEach { screen.unregister(it.title) } }
    }
    val order = if (screen.dockOrder.isEmpty()) actions else LibraryDockAction.ordered(screen.dockOrder)
    return order.filter { it in actions && screen.elements[it.title]?.hidden != true }
}

internal fun Modifier.craftElement(name: String): Modifier = composed {
    val screen = LocalCraft.current ?: return@composed this
    DisposableEffect(screen, name) {
        screen.register(name)
        onDispose { screen.unregister(name) }
    }
    val style = screen.elements[name] ?: ElementStyle()
    if (style.hidden) return@composed this.layout { _, constraints ->
        layout(constraints.minWidth, constraints.minHeight) {}
    }
    val bounds = LocalConfiguration.current
    val editMode = screen.editing && screen.selected == name
    val position = Modifier.graphicsLayer {
        translationX = style.x.coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f).dp.toPx()
        translationY = style.y.coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f).dp.toPx()
        if (style.tint != 0L) compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        scaleX = style.scale
        scaleY = style.scale
    }
    val drag = if (editMode) Modifier.border(1.dp, MaterialTheme.colorScheme.primary)
        .pointerInput(screen, name, bounds.screenWidthDp, bounds.screenHeightDp) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                down.consume()
                do {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes
                        .firstOrNull { it.id == down.id } ?: break
                    val delta = change.positionChange()
                    change.consume()
                    val old = screen.elements[name] ?: break
                    if (delta.x != 0f || delta.y != 0f) {
                        screen.elements[name] = old.copy(
                            x = (old.x + delta.x.toDp().value * old.scale)
                                .coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f),
                            y = (old.y + delta.y.toDp().value * old.scale)
                                .coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f),
                        )
                    }
                } while (change.pressed)
                screen.elements[name]?.let { screen.save(name, it) }
            }
        } else Modifier
    val tint = if (style.tint == 0L) Modifier else Modifier.drawWithContent {
        drawContent()
        drawRect(Color(style.tint).copy(alpha = 0.38f), blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
    }
    this.then(position).then(drag).then(tint)
}

@Composable
internal fun ProCraftWorkspace(route: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("procraft_elements", 0) }
    val screen = remember(route, prefs) { CraftScreen(prefs, route, com.pronotes.app.data.SettingsStore.get(context).settings.value) }
    var panel by remember(screen) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCraft provides screen) { content() }
        FilledTonalIconButton(
            onClick = { panel = true },
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp).size(40.dp),
        ) { Icon(Icons.Outlined.Tune, "ProCraft · edit this screen") }
    }
    if (panel) AlertDialog(
        onDismissRequest = { panel = false },
        title = { Text("Edit this screen") },
        text = {
            val names = screen.elements.keys.sorted()
            val name = screen.selected.takeIf { it in names } ?: names.firstOrNull()
            val style = name?.let { screen.elements[it] }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                names.forEach { element ->
                    TextButton(onClick = { screen.selected = element }) {
                        Text((if (element == name) "✓ " else "") + element +
                            (if (screen.elements[element]?.hidden == true) " (hidden)" else ""))
                    }
                }
                if (name != null && style != null) {
                    HorizontalDivider()
                    Text("Size · ${(style.scale * 100).toInt()}%")
                    Slider(value = style.scale, valueRange = 0.65f..1.5f,
                        onValueChange = { screen.elements[name] = style.copy(scale = it) },
                        onValueChangeFinished = { screen.elements[name]?.let { screen.save(name, it) } })
                    val dock = LibraryDockAction.ordered(screen.dockOrder).filter { it.title in screen.elements }
                    val index = dock.indexOfFirst { it.title == name }
                    if (index >= 0) Row {
                        TextButton(enabled = index > 0, onClick = { screen.moveDockAction(name, -1) }) { Text("Earlier") }
                        TextButton(enabled = index < dock.lastIndex, onClick = { screen.moveDockAction(name, 1) }) { Text("Later") }
                    }
                    Text("Tint")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0L to "Default", 0xFFFF9500L to "Orange", 0xFF489CFFL to "Blue",
                            0xFFAD79FFL to "Violet", 0xFF43CB9AL to "Green").forEach { (rgb, label) ->
                            IconButton(onClick = { screen.save(name, style.copy(tint = rgb)) }, modifier = Modifier.size(38.dp)) {
                                androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                                    drawCircle(if (rgb == 0L) Color.Gray else Color(rgb))
                                }
                                if (style.tint == rgb) Text("✓")
                                Spacer(Modifier.semantics { contentDescription = label })
                            }
                        }
                    }
                    Row {
                        TextButton(onClick = { screen.save(name, style.copy(hidden = !style.hidden)) }) {
                            Text(if (style.hidden) "Show" else "Hide")
                        }
                        TextButton(onClick = { screen.save(name, ElementStyle()) }) { Text("Reset element") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { screen.editing = false; panel = false }) { Text("Done") } },
        dismissButton = { TextButton(onClick = { if (screen.selected !in screen.elements) screen.selected = screen.elements.keys.minOrNull().orEmpty()
            screen.editing = true
            panel = false }) { Text("Drag to arrange") } },
    )
}
