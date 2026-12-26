package com.pronotes.app.editor

import com.pronotes.app.ui.craftElement

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Minimize
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.blur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pronotes.app.R
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.PenAction
import com.pronotes.app.data.Repository
import com.pronotes.app.data.ScrollDirection
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.data.ToolbarDock
import com.pronotes.app.data.ToolbarStyle
import com.pronotes.app.ui.AppCard
import com.pronotes.app.ui.AppChip
import com.pronotes.app.ui.AppContextMenu
import com.pronotes.app.ui.AppDialog
import com.pronotes.app.ui.AppMenuButton
import com.pronotes.app.ui.AppMenuItem
import com.pronotes.app.ui.AppPill
import com.pronotes.app.ui.AppSegmentedControl
import com.pronotes.app.ui.AppSheet
import com.pronotes.app.ui.AppSliderRow
import com.pronotes.app.ui.AppSurface
import com.pronotes.app.ui.AppToggle
import com.pronotes.app.ui.ColorEditorDialog
import com.pronotes.app.ui.LocalReduceEffects
import com.pronotes.app.ui.LocalReduceMotion
import com.pronotes.app.ui.LocalStudioPrismUi
import com.pronotes.app.ui.ProButtonPalette
import com.pronotes.app.ui.sharedCardElement
import com.pronotes.app.ui.ProIcon
import com.pronotes.app.ui.ProIconView
import com.pronotes.app.ui.ScaleInAnimatedText
import com.pronotes.app.ui.StickerSet
import com.pronotes.app.ui.StudioPrism
import com.pronotes.app.ui.SurfaceRole
import com.pronotes.app.ui.Swatch
import com.pronotes.app.ui.appBackdropBlur
import com.pronotes.app.ui.appCardShape
import com.pronotes.app.ui.appPillShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val Pill = CircleShape

// Workspace palette tokens for Dark and Paper Light themes
private val TabStripDarkBg = Color(0xFF1F3162)
private val TabStripLightBg = Color(0xFFE3EAF4)
private val TopBarDarkBg = Color(0xFF27507F)
private val TopBarLightBg = Color(0xFFD7E4F8)
private val WorkspaceDarkBg = Color(0xFF050609)
private val WorkspaceLightBg = Color(0xFFF3F1EA)
private val PopoverDarkBg = Color(0xFF1C1C1C)
private val PopoverLightBg = Color(0xFFFAF8F3)

/** Shares a bitmap as a PNG through the system share sheet. */
private suspend fun shareBitmap(context: Context, bmp: Bitmap, name: String, assistant: Boolean = false) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        File(dir, name.replace(Regex("[^A-Za-z0-9 _-]"), "_") + ".png").also { f ->
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri(name, uri)
    if (assistant) send.putExtra(Intent.EXTRA_TEXT, "Help me understand this page: $name")
    context.startActivity(Intent.createChooser(send, if (assistant) "Choose Gemini or your assistant" else "Share image"))
}


