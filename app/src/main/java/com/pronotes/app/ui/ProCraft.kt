package com.pronotes.app.ui

import android.content.SharedPreferences
import com.pronotes.app.data.LibraryDockAction

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState


import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.json.JSONObject

private data class ElementStyle(
    val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f,
    val tint: Long = 0L, val hidden: Boolean = false,
)

private class CraftScreen(val prefs: SharedPreferences, val route: String, val legacy: com.pronotes.app.data.AppSettings) {
    val elements = mutableStateMapOf<String, ElementStyle>()
    private val instances = mutableMapOf<String, Int>()
    val visibleBounds = mutableMapOf<Any, Pair<String, Rect>>()
    var editing by mutableStateOf(false)
    var selected by mutableStateOf("")
    var browsing by mutableStateOf(false)
    val groups = mutableStateMapOf<String, List<String>>()
    private val savedOrders = mutableStateMapOf<String, List<String>>()

    fun registerGroup(group: String, names: List<String>) {
        if (group !in savedOrders) {
            val saved = prefs.getString("$route/order/$group", "").orEmpty()
            savedOrders[group] = saved.split('|').filter(String::isNotEmpty)
        }
        groups[group] = names
        names.forEach(::register)
    }

    fun unregisterGroup(group: String, names: List<String>) {
        groups.remove(group)
        names.forEach(::unregister)
    }

    fun ordered(group: String, names: List<String>): List<String> =
        (savedOrders[group].orEmpty().filter { it in names } + names).distinct()

    fun moveInGroup(group: String, name: String, delta: Int) {
        val order = ordered(group, groups[group].orEmpty()).toMutableList()
        val from = order.indexOf(name)
        val to = from + delta
        if (from !in order.indices || to !in order.indices) return
        java.util.Collections.swap(order, from, to)
        savedOrders[group] = order
        prefs.edit().putString("$route/order/$group", order.joinToString("|")).apply()
    }

