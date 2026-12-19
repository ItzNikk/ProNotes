package com.pronotes.app.editor

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.ink.brush.Brush
import androidx.ink.strokes.Stroke
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pronotes.app.data.AtomicFiles
import com.pronotes.app.data.MemoryTrimRegistry
import com.pronotes.app.data.PageSize
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.util.Collections
import java.util.UUID

const val MAX_COLOR_SLOTS = 16

data class ToolStyle(val colors: List<Int>, val sizes: List<Float>, val color: Int, val size: Float)

val PenPalette = listOf(
    0xFF14171A, 0xFF1D4ED8, 0xFF15803D, 0xFFDC2626, 0xFFD97706, 0xFF7C3AED, 0xFF0F766E, 0xFFDB2777,
    0xFF475569, 0xFF0284C7, 0xFF65A30D, 0xFFEA580C, 0xFF9333EA, 0xFF6D4C41, 0xFF000000, 0xFFFFFFFF,
    0xFF2E4A7A, 0xFF7A2E42,
).map { it.toInt() }

val HighlighterPalette = listOf(
    0xFFFEF08A, 0xFFA7F3D0, 0xFFBAE6FD, 0xFFFECACA,
    0xFFE9D5FF, 0xFFFED7AA, 0xFFD9F99D, 0xFF99F6E4,
).map { it.toInt() }

val CrayonPalette = listOf(
    0xFFE63946, 0xFFF77F00, 0xFFFCBF49, 0xFF2A9D8F,
    0xFF3A86FF, 0xFF8338EC, 0xFFEC4899, 0xFF3D405B,
).map { it.toInt() }

val TapeColors = listOf(
    0xFF24483F, 0xFF2E4A7A, 0xFF7A2E42, 0xFFB98A2E,
    0xFF6D28D9, 0xFF0F766E, 0xFFDC2626, 0xFF64748B,
).map { it.toInt() }

val StickyColors = listOf(
    0xFFF4EEDF, 0xFFFFF3A3, 0xFFD8F5C8, 0xFFCDEBFF,
    0xFFFFD6E0, 0xFFE9D5FF, 0xFFFFE4C4, 0xFFCCFBF1,
).map { it.toInt() }

val WebLinkColors = listOf(
    0xFF24483F, 0xFF2E4A7A, 0xFF2F6B4F, 0xFF7A2E42,
    0xFFB98A2E, 0xFF3D6CF4, 0xFF7C3AED, 0xFF0F766E,
).map { it.toInt() }

val MindPalette = listOf(
    0xFF24483F, 0xFF2E4A7A, 0xFF2F6B4F, 0xFF7A2E42,
    0xFFB98A2E, 0xFF7C3AED, 0xFF0284C7, 0xFF5A5F58,
).map { it.toInt() }

class EditorViewModel(app: Application, val noteId: String) : AndroidViewModel(app) {
    internal val repo = Repository.get(app)
    internal val store = SettingsStore.get(app)
    private var recentPalette by mutableStateOf(
        store.pref("recentColors_$noteId").split(',').mapNotNull { it.toIntOrNull() }.distinct().take(MAX_COLOR_SLOTS),
    )

    internal val notebookSettings = com.pronotes.app.data.NotebookSettings(app, noteId, viewModelScope)
    val settingsFlow = notebookSettings.settings

    val pages = mutableStateListOf<Page>()
    var pageIndex by mutableStateOf(0)
        private set
    var loaded by mutableStateOf(false)
        private set
    /** True when an existing notebook failed to load (e.g. low memory) — blocks autosave so disk data is never overwritten. */
    var loadFailed by mutableStateOf(false)
        private set
    var title by mutableStateOf(repo.meta(noteId)?.title ?: "Notebook")
        private set
    var isPdf by mutableStateOf(repo.meta(noteId)?.fromPdf == true)
        private set

    // ---------------------------------------------------------------- tools
    /** Last session's choices: tool, pen type, colours, sizes. */
    private val saved = store.pref("tools_$noteId", store.pref("tools")).split('|')
    private inline fun <reified E : Enum<E>> savedEnum(i: Int, def: E): E =
        saved.getOrNull(i)?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: def
    private var _tool by mutableStateOf(savedEnum(0, Tool.PEN).takeIf { it != Tool.IMAGE && it != Tool.STICKER && it != Tool.STICKY } ?: Tool.PEN)
    private var previousTool = Tool.PEN
    /** Current tool. Remembers the last non-eraser tool for "switch back after erasing". */
    var tool: Tool
        get() = _tool
        set(v) { toolBeforeCircle = null; if (_tool != Tool.ERASER && _tool != v) previousTool = _tool; _tool = v }

    /** Tool to go back to once a circle-and-hold selection ends (the toolbar shows lasso meanwhile). */
    private var toolBeforeCircle: Tool? = null

    fun circleSelect(active: Boolean) {
        if (active) {
            if (toolBeforeCircle == null && _tool != Tool.LASSO) { val keep = _tool; _tool = Tool.LASSO; toolBeforeCircle = keep }
        } else {
            toolBeforeCircle?.let { _tool = it }
            toolBeforeCircle = null
        }
    }
    var penType by mutableStateOf(savedEnum(1, PenType.FOUNTAIN))
    var penStyle by mutableStateOf(style("pen", PenPalette.take(8), listOf(2f, 4f, 7f), 3.6f, 2))
    var crayonStyle by mutableStateOf(style("crayon", CrayonPalette.take(8), listOf(10f, 18f, 28f), 16f, 28))
    var highlighterStyle by mutableStateOf(style("highlighter", HighlighterPalette.take(8), listOf(16f, 28f, 42f), 22f, 3))
    var shapeStyle by mutableStateOf(style("shape", PenPalette.take(8), listOf(2f, 4f, 7f), 3.6f, 4))
    var shapeKind by mutableStateOf(savedEnum(5, ShapeKind.AUTO))
    var shapeDashed by mutableStateOf(saved.getOrNull(12).toBoolean())
    /** Bumped when the selected image or sticker tool is tapped again. */
    var reopenTool by mutableStateOf(0)
    var shapeFillOn by mutableStateOf(saved.getOrNull(13).toBoolean())
    var shapeFillColor by mutableStateOf(saved.getOrNull(14)?.toIntOrNull() ?: 0xFFCDE2FB.toInt())
    var textStyle by mutableStateOf(TextStyleSpec(font = savedEnum(20, TextFont.SANS),
        bold = saved.getOrNull(21).toBoolean(), italic = saved.getOrNull(22).toBoolean(),
        underline = saved.getOrNull(23).toBoolean(), gradient = saved.getOrNull(24)?.toIntOrNull(),
        align = savedEnum(25, TextAlign.LEFT)))
    var textColor by mutableStateOf(saved.getOrNull(9)?.toIntOrNull() ?: 0xFF202124.toInt())

    var circleChip by mutableStateOf<RectF?>(null)
        private set
    private var chipJob: Job? = null
    var zoomPercent by mutableStateOf<Int?>(null)
        private set
    private object ProNotesClipboard {
        @Volatile var items: List<PageItem> = emptyList()
        @Volatile var lastInternalCopyMs: Long = 0L
        @Volatile var lastMirroredSystemClipTimestamp: Long = -1L
    }

    var hasClipboard by mutableStateOf(ProNotesClipboard.items.isNotEmpty())
        private set
    var systemHasClipboard by mutableStateOf(false)
        private set
    private val sysClipboard: android.content.ClipboardManager? =
        app.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    private var lastExternalClipChangeMs: Long = 0L
    private var suppressNextSystemClipEvent: Boolean = false
    private val systemClipListener = android.content.ClipboardManager.OnPrimaryClipChangedListener {
        if (suppressNextSystemClipEvent) {
            suppressNextSystemClipEvent = false
            systemHasClipboard = runCatching { sysClipboard?.hasPrimaryClip() == true }.getOrDefault(false)
            return@OnPrimaryClipChangedListener
        }
        lastExternalClipChangeMs = System.currentTimeMillis()
        refreshSystemClipboardState()
    }
    var eraserSize by mutableStateOf(saved.getOrNull(6)?.toIntOrNull()?.coerceIn(0, 2) ?: 1)
    var eraserCustomDp by mutableStateOf(saved.getOrNull(10)?.toFloatOrNull())
    var textSize by mutableStateOf(saved.getOrNull(11)?.toFloatOrNull() ?: 40f)
    var tapeColor by mutableStateOf(saved.getOrNull(7)?.toIntOrNull() ?: TapeColors[0])
    var tapePattern by mutableStateOf(saved.getOrNull(16) ?: "stripes")
    var tapeFreehand by mutableStateOf(saved.getOrNull(15).toBoolean())
    var tapeMode by mutableStateOf(
        runCatching { TapeMode.valueOf(store.pref("tape_mode", "")) }.getOrElse {
            if (saved.getOrNull(15).toBoolean()) TapeMode.FREEHAND else TapeMode.RECTANGLE
        },
    )
        private set
    fun updateTapeMode(mode: TapeMode) {
        tapeMode = mode
        tapeFreehand = mode == TapeMode.FREEHAND
        store.setPref("tape_mode", mode.name)
    }
    var customTapes by mutableStateOf<List<String>>(emptyList())
        private set
    var stickyColor by mutableStateOf(saved.getOrNull(8)?.toIntOrNull() ?: StickyColors[0])
    /** 0 = Text (opens inline Notein sticky editor), 1 = Write (places sticky and switches straight to pen). */
    var stickyInputMode by mutableStateOf(store.pref("sticky_input_mode", "0").toIntOrNull()?.coerceIn(0, 1) ?: 0)
        private set
    var stickyModeChosen by mutableStateOf(store.pref("sticky_mode_chosen", "0") == "1")
        private set
    fun updateStickyInputMode(mode: Int) {
        val m = mode.coerceIn(0, 1)
        stickyInputMode = m
        stickyModeChosen = true
        store.setPref("sticky_input_mode", m.toString())
        store.setPref("sticky_mode_chosen", "1")
    }
    var webLinkColor by mutableStateOf(saved.getOrNull(26)?.toIntOrNull() ?: WebLinkColors[0])

    // ------------------------------------------------------------ selection
    var selection by mutableStateOf<Set<Long>>(emptySet())
        private set
    var selectionPage by mutableStateOf(-1)
        private set
    var selectionBounds by mutableStateOf<RectF?>(null)
        private set

    // --------------------------------------------------------------- dialogs
    data class TextEdit(
        val page: Int,
        val x: Float,
        val y: Float,
        val existing: TextItem?,
        val boxWidth: Float = 560f,
        val boxHeight: Float = 160f,
        val isFullPage: Boolean = false,
        val initialText: String = "",
    )
    data class StickyEdit(val page: Int, val item: StickyItem, val isNew: Boolean)
    data class WebLinkEdit(val page: Int, val item: WebLinkItem, val isNew: Boolean)
    data class TableEdit(val page: Int, val item: TableItem, val row: Int = 0, val col: Int = 0)
    data class DiagramEdit(val page: Int, val item: DiagramItem)
    data class MindNodeEdit(val page: Int, val item: MindNodeItem, val isNew: Boolean)
    enum class MindLayout(val label: String) { RADIAL("Radial"), TREE("Tree"), ORG_CHART("Org") }
    var textEdit by mutableStateOf<TextEdit?>(null)
    var stickyEdit by mutableStateOf<StickyEdit?>(null)
    var webLinkEdit by mutableStateOf<WebLinkEdit?>(null)
    var tableEdit by mutableStateOf<TableEdit?>(null)
    var addingTable by mutableStateOf(false)
    var pendingTableOrigin by mutableStateOf<Triple<Int, Float, Float>?>(null)
    var tableColor by mutableStateOf(0xFF2563EB.toInt())
    var diagramEdit by mutableStateOf<DiagramEdit?>(null)
    var addingDiagram by mutableStateOf(false)
    var pendingDiagramOrigin by mutableStateOf<Triple<Int, Float, Float>?>(null)
    var diagramColor by mutableStateOf(0xFF7C3AED.toInt())
    var mindNodeEdit by mutableStateOf<MindNodeEdit?>(null)
    var activeMindNodeId by mutableStateOf<Long?>(null)
    var mindColor by mutableStateOf(saved.getOrNull(27)?.toIntOrNull() ?: MindPalette[0])
    var mindShape by mutableStateOf("pill")
    var moveMindSubtree by mutableStateOf(false)
    var fitMindMapOnCanvas: ((Int, RectF) -> Unit)? = null
    var onFocusRect: ((Int, RectF, Boolean) -> Unit)? = null

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    var activeLoaderLabel by mutableStateOf("")
        private set

    internal fun setLoader(label: String) {
        activeLoaderLabel = label
    }

    // ---------------------------------------------------------------- voice memos & search
    internal val voiceStore = VoiceMemoStore(app, noteId)
    val voiceRecorder = VoiceNoteRecorder(app)
    val voicePlayer = VoiceMemoPlayer()
    val voiceTranscriber = VoiceMemoTranscriber(app)
    var voiceMemos by mutableStateOf<List<VoiceMemoDoc>>(emptyList())
        private set
    var showVoiceMemosDialog by mutableStateOf(false)

    internal var scratchText by mutableStateOf("")
    var searchQuery by mutableStateOf("")
    var searchHits by mutableStateOf<List<SearchHit>>(emptyList())
        private set
    var activeHit by mutableStateOf(-1)
        private set
    var searching by mutableStateOf(false)
        private set
    internal var pdfIndex: PdfTextIndex? = null
    private var searchJob: Job? = null

    internal val undoStack = ArrayDeque<Map<Int, List<PageItem>>>()
    internal val redoStack = ArrayDeque<Map<Int, List<PageItem>>>()
    private var saveJob: Job? = null
    internal val dirtyPageIds = Collections.synchronizedSet(HashSet<String>())
    @Volatile internal var structureDirty = false
    private var pdf: PdfPages? = null
    private val pendingPdf = HashSet<Int>()
    private val retryPdfAfter = HashMap<Int, Long>()
    /** When each PDF page was last asked for by the canvas, and the width it wants now. */
    private val pdfSeen = java.util.concurrent.ConcurrentHashMap<Int, Long>()
    private val pdfWant = java.util.concurrent.ConcurrentHashMap<Int, Int>()

    /** Set by the screen so model changes can be pushed into the canvas. */
    var onPagesChanged: (() -> Unit)? = null
    var onScrollTo: ((Int) -> Unit)? = null
    var onRedraw: (() -> Unit)? = null
    var toScreen: ((Int, RectF) -> RectF?)? = null

    /** Read-only: the notebook can be read and scrolled, not changed. Remembered per notebook. */
    var readOnly by mutableStateOf(store.pref("ro_$noteId") == "1")
        private set
    fun toggleReadOnly() {
        readOnly = !readOnly
        if (readOnly) manualExtendMode = false
        store.setPref("ro_$noteId", if (readOnly) "1" else "0")
    }

    /** Interactive manual Page Extend mode: displays draggable page-edge handles + precision slider. */
    private val extentOriginals = mutableMapOf<String, Page>()
    private var extending by mutableStateOf(false)
    var manualExtendMode: Boolean
        get() = extending
        set(value) {
            if (!value && extentOriginals.isNotEmpty()) {
                pages.indices.forEach { i -> extentOriginals[pages[i].id]?.let { pages[i] = it } }
                extentOriginals.clear()
                onPagesChanged?.invoke()
            }
            extending = value
        }

    private fun pagesForSave() = pages.map { extentOriginals[it.id] ?: it }

    fun commitExtensions() {
        if (extentOriginals.isNotEmpty()) {
            dirtyPageIds.addAll(extentOriginals.keys)
            extentOriginals.clear()
            structureDirty = true
            scheduleSave()
        }
        manualExtendMode = false
    }

    /** Last time the user wrote, erased or moved around (for the study timer's idle pause). */
    var lastActivity by mutableStateOf(System.currentTimeMillis())
    fun touched() { lastActivity = System.currentTimeMillis() }

    /** Where the study timer sits, as fractions of the canvas (shared by all notebooks). */
    fun timerPos(): Pair<Float, Float> {
        val p = store.pref("timerPos_$noteId", "0.86,0.92").split(',')
        return (p.getOrNull(0)?.toFloatOrNull() ?: 0.86f) to (p.getOrNull(1)?.toFloatOrNull() ?: 0.92f)
    }
    fun setTimerPos(x: Float, y: Float) = store.setPref("timerPos_$noteId", "$x,$y")

    /** Total study time in this notebook, in milliseconds (sessions add to it). */
    fun studyTotal(): Long = store.pref("study_$noteId", "0").toLongOrNull() ?: 0L
    fun addStudy(ms: Long) { if (ms > 0) store.setPref("study_$noteId", (studyTotal() + ms).toString()) }

    /** The page this notebook was on when it was last closed. */
    var startPage = 0
        private set

    private var prefetchJob: Job? = null

    // ------------------------------------------------ zoomed-in PDF detail & thumbnails (must be initialized before init)
    private var detailPdfInstance: PdfPages? = null
    @Synchronized private fun detailPdf(): PdfPages = detailPdfInstance ?: PdfPages(repo.pdfFile(noteId)).also { detailPdfInstance = it }
    data class Detail(val page: Int, val region: RectF, val bmp: Bitmap, val scale: Float)
    @Volatile private var details: List<Detail> = emptyList()
    private var detailJob: Job? = null

    /** Thumbnails are cached until the page changes (pages are immutable, so identity is enough). */
    internal val thumbs = object : android.util.LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    internal val thumbLock = kotlinx.coroutines.sync.Mutex()
    internal var thumbRenderer: PageRenderer? = null
    private var thumbPdfInstance: PdfPages? = null

    @Synchronized
    internal fun thumbPdf(): PdfPages = thumbPdfInstance ?: PdfPages(repo.pdfFile(noteId)).also { thumbPdfInstance = it }

    internal fun reloadPdfSources() {
        detailJob?.cancel()
        details = emptyList()
        pendingPdf.clear()
        retryPdfAfter.clear()
        pdfSeen.clear()
        pdfWant.clear()
        runCatching { pdf?.close() }
        runCatching { detailPdfInstance?.close() }
        runCatching { thumbPdfInstance?.close() }
        detailPdfInstance = null
        thumbPdfInstance = null
        val f = repo.pdfFile(noteId)
        val hasPdf = f.exists()
        pdf = if (hasPdf) PdfPages(f, getApplication<Application>()) else null
        isPdf = hasPdf
    }

    // ------------------------------------------------------- flashcards + ink links (must be initialized before init)
    internal val study = com.pronotes.app.data.StudyStore(repo.noteDir(noteId))
    var cards by mutableStateOf<List<com.pronotes.app.data.Flashcard>>(emptyList())
        internal set
    var links by mutableStateOf<List<com.pronotes.app.data.InkLink>>(emptyList())
        internal set
    var slides by mutableStateOf<List<com.pronotes.app.data.SlideCard>>(emptyList())
        internal set
    var showSlideShow by mutableStateOf(false)
    /** Canvas is waiting for the user to drag a box for a new flashcard. */
    var capturingFront by mutableStateOf(false)
    var capturingCard by mutableStateOf(false)
    /** Card being created or edited (front picture already cut). */
    data class CardDraft(val card: com.pronotes.app.data.Flashcard, val isNew: Boolean)
    var cardDraft by mutableStateOf<CardDraft?>(null)
    /** Start of a link waiting for its other end. */
    var linkFrom by mutableStateOf<Triple<String, Float, Float>?>(null)
    var linkToDelete by mutableStateOf<String?>(null)
    /** Card waiting for its answer to be cut from the page. */
    var backFor by mutableStateOf<CardDraft?>(null)
    /** Selected region waiting for link destination (page or URL). */
    var linkSheet by mutableStateOf<Pair<String, RectF>?>(null)

    private val memoryTrimListener = MemoryTrimRegistry.Listener { level ->
        if (MemoryTrimRegistry.isCriticalLevel(level)) {
            thumbs.evictAll()
            details = emptyList()
            thumbRenderer?.evictCaches()
        } else {
            thumbs.trimToSize(thumbs.maxSize() / 2)
        }
    }

    init {
        MemoryTrimRegistry.register(memoryTrimListener)
        // Remember tool choices as they change (drop initial snapshot so Frame 0 never writes prefs).
        viewModelScope.launch {
            androidx.compose.runtime.snapshotFlow { toolPreferences() }.drop(1).collect { store.setPref("tools_$noteId", it) }
        }
        val initTool = store.pref("startTool_$noteId").takeIf { it.isNotBlank() }?.let { n ->
            store.setPref("startTool_$noteId", "")
            enumValues<Tool>().firstOrNull { it.name == n }
        }
        if (initTool != null) _tool = initTool
        viewModelScope.launch {
            val savedStartPage = store.pref("page_$noteId", "0").toIntOrNull()?.coerceAtLeast(0) ?: 0
            val (pdfExists, preopenedPdf, loadOutcome) = withContext(Dispatchers.IO) {
                val pdfFile = repo.pdfFile(noteId)
                val exists = pdfFile.exists()
                val openedPdf = if (exists) runCatching { PdfPages(pdfFile, getApplication<Application>()) }.getOrNull() else null
                val pagesResult = runCatching { repo.loadPages(noteId) }
                Triple(exists, openedPdf, pagesResult)
            }
            isPdf = pdfExists || preopenedPdf != null
            if (loadOutcome.isFailure) {
                // Never overwrite an existing notebook on disk with a blank page if loading failed (e.g. OOM).
                loadFailed = true
                loaded = false
                pdf = preopenedPdf
                say("Could not load this notebook safely. Your saved notes were left untouched.")
                return@launch
            }
            val loadedPages = loadOutcome.getOrElse { emptyList() }.ifEmpty {
                listOf(
                    Page(
                        id = UUID.randomUUID().toString(),
                        width = com.pronotes.app.data.PageSize.WIDTH,
                        height = com.pronotes.app.data.PageSize.HEIGHT,
                        paper = com.pronotes.app.data.PaperStyle.RULED,
                    )
                )
            }
            startPage = savedStartPage.coerceIn(0, (loadedPages.size - 1).coerceAtLeast(0))
            pageIndex = startPage
            pages.clear(); pages.addAll(loadedPages)
            pdf = preopenedPdf
            loadStudy()
            loaded = true
            onPagesChanged?.invoke()

            // Immediately rasterize the active PDF page (zero delay!) and prefetch neighbors in parallel.
            prefetchPdf(startPage, immediateCenter = true)

            // Defer non-critical background init & Binder IPC until after the 150ms opening animation settles.
            launch {
                delay(180L)
                runCatching { sysClipboard?.addPrimaryClipChangedListener(systemClipListener) }
                refreshSystemClipboardState()
                launch(Dispatchers.IO) {
                    val tapes = runCatching { com.pronotes.app.data.CustomTapeStore.listTapes(getApplication()) }.getOrElse { emptyList() }
                    withContext(Dispatchers.Main) { customTapes = tapes }
                }
                launch(Dispatchers.IO) {
                    val memos = runCatching { voiceStore.loadAll() }.getOrElse { emptyList() }
                    withContext(Dispatchers.Main) { voiceMemos = memos }
                }
                launch(Dispatchers.IO) { runCatching { repo.markOpened(noteId) } }
                launch(Dispatchers.IO) {
                    runCatching {
                        HandwritingRecognizer.ensureModelReady(settingsFlow.value.toolDefaults.handwritingLanguage)
                    }
                }
            }
        }
    }

    private fun style(key: String, colors: List<Int>, sizes: List<Float>, size: Float, slot: Int): ToolStyle {
        val c = store.swatches("${key}_$noteId", store.swatches(key, colors))
        val sel = saved.getOrNull(slot)?.split(',')
        val color = if (key == "shape") penStyle.color else sel?.getOrNull(0)?.toIntOrNull() ?: c.first()
        val sz = sel?.getOrNull(1)?.toFloatOrNull() ?: size
        val widths = saved.getOrNull(slot + 15)?.split(',')?.mapNotNull { it.toFloatOrNull()?.takeIf { w -> w.isFinite() && w > 0f } }
        val palette = if (color in c) c else (c + color).takeLast(MAX_COLOR_SLOTS)
        return ToolStyle(palette, widths?.takeIf { it.size == sizes.size } ?: sizes, color, sz)
    }

    val currentPage: Page? get() = pages.getOrNull(pageIndex)

    fun renderer() = PageRenderer(repo.noteDir(noteId))

    fun onCurrentPage(i: Int) {
        pageIndex = i
        touched()
        if (loaded) store.setPref("page_$noteId", i.toString())
        prefetchPdf(i)
    }

    /** Clears cached PDF page bitmaps and re-renders the current viewport (used after toggling accurate PDF colors). */
    fun refreshPdfPages() {
        pdf?.evictCache()
        detailPdfInstance?.evictCache()
        thumbPdfInstance?.evictCache()
        thumbs.evictAll()
        details = emptyList()
        prefetchPdf(pageIndex, immediateCenter = true)
        onRedraw?.invoke()
    }

