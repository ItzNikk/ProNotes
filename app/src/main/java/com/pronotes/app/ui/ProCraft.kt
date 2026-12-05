package com.pronotes.app.ui

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.LibraryDockAction
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ElementStyle(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val tint: Long = 0L,
    val hidden: Boolean = false,
    val alpha: Float = 1f,
)

private data class CraftSnapshot(
    val elements: Map<String, ElementStyle>,
    val orders: Map<String, List<String>>,
    val dockOrder: String,
)

private enum class CraftPreset(val label: String, val scale: Float) {
    DEFAULT("Default", 1.0f),
    COMPACT("Compact", 0.88f),
    LARGE_TOUCH("Large Touch", 1.18f),
}

private class CraftScreen(
    val prefs: SharedPreferences,
    val route: String,
    val legacy: com.pronotes.app.data.AppSettings,
) {
    val elements = mutableStateMapOf<String, ElementStyle>()
    private val instances = mutableMapOf<String, Int>()
    val visibleBounds = mutableMapOf<Any, Pair<String, Rect>>()
    var editing by mutableStateOf(false)
    var selected by mutableStateOf("")
    var browsing by mutableStateOf(false)
    var snapToGrid by mutableStateOf(prefs.getBoolean("$route/snap_grid", true))
    var draggingName by mutableStateOf<String?>(null)
    var guideXWindow by mutableStateOf<Float?>(null)
    var guideYWindow by mutableStateOf<Float?>(null)
    val groups = mutableStateMapOf<String, List<String>>()
    private val savedOrders = mutableStateMapOf<String, List<String>>()
    private val undoStack = mutableStateListOf<CraftSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    private fun pushUndo() {
        val snap = CraftSnapshot(
            elements = elements.toMap(),
            orders = savedOrders.mapValues { it.value.toList() },
            dockOrder = dockOrder,
        )
        if (undoStack.lastOrNull() == snap) return
        if (undoStack.size >= 24) undoStack.removeAt(0)
        undoStack.add(snap)
    }

    fun undo() {
        val snap = undoStack.removeLastOrNull() ?: return
        val edit = prefs.edit()
        snap.elements.forEach { (name, style) ->
            if (name in elements) {
                elements[name] = style
                edit.putString(key(name), styleToJson(style).toString())
            }
        }
        snap.orders.forEach { (group, order) ->
            savedOrders[group] = order
            if (order.isEmpty()) edit.remove("$route/order/$group")
            else edit.putString("$route/order/$group", order.joinToString("|"))
        }
        dockOrder = snap.dockOrder
        if (dockOrder.isEmpty()) edit.remove("$route/dock-order")
        else edit.putString("$route/dock-order", dockOrder)
        edit.apply()
    }

    fun toggleSnapToGrid() {
        snapToGrid = !snapToGrid
        prefs.edit().putBoolean("$route/snap_grid", snapToGrid).apply()
    }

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
        pushUndo()
        java.util.Collections.swap(order, from, to)
        savedOrders[group] = order
        prefs.edit().putString("$route/order/$group", order.joinToString("|")).apply()
    }

    fun resetOrder(group: String) {
        pushUndo()
        savedOrders[group] = emptyList()
        prefs.edit().remove("$route/order/$group").apply()
    }

    var dockOrder by mutableStateOf(
        prefs.getString("$route/dock-order", legacy.proCraftDockOrder.takeIf { legacy.proCraftEnabled }.orEmpty()).orEmpty(),
    )

    fun moveDockAction(name: String, delta: Int) {
        val order = LibraryDockAction.ordered(dockOrder).toMutableList()
        val action = order.firstOrNull { it.title == name } ?: return
        val available = order.filter { it.title in elements }
        val other = available.getOrNull(available.indexOf(action) + delta) ?: return
        pushUndo()
        java.util.Collections.swap(order, order.indexOf(action), order.indexOf(other))
        dockOrder = order.joinToString(",") { it.name }
        prefs.edit().putString("$route/dock-order", dockOrder).apply()
    }

    private fun key(name: String) = "$route/$name"

    private fun styleToJson(value: ElementStyle): JSONObject =
        JSONObject()
            .put("x", value.x.toDouble())
            .put("y", value.y.toDouble())
            .put("scale", value.scale.toDouble())
            .put("tint", value.tint)
            .put("hidden", value.hidden)
            .put("alpha", value.alpha.toDouble())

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
            alpha = 1f,
        ) else if (json == null) ElementStyle() else ElementStyle(
            x = json.optDouble("x", 0.0).toFloat(),
            y = json.optDouble("y", 0.0).toFloat(),
            scale = json.optDouble("scale", 1.0).toFloat().coerceIn(0.65f, 1.5f),
            tint = json.optLong("tint"),
            hidden = json.optBoolean("hidden"),
            alpha = json.optDouble("alpha", 1.0).toFloat().coerceIn(0.35f, 1f),
        )
    }

    fun unregister(name: String) {
        val count = (instances[name] ?: 1) - 1
        if (count > 0) instances[name] = count else {
            instances.remove(name)
            elements.remove(name)
        }
    }

    fun recordUndoPoint() = pushUndo()

    fun save(name: String, value: ElementStyle, recordUndo: Boolean = true) {
        if (recordUndo && elements[name] != value) pushUndo()
        elements[name] = value
        prefs.edit().putString(key(name), styleToJson(value).toString()).apply()
    }

    fun applyPreset(preset: CraftPreset) {
        pushUndo()
        val edit = prefs.edit()
        if (preset == CraftPreset.DEFAULT) {
            elements.keys.toList().forEach { name ->
                val reset = ElementStyle()
                elements[name] = reset
                edit.putString(key(name), styleToJson(reset).toString())
            }
            groups.keys.forEach { group ->
                savedOrders[group] = emptyList()
                edit.remove("$route/order/$group")
            }
            dockOrder = ""
            edit.remove("$route/dock-order")
        } else {
            elements.keys.toList().forEach { name ->
                val cur = elements[name] ?: ElementStyle()
                val next = cur.copy(scale = preset.scale.coerceIn(0.65f, 1.5f))
                elements[name] = next
                edit.putString(key(name), styleToJson(next).toString())
            }
        }
        edit.apply()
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
        if (style.tint != 0L) compositingStrategy = CompositingStrategy.Offscreen
        scaleX = style.scale
        scaleY = style.scale
        alpha = style.alpha.coerceIn(0.35f, 1f)
    }
    val outline = if (editMode) Modifier.border(
        width = if (screen.selected == name) 1.5.dp else 1.dp,
        color = if (screen.selected == name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        shape = RoundedCornerShape(8.dp),
    ) else Modifier
    val track = if (editMode) Modifier.onGloballyPositioned {
        screen.visibleBounds[instance] = name to it.boundsInWindow()
    } else Modifier
    val tint = if (style.tint == 0L) Modifier else Modifier.drawWithContent {
        drawContent()
        drawRect(Color(style.tint).copy(alpha = 0.38f), blendMode = BlendMode.SrcAtop)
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
            drawLine(
                tint,
                Offset(w * .23f, h * .84f),
                Offset(w * .69f, h * .37f),
                strokeWidth = w * .16f,
                cap = StrokeCap.Round,
            )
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
                        .padding(8.dp).widthIn(max = 560.dp).fillMaxWidth(),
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
    val guideColor = MaterialTheme.colorScheme.primary
    var origin by remember { mutableStateOf(Offset.Zero) }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

    Box(
        modifier
            .onGloballyPositioned { origin = it.positionInWindow() }
            .pointerInput(screen, density, bounds.screenWidthDp, bounds.screenHeightDp) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val anchor = origin + down.position
                    val hit = screen.visibleBounds.values.asSequence()
                        .filter { (name, rect) -> screen.elements[name]?.hidden == false && rect.contains(anchor) }
                        .minByOrNull { (_, rect) -> rect.width * rect.height }
                        ?: return@awaitEachGesture
                    val name = hit.first
                    val initialRect = hit.second
                    screen.selected = name
                    down.consume()
                    val initial = screen.elements[name] ?: return@awaitEachGesture
                    val origCenterX = initialRect.center.x - with(density) { initial.x.dp.toPx() }
                    val origCenterY = initialRect.center.y - with(density) { initial.y.dp.toPx() }
                    var moved = false
                    var undoRecorded = false
                    try {
                        do {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.position - down.position
                            change.consume()
                            if (delta.getDistance() >= viewConfiguration.touchSlop || moved) {
                                if (!undoRecorded) {
                                    screen.recordUndoPoint()
                                    undoRecorded = true
                                }
                                moved = true
                                screen.draggingName = name
                                var nx = (initial.x + with(density) { delta.x.toDp().value })
                                    .coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f)
                                var ny = (initial.y + with(density) { delta.y.toDp().value })
                                    .coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f)
                                if (screen.snapToGrid) {
                                    nx = (nx / 4f).roundToInt() * 4f
                                    ny = (ny / 4f).roundToInt() * 4f
                                }
                                // Magnetic snap back to original axis when close
                                var gx: Float? = null
                                var gy: Float? = null
                                if (abs(nx) <= 5f) {
                                    nx = 0f
                                    gx = origCenterX
                                }
                                if (abs(ny) <= 5f) {
                                    ny = 0f
                                    gy = origCenterY
                                }
                                screen.guideXWindow = gx
                                screen.guideYWindow = gy
                                screen.elements[name] = initial.copy(x = nx, y = ny)
                            }
                        } while (change.pressed)
                        if (moved) screen.elements[name]?.let { screen.save(name, it, recordUndo = false) }
                    } finally {
                        screen.draggingName = null
                        screen.guideXWindow = null
                        screen.guideYWindow = null
                    }
                }
            },
    ) {
        // Alignment guides drawn only during active drag
        val gx = screen.guideXWindow
        val gy = screen.guideYWindow
        if (gx != null || gy != null) {
            Canvas(Modifier.matchParentSize()) {
                if (gx != null) {
                    val lx = gx - origin.x
                    drawLine(
                        color = guideColor.copy(alpha = 0.72f),
                        start = Offset(lx, 0f),
                        end = Offset(lx, size.height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }
                if (gy != null) {
                    val ly = gy - origin.y
                    drawLine(
                        color = guideColor.copy(alpha = 0.72f),
                        start = Offset(0f, ly),
                        end = Offset(size.width, ly),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }
            }
        }
        // Compact live offset badge while dragging
        val activeDrag = screen.draggingName
        val dragStyle = activeDrag?.let { screen.elements[it] }
        if (activeDrag != null && dragStyle != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    "$activeDrag  ·  x ${dragStyle.x.roundToInt()}dp, y ${dragStyle.y.roundToInt()}dp",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        }
    }
}

private val CraftTintSwatches = listOf(
    0L to "Default color",
    0xFFFF9500L to "Orange",
    0xFF489CFFL to "Blue",
    0xFFAD79FFL to "Violet",
    0xFF43CB9AL to "Green",
    0xFFFF5C8AL to "Rose",
    0xFF2DD4BFL to "Teal",
    0xFFFACC15L to "Gold",
)

@Composable
private fun WorkbenchControls(screen: CraftScreen) {
    val style = screen.elements[screen.selected]
    val selected = screen.selected
    var sliderUndoPushed by remember(selected) { mutableStateOf(false) }

    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (style == null) "Tap or drag a control to edit" else selected,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (screen.canUndo) {
                TextButton(onClick = { screen.undo() }) { Text("Undo") }
            }
            TextButton(onClick = { screen.browsing = !screen.browsing }) {
                Text(if (screen.browsing) "Edit" else "Browse")
            }
            TextButton(onClick = { screen.editing = false; screen.browsing = false }) { Text("Done") }
        }
        if (!screen.browsing) {
            // Quick presets & snap toggle bar
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = screen.snapToGrid,
                    onClick = { screen.toggleSnapToGrid() },
                    label = { Text("Snap 4dp", style = MaterialTheme.typography.labelSmall) },
                )
                CraftPreset.entries.forEach { preset ->
                    TextButton(onClick = { screen.applyPreset(preset) }) {
                        Text(preset.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (style != null && !screen.browsing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Size", Modifier.width(52.dp), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = style.scale,
                    valueRange = 0.65f..1.5f,
                    onValueChange = {
                        if (!sliderUndoPushed) {
                            screen.recordUndoPoint()
                            sliderUndoPushed = true
                        }
                        screen.elements[selected] = style.copy(scale = it)
                    },
                    onValueChangeFinished = {
                        sliderUndoPushed = false
                        screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        .semantics { contentDescription = "Control size" },
                )
                Text("${(style.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Opacity", Modifier.width(52.dp), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = style.alpha,
                    valueRange = 0.35f..1f,
                    onValueChange = {
                        if (!sliderUndoPushed) {
                            screen.recordUndoPoint()
                            sliderUndoPushed = true
                        }
                        screen.elements[selected] = style.copy(alpha = it)
                    },
                    onValueChangeFinished = {
                        sliderUndoPushed = false
                        screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        .semantics { contentDescription = "Control opacity" },
                )
                Text("${(style.alpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                CraftTintSwatches.forEach { (rgb, label) ->
                    IconButton(
                        onClick = { screen.save(selected, style.copy(tint = rgb)) },
                        modifier = Modifier.size(38.dp).semantics { contentDescription = label },
                    ) {
                        val outline = MaterialTheme.colorScheme.onSurface
                        Canvas(Modifier.size(20.dp)) {
                            drawCircle(if (rgb == 0L) Color.Gray else Color(rgb))
                            if (style.tint == rgb) drawCircle(outline, style = Stroke(width = 2.dp.toPx()))
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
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