@Composable
fun EditorScreen(
    noteId: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchNote: (String) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val vm: EditorViewModel = viewModel(
        key = noteId,
        factory = viewModelFactory { initializer { EditorViewModel(app, noteId) } },
    )
    val settings by vm.settingsFlow.collectAsStateWithLifecycle()
    val store = remember { SettingsStore.get(context) }
    val repo = remember { Repository.get(context) }
    val activeNotebookTitles by remember(repo) {
        repo.library
            .map { lib -> lib.notebooks.filter { it.deletedAt == null }.associate { it.id to it.title } }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val tabs by store.tabs.collectAsStateWithLifecycle()
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    var canvas by remember { mutableStateOf<NoteCanvasView?>(null) }
    DisposableEffect(canvas, vm) {
        val target = canvas
        target?.setOnDragListener { _, event ->
            when (event.action) {
                android.view.DragEvent.ACTION_DRAG_STARTED -> !vm.readOnly && (event.localState is Sticker || event.clipDescription?.hasMimeType("application/vnd.pronotes.sticker") == true || event.clipDescription?.hasMimeType("image/*") == true)
                android.view.DragEvent.ACTION_DRAG_LOCATION -> { target.previewDrop(event.x, event.y); true }
                android.view.DragEvent.ACTION_DRAG_EXITED, android.view.DragEvent.ACTION_DRAG_ENDED -> {
                    target.clearDropPreview()
                    true
                }
                android.view.DragEvent.ACTION_DROP -> {
                    target.clearDropPreview()
                    val point = target.dropPoint(event.x, event.y)
                    if (point == null || vm.readOnly) false else {
                        val sticker = event.localState as? Sticker ?: if (event.clipDescription.hasMimeType("application/vnd.pronotes.sticker")) {
                            val code = event.clipData.getItemAt(0).text?.toString().orEmpty()
                            when {
                                code.startsWith("b:") -> StickerLibrary.builtins.find { it.id == code.drop(2) }
                                code.startsWith("c:") -> StickerLibrary.custom(context).find { it.file.name == code.drop(2) }
                                code.startsWith("e:") -> Sticker.Emoji(code.drop(2).take(16))
                                else -> null
                            }
                        } else null
                        if (sticker != null) {
                            if (sticker is Sticker.Custom) {
                                vm.insertStickerFile(sticker.file, point.first, point.second, point.third) { pg, id -> target.selectItems(pg, setOf(id)) }
                            } else {
                                scope.launch {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { StickerLibrary.bitmap(sticker, 1080) }?.let {
                                        vm.insertStickerBitmap(it, point.first, point.second, point.third) { pg, id -> target.selectItems(pg, setOf(id)) }
                                    }
                                }
                            }
                        } else {
                            val grant = (context as? android.app.Activity)?.requestDragAndDropPermissions(event)
                            val clip = event.clipData
                            val jobs = (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }.filter { it.scheme == "content" }.mapIndexed { i, uri ->
                                vm.insertImage(uri, point.first, point.second + i * 16f, point.third + i * 16f) { pg, id -> target.selectItems(pg, setOf(id)) }
                            }
                            scope.launch { try { jobs.forEach { it.join() } } finally { grant?.release() } }
                        }
                        true
                    }
                }
                else -> true
            }
        }
        onDispose { target?.clearDropPreview(); target?.setOnDragListener(null) }
    }
    var reviewHandwriting by remember { mutableStateOf(false) }
    var reviewError by remember { mutableStateOf("") }
    val review = vm.handwritingReview
    if (reviewHandwriting && review != null) {
        AppDialog(
            onDismissRequest = { reviewHandwriting = false },
            title = { Text("Review handwriting") },
            text = {
                Column {
                    Text(review.item.text, style = MaterialTheme.typography.titleMedium)
                    review.alternatives.forEach { alternative ->
                        TextButton(onClick = {
                            if (vm.applyHandwritingReview(alternative)) reviewHandwriting = false
                            else reviewError = "That reading cannot be placed here. You can restore the ink."
                        }) { Text(alternative) }
                    }
                    if (reviewError.isNotEmpty()) Text(reviewError)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (vm.applyHandwritingReview(null)) reviewHandwriting = false
                    else reviewError = "The original conversion has since been edited."
                }) { Text("Restore ink") }
            },
            confirmButton = { TextButton(onClick = { reviewHandwriting = false }) { Text("Done") } },
        )
    }
    var showPages by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showStickers by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var goTo by remember { mutableStateOf(false) }
    var studyTools by remember(vm) { mutableStateOf(false) }
    var scratchOpen by remember(vm) { mutableStateOf(false) }
    var tabsOpen by remember(vm) { mutableStateOf(false) }
    var focus by remember { mutableStateOf(false) }
    var pageColor by remember { mutableStateOf(false) }
    var wheelAt by remember { mutableStateOf<Offset?>(null) }
    var colorWheelAt by remember { mutableStateOf<Offset?>(null) }
    var colorCycleHud by remember { mutableStateOf<Pair<Offset, EditorViewModel.ColorCycleResult>?>(null) }
    var colorCycleSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(colorCycleSeq) {
        if (colorCycleSeq > 0) {
            kotlinx.coroutines.delay(1350L)
            colorCycleHud = null
        }
    }
    var showTemplates by remember { mutableStateOf(false) }
    var calculatorOpen by remember { mutableStateOf(false) }
    val splitDefaultVertical = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 560
    var splitNoteId by androidx.compose.runtime.saveable.rememberSaveable(noteId) { mutableStateOf<String?>(null) }
    var splitPickerOpen by remember { mutableStateOf(false) }
    var splitRatio by androidx.compose.runtime.saveable.rememberSaveable(noteId) { mutableFloatStateOf(0.5f) }
    var splitVertical by androidx.compose.runtime.saveable.rememberSaveable(noteId) { mutableStateOf(splitDefaultVertical) }
    var splitSwapped by androidx.compose.runtime.saveable.rememberSaveable(noteId) { mutableStateOf(false) }
    var activeSplitPane by remember { mutableIntStateOf(0) }
    var splitVmRef by remember { mutableStateOf<EditorViewModel?>(null) }
    var splitCanvasRef by remember { mutableStateOf<NoteCanvasView?>(null) }
    val activeEditVm = if (splitNoteId != null && activeSplitPane == 1) splitVmRef ?: vm else vm
    val activeEditCanvas = if (splitNoteId != null && activeSplitPane == 1) splitCanvasRef ?: canvas else canvas
    var imageAsPageMatchAspect by remember { mutableStateOf(true) }
    var videoUrl by remember { mutableStateOf<String?>(null) }
    var activeVideoUrl by remember { mutableStateOf<String?>(null) }
    videoUrl?.let { value ->
        val raw = value.trim()
        val normalized = if (raw.isNotEmpty() && !raw.startsWith("http://", true) && !raw.startsWith("https://", true)) "https://$raw" else raw
        val uri = android.net.Uri.parse(normalized)
        AppDialog(
            onDismissRequest = { videoUrl = null },
            title = { Text("In-screen video player") },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { videoUrl = it },
                    singleLine = true,
                    label = { Text("YouTube, HTTPS video, or stream URL") },
                    placeholder = { Text("https://...") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank(),
                    onClick = {
                        vm.onRequestCommitText?.invoke()
                        activeVideoUrl = normalized
                        videoUrl = null
                    },
                ) { Text("Open in screen") }
            },
        )
    }
    var stickyBoard by remember { mutableStateOf(false) }
    var showCards by remember { mutableStateOf(false) }
    var showVoiceModels by remember { mutableStateOf(false) }
    var activePopoverTool by remember { mutableStateOf<Tool?>(null) }
    var quickInsert by remember { mutableStateOf<QuickInsertRequest?>(null) }
    var pendingInsertCoords by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }

    val requestMicPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            vm.startVoiceRecording()
        } else {
            vm.showHint("Microphone permission is needed to record voice notes")
        }
    }

    fun triggerVoiceRecord() {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.startVoiceRecording()
        } else {
            requestMicPermission.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }

    var preparingReadAloud by remember { mutableStateOf(false) }

    var chooseReadingScope by remember { mutableStateOf(false) }
    var speechJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun startReadAloudAt(targetPage: Int, whole: Boolean) {
        speechJob?.cancel()
        speechJob = scope.launch {
            val engine = com.pronotes.app.audio.ReadAloudEngine
            preparingReadAloud = true
            try {
                val limit = if (whole) vm.pages.size else minOf(vm.pages.size, targetPage + 1)
                for (idx in targetPage until limit) {
                    val text = engine.cleanSpeech(vm.extractPageSpeechText(idx))
                    kotlinx.coroutines.yield()
                    if (text.isBlank()) continue
                    vm.goToPage(idx); vm.readAloudPage = idx
                    engine.startReading(
                        context = context,
                        title = vm.title,
                        pageLabel = "Page " + (idx + 1) + " of " + vm.pages.size,
                        rawText = text,
                        wholeDocument = whole,
                        onPageCompleted = {
                            if (idx + 1 < vm.pages.size) startReadAloudAt(idx + 1, true)
                            else engine.stop()
                        },
                    )
                    return@launch
                }
                engine.stop()
                android.widget.Toast.makeText(context, "No readable text found", android.widget.Toast.LENGTH_SHORT).show()
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                engine.stop()
                android.widget.Toast.makeText(context, "Unable to read this page", android.widget.Toast.LENGTH_SHORT).show()
            } finally {
                preparingReadAloud = false
            }
        }
    }
    if (chooseReadingScope) com.pronotes.app.audio.ReadingScopeDialog(
        document = if (vm.isPdf) "PDF" else "notebook",
        dismiss = { chooseReadingScope = false },
    ) { whole ->
        chooseReadingScope = false
        com.pronotes.app.audio.ReadAloudEngine.stop()
        startReadAloudAt(if (whole) 0 else vm.pageIndex, whole)
    }

    val pickBackground = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPageBackground(uri)
    }
    val importFilesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importFilesIntoCurrent(uris)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
        val coords = pendingInsertCoords
        pendingInsertCoords = null
        if (uris.isNotEmpty()) {
            if (coords != null && uris.size == 1) {
                vm.insertImage(uris.first(), coords.first, coords.second, coords.third) { page, id -> canvas?.selectItems(page, setOf(id)) }
            } else {
                vm.insertImages(
                    uris = uris,
                    targetPage = coords?.first ?: vm.pageIndex,
                    targetX = coords?.second,
                    targetY = coords?.third,
                ) { page, ids -> canvas?.selectItems(page, ids) }
            }
        }
        vm.tool = Tool.LASSO
    }
    val pickImagesAsPages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
        if (uris.isNotEmpty()) {
            vm.addImagesAsPages(uris, matchImageAspect = imageAsPageMatchAspect)
        }
        vm.tool = Tool.LASSO
    }
    val exportPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch { context.contentResolver.openOutputStream(uri)?.use { vm.exportPdf(it) } }
    }

    LaunchedEffect(noteId) { store.openTab(noteId) }
    LaunchedEffect(activeNotebookTitles.keys) {
        if (activeNotebookTitles.isNotEmpty()) store.retainTabs(activeNotebookTitles.keys)
    }
    LaunchedEffect(activePopoverTool, quickInsert, wheelAt, colorWheelAt) {
        vm.cardOpen = activePopoverTool != null || quickInsert != null || wheelAt != null || colorWheelAt != null
    }

    fun sharePdf(assistant: Boolean = false) = scope.launch {
        try {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File.createTempFile("note-", ".pdf", dir)
        file.outputStream().use { vm.exportPdf(it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.putExtra(Intent.EXTRA_SUBJECT, vm.title)
        send.clipData = android.content.ClipData.newRawUri(vm.title, uri)
        if (assistant) send.putExtra(Intent.EXTRA_TEXT, "Help me study this document: ${vm.title}")
        context.startActivity(Intent.createChooser(send, if (assistant) "Choose Gemini or your assistant" else "Share PDF"))
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { vm.showHint("Could not prepare the PDF for sharing.") }
    }

    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    var predictiveBackEdge by remember { mutableIntStateOf(0) }
    val hasEditorOverlay = quickInsert != null || wheelAt != null || colorWheelAt != null || activePopoverTool != null || calculatorOpen || focus || showPages
    BackHandler(enabled = hasEditorOverlay) {
        when {
            quickInsert != null -> quickInsert = null
            wheelAt != null -> wheelAt = null
            colorWheelAt != null -> colorWheelAt = null
            activePopoverTool != null -> activePopoverTool = null
            calculatorOpen -> calculatorOpen = false
            focus -> focus = false
            showPages -> showPages = false
        }
    }
    androidx.activity.compose.PredictiveBackHandler(enabled = !hasEditorOverlay) { backEvents ->
        try {
            backEvents.collect { ev ->
                predictiveBackProgress = ev.progress.coerceIn(0f, 1f)
                predictiveBackEdge = ev.swipeEdge
            }
            vm.onRequestCommitText?.invoke()
            vm.saveNow()
            splitVmRef?.onRequestCommitText?.invoke()
            splitVmRef?.saveNow()
            onBack()
        } finally {
            predictiveBackProgress = 0f
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            com.pronotes.app.audio.ReadAloudEngine.stop()
            vm.onRequestCommitText?.invoke(); vm.saveNow()
            splitVmRef?.onRequestCommitText?.invoke(); splitVmRef?.saveNow()
            vm.onPagesChanged = null
            vm.onScrollTo = null
            vm.onRedraw = null
            vm.onFocusRect = null
        }
    }

    LaunchedEffect(canvas) {
        val c = canvas ?: return@LaunchedEffect
        vm.onPagesChanged = {
            c.startPage = vm.pageIndex
            c.setPages(vm.pages.toList())
        }
        vm.onScrollTo = { i -> c.scrollToPage(i, animate = true) }
        vm.onRedraw = { c.redraw() }
        vm.toScreen = { pg, r -> c.pageToScreen(pg, r) }
        vm.fitMindMapOnCanvas = { pg, r -> c.fitRect(pg, r) }
        vm.onFocusRect = { pg, r, anim -> c.focusStickyRect(pg, r, animate = anim) }
        c.settings = vm.settingsFlow.value
        c.startPage = vm.pageIndex
        c.setPages(vm.pages.toList())
    }
    LaunchedEffect(vm.reopenTool) {
        if (vm.reopenTool == 0) return@LaunchedEffect
        when (vm.tool) {
            Tool.IMAGE -> activePopoverTool = Tool.IMAGE
            Tool.STICKER -> showStickers = true
            else -> Unit
        }
    }
    LaunchedEffect(vm.tool, canvas) {
        canvas?.tool = vm.tool
        when (vm.tool) {
            Tool.IMAGE -> activePopoverTool = Tool.IMAGE
            Tool.STICKER -> showStickers = true
            else -> Unit
        }
    }
    LaunchedEffect(settings, canvas) {
        canvas?.settings = settings
    }
    val darkUi = MaterialTheme.colorScheme.background.luminance() < 0.4f
    LaunchedEffect(darkUi, canvas) { canvas?.darkUi = darkUi }
    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? android.app.Activity)?.window
        if (settings.keepScreenOn) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    fun switchTo(id: String) {
        if (id != noteId) {
            vm.onRequestCommitText?.invoke(); vm.saveNow()
            splitVmRef?.onRequestCommitText?.invoke(); splitVmRef?.saveNow()
            onSwitchNote(id)
        }
    }

    // Android 15+: optionally hide tools during screen recording.
    var recording by remember { mutableStateOf(false) }
    DisposableEffect(settings.hideToolsWhenRecording) {
        val activity = context as? android.app.Activity
        var unregister: (() -> Unit)? = null
        if (settings.hideToolsWhenRecording && activity != null && android.os.Build.VERSION.SDK_INT >= 35) {
            unregister = Api35ScreenRecordingHelper.register(activity) { visible -> recording = visible }
        } else {
            recording = false
        }
        onDispose { unregister?.invoke() }
    }

    val hideTools = focus || vm.readOnly || (settings.hideToolsWhenRecording && recording)
    LaunchedEffect(vm.readOnly, canvas) { canvas?.readOnly = vm.readOnly }
    LaunchedEffect(vm.capturingCard, vm.linkFrom, canvas) {
        canvas?.capturing = vm.capturingCard
        canvas?.linkPicking = vm.linkFrom != null
    }
    LaunchedEffect(vm.links, canvas) { canvas?.redraw() }
    LaunchedEffect(vm.textSel, canvas) { canvas?.redraw() }
    LaunchedEffect(vm.activeMindNodeId, canvas) {
        canvas?.activeMindNodeId = vm.activeMindNodeId
        canvas?.redraw()
    }
    LaunchedEffect(vm.moveMindSubtree, canvas) { canvas?.moveMindSubtree = vm.moveMindSubtree }

    val isFixedBar = settings.toolbarStyle == ToolbarStyle.FIXED_BAR && settings.toolbarDock != ToolbarDock.FREE
    val reduceMotion = LocalReduceMotion.current
    val reduceEffects = LocalReduceEffects.current
    androidx.compose.runtime.SideEffect {
        vm.animateHandwritingConversion = !reduceMotion && !reduceEffects
    }
    val studioPrism = com.pronotes.app.ui.LocalStudioPrismUi.current
    val naturalMode = com.pronotes.app.ui.LocalNatural.current
    val naturalDay = naturalMode && !darkUi
    val naturalNight = naturalMode && darkUi
    val workspaceBg = when {
        naturalNight -> Color(0xFF000000)
        naturalDay -> Color(0xFFD3E6FF)
        darkUi -> WorkspaceDarkBg
        else -> Color(0xFFDFEDFF)
    }
    val tabStripBg = when {
        naturalNight -> Color(0xF00B110D)
        naturalDay -> com.pronotes.app.ui.NaturalPalette.peach
        studioPrism -> if (darkUi) Color(0xF00B0E17) else Color(0xF5F1F5FC)
        darkUi -> Color(0xE6080A0F)
        else -> Color(0xEDF1F5F9)
    }
    val topBarBg = when {
        naturalNight -> Color(0xF00E1712)
        naturalDay -> com.pronotes.app.ui.NaturalPalette.green
        studioPrism -> if (darkUi) Color(0xEB111624) else Color(0xF5FFF8F0)
        darkUi -> Color(0xE00C0F16)
        else -> Color(0xEAF8FAFC)
    }
    val topBarFg = when {
        naturalNight -> Color(0xFFD7E2DC)
        naturalDay -> Color(0xFF143D34)
        darkUi -> Color(0xFFF3F6FC)
        else -> Color(0xFF121726)
    }
    val resolvedTabs = remember(tabs, activeNotebookTitles, noteId, vm.title) {
        val list = tabs.mapNotNull { id ->
            activeNotebookTitles[id]?.let { id to it }
        }
        if (list.any { it.first == noteId }) list else list + (noteId to vm.title)
    }

    val selectDock: (ToolbarDock) -> Unit = { dock ->
        val defaultPos = when (dock) {
            ToolbarDock.LEFT -> "0.02,0.50"
            ToolbarDock.RIGHT -> "0.96,0.50"
            ToolbarDock.BOTTOM -> "0.50,0.92"
            else -> "0.50,0.03"
        }
        vm.notebookSettings.update {
            it.copy(
                toolbarDock = dock,
                toolbarPos = defaultPos,
                toolbarStyle = if (dock == ToolbarDock.FREE && it.toolbarStyle == ToolbarStyle.FIXED_BAR) ToolbarStyle.FLOATING_PILL else it.toolbarStyle,
            )
        }
    }
    val selectStyle: (ToolbarStyle) -> Unit = { nextStyle ->
        vm.notebookSettings.update {
            val nextDock = if (nextStyle == ToolbarStyle.FIXED_BAR && it.toolbarDock == ToolbarDock.FREE) ToolbarDock.TOP else it.toolbarDock
            it.copy(toolbarStyle = nextStyle, toolbarDock = nextDock)
        }
    }
    val resetToolbarPos: () -> Unit = {
        vm.notebookSettings.update { it.copy(toolbarDock = ToolbarDock.TOP, toolbarStyle = ToolbarStyle.FIXED_BAR, toolbarPos = "0.50,0.03") }
    }

    // Refresh Android whole-phone system clipboard whenever the app regains window focus
    val editorLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(editorLifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshSystemClipboardState()
            }
        }
        editorLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { editorLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .graphicsLayer {
                val p = predictiveBackProgress
                if (p > 0.002f) {
                    val sc = 1f - p * 0.085f
                    scaleX = sc
                    scaleY = sc
                    val dir = if (predictiveBackEdge == 1) -1f else 1f
                    translationX = dir * p * 44f * density
                    shape = RoundedCornerShape((p * 28f).dp)
                    clip = true
                }
            }
            .background(workspaceBg)
            .imePadding()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed && vm.textEdit == null && vm.stickyEdit == null) {
                    when (ev.key) {
                        Key.V -> {
                            vm.paste { pg, ids -> canvas?.selectItems(pg, ids) }
                            true
                        }
                        Key.C -> {
                            if (vm.selection.isNotEmpty()) {
                                vm.copySelection()
                                true
                            } else false
                        }
                        Key.X -> {
                            if (vm.selection.isNotEmpty()) {
                                vm.cutSelection()
                                true
                            } else false
                        }
                        else -> false
                    }
                } else false
            },
    ) {
        if (darkUi && !reduceEffects) {
            com.pronotes.app.ui.WorkspaceGlow(intensity = 0.94f, paused = true)
        }
    val toolAnchors = remember { mutableStateMapOf<Tool, androidx.compose.ui.geometry.Rect>() }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalToolAnchorRegistry provides toolAnchors,
        LocalQuickColorWheelLauncher provides { anchor ->
            wheelAt = null
            activePopoverTool = null
            colorWheelAt = anchor
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .sharedCardElement("note-$noteId")
                .onPreviewKeyEvent { ev ->
                    if (ev.nativeKeyEvent.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    val ctrl = ev.nativeKeyEvent.isCtrlPressed
                    val shift = ev.nativeKeyEvent.isShiftPressed
                    val key = ev.nativeKeyEvent.keyCode
                    val editingText = false
                    when {
                        ctrl && shift && key == android.view.KeyEvent.KEYCODE_Z -> { vm.redo(); true }
                        ctrl && key == android.view.KeyEvent.KEYCODE_Z -> { vm.undo(); true }
                        ctrl && key == android.view.KeyEvent.KEYCODE_Y -> { vm.redo(); true }
                        ctrl && !editingText && key == android.view.KeyEvent.KEYCODE_A -> {
                            val page = vm.pages.getOrNull(vm.pageIndex)
                            if (page != null && page.items.isNotEmpty()) {
                                canvas?.selectItems(vm.pageIndex, page.items.mapTo(HashSet()) { it.id })
                            }
                            true
                        }
                        !editingText && (key == android.view.KeyEvent.KEYCODE_DEL || key == android.view.KeyEvent.KEYCODE_FORWARD_DEL) && vm.selection.isNotEmpty() -> {
                            vm.deleteSelection()
                            canvas?.clearSelection()
                            true
                        }
                        key == android.view.KeyEvent.KEYCODE_ESCAPE -> {
                            when {
                                vm.manualExtendMode -> { vm.manualExtendMode = false; true }
                                vm.selection.isNotEmpty() -> { canvas?.clearSelection(); true }
                                else -> false
                            }
                        }
                        !editingText && key == android.view.KeyEvent.KEYCODE_PAGE_UP -> { vm.goToPage((vm.pageIndex - 1).coerceAtLeast(0)); true }
                        !editingText && key == android.view.KeyEvent.KEYCODE_PAGE_DOWN -> { vm.goToPage((vm.pageIndex + 1).coerceAtMost((vm.pages.size - 1).coerceAtLeast(0))); true }
                        !editingText && !ctrl && key in android.view.KeyEvent.KEYCODE_1..android.view.KeyEvent.KEYCODE_9 -> {
                            val tools = listOf(Tool.PEN, Tool.HIGHLIGHTER, Tool.ERASER, Tool.SHAPE, Tool.LASSO, Tool.TEXT, Tool.STICKY, Tool.TAPE, Tool.LASER)
                            val picked = tools.getOrNull(key - android.view.KeyEvent.KEYCODE_1)
                            if (picked != null) { vm.tool = picked; true } else false
                        }
                        else -> false
                    }
                },
        ) {
            AnimatedVisibility(
                visible = !focus,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (settings.showTabs) tabStripBg else topBarBg)
                        .statusBarsPadding(),
                ) {
                    LaunchedEffect(noteId, vm.title, vm.pageIndex, vm.pages.size) {
                        kotlinx.coroutines.delay(180L)
                        com.pronotes.app.data.LiveActivityManager.recordActiveNote(
                            noteId = noteId,
                            title = vm.title,
                            pageIndex = vm.pageIndex,
                            totalPages = vm.pages.size.coerceAtLeast(1),
                        )
                    }
                    if (settings.showTabs) {
                        TabStrip(
                            tabs = resolvedTabs,
                            current = noteId,
                            darkUi = darkUi,
                            tabStripBg = tabStripBg,
                            activeTabBg = topBarBg,
                            fgColor = topBarFg,
                            onHome = { vm.onRequestCommitText?.invoke(); vm.saveNow(); onBack() },
                            onRenameCurrent = {},
                            onNewPageTab = { vm.addPage(atEnd = true) },
                            onSelect = ::switchTo,
                            onClose = { id ->
                                val rest = tabs - id
                                store.closeTab(id)
                                if (id == noteId) {
                                    vm.onRequestCommitText?.invoke(); vm.saveNow()
                                    if (rest.isNotEmpty()) onSwitchNote(rest.last()) else onBack()
                                }
                            },
                        )
                    }
                    com.pronotes.app.ui.AppSurface(
                        role = com.pronotes.app.ui.SurfaceRole.Chrome,
                        shape = if (studioPrism) RoundedCornerShape(26.dp) else RoundedCornerShape(0.dp),
                        containerColor = topBarBg,
                        contentColor = topBarFg,
                        borderColor = null,
                        shadowElevation = if (studioPrism && !reduceEffects) 8.dp else 0.dp,
                        modifier = Modifier
                            .craftElement("Editor header", isContainer = true)
                            .fillMaxWidth()
                            .then(
                                if (studioPrism) Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp)
                                else Modifier,
                            ),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides topBarFg) {
                            TopBar(
                                vm = vm,
                                settings = settings,
                                showTabs = settings.showTabs,
                                showSearch = showSearch,
                                showPages = showPages,
                                darkUi = darkUi,
                                onHome = { vm.onRequestCommitText?.invoke(); vm.saveNow(); onBack() },
                                onPages = { showPages = !showPages },
                                onSearch = {
                                    showSearch = !showSearch
                                    if (!showSearch) vm.clearSearch()
                                },
                                onRename = { renaming = true },
                                onFocus = { focus = true },
                                onExport = { exportPdf.launch(vm.title + ".pdf") },
                                onShare = { sharePdf() },
                                onAskAssistant = {
                                    scope.launch {
                                        try {
                                            val pageNumber = vm.pageIndex + 1
                                            val image = vm.pageImage(vm.pageIndex)
                                            if (image != null) shareBitmap(context, image, "${vm.title} p$pageNumber", assistant = true)
                                            else vm.showHint("Could not prepare this page. Try again once it loads.")
                                        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                                        catch (_: Exception) { vm.showHint("Could not share this page.") }
                                    }
                                },
                                onAskAssistantDocument = { sharePdf(assistant = true) },
                                onSharePage = {
                                    scope.launch {
                                        vm.pageImage(vm.pageIndex)?.let { shareBitmap(context, it, "${vm.title} p${vm.pageIndex + 1}") }
                                    }
                                },
                                onSettings = { vm.onRequestCommitText?.invoke(); vm.saveNow(); onOpenSettings() },
                                onGoTo = { goTo = true },
                                onScrollToggle = {
                                    vm.notebookSettings.update {
                                        it.copy(
                                            scroll = if (it.scroll == ScrollDirection.HORIZONTAL) ScrollDirection.VERTICAL else ScrollDirection.HORIZONTAL,
                                        )
                                    }
                                },
                                onPaste = { vm.paste { pg, ids -> canvas?.selectItems(pg, ids) } },
                                onPageColor = { pageColor = true },
                                onStudyTools = { studyTools = true },
                                onCards = { showCards = true },
                                onVideo = { videoUrl = "" },
                                onReviewHandwriting = { reviewError = ""; reviewHandwriting = true },
                                onStickyBoard = { stickyBoard = true },
                                onAddWebLink = {
                                    val p = vm.currentPage
                                    vm.openWebLink(vm.pageIndex, (p?.width ?: 1240f) / 2f, 340f, null)
                                },
                                onTemplates = { showTemplates = true },
                                onImportFiles = {
                                    importFilesLauncher.launch(
                                        arrayOf("application/pdf", "text/*", "image/*", "application/json", "application/octet-stream"),
                                    )
                                },
                                onPageImage = {
                                    pickBackground.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onVoiceRecord = { triggerVoiceRecord() },
                                onVoiceMemos = { vm.showVoiceMemosDialog = true },
                                onReadAloud = { chooseReadingScope = true },
                                splitActive = splitNoteId != null,
                                onSplitNotes = { splitPickerOpen = true },
                            )
                        }
                    }
                    if (!hideTools && isFixedBar && settings.toolbarDock == ToolbarDock.TOP) {
                        AdaptiveFixedToolbar(
                            vm = activeEditVm,
                            settings = settings,
                            darkUi = darkUi,
                            activePopoverTool = activePopoverTool,
                            onTogglePopover = { t -> activePopoverTool = if (activePopoverTool == t) null else t },
                            onSelectDock = selectDock,
                            onSelectStyle = selectStyle,
                            onResetPosition = resetToolbarPos,
                            onVideo = { videoUrl = "" },
                            calculatorOpen = calculatorOpen,
                            onToggleCalculator = { calculatorOpen = !calculatorOpen },
                        )
                    }
                    val editorReduceMotion = LocalReduceMotion.current
                    val editorPerfMode = com.pronotes.app.ui.LocalPerformanceMode.current
                    val editorMotionStyle = com.pronotes.app.ui.LocalMotionStyle.current
                    AnimatedVisibility(
                        showSearch,
                        enter = expandVertically(
                            animationSpec = com.pronotes.app.ui.ProMotion.sheetSpring(editorReduceMotion, editorPerfMode, editorMotionStyle),
                        ) + fadeIn(com.pronotes.app.ui.ProMotion.quickTween(editorReduceMotion, 150)),
                        exit = shrinkVertically(
                            animationSpec = com.pronotes.app.ui.ProMotion.quickTween(editorReduceMotion, 140),
                        ) + fadeOut(com.pronotes.app.ui.ProMotion.quickTween(editorReduceMotion, 110)),
                    ) {
                        SearchBar(vm, onClose = { showSearch = false })
                    }
                }
            }

            Row(Modifier.weight(1f).fillMaxWidth()) {
                val pagesReduceMotion = LocalReduceMotion.current
                val pagesPerfMode = com.pronotes.app.ui.LocalPerformanceMode.current
                val pagesMotionStyle = com.pronotes.app.ui.LocalMotionStyle.current
                AnimatedVisibility(
                    showPages && !focus,
                    enter = slideInHorizontally(
                        animationSpec = com.pronotes.app.ui.ProMotion.navOffsetSpring(pagesReduceMotion, pagesPerfMode, pagesMotionStyle),
                    ) { -it } + fadeIn(com.pronotes.app.ui.ProMotion.quickTween(pagesReduceMotion, 150)),
                    exit = slideOutHorizontally(
                        animationSpec = com.pronotes.app.ui.ProMotion.navOffsetSpring(pagesReduceMotion, pagesPerfMode, pagesMotionStyle),
                    ) { -it } + fadeOut(com.pronotes.app.ui.ProMotion.quickTween(pagesReduceMotion, 115)),
                ) {
                    PagesPanel(vm, onJump = { vm.goToPage(it) }, onClose = { showPages = false })
                }
                if (!hideTools && isFixedBar && settings.toolbarDock == ToolbarDock.LEFT) {
                    AdaptiveFixedToolbar(
                        vm = activeEditVm,
                        settings = settings,
                        darkUi = darkUi,
                        activePopoverTool = activePopoverTool,
                        onTogglePopover = { t -> activePopoverTool = if (activePopoverTool == t) null else t },
                        onSelectDock = selectDock,
                        onSelectStyle = selectStyle,
                        onResetPosition = resetToolbarPos,
                        onVideo = { videoUrl = "" },
                        calculatorOpen = calculatorOpen,
                        onToggleCalculator = { calculatorOpen = !calculatorOpen },
                    )
                }

                var areaSize by remember { mutableStateOf(IntSize.Zero) }
                var editorOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
                val viewportTickState = remember { mutableIntStateOf(0) }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached) {
                                val next = coords.positionInWindow()
                                if (editorOriginInWindow == Offset.Unspecified ||
                                    kotlin.math.abs(editorOriginInWindow.x - next.x) > 0.5f ||
                                    kotlin.math.abs(editorOriginInWindow.y - next.y) > 0.5f
                                ) {
                                    editorOriginInWindow = next
                                }
                            }
                        }
                        .onSizeChanged { areaSize = it },
                ) {
                    val primaryPaneSlot = remember(noteId) {
                        androidx.compose.runtime.movableContentOf<Modifier> { paneModifier ->
                            val isSplit = splitNoteId != null
                            val isPrimaryFocused = !isSplit || activeSplitPane == 0
                            val periwinkleAccent = StudioPrism.periwinkle(darkUi)
                            Box(
                                modifier = paneModifier
                                    .then(
                                        if (isSplit) {
                                            Modifier
                                                .pointerInput(noteId) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                                            if (ev.changes.any { it.pressed && !it.previousPressed }) {
                                                                activeSplitPane = 0
                                                            }
                                                        }
                                                    }
                                                }
                                                .border(
                                                    width = if (isPrimaryFocused) 2.dp else 0.dp,
                                                    color = if (isPrimaryFocused) periwinkleAccent.copy(alpha = 0.72f) else Color.Transparent,
                                                    shape = RoundedCornerShape(10.dp),
                                                )
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                if (vm.loaded) {
                                    AndroidView(
                                        modifier = Modifier.fillMaxSize(),
                                        factory = { ctx ->
                                            NoteCanvasView(ctx, object : CanvasHost {
                                                override fun brush(tool: Tool) = vm.brushFor(tool)
                                                override fun activePenType() = vm.penType
                                                override fun shapeKind() = vm.shapeKind
                                                override fun eraserRadius() = vm.eraserRadiusPx(density)
                                                override fun tapeColor() = vm.tapeColor
                                                override fun tapeFreehand() = vm.tapeFreehand
                                                override fun tapeMode() = vm.tapeMode
                                                override fun onFreshInk(page: Int, ink: List<InkItem>) = vm.queueHandwriting(page, ink)
                                                override fun beginEdit(page: Int) = vm.beginEdit(page)
                                                override fun setItems(page: Int, items: List<PageItem>) = vm.setItems(page, items)
                                                override fun commitPageItemsEdit(changes: Map<Int, List<PageItem>>) =
                                                    vm.commitPageItemsEdit(changes)
                                                override fun onSelectionChanged(page: Int, ids: Set<Long>, screenBounds: android.graphics.RectF?) =
                                                    vm.onSelection(page, ids, screenBounds)
                                                override fun onPdfLassoRegion(
                                                    page: Int,
                                                    rect: android.graphics.RectF,
                                                    screenBounds: android.graphics.RectF,
                                                    outline: List<Pt>?,
                                                ) = vm.onPdfLassoRegion(page, rect, screenBounds, outline)
                                                override fun onTextTap(page: Int, x: Float, y: Float, existing: TextItem?) {
                                                    vm.openInlineTextBox(page, x, y, existing)
                                                }
                                                override fun onTextBoxPlace(page: Int, x: Float, y: Float, w: Float, h: Float) {
                                                    vm.openInlineTextBox(page, x, y, existing = null, boxWidth = w, boxHeight = h)
                                                }
                                                override fun isKeyboardMode(): Boolean = vm.keyboardMode
                                                override fun onPageTap(page: Int, x: Float, y: Float) {
                                                    if (vm.keyboardMode) vm.tapToTypeOnPage(page, x, y)
                                                }
                                                override fun onStickyTap(page: Int, x: Float, y: Float, existing: StickyItem?) = vm.openSticky(page, x, y, existing)
                                                override fun onStickyToggleCollapse(page: Int, sticky: StickyItem) = vm.toggleStickyCollapse(page, sticky)
                                                override fun onStickyAutoCollapseOutside(page: Int, x: Float, y: Float) = vm.collapseExpandedStickiesOutside(page, x, y)
                                                override fun onStickyTogglePin(page: Int, sticky: StickyItem) = vm.toggleStickyPin(page, sticky)
                                                override fun onStickyChecklistToggle(page: Int, sticky: StickyItem, lineIndex: Int) =
                                                    vm.toggleStickyCheckLine(page, sticky, lineIndex)
                                                override fun onStickyFlipPage(page: Int, sticky: StickyItem, delta: Int) =
                                                    vm.flipStickyPage(page, sticky, delta)
                                                override fun onStickyJumpNote(page: Int, sticky: StickyItem, delta: Int) {
                                                    vm.jumpToAdjacentSticky(page, sticky.id, delta, openPopup = false)
                                                }
                                                override fun stickyNavStatus(stickyId: Long): Pair<Int, Int>? =
                                                    vm.stickyNavStatus(stickyId)
                                                override fun onStickyAddPage(page: Int, sticky: StickyItem) =
                                                    vm.addStickyPage(page, sticky)
                                                override fun onWebLinkTap(page: Int, x: Float, y: Float, existing: WebLinkItem?) =
                                                    vm.openWebLink(page, x, y, existing)
                                                override fun onTableTap(page: Int, item: TableItem, row: Int, col: Int) =
                                                    vm.openTableEditor(page, item, row, col)
                                                override fun onTableCheckboxToggle(page: Int, item: TableItem, row: Int, col: Int) =
                                                    vm.toggleTableCheckbox(page, item, row, col)
                                                override fun onTableToolTap(page: Int, x: Float, y: Float) =
                                                    vm.openAddTable(page, x, y)
                                                override fun onDiagramTap(page: Int, item: DiagramItem) =
                                                    vm.openDiagramEditor(page, item)
                                                override fun onDiagramToolTap(page: Int, x: Float, y: Float) =
                                                    vm.openAddDiagram(page, x, y)
                                                override fun onMindMapTap(page: Int, x: Float, y: Float, existing: MindNodeItem?) =
                                                    vm.onMindMapTap(page, x, y, existing)
                                                override fun onCurrentPage(index: Int) = vm.onCurrentPage(index)
                                                override fun onPullAddPage() = vm.addPage(atEnd = true)
                                                override fun onAddPageForDrop() = vm.addPage(atEnd = true, autoScroll = false)
                                                override fun undo() = vm.undo()
                                                override fun redo() = vm.redo()
                                                override fun pdfBitmap(page: Page, widthPx: Int, onReady: () -> Unit) = vm.pdfBitmap(page, widthPx, onReady)
                                                override fun pdfCachedWidth(pdfPage: Int) = vm.pdfCachedWidth(pdfPage)
                                                override fun pdfDetail(page: Int) = vm.pdfDetail(page)
                                                override fun tapePattern() = vm.tapePattern
                                                override fun onPenActive(active: Boolean) { vm.penActive = active }
                                                override fun requestDetail(wants: List<Triple<Int, android.graphics.RectF, Float>>, onReady: () -> Unit) =
                                                    vm.requestDetail(wants, onReady)
                                                override fun highlights(page: Int) = vm.highlights(page)
                                                override fun activeHighlight() = vm.activeHighlight()
                                                override fun shapeFill() = vm.shapeFill()
                                                override fun onCircleCandidate(screenBounds: android.graphics.RectF?) = Unit
                                                override fun onCircleSelect(active: Boolean) = vm.circleSelect(active)
                                                override fun linkEnds() = vm.linkEnds()
                                                override fun onAreaPicked(page: Int, rect: android.graphics.RectF) = vm.onAreaPicked(page, rect)
                                                override fun onLinkTarget(page: Int, x: Float, y: Float) = vm.finishLink(page, x, y)
                                                override fun onLinkLongPress(id: String) { vm.linkToDelete = id }
                                                override fun onTextPress(page: Int, x: Float, y: Float) = vm.textPress(page, x, y)
                                                override fun onTextDrag(x: Float, y: Float) = vm.textDrag(x, y)
                                                override fun onTextEnd(screen: android.graphics.RectF?) = vm.textEnd(screen)
                                                override fun onTextClear() { if (vm.textSel != null) vm.clearTextSel() }
                                                override fun textSelection(page: Int) = vm.textSelection(page)
                                                override fun onOpenUrl(url: String) = vm.openExternalUrl(url)
                                                override fun onEraserLifted() = vm.onEraserLifted()
                                                override fun onZoom(percent: Int?) = vm.onZoom(percent)
                                                override fun penProfile(deviceName: String) = store.registerPen(deviceName)
                                                override fun onPenButton(doubleClick: Boolean, x: Float, y: Float, deviceName: String, directAction: com.pronotes.app.data.PenAction?) {
                                                    if (vm.readOnly) return
                                                    val prof = store.registerPen(deviceName)
                                                    when (directAction ?: if (doubleClick) prof.doubleClick else prof.click) {
                                                        PenAction.QUICK_WHEEL -> {
                                                            colorWheelAt = null
                                                            wheelAt = Offset(x, y)
                                                        }
                                                        PenAction.NEXT_COLOR -> {
                                                            wheelAt = null
                                                            colorWheelAt = Offset(x, y)
                                                        }
                                                        PenAction.UNDO -> vm.undo()
                                                        PenAction.TOGGLE_ERASER -> vm.tool = if (vm.tool == Tool.ERASER) Tool.PEN else Tool.ERASER
                                                        PenAction.LAST_TOOL -> vm.swapToPrevious()
                                                        PenAction.NONE -> Unit
                                                    }
                                                }
                                                override fun hoverInk(): Pair<Int, Float>? = vm.hoverInk()
                                                override fun onWriteBoxDoubleTap(page: Int, item: WriteBoxItem) = vm.toggleWriteBox(page, item)
                                                override fun onPlaceWriteBox(page: Int, x: Float, y: Float, w: Float, h: Float) = vm.placeWriteBox(page, x, y, w, h)
                                                override fun onAutoConvertWriteBox(page: Int, boxId: Long) = vm.autoConvertWriteBox(page, boxId)
                                                override fun onSelectWriteBox(page: Int, boxId: Long?) = vm.selectWriteBox(page, boxId)
                                                override fun readAloudLineRects(page: Int, sentence: String) = vm.readAloudLineRects(page, sentence)
                                                override fun readAloudLetterTrack(page: Int, sentence: String) = vm.readAloudLetterTrack(page, sentence)
                                                override fun onHint(message: String) = vm.showHint(message)
                                                override fun onScribbleErased() = vm.onScribbleErased()
                                                override fun onQuickConvertInk(page: Int, ids: Set<Long>) {
                                                    vm.convertSelectionToText()
                                                }
                                                override fun onEmptyPageLongPress(page: Int, x: Float, y: Float, screenX: Float, screenY: Float) {
                                                    if (!vm.readOnly) {
                                                        quickInsert = QuickInsertRequest(page, x, y, screenX, screenY)
                                                    }
                                                }
                                            }).also {
                                                it.renderer = vm.renderer().apply {
                                                    stickyNavLookup = { id -> vm.stickyNavStatus(id) }
                                                }
                                                it.settings = settings
                                                it.tool = vm.tool
                                                var lastViewportItems: List<PageItem>? = null
                                                var hasEmbeddedWebPage = false
                                                it.onViewportChanged = {
                                                    val items = vm.currentPage?.items
                                                    if (items !== lastViewportItems) {
                                                        lastViewportItems = items
                                                        hasEmbeddedWebPage = items?.any { item -> item is WebLinkItem && item.embedded } == true
                                                    }
                                                    if (hasEmbeddedWebPage || vm.manualExtendMode) {
                                                        viewportTickState.intValue++
                                                    }
                                                }
                                                canvas = it
                                            }
                                        },
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize().background(workspaceBg))
                                }
                                if (isSplit) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !vm.penActive,
                                        enter = fadeIn() + scaleIn(initialScale = 0.94f),
                                        exit = fadeOut() + scaleOut(targetScale = 0.94f),
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 10.dp, start = 8.dp, end = 8.dp),
                                    ) {
                                        SplitPaneFocusBadge(
                                            title = vm.title,
                                            pageIndex = vm.pageIndex,
                                            pageCount = vm.pages.size,
                                            focused = isPrimaryFocused,
                                            accent = periwinkleAccent,
                                            darkUi = darkUi,
                                            readOnly = vm.readOnly,
                                            onFocus = { activeSplitPane = 0 },
                                            onAddPage = { vm.addPage(atEnd = true) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val activeSplitId = splitNoteId
                    if (activeSplitId == null) {
                        primaryPaneSlot(Modifier.fillMaxSize())
                    } else {
                        val safeRatio = splitRatio.coerceIn(0.24f, 0.76f)
                        val containerExtentPx = if (splitVertical) areaSize.height.toFloat() else areaSize.width.toFloat()
                        if (splitVertical) {
                            Column(Modifier.fillMaxSize()) {
                                if (!splitSwapped) {
                                    primaryPaneSlot(Modifier.fillMaxWidth().weight(safeRatio))
                                } else {
                                    SplitSecondaryCanvasPane(
                                        splitNoteId = activeSplitId,
                                        primaryVm = vm,
                                        settings = settings,
                                        darkUi = darkUi,
                                        focused = activeSplitPane == 1,
                                        onFocus = { activeSplitPane = 1 },
                                        onBindVm = { sVm, sCanvas ->
                                            splitVmRef = sVm
                                            splitCanvasRef = sCanvas
                                        },
                                        modifier = Modifier.fillMaxWidth().weight(safeRatio),
                                    )
                                }
                                SplitDividerHandle(
                                    vertical = true,
                                    ratio = safeRatio,
                                    containerExtentPx = containerExtentPx,
                                    darkUi = darkUi,
                                    onRatioChange = { splitRatio = it },
                                    onSwapPanes = { splitSwapped = !splitSwapped },
                                    onToggleOrientation = { splitVertical = !splitVertical },
                                    onPickSecondNote = { splitPickerOpen = true },
                                    onCloseSplit = {
                                        splitVmRef?.onRequestCommitText?.invoke()
                                        splitVmRef?.saveNow()
                                        splitNoteId = null
                                        activeSplitPane = 0
                                    },
                                )
                                if (!splitSwapped) {
                                    SplitSecondaryCanvasPane(
                                        splitNoteId = activeSplitId,
                                        primaryVm = vm,
                                        settings = settings,
                                        darkUi = darkUi,
                                        focused = activeSplitPane == 1,
                                        onFocus = { activeSplitPane = 1 },
                                        onBindVm = { sVm, sCanvas ->
                                            splitVmRef = sVm
                                            splitCanvasRef = sCanvas
                                        },
                                        modifier = Modifier.fillMaxWidth().weight(1f - safeRatio),
                                    )
                                } else {
                                    primaryPaneSlot(Modifier.fillMaxWidth().weight(1f - safeRatio))
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxSize()) {
                                if (!splitSwapped) {
                                    primaryPaneSlot(Modifier.fillMaxHeight().weight(safeRatio))
                                } else {
                                    SplitSecondaryCanvasPane(
                                        splitNoteId = activeSplitId,
                                        primaryVm = vm,
                                        settings = settings,
                                        darkUi = darkUi,
                                        focused = activeSplitPane == 1,
                                        onFocus = { activeSplitPane = 1 },
                                        onBindVm = { sVm, sCanvas ->
                                            splitVmRef = sVm
                                            splitCanvasRef = sCanvas
                                        },
                                        modifier = Modifier.fillMaxHeight().weight(safeRatio),
                                    )
                                }
                                SplitDividerHandle(
                                    vertical = false,
                                    ratio = safeRatio,
                                    containerExtentPx = containerExtentPx,
                                    darkUi = darkUi,
                                    onRatioChange = { splitRatio = it },
                                    onSwapPanes = { splitSwapped = !splitSwapped },
                                    onToggleOrientation = { splitVertical = !splitVertical },
                                    onPickSecondNote = { splitPickerOpen = true },
                                    onCloseSplit = {
                                        splitVmRef?.onRequestCommitText?.invoke()
                                        splitVmRef?.saveNow()
                                        splitNoteId = null
                                        activeSplitPane = 0
                                    },
                                )
                                if (!splitSwapped) {
                                    SplitSecondaryCanvasPane(
                                        splitNoteId = activeSplitId,
                                        primaryVm = vm,
                                        settings = settings,
                                        darkUi = darkUi,
                                        focused = activeSplitPane == 1,
                                        onFocus = { activeSplitPane = 1 },
                                        onBindVm = { sVm, sCanvas ->
                                            splitVmRef = sVm
                                            splitCanvasRef = sCanvas
                                        },
                                        modifier = Modifier.fillMaxHeight().weight(1f - safeRatio),
                                    )
                                } else {
                                    primaryPaneSlot(Modifier.fillMaxHeight().weight(1f - safeRatio))
                                }
                            }
                        }
                    }

                    // Live interactive embedded web pages anchored directly on the note page
                    EmbeddedWebPagesOverlay(
                        vm = vm,
                        canvas = canvas,
                        areaSize = areaSize,
                        viewportTick = { viewportTickState.intValue },
                    )

                    // Interactive manual page-extend overlay with draggable edge handles + precision controls
                    if (settings.quickPens && !hideTools && !activeEditVm.manualExtendMode && !activeEditVm.readOnly) QuickPenBoxes(activeEditVm, settings)
                    PageExtendOverlay(
                        vm = vm,
                        canvas = canvas,
                        areaSize = areaSize,
                        viewportTick = { viewportTickState.intValue },
                    )

                    EditorHandwritingGlowOverlay(
                        vm = vm,
                        canvas = canvas,
                        reduceMotion = reduceMotion,
                        reduceEffects = reduceEffects,
                    )


                    // State<Float> is read ONLY inside graphicsLayer blocks below — zero recompositions on pen down/up!
                    val overlayFadeState = animateFloatAsState(
                        targetValue = if (vm.penActive) 0.14f else 1f,
                        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else tween(200),
                        label = "ov",
                    )

                    // Top-Left Floating Undo / Redo + Reset view Pill (scoped so scrolling pages never recomposes EditorScreen)
                    EditorFloatingUndoPill(
                        vm = activeEditVm,
                        canvas = activeEditCanvas,
                        focus = focus,
                        isFixedBar = isFixedBar,
                        hideTools = hideTools,
                        reduceEffects = reduceEffects,
                        overlayFade = { overlayFadeState.value },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 12.dp),
                    )

                    // Floating pill / Compact toolbar state & strict bounds clamping
                    var dockSize by remember { mutableStateOf(IntSize.Zero) }
                    var dockDragging by remember { mutableStateOf(false) }
                    var liveDragDelta by remember { mutableStateOf(Offset.Zero) }

                    val isVerticalDock = settings.toolbarDock == ToolbarDock.LEFT || settings.toolbarDock == ToolbarDock.RIGHT
                    val marginPx = (12f * density).roundToInt()
                    val undoClearPx = (144f * density).roundToInt()
                    val statusPadPx = with(LocalDensity.current) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx().roundToInt() }
                    val navPadPx = 0 // Outer editor already consumes navigation-bar insets.
                    val topSafePx = if (focus) statusPadPx + marginPx else marginPx
                    val bottomSafePx = navPadPx + marginPx

                    val parsedPos = remember(settings.toolbarPos) {
                        val parts = settings.toolbarPos.split(',')
                        val fx = parts.getOrNull(0)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
                        val fy = parts.getOrNull(1)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.03f
                        fx to fy
                    }

                    val effDockW = remember(isVerticalDock, dockSize.width, density) {
                        if (isVerticalDock) (62f * density).roundToInt()
                        else if (dockSize.width > 0) dockSize.width else (340f * density).roundToInt()
                    }
                    val effDockH = remember(isVerticalDock, dockSize.height, areaSize.height, density) {
                        if (isVerticalDock) {
                            val measured = if (dockSize.height > 0) dockSize.height else (340f * density).roundToInt()
                            val maxAllowed = (areaSize.height - topSafePx - bottomSafePx).coerceAtLeast((180f * density).roundToInt())
                            measured.coerceAtMost(maxAllowed)
                        } else if (dockSize.height > 0) {
                            dockSize.height
                        } else {
                            (60f * density).roundToInt()
                        }
                    }

                    val pillSizeEst = IntSize(effDockW, effDockH)
                    val baseDockOffset = remember(areaSize, pillSizeEst, settings.toolbarDock, parsedPos, marginPx, topSafePx, bottomSafePx, undoClearPx) {
                        if (areaSize.width <= 0 || areaSize.height <= 0) {
                            IntOffset(undoClearPx, topSafePx)
                        } else {
                            val desired = when (settings.toolbarDock) {
                                ToolbarDock.TOP -> IntOffset(maxOf(undoClearPx, (areaSize.width - effDockW) / 2), topSafePx)
                                ToolbarDock.BOTTOM -> IntOffset((areaSize.width - effDockW) / 2, areaSize.height - effDockH - bottomSafePx)
                                ToolbarDock.LEFT -> IntOffset(marginPx, ((areaSize.height - effDockH) / 2).coerceAtLeast((72f * density).roundToInt()))
                                ToolbarDock.RIGHT -> IntOffset(areaSize.width - effDockW - marginPx, (areaSize.height - effDockH) / 2)
                                ToolbarDock.FREE -> return@remember ToolbarGeometry.normalizedToOffset(
                                    parsedPos.first, parsedPos.second, pillSizeEst, areaSize, marginPx, topSafePx, bottomSafePx,
                                )
                            }
                            ToolbarGeometry.clampFloatingOffset(desired.x, desired.y, pillSizeEst, areaSize, marginPx, topSafePx, bottomSafePx)
                        }
                    }

                    val activeDockOffset = remember(baseDockOffset, dockDragging, liveDragDelta, areaSize, pillSizeEst, marginPx, topSafePx, bottomSafePx) {
                        if (!dockDragging || areaSize.width <= 0) {
                            baseDockOffset
                        } else {
                            ToolbarGeometry.clampFloatingOffset(
                                desiredX = baseDockOffset.x + liveDragDelta.x.roundToInt(),
                                desiredY = baseDockOffset.y + liveDragDelta.y.roundToInt(),
                                pillSize = pillSizeEst,
                                areaSize = areaSize,
                                marginPx = marginPx,
                                topSafePx = topSafePx,
                                bottomSafePx = bottomSafePx,
                            )
                        }
                    }

                    if (!hideTools && !isFixedBar) {

                        val animatedDockOffset = androidx.compose.animation.core.animateIntOffsetAsState(
                            targetValue = activeDockOffset,
                            animationSpec = if (dockDragging || reduceMotion) androidx.compose.animation.core.snap() else com.pronotes.app.ui.ProMotion.snappySpring(false, com.pronotes.app.ui.LocalPerformanceMode.current, com.pronotes.app.ui.LocalMotionStyle.current),
                            label = "dockOffset",
                        )
                        FloatingToolbarPill(
                            vm = activeEditVm,
                            settings = settings,
                            darkUi = darkUi,
                            area = areaSize,
                            overlayFade = { overlayFadeState.value },
                            activePopoverTool = activePopoverTool,
                            onTogglePopover = { t -> activePopoverTool = if (activePopoverTool == t) null else t },
                            onDragStart = {
                                dockDragging = true
                                liveDragDelta = Offset.Zero
                            },
                            onDragDelta = { delta -> liveDragDelta = delta },
                            onDragEnd = {
                                val finalPos = ToolbarGeometry.clampFloatingOffset(
                                    desiredX = baseDockOffset.x + liveDragDelta.x.roundToInt(),
                                    desiredY = baseDockOffset.y + liveDragDelta.y.roundToInt(),
                                    pillSize = pillSizeEst,
                                    areaSize = areaSize,
                                    marginPx = marginPx,
                                    topSafePx = topSafePx,
                                    bottomSafePx = bottomSafePx,
                                )
                                dockDragging = false
                                liveDragDelta = Offset.Zero
                                if (areaSize.width > 0 && areaSize.height > 0) {
                                    val centerX = (finalPos.x + effDockW / 2f) / areaSize.width
                                    val centerY = (finalPos.y + effDockH / 2f) / areaSize.height
                                    val availW = (areaSize.width - effDockW - marginPx * 2).coerceAtLeast(1).toFloat()
                                    val availH = (areaSize.height - effDockH - topSafePx - bottomSafePx).coerceAtLeast(1).toFloat()
                                    val nx = ((finalPos.x - marginPx) / availW).coerceIn(0f, 1f)
                                    val ny = ((finalPos.y - topSafePx) / availH).coerceIn(0f, 1f)
                                    val leftEdge = finalPos.x <= marginPx + 48 * density
                                    val rightEdge = finalPos.x + effDockW >= areaSize.width - marginPx - 48 * density
                                    val topEdge = finalPos.y <= topSafePx + 40 * density
                                    val bottomEdge = finalPos.y + effDockH >= areaSize.height - bottomSafePx - 40 * density
                                    val nextDock = when {
                                        leftEdge || centerX < 0.25f -> ToolbarDock.LEFT
                                        rightEdge || centerX > 0.75f -> ToolbarDock.RIGHT
                                        topEdge || centerY < 0.14f -> ToolbarDock.TOP
                                        bottomEdge || centerY > 0.86f -> ToolbarDock.BOTTOM
                                        else -> ToolbarDock.FREE
                                    }
                                    val snappedNx = when (nextDock) {
                                        ToolbarDock.LEFT -> 0f
                                        ToolbarDock.RIGHT -> 1f
                                        else -> nx
                                    }
                                    vm.notebookSettings.update {
                                        it.copy(
                                            toolbarDock = nextDock,
                                            toolbarPos = String.format(Locale.US, "%.3f,%.3f", snappedNx, ny),
                                        )
                                    }
                                }
                            },
                            onSelectDock = selectDock,
                            onSelectStyle = selectStyle,
                            onResetPosition = resetToolbarPos,
                            onVideo = { videoUrl = "" },
                            calculatorOpen = calculatorOpen,
                            onToggleCalculator = { calculatorOpen = !calculatorOpen },
                            modifier = Modifier
                                .offset { animatedDockOffset.value }
                                .onSizeChanged { dockSize = it },
                        )
                    }

                    // Anchored Caret Tool Settings Sheet: simultaneous open & close transition anchored to the clicked tool button
                    var displayedPopover by remember { mutableStateOf<Tool?>(null) }
                    LaunchedEffect(activePopoverTool) {
                        if (activePopoverTool != null) {
                            displayedPopover = activePopoverTool
                        } else if (displayedPopover != null) {
                            kotlinx.coroutines.delay(if (reduceMotion) 0L else 175L)
                            if (activePopoverTool == null) displayedPopover = null
                        }
                    }
                    displayedPopover?.let { popoverTool ->
                        val activeForGeom = activePopoverTool ?: popoverTool
                        var popoverSize by remember { mutableStateOf(IntSize.Zero) }
                        val popW = if (popoverSize.width > 0) popoverSize.width else (340f * density).roundToInt()
                        val popH = if (popoverSize.height > 0) popoverSize.height else (420f * density).roundToInt()
                        val gapPx = (8f * density).roundToInt()
                        val toolAnchorRect = toolAnchors[activeForGeom]
                        val anchorInArea = if (toolAnchorRect != null && editorOriginInWindow != Offset.Unspecified) {
                            toolAnchorRect.center - editorOriginInWindow
                        } else null

                        val (caretSide, desiredPopX, desiredPopY) = if (isFixedBar) {
                            when (settings.toolbarDock) {
                                ToolbarDock.LEFT -> Triple(
                                    PopoverCaretSide.LEFT,
                                    marginPx,
                                    ((anchorInArea?.y?.roundToInt() ?: (areaSize.height / 2)) - popH / 2),
                                )
                                ToolbarDock.RIGHT -> Triple(
                                    PopoverCaretSide.RIGHT,
                                    areaSize.width - popW - marginPx,
                                    ((anchorInArea?.y?.roundToInt() ?: (areaSize.height / 2)) - popH / 2),
                                )
                                ToolbarDock.BOTTOM -> Triple(
                                    PopoverCaretSide.BOTTOM,
                                    ((anchorInArea?.x?.roundToInt() ?: (areaSize.width / 2)) - popW / 2),
                                    areaSize.height - popH - marginPx,
                                )
                                else -> Triple(
                                    PopoverCaretSide.TOP,
                                    ((anchorInArea?.x?.roundToInt() ?: (areaSize.width / 2)) - popW / 2),
                                    marginPx,
                                )
                            }
                        } else {
                            val dockCenterX = anchorInArea?.x?.roundToInt() ?: (activeDockOffset.x + dockSize.width / 2)
                            val dockCenterY = anchorInArea?.y?.roundToInt() ?: (activeDockOffset.y + dockSize.height / 2)
                            val placeRight = isVerticalDock && activeDockOffset.x < areaSize.width / 2
                            val placeLeft = isVerticalDock && !placeRight
                            val placeAbove = !isVerticalDock && (activeDockOffset.y + dockSize.height / 2) > areaSize.height / 2
                            when {
                                placeRight -> Triple(PopoverCaretSide.LEFT, activeDockOffset.x + dockSize.width + gapPx, dockCenterY - popH / 2)
                                placeLeft -> Triple(PopoverCaretSide.RIGHT, activeDockOffset.x - popW - gapPx, dockCenterY - popH / 2)
                                placeAbove -> Triple(PopoverCaretSide.BOTTOM, dockCenterX - popW / 2, activeDockOffset.y - popH - gapPx)
                                else -> Triple(PopoverCaretSide.TOP, dockCenterX - popW / 2, activeDockOffset.y + dockSize.height + gapPx)
                            }
                        }

                        val popOffset = ToolbarGeometry.clampFloatingOffset(
                            desiredX = desiredPopX,
                            desiredY = desiredPopY,
                            pillSize = IntSize(popW, popH),
                            areaSize = areaSize,
                            marginPx = marginPx,
                            topSafePx = marginPx,
                            bottomSafePx = bottomSafePx,
                        )
                        val anchorInPopup = anchorInArea?.let {
                            Offset(it.x - popOffset.x.toFloat(), it.y - popOffset.y.toFloat())
                        }

                        Popup(
                            alignment = Alignment.TopStart,
                            offset = popOffset,
                            onDismissRequest = { activePopoverTool = null },
                            properties = PopupProperties(focusable = true),
                        ) {
                            com.pronotes.app.ui.ApplySmoothBlurredPopupWindow(com.pronotes.app.ui.LocalLiveBlur.current && !com.pronotes.app.ui.LocalReduceEffects.current)
                            Box(Modifier.onSizeChanged { popoverSize = it }) {
                                androidx.compose.animation.AnimatedContent(
                                    targetState = activeForGeom,
                                    transitionSpec = {
                                        if (reduceMotion) {
                                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.snap()) togetherWith
                                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.snap())
                                        } else {
                                            (androidx.compose.animation.fadeIn(tween(170)) +
                                                androidx.compose.animation.scaleIn(
                                                    initialScale = 0.88f,
                                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                                                )) togetherWith
                                                (androidx.compose.animation.fadeOut(tween(130)) +
                                                    androidx.compose.animation.scaleOut(targetScale = 0.88f, animationSpec = tween(130)))
                                        }
                                    },
                                    label = "toolPopoverSwitch",
                                ) { targetTool ->
                                    ToolPopoverCard(
                                        tool = targetTool,
                                        visible = activePopoverTool != null,
                                        vm = activeEditVm,
                                        darkUi = darkUi,
                                        caretSide = caretSide,
                                        anchorInPopup = anchorInPopup,
                                        onBrowseStickers = { showStickers = true },
                                        onPickImage = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        onPickImageAsPage = { matchAspect ->
                                            imageAsPageMatchAspect = matchAspect
                                            pickImagesAsPages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        onSelectionConverted = { newId ->
                                            activeEditCanvas?.selectItems(activeEditVm.selectionPage, setOf(newId))
                                        },
                                        onDismiss = { activePopoverTool = null },
                                    )
                                }
                            }
                        }
                    }

                    // Floating Selection (Lasso) contextual menu (scoped so dragging/scrolling selection never recomposes EditorScreen)
                    EditorSelectionMenuOverlay(
                        vm = vm,
                        canvas = canvas,
                        areaSize = areaSize,
                        density = density,
                        reduceMotion = reduceMotion,
                        onShareImage = {
                            scope.launch { vm.selectionImage()?.let { shareBitmap(context, it, vm.title + " selection") } }
                        },
                    )

                    // Floating On-Canvas Write Box Studio Bar (animated open & close)
                    val activeWb = vm.activeWriteBox()
                    var lastActiveWb by remember { mutableStateOf<WriteBoxItem?>(null) }
                    if (activeWb != null) lastActiveWb = activeWb
                    val wbAtTop = settings.toolbarDock == ToolbarDock.BOTTOM
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeWb != null && !focus,
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = !wbAtTop, fromTop = wbAtTop),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = !wbAtTop, fromTop = wbAtTop),
                        modifier = Modifier
                            .align(if (wbAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                            .padding(
                                top = if (wbAtTop) 14.dp else 0.dp,
                                bottom = if (wbAtTop) 0.dp else 16.dp,
                                start = 12.dp,
                                end = 12.dp,
                            ),
                    ) {
                        val box = activeWb ?: lastActiveWb ?: return@AnimatedVisibility
                        WriteBoxStudioBar(
                            vm = vm,
                            box = box,
                            pageIndex = vm.activeWriteBoxPage,
                            darkUi = darkUi,
                        )
                    }

                    // Zoom indicator pill (scoped so pinch-zoom never recomposes EditorScreen)
                    EditorZoomIndicatorOverlay(
                        vm = vm,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 48.dp),
                    )

                    // Exit Focus Mode button (animated open & close)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = focus,
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromTop = true),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromTop = true),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(12.dp),
                    ) {
                        AppPill(
                            onClick = { focus = false },
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            ProIconView(ProIcon.CLOSE, LocalContentColor.current, Modifier.size(20.dp))
                        }
                    }

                    // Long-press on PDF text: copy, highlight, underline, strike, search, share (anchored open & close)
                    var lastTextMenu by remember { mutableStateOf<android.graphics.RectF?>(null) }
                    if (vm.textMenu != null) lastTextMenu = vm.textMenu
                    val textAbove = (lastTextMenu?.top ?: 0f) - 64f * density >= 8f
                    androidx.compose.animation.AnimatedVisibility(
                        visible = vm.textMenu != null,
                        enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.snap()) else fadeIn(tween(150)) + scaleIn(
                            initialScale = 0.35f,
                            transformOrigin = TransformOrigin(0.5f, if (textAbove) 1f else 0f),
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 520f),
                        ),
                        exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.snap()) else fadeOut(tween(145)) + scaleOut(
                            targetScale = 0.35f,
                            transformOrigin = TransformOrigin(0.5f, if (textAbove) 1f else 0f),
                            animationSpec = tween(145),
                        ),
                    ) {
                        val r = vm.textMenu ?: lastTextMenu ?: return@AnimatedVisibility
                        val clip = LocalClipboardManager.current
                        val menuFg = MaterialTheme.colorScheme.onSurface
                        AppSurface(
                            role = SurfaceRole.Popover,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            contentColor = menuFg,
                            shape = appPillShape(),
                            shadowElevation = 10.dp,
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier.offset {
                                val y = (r.top - 64 * density).let { if (it < 8) r.bottom + 12 * density else it }
                                IntOffset(
                                    r.left.roundToInt().coerceIn(8, (areaSize.width - 360 * density).roundToInt().coerceAtLeast(8)),
                                    y.roundToInt(),
                                )
                            },
                        ) {
                            Row(
                                Modifier
                                    .widthIn(max = 640.dp)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = {
                                    vm.textSel?.text?.let { clip.setText(AnnotatedString(it)) }
                                    vm.clearTextSel()
                                }) { Text("Copy", color = menuFg) }
                                listOf(0xFFFFE066, 0xFF8CE99A, 0xFF74C0FC, 0xFFFFA8A8).forEach { c ->
                                    Box(
                                        Modifier
                                            .padding(3.dp)
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(c))
                                            .clickable { vm.highlightTextSel(c.toInt()) },
                                    )
                                }
                                TextButton(onClick = { vm.lineTextSel(strike = false) }) { Text("Underline", color = menuFg) }
                                TextButton(onClick = { vm.lineTextSel(strike = true) }) { Text("Strike", color = menuFg) }
                                TextButton(onClick = {
                                    val q = vm.textSel?.text ?: ""
                                    vm.clearTextSel()
                                    showSearch = true
                                    vm.search(q)
                                }) { Text("Search", color = menuFg) }
                                TextButton(onClick = {
                                    val q = vm.textSel?.text ?: ""
                                    vm.clearTextSel()
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, q),
                                            "Share",
                                        ),
                                    )
                                }) { Text("Share", color = menuFg) }
                            }
                        }
                    }

                    // Empty-region lasso overlay for both notebooks & PDFs (anchored open & close)
                    var lastPdfRegionSel by remember { mutableStateOf<EditorViewModel.PdfRegionSelection?>(null) }
                    if (vm.pdfRegionSel != null) lastPdfRegionSel = vm.pdfRegionSel
                    val pdfRegionOrigin = lastPdfRegionSel?.screenBounds?.let { b ->
                        if (areaSize.width > 0 && areaSize.height > 0) {
                            TransformOrigin(
                                (b.centerX() / areaSize.width).coerceIn(0f, 1f),
                                (b.centerY() / areaSize.height).coerceIn(0f, 1f),
                            )
                        } else TransformOrigin.Center
                    } ?: TransformOrigin.Center
                    androidx.compose.animation.AnimatedVisibility(
                        visible = vm.pdfRegionSel != null,
                        enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.snap()) else fadeIn(tween(155)) + scaleIn(
                            initialScale = 0.35f,
                            transformOrigin = pdfRegionOrigin,
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 500f),
                        ),
                        exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.snap()) else fadeOut(tween(145)) + scaleOut(
                            targetScale = 0.35f,
                            transformOrigin = pdfRegionOrigin,
                            animationSpec = tween(145),
                        ),
                    ) {
                        val sel = vm.pdfRegionSel ?: lastPdfRegionSel ?: return@AnimatedVisibility
                        val r = sel.screenBounds
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(sel) {
                                    detectTapGestures { vm.clearPdfRegionSel() }
                                },
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(12f, 9f),
                                    0f,
                                )
                                drawRect(
                                    color = Color(0x14000000),
                                    topLeft = androidx.compose.ui.geometry.Offset(r.left, r.top),
                                    size = androidx.compose.ui.geometry.Size(r.width().coerceAtLeast(1f), r.height().coerceAtLeast(1f)),
                                )
                                drawRect(
                                    color = Color.Black,
                                    topLeft = androidx.compose.ui.geometry.Offset(r.left, r.top),
                                    size = androidx.compose.ui.geometry.Size(r.width().coerceAtLeast(1f), r.height().coerceAtLeast(1f)),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f * density, pathEffect = dash),
                                )
                            }
                            val regionFg = MaterialTheme.colorScheme.onSurface
                            AppSurface(
                                role = SurfaceRole.Popover,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                contentColor = regionFg,
                                shape = RoundedCornerShape(14.dp),
                                shadowElevation = 10.dp,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.offset {
                                    val y = (r.top - 60f * density).let { if (it < 8f) r.bottom + 12f * density else it }
                                    IntOffset(
                                        r.left.roundToInt().coerceIn(8, (areaSize.width - 340f * density).roundToInt().coerceAtLeast(8)),
                                        y.roundToInt().coerceIn(8, (areaSize.height - 64f * density).roundToInt().coerceAtLeast(8)),
                                    )
                                },
                            ) {
                                Row(
                                    Modifier
                                        .widthIn(max = 640.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextButton(onClick = {
                                        vm.cutPdfRegion { p, id -> canvas?.selectItems(p, setOf(id)) }
                                    }) {
                                        Icon(Icons.Outlined.ContentCut, null, Modifier.size(16.dp), tint = ProButtonPalette.ElectricBlue)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Cut", color = regionFg, fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(onClick = { vm.copyPdfRegionImage() }) {
                                        Text("Copy", color = regionFg)
                                    }
                                    if (sel.extractedText.isNotBlank()) {
                                        TextButton(onClick = { vm.copyPdfRegionText() }) {
                                            Text("Copy text", color = regionFg)
                                        }
                                    }
                                    listOf(0xFFFFE066, 0xFF8CE99A, 0xFF74C0FC).forEach { c ->
                                        Box(
                                            Modifier
                                                .padding(3.dp)
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(Color(c))
                                                .clickable { vm.highlightPdfRegion(c.toInt()) },
                                        )
                                    }
                                    TextButton(onClick = { vm.savePdfRegionAsSticker() }) {
                                        Text("Sticker", color = regionFg)
                                    }
                                    IconButton(
                                        onClick = { vm.clearPdfRegionSel() },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Icons.Filled.Close, "Dismiss lasso region", tint = regionFg.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Subtle auto-dismissing status toast (animated open & close + readable in both light & dark themes)
                    var lastToastMsg by remember { mutableStateOf<String?>(null) }
                    if (vm.toast != null) lastToastMsg = vm.toast
                    androidx.compose.animation.AnimatedVisibility(
                        visible = vm.toast != null,
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 112.dp),
                    ) {
                        val msg = vm.toast ?: lastToastMsg ?: return@AnimatedVisibility
                        AppSurface(
                            role = SurfaceRole.Popover,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = appPillShape(),
                            onClick = { vm.dismissToast() },
                            contentPadding = PaddingValues(
                                start = 18.dp,
                                end = if (vm.toastActionLabel != null) 10.dp else 18.dp,
                                top = 8.dp,
                                bottom = 8.dp,
                            ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(msg, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                val actionLabel = vm.toastActionLabel
                                val action = vm.toastAction
                                if (actionLabel != null && action != null) {
                                    TextButton(
                                        onClick = {
                                            action()
                                            vm.dismissToast()
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            actionLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ProButtonPalette.ElectricBlue,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mind-map contextual bottom strip (animated open & close)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !focus && !vm.readOnly && (vm.tool == Tool.MINDMAP || vm.activeMindNodeId != null),
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 18.dp)
                            .graphicsLayer { alpha = overlayFadeState.value },
                    ) {
                        val selNode = vm.selectedMindNode()
                        val hasKids = selNode != null && vm.currentPage?.items?.any { it is MindNodeItem && it.parentId == selNode.id } == true
                        AppSurface(
                            role = SurfaceRole.Chrome,
                            shape = appPillShape(),
                            shadowElevation = 6.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (selNode != null) {
                                    TextButton(onClick = { vm.openEditSelectedMindNode() }) { Text("Edit") }
                                    TextButton(onClick = { vm.addChildMindNode() }) { Text("+ Child") }
                                    if (selNode.parentId != null) {
                                        TextButton(onClick = { vm.addSiblingMindNode() }) { Text("+ Sibling") }
                                    }
                                    if (hasKids) {
                                        TextButton(onClick = { vm.toggleCollapseMindNode(selNode.id) }) {
                                            Icon(if (selNode.collapsed) Icons.Outlined.UnfoldMore else Icons.Outlined.UnfoldLess, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (selNode.collapsed) "Expand" else "Collapse")
                                        }
                                    }
                                    TextButton(onClick = { vm.deleteMindNode(selNode.id) }) {
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                    Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(18.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                }
                                TextButton(onClick = { vm.moveMindSubtree = !vm.moveMindSubtree }) {
                                    Text(
                                        if (vm.moveMindSubtree) "Subtree: On" else "Subtree",
                                        color = if (vm.moveMindSubtree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                EditorViewModel.MindLayout.entries.forEach { layout ->
                                    TextButton(onClick = { vm.autoLayoutMindMap(layout) }) { Text(layout.label) }
                                }
                                TextButton(onClick = { vm.fitMindMapToView() }) {
                                    ProIconView(ProIcon.FIT_MAP, MaterialTheme.colorScheme.primary, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Fit Map")
                                }
                                TextButton(onClick = { vm.exportMindMapOutlineToPage() }) { Text("Outline") }
                                TextButton(onClick = { vm.flashcardsFromMindMap() }) { Text("Cards") }
                            }
                        }
                    }

                    // Reading Mode (Read-Only): eye-comfort tint overlay + floating frosted reader controls
                    var readingTintMode by remember { mutableIntStateOf(0) } // 0 = Normal, 1 = Warm Sepia, 2 = Night Dim
                    if (vm.readOnly && readingTintMode != 0) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    when (readingTintMode) {
                                        1 -> Color(0x28D99B4E)
                                        else -> Color(0x4505070D)
                                    },
                                ),
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = vm.readOnly && !focus,
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromTop = true),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromTop = true),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        val readerScheme = MaterialTheme.colorScheme
                        val curPageNum = vm.pageIndex + 1
                        val totalPageNum = vm.pages.size.coerceAtLeast(1)
                        val tintLabel = when (readingTintMode) {
                            1 -> "Warm"
                            2 -> "Dim"
                            else -> "Day"
                        }
                        AppSurface(
                            role = SurfaceRole.Chrome,
                            shape = if (studioPrism) CircleShape else RoundedCornerShape(28.dp),
                            containerColor = readerScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                            borderColor = if (studioPrism) null else readerScheme.outlineVariant.copy(alpha = 0.55f),
                            shadowElevation = if (studioPrism) 12.dp else 10.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    enabled = vm.pageIndex > 0,
                                    onClick = {
                                        val prev = (vm.pageIndex - 1).coerceAtLeast(0)
                                        canvas?.scrollToPage(prev, animate = true)
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.ChevronLeft,
                                        contentDescription = "Previous page",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                TextButton(
                                    onClick = { goTo = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        if (studioPrism) {
                                            "${curPageNum.toString().padStart(2, '0')} / ${totalPageNum.toString().padStart(2, '0')}"
                                        } else {
                                            "$curPageNum / $totalPageNum"
                                        },
                                        style = if (studioPrism) {
                                            MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                fontFeatureSettings = "tnum",
                                            )
                                        } else {
                                            MaterialTheme.typography.labelLarge
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                IconButton(
                                    enabled = vm.pageIndex < vm.pages.lastIndex,
                                    onClick = {
                                        val next = (vm.pageIndex + 1).coerceAtMost(vm.pages.lastIndex)
                                        canvas?.scrollToPage(next, animate = true)
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.ChevronRight,
                                        contentDescription = "Next page",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(readerScheme.outlineVariant.copy(alpha = 0.5f)),
                                )
                                TextButton(
                                    onClick = { readingTintMode = (readingTintMode + 1) % 3 },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        if (studioPrism) tintLabel.uppercase() else tintLabel,
                                        style = if (studioPrism) {
                                            MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                letterSpacing = 0.7.sp,
                                            )
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                AppPill(
                                    selected = true,
                                    onClick = {
                                        readingTintMode = 0
                                        vm.toggleReadOnly()
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.Edit, null, Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Bottom-Left Page Indicator Pill (animated open & close)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !focus && !vm.readOnly && settings.pageNumbers,
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            .craftElement("Page indicator"),
                    ) {
                        EditorPageIndicatorPill(
                            vm = vm,
                            darkUi = darkUi,
                            overlayFade = { overlayFadeState.value },
                            onGoTo = { goTo = true },
                        )
                    }

                    // Draggable Study Timer (defaulting to bottom-right 0.86, 0.92)
                    if (settings.studyTimer || focus) {
                        StudyTimer(vm, focus, settings, areaSize)
                    }
                    if (studyTools) {
                        StudyToolsDialog(
                            vm, settings.fingerTapUndo, tabsOpen,
                            dismiss = { studyTools = false },
                            scratch = { scratchOpen = true },
                            tabs = { tabsOpen = !tabsOpen },
                            startFocus = { focus = true },
                            search = { showSearch = true },
                            wheel = { wheelAt = Offset(areaSize.width / 2f, areaSize.height / 2f) },
                            pen = { vm.tool = Tool.PEN; activePopoverTool = Tool.PEN },
                            gestures = { enabled ->
                                vm.notebookSettings.update { it.copy(fingerTapUndo = enabled) }
                            },
                        )
                    }
                    if (!focus && !vm.manualExtendMode) {
                        if (tabsOpen && !studyTools) StudyTabs(vm, Modifier.align(Alignment.TopCenter)) { tabsOpen = false }
                        if (scratchOpen) StudyScratchpad(vm, areaSize, find = {
                            showSearch = true
                            vm.search(vm.scratchText.trim())
                        }) { scratchOpen = false }
                    }

                    // Active Voice Recording While Writing pill, Audio-Synced Ink Replay player, & Read Aloud mini-player
                    val readAloudState by com.pronotes.app.audio.ReadAloudEngine.state.collectAsStateWithLifecycle()
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VoiceRecordingFloatingPill(vm = vm)
                        AudioReplayFloatingPlayer(vm = vm, canvas = canvas)
                        EditorReadAloudCanvasBridge(canvas = canvas, vm = vm)
                        Box(Modifier.craftElement("Read aloud bar", isActiveUse = readAloudState.isActive && readAloudState.isPlaying)) {
                            com.pronotes.app.audio.ReadAloudMiniPlayer(
                                onOpenVoiceModels = { showVoiceModels = true },
                            )
                        }
                    }

                    // Area-capture / Link-target banner (animated open & close)
                    val banner = when {
                        vm.capturingCard && vm.backFor != null -> "Drag a box over the answer"
                        vm.capturingCard && vm.capturingFront -> "Drag a box over the question"
                        vm.capturingCard -> "Drag a box to cut from page"
                        vm.linkFrom != null -> "Tap where this should link to"
                        else -> null
                    }
                    var lastBanner by remember { mutableStateOf<String?>(null) }
                    if (banner != null) lastBanner = banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = banner != null,
                        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion, fromBottom = true),
                        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion, fromBottom = true),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 72.dp),
                    ) {
                        val bText = banner ?: lastBanner ?: return@AnimatedVisibility
                        AppPill(
                            selected = true,
                            tint = ProButtonPalette.ElectricBlue,
                            contentPadding = PaddingValues(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        ) {
                            Text(bText, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { vm.cancelStudyCapture(); vm.linkFrom = null }) {
                                Text("Cancel", color = Color.White)
                            }
                        }
                    }
                    // Quick Insert (long-press on empty page) — opens out of & returns straight back to touch point
                    var mountedQuickInsert by remember { mutableStateOf<QuickInsertRequest?>(null) }
                    LaunchedEffect(quickInsert) {
                        if (quickInsert != null) {
                            mountedQuickInsert = quickInsert
                        } else if (mountedQuickInsert != null) {
                            kotlinx.coroutines.delay(if (reduceMotion) 0L else 170L)
                            mountedQuickInsert = null
                        }
                    }
                    mountedQuickInsert?.let { req ->
                        QuickInsertOverlay(
                            request = req,
                            areaSize = areaSize,
                            hasClipboard = vm.hasAnyClipboardContent(),
                            visible = quickInsert != null,
                            onDismiss = { quickInsert = null },
                            onWriteBox = {
                                quickInsert = null
                                vm.placeWriteBox(req.page, req.x - 240f, req.y - 120f, 480f, 240f)
                            },
                            onTextBox = {
                                quickInsert = null
                                vm.openInlineTextBox(req.page, req.x, req.y)
                            },
                            onBulletList = {
                                quickInsert = null
                                vm.openInlineBulletBox(req.page, req.x, req.y)
                            },
                            onSticky = {
                                quickInsert = null
                                vm.openSticky(req.page, req.x, req.y, null)
                            },
                            onTable = {
                                quickInsert = null
                                vm.openAddTable(req.page, req.x, req.y)
                            },
                            onWebLink = {
                                quickInsert = null
                                vm.openWebLink(req.page, req.x, req.y, null)
                            },
                            onImage = {
                                pendingInsertCoords = Triple(req.page, req.x, req.y)
                                quickInsert = null
                                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onSticker = {
                                pendingInsertCoords = Triple(req.page, req.x, req.y)
                                quickInsert = null
                                showStickers = true
                            },
                            onPaste = {
                                quickInsert = null
                                vm.pasteAt(req.page, req.x, req.y) { pg, ids -> canvas?.selectItems(pg, ids) }
                            },
                        )
                    }
                    // Curved dual-arc Quick Actions (stylus side button) — opens out of & returns straight back to stylus tip
                    var mountedWheelAt by remember { mutableStateOf<Offset?>(null) }
                    LaunchedEffect(wheelAt) {
                        if (wheelAt != null) {
                            mountedWheelAt = wheelAt
                        } else if (mountedWheelAt != null) {
                            kotlinx.coroutines.delay(if (reduceMotion) 0L else 170L)
                            mountedWheelAt = null
                        }
                    }
                    mountedWheelAt?.let { at ->
                        QuickActionsOverlay(
                            vm = vm,
                            at = at,
                            areaSize = areaSize,
                            visible = wheelAt != null,
                            onOpenToolSettings = { t ->
                                vm.tool = t
                                activePopoverTool = t
                            },
                            onAddTable = { vm.openAddTable() },
                            onAddDiagram = { vm.openAddDiagram() },
                            onAddWebPage = {
                                val p = vm.currentPage
                                vm.openWebLink(vm.pageIndex, (p?.width ?: 1200f) / 2f, 220f, null)
                            },
                            onDismiss = { wheelAt = null },
                        )
                    }
                    // Radial Circle Colour Wheel (stylus button or toolbar quick colour-wheel trigger)
                    var mountedColorWheelAt by remember { mutableStateOf<Offset?>(null) }
                    LaunchedEffect(colorWheelAt) {
                        if (colorWheelAt != null) {
                            mountedColorWheelAt = colorWheelAt
                        } else if (mountedColorWheelAt != null) {
                            kotlinx.coroutines.delay(if (reduceMotion) 0L else 155L)
                            mountedColorWheelAt = null
                        }
                    }
                    mountedColorWheelAt?.let { at ->
                        QuickColorWheelOverlay(
                            vm = vm,
                            at = at,
                            areaSize = areaSize,
                            visible = colorWheelAt != null,
                            onDismiss = { colorWheelAt = null },
                        )
                    }
                    // Instant floating Ink Colour Cycle HUD near stylus tip when PenAction.NEXT_COLOR fires
                    androidx.compose.animation.AnimatedVisibility(
                        visible = colorCycleHud != null,
                        enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.snap()) else fadeIn(tween(120)) + scaleIn(
                            initialScale = 0.84f,
                            animationSpec = StudioPrism.expressiveFloatSpring(),
                        ),
                        exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.snap()) else fadeOut(tween(180)) + scaleOut(
                            targetScale = 0.90f,
                            animationSpec = tween(160),
                        ),
                    ) {
                        val hud = colorCycleHud ?: return@AnimatedVisibility
                        val (anchor, res) = hud
                        val prismHud = LocalStudioPrismUi.current
                        val density = LocalDensity.current.density
                        val pillWPx = ((126 + res.palette.size * 26).coerceAtLeast(168).coerceAtMost(320) * density).roundToInt()
                        val pillHPx = (48f * density).roundToInt()
                        val clamped = ToolbarGeometry.clampFloatingOffset(
                            desiredX = (anchor.x - pillWPx / 2f).roundToInt(),
                            desiredY = (anchor.y - pillHPx - 24f * density).roundToInt(),
                            pillSize = IntSize(pillWPx, pillHPx),
                            areaSize = areaSize,
                            marginPx = (14f * density).roundToInt(),
                        )
                        val activeCol = Color(res.color)
                        val hudBg = if (prismHud) {
                            if (darkUi) StudioPrism.DarkSurface.copy(alpha = 0.96f) else StudioPrism.LightSurface.copy(alpha = 0.97f)
                        } else {
                            if (darkUi) Color(0xF01C1F2B) else Color(0xF8FFFFFF)
                        }
                        val hudFg = if (prismHud) {
                            if (darkUi) StudioPrism.DarkInk else StudioPrism.LightInk
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .offset { clamped }
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(hudBg)
                                .then(
                                    if (prismHud) {
                                        Modifier.border(1.35.dp, StudioPrism.aiEnergyAuraBrush(darkUi, alpha = 0.72f), RoundedCornerShape(24.dp))
                                    } else {
                                        Modifier.border(1.dp, activeCol.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                                    },
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = toolDisplayName(res.tool),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = if (prismHud) androidx.compose.ui.text.font.FontFamily.Serif else MaterialTheme.typography.labelMedium.fontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = hudFg,
                                    maxLines = 1,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    res.palette.forEachIndexed { idx, argb ->
                                        val isCurrent = idx == res.activeIndex
                                        val orbSize by androidx.compose.animation.core.animateDpAsState(
                                            targetValue = if (isCurrent) 22.dp else 13.dp,
                                            animationSpec = StudioPrism.expressiveDpSpring(),
                                            label = "cycleOrbSize",
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(orbSize)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(
                                                    width = if (isCurrent) 2.2.dp else 1.dp,
                                                    color = if (isCurrent) {
                                                        if (Color(argb).luminance() > 0.78f) hudFg.copy(alpha = 0.55f) else Color.White
                                                    } else {
                                                        hudFg.copy(alpha = 0.22f)
                                                    },
                                                    shape = CircleShape,
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Merged in-screen draggable & resizable Floating Video Player (no separate Activity)
                    var lastActiveVideo by remember { mutableStateOf<String?>(null) }
                    if (activeVideoUrl != null) lastActiveVideo = activeVideoUrl
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeVideoUrl != null,
                        enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.snap()) else fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.90f,
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.80f, stiffness = 480f),
                        ),
                        exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.snap()) else fadeOut(tween(150)) + scaleOut(
                            targetScale = 0.90f,
                            animationSpec = tween(150),
                        ),
                    ) {
                        val vUrl = activeVideoUrl ?: lastActiveVideo ?: return@AnimatedVisibility
                        FloatingVideoOverlay(
                            url = vUrl,
                            areaSize = areaSize,
                            onChangeUrl = { videoUrl = vUrl },
                            onClose = { activeVideoUrl = null },
                        )
                    }
                    // Sync canvas hiddenTextItemId / hiddenStickyItemId and close popovers whenever inline text editing starts
                    LaunchedEffect(vm.textEdit, vm.stickyEdit, canvas) {
                        canvas?.editingTextItemId = vm.textEdit?.existing?.id
                        canvas?.editingStickyItemId = vm.stickyEdit?.item?.takeIf { !it.collapsed }?.id
                        if (vm.textEdit != null || vm.stickyEdit != null) {
                            activePopoverTool = null
                        }
                    }
                    // Unified direct-on-page inline text & keyboard editor (inside imePadding)
                    vm.textEdit?.let { edit ->
                        androidx.compose.runtime.key(edit) {
                            InlinePageTextEditor(
                                vm = vm,
                                edit = edit,
                                canvas = canvas,
                                areaSize = areaSize,
                                darkUi = darkUi,
                            )
                        }
                    }
                    // Inline sticky note editor
                    vm.stickyEdit?.let { edit ->
                        androidx.compose.runtime.key(edit.item.id) {
                            InlineStickyNoteEditor(
                                vm = vm,
                                edit = edit,
                                canvas = canvas,
                                areaSize = areaSize,
                                darkUi = darkUi,
                            )
                        }
                    }
                    // Floating Quick Calculator triggered from toolbar
                    FloatingQuickCalculator(
                        visible = calculatorOpen && !focus,
                        areaSize = areaSize,
                        darkUi = darkUi,
                        onInsertToCanvas = { text ->
                            vm.insertCalculatedText(text)?.let { (pg, id) ->
                                canvas?.selectItems(pg, setOf(id))
                            }
                        },
                        onClose = { calculatorOpen = false },
                    )
                }

                if (!hideTools && isFixedBar && settings.toolbarDock == ToolbarDock.RIGHT) {
                    AdaptiveFixedToolbar(
                        vm = activeEditVm,
                        settings = settings,
                        darkUi = darkUi,
                        activePopoverTool = activePopoverTool,
                        onTogglePopover = { t -> activePopoverTool = if (activePopoverTool == t) null else t },
                        onSelectDock = selectDock,
                        onSelectStyle = selectStyle,
                        onResetPosition = resetToolbarPos,
                        onVideo = { videoUrl = "" },
                        calculatorOpen = calculatorOpen,
                        onToggleCalculator = { calculatorOpen = !calculatorOpen },
                    )
                }
            }

            if (!hideTools && isFixedBar && settings.toolbarDock == ToolbarDock.BOTTOM) {
                AdaptiveFixedToolbar(
                    vm = activeEditVm,
                    settings = settings,
                    darkUi = darkUi,
                    activePopoverTool = activePopoverTool,
                    onTogglePopover = { t -> activePopoverTool = if (activePopoverTool == t) null else t },
                    onSelectDock = selectDock,
                    onSelectStyle = selectStyle,
                    onResetPosition = resetToolbarPos,
                    onVideo = { videoUrl = "" },
                    calculatorOpen = calculatorOpen,
                    onToggleCalculator = { calculatorOpen = !calculatorOpen },
                )
            }
        }
        }
        var showOpeningLoader by remember(noteId) { mutableStateOf(false) }
        LaunchedEffect(noteId, vm.loaded) {
            if (vm.loaded) {
                showOpeningLoader = false
            } else {
                kotlinx.coroutines.delay(180L)
                if (!vm.loaded) showOpeningLoader = true
            }
        }
        if (vm.loadFailed) {
            AppDialog(
                onDismissRequest = onBack,
                title = { Text("Couldn't open this document") },
                text = { Text("Your saved pages are unchanged. Return to Documents and try opening it again.") },
                confirmButton = { TextButton(onClick = onBack) { Text("Back to Documents") } },
            )
        }
        val editorLoadingLabel = when {
            vm.loadFailed -> ""
            showOpeningLoader && (!vm.loaded || vm.pages.isEmpty()) -> "Opening notebook…"
            vm.activeLoaderLabel.isNotEmpty() -> vm.activeLoaderLabel
            preparingReadAloud -> "Reading handwriting…"
            vm.handwritingBusy -> "Converting handwriting…"
            vm.searching -> "Searching pages…"
            else -> ""
        }
        val hasBottomDockedBar = !hideTools && isFixedBar && settings.toolbarDock == ToolbarDock.BOTTOM
        com.pronotes.app.ui.BottomGeometricLoaderOverlay(
            visible = editorLoadingLabel.isNotEmpty(),
            label = editorLoadingLabel,
            bottomPadding = if (hasBottomDockedBar) 96.dp else 24.dp,
        )
    }

    // ------------------------------------------------------------------ dialogs & sheets
    vm.mindNodeEdit?.let { edit -> MindNodeDialog(vm, edit) }
    LaunchedEffect(vm.capturingCard) { if (vm.capturingCard) showCards = false }
    if (vm.linkSheet != null) LinkSheet(vm)
    if (stickyBoard) StickyBoard(vm) { stickyBoard = false }
    if (showCards && vm.cardDraft == null && vm.loaded) FlashcardsDialog(vm, onClose = { showCards = false })
    vm.cardDraft?.let { d -> CardEditorDialog(vm, d) }
    if (showTemplates) TemplateSheet(vm, onClose = { showTemplates = false })

    vm.linkToDelete?.let { id ->
        AppDialog(
            onDismissRequest = { vm.linkToDelete = null },
            title = { Text("Remove this link?") },
            text = { Text("Both ends of the link will go away. Your ink stays.") },
            confirmButton = { TextButton(onClick = { vm.deleteLink(id) }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { vm.linkToDelete = null }) { Text("Cancel") } },
        )
    }

    vm.webLinkEdit?.let { edit -> WebLinkDialog(vm, edit) }

    if (vm.addingTable) {
        AddTableDialog(
            defaultColor = vm.tableColor,
            onDismiss = {
                vm.addingTable = false
                vm.pendingTableOrigin = null
            },
            onCreate = { rows, cols, headerRow, color, cells, openEditorAfter ->
                vm.insertTable(rows, cols, headerRow, color, initialCells = cells, openEditorAfter = openEditorAfter)
            },
        )
    }

    vm.tableEdit?.let { edit ->
        TableEditorDialog(
            edit = edit,
            onSave = { updated -> vm.commitTableEdit(updated) },
            onMakeChart = { tbl, col -> vm.openDiagramFromTable(edit.page, tbl, col) },
            onDelete = { vm.deleteTable(edit.page, edit.item.id) },
            onDismiss = { vm.tableEdit = null },
        )
    }

    if (vm.addingDiagram) {
        DiagramBuilderDialog(
            initial = null,
            defaultColor = vm.diagramColor,
            onSave = { kind, title, labels, values, color ->
                vm.insertDiagram(kind, title, labels, values, color)
            },
            onDismiss = {
                vm.addingDiagram = false
                vm.pendingDiagramOrigin = null
            },
        )
    }

    vm.diagramEdit?.let { edit ->
        DiagramBuilderDialog(
            initial = edit.item,
            defaultColor = edit.item.color,
            onSave = { kind, title, labels, values, color ->
                vm.commitDiagramEdit(kind, title, labels, values, color)
            },
            onDelete = { vm.deleteDiagram(edit.page, edit.item.id) },
            onDismiss = { vm.diagramEdit = null },
        )
    }

    if (pageColor) {
        val opts = listOf(0xFFFFFFFF, 0xFFFBF7EC, 0xFFF1F2F4, 0xFFFFF4E0, 0xFFEAF4FF, 0xFFEFF8EC, 0xFF22252B).map { it.toInt() }
        ColorEditorDialog(vm.currentPage?.paperColor ?: 0xFFFFFFFF.toInt(), opts, emptyList(), onDismiss = { pageColor = false }) { c ->
            vm.setPageColor(c)
            pageColor = false
        }
    }

    if (renaming) {
        var name by remember { mutableStateOf(vm.title) }
        AppDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Rename notebook") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, shape = Pill) },
            confirmButton = { TextButton(onClick = { vm.rename(name.trim()); renaming = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancel") } },
        )
    }

    if (goTo) {
        var n by remember { mutableStateOf("${vm.pageIndex + 1}") }
        AppDialog(
            onDismissRequest = { goTo = false },
            title = { Text("Go to page") },
            text = {
                OutlinedTextField(
                    n,
                    { v -> n = v.filter { it.isDigit() }.take(5) },
                    singleLine = true,
                    shape = Pill,
                    supportingText = { Text("1 – ${vm.pages.size}") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    n.toIntOrNull()?.let { vm.goToPage((it - 1).coerceIn(0, vm.pages.size - 1)) }
                    goTo = false
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { goTo = false }) { Text("Cancel") } },
        )
    }

    if (showStickers) {
        AppSheet(onDismissRequest = {
            showStickers = false
            pendingInsertCoords = null
            vm.tool = Tool.LASSO
        }) {
            StickerSheet(onDragStarted = { showStickers = false; pendingInsertCoords = null }) { st ->
                val coords = pendingInsertCoords
                pendingInsertCoords = null
                showStickers = false
                vm.tool = Tool.LASSO
                if (st is Sticker.Custom) {
                    if (coords != null) {
                        vm.insertStickerFile(st.file, coords.first, coords.second, coords.third) { pg, id -> canvas?.selectItems(pg, setOf(id)) }
                    } else {
                        vm.insertStickerFile(st.file) { pg, id -> canvas?.selectItems(pg, setOf(id)) }
                    }
                } else {
                    scope.launch {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { StickerLibrary.bitmap(st, 1080) }?.let { bmp ->
                            if (coords != null) {
                                vm.insertStickerBitmap(bmp, coords.first, coords.second, coords.third) { pg, id -> canvas?.selectItems(pg, setOf(id)) }
                            } else {
                                vm.insertStickerBitmap(bmp) { pg, id -> canvas?.selectItems(pg, setOf(id)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (vm.showVoiceMemosDialog) {
        VoiceMemosDialog(
            vm = vm,
            onRecordNew = { triggerVoiceRecord() },
            onDismiss = { vm.showVoiceMemosDialog = false },
        )
    }
    if (showVoiceModels) {
        com.pronotes.app.audio.VoiceModelsDialog(onDismiss = { showVoiceModels = false })
    }
    if (splitPickerOpen) {
        SplitNotesPickerDialog(
            currentNoteId = noteId,
            activeSplitNoteId = splitNoteId,
            settings = settings,
            darkUi = darkUi,
            onSelectNote = { pickedId ->
                if (splitNoteId != pickedId) {
                    splitVmRef?.onRequestCommitText?.invoke()
                    splitVmRef?.saveNow()
                    splitNoteId = pickedId
                    activeSplitPane = 1
                }
            },
            onCloseSplit = {
                splitVmRef?.onRequestCommitText?.invoke()
                splitVmRef?.saveNow()
                splitNoteId = null
                activeSplitPane = 0
            },
            onDismiss = { splitPickerOpen = false },
        )
    }
}

// Extracted panels in EditorPanels.kt, SplitViewPanel.kt, and EditorDialogs.kt

@Composable
private fun EditorFloatingUndoPill(
    vm: EditorViewModel,
    canvas: NoteCanvasView?,
    focus: Boolean,
    isFixedBar: Boolean,
    hideTools: Boolean,
    reduceEffects: Boolean,
    overlayFade: () -> Float,
    modifier: Modifier = Modifier,
) {
    val isWhiteboard = vm.currentPage?.isWhiteboard == true
    val showFloatingUndoPill = !focus && (!isFixedBar || hideTools || isWhiteboard)
    if (!showFloatingUndoPill) return
    val undoPillBg = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    val undoPillBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)
    val undoFg = MaterialTheme.colorScheme.onSurface
    AppSurface(
        role = SurfaceRole.Chrome,
        containerColor = undoPillBg,
        contentColor = undoFg,
        shape = RoundedCornerShape(16.dp),
        borderColor = undoPillBorder,
        shadowElevation = if (reduceEffects) 0.dp else 6.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
        modifier = modifier.graphicsLayer { alpha = overlayFade() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (!isFixedBar || hideTools) {
                BarIcon(
                    icon = ProIcon.UNDO,
                    label = stringResource(R.string.toolbar_undo),
                    enabled = vm.canUndo,
                    fgColor = Color(0xFFA855F7),
                    onClick = vm::undo,
                )
                BarIcon(
                    icon = ProIcon.REDO,
                    label = stringResource(R.string.toolbar_redo),
                    enabled = vm.canRedo,
                    fgColor = Color(0xFFEC4899),
                    onClick = vm::redo,
                )
            }
            if (isWhiteboard) {
                if (!isFixedBar || hideTools) {
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(undoPillBorder),
                    )
                }
                TextButton(
                    onClick = { canvas?.resetWhiteboardView() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.toolbar_reset_view), style = MaterialTheme.typography.labelSmall, color = ProButtonPalette.ElectricBlue)
                }
            }
        }
    }
}

@Composable
internal fun EditorSelectionMenuOverlay(
    vm: EditorViewModel,
    canvas: NoteCanvasView?,
    areaSize: IntSize,
    density: Float,
    reduceMotion: Boolean,
    onShareImage: () -> Unit,
) {
    val visible by remember(vm) {
        androidx.compose.runtime.derivedStateOf { vm.selection.isNotEmpty() && vm.selectionBounds != null }
    }
    var lastSelectionBounds by remember { mutableStateOf<android.graphics.RectF?>(null) }
    vm.selectionBounds?.let { lastSelectionBounds = android.graphics.RectF(it) }
    var selMenuSize by remember { mutableStateOf(IntSize.Zero) }
    val activeSelBounds = vm.selectionBounds ?: lastSelectionBounds
    val placedAbove = activeSelBounds?.let { b ->
        val mh = if (selMenuSize.height > 0) selMenuSize.height else (64 * density).roundToInt()
        (b.bottom + 18 * density + mh) >= areaSize.height - 8f
    } ?: false
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.tween(90)) else fadeIn(androidx.compose.animation.core.tween(150)) + scaleIn(
            initialScale = 0.88f,
            transformOrigin = TransformOrigin(0.5f, if (placedAbove) 1f else 0f),
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 540f),
        ),
        exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.tween(75)) else fadeOut(androidx.compose.animation.core.tween(120)) + scaleOut(
            targetScale = 0.90f,
            transformOrigin = TransformOrigin(0.5f, if (placedAbove) 1f else 0f),
            animationSpec = androidx.compose.animation.core.tween(120),
        ),
        modifier = Modifier
            .onSizeChanged { selMenuSize = it }
            .offset {
                // Read vm.selectionBounds strictly in placement phase so scrolling/moving never recomposes!
                val b = vm.selectionBounds ?: lastSelectionBounds ?: android.graphics.RectF()
                val mw = if (selMenuSize.width > 0) selMenuSize.width else (420 * density).roundToInt()
                val mh = if (selMenuSize.height > 0) selMenuSize.height else (64 * density).roundToInt()
                val below = b.bottom + 18 * density
                val y = if (below + mh < areaSize.height - 8f) below else (b.top - mh - 18f * density).coerceAtLeast(8f)
                IntOffset(
                    b.left.roundToInt().coerceIn(8, (areaSize.width - mw - 8).coerceAtLeast(8)),
                    y.roundToInt().coerceIn(8, (areaSize.height - mh - 8).coerceAtLeast(8)),
                )
            },
    ) {
        SelectionMenu(
            vm = vm,
            transformEnabled = canvas?.selectionTransformEnabled == true,
            onToggleTransform = {
                canvas?.let { it.selectionTransformEnabled = !it.selectionTransformEnabled }
            },
            areaSize = areaSize,
            onDuplicate = {
                val ids = vm.duplicateSelection()
                canvas?.selectItems(vm.selectionPage, ids)
            },
            onColor = { c ->
                val ids = vm.selection
                val pg = vm.selectionPage
                val outline = canvas?.selectionOutline
                vm.recolorSelection(c)
                canvas?.selectItems(pg, ids, outline = outline)
            },
            keep = { block ->
                val ids = vm.selection
                val pg = vm.selectionPage
                val outline = canvas?.selectionOutline
                block()
                canvas?.selectItems(pg, ids, outline = outline)
            },
            onShareImage = onShareImage,
            onConvertToText = { newId ->
                canvas?.selectItems(vm.selectionPage, setOf(newId))
            },
            onUpdateSelectionIds = { newIds ->
                canvas?.selectItems(vm.selectionPage, newIds)
            },
        )
    }
}

@Composable
private fun EditorHandwritingGlowOverlay(
    vm: EditorViewModel,
    canvas: NoteCanvasView?,
    reduceMotion: Boolean,
    reduceEffects: Boolean,
) {
    LaunchedEffect(vm.lastConvertedTextReveal, canvas, reduceMotion, reduceEffects) {
        val reveal = vm.lastConvertedTextReveal ?: return@LaunchedEffect
        val played = !reduceMotion && !reduceEffects &&
            canvas?.layer?.playTextReveal(reveal.itemId, reveal.characters, reveal.convertedInk) == true
        if ((played || reduceMotion || reduceEffects) && vm.lastConvertedTextReveal === reveal) {
            vm.lastConvertedTextReveal = null
        }
    }
}

@Composable
private fun FloatingVideoOverlay(
    url: String,
    areaSize: IntSize,
    onChangeUrl: () -> Unit,
    onClose: () -> Unit,
) {
    val density = LocalDensity.current.density
    var minimized by remember { mutableStateOf(false) }
    var playing by remember(url) { mutableStateOf(true) }
    var boxW by remember { mutableFloatStateOf(360f * density) }
    var boxH by remember { mutableFloatStateOf(230f * density) }
    var offX by remember { mutableFloatStateOf((areaSize.width - 380f * density).coerceAtLeast(16f * density)) }
    var offY by remember { mutableFloatStateOf(88f * density) }
    var videoViewRef by remember { mutableStateOf<android.widget.VideoView?>(null) }

    val isDirectVideo = remember(url) {
        val lower = url.lowercase(Locale.ROOT).substringBefore('?')
        lower.endsWith(".mp4") || lower.endsWith(".m3u8") || lower.endsWith(".webm") || lower.endsWith(".mkv") || lower.endsWith(".mov")
    }
    val maxW = (areaSize.width - 24f * density).coerceAtLeast(240f * density)
    val maxH = (areaSize.height - 80f * density).coerceAtLeast(180f * density)
    val clampedW = boxW.coerceIn(220f * density, maxW)
    val clampedH = boxH.coerceIn(150f * density, maxH)
    val curW = if (minimized) 196f * density else clampedW
    val curH = if (minimized) 44f * density else clampedH
    val clampedX = offX.coerceIn(8f * density, (areaSize.width - curW - 8f * density).coerceAtLeast(8f * density))
    val clampedY = offY.coerceIn(8f * density, (areaSize.height - curH - 8f * density).coerceAtLeast(8f * density))

    AppSurface(
        role = SurfaceRole.Popover,
        containerColor = Color(0xFF111318),
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        borderColor = Color.White.copy(alpha = 0.16f),
        shadowElevation = 14.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .size(with(LocalDensity.current) { curW.toDp() }, with(LocalDensity.current) { curH.toDp() }),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Draggable header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1D24))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offX += dragAmount.x
                            offY += dragAmount.y
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.OndemandVideo, null, Modifier.size(16.dp), tint = ProButtonPalette.ElectricBlue)
                Text(
                    text = android.net.Uri.parse(url).host?.removePrefix("www.") ?: "Video",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isDirectVideo && !minimized) {
                    IconButton(
                        onClick = {
                            val vv = videoViewRef
                            if (vv != null) {
                                if (vv.isPlaying) { vv.pause(); playing = false } else { vv.start(); playing = true }
                            }
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                IconButton(onClick = onChangeUrl, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Link, contentDescription = "Change video URL", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = { minimized = !minimized }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (minimized) Icons.Outlined.OpenInFull else Icons.Outlined.Minimize,
                        contentDescription = if (minimized) "Expand video" else "Minimize video",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp),
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close video", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                }
            }

            if (!minimized) {
                Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black)) {
                    if (isDirectVideo) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                android.widget.VideoView(ctx).apply {
                                    val vv = this
                                    setMediaController(android.widget.MediaController(ctx).apply { setAnchorView(vv) })
                                    setVideoURI(android.net.Uri.parse(url))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                        playing = true
                                    }
                                    videoViewRef = this
                                }
                            },
                            update = { vv ->
                                if (vv.tag != url) {
                                    vv.tag = url
                                    vv.setVideoURI(android.net.Uri.parse(url))
                                    vv.start()
                                }
                            },
                        )
                    } else {
                        androidx.compose.ui.viewinterop.AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                android.webkit.WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    webViewClient = android.webkit.WebViewClient()
                                    webChromeClient = android.webkit.WebChromeClient()
                                    loadUrl(url)
                                    tag = url
                                }
                            },
                            update = { wv ->
                                if (wv.tag != url) {
                                    wv.tag = url
                                    wv.loadUrl(url)
                                }
                            },
                        )
                    }

                    // Bottom-right corner drag resize handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(topStart = 8.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    boxW = (boxW + dragAmount.x).coerceIn(220f * density, maxW)
                                    boxH = (boxH + dragAmount.y).coerceIn(150f * density, maxH)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.OpenInFull,
                            contentDescription = "Resize video",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorZoomIndicatorOverlay(
    vm: EditorViewModel,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    var lastZoom by remember { mutableStateOf<Int?>(null) }
    if (vm.zoomPercent != null) lastZoom = vm.zoomPercent
    androidx.compose.animation.AnimatedVisibility(
        visible = vm.zoomPercent != null,
        enter = com.pronotes.app.ui.ProMotion.elementPopEnter(reduceMotion),
        exit = com.pronotes.app.ui.ProMotion.elementPopExit(reduceMotion),
        modifier = modifier,
    ) {
        val z = vm.zoomPercent ?: lastZoom ?: return@AnimatedVisibility
        AppSurface(
            role = SurfaceRole.Frost,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = appPillShape(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text("$z%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun EditorPageIndicatorPill(
    vm: EditorViewModel,
    darkUi: Boolean,
    overlayFade: () -> Float,
    onGoTo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = vm.pages
    if (pages.isEmpty()) return
    val current = vm.currentPage
    val strings = com.pronotes.app.data.LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val pagePillBg = scheme.surfaceContainerHigh.copy(alpha = 0.92f)
    val pagePillFg = scheme.onSurface
    if (vm.manualExtendMode) return
    Row(
        modifier = modifier
            .graphicsLayer { alpha = overlayFade() }
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppSurface(
            role = SurfaceRole.Capsule,
            containerColor = pagePillBg,
            contentColor = pagePillFg,
            borderColor = scheme.outlineVariant.copy(alpha = 0.34f),
            shape = appPillShape(),
            shadowElevation = 4.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
            onClick = onGoTo,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (current?.bookmarked == true) {
                    ProIconView(ProIcon.BOOKMARK, Color(0xFF10B981), Modifier.size(13.dp), ink = Color(0xFF10B981))
                }
                Text(
                    text = buildString {
                        if (current?.isWhiteboard == true) append("${strings.boardLabel} · ")
                        append("${vm.pageIndex + 1} ${strings.ofLabel} ${pages.size}")
                        if (current?.bookmarked == true && current.bookmarkTitle.isNotBlank()) {
                            append(" · ${current.bookmarkTitle}")
                        }
                        if (current?.hasExtension == true) append(" · ${strings.extendedLabel}")
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 240.dp),
                )
            }
        }
        if (current != null && !vm.readOnly && current.isWhiteboard != true) {
            // Extend Page toggle is now an icon-only control in TopBar
        }
    }
}

@Composable
private fun EditorReadAloudCanvasBridge(
    canvas: NoteCanvasView?,
    vm: EditorViewModel,
) {
    val st by com.pronotes.app.audio.ReadAloudEngine.state.collectAsStateWithLifecycle()
    val targetPage = if (vm.readAloudPage in vm.pages.indices) vm.readAloudPage else vm.pageIndex
    LaunchedEffect(
        canvas,
        st.isActive,
        st.isPlaying,
        st.currentSentence,
        st.sentenceIndex,
        st.totalSentences,
        st.wordStart,
        st.wordEnd,
        st.wordStartedAtMs,
        st.speed,
        targetPage,
    ) {
        canvas?.setReadAloudState(
            ReadAloudCanvasState(
                active = st.isActive,
                isPlaying = st.isPlaying,
                pageIndex = if (st.isActive) targetPage else -1,
                sentence = st.currentSentence,
                sentenceIndex = st.sentenceIndex,
                totalSentences = st.totalSentences,
                wordStart = st.wordStart,
                wordEnd = st.wordEnd,
                wordStartedAtMs = st.wordStartedAtMs,
                speed = st.speed,
            ),
        )
    }
}

@androidx.annotation.RequiresApi(35)
private object Api35ScreenRecordingHelper {
    fun register(activity: android.app.Activity, onVisibilityChanged: (Boolean) -> Unit): (() -> Unit)? =
        runCatching {
            val wm = activity.windowManager
            val cb = java.util.function.Consumer<Int> { state ->
                onVisibilityChanged(state == android.view.WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
            }
            val now = wm.addScreenRecordingCallback(activity.mainExecutor, cb)
            onVisibilityChanged(now == android.view.WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
            val cleanup: () -> Unit = { runCatching { wm.removeScreenRecordingCallback(cb) } }
            cleanup
        }.getOrNull()
}



