package com.pronotes.app.editor

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.Editable
import android.text.InputType
import android.text.TextPaint
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pronotes.app.data.AppSettings
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.AppToggle
import com.pronotes.app.ui.ColorEditorDialog
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.ScaleInAnimatedText
import com.pronotes.app.ui.StickerSet
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.Swatch
import com.pronotes.app.ui.appPillShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MindNodeDialog(vm: EditorViewModel, edit: EditorViewModel.MindNodeEdit) {
    var label by remember(edit) { mutableStateOf(edit.item.label) }
    var tag by remember(edit) { mutableStateOf(edit.item.tag) }
    var notes by remember(edit) { mutableStateOf(edit.item.notes) }
    var color by remember(edit) { mutableStateOf(edit.item.color) }
    var shape by remember(edit) { mutableStateOf(edit.item.shape) }
    val shapes = listOf("pill" to "Pill", "rect" to "Card", "diamond" to "Diamond", "circle" to "Oval")
    AppDialog(
        onDismissRequest = { vm.mindNodeEdit = null },
        title = { Text(if (edit.isNew) "New concept map node" else "Edit node") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    label,
                    { label = it },
                    label = { Text("Node title") },
                    placeholder = { Text("Enter concept or branch title") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    tag,
                    { tag = it.take(28) },
                    label = { Text("Tag (optional)") },
                    placeholder = { Text("e.g. Key idea, Exam, Formula") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    notes,
                    { notes = it },
                    label = { Text("Notes / Details") },
                    placeholder = { Text("Summary, example, or sub-detail shown on the card") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Shape", style = MaterialTheme.typography.labelSmall)
                AppSegmentedControl(
                    options = shapes.map { it.second },
                    selectedIndex = shapes.indexOfFirst { it.first == shape }.coerceAtLeast(0),
                    onSelect = { i -> shape = shapes[i].first },
                )
                Text("Colour", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MindPalette.forEach { c -> Swatch(c, c == color, 20) { color = c } }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.commitMindNode(label, color, shape, notes, tag) }) { Text("Save") }
        },
        dismissButton = {
            if (!edit.isNew) {
                TextButton(onClick = { vm.deleteMindNode(edit.item.id) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = { vm.mindNodeEdit = null }) { Text("Cancel") }
            }
        },
    )
}

@Composable
internal fun ToggleLine(
    label: String,
    value: Boolean,
    fgColor: Color = LocalContentColor.current,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = fgColor)
        AppToggle(checked = value, onCheckedChange = onChange)
    }
}

@Composable
internal fun SliderRow(
    label: String,
    value: String,
    v: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    AppSliderRow(
        title = label,
        valueText = value,
        value = v,
        valueRange = range,
        onValueChange = onChange,
    )
}

@Composable
internal fun StickerSheet(onDragStarted: () -> Unit, onPick: (Bitmap) -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var mine by remember { mutableStateOf(StickerLibrary.custom(context)) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) { StickerLibrary.import(context, uri, autoRemoveBg = true) }
                if (imported == null) {
                    Toast.makeText(context, "Could not import sticker image.", Toast.LENGTH_SHORT).show()
                } else {
                    mine = StickerLibrary.custom(context)
                    tab = 2
                    val msg = if (StickerLibrary.lastImportCutout) "Subject detected — background removed!" else "Sticker imported!"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    fun pick(s: Sticker) = scope.launch {
        withContext(Dispatchers.Default) { StickerLibrary.bitmap(s) }?.let(onPick)
    }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScaleInAnimatedText(
                text = "Stickers",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            AppPill(
                selected = true,
                tint = ProButtonPalette.ElectricBlue,
                onClick = { importer.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("Import", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        val categories = listOf("All", "Study", "Planner", "Arrows", "Badges", "Icons", "Minimal", "My stickers")
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(categories.size) { idx ->
                val cat = categories[idx]
                val selected = tab == idx
                AppPill(
                    selected = selected,
                    tint = if (selected) ProButtonPalette.ElectricBlue else Color.Transparent,
                    onClick = { tab = idx },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        cat,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        val list: List<Sticker> = when (categories.getOrElse(tab) { "All" }) {
            "All" -> StickerLibrary.builtins
            "Study" -> StickerLibrary.builtins.filter { it.category == StickerCategories.STUDY }
            "Planner" -> StickerLibrary.builtins.filter { it.category == StickerCategories.PLANNER }
            "Arrows" -> StickerLibrary.builtins.filter { it.category == StickerCategories.ARROWS }
            "Badges" -> StickerLibrary.builtins.filter { it.category == StickerCategories.BADGES }
            "Icons" -> StickerLibrary.builtins.filter { it.category == StickerCategories.ICONS }
            "Minimal" -> StickerLibrary.builtins.filter { it.category == StickerCategories.MINIMAL }
            "My stickers" -> mine
            else -> StickerLibrary.builtins
        }
        if (categories.getOrElse(tab) { "" } == "My stickers" && mine.isEmpty()) {
            Text(
                "Import a picture to use it as a sticker. Pro Notes automatically detects subjects and removes backgrounds.",
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyVerticalGrid(
            GridCells.Adaptive(if (tab == 0) 96.dp else 72.dp),
            Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(vertical = 12.dp),
        ) {
            items(
                list.size,
                key = { idx ->
                    when (val item = list[idx]) {
                        is Sticker.Builtin -> "b:${item.id}"
                        is Sticker.Emoji -> "e:${item.text}"
                        is Sticker.Custom -> "c:${item.file.name}"
                    }
                },
            ) { i ->
                val st = list[i]
                val preview by produceState<Bitmap?>(null, st) {
                    value = withContext(Dispatchers.Default) { StickerLibrary.bitmap(st, 160) }
                }
                Box(
                    Modifier
                        .padding(4.dp)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .pointerInput(st) {
                            detectTapGestures(onTap = { pick(st) }, onLongPress = {
                                val image = preview ?: return@detectTapGestures
                                val shadow = object : android.view.View.DragShadowBuilder(view) {
                                    override fun onProvideShadowMetrics(size: android.graphics.Point, touch: android.graphics.Point) {
                                        size.set(image.width, image.height)
                                        touch.set(image.width / 2, image.height / 2)
                                    }
                                    override fun onDrawShadow(canvas: android.graphics.Canvas) { canvas.drawBitmap(image, 0f, 0f, null) }
                                }
                                val code = when (st) {
                                    is Sticker.Builtin -> "b:" + st.id
                                    is Sticker.Emoji -> "e:" + st.text
                                    is Sticker.Custom -> "c:" + st.file.name
                                }
                                val clip = android.content.ClipData("ProNotes sticker", arrayOf("application/vnd.pronotes.sticker"), android.content.ClipData.Item(code))
                                if (view.startDragAndDrop(clip, shadow, st, android.view.View.DRAG_FLAG_GLOBAL)) onDragStarted()
                            })
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().padding(6.dp)) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Wraps long paragraphs at word boundaries so committed canvas [TextItem] lines
 * never overflow outside the inline text box or page margin width.
 */
private fun wrapTextToBoxWidth(
    raw: String,
    maxWidthPageUnits: Float,
    fontSize: Float,
    style: TextStyleSpec,
): String {
    if (raw.isEmpty() || maxWidthPageUnits <= fontSize * 2f) return raw
    val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)
    applyTextStyle(paint, fontSize, style)
    val safeWidth = (maxWidthPageUnits - 12f).coerceAtLeast(fontSize * 2f)
    val out = StringBuilder(raw.length + 16)
    val paragraphs = raw.split('\n')
    paragraphs.forEachIndexed { pIdx, para ->
        if (pIdx > 0) out.append('\n')
        if (para.isEmpty() || paint.measureText(para) <= safeWidth) {
            out.append(para)
        } else {
            var start = 0
            while (start < para.length) {
                val count = paint.breakText(para, start, para.length, true, safeWidth, null)
                if (count <= 0) {
                    out.append(para[start])
                    start++
                    continue
                }
                var end = start + count
                if (end < para.length) {
                    val lastSpace = para.lastIndexOf(' ', end - 1)
                    if (lastSpace > start) {
                        end = lastSpace
                    }
                }
                if (start > 0) out.append('\n')
                out.append(para.substring(start, end).trimEnd())
                start = end
                while (start < para.length && para[start] == ' ') start++
            }
        }
    }
    return out.toString()
}

private enum class BoxResizeHandle {
    TL, T, TR, R, BR, B, BL, L
}

/**
 * Unified direct-on-page inline text & keyboard editor used by BOTH the Text tool and
 * full-page Keyboard Mode.
 *
 * Renders a completely transparent, resizable text box directly aligned over the live notebook
 * paper using a native Android [EditText] (supporting hardware/soft keyboard typing and native
 * API 33+ stylus-to-text handwriting directly in place), paired with a 1-tap transparent ML Kit
 * handwriting capture toggle and a slim formatting bar docked cleanly above the soft keyboard.
 */
@Composable
internal fun InlinePageTextEditor(
    vm: EditorViewModel,
    edit: EditorViewModel.TextEdit,
    canvas: NoteCanvasView?,
    areaSize: IntSize,
    darkUi: Boolean,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val page = vm.pages.getOrNull(edit.page)
    val pageW = page?.width ?: 1200f
    val pageH = page?.height ?: 1600f

    val ex = edit.existing
    var text by remember(edit) { mutableStateOf(ex?.text ?: edit.initialText) }
    var fontSize by remember(edit) { mutableFloatStateOf(ex?.size ?: vm.textSize) }
    var textColor by remember(edit) { mutableIntStateOf(ex?.color ?: vm.textColor ?: vm.penStyle.color) }
    var style by remember(edit) { mutableStateOf(ex?.style ?: vm.textStyle) }
    var boxX by remember(edit) { mutableFloatStateOf(edit.x) }
    var boxY by remember(edit) { mutableFloatStateOf(edit.y) }
    var boxW by remember(edit) { mutableFloatStateOf(edit.boxWidth) }
    var boxH by remember(edit) { mutableFloatStateOf(edit.boxHeight) }

    var showColorPicker by remember { mutableStateOf(false) }
    var handwriteMode by remember(edit) { mutableStateOf(false) }
    var editTextRef by remember { mutableStateOf<EditText?>(null) }
    var suppressWatcher by remember { mutableStateOf(false) }

    // Inline transparent ML Kit handwriting capture state (universal fallback / stylus ink toggle)
    val inkStrokes = remember(edit) { mutableStateListOf<List<TimedStrokePoint>>() }
    var activeInkStroke by remember(edit) { mutableStateOf<List<TimedStrokePoint>>(emptyList()) }
    var convertJob by remember { mutableStateOf<Job?>(null) }
    var candidates by remember(edit) { mutableStateOf<List<String>>(emptyList()) }
    var lastInsertedRange by remember(edit) { mutableStateOf<Pair<Int, Int>?>(null) }

    val toolDefaults = vm.settingsFlow.value.toolDefaults
    val autoSpellCheck = toolDefaults.autoSpellCheck
    val showGuideLine = toolDefaults.alignGuideLine

    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val hasExternalKeyboard = remember(context) {
        val cfg = context.resources.configuration
        cfg.keyboard != Configuration.KEYBOARD_NOKEYS &&
            cfg.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    }

    fun hideSoftKeyboard() {
        keyboardController?.hide()
        val et = editTextRef ?: return
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(et.windowToken, 0)
    }

    fun showSoftKeyboard(forceIfNoExternal: Boolean = false) {
        val et = editTextRef ?: return
        et.isFocusable = true
        et.isFocusableInTouchMode = true
        et.isCursorVisible = true
        et.requestFocus()
        if (forceIfNoExternal && hasExternalKeyboard) return
        keyboardController?.show()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT)
        et.postDelayed({
            et.requestFocus()
            keyboardController?.show()
            imm?.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT)
        }, 70L)
    }

    // Live spell-check suggestions for the word currently being typed
    val spellLang = toolDefaults.handwritingLanguage
    val spellSuggestions = remember(text, autoSpellCheck, spellLang) {
        if (!autoSpellCheck || text.isBlank()) emptyList()
        else {
            val trimmed = text.trimEnd()
            val lastToken = trimmed.substringAfterLast(' ').substringAfterLast('\n')
                .trim { !it.isLetter() }
            if (lastToken.length >= 2) AutoSpellChecker.suggestions(lastToken, languageTag = spellLang) else emptyList()
        }
    }

    fun replaceLastWord(replacement: String) {
        val et = editTextRef
        val current = et?.text?.toString() ?: text
        val trailingSpaces = current.takeLastWhile { it.isWhitespace() }
        val core = current.dropLast(trailingSpaces.length)
        val sepIdx = maxOf(core.lastIndexOf(' '), core.lastIndexOf('\n'))
        val updated = (if (sepIdx >= 0) core.substring(0, sepIdx + 1) else "") + replacement + trailingSpaces
        text = updated
        if (et != null) {
            suppressWatcher = true
            et.setText(updated)
            et.setSelection(updated.length)
            suppressWatcher = false
        }
    }

    var showHandwritingStudio by remember { mutableStateOf(false) }

    fun commitAsHandwriting() {
        convertJob?.cancel()
        hideSoftKeyboard()
        val liveText = editTextRef?.text?.toString() ?: text
        if (liveText.isBlank()) {
            showHandwritingStudio = true
            return
        }
        val finalTxt = if (autoSpellCheck) AutoSpellChecker.autoCorrect(liveText, spellLang) else liveText
        vm.commitTextAsHandwriting(
            text = finalTxt,
            size = fontSize,
            color = textColor,
            x = boxX,
            y = boxY,
            maxWidth = boxW,
        )
    }

    fun commitAndClose() {
        convertJob?.cancel()
        hideSoftKeyboard()
        val liveText = editTextRef?.text?.toString() ?: text
        val checkedText = if (autoSpellCheck) AutoSpellChecker.autoCorrect(liveText, spellLang) else liveText
        val wrapped = wrapTextToBoxWidth(checkedText, boxW, fontSize, style)
        vm.commitText(
            text = wrapped,
            size = fontSize,
            color = textColor,
            style = style,
            x = boxX,
            y = boxY,
        )
    }

    fun deleteAndClose() {
        convertJob?.cancel()
        hideSoftKeyboard()
        if (ex != null) {
            vm.commitText("", fontSize, textColor, style, boxX, boxY)
        } else {
            vm.dismissTextEdit()
        }
    }

    fun insertPrefixAtCursorLine(prefix: String) {
        val et = editTextRef
        val current = et?.text?.toString() ?: text
        val sel = (et?.selectionStart ?: current.length).coerceIn(0, current.length)
        val lineStart = current.lastIndexOf('\n', (sel - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val updated = current.substring(0, lineStart) + prefix + current.substring(lineStart)
        val newCursor = (sel + prefix.length).coerceIn(0, updated.length)
        text = updated
        if (et != null) {
            suppressWatcher = true
            et.setText(updated)
            et.setSelection(newCursor)
            suppressWatcher = false
        }
    }

    fun insertRecognizedWord(word: String, alts: List<String>) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        val et = editTextRef
        val current = et?.text?.toString() ?: text
        val selStart = (et?.selectionStart ?: current.length).coerceIn(0, current.length)
        val selEnd = (et?.selectionEnd ?: selStart).coerceIn(selStart, current.length)
        val needsSpace = selStart > 0 && !current[selStart - 1].isWhitespace()
        val insertion = if (needsSpace) " $clean" else clean
        val updated = current.substring(0, selStart) + insertion + current.substring(selEnd)
        val wordStart = selStart + if (needsSpace) 1 else 0
        val wordEnd = wordStart + clean.length
        text = updated
        lastInsertedRange = wordStart to wordEnd
        candidates = alts.filter { it.isNotBlank() }.distinct().take(4)
        if (et != null) {
            suppressWatcher = true
            et.setText(updated)
            et.setSelection(wordEnd.coerceIn(0, updated.length))
            suppressWatcher = false
        }
    }

    fun replaceLastCandidate(replacement: String) {
        val range = lastInsertedRange ?: return
        val et = editTextRef
        val current = et?.text?.toString() ?: text
        val start = range.first.coerceIn(0, current.length)
        val end = range.second.coerceIn(start, current.length)
        val updated = current.substring(0, start) + replacement + current.substring(end)
        val newEnd = start + replacement.length
        text = updated
        lastInsertedRange = start to newEnd
        if (et != null) {
            suppressWatcher = true
            et.setText(updated)
            et.setSelection(newEnd.coerceIn(0, updated.length))
            suppressWatcher = false
        }
    }

    fun flushInlineInk(canvasW: Float, canvasH: Float) {
        if (inkStrokes.isEmpty()) return
        val snapshot = inkStrokes.toList()
        inkStrokes.clear()
        activeInkStroke = emptyList()
        scope.launch {
            val res = vm.recognizeHandwritingPad(
                strokes = snapshot,
                width = canvasW.coerceAtLeast(160f),
                height = canvasH.coerceAtLeast(100f),
                preContext = text.takeLast(24),
            )
            if (res.text.isNotBlank()) {
                insertRecognizedWord(res.text, res.candidates)
            }
        }
    }

    // Hook into ViewModel so toggling Keyboard Mode off in top bar commits cleanly
    DisposableEffect(edit) {
        vm.onRequestCommitText = { commitAndClose() }
        onDispose {
            if (vm.onRequestCommitText != null) vm.onRequestCommitText = null
        }
    }

    BackHandler(enabled = !showColorPicker && !showHandwritingStudio) {
        commitAndClose()
    }

    val zoomScale = (canvas?.currentZoomScale() ?: 1f).coerceIn(0.3f, 4f)
    val mappedRect = remember(canvas, edit.page, boxX, boxY, boxW, boxH, areaSize) {
        canvas?.pageToScreen(edit.page, RectF(boxX, boxY, boxX + boxW, boxY + boxH))
    }

    val barReservePx = with(density) { (if (candidates.isNotEmpty()) 112.dp else 68.dp).toPx() }
    val topMarginPx = with(density) { 12.dp.toPx() }
    val sideMarginPx = with(density) { 12.dp.toPx() }
    val handleSizeDp = 12.dp
    val handleHalfPx = with(density) { (handleSizeDp / 2f).toPx() }
    val handleTouchPx = with(density) { 28.dp.toPx() }

    val availW = areaSize.width.toFloat().coerceAtLeast(240f)
    val availH = (areaSize.height.toFloat() - barReservePx).coerceAtLeast(140f)

    val maxEditorWidth = (availW - sideMarginPx * 2f).coerceAtLeast(1f)
    val maxEditorHeight = (availH - topMarginPx * 2f).coerceAtLeast(1f)
    val rawW = (mappedRect?.width() ?: (boxW * zoomScale)).coerceIn(minOf(with(density) { 130.dp.toPx() }, maxEditorWidth), maxEditorWidth)
    val rawH = (mappedRect?.height() ?: (boxH * zoomScale)).coerceIn(minOf(with(density) { 58.dp.toPx() }, maxEditorHeight), maxEditorHeight)
    val screenLeft = (mappedRect?.left ?: ((availW - rawW) * 0.5f))
        .coerceIn(sideMarginPx, (availW - rawW - sideMarginPx).coerceAtLeast(sideMarginPx))
    val screenTop = (mappedRect?.top ?: (topMarginPx * 2f))
        .coerceIn(topMarginPx, (availH - rawH - topMarginPx).coerceAtLeast(topMarginPx))

    val boxWidthDp = with(density) { rawW.toDp() }
    val boxHeightDp = with(density) { rawH.toDp() }

    val barBg = if (darkUi) Color(0xF51D2029) else Color(0xFAFFFFFF)
    val barFg = if (darkUi) Color(0xFFF3F5F8) else Color(0xFF1A1F28)
    val barBorder = if (darkUi) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val frameBlue = ProButtonPalette.ElectricBlue

    Box(Modifier.fillMaxSize()) {
        // 1) Transparent backdrop — in Text Box mode tapping outside commits; in Keyboard Mode tapping anywhere on the page moves the cursor directly to that spot (Samsung Notes style)
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(edit) {
                    detectTapGestures { tapOffset ->
                        if (edit.isFullPage) {
                            val mapped = canvas?.screenToPage(tapOffset.x, tapOffset.y)
                            if (mapped != null) {
                                commitAndClose()
                                vm.tapToTypeOnPage(mapped.first, mapped.second, mapped.third)
                            } else if (!handwriteMode) {
                                showSoftKeyboard(forceIfNoExternal = true)
                            }
                        } else {
                            commitAndClose()
                        }
                    }
                },
        )

        // 2) Top floating move/delete pill directly above the text box
        if (!edit.isFullPage) {
        val pillY = (screenTop - with(density) { 38.dp.toPx() }).coerceAtLeast(with(density) { 6.dp.toPx() })
        val pillX = screenLeft.coerceIn(sideMarginPx, (availW - with(density) { 148.dp.toPx() }).coerceAtLeast(sideMarginPx))
        Row(
            modifier = Modifier
                .offset { IntOffset(pillX.roundToInt(), pillY.roundToInt()) }
                .shadow(4.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(barBg)
                .border(1.dp, barBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!edit.isFullPage) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(zoomScale) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                boxX = (boxX + dragAmount.x / zoomScale).coerceIn(16f, (pageW - boxW - 16f).coerceAtLeast(16f))
                                boxY = (boxY + dragAmount.y / zoomScale).coerceIn(16f, (pageH - boxH - 16f).coerceAtLeast(16f))
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Outlined.DragIndicator, "Move text box", Modifier.size(15.dp), tint = frameBlue)
                    Text("Move", style = MaterialTheme.typography.labelSmall, color = barFg, fontWeight = FontWeight.Medium)
                }
            } else {
                Text(
                    "Page ${edit.page + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = frameBlue,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Box(Modifier.width(1.dp).height(14.dp).background(barBorder))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { deleteAndClose() }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Icon(Icons.Outlined.DeleteOutline, "Delete text", Modifier.size(16.dp), tint = Color(0xFFE5484D))
            }
        }

        }
        // 3) In Keyboard Mode: completely borderless direct-on-page typing with live cursor.
        //    In Text Box mode: transparent resizable inline text box over the paper.
        Box(
            modifier = Modifier
                .offset { IntOffset(screenLeft.roundToInt(), screenTop.roundToInt()) }
                .size(boxWidthDp, boxHeightDp)
                .then(
                    if (edit.isFullPage) {
                        Modifier
                    } else {
                        Modifier.border(
                            width = 1.5.dp,
                            color = frameBlue,
                            shape = RoundedCornerShape(4.dp),
                        )
                    },
                )
                .pointerInput(edit.isFullPage, handwriteMode) {
                    detectTapGestures {
                        if (!handwriteMode) showSoftKeyboard(forceIfNoExternal = edit.isFullPage)
                    }
                },
        ) {
            // Subtle writing guide baseline under text lines when guide line is enabled
            if (showGuideLine && !edit.isFullPage) {
                Canvas(Modifier.fillMaxSize()) {
                    val lineStepPx = (fontSize * zoomScale * 1.15f).coerceIn(22f, 260f)
                    val firstY = (fontSize * zoomScale * 1.06f + 6.dp.toPx()).coerceAtMost(size.height - 4f)
                    var gy = firstY
                    while (gy < size.height - 4f) {
                        drawLine(
                            color = frameBlue.copy(alpha = 0.24f),
                            start = Offset(8.dp.toPx(), gy),
                            end = Offset(size.width - 8.dp.toPx(), gy),
                            strokeWidth = 1.2.dp.toPx(),
                        )
                        gy += lineStepPx
                    }
                }
            }
            // Native Android EditText: 100% transparent direct-on-page pointer, supports soft/hardware keyboard AND native API 33+ stylus-to-text
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (edit.isFullPage) 2.dp else 6.dp, vertical = if (edit.isFullPage) 2.dp else 4.dp),
                factory = { ctx ->
                    EditText(ctx).apply {
                        background = null
                        setPadding(4, 2, 4, 2)
                        gravity = Gravity.TOP or Gravity.START
                        inputType = InputType.TYPE_CLASS_TEXT or
                            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                            (if (autoSpellCheck) InputType.TYPE_TEXT_FLAG_AUTO_CORRECT else 0)
                        isSingleLine = false
                        isFocusable = true
                        isFocusableInTouchMode = true
                        isCursorVisible = true
                        isVerticalScrollBarEnabled = true
                        if (Build.VERSION.SDK_INT >= 29) {
                            val cursorW = (2.5f * ctx.resources.displayMetrics.density).roundToInt().coerceAtLeast(3)
                            Api29EditTextHelper.setCursor(this, cursorW, 0xFF3D6CF4.toInt())
                        }
                        hint = ""
                        setHintTextColor(if (darkUi) 0x66CBD5E1.toInt() else 0x5564748B)
                        if (Build.VERSION.SDK_INT >= 34) {
                            Api34EditTextHelper.enableAutoHandwriting(this)
                        }
                        setText(text)
                        setSelection(text.length)
                        setOnKeyListener { _, keyCode, event ->
                            if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                            if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
                                commitAndClose()
                                return@setOnKeyListener true
                            }
                            if (event.isCtrlPressed && (keyCode == KeyEvent.KEYCODE_Z || keyCode == KeyEvent.KEYCODE_Y)) {
                                if (keyCode == KeyEvent.KEYCODE_Y || event.isShiftPressed) vm.redo() else vm.undo()
                                return@setOnKeyListener true
                            }
                            if (event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_B) {
                                style = style.copy(bold = !style.bold)
                                return@setOnKeyListener true
                            }
                            if (event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_I) {
                                style = style.copy(italic = !style.italic)
                                return@setOnKeyListener true
                            }
                            if (event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_U) {
                                style = style.copy(underline = !style.underline)
                                return@setOnKeyListener true
                            }
                            if (keyCode == KeyEvent.KEYCODE_TAB) {
                                val sStart = selectionStart
                                val curEditable = editableText
                                if (curEditable != null) {
                                    if (event.isShiftPressed) {
                                        val before = curEditable.substring(0, sStart)
                                        val drop = before.takeLastWhile { it == ' ' }.length.coerceAtMost(4)
                                        if (drop > 0) curEditable.delete(sStart - drop, sStart)
                                    } else {
                                        curEditable.insert(sStart, "    ")
                                    }
                                }
                                return@setOnKeyListener true
                            }
                            if (keyCode == KeyEvent.KEYCODE_ENTER) {
                                val sel = selectionStart
                                val curStr = editableText?.toString() ?: text
                                val lineStart = curStr.lastIndexOf('\n', (sel - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                                val lineText = curStr.substring(lineStart, sel)
                                val trimmed = lineText.trimStart()
                                val indent = lineText.takeWhile { it == ' ' }
                                val listPrefix = when {
                                    trimmed.startsWith("- [ ] ") -> "- [ ] "
                                    trimmed.startsWith("- [x] ", ignoreCase = true) -> "- [ ] "
                                    trimmed.startsWith("[ ] ") -> "[ ] "
                                    trimmed.startsWith("• ") -> "• "
                                    trimmed.startsWith("* ") -> "* "
                                    trimmed.startsWith("- ") -> "- "
                                    else -> {
                                        val numMatch = Regex("""^(\d+)\.\s+""").find(trimmed)
                                        if (numMatch != null) {
                                            val nextNum = (numMatch.groupValues[1].toIntOrNull() ?: 1) + 1
                                            "$nextNum. "
                                        } else null
                                    }
                                }
                                if (listPrefix != null) {
                                    if (trimmed == listPrefix.trimEnd() || trimmed.isEmpty()) {
                                        editableText?.delete(lineStart, sel)
                                        return@setOnKeyListener true
                                    } else {
                                        editableText?.insert(sel, "\n$indent$listPrefix")
                                        return@setOnKeyListener true
                                    }
                                }
                            }
                            false
                        }
                        addTextChangedListener(object : TextWatcher {
                            private var insertedNewlineAt = -1
                            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                                insertedNewlineAt = if (!suppressWatcher && count == 1 && before == 0 && s != null && start in s.indices && s[start] == '\n') start else -1
                            }
                            override fun afterTextChanged(s: Editable?) {
                                if (suppressWatcher) return
                                val nlIdx = insertedNewlineAt
                                insertedNewlineAt = -1
                                if (s != null && nlIdx >= 0 && nlIdx < s.length) {
                                    val prevLineStart = s.lastIndexOf('\n', (nlIdx - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                                    val prevLine = s.substring(prevLineStart, nlIdx)
                                    val trimmed = prevLine.trimStart()
                                    val indent = prevLine.takeWhile { it == ' ' }
                                    val nextPrefix = when {
                                        trimmed.startsWith("- [ ] ") -> "- [ ] "
                                        trimmed.startsWith("- [x] ", ignoreCase = true) -> "- [ ] "
                                        trimmed.startsWith("• ") -> "• "
                                        trimmed.startsWith("* ") -> "* "
                                        trimmed.startsWith("- ") -> "- "
                                        else -> {
                                            val m = Regex("""^(\d+)\.\s+""").find(trimmed)
                                            m?.let { "${(it.groupValues[1].toIntOrNull() ?: 1) + 1}. " }
                                        }
                                    }
                                    if (nextPrefix != null) {
                                        suppressWatcher = true
                                        if (trimmed == nextPrefix.trimEnd()) {
                                            s.delete(prevLineStart, nlIdx + 1)
                                        } else {
                                            s.insert(nlIdx + 1, "$indent$nextPrefix")
                                        }
                                        suppressWatcher = false
                                    }
                                }
                                text = s?.toString() ?: ""
                            }
                        })
                        editTextRef = this
                        setOnClickListener {
                            if (!handwriteMode) showSoftKeyboard(forceIfNoExternal = false)
                        }
                        val openImeIfNeeded = {
                            requestFocus()
                            setSelection(length())
                            if (!handwriteMode && (!hasExternalKeyboard || edit.existing != null)) {
                                keyboardController?.show()
                                val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                            }
                        }
                        post { openImeIfNeeded() }
                        postDelayed({ openImeIfNeeded() }, 140L)
                    }
                },
                update = { et ->
                    et.typeface = style.resolvedTypeface()
                    et.paint.isUnderlineText = style.underline
                    et.setTextSize(TypedValue.COMPLEX_UNIT_PX, (fontSize * zoomScale).coerceIn(13f, 220f))
                    et.setTextColor(textColor)
                    et.gravity = Gravity.TOP or when (style.align) {
                        TextAlign.LEFT -> Gravity.START
                        TextAlign.CENTER -> Gravity.CENTER_HORIZONTAL
                        TextAlign.RIGHT -> Gravity.END
                    }
                    val lineSpacingPageUnits = PageRenderer.templateLineSpacing(page?.paper, page?.lineScale ?: 1f)
                    val targetLineHeightPx = lineSpacingPageUnits * zoomScale
                    val fontMetrics = et.paint.fontMetrics
                    val naturalHeightPx = fontMetrics.descent - fontMetrics.ascent
                    val addSpacingPx = (targetLineHeightPx - naturalHeightPx).coerceAtLeast(0f)
                    if (edit.isFullPage && page?.paper != null && page.paper != com.pronotes.app.data.PaperStyle.BLANK) {
                        et.setLineSpacing(addSpacingPx, 1f)
                    } else {
                        et.setLineSpacing(0f, 1.15f)
                    }
                },
            )

            // Optional transparent ML Kit inline handwriting overlay when user taps "Write"
            if (handwriteMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(frameBlue.copy(alpha = 0.03f))
                        .pointerInput(rawW, rawH) {
                            awaitEachGesture {
                                val pts = mutableListOf<TimedStrokePoint>()
                                convertJob?.cancel()
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull() ?: break
                                    if (ch.pressed) {
                                        pts.add(TimedStrokePoint(ch.position.x, ch.position.y, System.currentTimeMillis()))
                                        activeInkStroke = pts.toList()
                                        ch.consume()
                                    } else {
                                        ch.consume()
                                        break
                                    }
                                }
                                if (pts.size >= 2) {
                                    inkStrokes.add(pts.toList())
                                }
                                activeInkStroke = emptyList()
                                if (inkStrokes.isNotEmpty()) {
                                    convertJob?.cancel()
                                    convertJob = scope.launch {
                                        delay(720L)
                                        flushInlineInk(rawW, rawH)
                                    }
                                }
                            }
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val strokeCol = Color(textColor)
                        fun drawStroke(pts: List<TimedStrokePoint>) {
                            if (pts.size < 2) return
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]
                                    val cur = pts[i]
                                    quadraticTo(prev.x, prev.y, (prev.x + cur.x) * 0.5f, (prev.y + cur.y) * 0.5f)
                                }
                            }
                            drawPath(path, strokeCol, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))
                        }
                        inkStrokes.forEach { drawStroke(it) }
                        drawStroke(activeInkStroke)
                    }
                }
            }
        }

        // 4) 8 crisp square resize handles (4 corners + 4 midpoints) aligned to the box border
        val activeHandles = if (edit.isFullPage) {
            emptyList()
        } else {
            BoxResizeHandle.entries
        }
        val minBoxW = 160f
        val minBoxH = 72f
        activeHandles.forEach { handle ->
            val hx = when (handle) {
                BoxResizeHandle.TL, BoxResizeHandle.L, BoxResizeHandle.BL -> screenLeft
                BoxResizeHandle.T, BoxResizeHandle.B -> screenLeft + rawW * 0.5f
                BoxResizeHandle.TR, BoxResizeHandle.R, BoxResizeHandle.BR -> screenLeft + rawW
            }
            val hy = when (handle) {
                BoxResizeHandle.TL, BoxResizeHandle.T, BoxResizeHandle.TR -> screenTop
                BoxResizeHandle.L, BoxResizeHandle.R -> screenTop + rawH * 0.5f
                BoxResizeHandle.BL, BoxResizeHandle.B, BoxResizeHandle.BR -> screenTop + rawH
            }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (hx - handleTouchPx * 0.5f).roundToInt(),
                            (hy - handleTouchPx * 0.5f).roundToInt(),
                        )
                    }
                    .size(with(density) { handleTouchPx.toDp() })
                    .pointerInput(handle, zoomScale) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val dx = drag.x / zoomScale
                            val dy = drag.y / zoomScale
                            when (handle) {
                                BoxResizeHandle.R -> {
                                    boxW = (boxW + dx).coerceIn(minBoxW, (pageW - boxX - 16f).coerceAtLeast(minBoxW))
                                }
                                BoxResizeHandle.L -> {
                                    val newX = (boxX + dx).coerceIn(16f, (boxX + boxW - minBoxW).coerceAtLeast(16f))
                                    boxW += (boxX - newX)
                                    boxX = newX
                                }
                                BoxResizeHandle.B -> {
                                    boxH = (boxH + dy).coerceIn(minBoxH, (pageH - boxY - 16f).coerceAtLeast(minBoxH))
                                }
                                BoxResizeHandle.T -> {
                                    val newY = (boxY + dy).coerceIn(16f, (boxY + boxH - minBoxH).coerceAtLeast(16f))
                                    boxH += (boxY - newY)
                                    boxY = newY
                                }
                                BoxResizeHandle.BR -> {
                                    boxW = (boxW + dx).coerceIn(minBoxW, (pageW - boxX - 16f).coerceAtLeast(minBoxW))
                                    boxH = (boxH + dy).coerceIn(minBoxH, (pageH - boxY - 16f).coerceAtLeast(minBoxH))
                                }
                                BoxResizeHandle.TR -> {
                                    boxW = (boxW + dx).coerceIn(minBoxW, (pageW - boxX - 16f).coerceAtLeast(minBoxW))
                                    val newY = (boxY + dy).coerceIn(16f, (boxY + boxH - minBoxH).coerceAtLeast(16f))
                                    boxH += (boxY - newY)
                                    boxY = newY
                                }
                                BoxResizeHandle.BL -> {
                                    val newX = (boxX + dx).coerceIn(16f, (boxX + boxW - minBoxW).coerceAtLeast(16f))
                                    boxW += (boxX - newX)
                                    boxX = newX
                                    boxH = (boxH + dy).coerceIn(minBoxH, (pageH - boxY - 16f).coerceAtLeast(minBoxH))
                                }
                                BoxResizeHandle.TL -> {
                                    val newX = (boxX + dx).coerceIn(16f, (boxX + boxW - minBoxW).coerceAtLeast(16f))
                                    boxW += (boxX - newX)
                                    boxX = newX
                                    val newY = (boxY + dy).coerceIn(16f, (boxY + boxH - minBoxH).coerceAtLeast(16f))
                                    boxH += (boxY - newY)
                                    boxY = newY
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(handleSizeDp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                        .border(1.5.dp, frameBlue, RoundedCornerShape(2.dp)),
                )
            }
            @Suppress("UNUSED_VARIABLE")
            val unusedHalf = handleHalfPx
        }

        // 5) Slim keyboard-docked formatting bar (inside imePadding, rides smoothly above keyboard)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (candidates.isNotEmpty() || spellSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(barBg)
                        .border(1.dp, barBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (spellSuggestions.isNotEmpty()) {
                        Text(
                            "Spell:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ProButtonPalette.Emerald,
                        )
                        spellSuggestions.forEach { fix ->
                            AppChip(
                                selected = false,
                                onClick = { replaceLastWord(fix) },
                                label = fix,
                            )
                        }
                    }
                    candidates.forEachIndexed { idx, word ->
                        AppChip(
                            selected = idx == 0,
                            onClick = { replaceLastCandidate(word) },
                            label = word,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(barBg)
                    .border(1.dp, barBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Toggle between Keyboard & transparent inline ML Kit Stylus Handwriting capture
                    AppPill(
                        selected = handwriteMode,
                        tint = frameBlue,
                        onClick = {
                            handwriteMode = !handwriteMode
                            if (handwriteMode) {
                                hideSoftKeyboard()
                            } else {
                                if (inkStrokes.isNotEmpty()) flushInlineInk(rawW, rawH)
                                showSoftKeyboard()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            if (handwriteMode) Icons.Outlined.Keyboard else Icons.Outlined.Edit,
                            contentDescription = if (handwriteMode) "Switch to keyboard" else "Write with stylus",
                            modifier = Modifier.size(15.dp),
                            tint = if (handwriteMode) Color.White else barFg,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (handwriteMode) "Keyboard" else "Write",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (handwriteMode) Color.White else barFg,
                        )
                    }

                    // Quick structured text blocks
                    InlineFmtChip("H1", false, barFg) { insertPrefixAtCursorLine("# ") }
                    InlineFmtChip("H2", false, barFg) { insertPrefixAtCursorLine("## ") }
                    InlineFmtChip("•", false, barFg) { insertPrefixAtCursorLine("• ") }
                    InlineFmtChip("☐", false, barFg) { insertPrefixAtCursorLine("☐ ") }
                    InlineFmtChip("1.", false, barFg) { insertPrefixAtCursorLine("1. ") }

                    Box(Modifier.width(1.dp).height(18.dp).background(barBorder))

                    // Bold / Italic / Underline
                    InlineFmtIcon(Icons.Outlined.FormatBold, style.bold, "Bold", barFg) {
                        style = style.copy(bold = !style.bold)
                    }
                    InlineFmtIcon(Icons.Outlined.FormatItalic, style.italic, "Italic", barFg) {
                        style = style.copy(italic = !style.italic)
                    }
                    InlineFmtIcon(Icons.Outlined.FormatUnderlined, style.underline, "Underline", barFg) {
                        style = style.copy(underline = !style.underline)
                    }

                    // Alignment cycle
                    val alignIcon = when (style.align) {
                        TextAlign.LEFT -> Icons.AutoMirrored.Outlined.FormatAlignLeft
                        TextAlign.CENTER -> Icons.Outlined.FormatAlignCenter
                        TextAlign.RIGHT -> Icons.AutoMirrored.Outlined.FormatAlignRight
                    }
                    InlineFmtIcon(alignIcon, false, "Alignment", barFg) {
                        val nextAlign = when (style.align) {
                            TextAlign.LEFT -> TextAlign.CENTER
                            TextAlign.CENTER -> TextAlign.RIGHT
                            TextAlign.RIGHT -> TextAlign.LEFT
                        }
                        style = style.copy(align = nextAlign)
                    }

                    // Visual Font Studio picker (built-in + custom imported fonts)
                    var showFontStudio by remember { mutableStateOf(false) }
                    val fontChipLabel = remember(style.font, style.customFontPath) {
                        if (style.customFontPath.isNotBlank()) {
                            java.io.File(style.customFontPath).nameWithoutExtension.replace('_', ' ').take(14)
                        } else style.font.label
                    }
                    InlineFmtChip(fontChipLabel, showFontStudio || style.customFontPath.isNotBlank(), barFg) {
                        hideSoftKeyboard()
                        showFontStudio = true
                    }

                    // Size stepper
                    InlineFmtChip("A−", false, barFg) { fontSize = (fontSize - 3f).coerceAtLeast(16f) }
                    Text(
                        "${fontSize.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = barFg.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    InlineFmtChip("A+", false, barFg) { fontSize = (fontSize + 3f).coerceAtMost(120f) }

                    // Train personal handwriting library
                    InlineFmtChip("Train", false, barFg) {
                        hideSoftKeyboard()
                        showHandwritingStudio = true
                    }

                    // Circular colour dot
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { showColorPicker = true }
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(textColor))
                            .border(1.4.dp, barFg.copy(alpha = 0.35f), CircleShape),
                    )

                    if (showFontStudio) {
                        EditorFontStudioDialog(
                            selectedFont = style.font,
                            selectedCustomPath = style.customFontPath,
                            onSelectFont = { picked ->
                                style = style.copy(font = picked, customFontPath = "")
                            },
                            onSelectCustomPath = { path ->
                                style = style.copy(customFontPath = path)
                            },
                            onDismiss = { showFontStudio = false },
                        )
                    }
                }

                // Convert typed text into Personal Handwriting Ink strokes
                AppPill(
                    selected = text.isNotBlank(),
                    tint = ProButtonPalette.Emerald,
                    onClick = { commitAsHandwriting() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        "My Ink",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (text.isNotBlank()) Color.White else barFg,
                    )
                }

                // Commit / Done button
                AppPill(
                    selected = true,
                    tint = frameBlue,
                    onClick = { commitAndClose() },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        "Done",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }

    if (showColorPicker) {
        ColorEditorDialog(
            initial = textColor,
            presets = PenPalette,
            recent = vm.recentColors(),
            onDismiss = { showColorPicker = false },
        ) { c ->
            textColor = c
            vm.pushRecent(c)
            showColorPicker = false
        }
    }

    if (showHandwritingStudio) {
        HandwritingStudioDialog(onDismiss = { showHandwritingStudio = false })
    }
}

@Composable
private fun InlineFmtChip(
    label: String,
    active: Boolean,
    fg: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 30.dp, minHeight = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ProButtonPalette.ElectricBlue.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (active) ProButtonPalette.ElectricBlue else fg,
        )
    }
}

@Composable
private fun InlineFmtIcon(
    icon: ImageVector,
    active: Boolean,
    description: String,
    fg: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ProButtonPalette.ElectricBlue.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(17.dp),
            tint = if (active) ProButtonPalette.ElectricBlue else fg,
        )
    }
}

/**
 * Notion-style direct-on-page inline sticky note editor.
 * Positions a tactile card directly over the sticky note on paper with live soft/physical keyboard
 * typing, checklist auto-continuation (- [ ] ), preset picker, paper styles (plain, lined, grid, dotted),
 * color palette, and smooth switching between typing and stylus handwriting.
 */
@Composable
internal fun InlineStickyNoteEditor(
    vm: EditorViewModel,
    edit: EditorViewModel.StickyEdit,
    canvas: NoteCanvasView?,
    areaSize: IntSize,
    darkUi: Boolean,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val item = edit.item
    var handwritingMode by remember(edit.item.id) { mutableStateOf(false) }
    var showStyleTray by remember(edit.item.id) { mutableStateOf(false) }
    var stickyPages by remember(edit.item.id) { mutableStateOf(item.resolvedPages()) }
    var stickyPageIdx by remember(edit.item.id) { mutableIntStateOf(item.activePageIndex()) }
    var text by remember(edit.item.id) { mutableStateOf(stickyPages.getOrElse(stickyPageIdx) { item.text }) }
    var title by remember(edit.item.id) { mutableStateOf(item.title) }
    var color by remember(edit.item.id) { mutableIntStateOf(item.color) }
    var fontSize by remember(edit.item.id) { mutableFloatStateOf(item.fontSize) }
    var font by remember(edit.item.id) { mutableStateOf(item.font) }
    var style by remember(edit.item.id) { mutableStateOf(item.style.ifBlank { "classic" }) }
    var pinned by remember(edit.item.id) { mutableStateOf(item.pinned) }
    var collapsed by remember(edit.item.id) { mutableStateOf(item.collapsed) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }
    var editTextRef by remember { mutableStateOf<EditText?>(null) }
    var suppressWatcher by remember { mutableStateOf(false) }

    val settingsStore = com.pronotes.app.data.SettingsStore.get(context)
    val autoPaginate = vm.settingsFlow.value.stickyAutoPaginate
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val hasExternalKeyboard = remember(context) {
        val cfg = context.resources.configuration
        cfg.keyboard != Configuration.KEYBOARD_NOKEYS &&
            cfg.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    }

    // Keep local pages synchronized when drawing/auto-handwriting appends externally in handwritingMode
    LaunchedEffect(item.pages, item.currentPage, item.text, handwritingMode) {
        if (handwritingMode) {
            val fresh = item.resolvedPages()
            val idx = item.activePageIndex()
            stickyPages = fresh
            stickyPageIdx = idx
            text = fresh.getOrElse(idx) { item.text }
        }
    }

    fun currentPagesSnapshot(): Pair<List<String>, Int> {
        val live = editTextRef?.text?.toString() ?: text
        val updated = stickyPages.toMutableList()
        val safeIdx = stickyPageIdx.coerceIn(0, (updated.size - 1).coerceAtLeast(0))
        if (updated.isEmpty()) updated += live else updated[safeIdx] = live
        return updated to safeIdx
    }

    fun switchStickyPage(targetIdx: Int) {
        val (snap, curIdx) = currentPagesSnapshot()
        val nextIdx = targetIdx.coerceIn(0, (snap.size - 1).coerceAtLeast(0))
        stickyPages = snap
        if (nextIdx == curIdx && snap.getOrNull(nextIdx) == text) return
        stickyPageIdx = nextIdx
        val nextText = snap.getOrElse(nextIdx) { "" }
        text = nextText
        vm.saveStickyLive(
            text = snap.getOrElse(nextIdx) { "" },
            color = color,
            fontSize = fontSize,
            font = font,
            collapsed = collapsed,
            pinned = pinned,
            title = title,
            style = style,
            pagesList = snap,
            currentPageIndex = nextIdx,
        )
    }

    fun addStickyPageAndSwitch() {
        val (snap, _) = currentPagesSnapshot()
        val expanded = snap + ""
        val nextIdx = expanded.lastIndex
        stickyPages = expanded
        stickyPageIdx = nextIdx
        text = ""
        vm.saveStickyLive(
            text = "",
            color = color,
            fontSize = fontSize,
            font = font,
            collapsed = collapsed,
            pinned = pinned,
            title = title,
            style = style,
            pagesList = expanded,
            currentPageIndex = nextIdx,
        )
    }

    fun splitOverflowIntoPages() {
        val (snap, curIdx) = currentPagesSnapshot()
        val combined = snap.joinToString("\n\n").trim()
        val split = StickyPagination.paginateText(combined, item.w, item.h, fontSize, font)
        val nextIdx = curIdx.coerceIn(0, (split.size - 1).coerceAtLeast(0))
        stickyPages = split
        stickyPageIdx = nextIdx
        text = split.getOrElse(nextIdx) { "" }
        vm.showHint("Auto-arranged into ${split.size} sticky page${if (split.size == 1) "" else "s"}")
    }

    fun mergeAllStickyPages() {
        if (stickyPages.size <= 1) return
        val (snap, _) = currentPagesSnapshot()
        val merged = snap.filter { it.isNotBlank() }.joinToString("\n\n")
        stickyPages = listOf(merged)
        stickyPageIdx = 0
        text = merged
        vm.showHint("Merged into 1 page")
    }

    fun deleteCurrentStickyPage() {
        if (stickyPages.size <= 1) return
        val updated = stickyPages.toMutableList()
        val removeAt = stickyPageIdx.coerceIn(0, updated.lastIndex)
        updated.removeAt(removeAt)
        val nextIdx = removeAt.coerceIn(0, updated.lastIndex)
        stickyPages = updated
        stickyPageIdx = nextIdx
        text = updated.getOrElse(nextIdx) { "" }
    }

    fun hideStickyKeyboard() {
        keyboardController?.hide()
        val et = editTextRef ?: return
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(et.windowToken, 0)
    }

    fun commitAndClose() {
        hideStickyKeyboard()
        val (snap, curIdx) = currentPagesSnapshot()
        val liveText = snap.getOrElse(curIdx) { text }
        vm.stickyColor = color
        vm.commitSticky(
            text = liveText,
            color = color,
            fontSize = fontSize,
            font = font,
            collapsed = collapsed,
            pinned = pinned,
            title = title,
            style = style,
            pagesList = snap,
            currentPageIndex = curIdx,
        )
    }

    BackHandler {
        commitAndClose()
    }

    androidx.compose.runtime.LaunchedEffect(handwritingMode) {
        if (handwritingMode && vm.tool == Tool.STICKY) {
            vm.tool = Tool.PEN
        }
    }
    androidx.compose.runtime.SideEffect {
        canvas?.editingStickyItemId = if (handwritingMode) null else item.id
        canvas?.refresh()
    }
    if (handwritingMode) {
        Box(Modifier.fillMaxSize()) {
            AppSurface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                role = SurfaceRole.Popover,
                shadowElevation = 8.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Clear 2-mode pill so switching between Typing and Drawing on sticky is effortless
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { handwritingMode = false }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.Keyboard, contentDescription = null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ProButtonPalette.ElectricBlue)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, Modifier.size(14.dp), tint = Color.White)
                                Text("Draw", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                    // Quick multi-page navigation & +Page in handwriting mode
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = { switchStickyPage(stickyPageIdx - 1) },
                            enabled = stickyPageIdx > 0,
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                Icons.Filled.ChevronLeft,
                                contentDescription = "Previous sticky page",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (stickyPageIdx > 0) 0.9f else 0.3f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            "${stickyPageIdx + 1}/${stickyPages.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(
                            onClick = { switchStickyPage(stickyPageIdx + 1) },
                            enabled = stickyPageIdx < stickyPages.lastIndex,
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = "Next sticky page",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (stickyPageIdx < stickyPages.lastIndex) 0.9f else 0.3f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ProButtonPalette.ElectricBlue.copy(alpha = 0.16f))
                                .clickable { addStickyPageAndSwitch() }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text("+Page", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = ProButtonPalette.ElectricBlue)
                        }
                    }
                    AppPill(
                        selected = true,
                        tint = ProButtonPalette.Emerald,
                        onClick = { commitAndClose() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Done", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        return
    }
    val zoomScale = (canvas?.currentZoomScale() ?: 1f).coerceIn(0.3f, 4f)
    val mappedRect = remember(canvas, edit.page, item.x, item.y, item.w, item.h, areaSize) {
        canvas?.pageToScreen(edit.page, item.raw)
    }

    val availW = areaSize.width.toFloat().coerceAtLeast(280f)
    val availH = areaSize.height.toFloat().coerceAtLeast(220f)

    val maxCardW = (availW - with(density) { 24.dp.toPx() }).coerceAtLeast(1f)
    val cardW = (mappedRect?.width() ?: (item.w * zoomScale)).coerceIn(minOf(with(density) { 350.dp.toPx() }, maxCardW), maxCardW)
    val maxCardH = (availH - with(density) { 32.dp.toPx() }).coerceAtLeast(1f)
    val cardH = (mappedRect?.height() ?: (item.h * zoomScale)).coerceIn(minOf(with(density) { 310.dp.toPx() }, maxCardH), maxCardH)
    val screenLeft = (mappedRect?.left ?: ((availW - cardW) * 0.5f)).coerceIn(with(density) { 12.dp.toPx() }, (availW - cardW - with(density) { 12.dp.toPx() }).coerceAtLeast(with(density) { 12.dp.toPx() }))
    val screenTop = (mappedRect?.top ?: ((availH - cardH) * 0.35f)).coerceIn(with(density) { 12.dp.toPx() }, (availH - cardH - with(density) { 12.dp.toPx() }).coerceAtLeast(with(density) { 12.dp.toPx() }))

    val cardWDp = with(density) { cardW.toDp() }
    val cardHDp = with(density) { cardH.toDp() }

    val lum = android.graphics.Color.luminance(color)
    val isTranslucent = style == "outline" || style == "tinted" || style == "glass"
    val fgColor = if (isTranslucent) {
        if (darkUi) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    } else {
        if (lum < 0.38f) Color.White else Color(0xFF1E293B)
    }
    val fgMuted = fgColor.copy(alpha = 0.65f)

    Box(Modifier.fillMaxSize()) {
        // Tapping outside commits cleanly
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(edit) {
                    detectTapGestures { commitAndClose() }
                },
        )

        // Clean, intuitive inline sticky card — obvious Type|Draw toggle, labeled Style/Fold/Done, animated Style tray & multi-page controls
        Column(
            modifier = Modifier
                .offset { IntOffset(screenLeft.roundToInt(), screenTop.roundToInt()) }
                .size(cardWDp, cardHDp)
                .shadow(14.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when (style) {
                        "tinted", "glass" -> Color(color).copy(alpha = 0.72f)
                        "outline" -> if (darkUi) Color(0xF21E222B) else Color(0xFCFFFFFF)
                        else -> Color(color)
                    },
                )
                .then(
                    if (style == "outline") Modifier.border(2.5.dp, Color(color), RoundedCornerShape(14.dp))
                    else Modifier.border(1.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                )
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                ) {},
        ) {
            // Clear, easy-to-understand header bar: Title + [Type | Draw] + Style + Done
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = if (lum < 0.38f) 0.16f else 0.055f))
                    .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    if (title.isBlank()) {
                        Text(
                            "Note title…",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = fgMuted,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it.take(40) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = fgColor,
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(fgColor),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // Clear 2-option Type | Draw segmented pill
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.08f))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(fgColor.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text("Type", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val (snap, curIdx) = currentPagesSnapshot()
                                stickyPages = snap
                                val live = snap.getOrElse(curIdx) { text }
                                text = live
                                vm.saveStickyLive(
                                    text = live,
                                    color = color,
                                    fontSize = fontSize,
                                    font = font,
                                    collapsed = collapsed,
                                    pinned = pinned,
                                    title = title,
                                    style = style,
                                    pagesList = snap,
                                    currentPageIndex = curIdx,
                                )
                                handwritingMode = true
                                keyboardController?.hide()
                                vm.tool = Tool.PEN
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text("Draw", style = MaterialTheme.typography.labelSmall, color = fgMuted, fontWeight = FontWeight.SemiBold)
                    }
                }
                // Compact Style icon-pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showStyleTray) ProButtonPalette.ElectricBlue else Color.Black.copy(alpha = 0.08f))
                        .clickable { showStyleTray = !showStyleTray }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Palette,
                        contentDescription = "Sticky style & options",
                        tint = if (showStyleTray) Color.White else fgColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
                // Clear Done pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ProButtonPalette.ElectricBlue)
                        .clickable { commitAndClose() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Done", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Smoothly animated Style & Actions tray (clear labeled controls so nothing is cryptic)
            androidx.compose.animation.AnimatedVisibility(
                visible = showStyleTray,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = if (lum < 0.38f) 0.14f else 0.04f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Row 1: Colors & Paper Template
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StickyColors.forEach { c ->
                            val sel = color == c
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        width = if (sel) 2.2.dp else 1.dp,
                                        color = if (sel) fgColor else Color.Black.copy(alpha = 0.22f),
                                        shape = CircleShape,
                                    )
                                    .clickable { color = c },
                            )
                        }
                        Box(Modifier.width(1.dp).height(16.dp).background(fgColor.copy(alpha = 0.18f)))
                        listOf("classic" to "Plain", "lined" to "Lined", "grid" to "Grid", "dotted" to "Dots").forEach { (key, label) ->
                            val sel = style == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (sel) fgColor.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.05f))
                                    .clickable { style = key }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    // Row 2: Text size, Checklist, Pagination tools, Voice Memos, Fold, Pin, Copy, Delete
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable { fontSize = (fontSize - 2f).coerceAtLeast(10f) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("A−", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable { fontSize = (fontSize + 2f).coerceAtMost(64f) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("A+", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable {
                                    fontSize = StickyPagination.adaptiveFontSize(text, item.w, item.h, 36f, font)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Auto-Fit", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable {
                                    val et = editTextRef
                                    val cur = et?.text?.toString() ?: text
                                    val pos = (et?.selectionStart ?: cur.length).coerceIn(0, cur.length)
                                    val prefix = if (pos > 0 && cur[pos - 1] != '\n') "\n- [ ] " else "- [ ] "
                                    if (et != null) et.editableText?.insert(pos, prefix)
                                    else text = cur.substring(0, pos) + prefix + cur.substring(pos)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Outlined.CheckBox, null, Modifier.size(13.dp), tint = fgColor)
                            Text("+ Task", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable { splitOverflowIntoPages() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Outlined.ViewCarousel, null, Modifier.size(13.dp), tint = fgColor)
                            Text("Split pages", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (autoPaginate) ProButtonPalette.ElectricBlue.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.07f))
                                .clickable { settingsStore.update { it.copy(stickyAutoPaginate = !autoPaginate) } }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                if (autoPaginate) "Auto-split: On" else "Auto-split",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoPaginate) ProButtonPalette.ElectricBlue else fgColor,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable {
                                    commitAndClose()
                                    vm.showVoiceMemosDialog = true
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Outlined.Mic, null, Modifier.size(13.dp), tint = fgColor)
                            Text("Voice", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable {
                                    collapsed = true
                                    commitAndClose()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Outlined.UnfoldLess, null, Modifier.size(13.dp), tint = fgColor)
                            Text("Fold", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (pinned) Color(0x38D95926) else Color.Black.copy(alpha = 0.07f))
                                .clickable { pinned = !pinned }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                if (pinned) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                null,
                                Modifier.size(13.dp),
                                tint = if (pinned) Color(0xFFC2410C) else fgColor,
                            )
                            Text(
                                if (pinned) "Pinned" else "Pin",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pinned) Color(0xFFC2410C) else fgColor,
                                fontWeight = if (pinned) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.07f))
                                .clickable {
                                    val (snap, curIdx) = currentPagesSnapshot()
                                    val live = snap.getOrElse(curIdx) { text }
                                    vm.saveStickyLive(live, color, fontSize, font, collapsed, pinned, title, style, pagesList = snap, currentPageIndex = curIdx)
                                    vm.duplicateSticky()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, null, Modifier.size(13.dp), tint = fgColor)
                            Text("Copy", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0x1ADC2626))
                                .clickable { vm.deleteSticky() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(13.dp), tint = Color(0xFFDC2626))
                            Text("Delete", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Spacious Card Body: Direct multiline AndroidView EditText with comfortable density & smooth scrolling
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        EditText(ctx).apply {
                            background = null
                            setPadding(0, 0, 0, 0)
                            gravity = Gravity.TOP or Gravity.START
                            inputType = InputType.TYPE_CLASS_TEXT or
                                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                            isSingleLine = false
                            isFocusable = true
                            isFocusableInTouchMode = true
                            if (Build.VERSION.SDK_INT >= 34) Api34EditTextHelper.enableAutoHandwriting(this)
                            isCursorVisible = true
                            isVerticalScrollBarEnabled = true
                            hint = "Write your note…"
                            setHintTextColor(if (lum < 0.38f) 0x88FFFFFF.toInt() else 0x55475569)
                            if (Build.VERSION.SDK_INT >= 29) {
                                val cursorW = (2f * ctx.resources.displayMetrics.density).roundToInt().coerceAtLeast(3)
                                Api29EditTextHelper.setCursor(
                                    this,
                                    cursorW,
                                    if (lum < 0.38f) android.graphics.Color.WHITE else 0xFF3D6CF4.toInt(),
                                )
                            }
                            setText(text)
                            setSelection(text.length)
                            setOnKeyListener { _, keyCode, event ->
                                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                                if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
                                    commitAndClose()
                                    return@setOnKeyListener true
                                }
                                if (keyCode == KeyEvent.KEYCODE_TAB) {
                                    val selStart = selectionStart
                                    val curEditable = editableText
                                    if (curEditable != null) {
                                        if (event.isShiftPressed) {
                                            val before = curEditable.substring(0, selStart)
                                            val drop = before.takeLastWhile { it == ' ' }.length.coerceAtMost(4)
                                            if (drop > 0) curEditable.delete(selStart - drop, selStart)
                                        } else {
                                            curEditable.insert(selStart, "    ")
                                        }
                                    }
                                    return@setOnKeyListener true
                                }
                                if (keyCode == KeyEvent.KEYCODE_ENTER) {
                                    val sel = selectionStart
                                    val curStr = editableText?.toString() ?: text
                                    val lineStart = curStr.lastIndexOf('\n', (sel - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                                    val lineText = curStr.substring(lineStart, sel)
                                    val trimmed = lineText.trimStart()
                                    val indent = lineText.takeWhile { it == ' ' }
                                    val listPrefix = when {
                                        trimmed.startsWith("- [ ] ") -> "- [ ] "
                                        trimmed.startsWith("- [x] ", ignoreCase = true) -> "- [ ] "
                                        trimmed.startsWith("[ ] ") -> "[ ] "
                                        trimmed.startsWith("• ") -> "• "
                                        trimmed.startsWith("* ") -> "* "
                                        trimmed.startsWith("- ") -> "- "
                                        else -> {
                                            val numMatch = Regex("""^(\d+)\.\s+""").find(trimmed)
                                            if (numMatch != null) {
                                                val nextNum = (numMatch.groupValues[1].toIntOrNull() ?: 1) + 1
                                                "$nextNum. "
                                            } else null
                                        }
                                    }
                                    if (listPrefix != null) {
                                        if (trimmed == listPrefix.trimEnd() || trimmed.isEmpty()) {
                                            editableText?.delete(lineStart, sel)
                                            return@setOnKeyListener true
                                        } else {
                                            editableText?.insert(sel, "\n$indent$listPrefix")
                                            return@setOnKeyListener true
                                        }
                                    }
                                }
                                false
                            }
                            addTextChangedListener(object : TextWatcher {
                                private var insertedNewlineAt = -1
                                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                                    insertedNewlineAt = if (!suppressWatcher && count == 1 && before == 0 && s != null && start in s.indices && s[start] == '\n') start else -1
                                }
                                override fun afterTextChanged(s: Editable?) {
                                    if (suppressWatcher) return
                                    val nlIdx = insertedNewlineAt
                                    insertedNewlineAt = -1
                                    if (s != null && nlIdx >= 0 && nlIdx < s.length) {
                                        val prevLineStart = s.lastIndexOf('\n', (nlIdx - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                                        val prevLine = s.substring(prevLineStart, nlIdx)
                                        val trimmed = prevLine.trimStart()
                                        val indent = prevLine.takeWhile { it == ' ' }
                                        val nextPrefix = when {
                                            trimmed.startsWith("- [ ] ") -> "- [ ] "
                                            trimmed.startsWith("- [x] ", ignoreCase = true) -> "- [ ] "
                                            trimmed.startsWith("• ") -> "• "
                                            trimmed.startsWith("* ") -> "* "
                                            trimmed.startsWith("- ") -> "- "
                                            else -> {
                                                val m = Regex("""^(\d+)\.\s+""").find(trimmed)
                                                m?.let { "${(it.groupValues[1].toIntOrNull() ?: 1) + 1}. " }
                                            }
                                        }
                                        if (nextPrefix != null) {
                                            suppressWatcher = true
                                            if (trimmed == nextPrefix.trimEnd()) {
                                                s.delete(prevLineStart, nlIdx + 1)
                                            } else {
                                                s.insert(nlIdx + 1, "$indent$nextPrefix")
                                            }
                                            suppressWatcher = false
                                        }
                                    }
                                    val newText = s?.toString() ?: ""
                                    val curList = stickyPages.toMutableList()
                                    val idx = stickyPageIdx.coerceIn(0, (curList.size - 1).coerceAtLeast(0))
                                    if (autoPaginate && newText.length >= 48) {
                                        val cursor = (selectionStart).coerceIn(0, newText.length)
                                        val res = StickyPagination.paginateWithCursor(
                                            fullText = newText,
                                            cursorOffset = cursor,
                                            stickyW = item.w,
                                            stickyH = item.h,
                                            fontSize = fontSize,
                                            font = font,
                                        )
                                        if (res.pages.size > 1) {
                                            val before = if (idx > 0) curList.subList(0, idx) else emptyList()
                                            val after = if (idx + 1 < curList.size) curList.subList(idx + 1, curList.size) else emptyList()
                                            val nextPages = before + res.pages + after
                                            val nextPageIdx = (idx + res.pageIndex).coerceIn(0, nextPages.lastIndex)
                                            val nextPageText = nextPages[nextPageIdx]
                                            val nextCursor = res.cursorInPage.coerceIn(0, nextPageText.length)
                                            stickyPages = nextPages
                                            stickyPageIdx = nextPageIdx
                                            text = nextPageText
                                            suppressWatcher = true
                                            setText(nextPageText)
                                            setSelection(nextCursor)
                                            suppressWatcher = false
                                            return
                                        }
                                    }
                                    text = newText
                                    if (curList.isEmpty()) curList += newText else curList[idx] = newText
                                    stickyPages = curList
                                }
                            })
                            editTextRef = this
                            val openIme = {
                                requestFocus()
                                setSelection(length())
                                if (!hasExternalKeyboard) {
                                    keyboardController?.show()
                                    val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                    imm?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                                }
                            }
                            post { openIme() }
                            postDelayed({ openIme() }, 100L)
                        }
                    },
                    update = { et ->
                        et.typeface = when (font.uppercase()) {
                            "SERIF" -> android.graphics.Typeface.SERIF
                            "MONO" -> android.graphics.Typeface.MONOSPACE
                            "HAND" -> android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL)
                            else -> android.graphics.Typeface.SANS_SERIF
                        }
                        val adaptedPx = StickyPagination.adaptiveFontSize(text, item.w, item.h, fontSize, font)
                        et.setTextSize(TypedValue.COMPLEX_UNIT_PX, (adaptedPx * zoomScale).coerceIn(11f, 96f))
                        et.setTextColor(if (lum < 0.38f) android.graphics.Color.WHITE else 0xFF1E293B.toInt())
                        et.setLineSpacing(0f, 1.12f)
                        if (et.text?.toString() != text) {
                            suppressWatcher = true
                            et.setText(text)
                            et.setSelection(text.length.coerceAtLeast(0))
                            suppressWatcher = false
                        }
                    },
                )
            }

            // Compact Multi-Page Footer Strip: < Page 1 / N ••• > Merge | Del | +Page
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = if (lum < 0.38f) 0.14f else 0.045f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = { switchStickyPage(stickyPageIdx - 1) },
                    enabled = stickyPageIdx > 0,
                    modifier = Modifier.size(26.dp),
                ) {
                    Icon(
                        Icons.Filled.ChevronLeft,
                        contentDescription = "Previous page",
                        tint = fgColor.copy(alpha = if (stickyPageIdx > 0) 0.9f else 0.3f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    "${stickyPageIdx + 1}/${stickyPages.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor,
                    fontWeight = FontWeight.SemiBold,
                )
                if (stickyPages.size in 2..6) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    ) {
                        repeat(stickyPages.size) { dotIdx ->
                            Box(
                                modifier = Modifier
                                    .size(if (dotIdx == stickyPageIdx) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(fgColor.copy(alpha = if (dotIdx == stickyPageIdx) 0.92f else 0.30f))
                                    .clickable { switchStickyPage(dotIdx) },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { switchStickyPage(stickyPageIdx + 1) },
                    enabled = stickyPageIdx < stickyPages.lastIndex,
                    modifier = Modifier.size(26.dp),
                ) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = "Next page",
                        tint = fgColor.copy(alpha = if (stickyPageIdx < stickyPages.lastIndex) 0.9f else 0.3f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (stickyPages.size > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(fgColor.copy(alpha = 0.09f))
                            .clickable { mergeAllStickyPages() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        Text("Merge", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x1ADC2626))
                            .clickable { deleteCurrentStickyPage() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        Text("Del", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626), fontWeight = FontWeight.Medium)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(fgColor.copy(alpha = 0.13f))
                        .clickable { addStickyPageAndSwitch() }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text("+ Page", style = MaterialTheme.typography.labelSmall, color = fgColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Save preset dialog
        if (showSavePresetDialog) {
            AppDialog(
                onDismissRequest = { showSavePresetDialog = false },
                title = { Text("Save Sticky Preset") },
                text = {
                    OutlinedTextField(
                        value = newPresetName,
                        onValueChange = { newPresetName = it.take(32) },
                        label = { Text("Preset Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val cleanName = newPresetName.trim().ifBlank { "Custom Style" }
                        val preset = com.pronotes.app.data.StickyPreset(
                            id = "p_${System.currentTimeMillis()}",
                            name = cleanName,
                            color = color,
                            style = style,
                            paperStyle = style,
                            font = font,
                            fontSize = fontSize,
                            cornerRadius = 18f,
                            pinned = pinned,
                        )
                        settingsStore.saveStickyPreset(preset)
                        showSavePresetDialog = false
                    }) {
                        Text("Save Preset")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel") }
                },
            )
        }
    }
}

private enum class PomodoroPhase(
    val label: String,
    val shortLabel: String,
    val accent: Color,
    val defaultMinutes: Int,
) {
    FOCUS("Focus", "Focus", ProButtonPalette.ElectricBlue, 25),
    SHORT_BREAK("Short Break", "Break", ProButtonPalette.Emerald, 5),
    LONG_BREAK("Long Break", "Long", ProButtonPalette.Violet, 15),
    STOPWATCH("Stopwatch", "Study", ProButtonPalette.VibrantOrange, 0),
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun StudyTimer(
    vm: EditorViewModel,
    settings: AppSettings,
    area: IntSize,
) {
    val context = LocalContext.current
    val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
    val perfMode = com.pronotes.app.ui.LocalPerformanceMode.current
    val motionStyle = com.pronotes.app.ui.LocalMotionStyle.current

    var running by remember { mutableStateOf(settings.studyAutoStart) }
    var phase by remember { mutableStateOf(PomodoroPhase.FOCUS) }
    var focusMinutes by remember(settings.pomodoroMinutes) {
        mutableIntStateOf(settings.pomodoroMinutes.coerceIn(5, 90))
    }
    var shortBreakMinutes by remember { mutableIntStateOf(5) }
    var longBreakMinutes by remember { mutableIntStateOf(15) }
    var completedCycles by remember { mutableIntStateOf(0) }
    var session by remember { mutableStateOf(0L) }
    var unsaved by remember { mutableStateOf(0L) }

    fun phaseTotalMs(p: PomodoroPhase = phase): Long = when (p) {
        PomodoroPhase.FOCUS -> focusMinutes * 60_000L
        PomodoroPhase.SHORT_BREAK -> shortBreakMinutes * 60_000L
        PomodoroPhase.LONG_BREAK -> longBreakMinutes * 60_000L
        PomodoroPhase.STOPWATCH -> 0L
    }

    var pomoRemMs by remember(settings.pomodoroMinutes) { mutableStateOf(focusMinutes * 60_000L) }
    var studioOpen by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(true) }
    var idle by remember { mutableStateOf(false) }
    var pos by remember { mutableStateOf(vm.timerPos()) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var pill by remember { mutableStateOf(IntSize.Zero) }
    val owner = LocalLifecycleOwner.current

    val pomoMode = phase != PomodoroPhase.STOPWATCH

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && running) {
            StudyTimerLiveAlert.startOrUpdate(context, vm.title, pomoMode, session, pomoRemMs)
        }
    }

    fun switchPhase(next: PomodoroPhase, autoStart: Boolean = false) {
        phase = next
        if (next != PomodoroPhase.STOPWATCH) {
            pomoRemMs = phaseTotalMs(next)
        }
        running = autoStart
    }

    fun nearestSmartAnchor(targetX: Float, targetY: Float): Pair<Float, Float> {
        val isFixed = settings.toolbarStyle == com.pronotes.app.data.ToolbarStyle.FIXED_BAR
        val safeTop = if (isFixed && settings.toolbarDock == com.pronotes.app.data.ToolbarDock.TOP) 0.14f else 0.06f
        val safeBottom = if (isFixed && settings.toolbarDock == com.pronotes.app.data.ToolbarDock.BOTTOM) 0.86f else 0.94f
        val safeLeft = if (isFixed && settings.toolbarDock == com.pronotes.app.data.ToolbarDock.LEFT) 0.14f else 0.07f
        val safeRight = if (isFixed && settings.toolbarDock == com.pronotes.app.data.ToolbarDock.RIGHT) 0.86f else 0.93f
        val anchors = listOf(
            safeLeft to safeTop,
            0.50f to safeTop,
            safeRight to safeTop,
            safeLeft to safeBottom,
            0.50f to safeBottom,
            safeRight to safeBottom,
        )
        return anchors.minByOrNull { (ax, ay) -> kotlin.math.hypot(ax - targetX, ay - targetY) } ?: (safeRight to safeBottom)
    }

    LaunchedEffect(settings.toolbarDock, settings.toolbarStyle) {
        val best = nearestSmartAnchor(pos.first, pos.second)
        if (kotlin.math.hypot(best.first - pos.first, best.second - pos.second) > 0.02f) {
            pos = best
            vm.setTimerPos(best.first, best.second)
        }
    }

    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (e == Lifecycle.Event.ON_PAUSE) {
                vm.addStudy(unsaved)
                unsaved = 0L
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            vm.addStudy(unsaved)
            unsaved = 0L
            StudyTimerLiveAlert.stop(context)
        }
    }

    LaunchedEffect(running, idle, phase) {
        if (running && !idle) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS,
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                StudyTimerLiveAlert.startOrUpdate(
                    context = context,
                    notebookTitle = vm.title,
                    pomoMode = pomoMode,
                    sessionMs = session,
                    pomoRemainingMs = pomoRemMs,
                )
            }
        } else {
            StudyTimerLiveAlert.stop(context)
        }
    }

    LaunchedEffect(running, resumed, phase) {
        while (running && resumed) {
            delay(1000)
            val idleMs = settings.studyIdleMinutes * 60_000L
            idle = idleMs > 0 && System.currentTimeMillis() - vm.lastActivity > idleMs
            if (idle) continue
            session += 1000
            unsaved += 1000
            if (phase != PomodoroPhase.STOPWATCH) {
                pomoRemMs = (pomoRemMs - 1000L).coerceAtLeast(0L)
                if (pomoRemMs <= 0L) {
                    if (phase == PomodoroPhase.FOCUS) {
                        completedCycles++
                        val nextBreak = if (completedCycles % 4 == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                        switchPhase(nextBreak, autoStart = false)
                        vm.say("Focus block complete! Time for a ${nextBreak.label.lowercase()}.")
                    } else {
                        switchPhase(PomodoroPhase.FOCUS, autoStart = false)
                        vm.say("Break finished — ready for the next Focus block.")
                    }
                }
            }
            if (unsaved >= 30_000) {
                vm.addStudy(unsaved)
                unsaved = 0L
            }
        }
    }

    fun fmt(ms: Long, secs: Boolean = settings.studySeconds): String {
        val s = ms / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return when {
            !secs -> if (h > 0) "%d h %02d m".format(h, m) else "%d min".format(m)
            h > 0 -> "%d:%02d:%02d".format(h, m, sec)
            else -> "%02d:%02d".format(m, sec)
        }
    }

    val progressFraction = if (pomoMode) {
        val total = phaseTotalMs().coerceAtLeast(1L)
        (1f - (pomoRemMs.toFloat() / total.toFloat())).coerceIn(0f, 1f)
    } else {
        ((session % 60_000L) / 60_000f).coerceIn(0f, 1f)
    }
    val smoothProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(420),
        label = "pomoProgress",
    )
    val accent by androidx.compose.animation.animateColorAsState(
        targetValue = if (running && !idle) phase.accent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = com.pronotes.app.ui.ProMotion.quickTween(reduceMotion, 180),
        label = "pomoAccent",
    )

    if (area.width == 0) return
    val animPosX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = pos.first,
        animationSpec = if (isDragging) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 480f),
        label = "timerSnapX",
    )
    val animPosY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = pos.second,
        animationSpec = if (isDragging) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 480f),
        label = "timerSnapY",
    )

    Box(
        Modifier
            .offset {
                val x = (animPosX * area.width - pill.width / 2f + drag.x).coerceIn(8f, (area.width - pill.width - 8f).coerceAtLeast(8f))
                val y = (animPosY * area.height - pill.height / 2f + drag.y).coerceIn(8f, (area.height - pill.height - 8f).coerceAtLeast(8f))
                IntOffset(x.roundToInt(), y.roundToInt())
            }
            .onSizeChanged { pill = it }
            .pointerInput(area, settings.toolbarDock, settings.toolbarStyle) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        val nx = (pos.first + drag.x / area.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (pos.second + drag.y / area.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val smart = nearestSmartAnchor(nx, ny)
                        pos = smart
                        drag = Offset.Zero
                        vm.setTimerPos(smart.first, smart.second)
                    },
                    onDragCancel = {
                        isDragging = false
                        drag = Offset.Zero
                    },
                ) { change, amount ->
                    change.consume()
                    drag += amount
                }
            },
    ) {
        AppSurface(
            role = SurfaceRole.Chrome,
            shape = appPillShape(),
            shadowElevation = 6.dp,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .defaultMinSize(minHeight = 46.dp)
                .combinedClickable(
                    onClick = { studioOpen = true },
                    onLongClick = { menu = true },
                ),
        ) {
            Row(
                Modifier.padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Quick play/pause orb with live mini circular progress arc
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(phase.accent.copy(alpha = if (running && !idle) 0.22f else 0.12f))
                        .clickable { running = !running },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = (smoothProgress * 360f).coerceAtLeast(if (running) 8f else 0f),
                            useCenter = false,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Icon(
                        imageVector = if (running && !idle) Icons.Outlined.Timer else Icons.Outlined.Timer,
                        contentDescription = if (running) "Pause timer" else "Start timer",
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Column {
                    Text(
                        text = if (pomoMode) fmt(pomoRemMs, true) else fmt(session),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = when {
                            idle -> "Idle · tap studio"
                            !running -> "${phase.shortLabel} · paused"
                            else -> phase.shortLabel
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
            }
        }
        val total = vm.studyTotal() + unsaved
        AppContextMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            items = listOf(
                AppMenuItem("Open Pomodoro Studio") { studioOpen = true },
                AppMenuItem(if (running) "Pause" else "Start") { running = !running },
                AppMenuItem("Restart phase") {
                    if (pomoMode) pomoRemMs = phaseTotalMs() else session = 0L
                    running = true
                },
                AppMenuItem("Snap to bottom-right") {
                    pos = 0.86f to 0.92f
                    vm.setTimerPos(0.86f, 0.92f)
                },
            ),
        )
        if (studioOpen) {
            val phaseAccent by androidx.compose.animation.animateColorAsState(
                targetValue = phase.accent,
                animationSpec = com.pronotes.app.ui.ProMotion.quickTween(reduceMotion, 220),
                label = "studioPhaseAccent",
            )
            AppDialog(
                onDismissRequest = { studioOpen = false },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                "Pomodoro Focus Studio",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                vm.title.ifBlank { "Study Session" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        // Cycle completion dots (4-block Pomodoro cadence)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(phaseAccent.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            repeat(4) { idx ->
                                val filled = idx < (completedCycles % 4) || (completedCycles > 0 && completedCycles % 4 == 0)
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) phaseAccent else phaseAccent.copy(alpha = 0.25f)),
                                )
                            }
                        }
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AppSegmentedControl(
                            options = PomodoroPhase.entries.map { it.shortLabel },
                            selectedIndex = phase.ordinal,
                            onSelect = { idx -> switchPhase(PomodoroPhase.entries[idx], autoStart = false) },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Large animated circular focus ring
                        Box(
                            modifier = Modifier.size(214.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                                val strokePx = 12.dp.toPx()
                                // Subtle ambient glow behind ring
                                drawCircle(
                                    color = phaseAccent.copy(alpha = if (running) 0.10f else 0.04f),
                                    radius = size.minDimension * 0.46f,
                                )
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = phaseAccent,
                                    startAngle = -90f,
                                    sweepAngle = (smoothProgress * 360f).coerceAtLeast(if (running) 6f else 0f),
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = phase.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = phaseAccent,
                                )
                                Text(
                                    text = if (pomoMode) fmt(pomoRemMs, true) else fmt(session, true),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = when {
                                        idle -> "Paused (idle)"
                                        running -> "In progress"
                                        else -> "Ready"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Primary transport controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppPill(
                                onClick = {
                                    if (pomoMode) {
                                        pomoRemMs = phaseTotalMs()
                                    } else {
                                        vm.addStudy(unsaved)
                                        unsaved = 0L
                                        session = 0L
                                    }
                                    running = false
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            }
                            androidx.compose.material3.Button(
                                onClick = { running = !running },
                                shape = CircleShape,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = phaseAccent,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = if (running) "Pause" else if (pomoMode && pomoRemMs < phaseTotalMs()) "Resume" else "Start ${phase.shortLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (pomoMode) {
                                AppPill(
                                    onClick = {
                                        val next = if (phase == PomodoroPhase.FOCUS) PomodoroPhase.SHORT_BREAK else PomodoroPhase.FOCUS
                                        switchPhase(next, autoStart = false)
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text("Skip", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Quick duration presets for Focus / Breaks
                        if (pomoMode) {
                            val presets = when (phase) {
                                PomodoroPhase.FOCUS -> listOf(15, 25, 45, 60)
                                PomodoroPhase.SHORT_BREAK -> listOf(3, 5, 10)
                                PomodoroPhase.LONG_BREAK -> listOf(10, 15, 20, 30)
                                PomodoroPhase.STOPWATCH -> emptyList()
                            }
                            val currentMin = when (phase) {
                                PomodoroPhase.FOCUS -> focusMinutes
                                PomodoroPhase.SHORT_BREAK -> shortBreakMinutes
                                PomodoroPhase.LONG_BREAK -> longBreakMinutes
                                PomodoroPhase.STOPWATCH -> 0
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                presets.forEach { mins ->
                                    AppChip(
                                        selected = currentMin == mins,
                                        onClick = {
                                            when (phase) {
                                                PomodoroPhase.FOCUS -> focusMinutes = mins
                                                PomodoroPhase.SHORT_BREAK -> shortBreakMinutes = mins
                                                PomodoroPhase.LONG_BREAK -> longBreakMinutes = mins
                                                PomodoroPhase.STOPWATCH -> Unit
                                            }
                                            pomoRemMs = mins * 60_000L
                                            running = false
                                        },
                                        label = "${mins} min",
                                        tint = phaseAccent,
                                    )
                                }
                            }
                        }

                        // Compact session stats strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Session", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(fmt(session, true), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
                            }
                            Box(Modifier.width(1.dp).height(26.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Notebook Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(fmt(total, true), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
                            }
                            Box(Modifier.width(1.dp).height(26.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Cycles", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$completedCycles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = phaseAccent)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { studioOpen = false }) { Text("Minimize to pill") }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WebLinkDialog(vm: EditorViewModel, edit: EditorViewModel.WebLinkEdit) {
    var url by remember(edit) { mutableStateOf(edit.item.url) }
    var linkTitle by remember(edit) { mutableStateOf(edit.item.title) }
    var note by remember(edit) { mutableStateOf(edit.item.note) }
    var color by remember(edit) { mutableStateOf(edit.item.color) }
    var embedded by remember(edit) { mutableStateOf(if (edit.isNew) true else edit.item.embedded) }
    val normalizedPreview = remember(url) { sanitizeWebPageUrl(url) }
    val urlValid = url.isBlank() || normalizedPreview.isNotBlank()
    AppDialog(
        onDismissRequest = { vm.webLinkEdit = null },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProIconView(ProIcon.WEBLINK, Color(color), Modifier.size(22.dp), ink = Color(color).copy(alpha = 0.25f))
                Spacer(Modifier.width(8.dp))
                Text(if (edit.isNew) "Add Web Page" else "Edit Web Page", Modifier.weight(1f))
                if (!edit.isNew && url.isNotBlank()) {
                    TextButton(onClick = { vm.openExternalUrl(url) }) { Text("Open URL") }
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppSegmentedControl(
                    options = listOf("Live Web Page", "Link Card"),
                    selectedIndex = if (embedded) 0 else 1,
                    onSelect = { embedded = it == 0 },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    if (embedded) "Opens live inside this page — scroll, tap links, drag the top bar to move, or drag the corner to resize."
                    else "Places a compact clickable bookmark card on the page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    singleLine = true,
                    isError = !urlValid,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("Website URL") },
                    placeholder = { Text("en.wikipedia.org/wiki/...") },
                    supportingText = if (!urlValid) {
                        { Text("Enter a valid website address (e.g. wikipedia.org)") }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (edit.isNew) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Wikipedia" to "https://en.m.wikipedia.org",
                            "Desmos" to "https://www.desmos.com/calculator",
                            "Khan Academy" to "https://www.khanacademy.org",
                            "arXiv" to "https://arxiv.org",
                        ).forEach { (label, preset) ->
                            AppChip(
                                selected = url.trim() == preset,
                                onClick = {
                                    url = preset
                                    if (linkTitle.isBlank()) linkTitle = label
                                },
                                label = label,
                                tint = Color(color),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = linkTitle,
                    onValueChange = { linkTitle = it },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("Title (optional)") },
                    placeholder = { Text("Uses domain automatically if empty") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!embedded) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Reference note (optional)") },
                        placeholder = { Text("Why this link matters for this chapter…") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text("ACCENT COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WebLinkColors.forEach { c -> Swatch(c, c == color, 20) { color = c } }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = normalizedPreview.isNotBlank(), onClick = { vm.commitWebLink(url, linkTitle, note, color, embedded) }) {
                Text(if (embedded) "Embed Page" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (edit.isNew) vm.webLinkEdit = null else vm.deleteWebLink() }) {
                Text(
                    if (edit.isNew) "Cancel" else "Delete",
                    color = if (edit.isNew) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            }
        },
    )
}

private val TableAccentPalette = listOf(
    0xFF2563EB.toInt(),
    0xFF0F766E.toInt(),
    0xFF7C3AED.toInt(),
    0xFFDC2626.toInt(),
    0xFFD97706.toInt(),
    0xFF334155.toInt(),
    0xFF059669.toInt(),
    0xFFDB2777.toInt(),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddTableDialog(
    defaultColor: Int,
    onDismiss: () -> Unit,
    onCreate: (rows: Int, cols: Int, headerRow: Boolean, color: Int) -> Unit,
) {
    var rows by remember { mutableIntStateOf(4) }
    var cols by remember { mutableIntStateOf(3) }
    var headerRow by remember { mutableStateOf(true) }
    var color by remember { mutableIntStateOf(defaultColor) }
    val accent = Color(color)

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Insert Table")
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Works on both notebooks and PDFs. Write directly on cells with your pen or tap any cell to type with the keyboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Mini live table preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.2.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                ) {
                    val previewRows = rows.coerceAtMost(6)
                    val previewCols = cols.coerceAtMost(6)
                    repeat(previewRows) { r ->
                        val isHdr = headerRow && r == 0
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(if (isHdr) 22.dp else 18.dp)
                                .background(
                                    when {
                                        isHdr -> accent.copy(alpha = 0.20f)
                                        r % 2 == 1 -> accent.copy(alpha = 0.05f)
                                        else -> Color.Transparent
                                    },
                                ),
                        ) {
                            repeat(previewCols) { c ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .border(0.5.dp, accent.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isHdr) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth(0.5f)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.55f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // Rows & Columns steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TableStepper("Rows", rows, 2, 14, Modifier.weight(1f)) { rows = it }
                    TableStepper("Columns", cols, 2, 8, Modifier.weight(1f)) { cols = it }
                }
                // Header row toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Header row", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Tinted bold top row", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(checked = headerRow, onCheckedChange = { headerRow = it })
                }
                Text("ACCENT COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TableAccentPalette.forEach { c -> Swatch(c, c == color, 22) { color = c } }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(rows, cols, headerRow, color) }) {
                Text("Insert Table")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun TableStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = { if (value > min) onChange(value - 1) }, enabled = value > min, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
            }
            Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { if (value < max) onChange(value + 1) }, enabled = value < max, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TableEditorDialog(
    edit: EditorViewModel.TableEdit,
    onSave: (TableItem) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var rows by remember(edit) { mutableIntStateOf(edit.item.rows) }
    var cols by remember(edit) { mutableIntStateOf(edit.item.cols) }
    var headerRow by remember(edit) { mutableStateOf(edit.item.headerRow) }
    var color by remember(edit) { mutableIntStateOf(edit.item.color) }
    val cells = remember(edit) {
        mutableStateListOf<String>().apply {
            val total = edit.item.rows * edit.item.cols
            for (i in 0 until total) add(edit.item.cells.getOrElse(i) { "" })
        }
    }
    var selRow by remember(edit) { mutableIntStateOf(edit.row.coerceIn(0, (edit.item.rows - 1).coerceAtLeast(0))) }
    var selCol by remember(edit) { mutableIntStateOf(edit.col.coerceIn(0, (edit.item.cols - 1).coerceAtLeast(0))) }

    fun cellIndex(r: Int, c: Int): Int = r * cols + c
    fun cellValue(r: Int, c: Int): String = cells.getOrElse(cellIndex(r, c)) { "" }
    fun setCellValue(r: Int, c: Int, value: String) {
        val idx = cellIndex(r, c)
        if (idx in cells.indices) cells[idx] = value
    }

    fun addRow() {
        if (rows >= 20) return
        repeat(cols) { cells.add("") }
        rows++
        selRow = rows - 1
    }

    fun removeRow() {
        if (rows <= 1) return
        repeat(cols) { if (cells.isNotEmpty()) cells.removeAt(cells.lastIndex) }
        rows--
        selRow = selRow.coerceIn(0, rows - 1)
    }

    fun addCol() {
        if (cols >= 12) return
        val next = ArrayList<String>(rows * (cols + 1))
        for (r in 0 until rows) {
            for (c in 0 until cols) next.add(cellValue(r, c))
            next.add("")
        }
        cells.clear()
        cells.addAll(next)
        cols++
        selCol = cols - 1
    }

    fun removeCol() {
        if (cols <= 1) return
        val next = ArrayList<String>(rows * (cols - 1))
        for (r in 0 until rows) {
            for (c in 0 until cols - 1) next.add(cellValue(r, c))
        }
        cells.clear()
        cells.addAll(next)
        cols--
        selCol = selCol.coerceIn(0, cols - 1)
    }

    fun stepCell(delta: Int) {
        val total = (rows * cols).coerceAtLeast(1)
        val next = ((selRow * cols + selCol) + delta + total) % total
        selRow = next / cols
        selCol = next % cols
    }

    val accent = Color(color)
    val activeIdx = cellIndex(selRow, selCol)
    val activeText = cells.getOrElse(activeIdx) { "" }
    val activeLabel = if (headerRow && selRow == 0) "Header ${selCol + 1}" else "Row ${selRow + 1} · Col ${selCol + 1}"

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Edit Table", Modifier.weight(1f))
                Text(
                    "${rows}×${cols}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Interactive mini-table grid: tap any cell to select and type
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.2.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .horizontalScroll(rememberScrollState())
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column {
                        for (r in 0 until rows) {
                            val isHdr = headerRow && r == 0
                            Row {
                                for (c in 0 until cols) {
                                    val isSel = r == selRow && c == selCol
                                    val txt = cellValue(r, c)
                                    Box(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(38.dp)
                                            .background(
                                                when {
                                                    isSel -> accent.copy(alpha = 0.22f)
                                                    isHdr -> accent.copy(alpha = 0.12f)
                                                    r % 2 == 1 -> accent.copy(alpha = 0.04f)
                                                    else -> Color.Transparent
                                                },
                                            )
                                            .border(
                                                width = if (isSel) 2.dp else 0.5.dp,
                                                color = if (isSel) accent else accent.copy(alpha = 0.28f),
                                            )
                                            .clickable {
                                                selRow = r
                                                selCol = c
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = txt.ifBlank { if (isHdr) "H${c + 1}" else "·" },
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isHdr || isSel) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (txt.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active cell keyboard input + Prev/Next navigation
                OutlinedTextField(
                    value = activeText,
                    onValueChange = { setCellValue(selRow, selCol, it) },
                    label = { Text(activeLabel) },
                    placeholder = { Text("Type cell text…") },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { stepCell(-1) }, modifier = Modifier.weight(1f)) {
                        Text("← Prev Cell")
                    }
                    TextButton(onClick = { stepCell(1) }, modifier = Modifier.weight(1f)) {
                        Text("Next Cell →")
                    }
                }

                // Row & Column quick structure controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextButton(onClick = { addRow() }, enabled = rows < 20, modifier = Modifier.weight(1f)) {
                        Text("+ Row")
                    }
                    TextButton(onClick = { removeRow() }, enabled = rows > 1, modifier = Modifier.weight(1f)) {
                        Text("− Row")
                    }
                    TextButton(onClick = { addCol() }, enabled = cols < 12, modifier = Modifier.weight(1f)) {
                        Text("+ Col")
                    }
                    TextButton(onClick = { removeCol() }, enabled = cols > 1, modifier = Modifier.weight(1f)) {
                        Text("− Col")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Header row", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = headerRow, onCheckedChange = { headerRow = it })
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TableAccentPalette.forEach { c -> Swatch(c, c == color, 20) { color = c } }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val rowScale = rows.toFloat() / edit.item.rows.coerceAtLeast(1)
                    val colScale = cols.toFloat() / edit.item.cols.coerceAtLeast(1)
                    val nextW = (edit.item.w * colScale).coerceIn(220f, 1120f)
                    val nextH = (edit.item.h * rowScale).coerceIn(96f, 1400f)
                    onSave(
                        edit.item.copy(
                            rows = rows,
                            cols = cols,
                            w = nextW,
                            h = nextH,
                            cells = cells.toList(),
                            color = color,
                            headerRow = headerRow,
                        ),
                    )
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    )
}

@androidx.annotation.RequiresApi(29)
private object Api29EditTextHelper {
    fun setCursor(view: EditText, widthPx: Int, color: Int) {
        view.textCursorDrawable = GradientDrawable().apply {
            setSize(widthPx, 0)
            setColor(color)
            cornerRadius = widthPx / 2f
        }
    }
}

@androidx.annotation.RequiresApi(34)
private object Api34EditTextHelper {
    fun enableAutoHandwriting(view: EditText) {
        view.isAutoHandwritingEnabled = true
    }
}