    /** Draws the pages around the current one ahead of time so they never flash white while you swipe. */
    private fun prefetchPdf(center: Int, immediateCenter: Boolean = false) {
        val src = pdf ?: return
        val maxSpan = store.settings.value.performanceMode.pdfPrefetchPages
        val offsets = when {
            maxSpan <= 1 -> intArrayOf(0, 1, -1)
            maxSpan <= 3 -> intArrayOf(0, 1, -1, 2, -2)
            else -> intArrayOf(0, 1, -1, 2, -2, 3, -3, 4)
        }
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            // Let visible pages claim the renderer before speculative work during a fling.
            if (!immediateCenter) delay(100)
            for (d in offsets) {
                val page = pages.getOrNull(center + d) ?: continue
                if (page.pdfPage < 0 || src.cached(page.pdfPage) != null) continue
                if (d != 0) {
                    if (!immediateCenter) kotlinx.coroutines.delay(20)
                    // Do not compete with a page that is actively rendering on screen right now.
                    while (pendingPdf.isNotEmpty()) kotlinx.coroutines.delay(18)
                }
                if (src !== pdf) return@launch
                if (page.pdfPage in pendingPdf || src.cached(page.pdfPage) != null) continue
                val aspect = page.baseHeight / page.baseWidth.coerceAtLeast(1f)
                val w = src.fitWidth(if (d == 0) 960 else 900, aspect)
                val h = (w * aspect).toInt().coerceIn(1, 8192)
                withContext(Dispatchers.IO) { src.render(page.pdfPage, w, h) }
                if (d == 0 && src === pdf) onRedraw?.invoke()
            }
        }
    }

    // ------------------------------------------------------------- brushes

    fun styleFor(t: Tool): ToolStyle? = when (t) {
        Tool.PEN -> penStyle
        Tool.CRAYON -> crayonStyle
        Tool.HIGHLIGHTER -> highlighterStyle
        Tool.SHAPE -> shapeStyle
        else -> null
    }

    private fun shareInkColor(source: Tool, color: Int) {
        val target = if (source == Tool.PEN) Tool.SHAPE else Tool.PEN
        val current = styleFor(target) ?: return
        val palette = if (color in current.colors) current.colors else (current.colors + color).takeLast(MAX_COLOR_SLOTS)
        val updated = current.copy(colors = palette, color = color)
        if (target == Tool.PEN) penStyle = updated else shapeStyle = updated
        val key = if (target == Tool.PEN) "pen" else "shape"
        store.saveSwatches("${key}_$noteId", palette)
        pushRecent(color)
    }

    fun updateStyle(t: Tool, s: ToolStyle) {
        val previous = styleFor(t) ?: return
        val colors = s.colors.distinct().take(MAX_COLOR_SLOTS).ifEmpty { listOf(s.color) }
        val next = s.copy(colors = colors)
        if (previous == next) return
        if (previous.color != next.color) {
            if (t == Tool.PEN || t == Tool.SHAPE) shareInkColor(t, next.color)
            else pushRecent(next.color)
        }
        val key = when (t) {
            Tool.PEN -> { penStyle = next; "pen" }
            Tool.CRAYON -> { crayonStyle = next; "crayon" }
            Tool.HIGHLIGHTER -> { highlighterStyle = next; "highlighter" }
            Tool.SHAPE -> { shapeStyle = next; "shape" }
            else -> return
        }
        // Size, opacity and active-color changes must not rewrite an unchanged palette.
        if (previous.colors != next.colors) store.saveSwatches("${key}_$noteId", next.colors)
    }
    fun shapeFill(): Int? = if (shapeFillOn) shapeFillColor else null

    /** Snapshot returned when the user cycles ink colour via stylus button or Quick Actions. */
    data class ColorCycleResult(
        val tool: Tool,
        val color: Int,
        val palette: List<Int>,
        val activeIndex: Int,
    )

    /**
     * Cycles to the next colour in the active drawing tool's palette.
     * If on a non-coloured tool (e.g. Eraser or Lasso), switches back to Pen and advances Pen's colour
     * so the user can immediately draw in the new ink colour.
     */
    fun cycleQuickColor(): ColorCycleResult {
        val targetTool = if (styleFor(tool) != null) tool else Tool.PEN
        if (tool != targetTool) {
            tool = targetTool
        }
        val style = styleFor(targetTool) ?: penStyle
        val palette = style.colors.distinct().ifEmpty { listOf(style.color) }
        val currentIdx = palette.indexOf(style.color)
        val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % palette.size else 0
        val nextColor = palette[nextIdx]
        updateStyle(targetTool, style.copy(color = nextColor, colors = palette))
        pushRecent(nextColor)
        return ColorCycleResult(
            tool = targetTool,
            color = nextColor,
            palette = palette,
            activeIndex = nextIdx,
        )
    }

    fun addSwatch(t: Tool, color: Int) {
        val s = styleFor(t) ?: return
        if (color !in s.colors && s.colors.size >= MAX_COLOR_SLOTS) return
        updateStyle(t, s.copy(colors = (s.colors + color).distinct(), color = color))
        pushRecent(color)
    }

    fun removeSwatch(t: Tool, index: Int) {
        val s = styleFor(t) ?: return
        if (s.colors.size <= 1 || index !in s.colors.indices) return
        val colors = s.colors.toMutableList().also { it.removeAt(index) }
        updateStyle(t, s.copy(colors = colors, color = if (s.color in colors) s.color else colors.first()))
    }

    fun colorPalettePresets(): List<com.pronotes.app.data.ColorPalettePreset> =
        store.colorPalettePresets()

    fun applyColorPalettePreset(t: Tool, preset: com.pronotes.app.data.ColorPalettePreset) {
        val s = styleFor(t) ?: return
        val cols = preset.colors.distinct().take(MAX_COLOR_SLOTS)
        if (cols.isEmpty()) return
        updateStyle(t, s.copy(colors = cols, color = cols.first()))
        say("Applied \"${preset.name}\" colours")
    }

    fun saveCurrentColorPalettePreset(t: Tool, name: String) {
        val s = styleFor(t) ?: return
        val savedPreset = store.saveColorPalettePreset(name, s.colors)
        say("Saved colour preset \"${savedPreset.name}\"")
    }

    fun deleteColorPalettePreset(id: String) {
        store.deleteColorPalettePreset(id)
    }

    /** Returns the selected TextItem when the Lasso selection targets editable text. */
    fun selectedTextItem(): TextItem? {
        if (selection.isEmpty()) return null
        val p = pages.getOrNull(selectionPage) ?: return null
        val texts = p.items.filter { it.id in selection && it is TextItem }.filterIsInstance<TextItem>()
        return if (texts.size == 1) texts.first() else null
    }

    fun onEraserLifted() { if (settingsFlow.value.eraserAutoSwitch) tool = previousTool }

    /** A tool settings card is open (the editor blurs behind it). */
    var cardOpen by mutableStateOf(false)

    /** Jumps back to the tool used before this one. */
    fun swapToPrevious() { val p = previousTool; tool = p }

    /** Colour and size (page units) of the hover preview dot. */
    fun hoverInk(): Pair<Int, Float>? = when (tool) {
        Tool.PEN, Tool.AUTO_TEXT -> penStyle.color to penStyle.size * penType.sizeFactor
        Tool.CRAYON -> crayonStyle.color to crayonStyle.size
        Tool.HIGHLIGHTER -> highlighterStyle.color to highlighterStyle.size
        Tool.SHAPE -> shapeStyle.color to shapeStyle.size
        else -> null
    }

    fun showCircleChip(r: RectF?) {
        circleChip = r
        chipJob?.cancel()
        if (r != null) chipJob = viewModelScope.launch { delay(3500); circleChip = null }
    }

    private var zoomJob: Job? = null

    fun onZoom(p: Int?) {
        zoomPercent = p
        zoomJob?.cancel()
        if (p != null) {
            zoomJob = viewModelScope.launch {
                delay(1200)
                zoomPercent = null
            }
        }
    }

    fun copySelection() {
        val p = pages.getOrNull(selectionPage) ?: return
        val picked = p.items.filter { it.id in selection }
        if (picked.isEmpty()) return
        ProNotesClipboard.items = picked
        ProNotesClipboard.lastInternalCopyMs = System.currentTimeMillis()
        hasClipboard = true
        mirrorSelectionToSystemClipboard(picked)
        val hasInk = picked.any { it is InkItem }
        say(if (hasInk) "Handwriting copied — tap Paste anywhere" else "Copied")
    }

    /** Recognizes selected handwriting (or text items) and copies clean plain text directly to the system clipboard. */
    fun copySelectionAsText() {
        val p = pages.getOrNull(selectionPage) ?: return
        val picked = p.items.filter { it.id in selection }
        if (picked.isEmpty()) return
        val cm = sysClipboard ?: return
        val existingText = picked.mapNotNull { item ->
            when (item) {
                is TextItem -> stripInlineBoldMarkers(item.text).trim().takeIf { it.isNotEmpty() }
                is StickyItem -> item.allText().trim().takeIf { it.isNotEmpty() }
                is WebLinkItem -> item.url.trim().takeIf { it.isNotEmpty() }
                is TableItem -> item.cells.filter { it.isNotBlank() }.joinToString(" | ").takeIf { it.isNotEmpty() }
                is DiagramItem -> (listOf(item.title) + item.labels).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }
                is MindNodeItem -> item.label.trim().takeIf { it.isNotEmpty() }
                is WriteBoxItem -> item.convertedText.trim().takeIf { it.isNotEmpty() }
                else -> null
            }
        }
        val selectedInk = picked.filterIsInstance<InkItem>()
        if (selectedInk.isEmpty()) {
            val joined = existingText.joinToString("\n\n")
            if (joined.isBlank()) {
                say("No handwriting or text selected")
                return
            }
            runCatching {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Pro Notes", joined))
                systemHasClipboard = true
            }
            say("Copied text to clipboard")
            return
        }
        viewModelScope.launch {
            val union = RectF(selectedInk.first().bounds)
            selectedInk.forEach { union.union(it.bounds) }
            val timedStrokes = extractTimedStrokes(selectedInk)
            val result = runCatching {
                HandwritingRecognizer.recognize(
                    strokes = timedStrokes,
                    writingWidth = union.width().coerceAtLeast(64f),
                    writingHeight = union.height().coerceAtLeast(48f),
                    languageTag = settingsFlow.value.toolDefaults.handwritingLanguage,
                    allowFallback = true,
                )
            }.getOrNull() ?: HandwritingRecognitionResult("")
            val recognized = result.text.trim()
            val combined = (existingText + listOfNotNull(recognized.takeIf { it.isNotBlank() })).joinToString("\n\n").trim()
            if (combined.isBlank()) {
                say("Could not read handwriting as text")
                return@launch
            }
            runCatching {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Pro Notes Handwriting", combined))
                systemHasClipboard = true
            }
            say("Copied handwriting as text")
        }
    }

    private fun mirrorSelectionToSystemClipboard(items: List<PageItem>) {
        val cm = sysClipboard ?: return
        val app = getApplication<Application>()
        val extractedText = items.mapNotNull { item ->
            when (item) {
                is TextItem -> stripInlineBoldMarkers(item.text).trim().takeIf { it.isNotEmpty() }
                is StickyItem -> item.allText().trim().takeIf { it.isNotEmpty() }
                is WebLinkItem -> item.url.trim().takeIf { it.isNotEmpty() }
                is TableItem -> item.cells.filter { it.isNotBlank() }.joinToString(" | ").takeIf { it.isNotEmpty() }
                is DiagramItem -> (listOf(item.title) + item.labels).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }
                is MindNodeItem -> item.label.trim().takeIf { it.isNotEmpty() }
                is WriteBoxItem -> item.convertedText.trim().takeIf { it.isNotEmpty() }
                else -> null
            }
        }.joinToString("\n\n")

        if (extractedText.isNotBlank()) {
            runCatching {
                suppressNextSystemClipEvent = true
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Pro Notes", extractedText))
                val ts = cm.primaryClipDescription?.timestamp ?: System.currentTimeMillis()
                ProNotesClipboard.lastMirroredSystemClipTimestamp = ts
                ProNotesClipboard.lastInternalCopyMs = maxOf(ProNotesClipboard.lastInternalCopyMs, ts, System.currentTimeMillis())
                systemHasClipboard = true
            }
        } else {
            // Render ink/image selection to a cached PNG so it can also be pasted into other Android apps,
            // while keeping ProNotesClipboard vector strokes authoritative when pasting inside Pro Notes!
            viewModelScope.launch {
                val bmp = selectionImage() ?: return@launch
                val uri = withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(app.cacheDir, "clipboard").apply { mkdirs() }
                        val out = File(dir, "pronotes_clip.png")
                        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                        androidx.core.content.FileProvider.getUriForFile(app, app.packageName + ".files", out)
                    }.getOrNull()
                }
                bmp.recycle()
                if (uri != null) {
                    runCatching {
                        suppressNextSystemClipEvent = true
                        cm.setPrimaryClip(android.content.ClipData.newUri(app.contentResolver, "Pro Notes Selection", uri))
                        val ts = cm.primaryClipDescription?.timestamp ?: System.currentTimeMillis()
                        ProNotesClipboard.lastMirroredSystemClipTimestamp = ts
                        ProNotesClipboard.lastInternalCopyMs = maxOf(ProNotesClipboard.lastInternalCopyMs, ts, System.currentTimeMillis())
                        systemHasClipboard = true
                    }
                }
            }
        }
    }

    fun cutSelection() { copySelection(); deleteSelection() }

    internal fun selectionUnion(): RectF? {
        val p = pages.getOrNull(selectionPage) ?: return null
        val items = p.items.filter { it.id in selection }
        if (items.isEmpty()) return null
        return RectF(items.first().bounds).also { r -> items.drop(1).forEach { r.union(it.bounds) } }
    }

    /** Selected items keep their order among themselves and move above (or below) the rest. */
    fun arrange(toFront: Boolean) {
        val p = pages.getOrNull(selectionPage) ?: return
        val (sel, rest) = p.items.partition { it.id in selection }
        beginEdit(selectionPage)
        applyItems(selectionPage, if (toFront) rest + sel else sel + rest)
    }

    fun rotateSelection(deg: Float) = transformSelection { r -> android.graphics.Matrix().apply { setRotate(deg, r.centerX(), r.centerY()) } to (1f to deg) }
    fun resizeSelection(factor: Float) {
        if (!factor.isFinite() || factor !in 0.1f..5f) return
        transformSelection { bounds ->
            android.graphics.Matrix().apply { setScale(factor, factor, bounds.centerX(), bounds.centerY()) } to (factor to 0f)
        }
    }

    fun flipSelection() = transformSelection { r -> android.graphics.Matrix().apply { setScale(-1f, 1f, r.centerX(), r.centerY()) } to (1f to 0f) }

    private fun transformSelection(build: (RectF) -> Pair<android.graphics.Matrix, Pair<Float, Float>>) {
        val p = pages.getOrNull(selectionPage) ?: return
        val r = selectionUnion() ?: return
        val (m, sd) = build(r)
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { if (it.id in selection) it.transformed(m, sd.first, sd.second) else it })
    }

    /** Renders the selection on a transparent bitmap, for sharing as a picture. */
    suspend fun selectionImage(): Bitmap? = withContext(Dispatchers.Default) {
        val p = pages.getOrNull(selectionPage) ?: return@withContext null
        val r = selectionUnion() ?: return@withContext null
        r.inset(-16f, -16f)
        val rawScale = (3200f / maxOf(r.width(), r.height()).coerceAtLeast(1f)).coerceIn(1f, 3f)
        val areaScale = kotlin.math.sqrt(12_000_000.0 / (r.width() * r.height()).coerceAtLeast(1f)).toFloat()
        val scale = minOf(rawScale, areaScale).coerceIn(0.5f, 3f)
        val bmp = Bitmap.createBitmap((r.width() * scale).toInt().coerceAtLeast(1), (r.height() * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val m = android.graphics.Matrix().apply { setTranslate(-r.left, -r.top); postScale(scale, scale) }
        val c = Canvas(bmp)
        c.concat(m)
        renderer().drawItems(c, p.items.filter { it.id in selection }, m)
        bmp
    }

    /** Saves the current Lasso selection as a reusable custom sticker with automatic background cutout when separable. */
    fun saveSelectionAsSticker() {
        if (selection.isEmpty()) return
        viewModelScope.launch {
            val bmp = selectionImage()
            if (bmp == null) {
                say("Nothing selected to save as sticker")
                return@launch
            }
            val (saved, didCutout) = withContext(Dispatchers.IO) {
                var cutoutBmp: Bitmap? = null
                try {
                    val (processed, separated) = StickerLibrary.cutoutLassoSticker(bmp)
                    if (processed !== bmp) cutoutBmp = processed
                    val file = StickerLibrary.saveCustomBitmap(getApplication<Application>(), processed)
                    file to separated
                } finally {
                    if (cutoutBmp != null && cutoutBmp !== bmp) cutoutBmp?.recycle()
                    bmp.recycle()
                }
            }
            if (saved != null) {
                say(if (didCutout) "Saved cutout sticker" else "Saved to Stickers")
            } else {
                say("Could not save sticker")
            }
        }
    }

    /** Saves a cropped page/PDF region (masked to [outline] if provided) as a reusable custom sticker with automatic background cutout. */
    fun saveRegionAsSticker(page: Int, rect: RectF, outline: List<Pair<Float, Float>>? = null) {
        val p = pages.getOrNull(page) ?: return
        viewModelScope.launch {
            val bmp = clippedRegionBitmap(p, rect, outline)
            if (bmp == null) {
                say("Could not capture area")
                return@launch
            }
            val (saved, didCutout) = withContext(Dispatchers.IO) {
                var cutoutBmp: Bitmap? = null
                try {
                    val (processed, separated) = StickerLibrary.cutoutLassoSticker(bmp)
                    if (processed !== bmp) cutoutBmp = processed
                    val file = StickerLibrary.saveCustomBitmap(getApplication<Application>(), processed)
                    file to separated
                } finally {
                    if (cutoutBmp != null && cutoutBmp !== bmp) cutoutBmp?.recycle()
                    bmp.recycle()
                }
            }
            clearPdfRegionSel()
            if (saved != null) {
                say(if (didCutout) "Saved cutout sticker" else "Saved to Stickers")
            } else {
                say("Could not save sticker")
            }
        }
    }

    suspend fun pageImage(index: Int): Bitmap? = thumbnail(index, 1600)

    fun movePage(from: Int, to: Int) {
        if (from !in pages.indices || to !in pages.indices || from == to) return
        val p = pages.removeAt(from)
        pages.add(to, p)
        undoStack.clear(); redoStack.clear(); refreshUndo()
        if (pageIndex == from) pageIndex = to
        structureDirty = true
        scheduleSave(); onPagesChanged?.invoke()
    }

    // ----------------------------------------------------------- pen presets
    val presets = store.presets

    fun savePreset(name: String = "") =
        store.addPreset(com.pronotes.app.data.PenPreset(penType.name, penStyle.color, penStyle.size, name.trim()))
    fun renamePreset(p: com.pronotes.app.data.PenPreset, newName: String) = store.renamePreset(p, newName)
    fun removePreset(p: com.pronotes.app.data.PenPreset) = store.removePreset(p)
    fun applyPreset(p: com.pronotes.app.data.PenPreset) {
        penType = runCatching { PenType.valueOf(p.type) }.getOrDefault(PenType.FOUNTAIN)
        val colors = if (p.color in penStyle.colors) penStyle.colors else (penStyle.colors + p.color).takeLast(MAX_COLOR_SLOTS)
        updateStyle(Tool.PEN, penStyle.copy(colors = colors, color = p.color, size = p.size))
        tool = Tool.PEN
    }

    fun setPenName(name: String) = notebookSettings.update { it.copy(penName = name.trim().ifBlank { "Pro Stylus" }) }

    fun clearPageInk() {
        val p = currentPage ?: return
        val removable = p.items.any { it is InkItem && !it.isLocked }
        if (!removable) {
            if (p.items.any { it is InkItem && it.isLocked }) say("Locked items are protected — unlock them in Lasso first")
            return
        }
        beginEdit(pageIndex)
        applyItems(pageIndex, p.items.filter { it !is InkItem || it.isLocked })
    }

    /** Places a custom sticker file onto [targetPage] preserving 100% original bytes/quality when opacity is full. */
    fun insertStickerFile(
        file: File,
        targetPage: Int = pageIndex,
        targetX: Float? = null,
        targetY: Float? = null,
        onPlaced: (Int, Long) -> Unit,
    ) {
        val td = settingsFlow.value.toolDefaults
        viewModelScope.launch {
            activeLoaderLabel = "Adding sticker…"
            try {
                val (name, bw, bh) = withContext(Dispatchers.IO) {
                    val (w0, h0) = repo.orientedImageBounds(file)
                    if (td.stickerOpacity >= 0.99f) {
                        val ext = file.extension.lowercase().ifBlank { "png" }
                        val n = "sticker_${UUID.randomUUID()}.$ext"
                        AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), n)) { out ->
                            file.inputStream().use { input -> input.copyTo(out, bufferSize = 64 * 1024) }
                        }
                        Triple(n, w0, h0)
                    } else {
                        val src = StickerLibrary.bitmap(Sticker.Custom(file), 8192) ?: error("Could not decode sticker")
                        val processed = applyBitmapEffects(src, td.stickerOpacity, drawBorder = false)
                        val n = "sticker_${UUID.randomUUID()}.png"
                        AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), n)) { out ->
                            processed.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        if (processed !== src) processed.recycle()
                        val pw = src.width.toFloat().coerceAtLeast(1f)
                        val ph = src.height.toFloat().coerceAtLeast(1f)
                        src.recycle()
                        Triple(n, pw, ph)
                    }
                }
                val idx = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                val p = pages.getOrNull(idx) ?: return@launch
                val w = (300f * td.stickerScale.coerceIn(0.4f, 2f)).coerceIn(90f, p.width * 0.85f)
                val h = if (td.stickerLockAspect && bw > 0f) w * bh / bw else w
                val ix = ((targetX ?: (p.width / 2f)) - w / 2f).coerceIn(16f, (p.width - w - 16f).coerceAtLeast(16f))
                val iy = ((targetY ?: (p.height / 3f + h / 2f)) - h / 2f).coerceIn(16f, (p.height - h - 16f).coerceAtLeast(16f))
                val item = ImageItem(ItemIds.next(), name, ix, iy, w, h)
                beginEdit(idx)
                applyItems(idx, p.items + item)
                onPlaced(idx, item.id)
            } finally {
                if (activeLoaderLabel == "Adding sticker…") activeLoaderLabel = ""
            }
        }
    }

    /** Places a sticker picture onto [targetPage] near ([targetX], [targetY]) or page centre and returns it for selection. */
    fun insertStickerBitmap(
        bmp: Bitmap,
        targetPage: Int = pageIndex,
        targetX: Float? = null,
        targetY: Float? = null,
        onPlaced: (Int, Long) -> Unit,
    ) {
        val td = settingsFlow.value.toolDefaults
        viewModelScope.launch {
            activeLoaderLabel = "Adding sticker…"
            try {
                val processed = withContext(Dispatchers.Default) {
                    if (td.stickerOpacity >= 0.99f) bmp
                    else applyBitmapEffects(bmp, td.stickerOpacity, drawBorder = false)
                }
                val name = withContext(Dispatchers.IO) {
                    val n = "sticker_${UUID.randomUUID()}.png"
                    AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), n)) { out ->
                        processed.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    n
                }
                val idx = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                val p = pages.getOrNull(idx) ?: return@launch
                val w = (300f * td.stickerScale.coerceIn(0.4f, 2f)).coerceIn(90f, p.width * 0.85f)
                val h = if (td.stickerLockAspect && bmp.width > 0) w * bmp.height / bmp.width else w
                val ix = ((targetX ?: (p.width / 2f)) - w / 2f).coerceIn(16f, (p.width - w - 16f).coerceAtLeast(16f))
                val iy = ((targetY ?: (p.height / 3f + h / 2f)) - h / 2f).coerceIn(16f, (p.height - h - 16f).coerceAtLeast(16f))
                val item = ImageItem(ItemIds.next(), name, ix, iy, w, h)
                beginEdit(idx)
                applyItems(idx, p.items + item)
                onPlaced(idx, item.id)
            } finally {
                if (activeLoaderLabel == "Adding sticker…") activeLoaderLabel = ""
            }
        }
    }

    /** Refreshes Android system clipboard status (call on resume when Android grants clipboard focus). */
    fun refreshSystemClipboardState() {
        val cm = sysClipboard ?: return
        val hasPrimary = runCatching { cm.hasPrimaryClip() }.getOrDefault(false)
        systemHasClipboard = hasPrimary
        if (hasPrimary) {
            val ts = runCatching { cm.primaryClipDescription?.timestamp ?: 0L }.getOrDefault(0L)
            if (ts > 0L && ts != ProNotesClipboard.lastMirroredSystemClipTimestamp && ts > ProNotesClipboard.lastInternalCopyMs) {
                lastExternalClipChangeMs = maxOf(lastExternalClipChangeMs, ts)
            }
        }
    }

    /** True when either internal selection clipboard or Android whole-phone system clipboard has content. */
    fun hasAnyClipboardContent(): Boolean {
        if (ProNotesClipboard.items.isNotEmpty() || systemHasClipboard) return true
        val hasSys = runCatching { sysClipboard?.hasPrimaryClip() == true }.getOrDefault(false)
        if (hasSys != systemHasClipboard) systemHasClipboard = hasSys
        return hasSys
    }

    /** Returns true if the phone's system clipboard was updated more recently than our in-app selection copy. */
    private fun shouldPreferSystemClipboard(): Boolean {
        if (ProNotesClipboard.items.isEmpty()) return true
        val cm = sysClipboard ?: return false
        if (!runCatching { cm.hasPrimaryClip() }.getOrDefault(false)) return false
        val descTs = runCatching { cm.primaryClipDescription?.timestamp ?: 0L }.getOrDefault(0L)
        if (descTs > 0L && descTs != ProNotesClipboard.lastMirroredSystemClipTimestamp && descTs > ProNotesClipboard.lastInternalCopyMs + 250L) {
            return true
        }
        return lastExternalClipChangeMs > ProNotesClipboard.lastInternalCopyMs + 250L
    }

    /** Pastes from either the phone's Android system clipboard (text, HTML, images/screenshots) or in-app selection clipboard. */
    fun paste(onPlaced: (Int, Set<Long>) -> Unit = { _, _ -> }): Pair<Int, Set<Long>>? =
        pasteInto(pageIndex, null, null, onPlaced)

    /** Pastes clipboard items (whole-phone image/text/HTML or in-app selection) centred around ([x], [y]) on [page]. */
    fun pasteAt(page: Int, x: Float, y: Float, onPlaced: (Int, Set<Long>) -> Unit = { _, _ -> }): Pair<Int, Set<Long>>? =
        pasteInto(page, x, y, onPlaced)

    private fun pasteInto(
        page: Int,
        x: Float?,
        y: Float?,
        onPlaced: (Int, Set<Long>) -> Unit,
    ): Pair<Int, Set<Long>>? {
        if (readOnly) return null
        val idx = page.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val p = pages.getOrNull(idx) ?: return null

        fun pasteInternal(): Pair<Int, Set<Long>>? {
            val clipItems = ProNotesClipboard.items
            if (clipItems.isEmpty()) return null
            val copies = if (x != null && y != null) {
                val union = RectF(clipItems.first().bounds).apply {
                    clipItems.drop(1).forEach { union(it.bounds) }
                }
                val dx = x - union.centerX()
                val dy = y - union.centerY()
                clipItems.map { it.translated(dx, dy).withId(ItemIds.next()) }
            } else {
                val nudged = clipItems.map { it.translated(40f, 40f).withId(ItemIds.next()) }
                ProNotesClipboard.items = nudged
                nudged
            }
            beginEdit(idx)
            applyItems(idx, p.items + copies)
            val ids = copies.map { it.id }.toSet()
            onPlaced(idx, ids)
            return idx to ids
        }

        fun pasteFromSystem(): Pair<Int, Set<Long>>? {
            val app = getApplication<Application>()
            val cm = sysClipboard ?: return null
            val clip = runCatching { cm.primaryClip }.getOrNull() ?: return null
            if (clip.itemCount == 0) return null

            // 1. Check all clip items for pasted images / screenshots / stickers from anywhere on the phone
            val imageUris = ArrayList<Uri>()
            val descIsImage = clip.description?.let { d ->
                (0 until d.mimeTypeCount).any { d.getMimeType(it).startsWith("image/") }
            } == true
            for (i in 0 until clip.itemCount) {
                val uri = clip.getItemAt(i).uri ?: continue
                val mime = runCatching { app.contentResolver.getType(uri) }.getOrNull().orEmpty()
                val path = uri.toString().lowercase()
                val looksLikeImg = mime.startsWith("image/") ||
                    descIsImage ||
                    path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".webp") || path.endsWith(".gif")
                if (looksLikeImg) {
                    imageUris.add(uri)
                }
            }
            if (imageUris.isNotEmpty()) {
                val baseX = x ?: (p.width / 2f)
                val baseY = y ?: (p.height * 0.36f)
                imageUris.forEachIndexed { i, uri ->
                    insertImage(uri, idx, baseX + i * 24f, baseY + i * 24f) { placedPage, id ->
                        onPlaced(placedPage, setOf(id))
                    }
                }
                say(if (imageUris.size == 1) "Pasted image from clipboard" else "Pasted ${imageUris.size} images")
                return null // Async placement notifies via onPlaced
            }

            // 2. Extract plain text, rich HTML text, or URI text from the phone's clipboard
            val parts = ArrayList<String>()
            for (i in 0 until clip.itemCount) {
                val clipItem = clip.getItemAt(i)
                val raw = when {
                    !clipItem.text.isNullOrBlank() -> clipItem.text.toString()
                    !clipItem.htmlText.isNullOrBlank() -> android.text.Html.fromHtml(
                        clipItem.htmlText,
                        android.text.Html.FROM_HTML_MODE_COMPACT,
                    ).toString()
                    else -> runCatching { clipItem.coerceToText(app)?.toString() }.getOrNull().orEmpty()
                }.trim()
                if (raw.isNotEmpty()) parts.add(raw)
            }
            val clipText = parts.joinToString("\n\n").trim()
            if (clipText.isNotEmpty()) {
                val targetX = (x ?: (p.width * 0.10f)).coerceIn(36f, (p.width - 220f).coerceAtLeast(36f))
                val targetY = (y ?: (p.height * 0.18f)).coerceIn(36f, (p.height - 96f).coerceAtLeast(36f))
                val maxWidth = (p.width - targetX - 36f).coerceAtLeast(240f)
                val wrappedText = wrapPastedText(clipText, textSize, textStyle, maxWidth)
                val item = TextItem(
                    id = ItemIds.next(),
                    text = wrappedText,
                    x = targetX,
                    y = targetY,
                    size = textSize,
                    color = textColor,
                    style = textStyle,
                )
                beginEdit(idx)
                applyItems(idx, p.items + item)
                val ids = setOf(item.id)
                onPlaced(idx, ids)
                say("Pasted from clipboard")
                return idx to ids
            }
            return null
        }

        val preferSystem = shouldPreferSystemClipboard()
        if (preferSystem) {
            val sysResult = pasteFromSystem()
            if (sysResult != null) return sysResult
            // Note: async image paste already triggered insertImage if clip had image URIs
            val hasSysImages = runCatching {
                val c = sysClipboard?.primaryClip
                c != null && (0 until c.itemCount).any { c.getItemAt(it).uri != null }
            }.getOrDefault(false)
            if (hasSysImages) return null
            return pasteInternal() ?: run {
                say("Nothing to paste")
                null
            }
        } else {
            return pasteInternal() ?: pasteFromSystem() ?: run {
                say("Nothing to paste")
                null
            }
        }
    }

    /** Wraps long pasted paragraphs cleanly so text copied from browsers/apps fits inside the page width. */
    private fun wrapPastedText(text: String, fontSize: Float, style: TextStyleSpec, maxWidth: Float): String {
        val approxCharW = (fontSize * 0.56f).coerceAtLeast(8f)
        val maxCharsPerLine = (maxWidth / approxCharW).toInt().coerceIn(18, 96)
        val out = StringBuilder(text.length + 32)
        val paragraphs = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        paragraphs.forEachIndexed { pIdx, para ->
            if (pIdx > 0) out.append('\n')
            if (para.length <= maxCharsPerLine) {
                out.append(para)
            } else {
                var lineLen = 0
                val words = para.split(Regex("(?<=\\s)"))
                for (word in words) {
                    if (lineLen > 0 && lineLen + word.length > maxCharsPerLine) {
                        out.append('\n')
                        val trimmed = word.trimStart()
                        out.append(trimmed)
                        lineLen = trimmed.length
                    } else {
                        out.append(word)
                        lineLen += word.length
                    }
                }
            }
        }
        return out.toString().trimEnd()
    }

    private fun applyBitmapEffects(src: Bitmap, opacity: Float, drawBorder: Boolean): Bitmap {
        val out = Bitmap.createBitmap(src.width.coerceAtLeast(1), src.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (opacity.coerceIn(0.2f, 1f) * 255f).toInt()
        }
        c.drawBitmap(src, 0f, 0f, p)
        if (drawBorder) {
            val strokeW = (maxOf(src.width, src.height) * 0.008f).coerceIn(2f, 8f)
            val borderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = strokeW
                color = (0x33000000).toInt()
            }
            c.drawRect(strokeW / 2f, strokeW / 2f, out.width - strokeW / 2f, out.height - strokeW / 2f, borderPaint)
        }
        return out
    }

    fun bookmarkPages(ids: Set<String>, marked: Boolean) {
        if (readOnly) return
        for (i in pages.indices) {
            val page = pages[i]
            if (page.id in ids && page.bookmarked != marked) {
                pages[i] = page.copy(bookmarked = marked)
                dirtyPageIds += page.id
            }
        }
        scheduleSave()
        onPagesChanged?.invoke()
    }

    fun toggleBookmark() {
        val p = currentPage ?: return
        pages[pageIndex] = p.copy(bookmarked = !p.bookmarked)
        dirtyPageIds += p.id
        scheduleSave(); onPagesChanged?.invoke()
    }

    fun renameBookmark(targetPageIndex: Int = pageIndex, newTitle: String) {
        if (readOnly || targetPageIndex !in pages.indices) return
        val p = pages[targetPageIndex]
        val cleaned = newTitle.trim().take(80)
        pages[targetPageIndex] = p.copy(bookmarked = true, bookmarkTitle = cleaned)
        dirtyPageIds += p.id
        scheduleSave()
        onPagesChanged?.invoke()
        say(if (cleaned.isNotEmpty()) "Bookmark renamed to $cleaned" else "Bookmark name reset to Page ${targetPageIndex + 1}")
    }

    fun rename(newTitle: String) {
        if (newTitle.isBlank()) return
        title = newTitle
        viewModelScope.launch { repo.renameNotebook(noteId, newTitle) }
    }

    fun recentColors(): List<Int> = recentPalette
    fun pushRecent(c: Int) {
        val next = (listOf(c) + recentPalette).distinct().take(MAX_COLOR_SLOTS)
        if (next == recentPalette) return
        recentPalette = next
        store.setPref("recentColors_$noteId", next.joinToString(","))
    }
    fun brushFor(t: Tool): Brush {
        val td = settingsFlow.value.toolDefaults
        return when (t) {
            Tool.CRAYON -> Brushes.create(
                Brushes.CRAYON,
                crayonStyle.color,
                crayonStyle.size,
                td.crayonOpacity,
            )
            Tool.HIGHLIGHTER -> {
                Brushes.highlightAlpha = (settingsFlow.value.highlighterOpacity.coerceIn(0.3f, 0.9f) * 255).toInt()
                Brushes.create(Brushes.HIGHLIGHTER, highlighterStyle.color, highlighterStyle.size)
            }
            Tool.SHAPE -> Brushes.create(
                if (shapeDashed) Brushes.DASHED else Brushes.PEN,
                shapeStyle.color,
                shapeStyle.size,
                td.shapeOpacity,
            )
            else -> Brushes.createCustomPen(
                baseFamily = penType.family,
                color = penStyle.color,
                size = penStyle.size * penType.sizeFactor,
                opacity = td.penOpacity,
                pressureEnabled = td.pressureEnabled,
                pressureSensitivity = td.pressureSensitivity,
                nibRoundness = td.penNibRoundness,
                nibAngleDeg = td.penNibAngleDeg,
                strokeStyle = td.penStrokeStyle,
            )
        }
    }

    fun eraserRadiusPx(density: Float): Float = (eraserCustomDp ?: listOf(8f, 16f, 30f)[eraserSize]) * density

    // --------------------------------------------------------------- edits

    fun beginEdit(page: Int) {
        val p = pages.getOrNull(page) ?: return
        recordEdit(mapOf(page to p.items))
    }

    private fun recordEdit(previous: Map<Int, List<PageItem>>) {
        undoStack.addLast(previous)
        if (undoStack.size > 200) undoStack.removeFirst()
        redoStack.clear()
        refreshUndo()
    }

    fun setItems(page: Int, items0: List<PageItem>) {
        touched()
        val p = pages.getOrNull(page) ?: return
        val oldIds = if (voiceRecorder.state.value.isRecording && !voiceRecorder.state.value.isPaused) {
            p.items.mapTo(HashSet(p.items.size)) { it.id }
        } else null
        val valid = items0.withValidMathAnswers(p.items)
        pages[page] = p.copy(items = valid)
        if (oldIds != null) {
            valid.forEach { item ->
                if (item.id !in oldIds) voiceRecorder.recordCanvasItem(item.id, page)
            }
        }
        dirtyPageIds += p.id
        scheduleSave()
    }

    internal fun commitPageItemsEdit(changes: Map<Int, List<PageItem>>) {
        if (changes.isEmpty() || changes.keys.any { it !in pages.indices }) return
        recordEdit(changes.keys.associateWith { pages[it].items })
        touched()
        replacePageItems(changes, recordReplay = true)
        scheduleSave()
    }

    private fun replacePageItems(changes: Map<Int, List<PageItem>>, recordReplay: Boolean = false) {
        val trackReplay = recordReplay && voiceRecorder.state.value.isRecording && !voiceRecorder.state.value.isPaused
        changes.forEach { (index, items) ->
            val page = pages[index]
            val oldIds = if (trackReplay) page.items.mapTo(HashSet(page.items.size)) { it.id } else null
            val next = items.withValidMathAnswers()
            pages[index] = page.copy(items = next)
            if (oldIds != null) {
                next.forEach { item ->
                    if (item.id !in oldIds) voiceRecorder.recordCanvasItem(item.id, index)
                }
            }
            dirtyPageIds += page.id
        }
    }

    /** Pen is down: the toolbar fades so you can write under it. */
    var penActive by mutableStateOf(false)

    /** Pattern for new tape. */


    fun useTapeImage(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val fileName = withContext(Dispatchers.IO) {
                com.pronotes.app.data.CustomTapeStore.importTape(app, uri)
            }
            if (fileName == null) {
                say("Could not read tape image.")
                return@launch
            }
            customTapes = com.pronotes.app.data.CustomTapeStore.listTapes(app)
            tapePattern = "apptape:$fileName"
            renderer().evictCaches()
            tool = Tool.TAPE
            say("Custom tape saved for reuse")
        }
    }

    fun deleteCustomTape(fileName: String) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                com.pronotes.app.data.CustomTapeStore.deleteTape(app, fileName)
            }
            customTapes = com.pronotes.app.data.CustomTapeStore.listTapes(app)
            if (tapePattern == "apptape:$fileName") tapePattern = "stripes"
            renderer().evictCaches()
        }
    }

    /**
     * Template sheet: apply [style] with spacing and colours to this page, a new page after it,
     * or every writing page (PDF pages and covers are left alone).
     */
    fun applyTemplate(style: PaperStyle, scale: Float, lineColor: Int?, paperColor: Int?, target: Int) {
        fun styled(p: Page) = p.copy(paper = style, lineScale = scale, lineColor = lineColor, paperColor = paperColor ?: p.paperColor)
        when (target) {
            0 -> {
                val p = currentPage ?: return
                pages[pageIndex] = styled(p)
                dirtyPageIds += p.id
            }
            1 -> {
                val base = styled(newPage())
                pages.add(pageIndex + 1, base)
                dirtyPageIds += base.id
                structureDirty = true
                undoStack.clear(); redoStack.clear(); refreshUndo()
                scheduleSave(); onPagesChanged?.invoke(); onScrollTo?.invoke(pageIndex + 1)
                return
            }
            else -> pages.indices.forEach { i ->
                val p = pages[i]
                if (p.pdfPage < 0 && p.cover == null && p.bgImage == null) {
                    pages[i] = styled(p)
                    dirtyPageIds += p.id
                }
            }
        }
        scheduleSave(); onPagesChanged?.invoke()
    }

    internal fun applyItems(page: Int, items: List<PageItem>) {
        setItems(page, items)
        onPagesChanged?.invoke()
    }

    fun undo() = swap(undoStack, redoStack, showDestination = false)
    fun redo() = swap(redoStack, undoStack, showDestination = true)

    private fun swap(
        from: ArrayDeque<Map<Int, List<PageItem>>>,
        to: ArrayDeque<Map<Int, List<PageItem>>>,
        showDestination: Boolean,
    ) {
        val rawChanges = from.removeLastOrNull() ?: return
        val changes = rawChanges.filterKeys { it in pages.indices }
        if (changes.isEmpty()) {
            refreshUndo()
            return
        }
        onSelection(pageIndex, emptySet(), null)
        to.addLast(changes.keys.associateWith { pages[it].items })
        if (to.size > 80) to.removeFirstOrNull()
        changes.keys.forEach { idx ->
            pages.getOrNull(idx)?.let { dirtyPageIds += it.id }
        }
        replacePageItems(changes)
        refreshUndo(); scheduleSave(); onPagesChanged?.invoke()
        val idx = if (showDestination) changes.keys.last() else changes.keys.first()
        if (idx != pageIndex) onScrollTo?.invoke(idx)
    }

    internal fun refreshUndo() {
        canUndo = undoStack.isNotEmpty(); canRedo = redoStack.isNotEmpty()
    }

    fun onSelection(page: Int, ids: Set<Long>, bounds: RectF?) {
        selection = ids
        selectionPage = page
        selectionBounds = bounds
    }

    fun deleteSelection() {
        val page = pages.getOrNull(selectionPage) ?: return
        deletePageItems(page.id, selection)
    }

    internal fun deletePageItems(pageId: String, ids: Set<Long>) {
        val index = pages.indexOfFirst { it.id == pageId }
        val page = pages.getOrNull(index) ?: return
        if (readOnly || page.items.none { it.id in ids }) return
        val unlockedIds = page.items.filter { it.id in ids && !it.isLocked }.map { it.id }.toSet()
        if (unlockedIds.isEmpty()) {
            say("Selected items are locked — unlock first to delete")
            return
        }
        val lockedSkipped = page.items.any { it.id in ids && it.isLocked }
        beginEdit(index)
        applyItems(index, page.items.filterNot { it.id in unlockedIds })
        if (lockedSkipped) say("Deleted unlocked items; locked items stayed protected")
    }

    fun selectionLockState(): Pair<Boolean, Boolean> {
        val p = pages.getOrNull(selectionPage) ?: return false to false
        val selItems = p.items.filter { it.id in selection }
        if (selItems.isEmpty()) return false to false
        return selItems.any { it.isLocked } to selItems.all { it.isLocked }
    }

    fun toggleSelectionLock() {
        val p = pages.getOrNull(selectionPage) ?: return
        if (readOnly || selection.isEmpty()) return
        val (_, allLocked) = selectionLockState()
        val nextLocked = !allLocked
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { if (it.id in selection) it.withLocked(nextLocked) else it })
        say(if (nextLocked) "Protected from eraser & edits" else "Selection unlocked")
    }

    fun duplicateSelection(): Set<Long> {
        val p = pages.getOrNull(selectionPage) ?: return emptySet()
        beginEdit(selectionPage)
        val copies = p.items.filter { it.id in selection }.map { it.withLocked(false).translated(30f, 30f).withId(ItemIds.next()) }
        applyItems(selectionPage, p.items + copies)
        return copies.map { it.id }.toSet()
    }

    fun recolorSelection(color: Int) {
        val p = pages.getOrNull(selectionPage) ?: return
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { item ->
            if (item.id !in selection || item.isLocked) item
            else when (item) {
                is InkItem -> item.withStroke(Stroke(Brushes.recolor(item.stroke.brush, color, item.brushFamily), item.stroke.inputs))
                is TextItem -> item.copy(color = color)
                is TapeItem -> item.copy(color = color)
                is StickyItem -> item.copy(color = color)
                is WebLinkItem -> item.copy(color = color)
                is TableItem -> item.copy(color = color)
                is DiagramItem -> item.copy(color = color)
                is WriteBoxItem -> item.copy(
                    strokeColor = (color and 0x00FFFFFF) or (0x88 shl 24),
                    fillColor = (color and 0x00FFFFFF) or (0x14 shl 24),
                )
                // Fills keep their transparency when recoloured.
                is FillItem -> item.recolored((color and 0x00FFFFFF) or (item.color and 0xFF000000.toInt()))
                else -> item
            }
        })
    }

    /** Returns true if the current lasso selection includes any text, sticky note, or write box. */
    fun selectionHasStylableText(): Boolean {
        val p = pages.getOrNull(selectionPage) ?: return false
        return p.items.any { it.id in selection && (it is TextItem || it is StickyItem || it is WriteBoxItem) }
    }

    /** Returns the active (TextFont, customFontPath) of the first selected text/sticky/writebox. */
    fun selectionActiveFont(): Pair<TextFont, String> {
        val p = pages.getOrNull(selectionPage) ?: return textStyle.font to textStyle.customFontPath
        val first = p.items.firstOrNull { it.id in selection && (it is TextItem || it is StickyItem || it is WriteBoxItem) }
        return when (first) {
            is TextItem -> first.style.font to first.style.customFontPath
            is StickyItem -> {
                if (first.font.contains('/') || first.font.endsWith(".ttf", true) || first.font.endsWith(".otf", true)) {
                    TextFont.SANS to first.font
                } else {
                    (TextFont.entries.firstOrNull { it.name.equals(first.font, ignoreCase = true) } ?: TextFont.SANS) to ""
                }
            }
            is WriteBoxItem -> first.font to ""
            else -> textStyle.font to textStyle.customFontPath
        }
    }

    /**
     * Changes the font of all selected TextItems, StickyItems, and WriteBoxItems in one undoable edit.
     * If the selection contains only handwritten InkItems, converts the handwriting into typed text
     * using the chosen font directly.
     */
    fun setSelectionFont(
        font: TextFont,
        customFontPath: String = "",
        onConverted: (Long) -> Unit = {},
    ) {
        val p = pages.getOrNull(selectionPage) ?: return
        val selected = p.items.filter { it.id in selection }
        if (selected.isEmpty()) return
        val hasText = selected.any { it is TextItem || it is StickyItem || it is WriteBoxItem }
        if (!hasText) {
            if (selected.any { it is InkItem }) {
                convertSelectionToText(onConverted = onConverted, outputFont = font, customFontPath = customFontPath)
            } else {
                say("Select text, sticky note, or handwriting first")
            }
            return
        }
        val stickyFontKey = if (customFontPath.isNotBlank()) customFontPath else font.name
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { item ->
            if (item.id !in selection) item
            else when (item) {
                is TextItem -> item.copy(style = item.style.copy(font = font, customFontPath = customFontPath))
                is StickyItem -> item.copy(font = stickyFontKey)
                is WriteBoxItem -> item.copy(font = font)
                else -> item
            }
        })
        textStyle = textStyle.copy(font = font, customFontPath = customFontPath)
    }

    fun toggleSelectionBold() {
        val p = pages.getOrNull(selectionPage) ?: return
        val texts = p.items.filter { it.id in selection && it is TextItem }.map { it as TextItem }
        if (texts.isEmpty()) return
        val targetBold = !texts.all { it.style.bold }
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { item ->
            if (item.id in selection && item is TextItem) item.copy(style = item.style.copy(bold = targetBold)) else item
        })
    }

    fun toggleSelectionItalic() {
        val p = pages.getOrNull(selectionPage) ?: return
        val texts = p.items.filter { it.id in selection && it is TextItem }.map { it as TextItem }
        if (texts.isEmpty()) return
        val targetItalic = !texts.all { it.style.italic }
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { item ->
            if (item.id in selection && item is TextItem) item.copy(style = item.style.copy(italic = targetItalic)) else item
        })
    }

    fun scaleSelectionFontSize(delta: Float) {
        val p = pages.getOrNull(selectionPage) ?: return
        val hasAny = p.items.any { it.id in selection && (it is TextItem || it is StickyItem || it is WriteBoxItem) }
        if (!hasAny) return
        beginEdit(selectionPage)
        applyItems(selectionPage, p.items.map { item ->
            if (item.id !in selection) item
            else when (item) {
                is TextItem -> item.copy(size = (item.size + delta).coerceIn(14f, 180f))
                is StickyItem -> item.copy(fontSize = (item.fontSize + delta).coerceIn(14f, 64f))
                is WriteBoxItem -> item.copy(fontSize = (item.fontSize + delta).coerceIn(14f, 64f))
                else -> item
            }
        })
    }

    /** Applies a vibrant spectral rainbow gradient across all selected strokes and items. */
    fun rainbowSelection() {
        val p = pages.getOrNull(selectionPage) ?: return
        val rainbowColors = intArrayOf(
            0xFFFF1744.toInt(), // Vivid Crimson
            0xFFFF9100.toInt(), // Sunset Orange
            0xFFFFEA00.toInt(), // Electric Yellow
            0xFF00E676.toInt(), // Spring Green
            0xFF00E5FF.toInt(), // Bright Cyan
            0xFF2979FF.toInt(), // Cobalt Blue
            0xFFD500F9.toInt(), // Neon Violet
        )
        beginEdit(selectionPage)
        var idx = 0
        applyItems(selectionPage, p.items.map { item ->
            if (item.id !in selection) item
            else {
                val c = rainbowColors[idx % rainbowColors.size]
                idx++
                when (item) {
                    is InkItem -> item.withStroke(Stroke(Brushes.recolor(item.stroke.brush, c), item.stroke.inputs))
                    is TextItem -> item.copy(color = c)
                    is TapeItem -> item.copy(color = c)
                    is StickyItem -> item.copy(color = c)
                    is WebLinkItem -> item.copy(color = c)
                    is TableItem -> item.copy(color = c)
                    is DiagramItem -> item.copy(color = c)
                    is WriteBoxItem -> item.copy(
                        strokeColor = (c and 0x00FFFFFF) or (0x88 shl 24),
                        fillColor = (c and 0x00FFFFFF) or (0x14 shl 24),
                    )
                    is FillItem -> item.recolored((c and 0x00FFFFFF) or (item.color and 0xFF000000.toInt()))
                    else -> item
                }
            }
        })
    }

    /** Live ranked candidates from the latest Write Box or Selection handwriting recognition. */
    var handwritingCandidates by mutableStateOf<List<String>>(emptyList())
        private set
    var handwritingBusy by mutableStateOf(false)
        private set
    data class InkReveal(val itemId: Long, val characters: Int, val convertedInk: List<InkItem> = emptyList())
    var lastConvertedTextReveal by mutableStateOf<InkReveal?>(null)
    internal var animateHandwritingConversion = false

    internal fun extractTimedStrokes(
        items: List<InkItem>,
        originX: Float = 0f,
        originY: Float = 0f,
    ): List<List<TimedStrokePoint>> {
        val scratch = androidx.ink.strokes.StrokeInput()
        var runningTimeMs = 0L
        return items.mapNotNull { ink ->
            val count = ink.stroke.inputs.size
            if (count <= 0) return@mapNotNull null
            val pts = ArrayList<TimedStrokePoint>(count)
            var strokeStartOffset = 0L
            for (i in 0 until count) {
                ink.stroke.inputs.populate(i, scratch)
                val rawT = scratch.elapsedTimeMillis.coerceAtLeast(0L)
                if (i == 0) strokeStartOffset = rawT
                val rel = (rawT - strokeStartOffset).coerceAtLeast(i * 12L)
                pts.add(
                    TimedStrokePoint(
                        x = scratch.x + ink.dx - originX,
                        y = scratch.y + ink.dy - originY,
                        tMs = runningTimeMs + rel,
                    ),
                )
            }
            runningTimeMs = (pts.lastOrNull()?.tMs ?: runningTimeMs) + 60L
            pts
        }
    }

    /**
     * Recognises selected handwritten ink into a typed [TextItem] at its exact bounding box
     * using on-device ML Kit Digital Ink Recognition (with offline polyline fallback) in one undoable edit.
     */
    fun convertSelectionToText(
        onConverted: (Long) -> Unit = {},
        outputFont: TextFont? = null,
        customFontPath: String? = null,
    ) {
        val pageIdx = selectionPage
        val p = pages.getOrNull(pageIdx) ?: return
        val selectedInk = p.items.filter { it.id in selection && it is InkItem }.map { it as InkItem }
        if (selectedInk.isEmpty()) {
            say("Select handwritten ink first")
            return
        }
        viewModelScope.launch {
            recognizeInk(
                pageId = p.id,
                selectedInk = selectedInk,
                outputFont = outputFont,
                automatic = false,
                overrideCustomFontPath = customFontPath,
                onConverted = onConverted,
            )
        }
    }

    private var writingPause: Job? = null
    private val pendingInk = linkedMapOf<String, MutableList<InkItem>>()

    fun setAutoHandwriting(enabled: Boolean) {
        notebookSettings.update { it.copy(toolDefaults = it.toolDefaults.copy(autoHandwriting = enabled)) }
        if (!enabled) {
            writingPause?.cancel()
            pendingInk.clear()
        }
    }

    var straightenInk by mutableStateOf(store.pref("straightenInk_$noteId") == "true")
        private set

    fun toggleInkStraightening() {
        straightenInk = !straightenInk
        if (straightenInk && settingsFlow.value.toolDefaults.autoHandwriting) setAutoHandwriting(false)
        store.setPref("straightenInk_$noteId", straightenInk.toString())
        if (straightenInk && !readOnly) {
            val idx = pageIndex
            val page = pages.getOrNull(idx) ?: return
            val targetInk = if (selectionPage == idx && selection.isNotEmpty()) {
                page.items.filterIsInstance<InkItem>().filter { it.id in selection && !it.isHighlighter }
            } else {
                page.items.filterIsInstance<InkItem>().filter { !it.isHighlighter }
            }
            val updates = HashMap<Long, PageItem>()
            for (line in handwritingLines(targetInk)) {
                levelInkLine(page, line)?.let { updates.putAll(it) }
            }
            if (updates.isNotEmpty()) {
                beginEdit(idx)
                applyItems(idx, page.items.map { updates[it.id] ?: it })
                say("Handwriting aligned")
            }
        }
    }

    fun queueHandwriting(page: Int, ink: List<InkItem>) {
        val viaAutoTool = tool == Tool.AUTO_TEXT
        val optsNow = settingsFlow.value.toolDefaults
        if (ink.isEmpty() || readOnly || (!optsNow.autoHandwriting && !viaAutoTool)) return
        val sheet = pages.getOrNull(page) ?: return
        pendingInk.getOrPut(sheet.id) { mutableListOf() }.addAll(ink)
        writingPause?.cancel()
        writingPause = viewModelScope.launch {
            // Give natural writing cadence (~1.05s) so crossing 't's, dotting 'i's, and short word pauses never split mid-word.
            delay(1050)
            while (penActive || handwritingBusy) {
                delay(60)
                // If user just finished another stroke, wait an extra quiet settle window before converting.
                if (!penActive && !handwritingBusy) delay(360)
            }
            val options = settingsFlow.value.toolDefaults
            if ((!options.autoHandwriting && tool != Tool.AUTO_TEXT) || readOnly) {
                pendingInk.clear()
                return@launch
            }
            val font = TextFont.entries.find { it.name == options.autoScript } ?: TextFont.CURSIVE
            for ((id, strokes) in pendingInk.entries.map { it.key to it.value.toList() }) {
                val current = pages.firstOrNull { it.id == id }
                val surviving = strokes.filter { current?.items?.contains(it) == true }
                if (options.autoHandwriting || tool == Tool.AUTO_TEXT) {
                    for (line in handwritingLines(surviving)) {
                        while (penActive) delay(180)
                        recognizeInk(id, line, font, automatic = true) {}
                        pendingInk[id]?.removeAll(line.toSet())
                    }
                }
                pendingInk.remove(id)
            }
        }
    }

    data class HandwritingReview(val pageId: String, val item: TextItem, val ink: List<InkItem>, val alternatives: List<String>)

    var handwritingReview by mutableStateOf<HandwritingReview?>(null)
        private set

    fun applyHandwritingReview(alternative: String?): Boolean {
        val review = handwritingReview ?: return false
        val index = pages.indexOfFirst { it.id == review.pageId }
        val page = pages.getOrNull(index) ?: return false
        if (readOnly || review.item !in page.items) return false
        val replacement = alternative?.let { text ->
            val item = review.item.copy(text = text)
            if (item.bounds.right > page.width || page.items.any {
                    it.id != item.id && it is TextItem && RectF.intersects(it.bounds, item.bounds)
                }) return false
            listOf(item)
        } ?: review.ink
        beginEdit(index)
        applyItems(index, page.items.flatMap { if (it.id == review.item.id) replacement else listOf(it) })
        handwritingReview = null
        return true
    }

    private suspend fun recognizeInk(
        pageId: String,
        selectedInk: List<InkItem>,
        outputFont: TextFont?,
        automatic: Boolean,
        overrideCustomFontPath: String? = null,
        onConverted: (Long) -> Unit,
    ) {
        if (handwritingBusy || readOnly || selectedInk.isEmpty()) return
        val union = RectF(selectedInk.first().bounds)
        selectedInk.forEach { union.union(it.bounds) }
        // Ignore microscopic accidental stylus taps/dots during automatic conversion so stray touches don't create random text boxes.
        if (automatic && selectedInk.size == 1 && union.width() < 7f && union.height() < 7f) return
        val timedStrokes = extractTimedStrokes(selectedInk)
        if (timedStrokes.isEmpty()) {
            if (!automatic) say("Could not read handwritten ink")
            return
        }
        val estimatedSize = HandwritingRecognizer.estimateFontSize(timedStrokes, fallback = textSize)
        val preIds = selectedInk.map { it.id }.toSet()
        val prePage = pages.firstOrNull { it.id == pageId }
        val preContextText = if (prePage != null) {
            findSameLineTextTarget(prePage, union, preIds)?.text?.takeLast(24).orEmpty()
        } else ""
        handwritingBusy = true
        val showGlow = animateHandwritingConversion
        val started = android.os.SystemClock.uptimeMillis()
        try {
            val result = runCatching {
                HandwritingRecognizer.recognize(
                    strokes = timedStrokes,
                    writingWidth = union.width().coerceAtLeast(64f),
                    writingHeight = union.height().coerceAtLeast(48f),
                    preContext = preContextText,
                    languageTag = settingsFlow.value.toolDefaults.handwritingLanguage,
                    allowFallback = true,
                )
            }.getOrElse {
                if (!automatic) say("Handwriting recognition failed safely")
                return
            }
            if (showGlow && result.text.isNotBlank()) {
                val remaining = 220L - (android.os.SystemClock.uptimeMillis() - started)
                if (remaining > 0L) delay(remaining)
            }
            val options = settingsFlow.value.toolDefaults
            val idx = pages.indexOfFirst { it.id == pageId }
            val page = pages.getOrNull(idx) ?: return
            if (readOnly || !page.items.containsAll(selectedInk)) return
            val rawText = if (automatic) {
                result.text.trim().lines().joinToString("\n") { it.trim().replace(Regex("\\s+"), " ") }.trim()
            } else {
                result.text.trim()
            }
            val text = if (options.autoSpellCheck) AutoSpellChecker.autoCorrect(rawText, options.handwritingLanguage) else rawText
            val hasRecognizableContent = text.any { it.isLetterOrDigit() || it in HandwritingRecognizer.RECOGNIZABLE_SYMBOLS }
            val targetSticky = page.items.filterIsInstance<StickyItem>().lastOrNull { s ->
                !s.collapsed && (s.bounds.contains(union.centerX(), union.centerY()) || RectF.intersects(s.bounds, union))
            }
            if (targetSticky != null) {
                // Writing on an expanded sticky note with Auto Handwriting converts straight into the sticky note!
                if (automatic && ((!options.autoHandwriting && tool != Tool.AUTO_TEXT) || penActive)) return
                if (text.isBlank() || (automatic && !hasRecognizableContent)) return
                val ids = selectedInk.map { it.id }.toSet()
                val existingText = targetSticky.allText().ifBlank { targetSticky.text }.trimEnd()
                val sep = when {
                    existingText.isEmpty() -> ""
                    union.top > targetSticky.y + 88f && existingText.isNotEmpty() && !existingText.endsWith("\n") -> "\n"
                    else -> " "
                }
                val mergedText = existingText + sep + text
                val optFont = StickyPagination.optimalFontSize(mergedText, targetSticky.w, targetSticky.h, targetSticky.font)
                val updatedSticky = targetSticky.copy(
                    text = mergedText,
                    fontSize = optFont,
                    pages = listOf(mergedText),
                    currentPage = 0,
                )
                beginEdit(idx)
                applyItems(
                    idx,
                    page.items.filterNot { it.id in ids }.map { if (it.id == targetSticky.id) updatedSticky else it },
                )
                onConverted(updatedSticky.id)
                return
            }
            if (automatic && ((!options.autoHandwriting && tool != Tool.AUTO_TEXT) || penActive || !hasRecognizableContent)) return
            if (text.isBlank()) {
                say("Could not recognise handwritten ink")
                return
            }
            // Dynamic Bold (Auto-Bold): detects intentional emphasis via firm S Pen/stylus pressure,
            // thicker brush, larger heading height relative to page text, or short ALL-CAPS headings.
            val cleanedForBold = text.trim()
            val isShortHeading = !cleanedForBold.contains('\n') && cleanedForBold.length in 2..44
            val avgBrushSize = if (selectedInk.isNotEmpty()) {
                selectedInk.map { it.stroke.brush.size }.average().toFloat()
            } else penStyle.size
            val strokeHeights = selectedInk.map { it.bounds.height() }.sorted()
            val medianStrokeH = if (strokeHeights.isNotEmpty()) strokeHeights[strokeHeights.size / 2] else 0f
            // Average reported stylus pressure across real pressure samples (>0.02 and <=1.0)
            var pressureSum = 0.0
            var pressureCount = 0
            for (inkItem in selectedInk) {
                val inp = inkItem.stroke.inputs
                val step = (inp.size / 12).coerceAtLeast(1)
                var pi = 0
                while (pi < inp.size) {
                    val pr = inp.get(pi).pressure
                    if (pr in 0.02f..1.05f) {
                        pressureSum += pr.coerceAtMost(1f)
                        pressureCount++
                    }
                    pi += step
                }
            }
            val ids = selectedInk.map { it.id }.toSet()
            val cleanedText = text.lines()
                .map { it.trim().replace(Regex("\\s+"), " ") }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
                .ifBlank { text.trim() }

            // 1. Check inline same-line & paragraph-above targets BEFORE evaluating dynamic bold so we compare
            //    stroke size directly against the inline line's own font size!
            val sameLineTarget = if (!cleanedText.contains('\n')) {
                findSameLineTextTarget(page, union, ids)
            } else null
            val aboveTargetPreview = if (sameLineTarget == null) {
                findParagraphAboveTarget(page, union, ids)
            } else null

            val avgPressure = if (pressureCount >= 3) (pressureSum / pressureCount).toFloat() else 0f
            val pageTextSizes = page.items.filterIsInstance<TextItem>().map { it.size }.sorted()
            val medianPageSize = if (pageTextSizes.isNotEmpty()) pageTextSizes[pageTextSizes.size / 2] else textSize
            val baselineSize = sameLineTarget?.size ?: aboveTargetPreview?.size ?: medianPageSize
            val lettersOnly = cleanedForBold.filter { it.isLetter() }
            val isAllCapsHeading = isShortHeading && lettersOnly.length >= 2 && lettersOnly.all { it.isUpperCase() }
            val firmPressure = avgPressure >= 0.78f
            val thickBrush = avgBrushSize >= (penStyle.size * 1.18f).coerceAtLeast(5.4f)
            val largeHeading = estimatedSize >= (baselineSize * 1.16f) ||
                (isShortHeading && (union.height() >= (baselineSize * 1.62f).coerceAtLeast(48f) || medianStrokeH >= (baselineSize * 1.24f).coerceAtLeast(36f)))
            val shouldDynamicBold = options.dynamicBoldHandwriting && (largeHeading || thickBrush || firmPressure || isAllCapsHeading)
            val customFont = overrideCustomFontPath ?: options.customHandwritingFontPath
            val baseStyle = if (automatic) {
                TextStyleSpec(
                    font = outputFont ?: TextFont.CURSIVE,
                    bold = shouldDynamicBold,
                    customFontPath = customFont,
                )
            } else {
                (outputFont?.let { textStyle.copy(font = it) } ?: textStyle).copy(
                    bold = textStyle.bold || shouldDynamicBold,
                    customFontPath = overrideCustomFontPath ?: textStyle.customFontPath.ifBlank { options.customHandwritingFontPath },
                )
            }

            // 2. Inline line continuation: merge onto the same baseline (measuring actual last line right edge)
            //    and preserve inline Dynamic Bold & seamless mid-word stitching!
            val inlineRightEdge = sameLineTarget?.let { lastLineRightEdge(it) } ?: 0f
            val inlineHorizGap = if (sameLineTarget != null) union.left - inlineRightEdge else Float.MAX_VALUE
            if (sameLineTarget != null && (automatic || inlineHorizGap <= sameLineTarget.size * 4.5f)) {
                val (baseLeftText, targetStyle, addedText) = when {
                    sameLineTarget.text.isBlank() -> Triple(
                        "",
                        sameLineTarget.style.copy(bold = sameLineTarget.style.bold || shouldDynamicBold),
                        cleanedText,
                    )
                    shouldDynamicBold && !sameLineTarget.style.bold -> Triple(
                        sameLineTarget.text,
                        sameLineTarget.style,
                        formatInlineBoldTokens(cleanedText),
                    )
                    !shouldDynamicBold && sameLineTarget.style.bold -> Triple(
                        formatInlineBoldTokens(sameLineTarget.text),
                        sameLineTarget.style.copy(bold = false),
                        cleanedText,
                    )
                    else -> Triple(sameLineTarget.text, sameLineTarget.style, cleanedText)
                }
                val stitchTight = automatic && inlineHorizGap in (-sameLineTarget.size * 0.4f)..(sameLineTarget.size * 0.24f)
                val mergedRaw = smartJoinInlineText(baseLeftText, addedText, stitchWithoutSpace = stitchTight)
                val maxW = (page.width - sameLineTarget.x - 32f).coerceAtLeast(180f)
                val wrapped = wrapPastedText(mergedRaw, sameLineTarget.size, targetStyle, maxW)
                val updated = sameLineTarget.copy(text = wrapped, style = targetStyle)
                if (!automatic) handwritingCandidates = result.candidates
                beginEdit(idx)
                applyItems(
                    idx,
                    page.items.filterNot { it.id in ids }.map { if (it.id == sameLineTarget.id) updated else it },
                )
                if (automatic) {
                    val alternatives = result.candidates.map { it.trim().replace(Regex("\\s+"), " ") }
                        .filter { it.isNotBlank() && it != cleanedText }.distinct().take(4)
                        .map { alt ->
                            val formattedAlt = if (shouldDynamicBold && !targetStyle.bold) formatInlineBoldTokens(alt) else alt
                            wrapPastedText(smartJoinInlineText(baseLeftText, formattedAlt, stitchWithoutSpace = stitchTight), sameLineTarget.size, targetStyle, maxW)
                        }
                    handwritingReview = HandwritingReview(page.id, updated, selectedInk, alternatives)
                }
                onConverted(updated.id)
                return
            }

            // 3. Paragraph / line alignment: snap to left margin & font size of the line directly above
            // (if writing consecutive lines), or harmonize smoothly with the page's median handwriting rhythm.
            val aboveTarget = aboveTargetPreview ?: findParagraphAboveTarget(page, union, ids)
            val baseX = when {
                aboveTarget != null -> aboveTarget.x
                options.alignHandwriting && page.paper == PaperStyle.CORNELL -> (page.width * 0.28f).coerceAtLeast(union.left)
                else -> union.left
            }.coerceIn(28f, (page.width - 140f).coerceAtLeast(28f))

            val uniformSize = when {
                aboveTarget != null && !shouldDynamicBold -> aboveTarget.size
                !shouldDynamicBold && pageTextSizes.isNotEmpty() &&
                    kotlin.math.abs(estimatedSize - medianPageSize) <= medianPageSize * 0.32f -> medianPageSize
                else -> estimatedSize.coerceIn(22f, 52f)
            }
            val maxW = (page.width - baseX - 32f).coerceAtLeast(160f)
            val wrappedFinal = wrapPastedText(cleanedText, uniformSize, baseStyle, maxW)

            val layout = singleLineLayout(
                page = page,
                text = wrappedFinal.substringBefore('\n'),
                font = baseStyle.font,
                x = baseX,
                union = union,
                estimatedSize = uniformSize,
                alignToLines = options.alignHandwriting || !automatic,
            ) ?: (uniformSize to union.top.coerceAtLeast(24f))

            val alignedY = when {
                aboveTarget != null && !options.alignHandwriting -> {
                    val lineGap = (aboveTarget.size * 0.34f).coerceIn(8f, 22f)
                    val snappedBelow = aboveTarget.raw.bottom + lineGap
                    if (kotlin.math.abs(layout.second - snappedBelow) <= aboveTarget.size * 1.6f) snappedBelow else layout.second
                }
                else -> layout.second
            }.coerceIn(24f, (page.height - layout.first * 1.4f).coerceAtLeast(24f))

            val item = TextItem(
                id = ItemIds.next(),
                text = wrappedFinal,
                x = baseX,
                y = alignedY,
                size = layout.first,
                color = selectedInk.first().stroke.brush.colorIntArgb,
                style = baseStyle,
            )
            if (!automatic) handwritingCandidates = result.candidates
            beginEdit(idx)
            applyItems(idx, page.items.filterNot { it.id in ids } + item)
            if (automatic) {
                val alternatives = result.candidates.map { it.trim().replace(Regex("\\s+"), " ") }
                    .filter { it.isNotBlank() && it != item.text }.distinct().take(4)
                handwritingReview = HandwritingReview(page.id, item, selectedInk, alternatives)
            }
            if (showGlow) lastConvertedTextReveal = InkReveal(item.id, item.text.length, selectedInk)
            onConverted(item.id)
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            if (!automatic) say("Handwriting conversion failed safely")
        } finally {
            handwritingBusy = false
        }
    }


    fun openInlineTextBox(
        page: Int,
        x: Float,
        y: Float,
        existing: TextItem? = null,
        boxWidth: Float = 560f,
        boxHeight: Float = 160f,
        isFullPage: Boolean = false,
        initialText: String = "",
    ) {
        val p = pages.getOrNull(page) ?: return
        selection = emptySet()
        val w = if (isFullPage) boxWidth.coerceAtMost(p.width - 48f)
            else if (existing != null) maxOf(existing.raw.width() + 80f, 340f).coerceAtMost(p.width - 48f)
            else boxWidth
        val h = if (isFullPage) boxHeight.coerceAtMost(p.height - 64f)
            else if (existing != null) maxOf(existing.raw.height() + 64f, 130f).coerceAtMost(p.height - 48f)
            else boxHeight
        val rx = (if (isFullPage) x else (existing?.x ?: x)).coerceIn(24f, (p.width - w - 24f).coerceAtLeast(24f))
        val ry = (if (isFullPage) y else (existing?.y ?: y)).coerceIn(24f, (p.height - h - 24f).coerceAtLeast(24f))
        textEdit = TextEdit(page, rx, ry, existing, boxWidth = w, boxHeight = h, isFullPage = isFullPage, initialText = initialText)
    }

    fun openInlineBulletBox(page: Int, x: Float, y: Float) {
        openInlineTextBox(page = page, x = x, y = y, initialText = "• ")
    }

    fun commitText(
        text: String,
        size: Float = textSize,
        color: Int = textColor ?: penStyle.color,
        style: TextStyleSpec = textStyle,
        x: Float? = null,
        y: Float? = null,
    ) {
        val edit = textEdit ?: return
        textEdit = null
        if (edit.isFullPage) keyboardMode = false
        val p = pages.getOrNull(edit.page) ?: return
        val td = settingsFlow.value.toolDefaults
        val effectiveColor = if (td.textOpacity >= 0.99f) color else Brushes.withAlpha(color, td.textOpacity)
        // New text remembers the last formatting used.
        textSize = size; textStyle = style
        textColor = color
        val finalX = x ?: edit.x
        val finalY = y ?: edit.y
        val existing = edit.existing
        val items = when {
            existing != null && text.isBlank() -> p.items.filterNot { it.id == existing.id }
            existing != null -> p.items.map {
                if (it.id == existing.id) existing.copy(text = text, x = finalX, y = finalY, size = size, color = effectiveColor, style = style)
                else it
            }
            text.isBlank() -> return
            else -> p.items + TextItem(ItemIds.next(), text, finalX, finalY, size, effectiveColor, style)
        }
        beginEdit(edit.page)
        applyItems(edit.page, items)
    }

    /**
     * Converts typed text into native Jetpack Ink [InkItem] strokes using the user's
     * recorded Personal Handwriting letter library (or clean fallback vector strokes),
     * aligned to paper rules and wrapped to the text box width.
     */
    fun commitTextAsHandwriting(
        text: String,
        size: Float = textSize,
        color: Int = textColor ?: penStyle.color,
        x: Float? = null,
        y: Float? = null,
        maxWidth: Float? = null,
    ) {
        val edit = textEdit ?: return
        textEdit = null
        if (edit.isFullPage) keyboardMode = false
        val p = pages.getOrNull(edit.page) ?: return
        val existing = edit.existing
        if (text.isBlank()) {
            if (existing != null) {
                beginEdit(edit.page)
                applyItems(edit.page, p.items.filterNot { it.id == existing.id })
            }
            return
        }
        textSize = size
        textColor = color
        val finalX = x ?: edit.x
        val finalY = y ?: edit.y
        val availW = (maxWidth ?: edit.boxWidth).coerceAtMost((p.width - finalX - 24f).coerceAtLeast(160f))
        val profile = HandwritingFontStore.get(getApplication()).profile.value
        val inkItems = HandwritingSynthesizer.synthesizeInkItems(
            text = text,
            startX = finalX,
            startY = finalY,
            maxWidth = availW,
            fontSize = size,
            color = color,
            paper = p.paper,
            lineScale = p.lineScale,
            baseBrush = brushFor(Tool.PEN),
            profile = profile,
        )
        if (inkItems.isEmpty()) return
        val baseItems = if (existing != null) p.items.filterNot { it.id == existing.id } else p.items
        beginEdit(edit.page)
        applyItems(edit.page, baseItems + inkItems)
        if (profile.trainedCharCount() == 0) {
            say("Placed as ink. Train your letters in My Handwriting Style.")
        } else {
            say("Placed in your handwriting")
        }
    }

    fun dismissTextEdit() {
        val edit = textEdit
        textEdit = null
        if (edit?.isFullPage == true) keyboardMode = false
    }

    fun openSticky(page: Int, x: Float, y: Float, existing: StickyItem?) {
        val p = pages.getOrNull(page) ?: return
        if (existing == null) {
            val w = 420f
            val h = 340f
            val sx = (x - w * 0.5f).coerceIn(16f, (p.width - w - 16f).coerceAtLeast(16f))
            val sy = (y - h * 0.5f).coerceIn(16f, (p.height - h - 16f).coerceAtLeast(16f))
            val optSize = StickyPagination.optimalFontSize("", w, h, "SANS")
            val placed = StickyItem(
                id = ItemIds.next(),
                x = sx,
                y = sy,
                w = w,
                h = h,
                color = stickyColor,
                text = "",
                fontSize = optSize,
                collapsed = false,
            )
            beginEdit(page)
            applyItems(page, p.items + placed)
            if (stickyInputMode == 0) {
                stickyEdit = StickyEdit(page, placed, isNew = false)
            } else {
                if (tool == Tool.STICKY) {
                    tool = if (settingsFlow.value.toolDefaults.autoHandwriting) Tool.AUTO_TEXT else Tool.PEN
                }
            }
        } else {
            val target = if (existing.collapsed) {
                val cx = existing.x.coerceIn(16f, (p.width - existing.w - 16f).coerceAtLeast(16f))
                val cy = existing.y.coerceIn(16f, (p.height - existing.h - 16f).coerceAtLeast(16f))
                val expanded = existing.copy(collapsed = false, x = cx, y = cy, attachedIds = emptySet())
                beginEdit(page)
                applyItems(page, p.items.map { if (it.id == existing.id) expanded else it })
                expanded
            } else existing
            stickyEdit = StickyEdit(page, target, isNew = false)
        }
    }

    private fun computeStickyAttachedIds(items: List<PageItem>, sticky: StickyItem): Set<Long> {
        val stickyIdx = items.indexOfFirst { it.id == sticky.id }
        val paper = sticky.paperBounds
        val out = HashSet<Long>()
        items.forEachIndexed { idx, item ->
            if (idx <= stickyIdx || item.id == sticky.id) return@forEachIndexed
            if (item !is InkItem && item !is TextItem && item !is FillItem) return@forEachIndexed
            val b = item.bounds
            if (!RectF.intersects(b, paper)) return@forEachIndexed
            if (paper.contains(b.centerX(), b.centerY())) {
                out += item.id
            } else {
                val inter = RectF(b)
                if (inter.intersect(paper)) {
                    val area = (b.width() * b.height()).coerceAtLeast(1f)
                    if ((inter.width() * inter.height()) / area >= 0.55f) out += item.id
                }
            }
        }
        return out
    }

    /** Persists live sticky changes without closing the active editor (used for live color, style, or Write mode). */
    fun saveStickyLive(
        text: String,
        color: Int,
        fontSize: Float = 22f,
        font: String = "SANS",
        collapsed: Boolean = false,
        pinned: Boolean = false,
        title: String = "",
        style: String = "classic",
        pagesList: List<String>? = null,
        currentPageIndex: Int? = null,
    ) {
        val edit = stickyEdit ?: return
        val p = pages.getOrNull(edit.page) ?: return
        val resolvedPages = pagesList?.takeIf { it.isNotEmpty() } ?: listOf(text)
        val idx = (currentPageIndex ?: 0).coerceIn(0, resolvedPages.lastIndex)
        val activeText = resolvedPages.getOrElse(idx) { text }
        val optSize = StickyPagination.optimalFontSize(activeText, edit.item.w, edit.item.h, font)
        val attached = if (collapsed) {
            if (edit.item.collapsed) edit.item.attachedIds else computeStickyAttachedIds(p.items, edit.item)
        } else emptySet()
        val item = edit.item.copy(
            text = activeText,
            pages = resolvedPages,
            currentPage = idx,
            color = color,
            fontSize = optSize,
            font = font,
            collapsed = collapsed,
            pinned = pinned,
            title = title.trim(),
            style = style,
            attachedIds = attached,
        )
        stickyEdit = edit.copy(item = item, isNew = false)
        val exists = p.items.any { it.id == item.id }
        applyItems(edit.page, if (exists) p.items.map { if (it.id == item.id) item else it } else p.items + item)
    }

    fun toggleStickyCollapse(page: Int, sticky: StickyItem) {
        val p = pages.getOrNull(page) ?: return
        val nextCollapsed = !sticky.collapsed
        // Keep expanded card comfortably within page bounds when unfolding from a margin pin
        val clampedX = if (!nextCollapsed) sticky.x.coerceIn(16f, (p.width - sticky.w - 16f).coerceAtLeast(16f)) else sticky.x
        val clampedY = if (!nextCollapsed) sticky.y.coerceIn(16f, (p.height - sticky.h - 16f).coerceAtLeast(16f)) else sticky.y
        val nextAttached = if (nextCollapsed) computeStickyAttachedIds(p.items, sticky) else emptySet()
        val updated = sticky.copy(collapsed = nextCollapsed, x = clampedX, y = clampedY, attachedIds = nextAttached)
        beginEdit(page)
        applyItems(page, p.items.map { if (it.id == sticky.id) updated else it })
    }

    /** Notein-style behavior: tapping blank canvas outside an unlocked expanded sticky folds it back into its margin pin. */
    fun collapseExpandedStickiesOutside(page: Int, x: Float, y: Float) {
        if (readOnly) return
        val p = pages.getOrNull(page) ?: return
        var changed = false
        val updated = p.items.map { item ->
            if (item is StickyItem && !item.collapsed && !item.pinned && !item.bounds.contains(x, y)) {
                changed = true
                item.copy(collapsed = true, attachedIds = computeStickyAttachedIds(p.items, item))
            } else item
        }
        if (changed) {
            beginEdit(page)
            applyItems(page, updated)
        }
    }

    fun collapseAllStickies() {
        if (readOnly) return
        var foldedCount = 0
        pages.forEachIndexed { idx, pg ->
            var changed = false
            val nextItems = pg.items.map { item ->
                if (item is StickyItem && !item.collapsed) {
                    changed = true
                    foldedCount++
                    item.copy(collapsed = true, attachedIds = computeStickyAttachedIds(pg.items, item))
                } else item
            }
            if (changed) {
                beginEdit(idx)
                applyItems(idx, nextItems)
            }
        }
        if (foldedCount > 0) say("Folded $foldedCount note${if (foldedCount == 1) "" else "s"} to pins")
    }

    fun expandAllStickies() {
        if (readOnly) return
        var expandedCount = 0
        pages.forEachIndexed { idx, pg ->
            var changed = false
            val nextItems = pg.items.map { item ->
                if (item is StickyItem && item.collapsed) {
                    changed = true
                    expandedCount++
                    val cx = item.x.coerceIn(16f, (pg.width - item.w - 16f).coerceAtLeast(16f))
                    val cy = item.y.coerceIn(16f, (pg.height - item.h - 16f).coerceAtLeast(16f))
                    item.copy(collapsed = false, x = cx, y = cy, attachedIds = emptySet())
                } else item
            }
            if (changed) {
                beginEdit(idx)
                applyItems(idx, nextItems)
            }
        }
        if (expandedCount > 0) say("Expanded $expandedCount note${if (expandedCount == 1) "" else "s"} on page")
    }

    fun deleteStickyItem(page: Int, sticky: StickyItem) {
        val p = pages.getOrNull(page) ?: return
        if (stickyEdit?.item?.id == sticky.id) stickyEdit = null
        beginEdit(page)
        applyItems(page, p.items.filterNot { it.id == sticky.id })
    }

    fun toggleStickyPin(page: Int, sticky: StickyItem) {
        val p = pages.getOrNull(page) ?: return
        val updated = sticky.copy(pinned = !sticky.pinned)
        beginEdit(page)
        applyItems(page, p.items.map { if (it.id == sticky.id) updated else it })
        say(if (updated.pinned) "Note locked in place" else "Note unlocked")
    }

    data class StickyNavTarget(val page: Int, val item: StickyItem)

    fun orderedStickyTargets(): List<StickyNavTarget> {
        val out = ArrayList<StickyNavTarget>()
        pages.forEachIndexed { pageIdx, page ->
            val stickies = page.items.filterIsInstance<StickyItem>()
            if (stickies.isNotEmpty()) {
                stickies.sortedWith(compareBy<StickyItem>({ it.y }, { it.x }, { it.id }))
                    .forEach { out += StickyNavTarget(pageIdx, it) }
            }
        }
        return out
    }

    fun stickyNavStatus(stickyId: Long): Pair<Int, Int>? {
        val all = orderedStickyTargets()
        if (all.size <= 1) return null
        val idx = all.indexOfFirst { it.item.id == stickyId }
        return if (idx >= 0) (idx + 1) to all.size else null
    }

    fun jumpToAdjacentSticky(
        fromPage: Int,
        fromStickyId: Long,
        delta: Int,
        openPopup: Boolean = false,
    ): StickyNavTarget? {
        val all = orderedStickyTargets()
        if (all.size <= 1) return null
        val curIdx = all.indexOfFirst { it.item.id == fromStickyId }.let { found ->
            if (found >= 0) found else all.indexOfFirst { it.page == fromPage }.coerceAtLeast(0)
        }
        val cur = all[curIdx]
        val step = if (delta >= 0) 1 else -1
        val nextIdx = (curIdx + step).mod(all.size)
        val target = all[nextIdx]
        if (target.item.id == cur.item.id) return null

        val targetPageObj = pages.getOrNull(target.page) ?: return null
        val unfoldedTarget = if (target.item.collapsed) {
            val cx = target.item.x.coerceIn(16f, (targetPageObj.width - target.item.w - 16f).coerceAtLeast(16f))
            val cy = target.item.y.coerceIn(16f, (targetPageObj.height - target.item.h - 16f).coerceAtLeast(16f))
            target.item.copy(collapsed = false, x = cx, y = cy, attachedIds = emptySet())
        } else {
            target.item
        }

        val foldCurrent = !readOnly && !cur.item.collapsed && !cur.item.pinned
        if (!readOnly) {
            if (cur.page == target.page) {
                val p = pages.getOrNull(cur.page)
                if (p != null && (foldCurrent || unfoldedTarget != target.item)) {
                    beginEdit(cur.page)
                    val nextItems = p.items.map { item ->
                        when (item.id) {
                            cur.item.id -> if (foldCurrent) {
                                cur.item.copy(collapsed = true, attachedIds = computeStickyAttachedIds(p.items, cur.item))
                            } else item
                            target.item.id -> unfoldedTarget
                            else -> item
                        }
                    }
                    applyItems(cur.page, nextItems)
                }
            } else {
                if (foldCurrent) {
                    val curPg = pages.getOrNull(cur.page)
                    if (curPg != null) {
                        beginEdit(cur.page)
                        applyItems(
                            cur.page,
                            curPg.items.map { item ->
                                if (item.id == cur.item.id) {
                                    cur.item.copy(collapsed = true, attachedIds = computeStickyAttachedIds(curPg.items, cur.item))
                                } else item
                            },
                        )
                    }
                }
                if (unfoldedTarget != target.item) {
                    beginEdit(target.page)
                    applyItems(
                        target.page,
                        targetPageObj.items.map { item ->
                            if (item.id == target.item.id) unfoldedTarget else item
                        },
                    )
                }
            }
        }

        val resolvedTarget = StickyNavTarget(target.page, unfoldedTarget)
        if (onFocusRect != null) {
            onFocusRect?.invoke(target.page, unfoldedTarget.paperBounds, !openPopup)
        } else {
            goToPage(target.page)
        }
        if (openPopup) {
            stickyEdit = StickyEdit(target.page, unfoldedTarget, isNew = false)
        } else if (stickyEdit != null) {
            stickyEdit = null
        }
        return resolvedTarget
    }

    fun flipStickyPage(page: Int, sticky: StickyItem, delta: Int) {
        val p = pages.getOrNull(page) ?: return
        val resolved = sticky.resolvedPages()
        val curPage = sticky.activePageIndex()
        val atBoundary = resolved.size <= 1 ||
            (delta < 0 && curPage <= 0) ||
            (delta > 0 && curPage >= resolved.lastIndex)
        if (atBoundary) {
            jumpToAdjacentSticky(page, sticky.id, delta, openPopup = false)
            return
        }
        val nextIdx = (curPage + delta).coerceIn(0, resolved.size - 1)
        if (nextIdx == curPage) return
        val updated = sticky.copy(
            pages = resolved,
            currentPage = nextIdx,
            text = resolved.getOrElse(nextIdx) { "" },
        )
        applyItems(page, p.items.map { if (it.id == sticky.id) updated else it })
        if (stickyEdit?.item?.id == sticky.id) {
            stickyEdit = stickyEdit?.copy(item = updated)
        }
    }

    fun addStickyPage(page: Int, sticky: StickyItem, initialText: String = "") {
        val p = pages.getOrNull(page) ?: return
        val resolved = sticky.resolvedPages().toMutableList()
        resolved += initialText
        val nextIdx = resolved.lastIndex
        val updated = sticky.copy(
            pages = resolved,
            currentPage = nextIdx,
            text = initialText,
        )
        beginEdit(page)
        applyItems(page, p.items.map { if (it.id == sticky.id) updated else it })
        if (stickyEdit?.item?.id == sticky.id) {
            stickyEdit = stickyEdit?.copy(item = updated)
        }
        say("Sticky page ${nextIdx + 1}/${resolved.size}")
    }

    fun commitSticky(
        text: String,
        color: Int,
        fontSize: Float = 22f,
        font: String = "SANS",
        collapsed: Boolean = false,
        pinned: Boolean = false,
        title: String = "",
        style: String = "classic",
        pagesList: List<String>? = null,
        currentPageIndex: Int? = null,
        autoPaginate: Boolean = false,
    ) {
        val edit = stickyEdit ?: return
        stickyEdit = null
        val p = pages.getOrNull(edit.page) ?: return
        val basePages = pagesList?.takeIf { it.isNotEmpty() } ?: listOf(text)
        val resolvedPages = if (autoPaginate) {
            StickyPagination.autoPaginatePages(basePages, edit.item.w, edit.item.h, fontSize, font)
        } else {
            basePages
        }
        val clampedPage = (currentPageIndex ?: edit.item.activePageIndex()).coerceIn(0, resolvedPages.lastIndex)
        val activeText = resolvedPages.getOrElse(clampedPage) { text }
        val optSize = StickyPagination.optimalFontSize(activeText, edit.item.w, edit.item.h, font)
        val clampedX = if (!collapsed) edit.item.x.coerceIn(16f, (p.width - edit.item.w - 16f).coerceAtLeast(16f)) else edit.item.x
        val clampedY = if (!collapsed) edit.item.y.coerceIn(16f, (p.height - edit.item.h - 16f).coerceAtLeast(16f)) else edit.item.y
        val nextAttached = if (collapsed) {
            if (edit.item.collapsed) edit.item.attachedIds else computeStickyAttachedIds(p.items, edit.item)
        } else emptySet()
        val item = edit.item.copy(
            x = clampedX,
            y = clampedY,
            text = activeText,
            pages = resolvedPages,
            currentPage = clampedPage,
            color = color,
            fontSize = optSize,
            font = font,
            collapsed = collapsed,
            pinned = pinned,
            title = title.trim(),
            style = style,
            attachedIds = nextAttached,
        )
        beginEdit(edit.page)
        val exists = p.items.any { it.id == item.id }
        applyItems(edit.page, if (!exists || edit.isNew) p.items + item else p.items.map { if (it.id == item.id) item else it })
    }

    fun toggleStickyCheckLine(page: Int, sticky: StickyItem, lineIndex: Int) {
        val p = pages.getOrNull(page) ?: return
        val resolved = sticky.resolvedPages().toMutableList()
        val pageIdx = sticky.activePageIndex()
        val activeText = resolved.getOrElse(pageIdx) { sticky.text }
        val lines = activeText.split('\n').toMutableList()
        val raw = lines.getOrNull(lineIndex) ?: return
        val indent = raw.takeWhile { it == ' ' || it == '\t' }
        val tr = raw.drop(indent.length)
        lines[lineIndex] = when {
            tr.startsWith("- [ ] ") -> indent + "- [x] " + tr.removePrefix("- [ ] ")
            tr.startsWith("- [x] ", ignoreCase = true) -> indent + "- [ ] " + tr.drop(6)
            tr.startsWith("☐ ") -> indent + "☑ " + tr.removePrefix("☐ ")
            tr.startsWith("☑ ") -> indent + "☐ " + tr.removePrefix("☑ ")
            else -> return
        }
        val nextText = lines.joinToString("\n")
        resolved[pageIdx] = nextText
        val updated = sticky.copy(text = nextText, pages = resolved, currentPage = pageIdx)
        beginEdit(page)
        applyItems(page, p.items.map { if (it.id == sticky.id) updated else it })
    }

    fun duplicateSticky() {
        val edit = stickyEdit ?: return
        stickyEdit = null
        val p = pages.getOrNull(edit.page) ?: return
        val copy = edit.item.copy(id = ItemIds.next(), x = edit.item.x + 36f, y = edit.item.y + 36f, pinned = false)
        beginEdit(edit.page)
        applyItems(edit.page, p.items + copy)
    }

    fun deleteSticky() {
        val edit = stickyEdit ?: return
        stickyEdit = null
        if (edit.isNew) return
        val p = pages.getOrNull(edit.page) ?: return
        beginEdit(edit.page)
        applyItems(edit.page, p.items.filterNot { it.id == edit.item.id })
    }

    // ------------------------------------------------------------- web links

    fun openWebLink(page: Int, x: Float, y: Float, existing: WebLinkItem?) {
        val p = pages.getOrNull(page) ?: return
        val cw = 420f
        val ch = 148f
        val sx = (x - cw / 2f).coerceIn(48f, (p.width - cw - 48f).coerceAtLeast(48f))
        val sy = (y - ch / 2f).coerceIn(48f, (p.height - ch - 48f).coerceAtLeast(48f))
        webLinkEdit = if (existing != null) WebLinkEdit(page, existing, false)
        else WebLinkEdit(page, WebLinkItem(ItemIds.next(), "", "", "", sx, sy, cw, ch, webLinkColor), true)
    }

    fun addQuickWebLink(url: String, linkTitle: String = "", note: String = "") {
        val p = currentPage ?: return
        val normalized = normalizeUrl(url)
        if (normalized.isBlank()) return
        val cw = 420f
        val ch = if (note.isBlank()) 128f else 156f
        val count = p.items.count { it is WebLinkItem }
        val sx = ((p.width - cw) / 2f).coerceAtLeast(48f)
        val sy = (140f + count * 36f).coerceIn(60f, (p.height - ch - 60f).coerceAtLeast(60f))
        val item = WebLinkItem(
            id = ItemIds.next(),
            url = normalized,
            title = linkTitle.trim().ifBlank { runCatching { android.net.Uri.parse(normalized).host?.removePrefix("www.") ?: normalized }.getOrDefault(normalized) },
            note = note.trim(),
            x = sx,
            y = sy,
            w = cw,
            h = ch,
            color = webLinkColor,
        )
        beginEdit(pageIndex)
        applyItems(pageIndex, p.items + item)
    }

    fun commitWebLink(url: String, linkTitle: String, note: String, color: Int, embedded: Boolean = false) {
        val edit = webLinkEdit ?: return
        webLinkEdit = null
        val p = pages.getOrNull(edit.page) ?: return
        val normalized = normalizeUrl(url)
        if (normalized.isBlank() || !isAllowedWebPageUrl(normalized)) {
            say("Please enter a valid http:// or https:// web address.")
            return
        }
        webLinkColor = color
        val cleanTitle = linkTitle.trim().ifBlank {
            runCatching { android.net.Uri.parse(normalized).host?.removePrefix("www.") ?: normalized }.getOrDefault(normalized)
        }
        val cleanNote = note.trim()
        val cw = if (embedded) maxOf(edit.item.w, 600f).coerceAtMost((p.width - 64f).coerceAtLeast(320f)) else 420f
        val ch = if (embedded) maxOf(edit.item.h, 460f).coerceAtMost((p.height - 96f).coerceAtLeast(260f)) else if (cleanNote.isBlank()) 124f else 156f
        val sx = edit.item.x.coerceIn(24f, (p.width - cw - 24f).coerceAtLeast(24f))
        val sy = edit.item.y.coerceIn(24f, (p.height - ch - 24f).coerceAtLeast(24f))
        val item = edit.item.copy(
            url = normalized,
            title = cleanTitle,
            note = cleanNote,
            color = color,
            x = sx,
            y = sy,
            w = cw,
            h = ch,
            embedded = embedded,
        )
        beginEdit(edit.page)
        applyItems(edit.page, if (edit.isNew) p.items + item else p.items.map { if (it.id == item.id) item else it })
    }

    fun updateWebLinkGeometry(page: Int, id: Long, x: Float, y: Float, w: Float, h: Float, commit: Boolean) {
        val p = pages.getOrNull(page) ?: return
        val updated = p.items.map { if (it is WebLinkItem && it.id == id) it.copy(x = x, y = y, w = w, h = h) else it }
        if (commit) {
            beginEdit(page)
            applyItems(page, updated)
        } else {
            pages[page] = p.copy(items = updated)
        }
    }

    fun setWebLinkEmbedded(page: Int, id: Long, embedded: Boolean) {
        val p = pages.getOrNull(page) ?: return
        beginEdit(page)
        applyItems(
            page,
            p.items.map { item ->
                if (item is WebLinkItem && item.id == id) {
                    val nw = if (embedded) maxOf(item.w, 600f).coerceAtMost((p.width - 64f).coerceAtLeast(320f)) else 420f
                    val nh = if (embedded) maxOf(item.h, 460f).coerceAtMost((p.height - 96f).coerceAtLeast(260f)) else 136f
                    item.copy(embedded = embedded, w = nw, h = nh)
                } else item
            },
        )
    }

    fun removeWebLinkItem(page: Int, id: Long) {
        val p = pages.getOrNull(page) ?: return
        val target = p.items.firstOrNull { it.id == id }
        if (target?.isLocked == true) {
            say("Unlock this element before deleting it")
            return
        }
        beginEdit(page)
        applyItems(page, p.items.filterNot { it.id == id })
    }

    fun deleteWebLink() {
        val edit = webLinkEdit ?: return
        webLinkEdit = null
        if (edit.isNew) return
        val p = pages.getOrNull(edit.page) ?: return
        val current = p.items.firstOrNull { it.id == edit.item.id }
        if (current?.isLocked == true || edit.item.isLocked) {
            say("Unlock this element before deleting it")
            return
        }
        beginEdit(edit.page)
        applyItems(edit.page, p.items.filterNot { it.id == edit.item.id })
    }

    fun openAddTable(page: Int? = null, x: Float? = null, y: Float? = null) {
        pendingTableOrigin = if (page != null && x != null && y != null) Triple(page, x, y) else null
        addingTable = true
    }

    fun insertTable(
        rows: Int,
        cols: Int,
        headerRow: Boolean,
        color: Int,
        initialCells: List<String> = emptyList(),
        openEditorAfter: Boolean = true,
    ) {
        val origin = pendingTableOrigin
        pendingTableOrigin = null
        addingTable = false
        val targetPage = (origin?.first ?: pageIndex).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val p = pages.getOrNull(targetPage) ?: return
        val r = rows.coerceIn(1, 20)
        val c = cols.coerceIn(1, 12)
        tableColor = color
        val tw = (c * 170f).coerceIn(280f, (p.width - 96f).coerceAtLeast(280f))
        val th = (r * 68f).coerceIn(136f, (p.height - 160f).coerceAtLeast(160f))
        val existingTables = p.items.count { it is TableItem }
        val sx = (origin?.second?.let { it - tw / 2f } ?: ((p.width - tw) / 2f))
            .coerceIn(36f, (p.width - tw - 36f).coerceAtLeast(36f))
        val sy = (origin?.third ?: (180f + existingTables * 40f))
            .coerceIn(64f, (p.height - th - 64f).coerceAtLeast(64f))
        val normalizedCells = List(r * c) { idx -> initialCells.getOrElse(idx) { "" } }
        val item = TableItem(
            id = ItemIds.next(),
            x = sx,
            y = sy,
            w = tw,
            h = th,
            rows = r,
            cols = c,
            cells = normalizedCells,
            color = color,
            headerRow = headerRow,
            fontSize = 22f,
        )
        beginEdit(targetPage)
        applyItems(targetPage, p.items + item)
        if (openEditorAfter) {
            tableEdit = TableEdit(targetPage, item, row = 0, col = 0)
        }
        say("Table added — tap any cell to edit or write on top with pen")
    }

    fun toggleTableCheckbox(page: Int, item: TableItem, row: Int, col: Int) {
        if (readOnly) return
        val p = pages.getOrNull(page) ?: return
        val idx = row * item.cols + col
        if (idx !in item.cells.indices) return
        val nextCell = TableEngine.toggleCheckbox(item.cells[idx])
        val nextCells = item.cells.toMutableList().also { it[idx] = nextCell }
        val updated = item.copy(cells = nextCells)
        beginEdit(page)
        applyItems(page, p.items.map { if (it.id == item.id) updated else it })
    }

    fun openDiagramFromTable(page: Int, table: TableItem, valueCol: Int) {
        val extracted = TableEngine.extractChartData(table, preferredValueCol = valueCol)
        if (extracted == null) {
            say("Add numbers to a column first to chart this table")
            return
        }
        val (labels, values) = extracted
        val titleText = if (table.headerRow) {
            table.cellText(0, valueCol.coerceIn(0, (table.cols - 1).coerceAtLeast(0))).ifBlank { "Table Chart" }
        } else "Table Chart"
        tableEdit = null
        val targetPage = page.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val p = pages.getOrNull(targetPage) ?: return
        val dw = 560f.coerceAtMost((p.width - 96f).coerceAtLeast(280f))
        val dh = 390f.coerceAtMost((p.height - 160f).coerceAtLeast(220f))
        val sx = table.x.coerceIn(36f, (p.width - dw - 36f).coerceAtLeast(36f))
        val sy = (table.y + table.h + 28f).coerceIn(64f, (p.height - dh - 64f).coerceAtLeast(64f))
        val created = DiagramItem(
            id = ItemIds.next(),
            x = sx,
            y = sy,
            w = dw,
            h = dh,
            kind = DiagramKind.BAR,
            title = titleText,
            labels = labels,
            values = values,
            color = table.color,
        )
        beginEdit(targetPage)
        applyItems(targetPage, p.items + created)
        diagramEdit = DiagramEdit(targetPage, created)
        say("Chart created from table")
    }

    fun openTableEditor(page: Int, item: TableItem, row: Int = 0, col: Int = 0) {
        tableEdit = TableEdit(
            page = page,
            item = item,
            row = row.coerceIn(0, (item.rows - 1).coerceAtLeast(0)),
            col = col.coerceIn(0, (item.cols - 1).coerceAtLeast(0)),
        )
    }

    fun commitTableEdit(updated: TableItem) {
        val edit = tableEdit ?: return
        tableEdit = null
        val p = pages.getOrNull(edit.page) ?: return
        tableColor = updated.color
        beginEdit(edit.page)
        applyItems(edit.page, p.items.map { if (it.id == updated.id) updated else it })
    }

    fun deleteTable(page: Int, id: Long) {
        tableEdit = null
        val p = pages.getOrNull(page) ?: return
        val target = p.items.firstOrNull { it.id == id }
        if (target?.isLocked == true) {
            say("Table is locked — unlock it first to delete")
            return
        }
        beginEdit(page)
        applyItems(page, p.items.filterNot { it.id == id })
    }

    fun openAddDiagram(page: Int? = null, x: Float? = null, y: Float? = null) {
        pendingDiagramOrigin = if (page != null && x != null && y != null) Triple(page, x, y) else null
        addingDiagram = true
    }

    fun insertDiagram(
        kind: DiagramKind,
        title: String,
        labels: List<String>,
        values: List<Float>,
        color: Int,
    ) {
        val origin = pendingDiagramOrigin
        pendingDiagramOrigin = null
        addingDiagram = false
        val targetPage = (origin?.first ?: pageIndex).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val p = pages.getOrNull(targetPage) ?: return
        diagramColor = color
        val dw = (if (kind == DiagramKind.FLOWCHART || kind == DiagramKind.TIMELINE) 640f else 560f)
            .coerceAtMost((p.width - 96f).coerceAtLeast(280f))
        val dh = (if (kind == DiagramKind.FLOWCHART || kind == DiagramKind.TIMELINE) 300f else 390f)
            .coerceAtMost((p.height - 160f).coerceAtLeast(220f))
        val existingDiagrams = p.items.count { it is DiagramItem }
        val sx = (origin?.second?.let { it - dw / 2f } ?: ((p.width - dw) / 2f))
            .coerceIn(36f, (p.width - dw - 36f).coerceAtLeast(36f))
        val sy = (origin?.third ?: (180f + existingDiagrams * 44f))
            .coerceIn(64f, (p.height - dh - 64f).coerceAtLeast(64f))
        val item = DiagramItem(
            id = ItemIds.next(),
            x = sx,
            y = sy,
            w = dw,
            h = dh,
            kind = kind,
            title = title,
            labels = labels,
            values = values,
            color = color,
        )
        beginEdit(targetPage)
        applyItems(targetPage, p.items + item)
        say("Diagram added — tap anytime to edit data or resize with Lasso")
    }

    fun openDiagramEditor(page: Int, item: DiagramItem) {
        diagramEdit = DiagramEdit(page = page, item = item)
    }

    fun commitDiagramEdit(
        kind: DiagramKind,
        title: String,
        labels: List<String>,
        values: List<Float>,
        color: Int,
    ) {
        val edit = diagramEdit ?: return
        diagramEdit = null
        val p = pages.getOrNull(edit.page) ?: return
        diagramColor = color
        val updated = edit.item.copy(
            kind = kind,
            title = title,
            labels = labels,
            values = values,
            color = color,
        )
        beginEdit(edit.page)
        applyItems(edit.page, p.items.map { if (it.id == updated.id) updated else it })
    }

    fun deleteDiagram(page: Int, id: Long) {
        diagramEdit = null
        val p = pages.getOrNull(page) ?: return
        val target = p.items.firstOrNull { it.id == id }
        if (target?.isLocked == true) {
            say("Unlock this element before deleting it")
            return
        }
        beginEdit(page)
        applyItems(page, p.items.filterNot { it.id == id })
    }

    private fun normalizeUrl(raw: String): String {
        val u = raw.trim()
        if (u.isBlank()) return ""
        return if (u.startsWith("http://") || u.startsWith("https://")) u else "https://$u"
    }

    fun openExternalUrl(rawUrl: String) {
        val u = normalizeUrl(rawUrl)
        if (u.isBlank()) return
        runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        }.onFailure { say("Couldn't open link in browser") }
    }

    // ------------------------------------------------------------- Concept Maps

    /** Emoji stickers are large text items placed in the middle of the visible page. */
    fun insertSticker(emoji: String): Pair<Int, Long>? {
        val p = currentPage ?: return null
        val item = TextItem(ItemIds.next(), emoji, p.width / 2f - 80f, p.height / 3f, 160f, 0xFF000000.toInt(), TextStyleSpec())
        beginEdit(pageIndex)
        applyItems(pageIndex, p.items + item)
        return pageIndex to item.id
    }

    fun insertImage(
        uri: Uri,
        targetPage: Int = pageIndex,
        targetX: Float? = null,
        targetY: Float? = null,
        onPlaced: (Int, Long) -> Unit,
    ): Job {
        val destination = pages.getOrNull(targetPage)?.id
        val td = settingsFlow.value.toolDefaults
        return viewModelScope.launch {
            activeLoaderLabel = "Importing image…"
            try {
                val savedName = runCatching { repo.saveImage(noteId, uri) }.getOrNull()
                if (savedName == null) {
                    say("Could not read image.")
                    return@launch
                }
                val savedFile = File(repo.noteDir(noteId), savedName)
                val (bw, bh) = withContext(Dispatchers.IO) { repo.orientedImageBounds(savedFile) }
                if (bw <= 1f || bh <= 1f) {
                    say("Could not decode image.")
                    return@launch
                }
                val finalName = if (td.imageOpacity < 0.99f || td.imageBorder) {
                    val rawBmp = withContext(Dispatchers.IO) { renderer().image(savedName, 8192) }
                    if (rawBmp == null) {
                        say("Could not decode image.")
                        return@launch
                    }
                    val processed = withContext(Dispatchers.Default) {
                        applyBitmapEffects(rawBmp, td.imageOpacity, td.imageBorder)
                    }
                    val styledName = "img_styled_${UUID.randomUUID()}.png"
                    withContext(Dispatchers.IO) {
                        AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), styledName)) { out ->
                            processed.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    }
                    styledName
                } else savedName
                val idx = pages.indexOfFirst { it.id == destination }
                val p = pages.getOrNull(idx) ?: return@launch
                val w = (p.width * td.imageWidthRatio.coerceIn(0.2f, 0.95f))
                    .coerceAtMost(bw.coerceAtLeast(220f))
                val h = if (td.imageLockAspect && bw > 0f) w * bh / bw else w * 0.75f
                val ix = ((targetX ?: (p.width / 2f)) - w / 2f).coerceIn(16f, (p.width - w - 16f).coerceAtLeast(16f))
                val iy = ((targetY ?: ((p.height - h) / 3f + h / 2f)) - h / 2f).coerceIn(16f, (p.height - h - 16f).coerceAtLeast(16f))
                val item = ImageItem(ItemIds.next(), finalName, ix, iy, w, h)
                beginEdit(idx)
                applyItems(idx, p.items + item)
                onPlaced(idx, item.id)
            } finally {
                if (activeLoaderLabel == "Importing image…") activeLoaderLabel = ""
            }
        }
    }

    /** Inserts a calculated result or equation from the floating Quick Calculator onto the current page. */
    fun insertCalculatedText(text: String): Pair<Int, Long>? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        val p = currentPage ?: return null
        val item = TextItem(
            id = ItemIds.next(),
            text = clean,
            x = (p.width * 0.28f).coerceAtLeast(36f),
            y = (p.height * 0.22f).coerceAtLeast(64f),
            size = 38f,
            color = penStyle.color,
            style = TextStyleSpec(font = TextFont.MONO, bold = true),
        )
        beginEdit(pageIndex)
        applyItems(pageIndex, p.items + item)
        say("Inserted calculation")
        return pageIndex to item.id
    }

    /** Multi-select image insertion onto the current page with tidy non-overlapping grid placement. */
    fun insertImages(
        uris: List<Uri>,
        targetPage: Int = pageIndex,
        targetX: Float? = null,
        targetY: Float? = null,
        onPlaced: (Int, Set<Long>) -> Unit,
    ): Job {
        if (uris.isEmpty()) return viewModelScope.launch {}
        if (uris.size == 1) {
            return insertImage(uris.first(), targetPage, targetX, targetY) { pg, id ->
                onPlaced(pg, setOf(id))
            }
        }
        val destination = pages.getOrNull(targetPage)?.id
        val td = settingsFlow.value.toolDefaults
        return viewModelScope.launch {
            activeLoaderLabel = "Importing ${uris.size} images…"
            try {
                val prepared = mutableListOf<Triple<String, Float, Float>>()
                for (uri in uris) {
                    val savedName = runCatching { repo.saveImage(noteId, uri) }.getOrNull() ?: continue
                    val savedFile = File(repo.noteDir(noteId), savedName)
                    val (bw, bh) = withContext(Dispatchers.IO) { repo.orientedImageBounds(savedFile) }
                    if (bw <= 1f || bh <= 1f) continue
                    val finalName = if (td.imageOpacity < 0.99f || td.imageBorder) {
                        val rawBmp = withContext(Dispatchers.IO) { renderer().image(savedName, 8192) }
                        if (rawBmp != null) {
                            val processed = withContext(Dispatchers.Default) {
                                applyBitmapEffects(rawBmp, td.imageOpacity, td.imageBorder)
                            }
                            val styledName = "img_styled_${UUID.randomUUID()}.png"
                            withContext(Dispatchers.IO) {
                                AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), styledName)) { out ->
                                    processed.compress(Bitmap.CompressFormat.PNG, 100, out)
                                }
                            }
                            styledName
                        } else savedName
                    } else savedName
                    prepared += Triple(finalName, bw, bh)
                }
                if (prepared.isEmpty()) {
                    say("Could not read selected images.")
                    return@launch
                }
                val idx = pages.indexOfFirst { it.id == destination }
                val p = pages.getOrNull(idx) ?: return@launch
                val rects = ImageLayoutPlanner.planMultiImageRects(
                    imageSizes = prepared.map { it.second to it.third },
                    pageWidth = p.width,
                    pageHeight = p.height,
                    widthRatio = td.imageWidthRatio,
                    lockAspect = td.imageLockAspect,
                )
                val newItems = prepared.zip(rects).map { (prep, rect) ->
                    ImageItem(ItemIds.next(), prep.first, rect.left, rect.top, rect.width, rect.height)
                }
                beginEdit(idx)
                applyItems(idx, p.items + newItems)
                say("Inserted ${newItems.size} images")
                onPlaced(idx, newItems.map { it.id }.toSet())
            } finally {
                if (activeLoaderLabel.startsWith("Importing")) activeLoaderLabel = ""
            }
        }
    }

    /**
     * "Image as Page" multi-select action: adds each selected photo as its own crisp full-resolution
     * page right after the current page, optionally matching each photo's natural aspect ratio.
     */
    fun addImagesAsPages(
        uris: List<Uri>,
        matchImageAspect: Boolean = true,
    ): Job {
        if (uris.isEmpty()) return viewModelScope.launch {}
        return viewModelScope.launch {
            activeLoaderLabel = if (uris.size == 1) "Creating image page…" else "Creating ${uris.size} image pages…"
            try {
                val base = newPage()
                val createdPages = mutableListOf<Page>()
                for (uri in uris) {
                    val savedName = runCatching { repo.saveImage(noteId, uri) }.getOrNull() ?: continue
                    val savedFile = File(repo.noteDir(noteId), savedName)
                    val (bw, bh) = withContext(Dispatchers.IO) { repo.orientedImageBounds(savedFile) }
                    if (bw <= 1f || bh <= 1f) continue
                    val (pw, ph) = ImageLayoutPlanner.computeImagePageSize(
                        imgWidth = bw,
                        imgHeight = bh,
                        basePageWidth = base.width,
                        basePageHeight = base.height,
                        matchImageAspect = matchImageAspect,
                    )
                    createdPages += Page(
                        id = UUID.randomUUID().toString(),
                        width = pw,
                        height = ph,
                        paper = PaperStyle.BLANK,
                        bgImage = savedName,
                        paperColor = 0xFFFFFFFF.toInt(),
                        isWhiteboard = false,
                    )
                }
                if (createdPages.isEmpty()) {
                    say("Could not import image as page.")
                    return@launch
                }
                val insertAt = (pageIndex + 1).coerceIn(0, pages.size)
                pages.addAll(insertAt, createdPages)
                createdPages.forEach { dirtyPageIds += it.id }
                structureDirty = true
                undoStack.clear(); redoStack.clear(); refreshUndo()
                thumbs.evictAll()
                scheduleSave()
                onPagesChanged?.invoke()
                onScrollTo?.invoke(insertAt)
                say(if (createdPages.size == 1) "Added image as page" else "Added ${createdPages.size} images as pages")
            } finally {
                if (activeLoaderLabel.startsWith("Creating")) activeLoaderLabel = ""
            }
        }
    }

    // --------------------------------------------------------------- pages

    fun goToPage(i: Int) { if (i in pages.indices) onScrollTo?.invoke(i) }

    private fun newPage(): Page {
        val cur = currentPage
        // New pages copy base paper size (never another page's Extend Page margins), template and colour.
        val ref = pages.getOrNull(pageIndex)?.takeIf { it.cover == null && it.pdfPage < 0 }
            ?: pages.lastOrNull { it.cover == null && it.pdfPage < 0 }
        val paper = ref?.paper ?: repo.meta(noteId)?.paper ?: settingsFlow.value.defaultPaper
        val w = ref?.baseWidth ?: cur?.takeIf { it.pdfPage < 0 }?.baseWidth ?: PageSize.WIDTH
        val h = ref?.baseHeight ?: cur?.takeIf { it.pdfPage < 0 }?.baseHeight ?: PageSize.HEIGHT
        return Page(UUID.randomUUID().toString(), w, h, paper, paperColor = ref?.paperColor, lineScale = ref?.lineScale ?: 1f, lineColor = ref?.lineColor, isWhiteboard = ref?.isWhiteboard ?: false)
    }

    /** Custom page: uses a picture as the background of the page in view (null removes it). */
    fun setPageBackground(uri: Uri?) {
        val idx = pageIndex
        viewModelScope.launch {
            if (uri != null) activeLoaderLabel = "Applying background…"
            try {
                val name = if (uri == null) null else runCatching { repo.saveImage(noteId, uri) }.getOrNull()
                if (uri != null && name == null) {
                    say("Could not read background image.")
                    return@launch
                }
                val p = pages.getOrNull(idx) ?: return@launch
                pages[idx] = p.copy(bgImage = name)
                dirtyPageIds += p.id
                thumbs.evictAll()
                scheduleSave(); onPagesChanged?.invoke()
            } finally {
                if (activeLoaderLabel == "Applying background…") activeLoaderLabel = ""
            }
        }
    }

    /** Paper colour of the page in view; null follows the app setting. */
    fun setPageColor(color: Int?) {
        val p = currentPage ?: return
        pages[pageIndex] = p.copy(paperColor = color)
        dirtyPageIds += p.id
        scheduleSave(); onPagesChanged?.invoke()
    }

    fun toggleCurrentWhiteboard() {
        val p = currentPage ?: return
        val nextWb = !p.isWhiteboard
        val nextPaper = if (nextWb && p.paper == PaperStyle.BLANK) PaperStyle.DOTTED else p.paper
        pages[pageIndex] = p.copy(isWhiteboard = nextWb, paper = nextPaper)
        dirtyPageIds += p.id
        scheduleSave(); onPagesChanged?.invoke()
        say(if (nextWb) "Switched to ∞ Infinite Whiteboard" else "Switched to standard page")
    }

    fun addPage(
        atEnd: Boolean = false,
        before: Boolean = false,
        paper: PaperStyle? = null,
        isWhiteboard: Boolean? = null,
        autoScroll: Boolean = true,
    ) {
        val np = newPage().let {
            it.copy(
                paper = paper ?: it.paper,
                isWhiteboard = isWhiteboard ?: it.isWhiteboard,
            )
        }
        val at = when {
            atEnd -> pages.size
            before -> pageIndex.coerceIn(0, pages.size)
            else -> (pageIndex + 1).coerceIn(0, pages.size)
        }
        pages.add(at, np)
        dirtyPageIds += np.id
        structureDirty = true
        undoStack.clear(); redoStack.clear(); refreshUndo()
        scheduleSave(); onPagesChanged?.invoke()
        if (autoScroll) onScrollTo?.invoke(at)
    }

    /** Inserts an additional page on BOTH sides (before/left and after/right) of the current page. */
    fun addPagesBothSides(paper: PaperStyle? = null) {
        if (readOnly) return
        val curIdx = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val leftPage = newPage().let { it.copy(paper = paper ?: it.paper) }
        val rightPage = newPage().let { it.copy(paper = paper ?: it.paper) }
        pages.add(curIdx, leftPage)
        pages.add(curIdx + 2, rightPage)
        pageIndex = curIdx + 1
        dirtyPageIds += leftPage.id
        dirtyPageIds += rightPage.id
        structureDirty = true
        undoStack.clear(); redoStack.clear(); refreshUndo()
        scheduleSave(); onPagesChanged?.invoke()
        onScrollTo?.invoke(pageIndex)
        say("Added new pages on both sides of page ${pageIndex + 1}")
    }

    /**
     * Extends the current page's writing canvas on the Left, Right, Both Sides, Top, or Bottom
     * (in multiples of the original base page width/height) while keeping existing ink & PDF content aligned.
     */
    fun extendPage(
        leftFactor: Float = 0f,
        rightFactor: Float = 0f,
        topFactor: Float = 0f,
        bottomFactor: Float = 0f,
    ) {
        if (readOnly) return
        val p = currentPage ?: return
        val baseW = p.baseWidth
        val baseH = p.baseHeight
        val maxTotalExtW = baseW * 4f
        val maxTotalExtH = baseH * 4f
        val availW = (maxTotalExtW - (p.extLeft + p.extRight)).coerceAtLeast(0f)
        val availH = (maxTotalExtH - (p.extTop + p.extBottom)).coerceAtLeast(0f)

        var addL = (baseW * leftFactor.coerceIn(0f, 2f)).coerceAtLeast(0f)
        var addR = (baseW * rightFactor.coerceIn(0f, 2f)).coerceAtLeast(0f)
        if (addL + addR > availW && addL + addR > 0f) {
            val ratio = availW / (addL + addR)
            addL *= ratio
            addR *= ratio
        }
        var addT = (baseH * topFactor.coerceIn(0f, 2f)).coerceAtLeast(0f)
        var addB = (baseH * bottomFactor.coerceIn(0f, 2f)).coerceAtLeast(0f)
        if (addT + addB > availH && addT + addB > 0f) {
            val ratio = availH / (addT + addB)
            addT *= ratio
            addB *= ratio
        }
        if (addL <= 0.5f && addR <= 0.5f && addT <= 0.5f && addB <= 0.5f) {
            say("Page reached maximum extension limit")
            return
        }
        setPageExtensions(
            extLeft = p.extLeft + addL,
            extRight = p.extRight + addR,
            extTop = p.extTop + addT,
            extBottom = p.extBottom + addB,
            recordUndo = true,
            announce = when {
                addL > 0.5f && addR > 0.5f -> "Extended page on both sides"
                addL > 0.5f -> "Extended page on left side"
                addR > 0.5f -> "Extended page on right side"
                addB > 0.5f -> "Extended page on bottom"
                else -> "Extended page on top"
            },
        )
    }

    /**
     * Sets exact manual Left / Right / Top / Bottom extension margins (in page-space units)
     * while preserving strict invariants (`width == baseW + extLeft + extRight`,
     * `height == baseH + extTop + extBottom`) and shifting items seamlessly.
     */
    fun setPageExtensions(
        extLeft: Float,
        extRight: Float,
        extTop: Float,
        extBottom: Float,
        recordUndo: Boolean = true,
        announce: String? = null,
    ) {
        if (readOnly) return
        val p = currentPage ?: return
        val baseW = p.baseWidth
        val baseH = p.baseHeight
        val maxSideW = baseW * 3f
        val maxTotalW = baseW * 4f
        val maxSideH = baseH * 3f
        val maxTotalH = baseH * 4f

        var nL = extLeft.coerceIn(0f, maxSideW)
        var nR = extRight.coerceIn(0f, maxSideW)
        if (nL + nR > maxTotalW) {
            val ratio = maxTotalW / (nL + nR)
            nL *= ratio
            nR *= ratio
        }
        var nT = extTop.coerceIn(0f, maxSideH)
        var nB = extBottom.coerceIn(0f, maxSideH)
        if (nT + nB > maxTotalH) {
            val ratio = maxTotalH / (nT + nB)
            nT *= ratio
            nB *= ratio
        }
        // Keep fractional movement at high zoom. Clamping above handles zero.
        if (!nL.isFinite() || !nR.isFinite() || !nT.isFinite() || !nB.isFinite()) return
        val dL = nL - p.extLeft
        val dT = nT - p.extTop
        val dR = nR - p.extRight
        val dB = nB - p.extBottom
        if (dL == 0f && dR == 0f && dT == 0f && dB == 0f) return

        if (manualExtendMode) extentOriginals.putIfAbsent(p.id, p) else if (recordUndo) beginEdit(pageIndex)
        val shiftedItems = if (dL != 0f || dT != 0f) {
            p.items.map { item ->
                // Even pinned stickies must stay aligned with the base paper coordinate frame!
                if (item is StickyItem && item.pinned) item.copy(x = item.x + dL, y = item.y + dT)
                else item.translated(dL, dT)
            }
        } else {
            p.items
        }
        val updated = p.copy(
            width = baseW + nL + nR,
            height = baseH + nT + nB,
            extLeft = nL,
            extRight = nR,
            extTop = nT,
            extBottom = nB,
            items = shiftedItems,
        )
        pages[pageIndex] = updated
        if (manualExtendMode) { onPagesChanged?.invoke(); return }
        dirtyPageIds += updated.id
        structureDirty = true
        scheduleSave(); onPagesChanged?.invoke()
        if (announce != null) say(announce)
    }

    /** Captures a single undo snapshot before starting a continuous manual edge drag or slider scrub. */
    fun beginManualExtendEdit() {
        if (manualExtendMode || readOnly || currentPage == null) return
        beginEdit(pageIndex)
    }

    /** Incrementally adjusts a single edge (or symmetric L+R edges) by [deltaPagePx] page-space units. */
    fun adjustPageExtension(edge: PageExtendEdge, deltaPagePx: Float, recordUndo: Boolean = false) {
        if (readOnly) return
        val p = currentPage ?: return
        if (!deltaPagePx.isFinite()) return
        when (edge) {
            PageExtendEdge.LEFT -> setPageExtensions(
                extLeft = (p.extLeft + deltaPagePx).coerceIn(0f, (p.baseWidth * 4f - p.extRight).coerceAtLeast(0f)),
                extRight = p.extRight,
                extTop = p.extTop,
                extBottom = p.extBottom,
                recordUndo = recordUndo,
            )
            PageExtendEdge.RIGHT -> setPageExtensions(
                extLeft = p.extLeft,
                extRight = (p.extRight + deltaPagePx).coerceIn(0f, (p.baseWidth * 4f - p.extLeft).coerceAtLeast(0f)),
                extTop = p.extTop,
                extBottom = p.extBottom,
                recordUndo = recordUndo,
            )
            PageExtendEdge.TOP -> setPageExtensions(
                extLeft = p.extLeft,
                extRight = p.extRight,
                extTop = (p.extTop + deltaPagePx).coerceIn(0f, (p.baseHeight * 4f - p.extBottom).coerceAtLeast(0f)),
                extBottom = p.extBottom,
                recordUndo = recordUndo,
            )
            PageExtendEdge.BOTTOM -> setPageExtensions(
                extLeft = p.extLeft,
                extRight = p.extRight,
                extTop = p.extTop,
                extBottom = (p.extBottom + deltaPagePx).coerceIn(0f, (p.baseHeight * 4f - p.extTop).coerceAtLeast(0f)),
                recordUndo = recordUndo,
            )
            PageExtendEdge.BOTH_HORIZONTAL -> setPageExtensions(
                extLeft = (p.extLeft + deltaPagePx).coerceAtLeast(0f),
                extRight = (p.extRight + deltaPagePx).coerceAtLeast(0f),
                extTop = p.extTop,
                extBottom = p.extBottom,
                recordUndo = recordUndo,
            )
        }
    }

    /** Resets left/right/top/bottom page extensions back to the original base page dimensions. */
    fun resetPageExtensions() {
        if (readOnly) return
        val p = currentPage ?: return
        if (!p.hasExtension) return
        setPageExtensions(0f, 0f, 0f, 0f, recordUndo = true, announce = "Reset page extensions")
    }

    fun deletePage(pageId: String) {
        if (readOnly || pages.size <= 1) return
        val index = pages.indexOfFirst { it.id == pageId }
        if (index < 0) return
        pages.removeAt(index)
        structureDirty = true
        undoStack.clear(); redoStack.clear(); refreshUndo()
        pageIndex = (pageIndex - if (index < pageIndex) 1 else 0).coerceAtMost(pages.size - 1)
        scheduleSave(); onPagesChanged?.invoke()
    }

    fun duplicatePage() {
        val p = currentPage ?: return
        val copy = p.copy(id = UUID.randomUUID().toString(), items = p.items.map { it.withId(ItemIds.next()) })
        pages.add(pageIndex + 1, copy)
        dirtyPageIds += copy.id
        structureDirty = true
        undoStack.clear(); redoStack.clear(); refreshUndo()
        scheduleSave(); onPagesChanged?.invoke()
        onScrollTo?.invoke(pageIndex + 1)
    }

    fun setPaper(style: PaperStyle) {
        val p = currentPage ?: return
        pages[pageIndex] = p.copy(paper = style)
        dirtyPageIds += p.id
        scheduleSave(); onPagesChanged?.invoke()
    }

    /**
     * The PDF page as a bitmap sharp enough for [widthPx] on screen. Returns what is cached
     * right away (maybe softer) and renders a sharper one in the background when zoomed in.
     */
    fun pdfBitmap(page: Page, widthPx: Int, onReady: () -> Unit): Bitmap? {
        val src = pdf ?: return null
        val have = src.cached(page.pdfPage)
        val aspect = page.baseHeight / page.baseWidth.coerceAtLeast(1f)
        val want = src.fitWidth(PdfQualityPolicy.editorBaseRenderWidth(widthPx, aspect), aspect)
        val key = page.pdfPage
        // A sharp cache hit requires no timestamp or concurrent map writes.
        if (have != null && have.width >= want * PdfQualityPolicy.CACHE_SHARPNESS_THRESHOLD) {
            if (key in pendingPdf) pdfWant[key] = want
            return have
        }
        val now = android.os.SystemClock.uptimeMillis()
        pdfSeen[key] = now
        pdfWant[key] = want
        if (now < (retryPdfAfter[key] ?: 0L)) return have
        if (pendingPdf.add(key)) {
            viewModelScope.launch {
                try {
                    if (have != null) delay(90)
                    if (pdf !== src) return@launch
                    val w = pdfWant[key] ?: want
                    val h = (w * aspect).toInt().coerceIn(1, 8192)
                    val success = withContext(Dispatchers.IO) {
                        if (android.os.SystemClock.uptimeMillis() - (pdfSeen[key] ?: 0L) >= 900) {
                            return@withContext null
                        }
                        runCatching { src.render(key, w, h) }.getOrNull() != null
                    }
                    if (pdf === src && success != null) {
                        if (success) retryPdfAfter.remove(key)
                        else retryPdfAfter[key] = android.os.SystemClock.uptimeMillis() + 3000L
                    }
                } finally {
                    if (pdf === src) pendingPdf.remove(key)
                }
                if (pdf === src) onReady()
            }
        }
        return have
    }

    fun pdfCachedWidth(pdfPage: Int): Int? = pdf?.cached(pdfPage)?.width

    fun pdfDetail(page: Int): Detail? = details.firstOrNull { it.page == page }

    /**
     * The canvas settled at a zoom where the base bitmap would look soft: render exactly what is
     * on screen at screen resolution. Debounced, and cancelled when the view moves again.
     */
    fun requestDetail(wants: List<Triple<Int, RectF, Float>>, onReady: () -> Unit) {
        detailJob?.cancel()
        if (pdf == null) return
        if (wants.isEmpty()) { if (details.isNotEmpty()) { details = emptyList(); onReady() }; return }
        // Keep what still matches; it is redrawn in place until the new detail is ready.
        detailJob = viewModelScope.launch {
            delay(100)
            val out = ArrayList<Detail>()
            for ((pi, region, screenScale) in wants) {
                val page = pages.getOrNull(pi) ?: continue
                if (page.pdfPage < 0) continue
                val pdfRegion = RectF(region).apply { offset(-page.extLeft, -page.extTop) }
                if (!pdfRegion.intersect(0f, 0f, page.baseWidth, page.baseHeight)) continue
                val (ow, oh) = PdfQualityPolicy.editorDetailTileSize(pdfRegion.width(), pdfRegion.height(), screenScale)
                val bmp = withContext(Dispatchers.IO) { runCatching { detailPdf().renderRegion(page.pdfPage, page.baseWidth, pdfRegion, ow, oh) }.getOrNull() } ?: continue
                val drawRegion = RectF(pdfRegion).apply { offset(page.extLeft, page.extTop) }
                out += Detail(pi, drawRegion, bmp, screenScale)
            }
            details = out
            onReady()
        }
    }

    suspend fun thumbnail(index: Int, width: Int): Bitmap? {
        val page = pages.getOrNull(index) ?: return null
        val key = "${page.id}:${System.identityHashCode(page)}:$width"
        thumbs.get(key)?.let { return it }
        return renderThumb(page, width)?.also { thumbs.put(key, it) }
    }

    suspend fun renderReaderPage(index: Int, width: Int): Bitmap? {
        val clampedW = width.coerceIn(PdfQualityPolicy.READER_MIN_WIDTH_PX, PdfQualityPolicy.READER_MAX_WIDTH_PX)
        return thumbnail(index, clampedW)
    }

    private suspend fun renderThumb(page: Page, width: Int): Bitmap? = withContext(Dispatchers.Default) {
        val scale = width / page.width
        val h = (page.height * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
        val bg = if (page.pdfPage >= 0) withContext(Dispatchers.IO) {
            thumbPdf().render(page.pdfPage, width, h, useCache = false)
        } else null
        // One shared renderer keeps decoded images warm; its paints are not thread-safe, so take turns.
        try {
            thumbLock.withLock {
                val r = thumbRenderer ?: renderer().also { thumbRenderer = it }
                r.paperColor = settingsFlow.value.paperTint.argb
                r.renderPage(Canvas(bmp), page, scale, bg)
            }
        } finally {
            bg?.recycle()
        }
        bmp
    }

    private suspend fun loadStudy() {
        val d = withContext(Dispatchers.IO) {
            runCatching { study.load() }.getOrElse { com.pronotes.app.data.StudyData() }
        }
        withContext(Dispatchers.Main) {
            cards = d.cards
            links = d.links
            slides = d.slides
        }
    }

    private val studyWriteLock = Any()
    private val studyRevision = java.util.concurrent.atomic.AtomicLong()

    internal fun saveStudy() {
        val d = com.pronotes.app.data.StudyData(cards, links, slides)
        val revision = studyRevision.incrementAndGet()
        repo.appScope.launch(Dispatchers.IO) {
            synchronized(studyWriteLock) {
                if (revision == studyRevision.get()) runCatching { study.save(d) }.onFailure {
                    viewModelScope.launch { say("Could not save flashcards. Check available storage.") }
                }
            }
        }
    }

    // --------------------------------------------------------------- search

    private data class CachedHandwritingLine(
        val bounds: RectF,
        val primaryText: String,
        val allCandidates: List<String>,
        val wordBoxes: List<Pair<RectF, String>>,
    )

    /** Per-page cached handwriting recognition results (keyed by pageId + ink fingerprint) for instant handwritten search. */
    private val handwritingSearchCache = java.util.concurrent.ConcurrentHashMap<String, List<CachedHandwritingLine>>()

    private fun normalizeForSearch(raw: String): String {
        val nfd = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
        val sb = StringBuilder(nfd.length)
        var lastSpace = false
        for (ch in nfd) {
            if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
            if (ch.isWhitespace()) {
                if (!lastSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    lastSpace = true
                }
            } else {
                lastSpace = false
                sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().trim()
    }

    /** Confusable-tolerant form for handwriting OCR (0/o, 1/l/i, 5/s, 2/z, rn/m). */
    private fun ocrFuzzyFold(s: String): String = s
        .replace("rn", "m")
        .replace('0', 'o')
        .replace('1', 'l')
        .replace('i', 'l')
        .replace('5', 's')
        .replace('2', 'z')

    private fun tokenizeForSearch(norm: String): List<String> =
        norm.split(Regex("[\\s,;:()\\[\\]{}\"']+")).filter { it.isNotEmpty() }

    /**
     * Evaluates how well [haystack] matches [queryNorm] / [queryTokens].
     * Returns match score (>0 on match, 0 on no match):
     *   100 = exact phrase match
     *    86 = all multi-word tokens matched (exact/prefix)
     *    74 = OCR-confusable or fuzzy edit-distance match
     */
    private fun scoreTextMatch(haystackRaw: String, queryNorm: String, queryTokens: List<String>): Int {
        if (haystackRaw.isBlank() || queryNorm.isEmpty()) return 0
        val hayNorm = normalizeForSearch(haystackRaw)
        if (hayNorm.isEmpty()) return 0
        if (hayNorm.contains(queryNorm)) return 100

        val hayOcr = ocrFuzzyFold(hayNorm)
        val qOcr = ocrFuzzyFold(queryNorm)
        if (qOcr.length >= 2 && hayOcr.contains(qOcr)) return 88

        val hayTokens = tokenizeForSearch(hayNorm)
        if (hayTokens.isEmpty() || queryTokens.isEmpty()) return 0

        var totalQuality = 0
        for (qt in queryTokens) {
            val qtOcr = ocrFuzzyFold(qt)
            val maxDist = when {
                qt.length >= 7 -> 2
                qt.length >= 4 -> 1
                else -> 0
            }
            var bestTokenScore = 0
            for (ht in hayTokens) {
                if (ht == qt) {
                    bestTokenScore = 100; break
                }
                if (ht.startsWith(qt) || ht.contains(qt)) {
                    bestTokenScore = maxOf(bestTokenScore, 90)
                } else if (qt.length >= 2 && ocrFuzzyFold(ht).contains(qtOcr)) {
                    bestTokenScore = maxOf(bestTokenScore, 82)
                } else if (maxDist > 0 && kotlin.math.abs(ht.length - qt.length) <= maxDist + 1) {
                    val d = AutoSpellChecker.editDistance(ht, qt)
                    if (d <= maxDist) {
                        bestTokenScore = maxOf(bestTokenScore, if (d == 1) 76 else 68)
                    } else if (ocrFuzzyFold(ht).let { AutoSpellChecker.editDistance(it, qtOcr) } <= maxDist) {
                        bestTokenScore = maxOf(bestTokenScore, 66)
                    }
                }
            }
            if (bestTokenScore == 0) return 0
            totalQuality += bestTokenScore
        }
        return (totalQuality / queryTokens.size).coerceIn(60, 95)
    }

    fun search(query: String) {
        searchQuery = query
        searchJob?.cancel()
        if (query.isBlank()) {
            clearSearch()
            return
        }
        searchJob = viewModelScope.launch {
            delay(130)
            searching = true
            val cleanQ = query.trim()
            val queryNorm = normalizeForSearch(cleanQ)
            val queryTokens = tokenizeForSearch(queryNorm)
            val hits = ArrayList<SearchHit>()
            val lang = settingsFlow.value.toolDefaults.handwritingLanguage
            val snapshotPages = pages.toList()

            // 1) Instant in-memory search: text items, all pages of sticky notes, web links, tables, write boxes, mind map & voice transcripts
            withContext(Dispatchers.Default) {
                snapshotPages.forEachIndexed { i, p ->
                    p.items.forEach { item ->
                        val (source, text) = when (item) {
                            is TextItem -> "Text" to stripInlineBoldMarkers(item.text)
                            is StickyItem -> "Sticky" to listOf(item.title, item.allText()).filter { it.isNotBlank() }.joinToString(" · ")
                            is WebLinkItem -> "Link" to listOf(item.title, item.url, item.note).filter { it.isNotBlank() }.joinToString(" · ")
                            is TableItem -> "Table" to item.cells.filter { it.isNotBlank() }.joinToString(" · ")
                            is DiagramItem -> "Diagram" to (listOf(item.title) + item.labels).filter { it.isNotBlank() }.joinToString(" · ")
                            is MindNodeItem -> "Mind Map" to listOf(item.label, item.tag, item.notes).filter { it.isNotBlank() }.joinToString(" · ")
                            is WriteBoxItem -> "Write Box" to item.convertedText
                            else -> "" to ""
                        }
                        if (text.isNotEmpty()) {
                            val score = scoreTextMatch(text, queryNorm, queryTokens)
                            if (score > 0) {
                                val snippet = text.replace('\n', ' ').replace(Regex("\\s+"), " ").trim().take(68)
                                hits += SearchHit(i, listOf(item.bounds), snippet, source = source, score = score)
                            }
                        }
                    }
                }
                voiceMemos.forEach { memo ->
                    val combined = listOf(memo.title, memo.transcript).filter { it.isNotBlank() }.joinToString(" · ")
                    if (combined.isNotEmpty()) {
                        val score = scoreTextMatch(combined, queryNorm, queryTokens)
                        if (score > 0) {
                            val hitPage = memo.segments.firstOrNull {
                                scoreTextMatch(it.text, queryNorm, queryTokens) > 0
                            }?.pageIndex ?: memo.pageIndex
                            val safePage = hitPage.coerceIn(0, (snapshotPages.size - 1).coerceAtLeast(0))
                            val snippet = combined.replace('\n', ' ').replace(Regex("\\s+"), " ").trim().take(68)
                            hits += SearchHit(safePage, emptyList(), snippet, source = "Voice", score = score)
                        }
                    }
                }
            }

            // Publish instant results immediately before PDF & heavy handwriting recognition run
            if (hits.isNotEmpty()) {
                val instantSorted = hits.sortedWith(compareBy<SearchHit> { it.page }.thenByDescending { it.score })
                searchHits = instantSorted
                activeHit = 0
                onPagesChanged?.invoke()
            }

            if (isPdf) {
                val index = textIndex()
                val map = snapshotPages.withIndex().filter { it.value.pdfPage >= 0 }.associate { it.value.pdfPage to it.index }
                if (index != null) {
                    hits += withContext(Dispatchers.Default) { index.search(cleanQ) { map[it] } }
                    val midSorted = hits.sortedWith(compareBy<SearchHit> { it.page }.thenByDescending { it.score })
                    searchHits = midSorted
                    if (activeHit < 0 && midSorted.isNotEmpty()) activeHit = 0
                    onPagesChanged?.invoke()
                }
            }
            // 2) Deep handwriting search across all pages with word-level cluster highlighting & persistent fingerprint cache
            val hwHits = withContext(Dispatchers.Default) {
                val out = ArrayList<SearchHit>()
                snapshotPages.forEachIndexed { pageIdx, p ->
                    val inkItems = p.items.filterIsInstance<InkItem>().filter { !it.isHighlighter }
                    if (inkItems.isEmpty()) return@forEachIndexed
                    val fp = "${p.id}:${lang}:${inkItems.size}:${inkItems.fold(0L) { acc, it -> acc * 31L + it.id }}"
                    val lines = handwritingSearchCache[fp] ?: run {
                        val recognized = ArrayList<CachedHandwritingLine>()
                        for (lineStrokes in handwritingLines(inkItems)) {
                            if (lineStrokes.isEmpty()) continue
                            val union = RectF(lineStrokes.first().bounds).apply {
                                lineStrokes.drop(1).forEach { union(it.bounds) }
                            }
                            val timed = extractTimedStrokes(lineStrokes)
                            val res = runCatching {
                                HandwritingRecognizer.recognize(
                                    strokes = timed,
                                    writingWidth = union.width().coerceAtLeast(64f),
                                    writingHeight = union.height().coerceAtLeast(48f),
                                    languageTag = lang,
                                    allowFallback = true,
                                )
                            }.getOrNull()
                            val primary = res?.text?.trim().orEmpty()
                            val cands = res?.candidates.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5)
                            if (primary.isEmpty() && cands.isEmpty()) continue

                            // Build approximate word-level highlight boxes by aligning recognized tokens with horizontal ink clusters
                            val clusters = handwritingWordClusters(lineStrokes)
                            val clusterRects = clusters.map { cluster ->
                                RectF(cluster.first().bounds).apply { cluster.drop(1).forEach { union(it.bounds) } }
                            }
                            val words = primary.split(Regex("\\s+")).filter { it.isNotEmpty() }
                            val wordBoxes = ArrayList<Pair<RectF, String>>()
                            if (words.isNotEmpty() && clusterRects.isNotEmpty()) {
                                if (words.size == clusterRects.size) {
                                    for (k in words.indices) wordBoxes += clusterRects[k] to words[k]
                                } else {
                                    // Proportional character-length span projection across line width
                                    val totalChars = words.sumOf { it.length }.coerceAtLeast(1).toFloat()
                                    var cursor = union.left
                                    val lineW = union.width().coerceAtLeast(1f)
                                    for (w in words) {
                                        val segW = lineW * (w.length / totalChars)
                                        val box = RectF(cursor, union.top, (cursor + segW).coerceAtMost(union.right), union.bottom)
                                        // Snap to nearest ink cluster if overlapping
                                        val snapped = clusterRects.firstOrNull { RectF.intersects(it, box) } ?: box
                                        wordBoxes += snapped to w
                                        cursor += segW
                                    }
                                }
                            }
                            recognized += CachedHandwritingLine(
                                bounds = union,
                                primaryText = primary.ifEmpty { cands.first() },
                                allCandidates = (listOf(primary) + cands).filter { it.isNotEmpty() }.distinct(),
                                wordBoxes = wordBoxes,
                            )
                        }
                        if (handwritingSearchCache.size > 96) handwritingSearchCache.clear()
                        handwritingSearchCache[fp] = recognized
                        recognized
                    }
                    for (line in lines) {
                        var bestScore = 0
                        var bestText = line.primaryText
                        for (cand in line.allCandidates) {
                            val sc = scoreTextMatch(cand, queryNorm, queryTokens)
                            if (sc > bestScore) {
                                bestScore = sc
                                bestText = cand
                            }
                        }
                        if (bestScore > 0) {
                            // Highlight matched individual handwritten words if found, else the full handwritten line
                            val matchedBoxes = if (line.wordBoxes.isNotEmpty()) {
                                line.wordBoxes.filter { (_, w) ->
                                    scoreTextMatch(w, queryNorm, queryTokens) > 0 ||
                                        queryTokens.any { qt -> scoreTextMatch(w, qt, listOf(qt)) > 0 }
                                }.map { it.first }
                            } else emptyList()
                            val highlightRects = if (matchedBoxes.isNotEmpty()) matchedBoxes else listOf(line.bounds)
                            val display = bestText.replace('\n', ' ').replace(Regex("\\s+"), " ").trim().take(64)
                            out += SearchHit(
                                page = pageIdx,
                                rects = highlightRects,
                                snippet = display,
                                source = "Handwriting",
                                score = bestScore,
                            )
                        }
                    }
                }
                out
            }
            hits += hwHits

            coroutineContext.ensureActive()
            searchHits = hits.sortedWith(compareBy<SearchHit> { it.page }.thenByDescending { it.score })
            activeHit = if (hits.isEmpty()) -1 else 0
            searching = false
            searchHits.getOrNull(0)?.let { onScrollTo?.invoke(it.page) }
            onPagesChanged?.invoke()
        }
    }

    /** PDF text with character boxes, built once on first use. */
    internal suspend fun textIndex(): PdfTextIndex? {
        if (!isPdf) return null
        pdfIndex?.let { return it }
        val widths = pages.filter { it.pdfPage >= 0 }.associate { it.pdfPage to it.width }
        return withContext(Dispatchers.IO) {
            runCatching { PdfTextIndex.build(getApplication(), repo.pdfFile(noteId)) { widths[it] } }.getOrNull()
        }.also { pdfIndex = it }
    }

    fun stepHit(delta: Int) {
        if (searchHits.isEmpty()) return
        activeHit = (activeHit + delta).mod(searchHits.size)
        onScrollTo?.invoke(searchHits[activeHit].page)
        onPagesChanged?.invoke()
    }

    fun jumpToHit(i: Int) {
        activeHit = i
        searchHits.getOrNull(i)?.let { onScrollTo?.invoke(it.page) }
        onPagesChanged?.invoke()
    }

    /**
     * Scans every page in the notebook for highlighter strokes so users can browse
     * and jump straight to all highlighted pages (optionally filtered by [query]).
     */
    fun highlightedPageHits(query: String = ""): List<SearchHit> {
        val cleanQ = query.trim()
        val queryNorm = if (cleanQ.isNotEmpty()) normalizeForSearch(cleanQ) else ""
        val queryTokens = if (queryNorm.isNotEmpty()) tokenizeForSearch(queryNorm) else emptyList()
        val out = ArrayList<SearchHit>()
        pages.forEachIndexed { pageIdx, p ->
            val hlStrokes = p.items.filterIsInstance<InkItem>().filter { it.isHighlighter }
            if (hlStrokes.isEmpty()) return@forEachIndexed
            val colors = hlStrokes.map { it.stroke.brush.colorIntArgb }.distinct().take(4)
            val rects = hlStrokes.map { it.bounds }
            // Look for nearby text/sticky/write-box content on the highlighted page for a helpful preview
            val pageTexts = p.items.mapNotNull { item ->
                when (item) {
                    is TextItem -> stripInlineBoldMarkers(item.text).takeIf { it.isNotBlank() }?.let { item.bounds to it }
                    is StickyItem -> listOf(item.title, item.allText()).filter { it.isNotBlank() }.joinToString(" · ")
                        .takeIf { it.isNotBlank() }?.let { item.bounds to it }
                    is WriteBoxItem -> item.convertedText.takeIf { it.isNotBlank() }?.let { item.bounds to it }
                    else -> null
                }
            }
            val nearbySnippet = pageTexts.firstOrNull { (tb, _) ->
                rects.any { hr ->
                    val pad = 28f
                    hr.left - pad <= tb.right && hr.right + pad >= tb.left &&
                        hr.top - pad <= tb.bottom && hr.bottom + pad >= tb.top
                }
            }?.second?.replace('\n', ' ')?.replace(Regex("\\s+"), " ")?.trim()?.take(60)
            val countLabel = "${hlStrokes.size} highlight${if (hlStrokes.size == 1) "" else "s"}"
            val snippet = if (!nearbySnippet.isNullOrBlank()) "$countLabel · $nearbySnippet" else "$countLabel on page ${pageIdx + 1}"
            if (cleanQ.isNotEmpty()) {
                val searchable = buildString {
                    append(snippet)
                    append(" page ")
                    append(pageIdx + 1)
                    append(" highlighted ")
                    pageTexts.forEach { (_, t) -> append(' ').append(t) }
                }
                if (scoreTextMatch(searchable, queryNorm, queryTokens) <= 0) return@forEachIndexed
            }
            out += SearchHit(
                page = pageIdx,
                rects = rects,
                snippet = snippet,
                source = "Highlighted",
                score = 100,
                highlightColors = colors,
            )
        }
        return out
    }

    fun jumpToHighlightedPage(hit: SearchHit) {
        onScrollTo?.invoke(hit.page)
        onPagesChanged?.invoke()
    }

    fun clearSearch() {
        searchJob?.cancel()
        searching = false
        searchQuery = ""
        searchHits = emptyList()
        activeHit = -1
        onPagesChanged?.invoke()
    }

    fun highlights(page: Int): List<RectF> = if (searchHits.isEmpty()) emptyList() else searchHits.filter { it.page == page }.flatMap { it.rects }
    fun activeHighlight(): Pair<Int, RectF>? = searchHits.getOrNull(activeHit)?.let { h -> h.rects.firstOrNull()?.let { h.page to it } }

    // ----------------------------------------------------------- study & selection feedback
    /** Short message shown at the bottom of the editor (null = none). */
    var toast by mutableStateOf<String?>(null)
        private set
    var toastActionLabel by mutableStateOf<String?>(null)
        private set
    var toastAction by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun dismissToast() {
        toast = null
        toastActionLabel = null
        toastAction = null
    }

    internal fun say(msg: String, actionLabel: String? = null, action: (() -> Unit)? = null) {
        toast = msg
        toastActionLabel = actionLabel
        toastAction = action
        val duration = if (action != null) 3400L else 2200L
        viewModelScope.launch {
            delay(duration)
            if (toast == msg && toastAction === action) dismissToast()
        }
    }

    fun showHint(message: String) = say(message)

    /** Scribble-to-erase provides dust particle, audio, and haptic feedback without obstructing the canvas with a banner. */
    fun onScribbleErased() = Unit
    var pdfTextBusy by mutableStateOf(false)
        internal set

    // ---------------------------------------------------------------- PDF text & lasso region selection
    data class TextSel(val page: Int, val pdfPage: Int, val anchor: IntRange, val range: IntRange, val rects: List<RectF>, val text: String)
    var textSel by mutableStateOf<TextSel?>(null)
        internal set
    var textMenu by mutableStateOf<RectF?>(null)

    data class PdfRegionSelection(
        val page: Int,
        val rect: RectF,
        val screenBounds: RectF,
        val outline: List<Pair<Float, Float>>? = null,
        val extractedText: String = "",
    )
    var pdfRegionSel by mutableStateOf<PdfRegionSelection?>(null)
        internal set

    fun clearPdfRegionSel() {
        pdfRegionSel = null
    }

    fun onPdfLassoRegion(page: Int, rect: RectF, screenBounds: RectF, outline: List<Pair<Float, Float>>?) {
        val p = pages.getOrNull(page) ?: return
        pdfRegionSel = PdfRegionSelection(page, RectF(rect), RectF(screenBounds), outline, "")
        if (p.pdfPage >= 0 && isPdf) {
            viewModelScope.launch {
                val idx = textIndex() ?: return@launch
                val extracted = withContext(Dispatchers.Default) {
                    extractPdfTextInRect(p.pdfPage, rect)
                }
                if (pdfRegionSel?.page == page && pdfRegionSel?.rect == rect) {
                    pdfRegionSel = pdfRegionSel?.copy(extractedText = extracted)
                }
            }
        }
    }

    private suspend fun extractPdfTextInRect(pdfPage: Int, rect: RectF): String {
        val idx = pageTextIdx[pdfPage] ?: textIndex() ?: return ""
        val full = idx.pageText(pdfPage)
        if (full.isBlank()) return ""
        val out = StringBuilder()
        var lastWasSpace = false
        for (i in full.indices) {
            val box = idx.rects(pdfPage, i..i).firstOrNull()
            val ch = full[i]
            if (box != null) {
                if (rect.contains(box.centerX(), box.centerY())) {
                    out.append(ch)
                    lastWasSpace = false
                }
            } else if ((ch == ' ' || ch == '\n') && out.isNotEmpty() && !lastWasSpace) {
                out.append(ch)
                lastWasSpace = true
            }
        }
        return out.toString().replace(Regex("[ \\t]+"), " ").replace(Regex("\\n{3,}"), "\n\n").trim()
    }

    /** Renders a clipped PDF/page cutout (masked to freehand [outline] if provided). */
    private suspend fun clippedRegionBitmap(
        page: Page,
        rect: RectF,
        outline: List<Pair<Float, Float>>?,
    ): Bitmap? {
        val raw = regionImage(page, rect) ?: return null
        if (outline == null || outline.size < 3) return raw
        return withContext(Dispatchers.Default) {
            val masked = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(masked)
            val sx = raw.width / rect.width().coerceAtLeast(1f)
            val sy = raw.height / rect.height().coerceAtLeast(1f)
            val path = android.graphics.Path().apply {
                outline.forEachIndexed { idx, (px, py) ->
                    val lx = (px - rect.left) * sx
                    val ly = (py - rect.top) * sy
                    if (idx == 0) moveTo(lx, ly) else lineTo(lx, ly)
                }
                close()
            }
            c.save()
            c.clipPath(path)
            c.drawBitmap(raw, 0f, 0f, null)
            c.restore()
            raw.recycle()
            masked
        }
    }

    /** Cuts/lifts a cropped region directly onto the page as a movable ImageItem (and copies to clipboard). */
    fun cutAreaFromPage(
        page: Int,
        rect: RectF,
        outline: List<Pair<Float, Float>>? = null,
        onPlaced: (Int, Long) -> Unit = { _, _ -> },
    ) {
        val p = pages.getOrNull(page) ?: return
        pdfRegionSel = null
        capturingCard = false
        viewModelScope.launch {
            val bmp = clippedRegionBitmap(p, rect, outline) ?: return@launch
            val name = withContext(Dispatchers.IO) {
                val n = "cut_${UUID.randomUUID().toString().take(8)}.png"
                AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), n)) { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 96, out)
                }
                n
            }
            // Mirror cutout PNG to Android system clipboard too so it can be pasted anywhere on the phone.
            mirrorBitmapToSystemClipboard(bmp)
            bmp.recycle()
            val cur = pages.getOrNull(page) ?: return@launch
            val nx = (rect.left + 16f).coerceIn(12f, (cur.width - rect.width() - 12f).coerceAtLeast(12f))
            val ny = (rect.top + 16f).coerceIn(12f, (cur.height - rect.height() - 12f).coerceAtLeast(12f))
            val item = ImageItem(ItemIds.next(), name, nx, ny, rect.width(), rect.height())
            beginEdit(page)
            applyItems(page, cur.items + item)
            ProNotesClipboard.items = listOf(item)
            hasClipboard = true
            ProNotesClipboard.lastInternalCopyMs = System.currentTimeMillis()
            onPlaced(page, item.id)
            say("Cut ready — drag to move or paste anywhere")
        }
    }

    fun cutPdfRegion(onPlaced: (Int, Long) -> Unit = { _, _ -> }) {
        val sel = pdfRegionSel ?: return
        cutAreaFromPage(sel.page, sel.rect, sel.outline, onPlaced)
    }

    fun copyPdfRegionImage() {
        val sel = pdfRegionSel ?: return
        val p = pages.getOrNull(sel.page) ?: return
        pdfRegionSel = null
        viewModelScope.launch {
            val bmp = clippedRegionBitmap(p, sel.rect, sel.outline) ?: return@launch
            val name = withContext(Dispatchers.IO) {
                val n = "clip_${UUID.randomUUID().toString().take(8)}.png"
                AtomicFiles.writeBytesAtomic(File(repo.noteDir(noteId), n)) { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 96, out)
                }
                n
            }
            mirrorBitmapToSystemClipboard(bmp)
            bmp.recycle()
            ProNotesClipboard.items = listOf(ImageItem(ItemIds.next(), name, sel.rect.left, sel.rect.top, sel.rect.width(), sel.rect.height()))
            hasClipboard = true
            ProNotesClipboard.lastInternalCopyMs = System.currentTimeMillis()
            say("PDF cutout copied to clipboard")
        }
    }

    fun copyPdfRegionText() {
        val sel = pdfRegionSel ?: return
        val txt = sel.extractedText.trim()
        pdfRegionSel = null
        if (txt.isEmpty()) {
            say("No selectable PDF text in this area")
            return
        }
        runCatching {
            val cm = sysClipboard
            if (cm != null) {
                suppressNextSystemClipEvent = true
                cm.setPrimaryClip(android.content.ClipData.newPlainText("PDF Text", txt))
                ProNotesClipboard.lastMirroredSystemClipTimestamp = cm.primaryClipDescription?.timestamp ?: System.currentTimeMillis()
                systemHasClipboard = true
            }
        }
        say("Copied PDF text")
    }

    fun highlightPdfRegion(color: Int) {
        val sel = pdfRegionSel ?: return
        val p = pages.getOrNull(sel.page) ?: return
        pdfRegionSel = null
        val y = sel.rect.centerY()
        val h = sel.rect.height().coerceIn(24f, 180f)
        Brushes.highlightAlpha = (settingsFlow.value.highlighterOpacity.coerceIn(0.3f, 0.9f) * 255).toInt()
        val brush = Brushes.create(Brushes.HIGHLIGHTER, color, h)
        val stroke = InkCodec.strokeFromPoints(
            listOf(sel.rect.left to y, sel.rect.right to y),
            brush,
        )
        beginEdit(sel.page)
        applyItems(sel.page, p.items + InkItem(ItemIds.next(), stroke, familyHint = Brushes.HIGHLIGHTER))
    }

    fun savePdfRegionAsSticker() {
        val sel = pdfRegionSel ?: return
        val p = pages.getOrNull(sel.page) ?: return
        pdfRegionSel = null
        viewModelScope.launch {
            val bmp = clippedRegionBitmap(p, sel.rect, sel.outline) ?: return@launch
            val (saved, didCutout) = withContext(Dispatchers.IO) {
                var cutoutBmp: Bitmap? = null
                try {
                    val (processed, separated) = StickerLibrary.cutoutLassoSticker(bmp)
                    if (processed !== bmp) cutoutBmp = processed
                    val file = StickerLibrary.saveCustomBitmap(getApplication<Application>(), processed)
                    file to separated
                } finally {
                    if (cutoutBmp != null && cutoutBmp !== bmp) cutoutBmp?.recycle()
                    bmp.recycle()
                }
            }
            if (saved != null) {
                say(if (didCutout) "Saved cutout sticker" else "Saved PDF sticker")
            } else {
                say("Could not save sticker")
            }
        }
    }

    private fun mirrorBitmapToSystemClipboard(bmp: Bitmap) {
        val cm = sysClipboard ?: return
        val app = getApplication<Application>()
        runCatching {
            val dir = File(app.cacheDir, "clipboard").apply { mkdirs() }
            val out = File(dir, "pronotes_clip.png")
            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            val uri = androidx.core.content.FileProvider.getUriForFile(app, app.packageName + ".files", out)
            suppressNextSystemClipEvent = true
            cm.setPrimaryClip(android.content.ClipData.newUri(app.contentResolver, "Pro Notes Cutout", uri))
            ProNotesClipboard.lastMirroredSystemClipTimestamp = cm.primaryClipDescription?.timestamp ?: System.currentTimeMillis()
            systemHasClipboard = true
        }
    }

    /** Text of single PDF pages, read on demand so long-press works at once even on huge PDFs. */
    internal val pageTextIdx = java.util.concurrent.ConcurrentHashMap<Int, PdfTextIndex>()
    internal var pageTextJob: Job? = null

    /** Page index currently being narrated by Read Aloud (for on-screen line animation). */
    var readAloudPage by mutableStateOf(-1)

    private fun pageHandwritingInkItems(p: Page): List<InkItem> {
        val convertedBoxes = p.items.filterIsInstance<WriteBoxItem>().filter { it.convertedText.isNotBlank() }
        val hiddenStickyInkIds = p.items.asSequence()
            .filterIsInstance<StickyItem>()
            .filter { it.collapsed && it.attachedIds.isNotEmpty() }
            .flatMap { it.attachedIds.asSequence() }
            .toHashSet()
        return p.items.filterIsInstance<InkItem>().filter { ink ->
            if (ink.isHighlighter) return@filter false
            if (ink.id in hiddenStickyInkIds) return@filter false
            val cx = ink.bounds.centerX()
            val cy = ink.bounds.centerY()
            if (convertedBoxes.any { it.bounds.contains(cx, cy) }) return@filter false
            true
        }
    }

    private fun pageHandwritingFingerprint(p: Page, inkItems: List<InkItem>, lang: String): String =
        "${p.id}:$lang:${inkItems.size}:${inkItems.fold(0L) { acc, it -> acc * 31L + it.id }}"

    private suspend fun recognizePageHandwritingLines(p: Page, lang: String): List<CachedHandwritingLine> {
        val inkItems = pageHandwritingInkItems(p)
        if (inkItems.isEmpty()) return emptyList()
        val fp = pageHandwritingFingerprint(p, inkItems, lang)
        handwritingSearchCache[fp]?.let { return it }
        return withContext(Dispatchers.Default) {
            runCatching { HandwritingRecognizer.ensureModelReady(lang) }
            val recognized = ArrayList<CachedHandwritingLine>()
            for (lineStrokes in handwritingLines(inkItems)) {
                if (lineStrokes.isEmpty()) continue
                val union = RectF(lineStrokes.first().bounds).apply {
                    lineStrokes.drop(1).forEach { union(it.bounds) }
                }
                val timed = extractTimedStrokes(lineStrokes)
                val res = runCatching {
                    HandwritingRecognizer.recognize(
                        strokes = timed,
                        writingWidth = union.width().coerceAtLeast(64f),
                        writingHeight = union.height().coerceAtLeast(48f),
                        languageTag = lang,
                        allowFallback = true,
                    )
                }.getOrNull()
                val primary = res?.text?.trim().orEmpty()
                val cands = res?.candidates.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5)
                if (primary.isEmpty() && cands.isEmpty()) continue

                val clusters = handwritingWordClusters(lineStrokes)
                val clusterRects = clusters.map { cluster ->
                    RectF(cluster.first().bounds).apply { cluster.drop(1).forEach { union(it.bounds) } }
                }
                val words = primary.split(Regex("\\s+")).filter { it.isNotEmpty() }
                val wordBoxes = ArrayList<Pair<RectF, String>>()
                if (words.isNotEmpty() && clusterRects.isNotEmpty()) {
                    if (words.size == clusterRects.size) {
                        for (k in words.indices) wordBoxes += clusterRects[k] to words[k]
                    } else {
                        val totalChars = words.sumOf { it.length }.coerceAtLeast(1).toFloat()
                        var cursor = union.left
                        val lineW = union.width().coerceAtLeast(1f)
                        for (w in words) {
                            val segW = lineW * (w.length / totalChars)
                            val box = RectF(cursor, union.top, (cursor + segW).coerceAtMost(union.right), union.bottom)
                            val snapped = clusterRects.firstOrNull { RectF.intersects(it, box) } ?: box
                            wordBoxes += snapped to w
                            cursor += segW
                        }
                    }
                }
                recognized += CachedHandwritingLine(
                    bounds = union,
                    primaryText = primary.ifEmpty { cands.first() },
                    allCandidates = (listOf(primary) + cands).filter { it.isNotEmpty() }.distinct(),
                    wordBoxes = wordBoxes,
                )
            }
            val sorted = recognized.sortedBy { it.bounds.top }
            if (handwritingSearchCache.size > 96) handwritingSearchCache.clear()
            handwritingSearchCache[fp] = sorted
            sorted
        }
    }

    private fun normalizeSpeechMatch(s: String): String =
        s.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    /** Returns exact page-coordinate line rectangles for the currently spoken Read Aloud sentence (PDF, handwritten lines, or text items). */
    fun readAloudLineRects(pageIdx: Int, sentence: String): List<RectF> {
        val p = pages.getOrNull(pageIdx) ?: return emptyList()
        if (sentence.isBlank()) return emptyList()

        // 1) Native PDF line rectangles when reading a PDF page
        if (p.pdfPage >= 0) {
            val idx = pageTextIdx[p.pdfPage] ?: pdfIndex
            if (idx != null) {
                val raw = idx.sentenceLineRects(p.pdfPage, sentence)
                if (raw.isNotEmpty()) {
                    return if (p.extLeft != 0f || p.extTop != 0f) {
                        raw.map { RectF(it).apply { offset(p.extLeft, p.extTop) } }
                    } else {
                        raw
                    }
                }
            }
        }

        val targetNorm = normalizeSpeechMatch(sentence)
        if (targetNorm.isBlank()) return emptyList()
        val targetTokens = targetNorm.split(' ').filter { it.length >= 2 }.toSet()

        // 2) Cached handwritten lines on the page (real-time animated canvas highlight over ink!)
        val lang = settingsFlow.value.toolDefaults.handwritingLanguage
        val inkItems = pageHandwritingInkItems(p)
        if (inkItems.isNotEmpty()) {
            val fp = pageHandwritingFingerprint(p, inkItems, lang)
            val cachedLines = handwritingSearchCache[fp]
            if (!cachedLines.isNullOrEmpty()) {
                val autoSpell = settingsFlow.value.toolDefaults.autoSpellCheck
                val scored = cachedLines.mapNotNull { line ->
                    val texts = buildList {
                        add(line.primaryText)
                        if (autoSpell) add(AutoSpellChecker.autoCorrect(line.primaryText, lang))
                        addAll(line.allCandidates)
                    }
                    var best = 0f
                    for (t in texts) {
                        val norm = normalizeSpeechMatch(t)
                        if (norm.isBlank()) continue
                        if (norm == targetNorm) {
                            best = 1.0f
                            break
                        }
                        if (norm.contains(targetNorm) || targetNorm.contains(norm)) {
                            val ratio = (minOf(norm.length, targetNorm.length).toFloat() / maxOf(norm.length, targetNorm.length).coerceAtLeast(1))
                            best = maxOf(best, 0.72f + 0.25f * ratio)
                        } else if (targetTokens.isNotEmpty()) {
                            val lineTokens = norm.split(' ').filter { it.length >= 2 }.toSet()
                            if (lineTokens.isNotEmpty()) {
                                val overlap = targetTokens.count { it in lineTokens }
                                val cov = overlap.toFloat() / minOf(targetTokens.size, lineTokens.size).coerceAtLeast(1)
                                if (cov >= 0.5f) best = maxOf(best, cov * 0.85f)
                            }
                        }
                    }
                    if (best >= 0.45f) line to best else null
                }
                if (scored.isNotEmpty()) {
                    val topScore = scored.maxOf { it.second }
                    return scored
                        .filter { it.second >= (topScore - 0.12f).coerceAtLeast(0.45f) }
                        .sortedBy { it.first.bounds.top }
                        .map { (line, _) -> RectF(line.bounds).apply { inset(-8f, -5f) } }
                }
            }
        }

        // 3) Fallback to typed TextItems / converted WriteBoxItems matching this sentence
        val itemHits = p.items.mapNotNull { item ->
            val rawText = when (item) {
                is TextItem -> stripInlineBoldMarkers(item.text)
                is WriteBoxItem -> item.convertedText
                is StickyItem -> listOf(item.title, item.allText()).filter { it.isNotBlank() }.joinToString(" ")
                else -> ""
            }
            val norm = normalizeSpeechMatch(rawText)
            if (norm.isNotBlank() && (norm.contains(targetNorm) || targetNorm.contains(norm))) {
                RectF(item.bounds).apply { inset(-6f, -4f) }
            } else null
        }
        return itemHits
    }

    /** Returns exact per-character + line bounds for letter-by-letter Read Aloud highlighting. */
    fun readAloudLetterTrack(pageIdx: Int, sentence: String): ReadAloudLetterTrack? {
        val p = pages.getOrNull(pageIdx) ?: return null
        if (sentence.isBlank()) return null

        // 1) Native PDF glyph boxes
        if (p.pdfPage >= 0) {
            val idx = pageTextIdx[p.pdfPage] ?: pdfIndex
            if (idx != null) {
                val track = idx.sentenceLetterTrack(p.pdfPage, sentence)
                if (track != null) {
                    return if (p.extLeft != 0f || p.extTop != 0f) {
                        ReadAloudLetterTrack(
                            charRects = track.charRects.map { r -> r?.let { RectF(it).apply { offset(p.extLeft, p.extTop) } } },
                            lineRects = track.lineRects.map { r -> RectF(r).apply { offset(p.extLeft, p.extTop) } },
                        )
                    } else {
                        track
                    }
                }
            }
        }

        val targetNorm = normalizeSpeechMatch(sentence)
        if (targetNorm.isBlank()) return null
        val targetTokens = targetNorm.split(' ').filter { it.length >= 2 }.toSet()

        // 2) Handwritten ink lines using recognized word-cluster bounding boxes
        val lang = settingsFlow.value.toolDefaults.handwritingLanguage
        val inkItems = pageHandwritingInkItems(p)
        if (inkItems.isNotEmpty()) {
            val fp = pageHandwritingFingerprint(p, inkItems, lang)
            val cachedLines = handwritingSearchCache[fp]
            if (!cachedLines.isNullOrEmpty()) {
                val autoSpell = settingsFlow.value.toolDefaults.autoSpellCheck
                val matched = cachedLines.mapNotNull { line ->
                    val texts = buildList {
                        add(line.primaryText)
                        if (autoSpell) add(AutoSpellChecker.autoCorrect(line.primaryText, lang))
                        addAll(line.allCandidates)
                    }
                    var best = 0f
                    for (t in texts) {
                        val norm = normalizeSpeechMatch(t)
                        if (norm.isBlank()) continue
                        if (norm == targetNorm) {
                            best = 1.0f
                            break
                        }
                        if (norm.contains(targetNorm) || targetNorm.contains(norm)) {
                            val ratio = minOf(norm.length, targetNorm.length).toFloat() / maxOf(norm.length, targetNorm.length).coerceAtLeast(1)
                            best = maxOf(best, 0.72f + 0.25f * ratio)
                        } else if (targetTokens.isNotEmpty()) {
                            val lineTokens = norm.split(' ').filter { it.length >= 2 }.toSet()
                            if (lineTokens.isNotEmpty()) {
                                val overlap = targetTokens.count { it in lineTokens }
                                val cov = overlap.toFloat() / minOf(targetTokens.size, lineTokens.size).coerceAtLeast(1)
                                if (cov >= 0.5f) best = maxOf(best, cov * 0.85f)
                            }
                        }
                    }
                    if (best >= 0.45f) line to best else null
                }
                if (matched.isNotEmpty()) {
                    val topScore = matched.maxOf { it.second }
                    val lines = matched
                        .filter { it.second >= (topScore - 0.12f).coerceAtLeast(0.45f) }
                        .sortedBy { it.first.bounds.top }
                        .map { it.first }
                    val wordEntries = lines.flatMap { it.wordBoxes }
                    val lineRects = lines.map { RectF(it.bounds).apply { inset(-6f, -4f) } }
                    if (wordEntries.isNotEmpty()) {
                        val charRects = MutableList<RectF?>(sentence.length) { null }
                        val tokens = Regex("\\S+").findAll(sentence).toList()
                        tokens.forEachIndexed { tIdx, match ->
                            val wb = wordEntries.getOrNull(
                                ((tIdx.toFloat() / tokens.size.coerceAtLeast(1)) * wordEntries.size)
                                    .toInt()
                                    .coerceIn(0, wordEntries.lastIndex),
                            )?.first ?: return@forEachIndexed
                            val len = match.value.length.coerceAtLeast(1)
                            val charW = (wb.width() / len.toFloat()).coerceAtLeast(2f)
                            for (k in 0 until len) {
                                val ci = match.range.first + k
                                if (ci in charRects.indices) {
                                    val cl = wb.left + charW * k
                                    val cr = (cl + charW).coerceAtMost(wb.right)
                                    charRects[ci] = RectF(cl, wb.top, cr, wb.bottom)
                                }
                            }
                        }
                        return ReadAloudLetterTrack(charRects = charRects, lineRects = lineRects)
                    }
                    if (lineRects.isNotEmpty()) {
                        val band = lineRects.first()
                        val charRects = subdivideCharsAcrossLine(sentence, band)
                        return ReadAloudLetterTrack(charRects = charRects, lineRects = lineRects)
                    }
                }
            }
        }

        // 3) Typed TextItems with real line-by-line glyph layout matching PageRenderer
        val textMatch = p.items.filterIsInstance<TextItem>().firstOrNull { item ->
            val clean = stripInlineBoldMarkers(item.text)
            val norm = normalizeSpeechMatch(clean)
            norm.isNotBlank() && (norm.contains(targetNorm) || targetNorm.contains(norm))
        }
        if (textMatch != null) {
            buildTextItemReadAloudTrack(textMatch, sentence)?.let { return it }
        }

        // 4) Fallback to WriteBoxItems / Stickies / general items
        val lineRects = readAloudLineRects(pageIdx, sentence)
        if (lineRects.isEmpty()) return null
        return ReadAloudLetterTrack(
            charRects = subdivideCharsAcrossLine(sentence, lineRects.first()),
            lineRects = lineRects,
        )
    }

    private fun buildTextItemReadAloudTrack(item: TextItem, sentence: String): ReadAloudLetterTrack? {
        val cleanFull = stripInlineBoldMarkers(item.text)
        if (cleanFull.isBlank()) return null

        val tp = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        applyTextStyle(tp, item.size, item.style)
        val rawLines = cleanFull.split('\n')
        val lineWidths = FloatArray(rawLines.size) { idx ->
            if (rawLines[idx].isEmpty()) 0f else tp.measureText(rawLines[idx])
        }
        val b = item.raw
        val lh = item.size * 1.3f

        // Locate sentence range inside cleanFull
        val trimmedSent = sentence.trim()
        val matchStart = cleanFull.indexOf(trimmedSent, ignoreCase = true).takeIf { it >= 0 } ?: run {
            val words = normalizeSpeechMatch(trimmedSent).split(' ').filter { it.length >= 2 }
            val probe = words.take(3).joinToString(" ")
            if (probe.isNotBlank()) cleanFull.indexOf(probe, ignoreCase = true).coerceAtLeast(0) else 0
        }
        val matchEnd = (matchStart + trimmedSent.length).coerceIn(matchStart, cleanFull.length)

        // Build per-character RectF across full text lines
        val fullCharRects = arrayOfNulls<RectF?>(cleanFull.length)
        val usedLineRects = ArrayList<RectF>(rawLines.size)
        var globalIdx = 0
        for (li in rawLines.indices) {
            val lineText = rawLines[li]
            val w = lineWidths[li]
            val startX = when (item.style.align) {
                TextAlign.LEFT -> b.left
                TextAlign.CENTER -> b.left + (b.width() - w) / 2f
                TextAlign.RIGHT -> b.right - w
            }
            val baselineY = item.y + item.size + li * lh
            val lineTop = baselineY - item.size * 0.94f
            val lineBottom = baselineY + item.size * 0.24f

            var lineHasMatch = false
            var minMatchX = Float.MAX_VALUE
            var maxMatchX = -Float.MAX_VALUE
            var runX = startX
            for (ci in lineText.indices) {
                val gIdx = globalIdx + ci
                val cw = tp.measureText(lineText, ci, ci + 1).coerceAtLeast(1.5f)
                if (!lineText[ci].isWhitespace()) {
                    fullCharRects[gIdx] = RectF(runX, lineTop, runX + cw, lineBottom)
                }
                if (gIdx in matchStart until matchEnd) {
                    lineHasMatch = true
                    minMatchX = minOf(minMatchX, runX)
                    maxMatchX = maxOf(maxMatchX, runX + cw)
                }
                runX += cw
            }
            if (lineHasMatch && maxMatchX > minMatchX) {
                usedLineRects += RectF(minMatchX, lineTop, maxMatchX, lineBottom)
            }
            globalIdx += lineText.length + 1 // +1 for '\n'
        }

        if (usedLineRects.isEmpty()) return null
        val charRects = MutableList<RectF?>(sentence.length) { null }
        val sentTrimOffset = sentence.indexOf(trimmedSent).coerceAtLeast(0)
        for (k in trimmedSent.indices) {
            val sIdx = sentTrimOffset + k
            val srcIdx = (matchStart + k).coerceIn(0, fullCharRects.lastIndex.coerceAtLeast(0))
            if (sIdx in charRects.indices && !trimmedSent[k].isWhitespace()) {
                charRects[sIdx] = fullCharRects.getOrNull(srcIdx)?.let { RectF(it) }
            }
        }
        return ReadAloudLetterTrack(charRects = charRects, lineRects = usedLineRects)
    }

    private fun subdivideCharsAcrossLine(sentence: String, line: RectF): List<RectF?> {
        val len = sentence.length.coerceAtLeast(1)
        val charW = (line.width() / len.toFloat()).coerceAtLeast(2f)
        return List(sentence.length) { idx ->
            if (sentence[idx].isWhitespace()) {
                null
            } else {
                val cl = line.left + charW * idx
                val cr = (cl + charW).coerceAtMost(line.right)
                RectF(cl, line.top, cr, line.bottom)
            }
        }
    }

    // --------------------------------------------------------------- collab & reader helpers

    fun noteDirFile(): File = repo.noteDir(noteId)

    fun extractPageSummaryText(pageIdx: Int): String {
        val p = pages.getOrNull(pageIdx) ?: return ""
        return p.items.mapNotNull { item ->
            when (item) {
                is TextItem -> stripInlineBoldMarkers(item.text)
                is StickyItem -> listOf(item.title, item.allText()).filter { it.isNotBlank() }.joinToString(": ")
                is WebLinkItem -> listOf(item.title, item.url, item.note).filter { it.isNotBlank() }.joinToString(" · ")
                is TableItem -> item.cells.filter { it.isNotBlank() }.joinToString(" | ")
                is DiagramItem -> (listOf(item.title) + item.labels).filter { it.isNotBlank() }.joinToString(" · ")
                is MindNodeItem -> listOf(item.tag, item.label, item.notes).filter { it.isNotBlank() }.joinToString(" — ")
                else -> null
            }
        }.joinToString("\n").trim()
    }

    /** Extracts complete readable text for Read Aloud (PDF text + handwritten ink lines + typed text + stickies + write boxes + tables + diagrams + voice transcripts). */
    suspend fun extractPageSpeechText(pageIdx: Int): String {
        val p = pages.getOrNull(pageIdx) ?: return ""
        val parts = ArrayList<String>()
        if (isPdf && p.pdfPage >= 0) {
            val idx = pageTextIdx[p.pdfPage] ?: pdfIndex ?: withContext(Dispatchers.IO) {
                runCatching {
                    PdfTextIndex.build(getApplication(), repo.pdfFile(noteId), setOf(p.pdfPage)) { p.baseWidth }
                }.getOrNull()
            }
            if (idx != null && idx !== pdfIndex) {
                if (pageTextIdx.size >= 8) pageTextIdx.keys.firstOrNull()?.let { pageTextIdx.remove(it) }
                pageTextIdx[p.pdfPage] = idx
            }
            val pdfBody = idx?.pageText(p.pdfPage)?.trim().orEmpty()
            if (pdfBody.isNotBlank()) parts += pdfBody
        }

        // Collect all canvas blocks with their vertical position so typed notes & handwriting read in natural visual order
        val positionedBlocks = ArrayList<Pair<Float, String>>()
        p.items.forEach { item ->
            val blockText = when (item) {
                is TextItem -> stripInlineBoldMarkers(item.text).trim()
                is StickyItem -> listOf(item.title, item.allText()).filter { it.isNotBlank() }.joinToString(". ").trim()
                is WriteBoxItem -> item.convertedText.trim()
                is TableItem -> item.cells.filter { it.isNotBlank() }.joinToString(", ").trim()
                else -> ""
            }
            if (blockText.isNotBlank()) {
                positionedBlocks += item.bounds.top to blockText
            }
        }

        // Recognize handwritten ink lines on this page using on-device HandwritingRecognizer & shared cache
        val toolOpts = settingsFlow.value.toolDefaults
        val hwLines = recognizePageHandwritingLines(p, toolOpts.handwritingLanguage)
        for (line in hwLines) {
            val rawLine = line.primaryText.replace(Regex("\\s+"), " ").trim()
            if (rawLine.none { it.isLetterOrDigit() }) continue
            val cleaned = if (toolOpts.autoSpellCheck) {
                AutoSpellChecker.autoCorrect(rawLine, toolOpts.handwritingLanguage).trim()
            } else {
                rawLine
            }
            if (cleaned.any { it.isLetterOrDigit() }) {
                positionedBlocks += line.bounds.top to cleaned
            }
        }

        positionedBlocks
            .sortedBy { it.first }
            .forEach { (_, text) -> parts += text }

        val pageMemos = voiceMemos.filter { it.pageIndex == pageIdx || it.segments.any { s -> s.pageIndex == pageIdx } }
        pageMemos.forEach { memo ->
            val t = memo.segments.filter { it.pageIndex == pageIdx }.joinToString(" ") { it.text }.ifBlank { memo.transcript }
            if (t.isNotBlank()) parts += t
        }
        return parts.joinToString("\n").trim()
    }

    // --------------------------------------------------------------- voice memos while writing

    fun startVoiceRecording(): Boolean {
        val file = voiceStore.audioFile(voiceStore.newAudioFileName())
        val lang = settingsFlow.value.toolDefaults.handwritingLanguage
        val ok = voiceRecorder.start(
            destFile = file,
            pageIndex = pageIndex,
            languageTag = lang,
            activePageProvider = { pageIndex },
        )
        if (!ok) {
            val err = voiceRecorder.state.value.error
            if (err.isNotBlank()) say(err)
        }
        return ok
    }

    fun toggleVoiceRecordingPause() = voiceRecorder.togglePause()

    fun bookmarkVoiceRecording() {
        voiceRecorder.addBookmark(pageIndex, "Page ${pageIndex + 1}")
        say("Voice bookmark added on Page ${pageIndex + 1}")
    }

    var activeReplayMemoId by mutableStateOf<String?>(null)
    val activeReplayMemo: VoiceMemoDoc?
        get() = activeReplayMemoId?.let { id -> voiceMemos.firstOrNull { it.id == id } }

    fun startAudioReplay(memo: VoiceMemoDoc) {
        val file = voiceStore.audioFile(memo.fileName)
        if (!file.exists()) {
            say("Recording audio file is missing")
            return
        }
        activeReplayMemoId = memo.id
        val firstPage = memo.replayEvents.firstOrNull()?.pageIndex ?: memo.pageIndex
        if (firstPage in pages.indices && firstPage != pageIndex) {
            goToPage(firstPage)
        }
        val st = voicePlayer.state.value
        if (st.playingMemoId == memo.id && st.isPlaying) {
            voicePlayer.seekTo(0L)
        } else {
            if (st.playingMemoId == memo.id) voicePlayer.stop()
            voicePlayer.toggle(memo.id, file)
        }
    }

    fun restartAudioReplay() {
        val memo = activeReplayMemo ?: return
        val file = voiceStore.audioFile(memo.fileName)
        if (!file.exists()) return
        val firstPage = memo.replayEvents.firstOrNull()?.pageIndex ?: memo.pageIndex
        if (firstPage in pages.indices && firstPage != pageIndex) goToPage(firstPage)
        val st = voicePlayer.state.value
        if (st.playingMemoId == memo.id) {
            voicePlayer.seekTo(0L)
            if (!st.isPlaying) voicePlayer.toggle(memo.id, file)
        } else {
            voicePlayer.toggle(memo.id, file)
        }
    }

    fun stopAudioReplay() {
        activeReplayMemoId = null
        voicePlayer.stop()
    }

    fun stopVoiceRecordingAndSave(customTitle: String = "", startReplayAfter: Boolean = false) {
        val memo = voiceRecorder.stopAndBuildMemo(customTitle)
        if (memo == null) {
            say("No audio recorded")
            return
        }
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { voiceStore.addOrUpdate(memo) }
            voiceMemos = updated
            if (startReplayAfter) {
                startAudioReplay(memo)
            } else if (memo.replayEvents.isNotEmpty()) {
                say("Saved with ${memo.replayEvents.size} synced strokes", "Replay") {
                    startAudioReplay(memo)
                }
            } else if (memo.transcript.isNotBlank()) {
                say("Voice memo saved with transcript", "Insert") {
                    insertVoiceTranscriptToPage(memo.transcript, asSticky = false)
                }
            } else {
                say("Voice memo saved (${formatDurationMs(memo.durationMs)})", "Listen") {
                    startAudioReplay(memo)
                }
            }
        }
    }

    fun cancelVoiceRecording() {
        voiceRecorder.cancel()
        say("Recording discarded")
    }

    fun deleteVoiceMemo(memoId: String) {
        if (activeReplayMemoId == memoId) activeReplayMemoId = null
        if (voicePlayer.state.value.playingMemoId == memoId) voicePlayer.stop()
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { voiceStore.delete(memoId) }
            voiceMemos = updated
        }
    }

    fun toggleVoicePlayback(memo: VoiceMemoDoc) {
        voicePlayer.toggle(memo.id, voiceStore.audioFile(memo.fileName))
    }

    fun seekVoicePlayback(positionMs: Long) = voicePlayer.seekTo(positionMs)

    fun setVoicePlaybackSpeed(speed: Float) = voicePlayer.setSpeed(speed)

    fun transcribeVoiceMemo(memo: VoiceMemoDoc) {
        val file = voiceStore.audioFile(memo.fileName)
        val lang = settingsFlow.value.toolDefaults.handwritingLanguage
        voiceTranscriber.transcribe(memo, file, lang) { text, segs ->
            viewModelScope.launch {
                val nextTitle = if (memo.title.startsWith("Voice Note")) {
                    text.split(Regex("\\s+")).take(6).joinToString(" ").take(42).ifBlank { memo.title }
                } else memo.title
                val updatedMemo = memo.copy(
                    title = nextTitle,
                    transcript = text,
                    segments = if (segs.isNotEmpty()) segs else memo.segments,
                )
                val all = withContext(Dispatchers.IO) { voiceStore.addOrUpdate(updatedMemo) }
                voiceMemos = all
                say("Memo transcribed to text")
            }
        }
    }

    fun cancelVoiceTranscription() = voiceTranscriber.cancel()

    fun updateVoiceMemoTranscript(memoId: String, newTranscript: String) {
        val target = voiceMemos.firstOrNull { it.id == memoId } ?: return
        val clean = newTranscript.trim()
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) {
                voiceStore.addOrUpdate(target.copy(transcript = clean))
            }
            voiceMemos = all
            say("Transcript updated")
        }
    }

    fun cleanVoiceMemoTranscript(memoId: String) {
        val target = voiceMemos.firstOrNull { it.id == memoId } ?: return
        val cleaned = TranscriptFormatter.clean(target.transcript, removeFillers = true)
        if (cleaned.isBlank()) return
        updateVoiceMemoTranscript(memoId, cleaned)
    }

    fun insertVoiceTranscriptToPage(text: String, asSticky: Boolean = false) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val idx = pageIndex
        val p = pages.getOrNull(idx) ?: return
        beginEdit(idx)
        if (asSticky) {
            val w = 500f
            val h = 440f
            val sx = (p.width * 0.5f - w * 0.5f).coerceAtLeast(24f)
            val sy = (p.height * 0.25f).coerceAtLeast(36f)
            val stickyPages = StickyPagination.paginateText(clean, w, h, 20f, "SANS")
            val sticky = StickyItem(
                id = ItemIds.next(),
                x = sx,
                y = sy,
                w = w,
                h = h,
                color = stickyColor,
                text = stickyPages.firstOrNull().orEmpty(),
                fontSize = 20f,
                title = "Voice Transcript",
                pages = stickyPages,
                currentPage = 0,
            )
            applyItems(idx, p.items + sticky)
            say("Inserted transcript as ${stickyPages.size}-page sticky note")
        } else {
            applyItems(idx, p.items + TextItem(ItemIds.next(), clean.take(3600), 72f, 96f, 24f, penStyle.color))
            say("Transcript added to Page ${idx + 1}")
        }
    }

    fun insertTextToPage(text: String) {
        val clean = text.trim().take(2400)
        if (clean.isBlank()) return
        val idx = pageIndex
        val p = pages.getOrNull(idx) ?: return
        beginEdit(idx)
        applyItems(idx, p.items + TextItem(ItemIds.next(), clean, 72f, 96f, 26f, penStyle.color))
        say("Inserted onto page ${idx + 1}")
    }

    // --------------------------------------------------------------- save

    internal fun scheduleSave() {
        if (loadFailed || !loaded) return
        saveJob?.cancel()
        val debounceMs = store.settings.value.performanceMode.autosaveMs
        saveJob = viewModelScope.launch {
            delay(debounceMs)
            if (loadFailed || !loaded) return@launch
            val snapshot = pagesForSave()
            if (snapshot.isEmpty()) return@launch
            val dirtySnap = synchronized(dirtyPageIds) { HashSet(dirtyPageIds) }
            val structSnap = structureDirty
            try {
                repo.savePages(
                    id = noteId,
                    pages = snapshot,
                    dirtyPageIds = dirtySnap,
                    structureChanged = structSnap,
                    writeFullSnapshot = false,
                )
                synchronized(dirtyPageIds) { dirtyPageIds.removeAll(dirtySnap) }
                if (structSnap) structureDirty = false
            } catch (failure: Throwable) {
                if (failure is kotlinx.coroutines.CancellationException) throw failure
                say("Could not save changes. Your edits are still open. Please free some storage or memory and try again.")
            }
        }
    }

    private fun toolPreferences() = listOf(
        (toolBeforeCircle ?: _tool).name, penType.name, "${penStyle.color},${penStyle.size}", "${highlighterStyle.color},${highlighterStyle.size}",
        "${shapeStyle.color},${shapeStyle.size}", shapeKind.name, eraserSize, tapeColor, stickyColor,
        textColor ?: "", eraserCustomDp ?: "", textSize, shapeDashed, shapeFillOn, shapeFillColor, tapeFreehand, tapePattern,
        penStyle.sizes.joinToString(","), highlighterStyle.sizes.joinToString(","), shapeStyle.sizes.joinToString(","), textStyle.font.name,
        textStyle.bold, textStyle.italic, textStyle.underline, textStyle.gradient ?: "", textStyle.align.name, webLinkColor, mindColor,
        "${crayonStyle.color},${crayonStyle.size}",
    ).joinToString("|")

    fun saveNow() {
        store.setPref("tools_$noteId", toolPreferences())
        if (!loaded || loadFailed) return
        saveJob?.cancel()
        val snapshot = pagesForSave()
        if (snapshot.isEmpty()) return
        val dirtySnap = synchronized(dirtyPageIds) {
            HashSet(dirtyPageIds).also { dirtyPageIds.clear() }
        }
        val structSnap = structureDirty
        structureDirty = false
        repo.appScope.launch {
            try {
                repo.savePages(
                    id = noteId,
                    pages = snapshot,
                    dirtyPageIds = dirtySnap,
                    structureChanged = structSnap,
                    writeFullSnapshot = false,
                )
            } catch (failure: Throwable) {
                synchronized(dirtyPageIds) { dirtyPageIds.addAll(dirtySnap) }
                structureDirty = true
                if (failure is kotlinx.coroutines.CancellationException) throw failure
                withContext(Dispatchers.Main) {
                    say("Could not save changes. Please free some storage or memory and try again.")
                }
            }
        }
    }

    suspend fun exportPdf(out: OutputStream) {
        activeLoaderLabel = "Exporting PDF…"
        try {
            repo.exportPdf(noteId, pagesForSave(), out)
        } finally {
            if (activeLoaderLabel == "Exporting PDF…") activeLoaderLabel = ""
        }
    }

    var activeWriteBoxId by mutableStateOf<Long?>(null)
    var activeWriteBoxPage by mutableStateOf(0)
    var keyboardMode by mutableStateOf(false)
    var onRequestCommitText: (() -> Unit)? = null

    override fun onCleared() {
        runCatching { sysClipboard?.removePrimaryClipChangedListener(systemClipListener) }
        voiceRecorder.cancel()
        voiceTranscriber.cancel()
        voicePlayer.stop()
        if (saveJob?.isActive == true || synchronized(dirtyPageIds) { dirtyPageIds.isNotEmpty() } || structureDirty) {
            saveNow()
        }
        pdf?.close()
        thumbPdfInstance?.close()
        detailPdfInstance?.close()
        super.onCleared()
    }
}

/** One end of an ink link: badge on [page] at (x, y); tapping it goes to [toPage] at (tx, ty). */
data class LinkEnd(
    val id: String, val page: Int, val x: Float, val y: Float, val toPage: Int, val tx: Float, val ty: Float,
    /** Linked content box (page space): tap inside to follow. */
    val box: RectF? = null,
    /** Website, when the link leaves the notebook. */
    val url: String? = null,
)

