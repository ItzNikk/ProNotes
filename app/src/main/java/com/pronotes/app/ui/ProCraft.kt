package com.pronotes.app.ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignCenter
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.zIndex
import com.pronotes.app.data.LibraryDockAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

private data class ElementStyle(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val scaleX: Float = scale,
    val scaleY: Float = scale,
    val lockAspect: Boolean = true,
    val tint: Long = 0L,
    val hidden: Boolean = false,
    val alpha: Float = 1f,
    val rotation: Float = 0f,
    val cornerDp: Float = -1f, // -1f = Auto / element default
    val tintStrength: Float = 0.38f,
    val bgImagePath: String = "",
    val bgImageAlpha: Float = 0.88f,
)

private object CraftBgImageCache {
    private val cache = LruCache<String, ImageBitmap>(12)

    fun get(path: String): ImageBitmap? = if (path.isBlank()) null else cache.get(path)

    fun load(path: String): ImageBitmap? {
        if (path.isBlank()) return null
        cache.get(path)?.let { return it }
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val maxEdge = max(bounds.outWidth, bounds.outHeight)
        if (maxEdge <= 0) return null
        var sample = 1
        while (maxEdge / sample > 1280) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(path, opts) ?: return null
        val img = bmp.asImageBitmap()
        cache.put(path, img)
        return img
    }
}

private suspend fun copyCraftBgImage(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "workbench_bg").apply { mkdirs() }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxEdge = max(bounds.outWidth, bounds.outHeight)
        if (maxEdge <= 0) return@runCatching null
        var sample = 1
        while (maxEdge / sample > 1280) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null
        val outFile = File(dir, "craft_bg_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        decoded.recycle()
        outFile.absolutePath
    }.getOrNull()
}

private enum class ResizeHandle {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT,
    LEFT, RIGHT, TOP, BOTTOM,
}

private data class CraftSnapshot(
    val elements: Map<String, ElementStyle>,
    val orders: Map<String, List<String>>,
    val dockOrder: String,
)

private data class CraftSavedPreset(
    val name: String,
    val snapshot: CraftSnapshot,
)

private enum class CraftPreset(
    val label: String,
    val subtitle: String,
    val scale: Float,
    val alpha: Float = 1f,
    val cornerDp: Float = -1f,
) {
    COMPACT("Compact", "88% size", 0.88f, 1.0f, 10f),
    LARGE_TOUCH("Large Touch", "118% targets", 1.18f, 1.0f, 16f),
    MINIMAL("Minimal", "Subtle 78% opacity", 0.92f, 0.78f, 14f),
    SLEEK_PILL("Sleek Pill", "Rounded soft bars", 0.96f, 0.92f, 24f),
    BOLD("Bold", "Crisp 108% focus", 1.08f, 1.0f, 8f),
}

private enum class CraftDockPosition(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom"),
}

private enum class CraftSnapGrid(val label: String, val stepDp: Int) {
    OFF("Snap: Off", 0),
    GRID_4("Snap: 4dp", 4),
    GRID_8("Snap: 8dp", 8),
}