    fun resetOrder(group: String) {
        savedOrders[group] = emptyList()
        prefs.edit().remove("$route/order/$group").apply()
    }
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

@Composable
internal fun <T : Any> craftOrder(group: String, items: List<T>, name: (T) -> String): List<T> {
    val screen = LocalCraft.current ?: return items
    val byName = items.associateBy(name)
    val names = byName.keys.toList()
    DisposableEffect(screen, group, names) {
        screen.registerGroup(group, names)
        onDispose { screen.unregisterGroup(group, names) }
    }
    return screen.ordered(group, names)
        .filter { screen.elements[it]?.hidden != true }
        .mapNotNull { byName[it] }
}

internal fun Modifier.craftElement(name: String): Modifier = composed {
    val screen = LocalCraft.current ?: return@composed this
    val instance = remember { Any() }
    DisposableEffect(screen, name) {
        screen.register(name)
        onDispose {
            screen.visibleBounds.remove(instance)
            screen.unregister(name)
        }
    }
    val style = screen.elements[name] ?: ElementStyle()
    if (style.hidden) return@composed this.layout { _, constraints ->
        layout(constraints.minWidth, constraints.minHeight) {}
    }
    val bounds = LocalConfiguration.current
    val editMode = screen.editing
    val position = Modifier.graphicsLayer {
        translationX = style.x.coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f).dp.toPx()
        translationY = style.y.coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f).dp.toPx()
        if (style.tint != 0L) compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        scaleX = style.scale
        scaleY = style.scale
    }
    val outline = if (editMode) Modifier.border(
        1.dp, if (screen.selected == name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ) else Modifier
    val track = if (editMode) Modifier.onGloballyPositioned {
        screen.visibleBounds[instance] = name to it.boundsInWindow()
    } else Modifier
    val tint = if (style.tint == 0L) Modifier else Modifier.drawWithContent {
        drawContent()
        drawRect(Color(style.tint).copy(alpha = 0.38f), blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
    }
    this.then(position).then(track).then(outline).then(tint)
}

@Composable
internal fun WorkbenchButton() {
    val screen = LocalCraft.current ?: return
    IconButton(onClick = { screen.browsing = false; screen.editing = !screen.editing }) {
        val tint = if (screen.editing) MaterialTheme.colorScheme.primary else LocalContentColor.current
        Canvas(Modifier.size(22.dp).semantics { contentDescription = "Workbench" }) {
            val w = size.width
            val h = size.height
            drawLine(tint, Offset(w * .23f, h * .84f), Offset(w * .69f, h * .37f),
                strokeWidth = w * .16f, cap = StrokeCap.Round)
            val head = Path().apply {
                moveTo(w * .19f, h * .19f)
                quadraticTo(w * .63f, h * .01f, w * .85f, h * .26f)
                quadraticTo(w * .99f, h * .44f, w * .9f, h * .7f)
                quadraticTo(w * .84f, h * .45f, w * .65f, h * .33f)
                quadraticTo(w * .45f, h * .18f, w * .19f, h * .19f)
                close()
            }
            drawPath(head, tint)
        }
    }
}

@Composable
internal fun MathSparkIcon(modifier: Modifier, tint: Color) {
    Canvas(modifier) {
        val unit = size.minDimension
        val cx = unit * .7f
        val cy = unit * .28f
        val star = Path().apply {
            moveTo(cx, cy - unit * .22f)
            lineTo(cx + unit * .07f, cy - unit * .07f)
            lineTo(cx + unit * .22f, cy)
            lineTo(cx + unit * .07f, cy + unit * .07f)
            lineTo(cx, cy + unit * .22f)
            lineTo(cx - unit * .07f, cy + unit * .07f)
            lineTo(cx - unit * .22f, cy)
            lineTo(cx - unit * .07f, cy - unit * .07f)
            close()
        }
        drawPath(star, tint)
        val mark = Path().apply {
            moveTo(unit * .08f, unit * .63f)
            lineTo(unit * .24f, unit * .63f)
            lineTo(unit * .37f, unit * .89f)
            lineTo(unit * .52f, unit * .47f)
        }
        drawPath(mark, tint, style = Stroke(unit * .10f, cap = StrokeCap.Round))
    }
}

@Composable
internal fun ProCraftWorkspace(route: String, enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("procraft_elements", 0) }
    val screen = remember(route, prefs) {
        CraftScreen(prefs, route, com.pronotes.app.data.SettingsStore.get(context).settings.value)
    }
    BackHandler(enabled = screen.editing) { screen.editing = false; screen.browsing = false }
    CompositionLocalProvider(LocalCraft provides screen) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (screen.elements.any { (name, style) -> name.endsWith("header") && style.hidden }) {
                Box(Modifier.align(Alignment.TopEnd).statusBarsPadding()) { WorkbenchButton() }
            }
            if (screen.editing) {
                if (!screen.browsing) WorkbenchCanvas(screen, Modifier.matchParentSize())
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                        .padding(8.dp).widthIn(max = 540.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                ) {
                    WorkbenchControls(screen)
                }
            }
        }
    }
}

@Composable
private fun WorkbenchCanvas(screen: CraftScreen, modifier: Modifier) {
    val density = LocalDensity.current
    val bounds = LocalConfiguration.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { origin = it.positionInWindow() }
        .pointerInput(screen, density, bounds.screenWidthDp, bounds.screenHeightDp) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val anchor = origin + down.position
                val name = screen.visibleBounds.values.asSequence()
                    .filter { (name, rect) -> screen.elements[name]?.hidden == false && rect.contains(anchor) }
                    .minByOrNull { (_, rect) -> rect.width * rect.height }?.first
                    ?: return@awaitEachGesture
                screen.selected = name
                down.consume()
                val initial = screen.elements[name] ?: return@awaitEachGesture
                var moved = false
                do {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    val delta = change.position - down.position
                    change.consume()
                    if (delta.getDistance() >= viewConfiguration.touchSlop || moved) {
                        moved = true
                        screen.elements[name] = initial.copy(
                            x = (initial.x + with(density) { delta.x.toDp().value })
                                .coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f),
                            y = (initial.y + with(density) { delta.y.toDp().value })
                                .coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f),
                        )
                    }
                } while (change.pressed)
                if (moved) screen.elements[name]?.let { screen.save(name, it) }
            }
        })
}