private class CraftScreen(
    val prefs: SharedPreferences,
    val route: String,
    val legacy: com.pronotes.app.data.AppSettings,
) {
    val elements = mutableStateMapOf<String, ElementStyle>()
    val containers = mutableSetOf<String>()
    private val instances = mutableMapOf<String, Int>()
    val visibleBounds = mutableMapOf<Any, Pair<String, Rect>>()
    var workbenchEnabled by mutableStateOf(true)
    var editing by mutableStateOf(false)
    var selected by mutableStateOf("")
    var browsing by mutableStateOf(false)
    var minimized by mutableStateOf(false)
    var dockPosition by mutableStateOf(
        runCatching {
            CraftDockPosition.valueOf(prefs.getString("workbench_dock", CraftDockPosition.TOP.name) ?: CraftDockPosition.TOP.name)
        }.getOrDefault(CraftDockPosition.TOP),
    )
    var snapGrid by mutableStateOf(
        runCatching {
            val saved = prefs.getString("$route/snap_step", null)
            if (saved != null) CraftSnapGrid.valueOf(saved)
            else if (prefs.getBoolean("$route/snap_grid", true)) CraftSnapGrid.GRID_4
            else CraftSnapGrid.OFF
        }.getOrDefault(CraftSnapGrid.GRID_4),
    )
    var copiedStyle by mutableStateOf<ElementStyle?>(null)
    var draggingName by mutableStateOf<String?>(null)
    var resizingName by mutableStateOf<String?>(null)
    var guideXWindow by mutableStateOf<Float?>(null)
    var guideYWindow by mutableStateOf<Float?>(null)
    var touchedName by mutableStateOf<Any?>(null)
    var touchedCenter by mutableStateOf<Offset?>(null)
    var touchedStrength by mutableFloatStateOf(0f)
    var touchedDownMs by mutableStateOf(0L)
    var hoveredName by mutableStateOf<Any?>(null)
    var hoveredCenter by mutableStateOf<Offset?>(null)
    var settleName by mutableStateOf<Any?>(null)
    var settleCenter by mutableStateOf<Offset?>(null)
    var settleStrength by mutableFloatStateOf(0f)
    var settleSeq by mutableIntStateOf(0)
    var passiveUseName by mutableStateOf<Any?>(null)
    var passiveUseCenter by mutableStateOf<Offset?>(null)

    val effectiveActiveName: Any?
        get() = draggingName ?: resizingName ?: touchedName ?: settleName ?: hoveredName ?: passiveUseName

    val effectiveActiveCenter: Offset?
        get() = when {
            draggingName != null || resizingName != null -> touchedCenter
            touchedName != null -> touchedCenter
            settleName != null -> settleCenter
            hoveredName != null -> hoveredCenter
            passiveUseName != null -> passiveUseCenter
            else -> null
        }

    val effectiveActiveStrength: Float
        get() = when {
            draggingName != null || resizingName != null -> 1.6f
            touchedName != null -> touchedStrength.coerceAtLeast(1.08f)
            settleName != null -> settleStrength
            hoveredName != null -> 0.56f
            passiveUseName != null -> 0.80f
            else -> 0f
        }

    fun beginTouchInteraction(name: Any, center: Offset?, strength: Float = 1.08f) {
        touchedName = name
        if (center != null) touchedCenter = center
        touchedStrength = strength
        touchedDownMs = android.os.SystemClock.uptimeMillis()
        if (settleName == name) {
            settleName = null
            settleStrength = 0f
        }
    }

    fun endTouchInteraction(name: Any) {
        if (touchedName == name) {
            val heldCenter = touchedCenter
            val heldMs = android.os.SystemClock.uptimeMillis() - touchedDownMs
            touchedName = null
            touchedStrength = 0f
            if (draggingName == null && resizingName == null) touchedCenter = null
            if (heldCenter != null) {
                // Keep a short release spring echo so quick taps still ripple neighbors naturally
                // and let every element spring cleanly back to rest together.
                settleName = name
                settleCenter = heldCenter
                settleStrength = if (heldMs < 170L) 0.96f else 0.68f
                settleSeq++
            }
        }
    }

    fun clearSettle(seq: Int) {
        if (settleSeq == seq) {
            settleName = null
            settleCenter = null
            settleStrength = 0f
        }
    }

    fun beginHoverInteraction(name: Any, center: Offset?) {
        hoveredName = name
        if (center != null) hoveredCenter = center
    }

    fun endHoverInteraction(name: Any) {
        if (hoveredName == name) {
            hoveredName = null
            hoveredCenter = null
        }
    }

    fun setPassiveActiveUse(name: Any, center: Offset?) {
        passiveUseName = name
        if (center != null) passiveUseCenter = center
    }

    fun clearPassiveActiveUse(name: Any) {
        if (passiveUseName == name) {
            passiveUseName = null
            passiveUseCenter = null
        }
    }
    val groups = mutableStateMapOf<String, List<String>>()
    private val savedOrders = mutableStateMapOf<String, List<String>>()
    private val undoStack = mutableStateListOf<CraftSnapshot>()
    private val redoStack = mutableStateListOf<CraftSnapshot>()
    private var sessionBaseline by mutableStateOf<CraftSnapshot?>(null)
    val customPresets = mutableStateListOf<CraftSavedPreset>()

    init {
        loadCustomPresets()
    }

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val hasUnsavedChanges: Boolean
        get() = editing && sessionBaseline != null && sessionBaseline != currentSnapshot()

    fun beginEditing() {
        sessionBaseline = currentSnapshot()
        undoStack.clear()
        redoStack.clear()
        browsing = false
        minimized = false
        editing = true
    }

    fun commitAndExit() {
        persistCurrentToDisk()
        sessionBaseline = null
        undoStack.clear()
        redoStack.clear()
        browsing = false
        minimized = false
        editing = false
    }

    fun discardAndExit() {
        sessionBaseline?.let { restoreSnapshotInMemory(it) }
        sessionBaseline = null
        undoStack.clear()
        redoStack.clear()
        browsing = false
        minimized = false
        editing = false
    }

    private fun currentSnapshot() = CraftSnapshot(
        elements = elements.toMap(),
        orders = savedOrders.mapValues { it.value.toList() },
        dockOrder = dockOrder,
    )

    private fun pushUndo() {
        val snap = currentSnapshot()
        if (undoStack.lastOrNull() == snap) return
        if (undoStack.size >= 30) undoStack.removeAt(0)
        undoStack.add(snap)
        redoStack.clear()
    }

    private fun restoreSnapshotInMemory(snap: CraftSnapshot) {
        elements.keys.toList().forEach { name ->
            elements[name] = snap.elements[name] ?: ElementStyle()
        }
        groups.keys.forEach { group ->
            savedOrders[group] = snap.orders[group].orEmpty()
        }
        dockOrder = snap.dockOrder
    }

    private fun persistCurrentToDisk() {
        val edit = prefs.edit()
        elements.forEach { (name, style) ->
            if (style == ElementStyle()) edit.remove(key(name))
            else edit.putString(key(name), styleToJson(style).toString())
        }
        savedOrders.forEach { (group, order) ->
            if (order.isEmpty()) edit.remove("$route/order/$group")
            else edit.putString("$route/order/$group", order.joinToString("|"))
        }
        if (dockOrder.isEmpty()) edit.remove("$route/dock-order")
        else edit.putString("$route/dock-order", dockOrder)
        edit.apply()
    }

    fun undo() {
        val snap = undoStack.removeLastOrNull() ?: return
        redoStack.add(currentSnapshot())
        restoreSnapshotInMemory(snap)
        if (!editing) persistCurrentToDisk()
    }

    fun redo() {
        val snap = redoStack.removeLastOrNull() ?: return
        undoStack.add(currentSnapshot())
        restoreSnapshotInMemory(snap)
        if (!editing) persistCurrentToDisk()
    }

    fun cycleDockPosition() {
        val entries = CraftDockPosition.entries
        dockPosition = entries[(dockPosition.ordinal + 1) % entries.size]
        prefs.edit().putString("workbench_dock", dockPosition.name).apply()
    }

    fun cycleSnapGrid() {
        val entries = CraftSnapGrid.entries
        snapGrid = entries[(snapGrid.ordinal + 1) % entries.size]
        prefs.edit()
            .putString("$route/snap_step", snapGrid.name)
            .putBoolean("$route/snap_grid", snapGrid != CraftSnapGrid.OFF)
            .apply()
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
        if (!editing) prefs.edit().putString("$route/order/$group", order.joinToString("|")).apply()
    }

    fun resetOrder(group: String) {
        pushUndo()
        savedOrders[group] = emptyList()
        if (!editing) prefs.edit().remove("$route/order/$group").apply()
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
        if (!editing) prefs.edit().putString("$route/dock-order", dockOrder).apply()
    }

    private fun key(name: String) = "$route/$name"

    private fun parseStyleJson(json: JSONObject): ElementStyle {
        val baseScale = json.optDouble("scale", 1.0).toFloat().coerceIn(0.5f, 2.0f)
        val sx = json.optDouble("scaleX", baseScale.toDouble()).toFloat().coerceIn(0.5f, 2.0f)
        val sy = json.optDouble("scaleY", baseScale.toDouble()).toFloat().coerceIn(0.5f, 2.0f)
        return ElementStyle(
            x = json.optDouble("x", 0.0).toFloat(),
            y = json.optDouble("y", 0.0).toFloat(),
            scale = ((sx + sy) * 0.5f).coerceIn(0.5f, 2.0f),
            scaleX = sx,
            scaleY = sy,
            lockAspect = json.optBoolean("lockAspect", abs(sx - sy) < 0.01f),
            tint = json.optLong("tint"),
            hidden = json.optBoolean("hidden"),
            alpha = json.optDouble("alpha", 1.0).toFloat().coerceIn(0.35f, 1f),
            rotation = json.optDouble("rotation", 0.0).toFloat().coerceIn(-45f, 45f),
            cornerDp = json.optDouble("cornerDp", -1.0).toFloat().let { if (it < 0f) -1f else it.coerceIn(0f, 32f) },
            tintStrength = json.optDouble("tintStrength", 0.38).toFloat().coerceIn(0.15f, 0.75f),
            bgImagePath = json.optString("bgImagePath", ""),
            bgImageAlpha = json.optDouble("bgImageAlpha", 0.88).toFloat().coerceIn(0.20f, 1f),
        )
    }

    private fun styleToJson(value: ElementStyle): JSONObject =
        JSONObject()
            .put("x", value.x.toDouble())
            .put("y", value.y.toDouble())
            .put("scale", value.scale.toDouble())
            .put("scaleX", value.scaleX.toDouble())
            .put("scaleY", value.scaleY.toDouble())
            .put("lockAspect", value.lockAspect)
            .put("tint", value.tint)
            .put("hidden", value.hidden)
            .put("alpha", value.alpha.toDouble())
            .put("rotation", value.rotation.toDouble())
            .put("cornerDp", value.cornerDp.toDouble())
            .put("tintStrength", value.tintStrength.toDouble())
            .put("bgImagePath", value.bgImagePath)
            .put("bgImageAlpha", value.bgImageAlpha.toDouble())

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
        elements[name] = if (json == null && legacy.proCraftEnabled) {
            val s = if (styled) legacy.proCraftControlSize.scale else 1f
            ElementStyle(
                hidden = oldKey != null && oldKey in legacy.proCraftHiddenElements.split(','),
                scale = s,
                scaleX = s,
                scaleY = s,
                tint = if (styled) legacy.proCraftAccent?.argb ?: 0L else 0L,
                alpha = 1f,
            )
        } else if (json == null) ElementStyle() else {
            parseStyleJson(json)
        }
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
        if (!editing) {
            prefs.edit().putString(key(name), styleToJson(value).toString()).apply()
        }
    }

    /** Resets every element on this screen to built-in default strictly in memory without saving. */
    fun previewDefaultWithoutSaving() {
        pushUndo()
        elements.keys.toList().forEach { name ->
            elements[name] = ElementStyle()
        }
        groups.keys.forEach { group ->
            savedOrders[group] = emptyList()
        }
        dockOrder = ""
    }

    /** Permanently restores the original inbuilt app design for this screen (or all screens). */
    fun restoreInbuiltDesign(allScreens: Boolean) {
        val edit = prefs.edit()
        if (allScreens) {
            prefs.all.keys.forEach { k ->
                if (!k.endsWith("/custom_presets") && k != "workbench_dock") {
                    edit.remove(k)
                }
            }
        } else {
            prefs.all.keys.forEach { k ->
                if (k.startsWith("$route/") && k != "$route/custom_presets") {
                    edit.remove(k)
                }
            }
        }
        edit.apply()
        elements.keys.toList().forEach { name ->
            elements[name] = ElementStyle()
        }
        groups.keys.forEach { group ->
            savedOrders[group] = emptyList()
        }
        dockOrder = ""
        sessionBaseline = currentSnapshot()
        undoStack.clear()
        redoStack.clear()
    }

    fun applyPreset(preset: CraftPreset, targetName: String? = null) {
        pushUndo()
        val targets = if (targetName != null && targetName in elements) listOf(targetName) else elements.keys.toList()
        targets.forEach { name ->
            val cur = elements[name] ?: ElementStyle()
            val s = preset.scale.coerceIn(0.5f, 2.0f)
            val next = cur.copy(
                scale = s,
                scaleX = s,
                scaleY = s,
                lockAspect = true,
                alpha = preset.alpha.coerceIn(0.35f, 1f),
                cornerDp = preset.cornerDp,
            )
            elements[name] = next
        }
        if (!editing) persistCurrentToDisk()
    }

    fun applyCustomPreset(preset: CraftSavedPreset) {
        pushUndo()
        restoreSnapshotInMemory(preset.snapshot)
        if (!editing) persistCurrentToDisk()
    }

    fun saveCurrentAsCustomPreset(rawName: String) {
        val clean = rawName.trim().take(28)
        if (clean.isEmpty()) return
        val entry = CraftSavedPreset(name = clean, snapshot = currentSnapshot())
        customPresets.removeAll { it.name.equals(clean, ignoreCase = true) }
        customPresets.add(0, entry)
        persistCustomPresets()
    }

    fun deleteCustomPreset(name: String) {
        customPresets.removeAll { it.name == name }
        persistCustomPresets()
    }

    private fun loadCustomPresets() {
        customPresets.clear()
        val raw = prefs.getString("$route/custom_presets", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val elemsObj = obj.optJSONObject("elements")
                val elemsMap = HashMap<String, ElementStyle>()
                if (elemsObj != null) {
                    val keys = elemsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        elemsObj.optJSONObject(k)?.let { elemsMap[k] = parseStyleJson(it) }
                    }
                }
                val ordersObj = obj.optJSONObject("orders")
                val ordersMap = HashMap<String, List<String>>()
                if (ordersObj != null) {
                    val keys = ordersObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        ordersMap[k] = ordersObj.optString(k).split('|').filter(String::isNotEmpty)
                    }
                }
                val dock = obj.optString("dockOrder", "")
                customPresets.add(CraftSavedPreset(name, CraftSnapshot(elemsMap, ordersMap, dock)))
            }
        }
    }

    private fun persistCustomPresets() {
        val arr = JSONArray()
        customPresets.forEach { preset ->
            val elemsObj = JSONObject()
            preset.snapshot.elements.forEach { (k, st) ->
                if (st != ElementStyle()) elemsObj.put(k, styleToJson(st))
            }
            val ordersObj = JSONObject()
            preset.snapshot.orders.forEach { (k, list) ->
                if (list.isNotEmpty()) ordersObj.put(k, list.joinToString("|"))
            }
            arr.put(
                JSONObject()
                    .put("name", preset.name)
                    .put("elements", elemsObj)
                    .put("orders", ordersObj)
                    .put("dockOrder", preset.snapshot.dockOrder),
            )
        }
        prefs.edit().putString("$route/custom_presets", arr.toString()).apply()
    }
}

private val LocalCraft = staticCompositionLocalOf<CraftScreen?> { null }

@Composable
internal fun hasCraftBackgroundImage(name: String): Boolean {
    val screen = LocalCraft.current ?: return false
    return screen.elements[name]?.bgImagePath?.isNotBlank() == true
}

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

private class CraftBoundsHolder {
    var coords: androidx.compose.ui.layout.LayoutCoordinates? = null
    var restCenter: Offset? = null
    var lastBounds: Rect? = null
    var appliedDx: Float = 0f
    var appliedDy: Float = 0f

    fun resolveRect(): Rect? {
        val c = coords
        if (c != null && c.isAttached) {
            val rect = c.boundsInWindow()
            lastBounds = rect
            restCenter = Offset(rect.center.x - appliedDx, rect.center.y - appliedDy)
        }
        return lastBounds
    }

    fun resolveCenter(): Offset? {
        if (restCenter == null) resolveRect()
        return restCenter ?: lastBounds?.center
    }
}

private data class CraftWaveMotion(
    val dx: Float,
    val dy: Float,
    val scale: Float,
    val rotationZ: Float,
    val alpha: Float,
    val isSelfActive: Boolean,
)