@Composable
private fun WorkbenchControls(screen: CraftScreen) {
    val style = screen.elements[screen.selected]
    val selected = screen.selected
    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (style == null) "Tap or drag a control to edit" else selected,
                Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { screen.browsing = !screen.browsing }) {
                Text(if (screen.browsing) "Edit" else "Browse")
            }
            TextButton(onClick = { screen.editing = false; screen.browsing = false }) { Text("Done") }
        }
        if (style != null && !screen.browsing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Size")
                Slider(
                    value = style.scale,
                    valueRange = 0.65f..1.5f,
                    onValueChange = { screen.elements[selected] = style.copy(scale = it) },
                    onValueChangeFinished = { screen.elements[selected]?.let { screen.save(selected, it) } },
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                        .semantics { contentDescription = "Control size" },
                )
                Text("${(style.scale * 100).toInt()}%")
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                listOf(0L to "Default color", 0xFFFF9500L to "Orange", 0xFF489CFFL to "Blue",
                    0xFFAD79FFL to "Violet", 0xFF43CB9AL to "Green").forEach { (rgb, label) ->
                    IconButton(onClick = { screen.save(selected, style.copy(tint = rgb)) },
                        modifier = Modifier.size(40.dp).semantics { contentDescription = label }) {
                        val outline = MaterialTheme.colorScheme.onSurface
                        Canvas(Modifier.size(20.dp)) {
                            drawCircle(if (rgb == 0L) Color.Gray else Color(rgb))
                            if (style.tint == rgb) drawCircle(outline, style = Stroke(width = 2.dp.toPx()))
                        }
                    }
                }
                TextButton(onClick = { screen.save(selected, style.copy(hidden = !style.hidden)) }) {
                    Text(if (style.hidden) "Show" else "Hide")
                }
                TextButton(onClick = {
                    screen.save(selected, style.copy(x = 0f, y = 0f))
                }) { Text("Center on original position") }
                TextButton(onClick = { screen.save(selected, ElementStyle()) }) { Text("Reset") }
                val group = screen.groups.entries.firstOrNull { selected in it.value }
                if (group != null) {
                    val order = screen.ordered(group.key, group.value)
                    val index = order.indexOf(selected)
                    TextButton(enabled = index > 0, onClick = { screen.moveInGroup(group.key, selected, -1) }) { Text("Earlier") }
                    TextButton(enabled = index < order.lastIndex, onClick = { screen.moveInGroup(group.key, selected, 1) }) { Text("Later") }
                    TextButton(onClick = { screen.resetOrder(group.key) }) { Text("Reset order") }
                }
                val dock = LibraryDockAction.ordered(screen.dockOrder).filter { it.title in screen.elements }
                val index = dock.indexOfFirst { it.title == selected }
                if (group == null && index >= 0) {
                    TextButton(enabled = index > 0, onClick = { screen.moveDockAction(selected, -1) }) { Text("Earlier") }
                    TextButton(enabled = index < dock.lastIndex, onClick = { screen.moveDockAction(selected, 1) }) { Text("Later") }
                }
            }
        }
        val hidden = screen.elements.filterValues { it.hidden }.keys.sorted()
        if (hidden.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState())) {
            hidden.forEach { name ->
                TextButton(onClick = { screen.elements[name]?.let { screen.save(name, it.copy(hidden = false)) } }) {
                    Text("Show $name")
                }
            }
        }
    }
}