@Composable
private fun rememberCraftWaveMotion(
    screen: CraftScreen,
    key: Any,
    holder: CraftBoundsHolder,
    editMode: Boolean,
    isContainer: Boolean,
    isActiveUse: Boolean,
): CraftWaveMotion {
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val studioPrism = LocalStudioPrismUi.current
    if (!editMode && studioPrism) {
        return CraftWaveMotion(
            dx = 0f,
            dy = 0f,
            scale = 1f,
            rotationZ = 0f,
            alpha = 1f,
            isSelfActive = false,
        )
    }

    LaunchedEffect(screen, key, isContainer, isActiveUse) {
        if (!isContainer && isActiveUse) {
            screen.setPassiveActiveUse(key, holder.resolveCenter())
        } else {
            screen.clearPassiveActiveUse(key)
        }
    }

    val activeName = screen.effectiveActiveName
    val activeCenter = screen.effectiveActiveCenter
    val activeStrength = screen.effectiveActiveStrength
    val myCenter = if (!reduceMotion && !isContainer && activeName != null && activeName != key) {
        holder.resolveCenter()
    } else {
        holder.restCenter ?: holder.lastBounds?.center
    }

    var targetDx = 0f
    var targetDy = 0f
    var targetReactScale = 1f
    var targetReactRot = 0f
    var targetReactAlpha = 1f
    var isSelfActive = false

    if (!reduceMotion && !isContainer && activeName != null) {
        if (activeName == key) {
            isSelfActive = true
            if (!editMode) {
                val directPress = screen.touchedName == key
                val isSettle = screen.settleName == key
                when {
                    directPress -> {
                        targetReactScale = 0.968f
                        targetDy = with(density) { 1.2.dp.toPx() }
                    }
                    isSettle -> {
                        targetReactScale = 1.045f
                        targetDy = with(density) { -2.2.dp.toPx() }
                    }
                    else -> {
                        targetReactScale = 1.028f
                        targetDy = with(density) { -1.2.dp.toPx() }
                    }
                }
            }
        } else if (activeCenter != null && myCenter != null) {
            val dx = myCenter.x - activeCenter.x
            val dy = myCenter.y - activeCenter.y
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            val maxRangePx = with(density) { (if (editMode) 420.dp else 340.dp).toPx() }
            if (dist > 1f && dist < maxRangePx) {
                val falloff = (1f - dist / maxRangePx).coerceIn(0f, 1f).pow(1.42f)
                val ux = dx / dist
                val uy = dy / dist
                val pushPx = with(density) { (if (editMode) 17.dp else 10.dp).toPx() } * falloff * activeStrength
                targetDx = ux * pushPx
                targetDy = uy * pushPx
                targetReactRot = ((ux * 2.2f - uy * 0.55f) * falloff * activeStrength.coerceAtMost(1.35f))
                    .let { if (editMode) it * 1.4f else it }
                    .coerceIn(-4.2f, 4.2f)
                targetReactScale = (1f - (if (editMode) 0.068f else 0.048f) * falloff * activeStrength.coerceAtMost(1.35f)).coerceAtLeast(0.86f)
                targetReactAlpha = (1f - (if (editMode) 0.16f else 0.11f) * falloff).coerceAtLeast(0.76f)
            }
        }
    }

    val reactSpring = remember { spring<Float>(dampingRatio = 0.56f, stiffness = 410f) }
    val scaleSpring = remember { spring<Float>(dampingRatio = 0.52f, stiffness = 450f) }
    val reactSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float> =
        if (reduceMotion) androidx.compose.animation.core.snap() else reactSpring
    val scaleSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float> =
        if (reduceMotion) androidx.compose.animation.core.snap() else scaleSpring
    val animDx = animateFloatAsState(targetDx, reactSpec, label = "craftReactDx")
    val animDy = animateFloatAsState(targetDy, reactSpec, label = "craftReactDy")
    val animReactScale = animateFloatAsState(targetReactScale, scaleSpec, label = "craftReactScale")
    val animReactRot = animateFloatAsState(targetReactRot, reactSpec, label = "craftReactRot")
    val animReactAlpha = animateFloatAsState(targetReactAlpha, reactSpec, label = "craftReactAlpha")

    holder.appliedDx = animDx.value
    holder.appliedDy = animDy.value

    return CraftWaveMotion(
        dx = animDx.value,
        dy = animDy.value,
        scale = animReactScale.value,
        rotationZ = animReactRot.value,
        alpha = animReactAlpha.value,
        isSelfActive = isSelfActive,
    )
}

private fun Modifier.craftPointerWaveEmitter(
    screen: CraftScreen,
    key: Any,
    holder: CraftBoundsHolder,
): Modifier = this.pointerInput(screen, key) {
    awaitEachGesture {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            when (event.type) {
                androidx.compose.ui.input.pointer.PointerEventType.Enter,
                androidx.compose.ui.input.pointer.PointerEventType.Move -> {
                    if (event.changes.none { it.pressed }) {
                        screen.beginHoverInteraction(key, holder.resolveCenter())
                    }
                }
                androidx.compose.ui.input.pointer.PointerEventType.Exit -> {
                    screen.endHoverInteraction(key)
                }
                androidx.compose.ui.input.pointer.PointerEventType.Press -> {
                    screen.beginTouchInteraction(key, holder.resolveCenter(), 1.08f)
                }
                androidx.compose.ui.input.pointer.PointerEventType.Release -> {
                    screen.endTouchInteraction(key)
                }
            }
            if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Exit &&
                event.changes.none { it.pressed }
            ) {
                break
            }
        }
    }
}

/**
 * Lightweight natural neighbor-wave reaction modifier for sub-controls, pills, chips, and swatches
 * that shouldn't be registered as top-level Workbench items.
 */
internal fun Modifier.craftTouchWave(
    key: Any,
    isActiveUse: Boolean = false,
): Modifier = composed {
    val screen = LocalCraft.current ?: return@composed this
    val editMode = screen.workbenchEnabled && screen.editing
    if (!editMode && LocalStudioPrismUi.current) return@composed this
    val holder = remember { CraftBoundsHolder() }
    DisposableEffect(screen, key) {
        onDispose {
            screen.endTouchInteraction(key)
            screen.endHoverInteraction(key)
            screen.clearPassiveActiveUse(key)
        }
    }
    val wave = rememberCraftWaveMotion(
        screen = screen,
        key = key,
        holder = holder,
        editMode = editMode,
        isContainer = false,
        isActiveUse = isActiveUse,
    )
    val track = Modifier.onGloballyPositioned { coords ->
        holder.coords = coords
        if (!coords.isAttached) return@onGloballyPositioned
        if (editMode || screen.effectiveActiveName != null) {
            holder.resolveRect()
        } else {
            holder.restCenter = null
            holder.lastBounds = null
        }
    }
    val motion = Modifier.graphicsLayer {
        translationX = wave.dx
        translationY = wave.dy
        scaleX = wave.scale
        scaleY = wave.scale
        rotationZ = wave.rotationZ
        alpha = wave.alpha
    }
    val observer = if (!editMode) Modifier.craftPointerWaveEmitter(screen, key, holder) else Modifier
    val elevationLayer = if (wave.isSelfActive) Modifier.zIndex(2.5f) else Modifier
    this.then(elevationLayer).then(motion).then(track).then(observer)
}

internal fun Modifier.craftElement(
    name: String,
    isContainer: Boolean = false,
    isActiveUse: Boolean = false,
): Modifier = composed {
    val screen = LocalCraft.current ?: return@composed this
    val instance = remember { Any() }
    val holder = remember { CraftBoundsHolder() }
    DisposableEffect(screen, name, isContainer) {
        if (isContainer) screen.containers.add(name) else screen.containers.remove(name)
        screen.register(name)
        onDispose {
            screen.visibleBounds.remove(instance)
            screen.endTouchInteraction(name)
            screen.endHoverInteraction(name)
            screen.clearPassiveActiveUse(name)
            screen.unregister(name)
        }
    }
    val style = screen.elements[name] ?: ElementStyle()
    val editMode = screen.workbenchEnabled && screen.editing
    LaunchedEffect(screen, instance, style.hidden, editMode) {
        if (style.hidden || !editMode) {
            screen.visibleBounds.remove(instance)
        }
    }
    if (style.hidden) return@composed this.layout { _, constraints ->
        layout(constraints.minWidth, constraints.minHeight) {}
    }
    val bounds = LocalConfiguration.current
    val wave = rememberCraftWaveMotion(
        screen = screen,
        key = name,
        holder = holder,
        editMode = editMode,
        isContainer = isContainer,
        isActiveUse = isActiveUse,
    )

    val position = Modifier.graphicsLayer {
        translationX = style.x.coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f).dp.toPx() + wave.dx
        translationY = style.y.coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f).dp.toPx() + wave.dy
        if (style.tint != 0L) compositingStrategy = CompositingStrategy.Offscreen
        scaleX = (style.scaleX.coerceIn(0.5f, 2.0f) * wave.scale).coerceIn(0.45f, 2.15f)
        scaleY = (style.scaleY.coerceIn(0.5f, 2.0f) * wave.scale).coerceIn(0.45f, 2.15f)
        rotationZ = (style.rotation.coerceIn(-45f, 45f) + wave.rotationZ).coerceIn(-49f, 49f)
        alpha = (style.alpha.coerceIn(0.35f, 1f) * wave.alpha).coerceIn(0.25f, 1f)
    }
    val bgImageBitmap by produceState<ImageBitmap?>(
        initialValue = CraftBgImageCache.get(style.bgImagePath),
        key1 = style.bgImagePath,
    ) {
        value = if (style.bgImagePath.isBlank()) {
            null
        } else {
            CraftBgImageCache.get(style.bgImagePath) ?: withContext(Dispatchers.IO) {
                CraftBgImageCache.load(style.bgImagePath)
            }
        }
    }
    val hasBgImage = bgImageBitmap != null
    val defaultClipDp = when {
        name == "Navigation dock" -> 30f
        isContainer -> 22f
        else -> 14f
    }
    val clipMod = when {
        style.cornerDp >= 0f -> Modifier.clip(RoundedCornerShape(style.cornerDp.coerceIn(0f, 32f).dp))
        hasBgImage -> Modifier.clip(RoundedCornerShape(defaultClipDp.dp))
        else -> Modifier
    }
    val outlineShape = if (style.cornerDp >= 0f) {
        RoundedCornerShape(style.cornerDp.coerceIn(0f, 32f).dp)
    } else {
        RoundedCornerShape(if (hasBgImage) defaultClipDp.dp else 10.dp)
    }
    val showOutline = editMode && (!isContainer || screen.selected == name)
    val outline = if (showOutline) Modifier.border(
        width = if (screen.selected == name) 2.dp else 1.dp,
        color = if (screen.selected == name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
        shape = outlineShape,
    ) else Modifier
    val track = Modifier.onGloballyPositioned { coords ->
        holder.coords = coords
        if (!coords.isAttached) return@onGloballyPositioned
        if (editMode || screen.effectiveActiveName != null) {
            val rect = holder.resolveRect()
            if (editMode && rect != null) {
                screen.visibleBounds[instance] = name to rect
            }
        } else {
            holder.restCenter = null
            holder.lastBounds = null
        }
    }
    val touchObserver = if (!isContainer && !editMode) {
        Modifier.craftPointerWaveEmitter(screen, name, holder)
    } else Modifier
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val photoWash = if (bgImageBitmap != null && LocalTintPhotos.current) androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0x55FFDC51), Color(0x24FF95B8), Color(0x804497FF))) else null
    val bgImageMod = if (bgImageBitmap == null) Modifier else Modifier.drawWithContent {
        val img = bgImageBitmap
        if (img != null && size.width > 1f && size.height > 1f) {
            val srcW = img.width.toFloat()
            val srcH = img.height.toFloat()
            val dstW = size.width
            val dstH = size.height
            val scaleFactor = max(dstW / srcW, dstH / srcH)
            val cropW = (dstW / scaleFactor).roundToInt().coerceIn(1, img.width)
            val cropH = (dstH / scaleFactor).roundToInt().coerceIn(1, img.height)
            val cropX = ((img.width - cropW) / 2).coerceIn(0, (img.width - cropW).coerceAtLeast(0))
            val cropY = ((img.height - cropH) / 2).coerceIn(0, (img.height - cropH).coerceAtLeast(0))
            drawImage(
                image = img,
                srcOffset = IntOffset(cropX, cropY),
                srcSize = IntSize(cropW, cropH),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
                alpha = style.bgImageAlpha.coerceIn(0.20f, 1f),
            )
            if (photoWash != null) drawRect(photoWash)
            // Subtle legibility veil so icons & labels remain effortless to read on bright or dark photos
            drawRect(
                color = if (darkSurface) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.14f),
            )
        }
        drawContent()
    }
    val tint = if (style.tint == 0L) Modifier else Modifier.drawWithContent {
        drawContent()
        drawRect(Color(style.tint).copy(alpha = style.tintStrength.coerceIn(0.15f, 0.75f)), blendMode = BlendMode.SrcAtop)
    }
    val elevationLayer = if (wave.isSelfActive) Modifier.zIndex(2.5f) else Modifier
    this.then(elevationLayer).then(position).then(track).then(touchObserver).then(clipMod).then(bgImageMod).then(outline).then(tint)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WorkbenchButton() {
    val screen = LocalCraft.current ?: return
    if (!screen.workbenchEnabled) return
    val context = LocalContext.current
    val haptics = rememberProHaptics()
    val wbInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val workbenchOrange = Color(0xFFFF7A18)
    val tint = if (screen.editing) Color(0xFFFF5E00) else workbenchOrange
    Box(
        modifier = Modifier
            .size(44.dp)
            .tactilePressScale(wbInteraction, pressedScale = 0.88f)
            .clip(CircleShape)
            .background(if (screen.editing) workbenchOrange.copy(alpha = 0.24f) else workbenchOrange.copy(alpha = 0.11f))
            .combinedClickable(
                interactionSource = wbInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClickLabel = if (screen.editing) "Exit Workbench" else "Long press for Workbench",
                onClick = {
                    if (screen.editing) {
                        if (screen.hasUnsavedChanges) {
                            haptics.release()
                            screen.discardAndExit()
                            Toast.makeText(context, "Unsaved Workbench changes discarded", Toast.LENGTH_SHORT).show()
                        } else {
                            haptics.confirm()
                            screen.commitAndExit()
                        }
                    } else {
                        haptics.tick()
                        Toast.makeText(context, "Long press icon to open Workbench", Toast.LENGTH_SHORT).show()
                    }
                },
                onLongClick = {
                    haptics.heavy()
                    if (screen.editing) {
                        screen.commitAndExit()
                    } else {
                        screen.beginEditing()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp).semantics { contentDescription = "Workbench (long press to open)" }) {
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
internal fun ProCraftWorkspace(route: String, enabled: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("procraft_elements", 0) }
    val screen = remember(route, prefs) {
        CraftScreen(prefs, route, com.pronotes.app.data.SettingsStore.get(context).settings.value)
    }
    androidx.compose.runtime.LaunchedEffect(screen, enabled) {
        screen.workbenchEnabled = enabled
        if (!enabled && screen.editing) {
            screen.discardAndExit()
        }
    }
    val seq = screen.settleSeq
    androidx.compose.runtime.LaunchedEffect(screen, seq) {
        if (seq > 0 && screen.settleName != null) {
            kotlinx.coroutines.delay(130L)
            screen.clearSettle(seq)
        }
    }
    var panelOffsetX by remember(route, screen.dockPosition) { mutableFloatStateOf(0f) }
    var panelOffsetY by remember(route, screen.dockPosition) { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val maxDragX = with(density) { (config.screenWidthDp * 0.35f).dp.toPx() }
    val maxDragY = with(density) { (config.screenHeightDp * 0.40f).dp.toPx() }

    BackHandler(enabled = screen.workbenchEnabled && screen.editing) {
        if (screen.hasUnsavedChanges) {
            screen.discardAndExit()
            Toast.makeText(context, "Changes discarded", Toast.LENGTH_SHORT).show()
        } else {
            screen.commitAndExit()
        }
    }
    CompositionLocalProvider(LocalCraft provides screen) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (screen.workbenchEnabled && screen.elements.any { (name, style) -> name.endsWith("header") && style.hidden }) {
                Box(Modifier.align(Alignment.TopEnd).statusBarsPadding()) { WorkbenchButton() }
            }
            if (screen.workbenchEnabled && screen.editing) {
                if (!screen.browsing) WorkbenchCanvas(screen, Modifier.matchParentSize())

                val alignment = when (screen.dockPosition) {
                    CraftDockPosition.TOP -> Alignment.TopCenter
                    CraftDockPosition.CENTER -> Alignment.Center
                    CraftDockPosition.BOTTOM -> Alignment.BottomCenter
                }
                val edgePad = when (screen.dockPosition) {
                    CraftDockPosition.TOP -> Modifier.statusBarsPadding().padding(top = 8.dp, start = 10.dp, end = 10.dp)
                    CraftDockPosition.CENTER -> Modifier.padding(horizontal = 10.dp)
                    CraftDockPosition.BOTTOM -> Modifier.navigationBarsPadding().padding(bottom = 8.dp, start = 10.dp, end = 10.dp)
                }

                val studioPrism = LocalStudioPrismUi.current
                val darkDock = MaterialTheme.colorScheme.background.luminance() < 0.4f
                val dockSurfaceColor = if (studioPrism) {
                    if (darkDock) StudioPrism.DarkSurface.copy(alpha = 0.97f) else StudioPrism.LightSurface.copy(alpha = 0.98f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f)
                }
                val dockBorderBrush = if (studioPrism) {
                    StudioPrism.aiEnergyAuraBrush(darkDock, alpha = if (darkDock) 0.76f else 0.58f)
                } else {
                    androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
                val dockHaptics = rememberProHaptics()

                if (screen.minimized) {
                    Surface(
                        modifier = Modifier
                            .align(alignment)
                            .then(edgePad)
                            .offset { IntOffset(panelOffsetX.roundToInt(), panelOffsetY.roundToInt()) }
                            .pointerInput(screen.dockPosition) {
                                detectDragGestures(
                                    onDragStart = { dockHaptics.tick() },
                                    onDragEnd = { dockHaptics.release() },
                                ) { change, dragAmount ->
                                    change.consume()
                                    panelOffsetX = (panelOffsetX + dragAmount.x).coerceIn(-maxDragX, maxDragX)
                                    panelOffsetY = (panelOffsetY + dragAmount.y).coerceIn(-maxDragY, maxDragY)
                                }
                            },
                        shape = CircleShape,
                        color = dockSurfaceColor,
                        border = androidx.compose.foundation.BorderStroke(if (studioPrism) 1.35.dp else 1.dp, dockBorderBrush),
                        tonalElevation = 8.dp,
                        shadowElevation = 12.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.DragHandle,
                                contentDescription = "Move Workbench",
                                modifier = Modifier.size(16.dp),
                                tint = StudioPrism.periwinkle(darkDock),
                            )
                            Text(
                                screen.selected.ifBlank { "ProCraft Studio" },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = if (studioPrism) androidx.compose.ui.text.font.FontFamily.Serif else MaterialTheme.typography.labelLarge.fontFamily,
                                ),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (screen.hasUnsavedChanges) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(StudioPrism.tangerine(darkDock)),
                                )
                            }
                            IconButton(
                                onClick = { dockHaptics.tap(); screen.minimized = false },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.UnfoldMore, "Expand Workbench", Modifier.size(18.dp))
                            }
                            if (screen.hasUnsavedChanges) {
                                TextButton(
                                    onClick = {
                                        dockHaptics.release()
                                        screen.discardAndExit()
                                        Toast.makeText(context, "Changes discarded", Toast.LENGTH_SHORT).show()
                                    },
                                ) { Text("Discard") }
                            }
                            TextButton(
                                onClick = {
                                    dockHaptics.confirm()
                                    val changed = screen.hasUnsavedChanges
                                    screen.commitAndExit()
                                    if (changed) Toast.makeText(context, "Layout saved", Toast.LENGTH_SHORT).show()
                                },
                            ) { Text(if (screen.hasUnsavedChanges) "Save" else "Done", fontWeight = FontWeight.Bold) }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .align(alignment)
                            .then(edgePad)
                            .offset { IntOffset(panelOffsetX.roundToInt(), panelOffsetY.roundToInt()) }
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = dockSurfaceColor,
                        border = androidx.compose.foundation.BorderStroke(if (studioPrism) 1.4.dp else 1.dp, dockBorderBrush),
                        tonalElevation = 10.dp,
                        shadowElevation = 16.dp,
                    ) {
                        WorkbenchControls(
                            screen = screen,
                            onPanelDrag = { dx, dy ->
                                panelOffsetX = (panelOffsetX + dx).coerceIn(-maxDragX, maxDragX)
                                panelOffsetY = (panelOffsetY + dy).coerceIn(-maxDragY, maxDragY)
                            },
                            onResetPanelDrag = {
                                panelOffsetX = 0f
                                panelOffsetY = 0f
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkbenchCanvas(screen: CraftScreen, modifier: Modifier) {
    val density = LocalDensity.current
    val bounds = LocalConfiguration.current
    val darkUi = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val studioPrism = LocalStudioPrismUi.current
    val haptics = rememberProHaptics()
    val guideColor = if (studioPrism) StudioPrism.periwinkle(darkUi) else MaterialTheme.colorScheme.primary
    val gridDotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    var origin by remember { mutableStateOf(Offset.Zero) }
    var canvasPxSize by remember { mutableStateOf(IntSize.Zero) }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

    fun handlePositionsFor(rect: Rect): List<Pair<ResizeHandle, Offset>> = listOf(
        ResizeHandle.TOP_LEFT to Offset(rect.left, rect.top),
        ResizeHandle.TOP_RIGHT to Offset(rect.right, rect.top),
        ResizeHandle.BOTTOM_LEFT to Offset(rect.left, rect.bottom),
        ResizeHandle.BOTTOM_RIGHT to Offset(rect.right, rect.bottom),
        ResizeHandle.LEFT to Offset(rect.left, rect.center.y),
        ResizeHandle.RIGHT to Offset(rect.right, rect.center.y),
        ResizeHandle.TOP to Offset(rect.center.x, rect.top),
        ResizeHandle.BOTTOM to Offset(rect.center.x, rect.bottom),
    )

    Box(
        modifier
            .onGloballyPositioned {
                origin = it.positionInWindow()
                canvasPxSize = it.size
            }
            .pointerInput(screen, density, bounds.screenWidthDp, bounds.screenHeightDp) {
                    val cornerHitRadiusPx = with(density) { 32.dp.toPx() }
                    val edgeHitRadiusPx = with(density) { 22.dp.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val anchor = origin + down.position

                        // 1) Prioritize the iconic iOS bottom-right curved corner resize handle, with secondary edge/corner zones
                        val selName = screen.selected
                        val selStyle = screen.elements[selName]
                        val selRect = if (selName.isNotBlank() && selStyle?.hidden == false) {
                            screen.visibleBounds.values.firstOrNull { it.first == selName }?.second
                        } else null
                        val hitHandle = if (selRect != null) {
                            val brDist = (Offset(selRect.right, selRect.bottom) - anchor).getDistance()
                            if (brDist <= cornerHitRadiusPx) {
                                ResizeHandle.BOTTOM_RIGHT
                            } else {
                                handlePositionsFor(selRect)
                                    .map { (h, pt) -> Triple(h, pt, (pt - anchor).getDistance()) }
                                    .filter { it.third <= edgeHitRadiusPx }
                                    .minByOrNull { it.third }
                                    ?.first
                            }
                        } else null

                    if (hitHandle != null && selRect != null && selStyle != null) {
                        down.consume()
                        haptics.tick()
                        val baseWidthPx = (selRect.width / selStyle.scaleX.coerceAtLeast(0.5f)).coerceAtLeast(with(density) { 36.dp.toPx() })
                        val baseHeightPx = (selRect.height / selStyle.scaleY.coerceAtLeast(0.5f)).coerceAtLeast(with(density) { 36.dp.toPx() })
                        var resized = false
                        var undoRecorded = false
                        var wasSnappedScale = false
                        try {
                            do {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                val delta = change.position - down.position
                                change.consume()
                                if (delta.getDistance() >= viewConfiguration.touchSlop * 0.5f || resized) {
                                    if (!undoRecorded) {
                                        screen.recordUndoPoint()
                                        undoRecorded = true
                                    }
                                    resized = true
                                    screen.resizingName = selName
                                    screen.touchedCenter = selRect.center
                                    val signX = when (hitHandle) {
                                        ResizeHandle.LEFT, ResizeHandle.TOP_LEFT, ResizeHandle.BOTTOM_LEFT -> -1f
                                        ResizeHandle.RIGHT, ResizeHandle.TOP_RIGHT, ResizeHandle.BOTTOM_RIGHT -> 1f
                                        else -> 0f
                                    }
                                    val signY = when (hitHandle) {
                                        ResizeHandle.TOP, ResizeHandle.TOP_LEFT, ResizeHandle.TOP_RIGHT -> -1f
                                        ResizeHandle.BOTTOM, ResizeHandle.BOTTOM_LEFT, ResizeHandle.BOTTOM_RIGHT -> 1f
                                        else -> 0f
                                    }
                                    val rawSx = (selStyle.scaleX + (delta.x * signX * 2f) / baseWidthPx).coerceIn(0.5f, 2.0f)
                                    val rawSy = (selStyle.scaleY + (delta.y * signY * 2f) / baseHeightPx).coerceIn(0.5f, 2.0f)
                                    val isCorner = signX != 0f && signY != 0f
                                    val (nx, ny) = when {
                                        isCorner && selStyle.lockAspect -> {
                                            val dxFrac = (delta.x * signX * 2f) / baseWidthPx
                                            val dyFrac = (delta.y * signY * 2f) / baseHeightPx
                                            val avgDelta = (dxFrac + dyFrac) * 0.5f
                                            val baseRatio = (selStyle.scaleY / selStyle.scaleX.coerceAtLeast(0.5f)).coerceIn(0.5f, 2.0f)
                                            val sx = (selStyle.scaleX + avgDelta).coerceIn(0.5f, 2.0f)
                                            val sy = (sx * baseRatio).coerceIn(0.5f, 2.0f)
                                            sx to sy
                                        }
                                        signX != 0f && signY == 0f -> rawSx to selStyle.scaleY
                                        signY != 0f && signX == 0f -> selStyle.scaleX to rawSy
                                        else -> rawSx to rawSy
                                    }
                                    val snappedX = if (abs(nx - 1f) < 0.03f) 1f else nx
                                    val snappedY = if (abs(ny - 1f) < 0.03f) 1f else ny
                                    val isSnappedNow = snappedX == 1f && snappedY == 1f
                                    if (isSnappedNow && !wasSnappedScale) haptics.snap()
                                    wasSnappedScale = isSnappedNow
                                    screen.elements[selName] = selStyle.copy(
                                        scale = ((snappedX + snappedY) * 0.5f).coerceIn(0.5f, 2.0f),
                                        scaleX = snappedX,
                                        scaleY = snappedY,
                                        lockAspect = if (isCorner) selStyle.lockAspect else false,
                                    )
                                }
                            } while (change.pressed)
                            if (resized) {
                                haptics.release()
                                screen.elements[selName]?.let { screen.save(selName, it, recordUndo = false) }
                            }
                        } finally {
                            screen.resizingName = null
                            screen.touchedCenter = null
                        }
                        return@awaitEachGesture
                    }

                    // 2) Hit-test elements to select & drag-to-move — prioritize individual controls over outer bar containers
                    val matchingHits = screen.visibleBounds.values.asSequence()
                        .filter { (name, rect) -> screen.elements[name]?.hidden == false && rect.contains(anchor) }
                        .toList()
                    val hit = matchingHits
                        .filter { (name, _) -> name !in screen.containers }
                        .minByOrNull { (_, rect) -> rect.width * rect.height }
                        ?: matchingHits.minByOrNull { (_, rect) -> rect.width * rect.height }
                        ?: return@awaitEachGesture
                    val name = hit.first
                    val initialRect = hit.second
                    screen.selected = name
                    haptics.tap()
                    down.consume()
                    val initial = screen.elements[name] ?: return@awaitEachGesture
                    val origCenterX = initialRect.center.x - with(density) { initial.x.dp.toPx() }
                    val origCenterY = initialRect.center.y - with(density) { initial.y.dp.toPx() }
                    val screenCenterXWin = origin.x + (canvasPxSize.width * 0.5f)
                    val screenCenterYWin = origin.y + (canvasPxSize.height * 0.5f)
                    val centerOffsetXDp = with(density) { (screenCenterXWin - origCenterX).toDp().value }
                    val centerOffsetYDp = with(density) { (screenCenterYWin - origCenterY).toDp().value }
                    var moved = false
                    var undoRecorded = false
                    var lastSnapX = false
                    var lastSnapY = false
                    var lastGridX = Int.MIN_VALUE
                    var lastGridY = Int.MIN_VALUE
                    try {
                        do {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.position - down.position
                            change.consume()
                            if (delta.getDistance() >= viewConfiguration.touchSlop || moved) {
                                if (!undoRecorded) {
                                    screen.recordUndoPoint()
                                    undoRecorded = true
                                    haptics.tick()
                                }
                                moved = true
                                screen.draggingName = name
                                var nx = (initial.x + with(density) { delta.x.toDp().value })
                                    .coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f)
                                var ny = (initial.y + with(density) { delta.y.toDp().value })
                                    .coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f)
                                val step = screen.snapGrid.stepDp
                                if (step > 0) {
                                    val gxStep = (nx / step.toFloat()).roundToInt()
                                    val gyStep = (ny / step.toFloat()).roundToInt()
                                    nx = gxStep * step.toFloat()
                                    ny = gyStep * step.toFloat()
                                    if ((gxStep != lastGridX || gyStep != lastGridY) && lastGridX != Int.MIN_VALUE) {
                                        haptics.tick()
                                    }
                                    lastGridX = gxStep
                                    lastGridY = gyStep
                                }
                                // Magnetic snap back to original axis OR true screen center when close
                                var gx: Float? = null
                                var gy: Float? = null
                                if (abs(nx) <= 5.5f) {
                                    nx = 0f
                                    gx = origCenterX
                                } else if (canvasPxSize.width > 0 && abs(nx - centerOffsetXDp) <= 6.5f) {
                                    nx = centerOffsetXDp.coerceIn(-bounds.screenWidthDp * 0.8f, bounds.screenWidthDp * 0.8f)
                                    gx = screenCenterXWin
                                }
                                if (abs(ny) <= 5.5f) {
                                    ny = 0f
                                    gy = origCenterY
                                } else if (canvasPxSize.height > 0 && abs(ny - centerOffsetYDp) <= 6.5f) {
                                    ny = centerOffsetYDp.coerceIn(-bounds.screenHeightDp * 0.8f, bounds.screenHeightDp * 0.8f)
                                    gy = screenCenterYWin
                                }
                                val nowSnapX = gx != null
                                val nowSnapY = gy != null
                                if ((nowSnapX && !lastSnapX) || (nowSnapY && !lastSnapY)) {
                                    haptics.snap()
                                }
                                lastSnapX = nowSnapX
                                lastSnapY = nowSnapY
                                screen.guideXWindow = gx
                                screen.guideYWindow = gy
                                screen.touchedCenter = Offset(
                                    origCenterX + with(density) { nx.dp.toPx() },
                                    origCenterY + with(density) { ny.dp.toPx() },
                                )
                                val live = screen.elements[name]
                                if (live?.x != nx || live.y != ny) {
                                    screen.elements[name] = initial.copy(x = nx, y = ny)
                                }
                            }
                        } while (change.pressed)
                        if (moved) {
                            haptics.release()
                            screen.elements[name]?.let { screen.save(name, it, recordUndo = false) }
                        }
                    } finally {
                        screen.draggingName = null
                        screen.touchedCenter = null
                        screen.guideXWindow = null
                        screen.guideYWindow = null
                    }
                }
            },
    ) {
        val activeDrag = screen.draggingName
        val activeResize = screen.resizingName
        val gx = screen.guideXWindow
        val gy = screen.guideYWindow
        val selectedName = screen.selected
        val selectedStyle = screen.elements[selectedName]
        val selectedRect = if (selectedName.isNotBlank() && selectedStyle?.hidden == false) {
            screen.visibleBounds.values.firstOrNull { it.first == selectedName }?.second
        } else null

        // Draw snap dot grid, alignment guides, and tactile corner/edge resize handles on the selected control
        if (selectedRect != null || (activeDrag != null && (screen.snapGrid != CraftSnapGrid.OFF || gx != null || gy != null))) {
            Canvas(Modifier.matchParentSize()) {
                if (activeDrag != null && screen.snapGrid != CraftSnapGrid.OFF) {
                    val spacingPx = (screen.snapGrid.stepDp * 4).dp.toPx().coerceAtLeast(24f)
                    val dotR = 1.2.dp.toPx()
                    var x = spacingPx
                    while (x < size.width) {
                        var y = spacingPx
                        while (y < size.height) {
                            drawCircle(gridDotColor, radius = dotR, center = Offset(x, y))
                            y += spacingPx
                        }
                        x += spacingPx
                    }
                }
                if (gx != null) {
                    val lx = gx - origin.x
                    drawLine(
                        color = guideColor.copy(alpha = 0.78f),
                        start = Offset(lx, 0f),
                        end = Offset(lx, size.height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }
                if (gy != null) {
                    val ly = gy - origin.y
                    drawLine(
                        color = guideColor.copy(alpha = 0.78f),
                        start = Offset(0f, ly),
                        end = Offset(size.width, ly),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }
                if (selectedRect != null && activeDrag == null) {
                    val localRect = Rect(
                        left = selectedRect.left - origin.x,
                        top = selectedRect.top - origin.y,
                        right = selectedRect.right - origin.x,
                        bottom = selectedRect.bottom - origin.y,
                    )
                    val cornerRadiusPx = 18.dp.toPx()
                        .coerceAtMost(localRect.width * 0.42f)
                        .coerceAtMost(localRect.height * 0.42f)
                        .coerceAtLeast(8.dp.toPx())

                    // Subtle rounded selection frame matching iOS Control Center edit state
                    drawRoundRect(
                        color = guideColor.copy(alpha = 0.72f),
                        topLeft = localRect.topLeft,
                        size = localRect.size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadiusPx),
                        style = Stroke(width = 1.6.dp.toPx(), pathEffect = dashEffect),
                    )

                    // Iconic iOS curved white bottom-right corner crescent resize handle
                    val arcDiameter = (cornerRadiusPx * 2.15f).coerceIn(22.dp.toPx(), 42.dp.toPx())
                    val arcInsetOut = 2.dp.toPx()
                    val arcTopLeft = Offset(
                        x = localRect.right + arcInsetOut - arcDiameter,
                        y = localRect.bottom + arcInsetOut - arcDiameter,
                    )
                    val arcSize = androidx.compose.ui.geometry.Size(arcDiameter, arcDiameter)
                    val outerStrokeW = if (activeResize != null) 7.dp.toPx() else 6.dp.toPx()
                    val innerStrokeW = if (activeResize != null) 5.dp.toPx() else 4.2.dp.toPx()

                    // Soft dark halo shadow underneath so the white iOS crescent stands out on light or dark UIs
                    drawArc(
                        color = Color.Black.copy(alpha = 0.34f),
                        startAngle = 4f,
                        sweepAngle = 82f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = outerStrokeW, cap = StrokeCap.Round),
                    )
                    // Primary crisp white iOS corner crescent resize handle
                    drawArc(
                        color = Color.White,
                        startAngle = 4f,
                        sweepAngle = 82f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = innerStrokeW, cap = StrokeCap.Round),
                    )
                }
            }
        }
        // Compact live offset or resize badge (placed away from Workbench dock)
        val badgeName = activeResize ?: activeDrag
        val badgeStyle = badgeName?.let { screen.elements[it] }
        if (badgeName != null && badgeStyle != null) {
            val badgeAlign = if (screen.dockPosition == CraftDockPosition.TOP) Alignment.BottomCenter else Alignment.TopCenter
            val badgePad = if (screen.dockPosition == CraftDockPosition.TOP) {
                Modifier.navigationBarsPadding().padding(bottom = 12.dp)
            } else {
                Modifier.statusBarsPadding().padding(top = 8.dp)
            }
            val badgeText = if (activeResize != null) {
                "$badgeName  ·  ${(badgeStyle.scaleX * 100).roundToInt()}% × ${(badgeStyle.scaleY * 100).roundToInt()}%"
            } else {
                "$badgeName  ·  x ${badgeStyle.x.roundToInt()}dp, y ${badgeStyle.y.roundToInt()}dp"
            }
            Box(
                modifier = Modifier
                    .align(badgeAlign)
                    .then(badgePad)
                    .clip(CircleShape)
                    .background(if (studioPrism) StudioPrism.DarkSurface.copy(alpha = 0.94f) else MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f))
                    .then(
                        if (studioPrism) Modifier.border(1.2.dp, StudioPrism.aiEnergyAuraBrush(dark = true, alpha = 0.78f), CircleShape)
                        else Modifier,
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = if (studioPrism) androidx.compose.ui.text.font.FontFamily.Monospace else MaterialTheme.typography.labelSmall.fontFamily,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (studioPrism) StudioPrism.DarkInk else MaterialTheme.colorScheme.inverseOnSurface,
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
    0xFFEF4444L to "Crimson",
    0xFF06B6D4L to "Cyan",
    0xFFF472B6L to "Blush",
    0xFFFFFFFFL to "Frost",
)

@Composable
private fun WorkbenchControls(
    screen: CraftScreen,
    onPanelDrag: (Float, Float) -> Unit,
    onResetPanelDrag: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberProHaptics()
    val studioPrism = LocalStudioPrismUi.current
    val darkUi = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val style = screen.elements[screen.selected]
    val selected = screen.selected
    var sliderUndoPushed by remember(selected) { mutableStateOf(false) }
    var confirmInbuiltRestore by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameDraft by remember { mutableStateOf("") }
    var presetToDelete by remember { mutableStateOf<String?>(null) }
    // 0 = Transform, 1 = Style, 2 = Presets, 3 = Actions
    var activeTab by remember { mutableIntStateOf(if (style == null) 2 else 0) }

    if (confirmInbuiltRestore) {
        AppDialog(
            onDismissRequest = { confirmInbuiltRestore = false },
            title = { Text("Restore inbuilt design?") },
            text = {
                Text("Return to ProNotes' original factory layout, sizes, positions, colors, and bar order. Your saved custom presets will stay safe.")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            confirmInbuiltRestore = false
                            screen.restoreInbuiltDesign(allScreens = false)
                            Toast.makeText(context, "Restored inbuilt design for this screen", Toast.LENGTH_SHORT).show()
                        },
                    ) { Text("This screen") }
                    TextButton(
                        onClick = {
                            confirmInbuiltRestore = false
                            screen.restoreInbuiltDesign(allScreens = true)
                            Toast.makeText(context, "Restored inbuilt design across all screens", Toast.LENGTH_SHORT).show()
                        },
                    ) { Text("All screens", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmInbuiltRestore = false }) { Text("Cancel") }
            },
        )
    }

    if (showSavePresetDialog) {
        AppDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Workbench preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Save the current element positions, sizes, styles, and order so you can switch back anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = presetNameDraft,
                        onValueChange = { presetNameDraft = it.take(28) },
                        singleLine = true,
                        label = { Text("Preset name") },
                        placeholder = { Text("e.g. Study Setup") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = presetNameDraft.trim().isNotEmpty(),
                    onClick = {
                        val name = presetNameDraft.trim()
                        screen.saveCurrentAsCustomPreset(name)
                        presetNameDraft = ""
                        showSavePresetDialog = false
                        Toast.makeText(context, "Preset \"$name\" saved", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Save preset", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel") }
            },
        )
    }

    presetToDelete?.let { delName ->
        AppDialog(
            onDismissRequest = { presetToDelete = null },
            title = { Text("Delete preset?") },
            text = { Text("Delete custom preset \"$delName\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        screen.deleteCustomPreset(delName)
                        presetToDelete = null
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { presetToDelete = null }) { Text("Cancel") }
            },
        )
    }

    Column(
        Modifier
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Subtle pill drag grip + Draggable Workbench Header Bar
        Box(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onPanelDrag(dragAmount.x, dragAmount.y)
                    }
                },
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                if (style == null) "ProCraft Studio" else selected,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = if (studioPrism) androidx.compose.ui.text.font.FontFamily.Serif else MaterialTheme.typography.titleSmall.fontFamily,
                                ),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (screen.hasUnsavedChanges) {
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(StudioPrism.tangerine(darkUi).copy(alpha = 0.20f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        "UNSAVED",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
                                        ),
                                        color = StudioPrism.tangerine(darkUi),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Text(
                            if (style == null) "Tap any control to move · drag corner handle to resize"
                            else "${(style.scaleX * 100).roundToInt()}% × ${(style.scaleY * 100).roundToInt()}% · x ${style.x.roundToInt()}, y ${style.y.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (style != null && studioPrism) androidx.compose.ui.text.font.FontFamily.Monospace else MaterialTheme.typography.labelSmall.fontFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            screen.cycleDockPosition()
                            onResetPanelDrag()
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        val dockIcon = when (screen.dockPosition) {
                            CraftDockPosition.TOP -> Icons.Outlined.VerticalAlignTop
                            CraftDockPosition.CENTER -> Icons.Outlined.VerticalAlignCenter
                            CraftDockPosition.BOTTOM -> Icons.Outlined.VerticalAlignBottom
                        }
                        Icon(dockIcon, "Move Workbench (${screen.dockPosition.label})", Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { haptics.tap(); screen.minimized = true },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.Outlined.UnfoldLess, "Minimize Workbench", Modifier.size(18.dp))
                    }
                    if (screen.canUndo) {
                        IconButton(onClick = { haptics.tick(); screen.undo() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, "Undo", Modifier.size(18.dp))
                        }
                    }
                    if (screen.canRedo) {
                        IconButton(onClick = { haptics.tick(); screen.redo() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.Redo, "Redo", Modifier.size(18.dp))
                        }
                    }
                    TextButton(
                        onClick = { haptics.tap(); screen.browsing = !screen.browsing },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(if (screen.browsing) "Edit" else "Browse", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (!screen.browsing) {
            // Element picker chips — individual elements listed first, outer bar groups after
            val individualNames = screen.elements.keys.filter { it !in screen.containers }.sorted()
            val containerNames = screen.elements.keys.filter { it in screen.containers }.sorted()
            val allNames = individualNames + containerNames
            if (allNames.isNotEmpty()) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allNames.forEach { name ->
                        val isHidden = screen.elements[name]?.hidden == true
                        val isGroup = name in screen.containers
                        FilterChip(
                            selected = screen.selected == name,
                            onClick = {
                                haptics.tap()
                                screen.selected = name
                                if (activeTab == 2 && style == null) activeTab = 0
                            },
                            label = {
                                Text(
                                    when {
                                        isHidden -> "$name (hidden)"
                                        isGroup -> "$name (bar)"
                                        else -> name
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }

            // Segmented section tabs: Transform | Style | Presets | Actions
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Transform", "Style", "Presets", "Actions").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { haptics.tick(); activeTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium) },
                    )
                }
                Spacer(Modifier.weight(1f))
                if (style != null) {
                    IconButton(
                        onClick = {
                            screen.copiedStyle = style.copy(x = 0f, y = 0f, hidden = false)
                            Toast.makeText(context, "Style copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, "Copy style", Modifier.size(15.dp))
                    }
                    val clipStyle = screen.copiedStyle
                    IconButton(
                        enabled = clipStyle != null,
                        onClick = {
                            if (clipStyle != null) {
                                screen.save(
                                    selected,
                                    style.copy(
                                        scale = clipStyle.scale,
                                        scaleX = clipStyle.scaleX,
                                        scaleY = clipStyle.scaleY,
                                        lockAspect = clipStyle.lockAspect,
                                        alpha = clipStyle.alpha,
                                        tint = clipStyle.tint,
                                        tintStrength = clipStyle.tintStrength,
                                        rotation = clipStyle.rotation,
                                        cornerDp = clipStyle.cornerDp,
                                        bgImagePath = clipStyle.bgImagePath,
                                        bgImageAlpha = clipStyle.bgImageAlpha,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.ContentPaste, "Paste style", Modifier.size(15.dp))
                    }
                }
            }

            // Presets & Reset tab works globally OR on the single selected element!
            if (activeTab == 2) {
                var applyPresetToSelectedOnly by remember(selected) { mutableStateOf(style != null) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Built-in Presets",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (style != null) {
                                FilterChip(
                                    selected = applyPresetToSelectedOnly,
                                    onClick = { applyPresetToSelectedOnly = !applyPresetToSelectedOnly },
                                    label = {
                                        Text(
                                            if (applyPresetToSelectedOnly) "Target: Item" else "Target: All",
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                )
                            }
                            FilterChip(
                                selected = screen.snapGrid != CraftSnapGrid.OFF,
                                onClick = { screen.cycleSnapGrid() },
                                label = { Text(screen.snapGrid.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CraftPreset.entries.forEach { preset ->
                            Surface(
                                onClick = {
                                    haptics.confirm()
                                    val target = if (applyPresetToSelectedOnly && style != null) selected else null
                                    screen.applyPreset(preset, targetName = target)
                                    val scopeLabel = target ?: "all items"
                                    Toast.makeText(context, "Previewing ${preset.label} on $scopeLabel (unsaved)", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(preset.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Custom user-saved presets
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Your Presets (${screen.customPresets.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                presetNameDraft = ""
                                showSavePresetDialog = true
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save preset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (screen.customPresets.isEmpty()) {
                        Text(
                            "Save your custom layout as a preset to switch between setups anytime.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            screen.customPresets.forEach { cp ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                ) {
                                    Row(
                                        Modifier
                                            .clickable {
                                                screen.applyCustomPreset(cp)
                                                Toast.makeText(context, "Loaded preset \"${cp.name}\" (unsaved)", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Outlined.BookmarkBorder, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(cp.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                                        IconButton(
                                            onClick = { presetToDelete = cp.name },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete preset", Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Reset without saving + Restore Inbuilt Design
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                screen.previewDefaultWithoutSaving()
                                Toast.makeText(context, "Previewing default layout (not saved yet)", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Preview default", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { confirmInbuiltRestore = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Restore, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Inbuilt design", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else if (style == null) {
                Text(
                    "Select a control chip above or tap any element on screen to move, resize, or restyle it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                when (activeTab) {
                0 -> {
                    // Quick size chips + Aspect Ratio Lock toggle
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = style.lockAspect,
                            onClick = {
                                val nextLock = !style.lockAspect
                                val avg = ((style.scaleX + style.scaleY) * 0.5f).coerceIn(0.5f, 2.0f)
                                screen.save(
                                    selected,
                                    if (nextLock) style.copy(lockAspect = true, scale = avg, scaleX = avg, scaleY = avg)
                                    else style.copy(lockAspect = false),
                                )
                            },
                            label = {
                                Text(
                                    if (style.lockAspect) "Ratio: Locked" else "Ratio: Free",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                        listOf(0.75f to "75%", 1.0f to "100%", 1.25f to "125%", 1.5f to "150%").forEach { (s, lbl) ->
                            val active = abs(style.scaleX - s) < 0.03f && abs(style.scaleY - s) < 0.03f
                            FilterChip(
                                selected = active,
                                onClick = {
                                    screen.save(selected, style.copy(scale = s, scaleX = s, scaleY = s))
                                },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    if (style.lockAspect) {
                        // Uniform Size slider (50%..200%)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Size", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                            AppSlider(
                                value = style.scale.coerceIn(0.5f, 2.0f),
                                valueRange = 0.5f..2.0f,
                                onValueChange = {
                                    if (!sliderUndoPushed) {
                                        screen.recordUndoPoint()
                                        sliderUndoPushed = true
                                    }
                                    val snapped = if (abs(it - 1f) < 0.03f) 1f else it
                                    screen.elements[selected] = style.copy(scale = snapped, scaleX = snapped, scaleY = snapped)
                                },
                                onValueChangeFinished = {
                                    sliderUndoPushed = false
                                    screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                                },
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                    .semantics { contentDescription = "Control size" },
                            )
                            Text("${(style.scale * 100).roundToInt()}%", Modifier.width(44.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        // Independent Width & Height sliders (50%..200%)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Width", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                            AppSlider(
                                value = style.scaleX.coerceIn(0.5f, 2.0f),
                                valueRange = 0.5f..2.0f,
                                onValueChange = {
                                    if (!sliderUndoPushed) {
                                        screen.recordUndoPoint()
                                        sliderUndoPushed = true
                                    }
                                    val snapped = if (abs(it - 1f) < 0.03f) 1f else it
                                    screen.elements[selected] = style.copy(
                                        scaleX = snapped,
                                        scale = ((snapped + style.scaleY) * 0.5f).coerceIn(0.5f, 2.0f),
                                    )
                                },
                                onValueChangeFinished = {
                                    sliderUndoPushed = false
                                    screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                                },
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                    .semantics { contentDescription = "Control width" },
                            )
                            Text("${(style.scaleX * 100).roundToInt()}%", Modifier.width(44.dp), style = MaterialTheme.typography.labelMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Height", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                            AppSlider(
                                value = style.scaleY.coerceIn(0.5f, 2.0f),
                                valueRange = 0.5f..2.0f,
                                onValueChange = {
                                    if (!sliderUndoPushed) {
                                        screen.recordUndoPoint()
                                        sliderUndoPushed = true
                                    }
                                    val snapped = if (abs(it - 1f) < 0.03f) 1f else it
                                    screen.elements[selected] = style.copy(
                                        scaleY = snapped,
                                        scale = ((style.scaleX + snapped) * 0.5f).coerceIn(0.5f, 2.0f),
                                    )
                                },
                                onValueChangeFinished = {
                                    sliderUndoPushed = false
                                    screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                                },
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                    .semantics { contentDescription = "Control height" },
                            )
                            Text("${(style.scaleY * 100).roundToInt()}%", Modifier.width(44.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    // Rotation slider
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Rotate", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                        AppSlider(
                            value = style.rotation,
                            valueRange = -45f..45f,
                            onValueChange = {
                                if (!sliderUndoPushed) {
                                    screen.recordUndoPoint()
                                    sliderUndoPushed = true
                                }
                                val snapped = if (abs(it) < 2.2f) 0f else it
                                screen.elements[selected] = style.copy(rotation = snapped)
                            },
                            onValueChangeFinished = {
                                sliderUndoPushed = false
                                screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                            },
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                .semantics { contentDescription = "Control rotation" },
                        )
                        Text(
                            "${style.rotation.roundToInt()}°",
                            Modifier
                                .width(44.dp)
                                .clickable { screen.save(selected, style.copy(rotation = 0f)) },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    // Precision X/Y nudge + Quick Align controls
                    var fine by remember(selected) { mutableStateOf(false) }
                    val nudgeStep = if (fine) 1f else screen.snapGrid.stepDp.takeIf { it > 0 }?.toFloat() ?: 2f
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = fine, onClick = { fine = !fine }, label = { Text("Fine · 1 dp") })
                        FilterChip(selected = false, onClick = {
                            screen.save(selected, style.copy(x = 0f, y = 0f))
                        }, label = { Text("Reset position") })
                    }
                    val quickAlignDensity = LocalDensity.current
                    val quickAlignCfg = LocalConfiguration.current
                    Row(
                        Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            "Nudge (${nudgeStep.toInt()}dp)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { haptics.tick(); screen.save(selected, style.copy(x = style.x - nudgeStep)) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Outlined.KeyboardArrowLeft, "Nudge left", Modifier.size(20.dp)) }
                        IconButton(
                            onClick = { haptics.tick(); screen.save(selected, style.copy(y = style.y - nudgeStep)) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Outlined.KeyboardArrowUp, "Nudge up", Modifier.size(20.dp)) }
                        IconButton(
                            onClick = { haptics.tick(); screen.save(selected, style.copy(y = style.y + nudgeStep)) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Outlined.KeyboardArrowDown, "Nudge down", Modifier.size(20.dp)) }
                        IconButton(
                            onClick = { haptics.tick(); screen.save(selected, style.copy(x = style.x + nudgeStep)) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Outlined.KeyboardArrowRight, "Nudge right", Modifier.size(20.dp)) }
                        TextButton(
                            onClick = {
                                haptics.snap()
                                val curRect = screen.visibleBounds.values.firstOrNull { it.first == selected }?.second
                                if (curRect != null) {
                                    val screenMidPx = with(quickAlignDensity) { (quickAlignCfg.screenWidthDp * 0.5f).dp.toPx() }
                                    val deltaDp = with(quickAlignDensity) { (screenMidPx - curRect.center.x).toDp().value }
                                    screen.save(selected, style.copy(x = (style.x + deltaDp).coerceIn(-quickAlignCfg.screenWidthDp * 0.8f, quickAlignCfg.screenWidthDp * 0.8f)))
                                } else {
                                    screen.save(selected, style.copy(x = 0f))
                                }
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("Center H", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(
                            onClick = { haptics.confirm(); screen.save(selected, style.copy(x = 0f, y = 0f)) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                1 -> {
                    // Opacity slider
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Opacity", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                        AppSlider(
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
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                .semantics { contentDescription = "Control opacity" },
                        )
                        Text("${(style.alpha * 100).roundToInt()}%", Modifier.width(42.dp), style = MaterialTheme.typography.labelMedium)
                    }
                    // Corner radius override slider
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Corners", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                        AppSlider(
                            value = if (style.cornerDp < 0f) -2f else style.cornerDp,
                            valueRange = -2f..32f,
                            onValueChange = {
                                if (!sliderUndoPushed) {
                                    screen.recordUndoPoint()
                                    sliderUndoPushed = true
                                }
                                val next = if (it < 0f) -1f else it.roundToInt().toFloat()
                                screen.elements[selected] = style.copy(cornerDp = next)
                            },
                            onValueChangeFinished = {
                                sliderUndoPushed = false
                                screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                            },
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                .semantics { contentDescription = "Control corner roundness" },
                        )
                        Text(
                            if (style.cornerDp < 0f) "Auto" else "${style.cornerDp.roundToInt()}dp",
                            Modifier.width(42.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    // Tint swatches + full Color Palette picker
                    var showCraftPalette by remember { mutableStateOf(false) }
                    val isCustomTint = style.tint != 0L && CraftTintSwatches.none { it.first == style.tint }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CraftTintSwatches.forEach { (rgb, label) ->
                                IconButton(
                                    onClick = { screen.save(selected, style.copy(tint = rgb)) },
                                    modifier = Modifier.size(36.dp).semantics { contentDescription = label },
                                ) {
                                    val outline = MaterialTheme.colorScheme.onSurface
                                    Canvas(Modifier.size(20.dp)) {
                                        drawCircle(if (rgb == 0L) Color.Gray else Color(rgb))
                                        if (style.tint == rgb) drawCircle(outline, style = Stroke(width = 2.dp.toPx()))
                                    }
                                }
                            }
                            if (isCustomTint) {
                                IconButton(
                                    onClick = { showCraftPalette = true },
                                    modifier = Modifier.size(36.dp).semantics { contentDescription = "Custom tint color" },
                                ) {
                                    val outline = MaterialTheme.colorScheme.onSurface
                                    Canvas(Modifier.size(20.dp)) {
                                        drawCircle(Color(style.tint))
                                        drawCircle(outline, style = Stroke(width = 2.dp.toPx()))
                                    }
                                }
                            }
                        }
                        TextButton(
                            onClick = { showCraftPalette = true },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Palette", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (showCraftPalette) {
                        val initArgb = if (style.tint != 0L) style.tint.toInt() or (0xFF shl 24) else 0xFF489CFF.toInt()
                        val presetInts = remember { CraftTintSwatches.filter { it.first != 0L }.map { it.first.toInt() or (0xFF shl 24) } }
                        ColorEditorDialog(
                            initial = initArgb,
                            presets = presetInts,
                            recent = emptyList(),
                            onDismiss = { showCraftPalette = false },
                        ) { picked ->
                            val argbLong = (picked.toLong() and 0x00FFFFFFL) or 0xFF000000L
                            screen.save(selected, style.copy(tint = argbLong))
                            showCraftPalette = false
                        }
                    }
                    // Tint strength slider (only when a tint is chosen)
                    if (style.tint != 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tint", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                            AppSlider(
                                value = style.tintStrength,
                                valueRange = 0.15f..0.75f,
                                onValueChange = {
                                    if (!sliderUndoPushed) {
                                        screen.recordUndoPoint()
                                        sliderUndoPushed = true
                                    }
                                    screen.elements[selected] = style.copy(tintStrength = it)
                                },
                                onValueChangeFinished = {
                                    sliderUndoPushed = false
                                    screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                                },
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                            )
                            Text("${(style.tintStrength * 100).roundToInt()}%", Modifier.width(42.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Custom background image picker for bottom dock, headers, toolbars, and controls
                    val craftScope = rememberCoroutineScope()
                    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                        if (uri != null) {
                            val targetEl = selected
                            craftScope.launch {
                                val savedPath = copyCraftBgImage(context, uri)
                                if (savedPath != null) {
                                    val latest = screen.elements[targetEl] ?: style
                                    screen.save(targetEl, latest.copy(bgImagePath = savedPath))
                                    Toast.makeText(context, "Background image applied to $targetEl", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    val previewImg by produceState<ImageBitmap?>(
                        initialValue = CraftBgImageCache.get(style.bgImagePath),
                        key1 = style.bgImagePath,
                    ) {
                        value = if (style.bgImagePath.isBlank()) null
                        else CraftBgImageCache.get(style.bgImagePath) ?: withContext(Dispatchers.IO) {
                            CraftBgImageCache.load(style.bgImagePath)
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (previewImg != null) {
                            Image(
                                bitmap = previewImg!!,
                                contentDescription = "Selected background image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = "Background image",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(
                            onClick = { bgPicker.launch("image/*") },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                if (style.bgImagePath.isNotBlank()) "Change" else "Pick image",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        if (style.bgImagePath.isNotBlank()) {
                            TextButton(
                                onClick = { screen.save(selected, style.copy(bgImagePath = "")) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (style.bgImagePath.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Image", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium)
                            AppSlider(
                                value = style.bgImageAlpha,
                                valueRange = 0.20f..1.0f,
                                onValueChange = {
                                    if (!sliderUndoPushed) {
                                        screen.recordUndoPoint()
                                        sliderUndoPushed = true
                                    }
                                    screen.elements[selected] = style.copy(bgImageAlpha = it)
                                },
                                onValueChangeFinished = {
                                    sliderUndoPushed = false
                                    screen.elements[selected]?.let { screen.save(selected, it, recordUndo = false) }
                                },
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                    .semantics { contentDescription = "Background image opacity" },
                            )
                            Text("${(style.bgImageAlpha * 100).roundToInt()}%", Modifier.width(42.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                else -> {
                    Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { screen.save(selected, style.copy(hidden = !style.hidden)) }) {
                            Text(if (style.hidden) "Show" else "Hide")
                        }
                        TextButton(onClick = { screen.save(selected, style.copy(x = 0f, y = 0f, rotation = 0f)) }) {
                            Text("Reset position")
                        }
                        TextButton(onClick = { screen.save(selected, ElementStyle()) }) { Text("Reset item") }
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
            }
        }
        }

        val hidden = screen.elements.filterValues { it.hidden }.keys.sorted()
        if (hidden.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                hidden.forEach { name ->
                    TextButton(onClick = { screen.elements[name]?.let { screen.save(name, it.copy(hidden = false)) } }) {
                        Text("Show $name", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Clear bottom footer bar: Discard / Preview Default / Save (or Done)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (screen.hasUnsavedChanges) {
                OutlinedButton(
                    onClick = {
                        haptics.release()
                        screen.discardAndExit()
                        Toast.makeText(context, "Unsaved changes discarded", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Close, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Discard", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                TextButton(
                    onClick = { haptics.tap(); confirmInbuiltRestore = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Outlined.Restore, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Inbuilt design", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    haptics.confirm()
                    val changed = screen.hasUnsavedChanges
                    screen.commitAndExit()
                    if (changed) Toast.makeText(context, "Workbench layout saved", Toast.LENGTH_SHORT).show()
                },
                colors = if (screen.hasUnsavedChanges) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Outlined.Check, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (screen.hasUnsavedChanges) "Save" else "Done",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
