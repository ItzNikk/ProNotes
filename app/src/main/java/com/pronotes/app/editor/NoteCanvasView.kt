package com.pronotes.app.editor

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.text.TextPaint
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.OverScroller
import androidx.ink.authoring.InProgressStrokeId
import androidx.ink.authoring.InProgressStrokesFinishedListener
import androidx.ink.authoring.InProgressStrokesView
import androidx.ink.brush.Brush
import androidx.ink.geometry.AffineTransform
import androidx.ink.geometry.Intersection.intersects
import androidx.ink.geometry.MutableParallelogram
import androidx.ink.geometry.MutableSegment
import androidx.ink.geometry.MutableVec
import androidx.ink.strokes.Stroke
import androidx.input.motionprediction.MotionEventPredictor
import com.pronotes.app.BuildConfig
import com.pronotes.app.R
import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.ScrollDirection
import com.pronotes.app.data.SideButton
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class Tool { PEN, CRAYON, HIGHLIGHTER, ERASER, SHAPE, LASSO, MINDMAP, TEXT, AUTO_TEXT, IMAGE, STICKY, WEBLINK, TAPE, STICKER, LASER, TABLE, DIAGRAM }

enum class TapeMode { STRAIGHT, RECTANGLE, FREEHAND }

/** Per-letter page-coordinate rectangles for subtle letter-by-letter Read Aloud highlighting. */
data class ReadAloudLetterTrack(
    val charRects: List<RectF?>,
    val lineRects: List<RectF>,
)

/** Snapshot of active Read Aloud playback pushed to the canvas for on-screen letter-by-letter animation. */
data class ReadAloudCanvasState(
    val active: Boolean = false,
    val isPlaying: Boolean = false,
    val pageIndex: Int = -1,
    val sentence: String = "",
    val sentenceIndex: Int = 0,
    val totalSentences: Int = 0,
    val wordStart: Int = 0,
    val wordEnd: Int = 0,
    val wordStartedAtMs: Long = 0L,
    val speed: Float = 1.0f,
)

/** Snapshot of active Audio-Synced Ink Replay pushed to the canvas for highlighting written strokes. */
data class ReplayCanvasState(
    val active: Boolean = false,
    val isPlaying: Boolean = false,
    val activeIds: Set<Long> = emptySet(),
    val futureIds: Set<Long> = emptySet(),
)

/** Callbacks from the canvas to the editor state. Page indices refer to the notebook's page list. */
interface CanvasHost {
    fun brush(tool: Tool): Brush
    fun activePenType(): PenType = PenType.FOUNTAIN
    fun shapeKind(): ShapeKind
    fun eraserRadius(): Float
    fun tapeColor(): Int
    fun tapeFreehand(): Boolean
    fun tapeMode(): TapeMode = if (tapeFreehand()) TapeMode.FREEHAND else TapeMode.RECTANGLE
    fun beginEdit(page: Int)
    fun setItems(page: Int, items: List<PageItem>)
    fun commitPageItemsEdit(changes: Map<Int, List<PageItem>>)
    fun onSelectionChanged(page: Int, ids: Set<Long>, screenBounds: RectF?)
    fun onPdfLassoRegion(page: Int, rect: RectF, screenBounds: RectF, outline: List<Pt>?) {}
    fun onTextTap(page: Int, x: Float, y: Float, existing: TextItem?)
    /** Called when Tool.TEXT taps or drags a new inline text box directly on the page. */
    fun onTextBoxPlace(page: Int, x: Float, y: Float, w: Float, h: Float) { onTextTap(page, x, y, null) }
    fun isKeyboardMode(): Boolean = false
    fun onPageTap(page: Int, x: Float, y: Float) {}
    fun onStickyTap(page: Int, x: Float, y: Float, existing: StickyItem?)
    fun onStickyToggleCollapse(page: Int, sticky: StickyItem) {}
    fun onStickyAutoCollapseOutside(page: Int, x: Float, y: Float) {}
    fun onStickyTogglePin(page: Int, sticky: StickyItem) {}
    fun onStickyFlipPage(page: Int, sticky: StickyItem, delta: Int) {}
    fun onStickyJumpNote(page: Int, sticky: StickyItem, delta: Int) {}
    fun stickyNavStatus(stickyId: Long): Pair<Int, Int>? = null
    fun onStickyAddPage(page: Int, sticky: StickyItem) {}
    fun onStickyChecklistToggle(page: Int, sticky: StickyItem, lineIndex: Int) {}
    fun onWebLinkTap(page: Int, x: Float, y: Float, existing: WebLinkItem?) {}
    fun onTableTap(page: Int, item: TableItem, row: Int, col: Int) {}
    fun onTableCheckboxToggle(page: Int, item: TableItem, row: Int, col: Int) {}
    fun onTableToolTap(page: Int, x: Float, y: Float) {}
    fun onDiagramTap(page: Int, item: DiagramItem) {}
    fun onDiagramToolTap(page: Int, x: Float, y: Float) {}
    fun onMindMapTap(page: Int, x: Float, y: Float, existing: MindNodeItem?) {}
    fun onWriteBoxDoubleTap(page: Int, item: WriteBoxItem) {}
    fun onCurrentPage(index: Int)
    fun onPullAddPage()
    /** Adds a page at the end when dragging a selection past the last page, without fighting the drag scroll. */
    fun onAddPageForDrop() { onPullAddPage() }
    fun undo()
    fun redo()
    fun pdfBitmap(page: Page, widthPx: Int, onReady: () -> Unit): Bitmap?
    fun pdfCachedWidth(pdfPage: Int): Int? = null
    fun highlights(page: Int): List<RectF>
    fun activeHighlight(): Pair<Int, RectF>?
    /** Fill colour for new closed shapes, or null for outline only. */
    fun shapeFill(): Int?
    /** A pen loop around content was drawn; show (or hide, with null) the "Select" chip. */
    fun onCircleCandidate(screenBounds: RectF?)
    /** Circle-and-hold made a selection (true) or that selection ended (false). The toolbar shows lasso meanwhile. */
    fun onCircleSelect(active: Boolean) {}
    /** Ink link ends to draw as badges. */
    fun linkEnds(): List<LinkEnd> = emptyList()
    /** A box was dragged for a new flashcard (page space). */
    fun onAreaPicked(page: Int, rect: RectF) {}
    /** The other end of a new ink link was tapped (page space). */
    fun onLinkTarget(page: Int, x: Float, y: Float) {}
    fun onLinkLongPress(id: String) {}
    fun onOpenUrl(url: String) {}
    /** Pattern for new tape ("stripes", "dots", "image:<file>", ...). */
    fun tapePattern(): String = "stripes"
    /** The pen is down (true) or lifted (false): the toolbar fades while you write under it. */
    fun onPenActive(active: Boolean) {}
    /** Sharp viewport render of a zoomed PDF page, if ready. */
    fun pdfDetail(page: Int): EditorViewModel.Detail? = null
    /** (page, visible region in page units, screen px per unit) for zoomed PDF pages. */
    fun requestDetail(wants: List<Triple<Int, RectF, Float>>, onReady: () -> Unit) {}
    /** Long-press on PDF text (page space). Return true when a word was selected. */
    fun onTextPress(page: Int, x: Float, y: Float): Boolean = false
    fun onTextDrag(x: Float, y: Float) {}
    fun onTextEnd(screen: RectF?) {}
    fun onTextClear() {}
    fun textSelection(page: Int): List<RectF> = emptyList()
    fun onEraserLifted()
    fun onZoom(percent: Int?)
    /** Settings for the pen with this input-device name (registers new pens). */
    fun penProfile(deviceName: String): com.pronotes.app.data.PenProfile
    /** Pen button clicked while hovering (no touch). */
    fun onPenButton(doubleClick: Boolean, x: Float, y: Float, deviceName: String, directAction: com.pronotes.app.data.PenAction? = null)
    /** Colour and on-screen size of the hover dot, or null for no dot. */
    fun hoverInk(): Pair<Int, Float>?
    /** Called when user places a new WriteBoxItem on the canvas with Tool.TEXT. */
    fun onPlaceWriteBox(page: Int, x: Float, y: Float, w: Float, h: Float) {}
    /** Called after user pauses writing inside a WriteBoxItem to auto-convert strokes to text. */
    fun onAutoConvertWriteBox(page: Int, boxId: Long) {}
    /** Called when user focuses or taps inside/outside a WriteBoxItem. */
    fun onSelectWriteBox(page: Int, boxId: Long?) {}
    /** Returns page-space line rectangles for the currently spoken Read Aloud sentence (e.g. from PDF text index). */
    fun readAloudLineRects(page: Int, sentence: String): List<RectF> = emptyList()
    /** Returns page-space per-character rectangles + line bounds for letter-by-letter Read Aloud highlight. */
    fun readAloudLetterTrack(page: Int, sentence: String): ReadAloudLetterTrack? = null
    /** Shows a brief non-blocking hint (e.g. 'Shape not recognised'). */
    fun onHint(message: String) {}
    /** Called when scribble-to-erase removed one or more items so an undo snackbar can appear. */
    fun onFreshInk(page: Int, ink: List<InkItem>) {}
    fun onScribbleErased() {}
    /** Quick double-tap gesture on handwritten ink to convert the line/cluster to typed text. */
    fun onQuickConvertInk(page: Int, ids: Set<Long>) {}
    /** Long-press on empty page space (not PDF text and not an existing item): opens Quick Insert. */
    fun onEmptyPageLongPress(page: Int, x: Float, y: Float, screenX: Float, screenY: Float) {}
}

/**
 * The drawing surface: every page of the notebook laid out in one scrollable document,
 * vertically or horizontally. Jetpack Ink's [InProgressStrokesView] renders wet ink with
 * low latency; everything else is drawn by [DocLayer].
 *
 * Input routing:
 *  - stylus tip -> active tool
 *  - stylus eraser end (Wacom, Surface, USI) -> eraser
 *  - stylus side button held (S Pen, Wacom, USI, Lenovo, Xiaomi...) -> side-button action
 *  - fingers -> scroll / fling / pinch-zoom; 2-finger tap = undo, 3-finger tap = redo
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class NoteCanvasView(context: Context, internal val host: CanvasHost) : FrameLayout(context) {

    // The document layer uses density to configure its paints and dash lengths at construction.
    internal val density = resources.displayMetrics.density
    internal val layer = NoteCanvasDocLayer(context, this)
    private val useCompatibleInk = CompatibleInkDevice.needsCompatibleInkPaths
    private val wetInk = InProgressStrokesView(context)
    internal var compatLiveStroke: CompatibleLiveStroke? = null
    private var compatStrokeSeq = 0L
    // Lenovo/Mali-G710 digitizers can report irregular batches that produce visible predicted hooks.
    private val predictor = if (useCompatibleInk) null
        else MotionEventPredictor.newInstance(this)
    internal val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    internal val effectiveTouchSlop: Float
        get() = (touchSlop / settings.touchSensitivity.coerceIn(0.4f, 2.0f)).coerceIn(2f, touchSlop * 2.5f)
    internal val scroller = OverScroller(context, DecelerateInterpolator(1.6f)).apply {
        setFriction(ViewConfiguration.getScrollFriction() * 0.72f)
    }
    internal var pageAnim: ValueAnimator? = null
    internal fun isPageTurning(): Boolean = !scroller.isFinished || (pageAnim?.isRunning == true)
    internal fun stopScrollAnimations() {
        scroller.forceFinished(true)
        pageAnim?.cancel()
        pageAnim = null
    }
    internal var velocity: VelocityTracker? = null

    var activeMindNodeId: Long? = null
        set(value) {
            field = value
            renderer?.activeMindNodeId = value
            layer.invalidate()
        }

    var moveMindSubtree: Boolean = false

    var renderer: PageRenderer? = null
        set(value) {
            field = value
            value?.activeMindNodeId = activeMindNodeId
            layer.invalidate()
        }

    var tool: Tool = Tool.PEN
        set(value) {
            // Laser ink is a pointer, not ink: it goes away when you pick another tool.
            if (field == Tool.LASER && value != Tool.LASER) layer.clearLasers()
            field = value
            layer.hoverDot = null; layer.hoverAt = null
            layer.invalidate()
        }


    /** Waiting for a dragged box (new flashcard) or a tap (other end of an ink link). */
    var capturing = false
    var linkPicking = false
    private var capturingDrag = false

    private var linkPress: LinkEnd? = null
    private var linkLongFired = false
    private var linkPressX = 0f
    private var linkPressY = 0f
    private val linkLongRunnable = Runnable { linkPress?.let { linkLongFired = true; buzz(); host.onLinkLongPress(it.id) } }
    /** Target of the last link jump, pulsed for a moment so the eye finds it. */
    internal var linkFlash: Triple<Int, Float, Float>? = null
    internal var linkFlashAt = 0L

    internal var readAloudState: ReadAloudCanvasState = ReadAloudCanvasState()
    internal var replayState: ReplayCanvasState = ReplayCanvasState()

    fun setReadAloudState(state: ReadAloudCanvasState) {
        if (readAloudState == state) return
        readAloudState = state
        layer.invalidate()
    }

    fun setReplayState(state: ReplayCanvasState) {
        if (replayState == state) return
        replayState = state
        layer.invalidate()
    }

    private fun linkAt(x: Float, y: Float): LinkEnd? {
        val ends = host.linkEnds()
        if (ends.isEmpty()) return null
        val a = FloatArray(2)
        return ends.firstOrNull { e ->
            if (e.page !in pages.indices) return@firstOrNull false
            val m = pageMatrix(e.page, tmpMatrix)
            val b = e.box
            if (b != null) {
                // Inline underline-end link badge hit test
                a[0] = b.right; a[1] = b.bottom
                m.mapPoints(a)
                if (hypot(x - (a[0] + 7f * density), y - (a[1] + 2.5f * density)) < 22f * density) return@firstOrNull true
            }
            a[0] = e.x; a[1] = e.y; m.mapPoints(a)
            hypot(x - a[0], y - a[1]) < 24f * density
        }
    }

    /** A finger tap (or any tap in read-only mode) inside linked content or directly on its underline. */
    internal fun linkBoxAt(x: Float, y: Float): LinkEnd? {
        val ends = host.linkEnds()
        if (ends.isEmpty()) return null
        val (dx, dy) = toDoc(x, y)
        val pi = pageAt(dx, dy)
        val (lx, ly) = toLocal(x, y, pi)
        return ends.firstOrNull { e ->
            if (e.page != pi || e.box == null) return@firstOrNull false
            val hit = RectF(e.box).apply {
                left -= 12f
                top -= 10f
                right += 28f
                bottom += 22f
            }
            hit.contains(lx, ly)
        }
    }

    internal fun jumpTo(e: LinkEnd) {
        buzz()
        e.url?.let { host.onOpenUrl(it); return }
        if (e.toPage !in pages.indices) return
        scrollToPage(e.toPage, animate = true)
        linkFlash = Triple(e.toPage, e.tx, e.ty); linkFlashAt = SystemClock.uptimeMillis()
        layer.invalidate()
    }

    /** Read-only: pen and fingers only scroll and zoom; nothing can be changed. */
    var readOnly = false
        set(v) {
            field = v
            if (v) {
                cancelCurrent(lastTouchEvent)
                clearSelection()
                clearCircleCandidate()
            }
        }

    /** Side-button action of the pen currently in use (from its own pen profile). */
    private var penSide: SideButton? = null

    /** True when the app is in dark mode; the desk around pages follows it. */
    var darkUi = false
        set(value) { field = value; layer.invalidate() }

    internal fun deskArgb(): Int = when (settings.deskColor) {
        com.pronotes.app.data.DeskColor.AUTO -> if (darkUi) 0xFF141518.toInt() else 0xFFD3E6FF.toInt()
        else -> settings.deskColor.argb
    }

    internal var gestureConfig = GestureConfig.fromSettings(AppSettings())

    var straightenPenInk = false
    var settings = AppSettings()
        set(value) {
            val sideChanged = field.sideButton != value.sideButton
            val rateChanged = field.screenRefreshRate != value.screenRefreshRate
            val relayout = field.scroll != value.scroll ||
                field.fullPageMode != value.fullPageMode ||
                (value.scroll == ScrollDirection.HORIZONTAL && field.toolbarDock != value.toolbarDock)
            field = value
            if (sideChanged) penSide = value.sideButton
            if (rateChanged) com.pronotes.app.ui.DisplayRefreshController.boostViewTree(this, value.screenRefreshRate)
            gestureConfig = GestureConfig.fromSettings(value)
            if (relayout && pages.isNotEmpty()) {
                val keep = if (fitted) currentIndex else startPage
                layout(pages)
                fit(keep)
            }
            layer.invalidate()
        }

    // ------------------------------------------------------------ document layout
    internal var pages: List<Page> = emptyList()
    private var origins = FloatArray(0)      // x0, y0 per page in document units
    internal var docW = 0f
    internal var docH = 0f
    private val gap = 56f
    var currentIndex = 0
        private set

    // view transform: document -> screen
    internal val viewMatrix = Matrix()
    private val inverse = Matrix()
    internal var scale = 1f
    internal var transX = 0f
    internal var transY = 0f
    private var fitted = false
    /** Page to show on first layout (the one the notebook was closed on). */
    var startPage = 0
    internal var pull = 0f                      // overscroll past the last page, screen px
    internal val pullTrigger get() = 110f * density

    // selection lives on a single page
    var selection: Set<Long> = emptySet()
        private set
    internal var selectionPage = -1
    private val selectionTransformState = androidx.compose.runtime.mutableStateOf(false)
    var selectionTransformEnabled: Boolean
        get() = selectionTransformState.value
        set(value) {
            selectionTransformState.value = value
            layer.invalidate()
        }
    /** Live move / resize / rotate of the selection, in page coordinates. Baked in on release. */
    internal var liveMatrix: Matrix? = null
    internal enum class Grab { MOVE, SCALE, STRETCH_L, STRETCH_R, STRETCH_T, STRETCH_B, ROTATE, PEN_TRANSFORM }
    internal var penBtnTransformActive = false
    internal var penBtnTransformSawLiveButton = false
    internal var grab = Grab.MOVE
    internal var anchorX = 0f
    internal var anchorY = 0f
    internal var grabStartX = 0f
    internal var grabStartY = 0f
    internal var liveScale = 1f
    internal var liveDeg = 0f
    internal val grabBase = RectF()
    internal val liveBox = RectF()
    internal var liveScaleX = 1f
    internal var liveScaleY = 1f

    private val strokePages = HashMap<Any, Int>()
    private val strokeTools = HashMap<Any, Tool>()
    private val strokeFamilies = HashMap<Any, String>()
    private val consumedCircleStrokes = HashSet<Any>()

    private fun commitFinishedStrokes(strokes: Map<out Any, Stroke>) {
        val byPage = strokes.entries.groupBy { strokePages.remove(it.key) ?: currentIndex }
        for ((pi, entries) in byPage) {
            val p = pages.getOrNull(pi)
            val entryTools = entries.associate { it.key to (strokeTools.remove(it.key) ?: tool) }
            val keptEntries = if (p == null) emptyList() else entries.filterNot { e ->
                consumedCircleStrokes.remove(e.key)
            }
            if (p == null || keptEntries.isEmpty()) continue
            val added = ArrayList<InkItem>(keptEntries.size)
            val autoTextAdded = ArrayList<InkItem>()
            val circleCandKey = circleDetector.activeCandidate(SystemClock.uptimeMillis(), gestureConfig)?.strokeKey
            for (e in keptEntries) {
                val famHint = strokeFamilies.remove(e.key)
                val item = InkItem(ItemIds.next(), e.value, familyHint = famHint)
                if (!circleDetector.attachItemId(e.key, item.id)) {
                    added += item
                    // Never hand an active Circle-to-Lasso loop stroke to Auto Handwriting so it stays ready to hold
                    if (entryTools[e.key] == Tool.AUTO_TEXT && e.key != circleCandKey) autoTextAdded += item
                }
            }
            if (added.isEmpty()) continue
            host.beginEdit(pi)
            updatePage(pi, p.items + added)
            val boxes = pages.getOrNull(pi)?.items?.filterIsInstance<WriteBoxItem>().orEmpty()
            if (autoTextAdded.isNotEmpty()) {
                host.onFreshInk(pi, autoTextAdded)
            } else if (settings.toolDefaults.autoHandwriting) {
                val circleItemId = circleDetector.activeCandidate(SystemClock.uptimeMillis(), gestureConfig)?.itemId ?: -1L
                host.onFreshInk(pi, added.filter { ink ->
                    !ink.isHighlighter && ink.id != circleItemId && boxes.none { RectF.intersects(it.raw, ink.bounds) }
                })
            }
            if (boxes.isNotEmpty()) {
                for (wb in boxes) {
                    val boxRect = wb.raw
                    val hit = added.any { ink -> RectF.intersects(boxRect, ink.bounds) || boxRect.contains(ink.bounds.centerX(), ink.bounds.centerY()) }
                    if (hit) {
                        scheduleAutoConvert(pi, wb.id)
                    }
                }
            }
        }
    }

    init {
        setWillNotDraw(false)
        addView(layer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        if (!useCompatibleInk) {
            addView(wetInk, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            runCatching { wetInk.eagerInit() }
            wetInk.addFinishedStrokesListener(object : InProgressStrokesFinishedListener {
                override fun onStrokesFinished(strokes: Map<InProgressStrokeId, Stroke>) {
                    commitFinishedStrokes(strokes)
                    wetInk.removeFinishedStrokes(strokes.keys)
                }
            })
        }
    }

    private var dragLocation: Pt? = null
    private val scrollDuringDrop = object : Runnable {
        override fun run() {
            val (x, y) = dragLocation ?: return
            val horizontal = settings.scroll == ScrollDirection.HORIZONTAL
            val edge = 44f * density
            val distance = if (horizontal) x else y
            val extent = if (horizontal) width else height
            val step = when {
                distance < edge -> (1f - distance / edge).coerceIn(0f, 1f)
                distance > extent - edge -> -((distance - (extent - edge)) / edge).coerceIn(0f, 1f)
                else -> 0f
            } * 12f * density
            if (step != 0f) {
                scroller.forceFinished(true)
                if (horizontal) transX += step else transY += step
                if (!isWhiteboard) clamp()
                updateMatrix()
            }
            invalidate()
            postOnAnimation(this)
        }
    }

    fun previewDrop(x: Float, y: Float) {
        val first = dragLocation == null
        dragLocation = x to y
        if (first) postOnAnimation(scrollDuringDrop)
    }

    fun clearDropPreview() {
        dragLocation = null
        removeCallbacks(scrollDuringDrop)
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val (x, y) = dragLocation ?: return
        if (dropPoint(x, y) == null) return
        val paint = dropPreviewPaint
        canvas.drawCircle(x, y, 17f * density, paint)
    }

    private val dropPreviewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF357EF5.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
    }

    fun dropPoint(x: Float, y: Float): Triple<Int, Float, Float>? {
        val (dx, dy) = toDoc(x, y)
        val page = pageAt(dx, dy)
        val sheet = pages.getOrNull(page) ?: return null
        val (px, py) = toLocal(x, y, page)
        return if (px in 0f..sheet.width && py in 0f..sheet.height) Triple(page, px, py) else null
    }

    fun redraw() { layer.invalidate() }

    var editingTextItemId: Long?
        get() = renderer?.hiddenTextItemId
        set(value) {
            if (renderer?.hiddenTextItemId != value) {
                renderer?.hiddenTextItemId = value
                layer.invalidate()
            }
        }

    var editingStickyItemId: Long?
        get() = renderer?.hiddenStickyItemId
        set(value) {
            if (renderer?.hiddenStickyItemId != value) {
                renderer?.hiddenStickyItemId = value
                layer.invalidate()
            }
        }

    fun currentZoomScale(): Float = scale

    fun pageToScreen(page: Int, r: RectF): RectF? {
        if (page !in pages.indices) return null
        return RectF(r).also { pageMatrix(page, tmpMatrix).mapRect(it) }
    }

    /** Replaces the page list (after undo, page add/delete, recolour...). */
    fun setPages(newPages: List<Page>) {
        if (newPages.isEmpty() && pages.isNotEmpty()) return
        val structural = origins.size != newPages.size * 2 ||
            newPages.size != pages.size ||
            newPages.zip(pages).any { (a, b) ->
                a.id != b.id || a.width != b.width || a.height != b.height ||
                    a.extLeft != b.extLeft || a.extRight != b.extRight ||
                    a.extTop != b.extTop || a.extBottom != b.extBottom
            }
        val oldIdx = currentIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val oldPage = pages.getOrNull(oldIdx)
        val oldBaseDocX = if (oldPage != null && origins.size > oldIdx * 2 + 1) ox(oldIdx) + oldPage.extLeft else Float.NaN
        val oldBaseDocY = if (oldPage != null && origins.size > oldIdx * 2 + 1) oy(oldIdx) + oldPage.extTop else Float.NaN
        val keepSel = selectionPage in newPages.indices && pages.getOrNull(selectionPage)?.id == newPages[selectionPage].id
        pages = newPages
        hasPdfPages = newPages.any { it.pdfPage >= 0 }
        if (newPages.isNotEmpty()) {
            currentIndex = currentIndex.coerceIn(0, newPages.lastIndex)
            activePage = activePage.coerceIn(0, newPages.lastIndex)
            lastTarget = lastTarget.coerceIn(0, newPages.lastIndex)
        }
        if (structural) {
            layout(newPages)
            val newPage = newPages.getOrNull(oldIdx)
            if (fitted && oldPage != null && newPage != null && newPage.id == oldPage.id &&
                oldBaseDocX.isFinite() && oldBaseDocY.isFinite() && origins.size > oldIdx * 2 + 1 &&
                (newPage.width != oldPage.width || newPage.height != oldPage.height ||
                    newPage.extLeft != oldPage.extLeft || newPage.extTop != oldPage.extTop)
            ) {
                val newBaseDocX = ox(oldIdx) + newPage.extLeft
                val newBaseDocY = oy(oldIdx) + newPage.extTop
                transX -= (newBaseDocX - oldBaseDocX) * effScaleX
                transY -= (newBaseDocY - oldBaseDocY) * effScaleY
            }
        }
        if (!fitted && width > 0 && newPages.isNotEmpty()) fit(startPage.coerceIn(0, (newPages.size - 1).coerceAtLeast(0)))
        if (keepSel) {
            val ids = newPages[selectionPage].items.map { it.id }.toSet()
            selection = selection.filter { it in ids }.toSet()
        } else {
            selection = emptySet()
            selectionPage = -1
        }
        clamp()
        updateMatrix()
        reportSelection()
    }

    internal fun updatePage(index: Int, items: List<PageItem>) {
        val p = pages.getOrNull(index) ?: return
        val validItems = items.withValidMathAnswers(p.items)
        pages = pages.toMutableList().also { it[index] = p.copy(items = validItems) }
        host.setItems(index, items)
        layer.invalidate()
    }

    internal fun updatePages(changes: Map<Int, List<PageItem>>) {
        pages = pages.toMutableList().apply {
            changes.forEach { (index, items) -> this[index] = this[index].copy(items = items) }
        }
        host.commitPageItemsEdit(changes)
        layer.invalidate()
    }

    private var originsMonotonic = true

    private fun layout(list: List<Page>) {
        origins = FloatArray(list.size * 2)
        val vertical = settings.scroll == ScrollDirection.VERTICAL
        val maxLeftReach = list.maxOfOrNull { it.baseWidth / 2f + it.extLeft } ?: 0f
        val maxRightReach = list.maxOfOrNull { it.baseWidth / 2f + it.extRight } ?: 0f
        val verticalDocW = maxLeftReach + maxRightReach
        val maxH = list.maxOfOrNull { it.height } ?: 0f
        var cursor = 0f
        var mono = true
        var prevStart = Float.NEGATIVE_INFINITY
        var prevEnd = Float.NEGATIVE_INFINITY
        val pageGap = if (isFullPageMode) 12f else gap
        list.forEachIndexed { i, p ->
            if (vertical) {
                // Keep all pages aligned by their base paper center so extending one page never shifts siblings
                origins[i * 2] = maxLeftReach - (p.baseWidth / 2f + p.extLeft)
                origins[i * 2 + 1] = cursor
                cursor += p.height + pageGap
                val s = origins[i * 2 + 1]
                val e = s + p.height
                if (s < prevStart || e < prevEnd) mono = false
                prevStart = s; prevEnd = e
            } else {
                // Horizontal paging: each page sits in a slot one screen wide at fit size,
                // so neighbouring pages stay off screen (one page at a time).
                val fit = horizontalFit(p)
                val slot = if (isFullPageMode) p.width + pageGap
                else if (width > 0 && fit > 0f) max(p.width + pageGap, width / fit)
                else p.width + pageGap
                origins[i * 2] = cursor + (slot - p.width) / 2f
                origins[i * 2 + 1] = (maxH - p.height) / 2f
                cursor += slot
                val s = origins[i * 2]
                val e = s + p.width
                if (s < prevStart || e < prevEnd) mono = false
                prevStart = s; prevEnd = e
            }
        }
        originsMonotonic = mono
        if (!vertical) cursor += pageGap   // layout below subtracts one gap
        if (vertical) { docW = verticalDocW; docH = max(0f, cursor - pageGap) } else { docW = max(0f, cursor - pageGap); docH = maxH }
    }

    private val tmpRangePts = FloatArray(4)

    /** Binary-search the laid-out page slots with safe overscan so pages never pop or disappear while writing. */
    internal fun visiblePageRange(): IntRange {
        if (pages.isEmpty()) return IntRange.EMPTY
        if (width <= 0 || height <= 0 || origins.size < pages.size * 2 || !scale.isFinite() || scale <= 0.01f) {
            val current = currentIndex.coerceIn(0, pages.lastIndex)
            return (current - 1).coerceAtLeast(0)..(current + 1).coerceAtMost(pages.lastIndex)
        }
        val horizontal = settings.scroll == ScrollDirection.HORIZONTAL
        tmpRangePts[0] = 0f
        tmpRangePts[1] = 0f
        tmpRangePts[2] = width.toFloat()
        tmpRangePts[3] = height.toFloat()
        inverse.mapPoints(tmpRangePts)
        if (!tmpRangePts[0].isFinite() || !tmpRangePts[1].isFinite() || !tmpRangePts[2].isFinite() || !tmpRangePts[3].isFinite()) {
            val current = currentIndex.coerceIn(0, pages.lastIndex)
            return (current - 1).coerceAtLeast(0)..(current + 1).coerceAtMost(pages.lastIndex)
        }
        val margin = (240f * density) / scale.coerceAtLeast(0.1f)
        val low = (if (horizontal) minOf(tmpRangePts[0], tmpRangePts[2]) else minOf(tmpRangePts[1], tmpRangePts[3])) - margin
        val high = (if (horizontal) maxOf(tmpRangePts[0], tmpRangePts[2]) else maxOf(tmpRangePts[1], tmpRangePts[3])) + margin
        fun start(i: Int) = if (horizontal) ox(i) else oy(i)
        fun end(i: Int) = start(i) + if (horizontal) pages[i].width else pages[i].height

        var first: Int
        var last: Int
        if (!originsMonotonic || pages.size <= 16) {
            first = pages.size
            last = -1
            for (i in pages.indices) {
                if (end(i) >= low && start(i) <= high) {
                    if (i < first) first = i
                    last = i
                }
            }
        } else {
            var l = 0
            var r = pages.size
            while (l < r) {
                val mid = (l + r) ushr 1
                if (end(mid) < low) l = mid + 1 else r = mid
            }
            first = l
            r = pages.size
            while (l < r) {
                val mid = (l + r) ushr 1
                if (start(mid) <= high) l = mid + 1 else r = mid
            }
            last = l - 1
        }
        return boundedViewportRange(first, last, pages.size, currentIndex, activePage,
            if (selection.isNotEmpty()) selectionPage else -1)
    }

    internal fun ox(i: Int) = origins.getOrElse(i * 2) { 0f }
    internal fun oy(i: Int) = origins.getOrElse(i * 2 + 1) { 0f }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        com.pronotes.app.ui.DisplayRefreshController.boostView(this, settings.screenRefreshRate)
        val keep = if (!fitted) startPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)) else currentIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        // Horizontal page slots (and Full Page stretched mode) depend on the screen dimensions.
        if ((settings.scroll == ScrollDirection.HORIZONTAL || isFullPageMode) && pages.isNotEmpty()) layout(pages)
        // Height-only changes (bars hiding, keyboard) must not refit in standard mode; in Full Page mode always refit to stay edge-to-edge.
        val page = (if (isPageTurning()) lastTarget else keep).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        if (pages.isNotEmpty() && (!fitted || w != oldw || (isFullPageMode && h != oldh))) fit(page)
        else if (settings.scroll == ScrollDirection.HORIZONTAL && pages.isNotEmpty()) { centerOn(page); updateMatrix() }
        else { clamp(); updateMatrix() }
    }

    internal val isFullPageMode: Boolean
        get() = settings.fullPageMode && settings.scroll == ScrollDirection.HORIZONTAL && !isWhiteboard && pages.isNotEmpty()

    internal fun scaleRatioY(index: Int = currentIndex): Float {
        if (!isFullPageMode || width <= 0 || height <= 0) return 1f
        val p = pages.getOrNull(index) ?: pages.firstOrNull() ?: return 1f
        if (p.width <= 0f || p.height <= 0f) return 1f
        val fitX = width.toFloat() / p.width
        val fitY = height.toFloat() / p.height
        return (fitY / fitX).coerceIn(0.25f, 4.5f)
    }

    internal val effScaleX: Float get() = scale
    internal val effScaleY: Float get() = scale * scaleRatioY()

    internal fun fitScale(i: Int = currentIndex): Float {
        val p = pages.getOrNull(i) ?: return 1f
        if (isFullPageMode && width > 0 && p.width > 0f) {
            return (width.toFloat() / p.width).coerceAtLeast(0.05f)
        }
        val margin = 40f * density
        return if (settings.scroll == ScrollDirection.VERTICAL) min((width - margin).coerceAtLeast(1f) / p.width.coerceAtLeast(1f), 3f).coerceAtLeast(.05f)
        else horizontalFit(p)
    }

    /** Space kept free for a floating toolbar at the top or bottom edge. */
    /** The floating toolbar sits over the page (and fades while you write), so pages use the full height. */
    private fun toolbarInset(): Float = 0f

    /** Centre pages in the space left by the toolbar (horizontal mode). */
    private fun toolbarShift(): Float = when (settings.toolbarDock) {
        com.pronotes.app.data.ToolbarDock.TOP -> toolbarInset() / 2f
        com.pronotes.app.data.ToolbarDock.BOTTOM -> -toolbarInset() / 2f
        else -> 0f
    }

    /** Whole page visible, flush beneath the toolbar. */
    private fun horizontalFit(p: Page): Float {
        if (width == 0 || height == 0) return 0f
        if (isFullPageMode && p.width > 0f) return (width.toFloat() / p.width).coerceAtLeast(0.05f)
        val marginX = 24f * density
        return min((width - marginX) / p.width, (height - toolbarInset()) / p.height).coerceAtLeast(0.05f)
    }

    private fun fit(index: Int) {
        if (width == 0 || pages.isEmpty()) return
        scale = fitScale(index)
        centerOn(index)
        fitted = true
        updateMatrix()
    }

    internal fun centerOn(index: Int) {
        val p = pages.getOrNull(index) ?: return
        val sx = effScaleX
        val sy = scale * scaleRatioY(index)
        if (settings.scroll == ScrollDirection.VERTICAL) {
            // Align page top flush below the toolbar with zero wasted vertical gap
            transY = -oy(index) * sy
            // Center on the active page itself so extending another page never offsets this page
            transX = (width - p.width * sx) / 2f - ox(index) * sx
        } else {
            transX = (width - p.width * sx) / 2f - ox(index) * sx
            transY = if (isFullPageMode) (height - p.height * sy) / 2f - oy(index) * sy else (height - docH * sy) / 2f + toolbarShift()
        }
        clamp()
    }

    /** transX that centres page [i] horizontally at the current scale. */
    internal fun pageCenterX(i: Int): Float {
        val p = pages.getOrNull(i) ?: return transX
        return (width - p.width * effScaleX) / 2f - ox(i) * effScaleX
    }

    internal var lastTarget = 0

    fun scrollToPage(index: Int, animate: Boolean) {
        animateToPage(index, animate = animate, velocityX = 0f, fitTargetScale = false)
    }

    /**
     * Smooth, velocity-aware page transition for both Notes and PDFs.
     * Interpolates scale, transX, and transY together so mixed-size PDF pages never pop,
     * and scales animation duration by remaining distance & release velocity for crisp responsiveness.
     */
    internal fun animateToPage(
        index: Int,
        animate: Boolean,
        velocityX: Float = 0f,
        fitTargetScale: Boolean = false,
    ) {
        if (index !in pages.indices || width == 0) return
        lastTarget = index
        val fromS = scale
        val fromX = transX
        val fromY = transY
        if (fitTargetScale) scale = fitScale(index)
        centerOn(index)
        val toS = scale
        val toX = transX
        val toY = transY
        if (!animate) {
            stopScrollAnimations()
            updateMatrix()
            return
        }
        scale = fromS
        transX = fromX
        transY = fromY
        stopScrollAnimations()
        zoomAnim?.cancel()
        val distPx = hypot(toX - fromX, toY - fromY)
        val speedBoost = (abs(velocityX) / (2600f * density)).coerceIn(0f, 0.45f)
        val frac = (distPx / width.coerceAtLeast(1).toFloat()).coerceIn(0.22f, 1.15f)
        val rawDurMs = ((340f + 190f * frac) / (1f + speedBoost * 0.30f)).toLong().coerceIn(320L, 520L)
        val durMs = if (settings.animationsRemoved()) minOf(rawDurMs, 210L) else rawDurMs
        if (abs(toS - fromS) < 0.002f && distPx < 1.5f) {
            scale = toS; transX = toX; transY = toY
            updateMatrix()
            return
        }
        pageAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durMs
            interpolator = DecelerateInterpolator(1.65f)
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                scale = fromS + (toS - fromS) * t
                transX = fromX + (toX - fromX) * t
                transY = fromY + (toY - fromY) * t
                updateMatrix()
            }
            start()
        }
    }

    /** Smoothly pans & zooms the camera so [rect] (in [pageIndex]'s coordinates) fits cleanly on screen. */
    fun fitRect(pageIndex: Int, rect: RectF, animate: Boolean = true) {
        val p = pages.getOrNull(pageIndex) ?: return
        if (width == 0 || height == 0 || rect.width() <= 1f || rect.height() <= 1f) return
        zoomAnim?.cancel()
        scroller.forceFinished(true)
        val fromS = scale; val fromX = transX; val fromY = transY
        val padPx = 48f * density
        val availW = (width - padPx * 2f).coerceAtLeast(120f)
        val availH = (height - padPx * 2f).coerceAtLeast(120f)
        val ry = scaleRatioY(pageIndex)
        val targetScale = min(availW / rect.width(), availH / (rect.height() * ry)).coerceIn(fitScale(pageIndex) * 0.6f, 3.2f)
        val docCenterX = ox(pageIndex) + rect.centerX()
        val docCenterY = oy(pageIndex) + rect.centerY()
        scale = targetScale
        transX = width / 2f - docCenterX * effScaleX
        transY = height / 2f - docCenterY * (scale * ry)
        if (!p.isWhiteboard) clamp()
        val toS = scale; val toX = transX; val toY = transY
        if (!animate) { updateMatrix(); return }
        scale = fromS; transX = fromX; transY = fromY
        zoomAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (settings.animationsRemoved()) 200L else 320L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                scale = fromS + (toS - fromS) * t
                transX = fromX + (toX - fromX) * t
                transY = fromY + (toY - fromY) * t
                updateMatrix()
            }
            start()
        }
    }

    /** Pans smoothly to center [rect] on [pageIndex] while preserving a comfortable reading zoom level. */
    fun focusStickyRect(pageIndex: Int, rect: RectF, animate: Boolean = true) {
        val p = pages.getOrNull(pageIndex) ?: return
        if (width == 0 || height == 0 || rect.width() <= 1f || rect.height() <= 1f) return
        zoomAnim?.cancel()
        scroller.forceFinished(true)
        val fromS = scale; val fromX = transX; val fromY = transY
        val padPx = 42f * density
        val availW = (width - padPx * 2f).coerceAtLeast(120f)
        val availH = (height - padPx * 2f).coerceAtLeast(120f)
        val ry = scaleRatioY(pageIndex)
        val fitS = fitScale(pageIndex)
        val maxFitS = min(availW / rect.width(), availH / (rect.height() * ry)).coerceAtLeast(fitS * 0.6f)
        val comfortableS = scale.coerceIn(fitS * 0.9f, minOf(maxFitS, maxOf(fitS * 1.65f, 1.5f)))
        val docCenterX = ox(pageIndex) + rect.centerX()
        val docCenterY = oy(pageIndex) + rect.centerY()
        scale = comfortableS
        transX = width / 2f - docCenterX * effScaleX
        transY = height / 2f - docCenterY * (scale * ry)
        if (!p.isWhiteboard) clamp()
        val toS = scale; val toX = transX; val toY = transY
        if (!animate) { updateMatrix(); return }
        scale = fromS; transX = fromX; transY = fromY
        zoomAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (settings.animationsRemoved()) 190L else 280L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                scale = fromS + (toS - fromS) * t
                transX = fromX + (toX - fromX) * t
                transY = fromY + (toY - fromY) * t
                updateMatrix()
            }
            start()
        }
    }

    internal val isWhiteboard: Boolean
        get() = pages.getOrNull(currentIndex)?.isWhiteboard == true

    internal fun clamp(allowPull: Boolean = false) {
        if (isWhiteboard) {
            pull = 0f
            return
        }
        val padX = if (isFullPageMode) 0f else 18f * density
        val padBottom = if (isFullPageMode) 0f else 20f * density
        val cw = docW * effScaleX; val ch = docH * effScaleY
        val vertical = settings.scroll == ScrollDirection.VERTICAL
        val maxPull = if (allowPull && (settings.pullToAddPage || (mode == Mode.MOVE && grab == Grab.MOVE))) 180f * density else 0f
        // X axis
        val restX = if (cw <= width) (width - cw) / 2f else width - cw - padX
        val maxX = if (cw <= width) restX else padX
        transX = transX.coerceIn(restX - if (!vertical) maxPull else 0f, maxX)
        // Y axis — allow page top edge to sit flush beneath the toolbar (0 top pad)
        val shift = if (isFullPageMode) 0f else toolbarShift()
        val restY = if (ch <= height) { if (vertical) 0f else (height - ch) / 2f + shift } else min(height - ch - padBottom, 0f)
        val maxY = if (ch <= height && !vertical) restY else 0f
        transY = transY.coerceIn(restY - if (vertical) maxPull else 0f, maxY)
        pull = if (!allowPull) 0f else if (vertical) max(0f, restY - transY) else max(0f, restX - transX)
    }

    private var hasPdfPages = false
    private val detailRunnable = Runnable { askForDetailNow() }

    var onViewportChanged: (() -> Unit)? = null

    internal fun updateMatrix() {
        viewMatrix.reset()
        viewMatrix.postScale(effScaleX, effScaleY)
        viewMatrix.postTranslate(transX, transY)
        viewMatrix.invert(inverse)
        val idx = computeCurrent()
        if (pages.isNotEmpty() && idx != currentIndex) {
            currentIndex = idx; host.onCurrentPage(idx)
            if (settings.scroll == ScrollDirection.HORIZONTAL) { syncFeel(); feel.cue(PaperFeel.Cue.PAGE) }
        }
        layer.invalidate()
        onViewportChanged?.invoke()
        if (selection.isNotEmpty()) reportSelection()
        if (hasPdfPages) {
            // Debounce PDF detail requests so scrolling/flinging never cancels & spawns coroutines every frame.
            removeCallbacks(detailRunnable)
            postDelayed(detailRunnable, 150L)
        }
    }

    private val detailViewRect = RectF()
    private val detailPageRect = RectF()
    private val detailInvMatrix = Matrix()
    private val detailPageMatrix = Matrix()
    private val tmpCurrentPt = FloatArray(2)

    /** Asks for sharp detail of the PDF pages on screen when zoomed past what the base bitmap holds. */
    private fun askForDetailNow() {
        if (width == 0 || pages.isEmpty()) return
        val vis = visiblePageRange()
        if (vis.isEmpty()) return
        var hasPdf = false
        for (i in vis) {
            if (pages[i].pdfPage >= 0) {
                hasPdf = true
                break
            }
        }
        if (!hasPdf) return
        val wants = ArrayList<Triple<Int, RectF, Float>>(2)
        detailViewRect.set(0f, 0f, width.toFloat(), height.toFloat())
        for (i in vis) {
            val p = pages[i]
            val pdfRect = p.baseRect
            if (p.pdfPage < 0 || !PdfQualityPolicy.shouldRequestDetailTile(pdfRect.width() * scale, host.pdfCachedWidth(p.pdfPage))) continue
            val pm = pageMatrix(i, detailPageMatrix)
            detailPageRect.set(pdfRect)
            pm.mapRect(detailPageRect)
            if (!RectF.intersects(detailPageRect, detailViewRect)) continue
            pm.invert(detailInvMatrix)
            val local = RectF(detailViewRect)
            detailInvMatrix.mapRect(local)
            local.inset(-local.width() * 0.08f, -local.height() * 0.08f)
            if (!local.intersect(pdfRect)) continue
            wants += Triple(i, local, scale)
        }
        host.requestDetail(wants) { layer.postInvalidate() }
    }

    private fun computeCurrent(): Int {
        val count = pages.size
        if (count == 0) return 0
        if (count == 1) return 0
        tmpCurrentPt[0] = width * 0.5f
        val vertical = settings.scroll == ScrollDirection.VERTICAL
        tmpCurrentPt[1] = if (vertical) minOf(48f * density, height * .12f) else height * .5f
        inverse.mapPoints(tmpCurrentPt)
        val target = if (vertical) tmpCurrentPt[1] else tmpCurrentPt[0]
        // Vertical pages can have very different heights; use their actual bounds, not
        // center distance, so a neighboring short page cannot steal the active-page state.
        if (vertical) {
            val scaledHeight = docH * effScaleY
            if (scaledHeight > height && transY <= height - scaledHeight - 20f * density + 1f) return count - 1
            var lo = 0
            var hi = count - 1
            while (lo < hi) {
                val mid = (lo + hi) ushr 1
                if (oy(mid) + pages[mid].height <= target) lo = mid + 1 else hi = mid
            }
            return lo
        }
        // Binary search nearest page center along the monotonic scroll axis (O(log N), zero allocations).
        var lo = 0
        var hi = count - 1
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            val p = pages[mid]
            val c = if (vertical) oy(mid) + p.height * 0.5f else ox(mid) + p.width * 0.5f
            if (c < target) lo = mid + 1 else hi = mid
        }
        if (lo > 0) {
            val pA = pages[lo - 1]
            val pB = pages[lo]
            val dA = abs((if (vertical) oy(lo - 1) + pA.height * 0.5f else ox(lo - 1) + pA.width * 0.5f) - target)
            val dB = abs((if (vertical) oy(lo) + pB.height * 0.5f else ox(lo) + pB.width * 0.5f) - target)
            if (dA < dB) return lo - 1
        }
        return lo
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            transX = scroller.currX.toFloat(); transY = scroller.currY.toFloat()
            clamp(); updateMatrix()
            postInvalidateOnAnimation()
        }
    }

    private val tmpDocPt = FloatArray(2)

    internal fun toDoc(x: Float, y: Float): Pt {
        tmpDocPt[0] = x
        tmpDocPt[1] = y
        inverse.mapPoints(tmpDocPt)
        return tmpDocPt[0] to tmpDocPt[1]
    }

    internal fun pageAt(dx: Float, dy: Float): Int = findPageAt(
        pages = pages,
        origins = origins,
        vertical = settings.scroll == ScrollDirection.VERTICAL,
        originsMonotonic = originsMonotonic,
        dx = dx,
        dy = dy,
    )

    internal fun toLocal(x: Float, y: Float, page: Int): Pt {
        val (dx, dy) = toDoc(x, y)
        return (dx - ox(page)) to (dy - oy(page))
    }

    fun screenToPage(sx: Float, sy: Float): Triple<Int, Float, Float> {
        val (dx, dy) = toDoc(sx, sy)
        val pi = pageAt(dx, dy)
        val (lx, ly) = toLocal(sx, sy, pi)
        return Triple(pi, lx, ly)
    }

    internal fun pageMatrix(page: Int, out: Matrix): Matrix {
        out.set(viewMatrix); out.preTranslate(ox(page), oy(page)); return out
    }

    // ------------------------------------------------------------------ input

    internal enum class Mode { NONE, INK, ERASE, LASSO, MOVE, LASER, PAN, TAP, SHAPE_DRAG, HOLD_SHAPE_ADJUST, TAPE, MIND_DRAG, WRITE_BOX_DRAG, STICKY_DRAG, ITEM_RESIZE, IGNORE }

    private var pendingConvertPage = -1
    private var pendingConvertBoxId = -1L
    private val autoConvertRunnable = Runnable {
        val p = pendingConvertPage
        val bid = pendingConvertBoxId
        if (p >= 0 && bid != -1L) {
            host.onAutoConvertWriteBox(p, bid)
        }
    }

    private fun scheduleAutoConvert(page: Int, boxId: Long) {
        removeCallbacks(autoConvertRunnable)
        pendingConvertPage = page
        pendingConvertBoxId = boxId
        postDelayed(autoConvertRunnable, 900L)
    }

    private var lastTouchEvent: MotionEvent? = null
    private fun recordLastTouchEvent(e: MotionEvent) {
        lastTouchEvent?.recycle()
        lastTouchEvent = MotionEvent.obtain(e)
    }

    private fun holdSlopPx(): Float = max(effectiveTouchSlop, gestureConfig.holdSlopDp * density / settings.touchSensitivity.coerceIn(0.5f, 1.8f))

    internal var mode = Mode.NONE
    private var activePointer = -1
    internal var activePage = 0
    private var strokeId: InProgressStrokeId? = null
    private var strokeTool = Tool.PEN
    private val points = ArrayList<Pt>()       // page-local points of the current gesture
    private val lassoPoints = ArrayList<Pt>()  // screen points
    internal var lastErase: Pt? = null
    private var dragMindId: Long = -1L
    private var dragMindOrigX = 0f
    private var dragMindOrigY = 0f
    private var dragMindOrigPos: Map<Long, Pair<Float, Float>> = emptyMap()
    private var dragMindOrigPage = 0
    private var dragMindMoved = false
    private var dragMindDownWx = 0f
    private var dragMindDownWy = 0f
    // Hold-to-move state for collapsed (closed) sticky note icons
    internal var dragStickyId: Long = -1L
    internal var dragStickyPage: Int = -1
    internal var dragStickyOrigX = 0f
    internal var dragStickyOrigY = 0f
    internal var dragStickyOrigW = 0f
    internal var dragStickyOrigH = 0f
    internal var dragStickyOrigFontSize = 20f
    internal var dragStickyDownWx = 0f
    internal var dragStickyDownWy = 0f
    internal var dragStickyActive = false
    internal var dragStickyResize = false
    internal var dragStickyFromFinger = false
    internal var dragStickyWasExpanded = false
    internal var dragStickyAttachedIds: Set<Long> = emptySet()
    internal var dragStickyOrigRect: RectF = RectF()
    internal var dragStickyOrigItems: Map<Long, PageItem> = emptyMap()
    internal val stickyHoldRunnable = Runnable {
        val sticky = draggedSticky() ?: return@Runnable
        if (sticky.pinned) return@Runnable
        captureStickyAttachments()
        dragStickyActive = true
        mode = Mode.STICKY_DRAG
        buzz(HapticFeedbackConstants.LONG_PRESS)
        host.beginEdit(dragStickyPage)
        layer.invalidate()
    }
    private fun draggedSticky(): StickyItem? =
        pages.getOrNull(dragStickyPage)?.items?.firstOrNull { it.id == dragStickyId } as? StickyItem

    private fun isItemAttachedToSticky(item: PageItem, stickyId: Long, paper: RectF): Boolean {
        if (item.id == stickyId) return false
        if (item !is InkItem && item !is TextItem && item !is FillItem) return false
        val bounds = item.bounds
        if (!RectF.intersects(bounds, paper)) return false
        if (paper.contains(bounds.centerX(), bounds.centerY())) return true
        val inter = RectF(bounds)
        if (!inter.intersect(paper)) return false
        val itemArea = (bounds.width() * bounds.height()).coerceAtLeast(1f)
        return (inter.width() * inter.height()) / itemArea >= 0.45f
    }

    private fun captureStickyAttachments() {
        val page = pages.getOrNull(dragStickyPage) ?: return
        val sticky = draggedSticky() ?: return
        if (sticky.collapsed) {
            dragStickyAttachedIds = sticky.attachedIds
            return
        }
        val paper = sticky.paperBounds
        val stickyIdx = page.items.indexOfFirst { it.id == sticky.id }
        dragStickyAttachedIds = page.items.withIndex()
            .filter { (idx, item) -> idx > stickyIdx && isItemAttachedToSticky(item, sticky.id, paper) }
            .map { it.value.id }
            .toSet()
    }

    internal fun captureStickyResizeSnapshot() {
        val page = pages.getOrNull(dragStickyPage) ?: return
        val sticky = draggedSticky() ?: return
        val paper = RectF(sticky.paperBounds)
        dragStickyOrigRect = RectF(paper)
        dragStickyOrigItems = page.items
            .filter { isItemAttachedToSticky(it, sticky.id, paper) }
            .associateBy { it.id }
        dragStickyAttachedIds = dragStickyOrigItems.keys
    }

    internal fun moveDraggedSticky(screenX: Float, screenY: Float) {
        val p = pages.getOrNull(dragStickyPage) ?: return
        val sticky = draggedSticky() ?: return
        if (sticky.pinned) return
        val (wx, wy) = toLocal(screenX, screenY, dragStickyPage)
        val dx = wx - dragStickyDownWx
        val dy = wy - dragStickyDownWy
        if (dragStickyResize) {
            val nw = (dragStickyOrigW + dx).coerceIn(180f, (p.width - sticky.x - 16f).coerceAtLeast(180f))
            val nh = (dragStickyOrigH + dy).coerceIn(140f, (p.height - sticky.y - 16f).coerceAtLeast(140f))
            val scaleRatio = kotlin.math.sqrt(
                ((nw / dragStickyOrigW.coerceAtLeast(1f)) * (nh / dragStickyOrigH.coerceAtLeast(1f))).toDouble(),
            ).toFloat()
            val scaledFont = (dragStickyOrigFontSize * scaleRatio).coerceIn(10f, 72f)
            val newPaperRect = RectF(sticky.x, sticky.y, sticky.x + nw, sticky.y + nh)
            val canStretchAttached = dragStickyOrigRect.width() > 1f && dragStickyOrigRect.height() > 1f && dragStickyOrigItems.isNotEmpty()
            val updated = p.items.map { item ->
                when {
                    item is StickyItem && item.id == dragStickyId -> {
                        val (reflowed, nextIdx) = StickyPagination.reflowPagesForResize(item, nw, nh, scaledFont)
                        val activeTxt = reflowed.getOrElse(nextIdx) { item.text }
                        val optFont = StickyPagination.optimalFontSize(activeTxt, nw, nh, item.font)
                        item.copy(
                            w = nw,
                            h = nh,
                            fontSize = optFont,
                            text = activeTxt,
                            pages = reflowed,
                            currentPage = nextIdx,
                        )
                    }
                    canStretchAttached && item.id in dragStickyOrigItems -> {
                        dragStickyOrigItems[item.id]?.stretched(dragStickyOrigRect, newPaperRect) ?: item
                    }
                    else -> item
                }
            }
            pages = pages.toMutableList().also { it[dragStickyPage] = p.copy(items = updated) }
            layer.invalidate()
            return
        }
        val bw = sticky.bounds.width()
        val bh = sticky.bounds.height()
        val nx = (dragStickyOrigX + dx).coerceIn(16f, (p.width - bw - 16f).coerceAtLeast(16f))
        val ny = (dragStickyOrigY + dy).coerceIn(16f, (p.height - bh - 16f).coerceAtLeast(16f))
        val stepDx = nx - sticky.x
        val stepDy = ny - sticky.y
        val updated = p.items.map { item ->
            when {
                item is StickyItem && item.id == dragStickyId -> item.copy(x = nx, y = ny)
                item.id in dragStickyAttachedIds -> item.translated(stepDx, stepDy)
                else -> item
            }
        }
        pages = pages.toMutableList().also { it[dragStickyPage] = p.copy(items = updated) }
        layer.invalidate()
    }
    internal fun clearStickyDrag() {
        removeCallbacks(stickyHoldRunnable)
        dragStickyId = -1L
        dragStickyPage = -1
        dragStickyActive = false
        dragStickyResize = false
        dragStickyFromFinger = false
        dragStickyAttachedIds = emptySet()
        dragStickyOrigRect = RectF()
        dragStickyOrigItems = emptyMap()
        dragStickyWasExpanded = false
    }

    internal var dragCardResizeId: Long = -1L
    internal var dragCardResizePage: Int = -1
    internal var dragCardResizeIsDiagram: Boolean = false
    internal var dragCardResizeOrigW: Float = 0f
    internal var dragCardResizeOrigH: Float = 0f
    internal var dragCardResizeDownWx: Float = 0f
    internal var dragCardResizeDownWy: Float = 0f

    internal fun clearCardResizeDrag() {
        dragCardResizeId = -1L
        dragCardResizePage = -1
        dragCardResizeIsDiagram = false
    }

    internal fun hitCardResizeCorner(page: Int, wx: Float, wy: Float): Triple<Long, Boolean, Pair<Float, Float>>? {
        val items = pages.getOrNull(page)?.items ?: return null
        val zone = (42f / scale.coerceIn(0.4f, 2.5f)).coerceIn(28f, 64f)
        for (i in items.indices.reversed()) {
            val it = items[i]
            if (it is TableItem && !it.locked) {
                val r = it.raw
                if (wx in (r.right - zone)..(r.right + zone * 0.35f) && wy in (r.bottom - zone)..(r.bottom + zone * 0.35f)) {
                    return Triple(it.id, false, it.w to it.h)
                }
            } else if (it is DiagramItem && !it.locked) {
                val r = it.raw
                if (wx in (r.right - zone)..(r.right + zone * 0.35f) && wy in (r.bottom - zone)..(r.bottom + zone * 0.35f)) {
                    return Triple(it.id, true, it.w to it.h)
                }
            }
        }
        return null
    }

    internal fun startCardResize(page: Int, id: Long, isDiagram: Boolean, origW: Float, origH: Float, wx: Float, wy: Float) {
        dragCardResizeId = id
        dragCardResizePage = page
        dragCardResizeIsDiagram = isDiagram
        dragCardResizeOrigW = origW
        dragCardResizeOrigH = origH
        dragCardResizeDownWx = wx
        dragCardResizeDownWy = wy
        mode = Mode.ITEM_RESIZE
        buzz(HapticFeedbackConstants.CLOCK_TICK)
        host.beginEdit(page)
    }

    internal fun moveDraggedCardResize(screenX: Float, screenY: Float) {
        val p = pages.getOrNull(dragCardResizePage) ?: return
        val (wx, wy) = toLocal(screenX, screenY, dragCardResizePage)
        val dx = wx - dragCardResizeDownWx
        val dy = wy - dragCardResizeDownWy
        val updated = p.items.map { item ->
            if (item.id != dragCardResizeId) {
                item
            } else if (item is TableItem && !item.locked) {
                val nw = (dragCardResizeOrigW + dx).coerceIn(220f, (p.width - item.x - 16f).coerceAtLeast(220f))
                val nh = (dragCardResizeOrigH + dy).coerceIn(110f, (p.height - item.y - 16f).coerceAtLeast(110f))
                item.copy(w = nw, h = nh)
            } else if (item is DiagramItem && !item.locked) {
                val nw = (dragCardResizeOrigW + dx).coerceIn(240f, (p.width - item.x - 16f).coerceAtLeast(240f))
                val nh = (dragCardResizeOrigH + dy).coerceIn(180f, (p.height - item.y - 16f).coerceAtLeast(180f))
                item.copy(w = nw, h = nh)
            } else {
                item
            }
        }
        pages = pages.toMutableList().also { it[dragCardResizePage] = p.copy(items = updated) }
        layer.invalidate()
    }

    internal fun finishCardResize() {
        val p = pages.getOrNull(dragCardResizePage)
        if (p != null && dragCardResizeId != -1L) {
            updatePage(dragCardResizePage, p.items)
        }
        clearCardResizeDrag()
    }

    internal fun isTableCheckboxHit(table: TableItem, row: Int, col: Int, wx: Float): Boolean {
        val raw = table.cellText(row, col)
        if (!TableEngine.isCheckboxCell(raw)) return false
        if (table.headerRow && row == 0) return false
        val colW = table.w / table.cols.coerceAtLeast(1)
        val cellLeft = table.x + col * colW
        val parsed = TableEngine.parseCheckboxCell(raw)
        val hasLabel = parsed?.second?.isNotBlank() == true
        // If there is label text, tap in the left checkbox region toggles directly; pure checkbox cell toggles anywhere
        return !hasLabel || wx <= cellLeft + (colW * 0.42f).coerceIn(48f, 92f)
    }
    private var holdFired = false
    // Live hold-to-shape adjustment state while the pen/finger stays held down after snap
    private var holdShapeBasePts: List<List<Pt>> = emptyList()
    internal var holdShapeFillable: Boolean = false
    internal var holdShapeBrushTool: Tool = Tool.PEN
    private var holdShapeIsLine: Boolean = false
    private var holdShapeIsHighlighterLine: Boolean = false
    private var holdShapeAnchorX: Float = 0f
    private var holdShapeAnchorY: Float = 0f
    private var holdShapeRefDist: Float = 1f
    private var holdShapeRefAngle: Float = 0f
    private var lastMovePt: Pt? = null
    private var downTime = 0L
    private var lastCommittedInkUpTimeMs = 0L
    private var lastCommittedInkPage = -1
    private var lastCommittedInkBounds: RectF? = null
    private var downX = 0f
    private var downY = 0f
    private var sawStylus = false

    // finger gesture state
    internal var panLastX = 0f
    internal var panLastY = 0f
    internal var pinchStartDist = 0f
    internal var pinchStartScale = 1f
    /** True once two fingers zoomed in this gesture: then no page turning and no fling. */
    internal var pinched = false
    /** Fit size of the page the gesture started on, fixed for the whole pinch. */
    internal var gestureFit = 1f
    internal var maxFingers = 0
    internal var fingerDownTime = 0L
    internal var fingerMoved = false
    internal var fingerStartX = 0f
    internal var fingerStartY = 0f

    private val holdRunnable = Runnable { onHold() }

    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean = true

    private var stylusPointer = -1          // pointer id of the pen while it touches the screen
    internal var touchActive = false
    internal var pageAtGestureStart = 0
    internal var lastStylusTime = 0L
    internal var stylusHovering = false
    internal val stylusButtons = StylusButtonTracker()
    internal var lastHoverX = Float.NaN
    internal var lastHoverY = Float.NaN
    internal var lastStylusDeviceName = "Stylus"
    private var ignoreFingers = false       // swallow the rest of a palm / finger gesture
    internal var lastTapTime = 0L
    internal var lastTapX = 0f
    internal var lastTapY = 0f
    private var lastPenTapAt = 0L
    private var lastPenTapX = 0f
    private var lastPenTapY = 0f
    private var lastPenTapPage = -1
    private var penTapCount = 0

    private fun isPen(type: Int) = type == MotionEvent.TOOL_TYPE_STYLUS || type == MotionEvent.TOOL_TYPE_ERASER

    internal fun isStylusDeviceName(devName: String): Boolean {
        if (devName.isEmpty()) return false
        val n = devName.lowercase()
        return "s pen" in n || "spen" in n || "sec_e-pen" in n || "e-pen" in n ||
            "epen" in n || "wacom" in n || "stylus" in n || "active pen" in n ||
            "m-pencil" in n || "m-pen" in n || "huion" in n || "xp-pen" in n ||
            "gaomon" in n || "ugee" in n || "adonit" in n
    }

    /**
     * Universal stylus detector supporting modern EMR/AES/USI/MPP pens AND Samsung Galaxy Tab S7+ /
     * older digitizers (Samsung S Pen action codes 211..218, `sec_e-pen`, `SOURCE_STYLUS` /
     * `SOURCE_BLUETOOTH_STYLUS` with `TOOL_TYPE_UNKNOWN`, hardware tilt/barrel-button reports,
     * OTG drawing tablets, and dedicated pen digitizer input devices).
     */
    internal fun isStylusPointer(e: MotionEvent, pointerIndex: Int = 0): Boolean {
        val idx = pointerIndex.coerceIn(0, (e.pointerCount - 1).coerceAtLeast(0))
        val tt = e.getToolType(idx)
        if (isPen(tt)) return true
        if (e.actionMasked in 211..218) return true
        val hasExplicitStylusButton = (e.buttonState and StylusButtonTracker.STYLUS_ONLY_BUTTON_MASK) != 0 ||
            ((e.actionMasked == MotionEvent.ACTION_BUTTON_PRESS || e.actionMasked == MotionEvent.ACTION_BUTTON_RELEASE) &&
                (e.actionButton and StylusButtonTracker.STYLUS_ONLY_BUTTON_MASK) != 0)
        if (hasExplicitStylusButton && tt != MotionEvent.TOOL_TYPE_FINGER && tt != MotionEvent.TOOL_TYPE_MOUSE) return true
        // Never misclassify a desktop mouse right-click (TOOL_TYPE_MOUSE + BUTTON_SECONDARY) as a stylus.
        if (tt == MotionEvent.TOOL_TYPE_MOUSE) return false
        val src = e.source
        val hasStylusSource = (src and android.view.InputDevice.SOURCE_STYLUS) == android.view.InputDevice.SOURCE_STYLUS ||
            (src and android.view.InputDevice.SOURCE_BLUETOOTH_STYLUS) == android.view.InputDevice.SOURCE_BLUETOOTH_STYLUS
        if (hasStylusSource && tt != MotionEvent.TOOL_TYPE_FINGER) return true
        if (tt != MotionEvent.TOOL_TYPE_FINGER && e.getAxisValue(MotionEvent.AXIS_TILT, idx) > 0.01f) return true
        val devName = e.device?.name.orEmpty()
        if (tt != MotionEvent.TOOL_TYPE_FINGER && isStylusDeviceName(devName)) return true
        return false
    }

    internal var fingerContactPointer = -1
    private var fingerGrabPointer = -1
    private var selectionScrollPointer = -1
    private var selectionScrollX = 0f
    private var selectionScrollY = 0f
    private var selectionScrollStarted = false

    internal var dragScreenX = 0f
    internal var dragScreenY = 0f
    private var edgeScrollActive = false
    private var edgeScrollLastMs = 0L
    private var edgeEndHoldMs = 0L

    private val edgeScrollRunnable = object : Runnable {
        override fun run() {
            if (!edgeScrollActive || mode != Mode.MOVE || grab != Grab.MOVE) {
                edgeScrollActive = false
                return
            }
            if (selectionScrollPointer == -1 && width > 0 && height > 0) {
                val now = SystemClock.uptimeMillis()
                val dt = ((now - edgeScrollLastMs).coerceIn(1L, 48L)) / 16.667f
                edgeScrollLastMs = now
                val edge = 88f * density
                val vertical = settings.scroll == ScrollDirection.VERTICAL
                var dtx = 0f
                var dty = 0f
                if (vertical || isWhiteboard) {
                    if (dragScreenY < edge) {
                        val t = ((edge - dragScreenY) / edge).coerceIn(0f, 1f)
                        dty = (5f + 22f * t * t) * density * dt
                    } else if (dragScreenY > height - edge) {
                        val t = ((dragScreenY - (height - edge)) / edge).coerceIn(0f, 1f)
                        dty = -(5f + 22f * t * t) * density * dt
                    }
                }
                if (!vertical || isWhiteboard) {
                    if (dragScreenX < edge) {
                        val t = ((edge - dragScreenX) / edge).coerceIn(0f, 1f)
                        dtx = (5f + 24f * t * t) * density * dt
                    } else if (dragScreenX > width - edge) {
                        val t = ((dragScreenX - (width - edge)) / edge).coerceIn(0f, 1f)
                        dtx = -(5f + 24f * t * t) * density * dt
                    }
                }
                if (dtx != 0f || dty != 0f) {
                    val prevX = transX
                    val prevY = transY
                    transX += dtx
                    transY += dty
                    val pullingForward = (vertical && dty < 0f) || (!vertical && dtx < 0f)
                    clamp(allowPull = pullingForward && !isWhiteboard)
                    if (pullingForward && !isWhiteboard && pull >= pullTrigger * 0.65f) {
                        edgeEndHoldMs += (dt * 16.667f).toLong()
                        if (edgeEndHoldMs >= 380L) {
                            edgeEndHoldMs = 0L
                            host.onAddPageForDrop()
                            buzz(HapticFeedbackConstants.CLOCK_TICK)
                            clamp(allowPull = false)
                        }
                    } else {
                        edgeEndHoldMs = 0L
                    }
                    if (transX != prevX || transY != prevY) {
                        updateMatrix()
                        val (wx, wy) = toLocal(dragScreenX, dragScreenY, selectionPage)
                        updateGrab(wx, wy, scrollAtEdge = false)
                        layer.invalidate()
                        reportSelection()
                    }
                } else {
                    edgeEndHoldMs = 0L
                }
            } else {
                edgeScrollLastMs = SystemClock.uptimeMillis()
            }
            if (edgeScrollActive) postOnAnimation(this)
        }
    }

    internal fun startEdgeScroll(sx: Float, sy: Float) {
        dragScreenX = sx
        dragScreenY = sy
        edgeEndHoldMs = 0L
        if (!edgeScrollActive) {
            edgeScrollActive = true
            edgeScrollLastMs = SystemClock.uptimeMillis()
            removeCallbacks(edgeScrollRunnable)
            postOnAnimation(edgeScrollRunnable)
        }
    }

    internal fun stopEdgeScroll() {
        edgeScrollActive = false
        edgeEndHoldMs = 0L
        removeCallbacks(edgeScrollRunnable)
    }

    private fun scrollWhileHoldingSelection(event: MotionEvent, action: Int, holder: Int): Boolean {
        if (mode != Mode.MOVE || grab != Grab.MOVE) return false
        if (action == MotionEvent.ACTION_POINTER_DOWN && selectionScrollPointer == -1) {
            val i = event.actionIndex
            val palm = settings.palmRejection && event.getTouchMajor(i) > 36f * density
            if (!palm && event.getToolType(i) == MotionEvent.TOOL_TYPE_FINGER && event.getPointerId(i) != holder) {
                selectionScrollPointer = event.getPointerId(i)
                selectionScrollX = event.getX(i)
                selectionScrollY = event.getY(i)
                selectionScrollStarted = false
                scroller.forceFinished(true)
            }
        }
        if (action == MotionEvent.ACTION_POINTER_UP && event.getPointerId(event.actionIndex) == selectionScrollPointer) {
            selectionScrollPointer = -1
            val hIdx = event.findPointerIndex(holder)
            if (hIdx >= 0) {
                dragScreenX = event.getX(hIdx)
                dragScreenY = event.getY(hIdx)
                val (wx, wy) = toLocal(dragScreenX, dragScreenY, selectionPage)
                updateGrab(wx, wy, scrollAtEdge = false)
                layer.invalidate()
                reportSelection()
            }
            return true
        }
        val i = event.findPointerIndex(selectionScrollPointer)
        if (action != MotionEvent.ACTION_MOVE || i < 0) return i >= 0
        val x = event.getX(i)
        val y = event.getY(i)
        val dx = x - selectionScrollX
        val dy = y - selectionScrollY
        if (selectionScrollStarted || hypot(dx, dy) > effectiveTouchSlop) {
            selectionScrollStarted = true
            if (isWhiteboard || settings.scroll == ScrollDirection.HORIZONTAL) transX += dx
            if (isWhiteboard || settings.scroll == ScrollDirection.VERTICAL) transY += dy
            selectionScrollX = x
            selectionScrollY = y
            clamp(allowPull = !isWhiteboard)
            updateMatrix()
            val hIdx = event.findPointerIndex(holder)
            if (hIdx >= 0) {
                dragScreenX = event.getX(hIdx)
                dragScreenY = event.getY(hIdx)
                val (wx, wy) = toLocal(dragScreenX, dragScreenY, selectionPage)
                updateGrab(wx, wy, scrollAtEdge = false)
                layer.invalidate()
                reportSelection()
            }
        }
        return true
    }

    /**
     * Routing rules:
     *  1. The pen always wins. If a palm is already on the glass when the pen lands,
     *     the palm gesture is dropped and the pen draws.
     *  2. While the pen is down, fingers can scroll only during an active selection move.
     *  3. Fingers only draw when "Draw with stylus only" is off. Otherwise they scroll and zoom.
     *  4. Palm rejection: a finger that lands right after the pen was near is ignored.
     */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        recordLastTouchEvent(event)
        val reportedAction = event.actionMasked
        if (reportedAction == MotionEvent.ACTION_BUTTON_PRESS || reportedAction == MotionEvent.ACTION_BUTTON_RELEASE) {
            if (isStylusPointer(event, 0)) return dispatchGenericMotionEvent(event)
        }
        val action = if (stylusPointer != -1 && (reportedAction == 211 || reportedAction == 215))
            MotionEvent.ACTION_MOVE else normalizeStylusAction(event)
        if (action == event.actionMasked && action in MotionEvent.ACTION_DOWN..MotionEvent.ACTION_POINTER_UP) {
            predictor?.record(event)
        }
        val now = SystemClock.uptimeMillis()
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                touchActive = true
                // A swipe that starts while a page turn is still animating counts from its target page.
                pageAtGestureStart = if (isPageTurning()) lastTarget else currentIndex
                layer.invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> touchActive = false
        }
        // Ink link badges answer any finger or pen, even in read-only mode.
        if (action == MotionEvent.ACTION_DOWN && !capturing && !linkPicking &&
            effectiveTool(event) != Tool.ERASER) {
            linkAt(event.x, event.y)?.let { hit ->
                linkPress = hit; linkLongFired = false; linkPressX = event.x; linkPressY = event.y
                postDelayed(linkLongRunnable, 600)
                return true
            }
        }
        linkPress?.let { lp ->
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> if (hypot(event.x - linkPressX, event.y - linkPressY) > effectiveTouchSlop * 5) { removeCallbacks(linkLongRunnable); linkPress = null }
                MotionEvent.ACTION_UP -> { removeCallbacks(linkLongRunnable); linkPress = null; if (!linkLongFired) jumpTo(lp) }
                MotionEvent.ACTION_CANCEL -> { removeCallbacks(linkLongRunnable); linkPress = null }
            }
            return true
        }
        if (readOnly) { handleFingers(event, action); return true }
        val penIndex = (0 until event.pointerCount).firstOrNull { isStylusPointer(event, it) }
        if (penIndex != null) { sawStylus = true; lastStylusTime = now; lastPenTouchAt = now }
        if (action == MotionEvent.ACTION_POINTER_DOWN) removeCallbacks(penEmptyPressRunnable)
        if (fingerGrabPointer != -1) {
            val holder = fingerGrabPointer
            val index = event.findPointerIndex(holder)
            when {
                action == MotionEvent.ACTION_CANCEL || index < 0 -> cancelCurrent(event)
                action == MotionEvent.ACTION_UP || (action == MotionEvent.ACTION_POINTER_UP && event.actionIndex == index) -> {
                    if ((event.flags and MotionEvent.FLAG_CANCELED) != 0) cancelCurrent(event)
                    else handleDraw(event, MotionEvent.ACTION_UP, holder)
                    ignoreFingers = action == MotionEvent.ACTION_POINTER_UP
                }
                else -> {
                    val scrolling = scrollWhileHoldingSelection(event, action, holder)
                    if (action == MotionEvent.ACTION_MOVE) handleDraw(event, action, holder, scrollAtEdge = !scrolling)
                }
            }
            return true
        }

        // --- pen
        if (stylusPointer == -1 && penIndex != null) {
            val landing = action == MotionEvent.ACTION_DOWN ||
                (action == MotionEvent.ACTION_POINTER_DOWN && isStylusPointer(event, event.actionIndex))
            if (landing) {
                // Touching the glass cancels any pending hover button click immediately.
                pendingClick?.let { removeCallbacks(it) }; pendingClick = null
                // The hover preview must never stay behind as a ghost dot once the pen touches.
                clearHover()
                // Each pen keeps its own settings.
                event.device?.name?.takeIf { it.isNotBlank() }?.let { devName ->
                    lastStylusDeviceName = devName
                    penSide = host.penProfile(devName).sideButton
                }
                if (settings.penHaptics) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                host.onTextClear()
                host.onPenActive(true)
                // Preserve any active hover-to-touch side-button handoff when cancelling a palm/finger gesture!
                if (mode == Mode.PAN) endPan() else if (mode != Mode.NONE) cancelCurrent(event, preserveStylusHandoff = true)
                stylusPointer = event.getPointerId(if (action == MotionEvent.ACTION_DOWN) 0 else event.actionIndex)
                handleDraw(event, MotionEvent.ACTION_DOWN, stylusPointer)
                return true
            }
        }
        if (stylusPointer != -1) {
            val sIdx = event.findPointerIndex(stylusPointer)
            when {
                action == MotionEvent.ACTION_CANCEL -> {
                    touchActive = false
                    cancelCurrent(event)
                    stylusPointer = -1
                    ignoreFingers = event.pointerCount > 1
                    host.onPenActive(false)
                }
                sIdx < 0 -> {
                    touchActive = false
                    cancelCurrent(event)
                    stylusPointer = -1
                    host.onPenActive(false)
                }
                action == MotionEvent.ACTION_UP || (action == MotionEvent.ACTION_POINTER_UP && event.actionIndex == sIdx) -> {
                    touchActive = false
                    host.onPenActive(false)
                    if ((event.flags and MotionEvent.FLAG_CANCELED) != 0) cancelCurrent(event)
                    else handleDraw(event, MotionEvent.ACTION_UP, stylusPointer)
                    stylusPointer = -1
                    ignoreFingers = action == MotionEvent.ACTION_POINTER_UP
                }
                else -> {
                    val scrolling = scrollWhileHoldingSelection(event, action, stylusPointer)
                    if (action == MotionEvent.ACTION_MOVE) handleDraw(event, action, stylusPointer, scrollAtEdge = !scrolling)
                }
            }
            return true
        }

        // --- fingers
        if ((event.flags and MotionEvent.FLAG_CANCELED) != 0 &&
            (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL)
        ) {
            if (mode == Mode.PAN) endPan()
            cancelCurrent(event)
            host.onPenActive(false)
            ignoreFingers = action == MotionEvent.ACTION_POINTER_UP
            return true
        }
        val palmMs = (850L / settings.touchSensitivity.coerceIn(0.4f, 2.0f)).toLong()
        if (action == MotionEvent.ACTION_DOWN) {
            val isLargePalm = event.getTouchMajor(0) > 26f * density || event.getSize(0) > 0.08f
            ignoreFingers = settings.palmRejection && sawStylus && isLargePalm && (
                stylusHovering ||
                    (now - lastStylusTime < palmMs) ||
                    (isLargePalm && now - lastStylusTime < 2500L)
                )
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN && !ignoreFingers && settings.palmRejection && sawStylus) {
            val idx = event.actionIndex
            val isLargePalm = event.getTouchMajor(idx) > 26f * density || event.getSize(idx) > 0.08f
            if (isLargePalm && (stylusHovering || now - lastStylusTime < 2000L)) {
                return true
            }
        }
        if (ignoreFingers) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) ignoreFingers = false
            return true
        }
        if (action == MotionEvent.ACTION_DOWN && !capturing && !linkPicking && selection.isNotEmpty() && beginGrab(event.x, event.y)) {
            scroller.forceFinished(true)
            fingerGrabPointer = event.getPointerId(0)
            activePointer = fingerGrabPointer
            return true
        }
        if ((capturing || linkPicking) && event.pointerCount == 1 && mode != Mode.PAN) {
            handleDraw(event, action, event.getPointerId(0))
            return true
        }
        val fingerDraws = !settings.stylusOnly
        if (fingerDraws && mode != Mode.PAN) {
            if (event.pointerCount == 1) {
                if (action == MotionEvent.ACTION_DOWN) host.onPenActive(true)
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) host.onPenActive(false)
                handleDraw(event, action, event.getPointerId(0))
                return true
            }
            // A second finger while finger-drawing: switch to scroll / zoom.
            host.onPenActive(false)
            cancelCurrent(event)
            mode = Mode.PAN
            handleFingers(event, MotionEvent.ACTION_POINTER_DOWN)
            return true
        }
        if (action == MotionEvent.ACTION_DOWN) requestUnbufferedDispatch(event)
        handleFingers(event, action)
        return true
    }

    private fun endPan() {
        mode = Mode.NONE
        maxFingers = 0; fingerDownTime = 0L; pinchStartDist = 0f; pull = 0f
        velocity?.recycle(); velocity = null
        host.onZoom(null)
        clamp(); updateMatrix()
    }

    internal fun buzz(kind: Int = HapticFeedbackConstants.LONG_PRESS) {
        if (settings.haptics) performHapticFeedback(kind)
    }

    /** Legacy S Pen and older Wacom/EMR firmware report button-held & hover events with custom action codes 211-218. */
    private fun normalizeStylusAction(e: MotionEvent): Int = when (e.actionMasked) {
        211, 215 -> MotionEvent.ACTION_DOWN
        212, 216 -> MotionEvent.ACTION_UP
        213, 217 -> MotionEvent.ACTION_MOVE
        214, 218 -> MotionEvent.ACTION_CANCEL
        else -> e.actionMasked
    }

    internal fun sideButtonHeld(e: MotionEvent, pointerIndex: Int = 0): Boolean {
        val stylusDev = isStylusPointer(e, pointerIndex)
        return stylusButtons.isHeldInMotionEvent(e, isStylusDevice = stylusDev)
    }

    internal fun resolvedSideButtonAction(): SideButton = penSide ?: settings.sideButton

    private fun isSideButtonActiveOnDown(e: MotionEvent, safeIdx: Int): Boolean {
        val now = SystemClock.uptimeMillis()
        val isStylus = isStylusPointer(e, safeIdx)
        val liveHeld = stylusButtons.isHeldInMotionEvent(e, isStylusDevice = isStylus)
        return stylusButtons.isActiveOnStylusDown(
            nowMs = now,
            heldInDownEvent = liveHeld,
            isStylus = isStylus,
        )
    }

    private fun effectiveTool(e: MotionEvent, index: Int = 0, commitDown: Boolean = false): Tool {
        val safeIdx = index.coerceIn(0, (e.pointerCount - 1).coerceAtLeast(0))
        val normAction = normalizeStylusAction(e)
        val isDown = normAction == MotionEvent.ACTION_DOWN || normAction == MotionEvent.ACTION_POINTER_DOWN
        val heldNow = if (isDown) {
            isSideButtonActiveOnDown(e, safeIdx) || stylusButtons.isCurrentlyHeld()
        } else {
            sideButtonHeld(e, safeIdx) || stylusButtons.strokeSideButtonLatched
        }
        val sideAction = resolvedSideButtonAction()
        // Honor configured side-button action FIRST so older S Pens (Tab S7+/S6/Note) that report
        // TOOL_TYPE_ERASER alongside barrel-button hold still work when mapped to Lasso or None.
        if (isStylusPointer(e, safeIdx) && heldNow) {
            if (sideAction != SideButton.NONE) {
                if (commitDown) stylusButtons.commitStylusDown(latchedForSideAction = true)
                return when (sideAction) {
                    SideButton.ERASER -> Tool.ERASER
                    SideButton.LASSO -> Tool.LASSO
                    SideButton.NONE -> tool
                }
            }
            if (e.getToolType(safeIdx) == MotionEvent.TOOL_TYPE_ERASER) {
                if (commitDown) stylusButtons.commitStylusDown(latchedForSideAction = false)
                return tool
            }
        }
        // Pure physical tail-end eraser (Wacom / STAEDTLER Noris Jumbo) with no barrel button active.
        if (e.getToolType(safeIdx) == MotionEvent.TOOL_TYPE_ERASER) {
            if (commitDown) stylusButtons.commitStylusDown(latchedForSideAction = true)
            return Tool.ERASER
        }
        if (commitDown) stylusButtons.commitStylusDown(latchedForSideAction = false)
        return tool
    }


    private fun beginDrawDown(e: MotionEvent, pIdx: Int, pid: Int, px: Float, py: Float) {
        stylusButtons.strokeSideButtonLatched = false
        val (ddx, ddy) = toDoc(px, py)
        activePage = pageAt(ddx, ddy)
        points.clear()
        holdFired = false
        downTime = SystemClock.uptimeMillis(); downX = px; downY = py
        val (wx, wy) = toLocal(px, py, activePage)
        points += wx to wy
        lastMovePt = wx to wy

        // Inside an active Lasso selection, holding the stylus side button enables instant resize & rotate;
        // releasing the side button immediately commits and stops transform mode.
        val penButtonForTransform = selection.isNotEmpty() && !capturing && !linkPicking &&
            isStylusPointer(e, pIdx) && resolvedSideButtonAction() != SideButton.ERASER &&
            isSideButtonActiveOnDown(e, pIdx)
        if (penButtonForTransform) {
            penBtnTransformActive = true
            penBtnTransformSawLiveButton = sideButtonHeld(e, pIdx)
            selectionTransformEnabled = true
            stylusButtons.commitStylusDown(latchedForSideAction = true)
            strokeTool = Tool.LASSO
            if (beginGrab(px, py, allowPenFreeTransform = true)) {
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                layer.invalidate()
                return
            }
            penBtnTransformActive = false
            penBtnTransformSawLiveButton = false
            selectionTransformEnabled = false
        }

        val t = effectiveTool(e, pIdx, commitDown = true)
        strokeTool = t
        if (capturing) {
            mode = Mode.LASSO; capturingDrag = true
            lassoPoints.clear(); lassoPoints += px to py
            layer.lasso = lassoPoints; layer.startAnts()
            return
        }
        if (linkPicking) { mode = Mode.IGNORE; host.onLinkTarget(activePage, wx, wy); return }

        // Handles resize / rotate; touching inside the selection moves it, whatever the tool.
        if (selection.isNotEmpty() && t != Tool.ERASER && beginGrab(px, py)) return
        if (selection.isNotEmpty()) {
            val wasCircle = circleSelect
            clearSelection()
            // After circle-to-select, a tap outside just lets go and goes back to the pen (unless erasing).
            if (wasCircle && t != Tool.ERASER) { mode = Mode.IGNORE; return }
        }

        // Notein 1:1 Sticky Note direct canvas controls:
        // - Folded badge: quick tap expands; press & hold moves it (with its hidden ink attached).
        // - Expanded sticky: top-right controls (Pin / Edit / Fold), header bar drag moves it + attached ink,
        //   and bottom-right peel corner drags to freely resize width & height directly on paper!
        if (t in setOf(Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT, Tool.STICKY, Tool.TEXT, Tool.HIGHLIGHTER)) {
            val pageStickies = pages.getOrNull(activePage)?.items?.filterIsInstance<StickyItem>().orEmpty()
            // 1) Check bottom-right direct resize corner on expanded unpinned sticky notes first
            val resizeSticky = pageStickies.lastOrNull { s ->
                !s.collapsed && !s.pinned && StickyHitZones.resizeHitRect(s.raw).contains(wx, wy)
            }
            if (resizeSticky != null) {
                clearStickyDrag()
                dragStickyId = resizeSticky.id
                dragStickyPage = activePage
                dragStickyOrigX = resizeSticky.x
                dragStickyOrigY = resizeSticky.y
                dragStickyOrigW = resizeSticky.w
                dragStickyOrigH = resizeSticky.h
                dragStickyOrigFontSize = resizeSticky.fontSize
                dragStickyDownWx = wx
                dragStickyDownWy = wy
                dragStickyActive = true
                dragStickyResize = true
                dragStickyFromFinger = false
                dragStickyWasExpanded = true
                captureStickyResizeSnapshot()
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                host.beginEdit(activePage)
                mode = Mode.STICKY_DRAG
                return
            }

            // 2) Check collapsed Notein anchor pin (with generous zoom-aware touch padding), footer controls, or expanded header bar controls
            val hitFooterPrev = pageStickies.lastOrNull { s ->
                !s.collapsed && StickyHitZones.prevPageHitRect(s.raw)?.contains(wx, wy) == true
            }
            if (hitFooterPrev != null) {
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                host.onStickyFlipPage(activePage, hitFooterPrev, -1)
                mode = Mode.IGNORE
                return
            }
            val hitFooterNext = pageStickies.lastOrNull { s ->
                !s.collapsed && StickyHitZones.nextPageHitRect(s.raw)?.contains(wx, wy) == true
            }
            if (hitFooterNext != null) {
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                host.onStickyFlipPage(activePage, hitFooterNext, 1)
                mode = Mode.IGNORE
                return
            }
            val hitFooterPrevNote = pageStickies.lastOrNull { s ->
                !s.collapsed && StickyHitZones.prevNoteHitRect(s.raw)?.contains(wx, wy) == true
            }
            if (hitFooterPrevNote != null) {
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                host.onStickyJumpNote(activePage, hitFooterPrevNote, -1)
                mode = Mode.IGNORE
                return
            }
            val hitFooterNextNote = pageStickies.lastOrNull { s ->
                !s.collapsed && StickyHitZones.nextNoteHitRect(s.raw)?.contains(wx, wy) == true
            }
            if (hitFooterNextNote != null) {
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                host.onStickyJumpNote(activePage, hitFooterNextNote, 1)
                mode = Mode.IGNORE
                return
            }
            val hitFooterAdd = pageStickies.lastOrNull { s ->
                !s.collapsed && StickyHitZones.addPageHitRect(s.raw)?.contains(wx, wy) == true
            }
            if (hitFooterAdd != null) {
                buzz(HapticFeedbackConstants.CLOCK_TICK)
                host.onStickyAddPage(activePage, hitFooterAdd)
                mode = Mode.IGNORE
                return
            }

            val isDrawingTool = t in setOf(Tool.PEN, Tool.CRAYON, Tool.HIGHLIGHTER, Tool.AUTO_TEXT)
            val hitSticky = pageStickies.lastOrNull { s ->
                if (s.collapsed) {
                    if (isDrawingTool) s.raw.contains(wx, wy)
                    else StickyHitZones.collapsedHitRect(s.raw, scale).contains(wx, wy)
                } else {
                    s.raw.contains(wx, wy) && wy <= s.raw.top + StickyHitZones.HEADER_HIT_HEIGHT
                }
            }
            if (hitSticky != null) {
                if (hitSticky.collapsed) {
                    clearStickyDrag()
                    dragStickyId = hitSticky.id
                    dragStickyPage = activePage
                    dragStickyOrigX = hitSticky.x
                    dragStickyOrigY = hitSticky.y
                    dragStickyDownWx = wx
                    dragStickyDownWy = wy
                    dragStickyActive = false
                    dragStickyFromFinger = false
                    dragStickyWasExpanded = false
                    mode = Mode.STICKY_DRAG
                    return
                } else if (StickyHitZones.foldHitRect(hitSticky.raw).contains(wx, wy)) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyToggleCollapse(activePage, hitSticky)
                    mode = Mode.IGNORE
                    return
                } else if (StickyHitZones.editHitRect(hitSticky.raw).contains(wx, wy)) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyTap(activePage, wx, wy, hitSticky)
                    mode = Mode.IGNORE
                    return
                } else if (StickyHitZones.pinHitRect(hitSticky.raw)?.contains(wx, wy) == true) {
                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                    host.onStickyTogglePin(activePage, hitSticky)
                    mode = Mode.IGNORE
                    return
                } else if (!hitSticky.pinned) {
                    clearStickyDrag()
                    dragStickyId = hitSticky.id
                    dragStickyPage = activePage
                    dragStickyOrigX = hitSticky.x
                    dragStickyOrigY = hitSticky.y
                    dragStickyOrigW = hitSticky.w
                    dragStickyOrigH = hitSticky.h
                    dragStickyDownWx = wx
                    dragStickyDownWy = wy
                    dragStickyActive = false
                    dragStickyFromFinger = false
                    dragStickyWasExpanded = true
                    mode = Mode.STICKY_DRAG
                    return
                }
            }
        }

        when (t) {
            Tool.PEN, Tool.CRAYON, Tool.HIGHLIGHTER, Tool.AUTO_TEXT -> {
                if (t == Tool.PEN || t == Tool.CRAYON) {
                    val hitBox = pages.getOrNull(activePage)?.items?.filterIsInstance<WriteBoxItem>()?.lastOrNull { it.raw.contains(wx, wy) }
                    if (hitBox != null) {
                        removeCallbacks(autoConvertRunnable)
                        host.onSelectWriteBox(activePage, hitBox.id)
                    }
                }
                startInk(e, pid, t)
            }
            Tool.SHAPE -> if (host.shapeKind() == ShapeKind.AUTO) startInk(e, pid, t) else {
                mode = Mode.SHAPE_DRAG
                layer.shapePreview = null
            }
            Tool.ERASER -> {
                mode = Mode.ERASE
                syncFeel(); feelX = px; feelY = py; feelT = e.eventTime
                feel.start(PaperFeel.Texture.ERASER)
                host.beginEdit(activePage)
                lastErase = wx to wy
                eraseAt(wx, wy)
                layer.eraserAt = px to py
            }
            Tool.LASSO -> {
                mode = Mode.LASSO
                lassoPoints.clear(); lassoPoints += px to py
                layer.lasso = lassoPoints
                layer.startAnts()
            }
            Tool.LASER -> {
                mode = Mode.LASER
                layer.laserBegin(
                    toDoc(px, py),
                    settings.laserColor,
                    isDot = settings.laserMode == com.pronotes.app.data.LaserMode.DOT,
                )
            }
            Tool.TAPE -> { mode = Mode.TAPE; layer.tapePreview = null }
            Tool.MINDMAP -> {
                val p = pages.getOrNull(activePage)
                val allItems = p?.items ?: emptyList()
                val hidden = renderer?.hiddenMindNodeIds(allItems) ?: emptySet()
                val hit = allItems.lastOrNull { it is MindNodeItem && it.id !in hidden && it.bounds.contains(wx, wy) } as MindNodeItem?
                if (hit != null) {
                    dragMindId = hit.id
                    dragMindOrigX = hit.x
                    dragMindOrigY = hit.y
                    dragMindOrigPage = activePage
                    dragMindMoved = false
                    dragMindDownWx = wx
                    dragMindDownWy = wy
                    dragMindOrigPos = if (moveMindSubtree) {
                        val subIds = HashSet<Long>().apply { add(hit.id) }
                        var added = true
                        while (added) {
                            added = false
                            for (it in allItems) {
                                if (it is MindNodeItem && it.parentId in subIds && subIds.add(it.id)) added = true
                            }
                        }
                        allItems.filterIsInstance<MindNodeItem>().filter { it.id in subIds }.associate { it.id to (it.x to it.y) }
                    } else {
                        mapOf(hit.id to (hit.x to hit.y))
                    }
                    mode = Mode.MIND_DRAG
                } else {
                    mode = Mode.TAP
                }
            }
            Tool.TEXT -> {
                val allItems = pages.getOrNull(activePage)?.items ?: emptyList()
                val hitBox = allItems.filterIsInstance<WriteBoxItem>().lastOrNull { it.raw.contains(wx, wy) }
                if (hitBox != null) {
                    removeCallbacks(autoConvertRunnable)
                    host.onSelectWriteBox(activePage, hitBox.id)
                    // Tapping the top-right status badge toggles Ink/Text or converts immediately
                    if (wx >= hitBox.raw.right - 220f && wy <= hitBox.raw.top + 44f) {
                        buzz()
                        host.onWriteBoxDoubleTap(activePage, hitBox)
                        mode = Mode.IGNORE
                    } else {
                        // Write directly inside the box with real low-latency ink!
                        strokeTool = Tool.PEN
                        startInk(e, pid, Tool.PEN)
                    }
                } else {
                    val hitText = allItems.filterIsInstance<TextItem>().lastOrNull { it.bounds.contains(wx, wy) }
                    if (hitText != null) {
                        mode = Mode.TAP
                    } else {
                        mode = Mode.WRITE_BOX_DRAG
                        layer.writeBoxPreview = null
                    }
                }
            }
            Tool.STICKY, Tool.WEBLINK -> mode = Mode.TAP
            Tool.TABLE, Tool.DIAGRAM -> {
                val cardCorner = hitCardResizeCorner(activePage, wx, wy)
                if (cardCorner != null) {
                    val (cid, isDiag, origSize) = cardCorner
                    startCardResize(activePage, cid, isDiag, origSize.first, origSize.second, wx, wy)
                } else {
                    mode = Mode.TAP
                }
            }
            Tool.IMAGE, Tool.STICKER -> mode = Mode.IGNORE
        }
    }

    private fun handleDraw(e: MotionEvent, action: Int, pid: Int, scrollAtEdge: Boolean = true) {
        if (pages.isEmpty()) return
        val pIdx = e.findPointerIndex(pid).coerceAtLeast(0)
        val px = e.getX(pIdx)
        val py = e.getY(pIdx)
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                scroller.forceFinished(true)
                requestUnbufferedDispatch(e)
                activePointer = pid
                val now = SystemClock.uptimeMillis()
                // Circle to select: press and hold ANY part of the raw closed shape to convert it to a lasso selection.
                // Never intercept when the stylus side button or eraser end is active!
                val sideActionActive = e.getToolType(pIdx) == MotionEvent.TOOL_TYPE_ERASER ||
                    (isSideButtonActiveOnDown(e, pIdx) && resolvedSideButtonAction() != SideButton.NONE)
                val armed = settings.circleToLasso && !sideActionActive && circleDetector.tryArmHold(
                    px = px,
                    py = py,
                    nowMs = now,
                    isPen = isStylusPointer(e, pIdx) || !settings.stylusOnly,
                    density = density,
                    config = gestureConfig,
                ) { page, x, y ->
                    val a = floatArrayOf(x, y)
                    pageMatrix(page, tmpMatrix).mapPoints(a)
                    a[0] to a[1]
                }
                if (armed) {
                    armedDownEvent?.recycle()
                    armedDownEvent = MotionEvent.obtain(e)
                    mode = Mode.IGNORE
                    layer.invalidate()
                    postDelayed(circleHoldRunnable, gestureConfig.circleHoldDelayMs)
                    return
                }
                host.onCircleCandidate(null)
                beginDrawDown(e, pIdx, pid, px, py)
                if (isStylusPointer(e, pIdx) &&
                    mode == Mode.TAP &&
                    !capturing && !linkPicking && isEmptyPaper(activePage, px, py)
                ) postDelayed(penEmptyPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = e.findPointerIndex(activePointer).takeIf { it >= 0 } ?: return
                if (hypot(e.getX(idx) - downX, e.getY(idx) - downY) > effectiveTouchSlop) {
                    removeCallbacks(penEmptyPressRunnable)
                }
                if (circleDetector.isHoldArmed()) {
                    val eraserHeld = isStylusPointer(e, idx) && resolvedSideButtonAction() == SideButton.ERASER &&
                        (sideButtonHeld(e, idx) || stylusButtons.isCurrentlyHeld())
                    if (!eraserHeld && !circleDetector.shouldCancelHoldOnMove(e.getX(idx), e.getY(idx), holdSlopPx())) {
                        return
                    }
                    // Movement past slop: replay the preserved ACTION_DOWN first so zero initial points are dropped.
                    removeCallbacks(circleHoldRunnable)
                    circleDetector.reset()
                    host.onCircleCandidate(null)
                    val downEv = armedDownEvent
                    armedDownEvent = null
                    if (downEv != null) {
                        try {
                            val dIdx = downEv.findPointerIndex(activePointer).coerceAtLeast(0)
                            beginDrawDown(downEv, dIdx, activePointer, downEv.getX(dIdx), downEv.getY(dIdx))
                        } finally {
                            downEv.recycle()
                        }
                    } else {
                        beginDrawDown(e, idx, activePointer, e.getX(idx), e.getY(idx))
                    }
                    layer.invalidate()
                }
                when (mode) {
                    Mode.INK -> {
                        val isStylusOrEraser = isStylusPointer(e, idx) || e.getToolType(idx) == MotionEvent.TOOL_TYPE_ERASER
                        val sideHeldNow = isStylusOrEraser && (sideButtonHeld(e, idx) || stylusButtons.isCurrentlyHeld())
                        val sideAction = resolvedSideButtonAction()
                        val isPhysicalTailEraser = e.getToolType(idx) == MotionEvent.TOOL_TYPE_ERASER && !sideHeldNow
                        val switchToEraser = isPhysicalTailEraser || (sideHeldNow && sideAction == SideButton.ERASER)
                        val switchToLasso = !switchToEraser && sideHeldNow && sideAction == SideButton.LASSO
                        if (switchToEraser) {
                            stylusButtons.latchMidStroke()
                            cancelActiveWetStroke(e)
                            points.clear()
                            strokeTool = Tool.ERASER
                            mode = Mode.ERASE
                            syncFeel(); feelX = e.getX(idx); feelY = e.getY(idx); feelT = e.eventTime
                            feel.start(PaperFeel.Texture.ERASER)
                            host.beginEdit(activePage)
                            val (wx, wy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                            lastErase = wx to wy
                            eraseAt(wx, wy)
                            layer.eraserAt = e.getX(idx) to e.getY(idx)
                            layer.invalidate()
                            return
                        }
                        if (switchToLasso) {
                            stylusButtons.latchMidStroke()
                            cancelActiveWetStroke(e)
                            points.clear()
                            strokeTool = Tool.LASSO
                            mode = Mode.LASSO
                            lassoPoints.clear()
                            lassoPoints += e.getX(idx) to e.getY(idx)
                            layer.lasso = lassoPoints
                            layer.startAnts()
                            layer.invalidate()
                            return
                        }
                        val fx = e.getX(idx); val fy = e.getY(idx)
                        feel.move(hypot(fx - feelX, fy - feelY), e.eventTime - feelT)
                        feelX = fx; feelY = fy; feelT = e.eventTime
                        for (h in 0 until e.historySize) points += toLocal(e.getHistoricalX(idx, h), e.getHistoricalY(idx, h), activePage)
                        val cur = toLocal(e.getX(idx), e.getY(idx), activePage)
                        points += cur
                        trackHold(cur)
                        if (holdFired) return
                        val compat = compatLiveStroke
                        if (compat != null) {
                            val remapped = remapInkEvent(e, activePointer, isPredicted = false)
                            try {
                                appendCompatSamples(compat, remapped, activePointer)
                            } finally {
                                if (remapped !== e) remapped.recycle()
                            }
                            layer.invalidate()
                            return
                        }
                        val id = strokeId ?: return
                        val rawPredicted = predictor?.predict()
                        val validPredicted = rawPredicted?.takeIf { pred ->
                            val pIdx = pred.findPointerIndex(activePointer)
                            if (pIdx < 0) false
                            else hypot(pred.getX(pIdx) - fx, pred.getY(pIdx) - fy) <= 96f * density
                        }
                        if (rawPredicted != null && validPredicted == null) rawPredicted.recycle()
                        val remapped = remapInkEvent(e, activePointer, isPredicted = false)
                        val remappedPred = validPredicted?.let { remapInkEvent(it, activePointer, isPredicted = true) }
                        try {
                            wetInk.addToStroke(remapped, activePointer, id, remappedPred)
                        } finally {
                            if (remapped !== e) remapped.recycle()
                            if (remappedPred != null && remappedPred !== validPredicted) remappedPred.recycle()
                            validPredicted?.recycle()
                        }
                    }
                    Mode.ERASE -> {
                        // A recognized scribble erases its target once. The trailing lift must never become a free eraser.
                        feel.move(hypot(e.getX(idx) - feelX, e.getY(idx) - feelY), e.eventTime - feelT)
                        feelX = e.getX(idx); feelY = e.getY(idx); feelT = e.eventTime
                        for (h in 0 until e.historySize) {
                            val (hx, hy) = toLocal(e.getHistoricalX(idx, h), e.getHistoricalY(idx, h), activePage)
                            eraseAt(hx, hy)
                        }
                        val (wx, wy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                        eraseAt(wx, wy)
                        layer.eraserAt = e.getX(idx) to e.getY(idx)
                        layer.invalidate()
                    }
                    Mode.LASSO -> {
                        if (settings.lassoMode == com.pronotes.app.data.LassoMode.RECT || capturingDrag) {
                            val (sx, sy) = lassoPoints.first()
                            val cx = e.getX(idx); val cy = e.getY(idx)
                            lassoPoints.clear()
                            lassoPoints += listOf(sx to sy, cx to sy, cx to cy, sx to cy, sx to sy)
                        } else {
                            for (h in 0 until e.historySize) lassoPoints += e.getHistoricalX(idx, h) to e.getHistoricalY(idx, h)
                            lassoPoints += e.getX(idx) to e.getY(idx)
                        }
                        layer.invalidate()
                    }
                    Mode.MOVE -> {
                        if (penBtnTransformActive && isStylusPointer(e, idx)) {
                            val liveHeld = sideButtonHeld(e, idx)
                            if (liveHeld) {
                                penBtnTransformSawLiveButton = true
                            } else if (penBtnTransformSawLiveButton) {
                                // Releasing the pen side button immediately commits and stops resize/rotate mode.
                                commitMove()
                                penBtnTransformActive = false
                                penBtnTransformSawLiveButton = false
                                selectionTransformEnabled = false
                                mode = Mode.IGNORE
                                buzz(HapticFeedbackConstants.CLOCK_TICK)
                                layer.invalidate()
                                return
                            }
                        }
                        val sx = e.getX(idx)
                        val sy = e.getY(idx)
                        dragScreenX = sx
                        dragScreenY = sy
                        val (wx, wy) = toLocal(sx, sy, selectionPage)
                        updateGrab(wx, wy, scrollAtEdge = false)
                        layer.invalidate()
                        reportSelection()
                    }
                    Mode.LASER -> {
                        for (h in 0 until e.historySize) layer.laserAdd(toDoc(e.getHistoricalX(idx, h), e.getHistoricalY(idx, h)))
                        layer.laserAdd(toDoc(e.getX(idx), e.getY(idx)))
                    }
                    Mode.SHAPE_DRAG -> {
                        val (sx, sy) = points.first()
                        val (cx, cy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                        layer.shapePreview = runCatching { ShapeBuilder.build(host.shapeKind(), sx, sy, cx, cy) }.getOrNull() ?: layer.shapePreview
                        layer.invalidate()
                    }
                    Mode.HOLD_SHAPE_ADJUST -> {
                        val (cx, cy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                        updateHoldShapePreview(cx, cy)
                        layer.invalidate()
                    }
                    Mode.WRITE_BOX_DRAG -> {
                        val (wx, wy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                        val (x0, y0) = points.first()
                        if (hypot(wx - x0, wy - y0) > 16f) {
                            val page = pages[activePage]
                            val l = min(x0, wx).coerceIn(20f, page.width - 180f)
                            val r = max(x0, wx).coerceIn(l + 160f, page.width - 20f)
                            val t = min(y0, wy).coerceIn(20f, page.height - 110f)
                            val b = max(y0, wy).coerceIn(t + 90f, page.height - 20f)
                            layer.writeBoxPreview = RectF(l, t, r, b)
                            layer.invalidate()
                        }
                    }
                    Mode.TAPE -> {
                        when (host.tapeMode()) {
                            TapeMode.FREEHAND -> {
                                for (h in 0 until e.historySize) points += toLocal(e.getHistoricalX(idx, h), e.getHistoricalY(idx, h), activePage)
                                points += toLocal(e.getX(idx), e.getY(idx), activePage)
                                layer.tapeFree = ArrayList(points)
                            }
                            TapeMode.RECTANGLE -> {
                                val (sx, sy) = points.first()
                                val (cx, cy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                                layer.tapePreview = RectF(min(sx, cx), min(sy, cy), max(sx, cx), max(sy, cy))
                            }
                            TapeMode.STRAIGHT -> {
                                val (sx, sy) = points.first()
                                val (cx, cy) = toLocal(e.getX(idx), e.getY(idx), activePage)
                                layer.tapePreview = tapeRect(sx, sy, cx, cy)
                            }
                        }
                        layer.invalidate()
                    }
                    Mode.MIND_DRAG -> {
                        val (wx, wy) = toLocal(e.getX(idx), e.getY(idx), dragMindOrigPage)
                        val dx = wx - dragMindDownWx
                        val dy = wy - dragMindDownWy
                        if (!dragMindMoved && hypot(dx, dy) * scale > effectiveTouchSlop * 0.6f) {
                            dragMindMoved = true
                            host.beginEdit(dragMindOrigPage)
                        }
                        if (dragMindMoved) {
                            val p = pages.getOrNull(dragMindOrigPage) ?: return
                            val updated = p.items.map { item ->
                                val orig = if (item is MindNodeItem) dragMindOrigPos[item.id] else null
                                if (item is MindNodeItem && orig != null) {
                                    var nx = orig.first + dx
                                    var ny = orig.second + dy
                                    if (!p.isWhiteboard) {
                                        val maxX = (p.width - item.w - 56f).coerceAtLeast(56f)
                                        val maxY = (p.height - item.h - 56f).coerceAtLeast(56f)
                                        nx = nx.coerceIn(56f, maxX)
                                        ny = ny.coerceIn(56f, maxY)
                                    }
                                    item.copy(x = nx, y = ny)
                                } else item
                            }
                            pages = pages.toMutableList().also { it[dragMindOrigPage] = p.copy(items = updated) }
                            layer.invalidate()
                        }
                    }
                    Mode.STICKY_DRAG -> {
                        if (dragStickyActive) {
                            moveDraggedSticky(e.getX(idx), e.getY(idx))
                        } else if (hypot(e.getX(idx) - downX, e.getY(idx) - downY) > effectiveTouchSlop * 0.7f) {
                            val sticky = draggedSticky()
                            if (sticky != null && !sticky.pinned) {
                                captureStickyAttachments()
                                dragStickyActive = true
                                buzz(HapticFeedbackConstants.CLOCK_TICK)
                                host.beginEdit(dragStickyPage)
                                moveDraggedSticky(e.getX(idx), e.getY(idx))
                            }
                        }
                    }
                    Mode.ITEM_RESIZE -> {
                        moveDraggedCardResize(e.getX(idx), e.getY(idx))
                    }
                    else -> Unit
                }
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(holdRunnable)
                feel.stop()
                if (mode == Mode.INK && feel.sound) feel.cue(PaperFeel.Cue.LIFT)
                if (circleDetector.isHoldArmed()) {
                    circleDetector.reset()
                    removeCallbacks(circleHoldRunnable)
                    armedDownEvent?.recycle(); armedDownEvent = null
                    host.onCircleCandidate(null)
                    clearTransientExitState(cancelWetEvent = null, clearWet = false)
                    assertNoSurvivingWetStroke("pen-up", null)
                    return
                }
                val isTap = SystemClock.uptimeMillis() - downTime < 350 && hypot(px - downX, py - downY) < effectiveTouchSlop
                val upStrokeId = strokeId
                when (mode) {
                    Mode.INK -> finishInk(e, isTap)
                    Mode.ERASE -> {
                        layer.eraserAt = null
                        layer.invalidate()
                        if (strokeTool == Tool.ERASER && tool == Tool.ERASER) host.onEraserLifted()
                    }
                    Mode.LASSO -> {
                        val drawnScreen = ArrayList(lassoPoints)
                        val local = lassoPoints.map { toLocal(it.first, it.second, activePage) }
                        layer.lasso = null
                        layer.stopAnts()
                        if (capturingDrag) {
                            capturingDrag = false
                            if (local.size > 3) {
                                val r = RectF(local.minOf { it.first }, local.minOf { it.second }, local.maxOf { it.first }, local.maxOf { it.second })
                                if (r.width() > 20f && r.height() > 20f) host.onAreaPicked(activePage, r)
                            }
                        } else {
                            val dragLen = if (local.size > 1) pathLength(local) else 0f
                            if (isTap || local.size <= 3 || dragLen < 18f / scale.coerceAtLeast(0.25f)) {
                                // Tap-to-select in Lasso mode: pick the topmost selectable item under the tap.
                                val (wx, wy) = toLocal(px, py, activePage)
                                val hitId = topSelectableItemAt(activePage, wx, wy)
                                if (hitId != null) {
                                    selectItems(activePage, setOf(hitId), outline = null)
                                    buzz(HapticFeedbackConstants.CLOCK_TICK)
                                } else {
                                    clearSelection()
                                }
                            } else {
                                val outlinePts = local.takeIf { settings.lassoMode != com.pronotes.app.data.LassoMode.RECT }
                                select(
                                    activePage,
                                    Lasso(local, settings.lassoTouching, minInside = 0.24f),
                                    outline = outlinePts,
                                )
                                if (drawnScreen.size >= 4) {
                                    layer.playLassoMorph(drawnScreen) {}
                                }
                            }
                        }
                        layer.invalidate()
                    }
                    Mode.MOVE -> {
                        commitMove()
                        if (penBtnTransformActive) {
                            penBtnTransformActive = false
                            penBtnTransformSawLiveButton = false
                            selectionTransformEnabled = false
                        }
                    }
                    Mode.LASER -> laserUp()
                    Mode.SHAPE_DRAG -> {
                        // Build from the final pen position, so a quick flick still makes a full-size shape.
                        val (sx, sy) = points.first()
                        val (ex, ey) = toLocal(px, py, activePage)
                        val shapes = (if (hypot(ex - sx, ey - sy) >= 6f) runCatching { ShapeBuilder.build(host.shapeKind(), sx, sy, ex, ey) }.getOrNull() else null)
                            ?: layer.shapePreview
                        layer.shapePreview = null
                        val moved = hypot(px - downX, py - downY) > effectiveTouchSlop * 0.6f
                        if (shapes != null && (!isTap || moved)) addShapes(shapes, fillable = host.shapeKind().closed)
                        layer.invalidate()
                    }
                    Mode.HOLD_SHAPE_ADJUST -> {
                        val (ex, ey) = toLocal(px, py, activePage)
                        updateHoldShapePreview(ex, ey)
                        val finalShapes = layer.shapePreview ?: holdShapeBasePts
                        layer.shapePreview = null
                        holdShapeBasePts = emptyList()
                        if (finalShapes.isNotEmpty()) {
                            if (holdShapeIsHighlighterLine) {
                                val line = finalShapes.first()
                                if (line.size >= 2) addStraightHighlight(line.first(), line.last())
                            } else {
                                addShapes(
                                    shapes = finalShapes,
                                    fillable = holdShapeFillable,
                                    brushTool = holdShapeBrushTool,
                                )
                            }
                        }
                        layer.invalidate()
                    }
                    Mode.WRITE_BOX_DRAG -> {
                        layer.writeBoxPreview = null
                        val (wx, wy) = toLocal(px, py, activePage)
                        val (x0, y0) = points.first()
                        val page = pages[activePage]
                        val dragged = hypot(wx - x0, wy - y0) > 28f
                        val boxW = if (dragged) abs(wx - x0).coerceIn(240f, page.width - 40f) else 560f.coerceAtMost(page.width - 64f)
                        val boxH = if (dragged) abs(wy - y0).coerceIn(100f, page.height - 40f) else 160f
                        val boxX = (if (dragged) min(x0, wx) else (x0 - 24f)).coerceIn(24f, (page.width - boxW - 24f).coerceAtLeast(24f))
                        val boxY = (if (dragged) min(y0, wy) else (y0 - 24f)).coerceIn(24f, (page.height - boxH - 24f).coerceAtLeast(24f))
                        buzz(HapticFeedbackConstants.CLOCK_TICK)
                        host.onTextBoxPlace(activePage, boxX, boxY, boxW, boxH)
                        layer.invalidate()
                    }
                    Mode.TAPE -> {
                        val r = layer.tapePreview
                        val free = layer.tapeFree
                        layer.tapePreview = null; layer.tapeFree = null
                        val (wx, wy) = toLocal(px, py, activePage)
                        when {
                            isTap -> toggleTapeAt(activePage, wx, wy)
                            free != null && pathLength(free) > 24f -> {
                                // Light smoothing so the tape edge is not jittery.
                                val pts = simplifyForTape(free)
                                val abs = FloatArray(pts.size * 2).also { a -> pts.forEachIndexed { k, (x, y) -> a[k * 2] = x; a[k * 2 + 1] = y } }
                                val p = pages[activePage]
                                host.beginEdit(activePage)
                                updatePage(activePage, p.items + freehandTape(ItemIds.next(), abs, host.tapeColor(), 46f, host.tapePattern()))
                            }
                            r != null -> addTape(r)
                            else -> toggleTapeAt(activePage, wx, wy)
                        }
                        layer.invalidate()
                    }
                    Mode.MIND_DRAG -> {
                        val p = pages.getOrNull(dragMindOrigPage)
                        if (dragMindMoved && p != null) {
                            updatePage(dragMindOrigPage, p.items)
                        } else if (p != null) {
                            val node = p.items.firstOrNull { it is MindNodeItem && it.id == dragMindId } as MindNodeItem?
                            val (wx, wy) = toLocal(px, py, dragMindOrigPage)
                            host.onMindMapTap(dragMindOrigPage, wx, wy, node)
                        }
                        dragMindId = -1L
                        dragMindMoved = false
                        dragMindOrigPos = emptyMap()
                    }
                    Mode.STICKY_DRAG -> {
                        removeCallbacks(stickyHoldRunnable)
                        val sp = pages.getOrNull(dragStickyPage)
                        if (dragStickyActive && sp != null) {
                            updatePage(dragStickyPage, sp.items)
                        } else if (sp != null) {
                            val sticky = sp.items.filterIsInstance<StickyItem>().firstOrNull { it.id == dragStickyId }
                            if (sticky != null) {
                                buzz(HapticFeedbackConstants.CLOCK_TICK)
                                if (sticky.collapsed) {
                                    host.onStickyToggleCollapse(dragStickyPage, sticky)
                                } else {
                                    val (wx, wy) = toLocal(px, py, dragStickyPage)
                                    host.onStickyTap(dragStickyPage, wx, wy, sticky)
                                }
                            }
                        }
                        clearStickyDrag()
                    }
                    Mode.ITEM_RESIZE -> {
                        finishCardResize()
                    }
                    Mode.TAP -> {
                        val (wx, wy) = toLocal(px, py, activePage)
                        val items = pages[activePage].items
                        when (strokeTool) {
                            Tool.TEXT -> {
                                val hit = items.lastOrNull { it is TextItem && it.bounds.contains(wx, wy) } as TextItem?
                                host.onTextTap(activePage, wx, wy, hit)
                            }
                            Tool.WEBLINK -> {
                                val hit = items.lastOrNull { it is WebLinkItem && it.bounds.contains(wx, wy) } as WebLinkItem?
                                if (hit != null && wx >= hit.bounds.right - 56f && wy <= hit.bounds.top + 56f) {
                                    host.onOpenUrl(hit.url)
                                } else {
                                    host.onWebLinkTap(activePage, wx, wy, hit)
                                }
                            }
                            Tool.MINDMAP -> {
                                val hidden = renderer?.hiddenMindNodeIds(items) ?: emptySet()
                                val hit = items.lastOrNull { it is MindNodeItem && it.id !in hidden && it.bounds.contains(wx, wy) } as MindNodeItem?
                                layer.pulseTouch(px, py)
                                host.onMindMapTap(activePage, wx, wy, hit)
                            }
                            Tool.TABLE -> {
                                val hit = items.filterIsInstance<TableItem>().lastOrNull { it.bounds.contains(wx, wy) }
                                buzz(HapticFeedbackConstants.CLOCK_TICK)
                                layer.pulseTouch(px, py, hit?.color ?: 0xFF2563EB.toInt())
                                if (hit != null) {
                                    val (r, c) = hit.cellAt(wx, wy) ?: (0 to 0)
                                    if (isTableCheckboxHit(hit, r, c, wx)) {
                                        host.onTableCheckboxToggle(activePage, hit, r, c)
                                    } else {
                                        host.onTableTap(activePage, hit, r, c)
                                    }
                                } else {
                                    host.onTableToolTap(activePage, wx, wy)
                                }
                            }
                            Tool.DIAGRAM -> {
                                val hit = items.filterIsInstance<DiagramItem>().lastOrNull { it.bounds.contains(wx, wy) }
                                buzz(HapticFeedbackConstants.CLOCK_TICK)
                                layer.pulseTouch(px, py, hit?.color ?: 0xFF7C3AED.toInt())
                                if (hit != null) {
                                    host.onDiagramTap(activePage, hit)
                                } else {
                                    host.onDiagramToolTap(activePage, wx, wy)
                                }
                            }
                            else -> {
                                val hit = items.lastOrNull {
                                    it is StickyItem && (if (it.collapsed) StickyHitZones.collapsedHitRect(it.raw, scale).contains(wx, wy) else it.bounds.contains(wx, wy))
                                } as StickyItem?
                                layer.pulseTouch(px, py, hit?.color ?: 0xFFF59E0B.toInt())
                                val lineHit = hit?.takeIf { !it.collapsed }?.let { findStickyChecklistLine(it, wx, wy) }
                                if (hit != null && lineHit != null) host.onStickyChecklistToggle(activePage, hit, lineHit)
                                else host.onStickyTap(activePage, wx, wy, hit)
                            }
                        }
                    }
                    else -> Unit
                }
                stylusButtons.onStylusUp(SystemClock.uptimeMillis(), sideButtonHeld(e, pIdx))
                clearTransientExitState(cancelWetEvent = null, clearWet = false, preserveStylusHandoff = true)
                assertNoSurvivingWetStroke("pen-up", upStrokeId)
            }
            MotionEvent.ACTION_CANCEL -> { cancelCurrent(e) }
        }
    }

    internal val feel = PaperFeel(context, this)
    internal fun syncFeel() { feel.sound = settings.paperSound; feel.haptics = settings.paperHaptics; feel.volume = settings.paperVolume }
    private var feelX = 0f
    private var feelY = 0f
    private var feelT = 0L

    private val stylusKeyHandler: (KeyEvent) -> Boolean = { keyEvent -> handleStylusKeyEvent(keyEvent) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        StylusKeyBridge.register(stylusKeyHandler)
        com.pronotes.app.ui.DisplayRefreshController.boostViewTree(this, settings.screenRefreshRate)
    }

    override fun onDetachedFromWindow() {
        StylusKeyBridge.unregister(stylusKeyHandler)
        super.onDetachedFromWindow()
        stopScrollAnimations()
        removeCallbacks(detailRunnable)
        removeCallbacks(holdRunnable)
        removeCallbacks(circleHoldRunnable)
        removeCallbacks(stickyHoldRunnable)
        removeCallbacks(autoConvertRunnable)
        removeCallbacks(linkLongRunnable)
        removeCallbacks(textPressRunnable)
        removeCallbacks(penEmptyPressRunnable)
        removeCallbacks(hoverTimeout)
        removeCallbacks(wetAssertionRunnable)
        stopEdgeScroll()
        pendingClick?.let { removeCallbacks(it) }; pendingClick = null
        zoomAnim?.cancel(); zoomAnim = null
        layer.stopAnts()
        velocity?.recycle(); velocity = null
        armedDownEvent?.recycle(); armedDownEvent = null
        lastTouchEvent?.recycle(); lastTouchEvent = null
        feel.release()
    }

    private var inkFiltX = Float.NaN
    private var inkFiltY = Float.NaN
    private var inkPrevRawX = Float.NaN
    private var inkPrevRawY = Float.NaN
    private var inkFiltDx = 0f
    private var inkFiltDy = 0f
    private var inkLastTimeMs = -1L
    private var inkLastPressure = Float.NaN
    private var inkLastTilt = Float.NaN
    private var inkSawVariablePressure = false
    private var inkFirstPressure = Float.NaN
    private var inkPressureMin = 0f
    private var inkPressureRange = 1f
    private var inkHasHardwarePressure = true
    private val remapPropsPool = Array(16) { MotionEvent.PointerProperties() }
    private val remapCoordsPool = Array(16) { MotionEvent.PointerCoords() }

    /** Time-invariant exponential smoothing factor alpha(dtSec, cutoffHz) for the 1€ Filter. */
    private fun oneEuroAlpha(dtSec: Float, cutoffHz: Float): Float {
        val tau = 1f / (2f * Math.PI.toFloat() * cutoffHz.coerceAtLeast(0.5f))
        return (1f / (1f + tau / dtSec)).coerceIn(0.08f, 1f)
    }

    /**
     * Universal high-frequency stylus remapper preserving 100% of batched historical samples (60Hz–360Hz+).
     * Uses a sample-rate-independent One-Euro (1€) filter for zero-lag fast strokes and jitter-free slow writing,
     * normalizes OEM stylus pressure ranges (S-Pen, USI, MPP, Lenovo, Xiaomi, passive/capacitive styluses),
     * enforces monotonic timestamps to eliminate digitizer kinks, and keeps predicted events strictly read-only.
     */
    private fun remapInkEvent(e: MotionEvent, pid: Int, isPredicted: Boolean = false): MotionEvent {
        val td = settings.toolDefaults
        val isDrawingTool = strokeTool == Tool.PEN ||
            strokeTool == Tool.CRAYON ||
            strokeTool == Tool.AUTO_TEXT ||
            strokeTool == Tool.HIGHLIGHTER ||
            strokeTool == Tool.SHAPE
        if (!isDrawingTool) return e
        val idx = e.findPointerIndex(pid)
        val count = e.pointerCount
        if (idx < 0 || count <= 0 || count > remapPropsPool.size) return e

        val props = if (count == remapPropsPool.size) remapPropsPool else Array(count) { remapPropsPool[it] }
        val coords = if (count == remapCoordsPool.size) remapCoordsPool else Array(count) { remapCoordsPool[it] }
        for (i in 0 until count) e.getPointerProperties(i, props[i])

        val isStylus = isStylusPointer(e, idx)
        if (isStylus && props[idx].toolType != MotionEvent.TOOL_TYPE_ERASER) {
            // Normalize legacy TOOL_TYPE_UNKNOWN / OTG tablet tool types so Jetpack Ink applies full stylus fidelity
            props[idx].toolType = MotionEvent.TOOL_TYPE_STYLUS
        }
        val isPressureTool = strokeTool == Tool.PEN || strokeTool == Tool.CRAYON || strokeTool == Tool.AUTO_TEXT
        val sens = td.pressureSensitivity.coerceIn(0.3f, 2.0f)
        val gamma = (1.0 / sens.toDouble()).coerceIn(0.45, 2.20)
        val userStab = td.penStabilization.coerceIn(0f, 1f)
        // Light baseline micro-jitter removal even at 0 stabilization so every stylus draws cleanly;
        // scales smoothly with user stabilization without adding lag on fast strokes.
        val effStab = if (isPressureTool) (0.14f + userStab * 0.86f).coerceIn(0.14f, 1f) else 0.18f
        val minCutoffHz = (14.5f - effStab * 11.2f).coerceIn(2.6f, 16f)
        val betaSlope = (0.018f - effStab * 0.011f).coerceIn(0.005f, 0.024f)
        val actionMasked = normalizeStylusAction(e)
        val remappedAction = if (actionMasked == e.actionMasked) e.action else actionMasked

        var curPressure = inkLastPressure
        var curTilt = inkLastTilt
        var curFiltX = inkFiltX
        var curFiltY = inkFiltY
        var curPrevRawX = inkPrevRawX
        var curPrevRawY = inkPrevRawY
        var curFiltDx = inkFiltDx
        var curFiltDy = inkFiltDy
        var curTimeMs = inkLastTimeMs
        var curSawVarP = inkSawVariablePressure
        var curFirstP = inkFirstPressure
        val invDensity = 1f / density.coerceAtLeast(1f)

        fun applyRemapToTarget(
            target: MotionEvent.PointerCoords,
            rawAxisP: Float,
            sampleTimeMs: Long,
            isDown: Boolean,
            isMove: Boolean,
            isUp: Boolean,
        ): Long {
            val monoTime = when {
                isDown || curTimeMs < 0L -> sampleTimeMs
                sampleTimeMs <= curTimeMs -> curTimeMs + 1L
                else -> sampleTimeMs
            }
            val dtSec = if (isDown || curTimeMs < 0L) 0.008f else ((monoTime - curTimeMs).coerceIn(1L, 50L) / 1000f)

            var speedDpPerSec = 0f
            if (isDown || curFiltX.isNaN() || curFiltY.isNaN()) {
                curFiltX = target.x
                curFiltY = target.y
                curPrevRawX = target.x
                curPrevRawY = target.y
                curFiltDx = 0f
                curFiltDy = 0f
            } else if (isMove || isUp) {
                val rawDx = (target.x - curPrevRawX) * invDensity / dtSec
                val rawDy = (target.y - curPrevRawY) * invDensity / dtSec
                val dAlpha = oneEuroAlpha(dtSec, 24f)
                curFiltDx += (rawDx - curFiltDx) * dAlpha
                curFiltDy += (rawDy - curFiltDy) * dAlpha
                speedDpPerSec = hypot(curFiltDx, curFiltDy)
                val cutoff = minCutoffHz + betaSlope * speedDpPerSec
                val posAlpha = if (isUp) 0.85f else oneEuroAlpha(dtSec, cutoff)
                // Gently damp speculative predicted points at low speeds to eliminate rubber-band overshoot.
                val finalAlpha = if (isPredicted) (posAlpha * (0.45f + (speedDpPerSec / 650f).coerceIn(0f, 0.45f))) else posAlpha
                curPrevRawX = target.x
                curPrevRawY = target.y
                curFiltX += (target.x - curFiltX) * finalAlpha
                curFiltY += (target.y - curFiltY) * finalAlpha
                target.x = curFiltX
                target.y = curFiltY
            }

            if (isPressureTool) {
                val activePen = if (strokeTool == Tool.PEN || strokeTool == Tool.AUTO_TEXT) host.activePenType() else null
                // Helper: Android MotionEvent pressure is usually already normalized to [0..1] even when
                // InputDevice.getMotionRange(AXIS_PRESSURE) reports 4096 (common on Samsung S Pen kernels).
                fun normalizeStylusPressure(rawVal: Float): Float {
                    if (!rawVal.isFinite()) return 0.5f
                    val v = rawVal.coerceAtLeast(0f)
                    val norm = if (v > 1.15f && inkPressureRange > 1.5f) {
                        ((v - inkPressureMin) / inkPressureRange).coerceIn(0f, 1f)
                    } else {
                        v.coerceIn(0f, 1f)
                    }
                    return norm
                }

                if (!td.pressureEnabled || activePen == PenType.FINELINER || activePen == PenType.DASHED) {
                    target.pressure = 0.5f
                    curPressure = 0.5f
                } else if (activePen == PenType.LETTERING) {
                    // Authentic hand-lettering contrast: bold thick downstrokes, razor-thin hairline upstrokes + real S Pen pressure.
                    val vertSpeed = if (isDown) 0f else curFiltDy
                    val dirWeight = when {
                        vertSpeed > 28f -> (0.76f + (vertSpeed / 900f).coerceIn(0f, 0.24f))
                        vertSpeed < -28f -> (0.08f + (1f - ((-vertSpeed) / 700f).coerceIn(0f, 1f)) * 0.14f)
                        else -> 0.44f
                    }
                    val rawCandidate = if (rawAxisP > 0.0005f) rawAxisP else target.pressure
                    val normRaw = normalizeStylusPressure(rawCandidate)
                    if (isStylus && curFirstP.isNaN() && normRaw > 0.002f) {
                        curFirstP = normRaw
                    } else if (isStylus && !curFirstP.isNaN() && abs(normRaw - curFirstP) > 0.015f) {
                        curSawVarP = true
                    }
                    val targetP = if (isStylus && inkHasHardwarePressure) {
                        val hwCurved = Math.pow(normRaw.coerceIn(0.02f, 1f).toDouble(), gamma).toFloat()
                        if (curSawVarP || normRaw in 0.01f..0.98f) {
                            (hwCurved * 0.68f + dirWeight * 0.32f).coerceIn(0.05f, 1.0f)
                        } else {
                            dirWeight.coerceIn(0.08f, 1.0f)
                        }
                    } else {
                        dirWeight.coerceIn(0.08f, 1.0f)
                    }
                    val pAlpha = if (isDown || curPressure.isNaN()) 1.0f else (1f - kotlin.math.exp((-dtSec / 0.012f).toDouble()).toFloat()).coerceIn(0.24f, 0.90f)
                    val filteredP = if (isDown || curPressure.isNaN()) targetP else (curPressure + (targetP - curPressure) * pAlpha)
                    curPressure = filteredP
                    target.pressure = filteredP.coerceIn(0.05f, 1.0f)
                } else if (isStylus && inkHasHardwarePressure) {
                    val rawCandidate = if (rawAxisP > 0.0005f) rawAxisP else target.pressure
                    val normRaw = normalizeStylusPressure(rawCandidate)
                    if (curFirstP.isNaN() && normRaw > 0.002f) {
                        curFirstP = normRaw
                    } else if (!curFirstP.isNaN() && abs(normRaw - curFirstP) > 0.015f) {
                        curSawVarP = true
                    }
                    val baseTargetP = when {
                        // Older/passive/capacitive styluses reporting fixed pressure (e.g. 1.0f, 0.5f, or 0.0f across moves):
                        // blend smooth velocity-responsive natural ink dynamics so strokes never draw invisible 0-width lines or flat blocks.
                        (!isDown && !curSawVarP && (normRaw >= 0.995f || normRaw <= 0.005f)) -> {
                            val velFactor = (1f - (speedDpPerSec / 1400f).coerceIn(0f, 0.35f))
                            (0.42f + 0.24f * velFactor * (sens / 1.2f)).coerceIn(0.22f, 0.82f)
                        }
                        // Prevent abrupt 0-pressure drop spikes on final lift-off frame.
                        isUp && !curPressure.isNaN() && normRaw < 0.03f -> (curPressure * 0.72f).coerceIn(0.06f, 0.88f)
                        else -> {
                            // Responsive full-range S Pen / EMR / USI / AES curve: light touch stays thin, firm press goes bold.
                            val effRaw = normRaw.coerceIn(0.02f, 1.0f)
                            Math.pow(effRaw.toDouble(), gamma).toFloat().coerceIn(0.04f, 1.0f)
                        }
                    }
                    val shapedP = when (activePen) {
                        PenType.BALL -> (0.08f + baseTargetP * 0.92f).coerceIn(0.06f, 1.0f)
                        PenType.CALLIGRAPHY -> (0.20f + baseTargetP * 0.80f).coerceIn(0.18f, 1.0f)
                        PenType.BRUSH -> (0.04f + Math.pow(baseTargetP.toDouble(), 0.88).toFloat() * 0.96f).coerceIn(0.04f, 1.0f)
                        PenType.PENCIL -> (0.08f + baseTargetP * 0.92f).coerceIn(0.06f, 1.0f)
                        else -> (0.05f + baseTargetP * 0.95f).coerceIn(0.04f, 1.0f)
                    }
                    // Fast ~10ms time-invariant smoothing keeps S Pen pressure transitions crisp without jitter.
                    val pAlpha = if (isDown || curPressure.isNaN()) 1.0f else (1f - kotlin.math.exp((-dtSec / 0.010f).toDouble()).toFloat()).coerceIn(0.25f, 0.92f)
                    val filteredP = if (isDown || curPressure.isNaN()) shapedP else (curPressure + (shapedP - curPressure) * pAlpha)
                    curPressure = filteredP
                    target.pressure = filteredP.coerceIn(0.04f, 1.0f)
                } else {
                    // Finger or non-pressure stylus: distinct pen-type velocity-responsive natural ink flow.
                    val velFactor = (1f - (speedDpPerSec / 1350f).coerceIn(0f, 0.42f))
                    val targetP = when (activePen) {
                        PenType.BALL -> (0.36f + 0.38f * velFactor * (sens / 1.2f)).coerceIn(0.26f, 0.86f)
                        PenType.CALLIGRAPHY -> 0.64f
                        PenType.BRUSH -> (0.16f + 0.80f * velFactor * (sens / 1.25f)).coerceIn(0.12f, 0.98f)
                        PenType.PENCIL -> (0.28f + 0.46f * velFactor).coerceIn(0.22f, 0.78f)
                        else -> (0.28f + 0.44f * velFactor * (sens / 1.3f)).coerceIn(0.18f, 0.92f)
                    }
                    val pAlpha = if (isDown || curPressure.isNaN()) 1.0f else (1f - kotlin.math.exp((-dtSec / 0.020f).toDouble()).toFloat()).coerceIn(0.16f, 0.75f)
                    val filteredP = if (isDown || curPressure.isNaN()) targetP else (curPressure + (targetP - curPressure) * pAlpha)
                    curPressure = filteredP
                    target.pressure = filteredP.coerceIn(0.10f, 0.98f)
                }
            }

            // Smooth stylus tilt axis so calligraphy/brush nibs never jitter on coarse tilt digitizers,
            // and optionally lock tilt to 0 for Highlighter when "Ignore stylus tilt" is enabled.
            if (isStylus) {
                if (strokeTool == Tool.HIGHLIGHTER && settings.highlighterIgnoreTilt) {
                    target.setAxisValue(MotionEvent.AXIS_TILT, 0f)
                    target.setAxisValue(MotionEvent.AXIS_ORIENTATION, 0f)
                } else {
                    val rawTilt = target.getAxisValue(MotionEvent.AXIS_TILT)
                    if (rawTilt > 0f) {
                        val tAlpha = if (isDown || curTilt.isNaN()) 1.0f else (1f - kotlin.math.exp((-dtSec / 0.022f).toDouble()).toFloat()).coerceIn(0.15f, 0.75f)
                        curTilt = if (isDown || curTilt.isNaN()) rawTilt else (curTilt + (rawTilt - curTilt) * tAlpha)
                        target.setAxisValue(MotionEvent.AXIS_TILT, curTilt)
                    }
                }
            }

            curTimeMs = monoTime
            return monoTime
        }

        val histSize = if (actionMasked == MotionEvent.ACTION_MOVE) e.historySize else 0
        var out: MotionEvent? = null

        // Replay all historical sub-frame samples first so 120–360Hz digitizer precision is preserved intact.
        for (h in 0 until histSize) {
            for (i in 0 until count) e.getHistoricalPointerCoords(i, h, coords[i])
            val sampleTime = e.getHistoricalEventTime(h)
            if (sampleTime <= curTimeMs || sampleTime >= e.eventTime ||
                !coords[idx].x.isFinite() || !coords[idx].y.isFinite()) continue
            val hPress = e.getHistoricalPressure(idx, h)
            val hAxis = e.getHistoricalAxisValue(MotionEvent.AXIS_PRESSURE, idx, h)
            val rawP = if (hPress > 0.0005f) hPress else hAxis
            val hTime = applyRemapToTarget(
                target = coords[idx],
                rawAxisP = rawP,
                sampleTimeMs = e.getHistoricalEventTime(h),
                isDown = false,
                isMove = true,
                isUp = false,
            )
            if (out == null) {
                out = MotionEvent.obtain(
                    e.downTime, hTime, remappedAction, count, props, coords,
                    e.metaState, e.buttonState, e.xPrecision, e.yPrecision,
                    e.deviceId, e.edgeFlags, e.source, e.flags,
                )
            } else {
                out.addBatch(hTime, coords, e.metaState)
            }
        }

        // Now remap the current latest sample.
        for (i in 0 until count) e.getPointerCoords(i, coords[i])
        val curPress = e.getPressure(idx)
        val curAxis = e.getAxisValue(MotionEvent.AXIS_PRESSURE, idx)
        val rawAxisP = if (curPress > 0.0005f) curPress else curAxis
        val curT = applyRemapToTarget(
            target = coords[idx],
            rawAxisP = rawAxisP,
            sampleTimeMs = e.eventTime,
            isDown = actionMasked == MotionEvent.ACTION_DOWN,
            isMove = actionMasked == MotionEvent.ACTION_MOVE,
            isUp = actionMasked == MotionEvent.ACTION_UP || actionMasked == MotionEvent.ACTION_POINTER_UP,
        )

        val result = if (out == null) {
            MotionEvent.obtain(
                e.downTime, curT, remappedAction, count, props, coords,
                e.metaState, e.buttonState, e.xPrecision, e.yPrecision,
                e.deviceId, e.edgeFlags, e.source, e.flags,
            )
        } else {
            out.addBatch(curT, coords, e.metaState)
            out
        }

        if (!isPredicted) {
            inkLastPressure = curPressure
            inkLastTilt = curTilt
            inkFiltX = curFiltX
            inkFiltY = curFiltY
            inkPrevRawX = curPrevRawX
            inkPrevRawY = curPrevRawY
            inkFiltDx = curFiltDx
            inkFiltDy = curFiltDy
            inkLastTimeMs = curTimeMs
            inkSawVariablePressure = curSawVarP
            inkFirstPressure = curFirstP
        }
        return result
    }

    private fun startInk(e: MotionEvent, pid: Int, t: Tool) {
        // A stroke that was never finished or cancelled would stay on screen forever as ghost ink.
        cancelActiveWetStroke(e)
        removeCallbacks(wetAssertionRunnable)
        mode = Mode.INK
        inkFiltX = Float.NaN; inkFiltY = Float.NaN
        inkPrevRawX = Float.NaN; inkPrevRawY = Float.NaN
        inkFiltDx = 0f; inkFiltDy = 0f
        inkLastTimeMs = -1L
        inkLastPressure = Float.NaN
        inkLastTilt = Float.NaN
        inkSawVariablePressure = false
        inkFirstPressure = Float.NaN
        // Calibrate pressure range once per stroke from the active input device for universal stylus support.
        val pRange = runCatching { e.device?.getMotionRange(MotionEvent.AXIS_PRESSURE, e.source) ?: e.device?.getMotionRange(MotionEvent.AXIS_PRESSURE) }.getOrNull()
        if (pRange != null && pRange.range > 0.05f) {
            inkPressureMin = pRange.min
            inkPressureRange = pRange.range
            inkHasHardwarePressure = true
        } else {
            inkPressureMin = 0f
            inkPressureRange = 1f
            inkHasHardwarePressure = isPen(e.getToolType(e.findPointerIndex(pid).coerceAtLeast(0)))
        }
        syncFeel()
        val ptrIdx = e.findPointerIndex(pid).coerceAtLeast(0)
        feelX = e.getX(ptrIdx); feelY = e.getY(ptrIdx); feelT = e.eventTime
        feel.start(if (t == Tool.HIGHLIGHTER) PaperFeel.Texture.MARKER else PaperFeel.Texture.PENCIL)
        strokeId?.let { lingering ->
            runCatching { wetInk.cancelStroke(lingering, e) }
            strokeId = null
        }
        val famHint = when (t) {
            Tool.PEN, Tool.AUTO_TEXT -> host.activePenType().family
            Tool.CRAYON -> Brushes.CRAYON
            Tool.HIGHLIGHTER -> Brushes.HIGHLIGHTER
            else -> Brushes.nameOf(host.brush(t))
        }
        val remapped = remapInkEvent(e, pid)
        if (useCompatibleInk || (isFullPageMode && abs(scaleRatioY(activePage) - 1f) > 0.01f)) {
            val compatId = "compat-${++compatStrokeSeq}"
            val toolType = if (isStylusPointer(e, ptrIdx)) androidx.ink.brush.InputToolType.STYLUS else androidx.ink.brush.InputToolType.TOUCH
            val live = CompatibleLiveStroke(
                id = compatId,
                pageIndex = activePage,
                tool = t,
                familyHint = famHint,
                brush = host.brush(t),
                toolType = toolType,
            )
            try {
                appendCompatSamples(live, remapped, pid)
            } finally {
                if (remapped !== e) remapped.recycle()
            }
            compatLiveStroke = live
            strokePages[compatId] = activePage
            strokeTools[compatId] = t
            strokeFamilies[compatId] = famHint
            layer.invalidate()
        } else {
            val toWorld = Matrix(inverse).apply { postTranslate(-ox(activePage), -oy(activePage)) }
            val id = try {
                wetInk.startStroke(remapped, pid, host.brush(t), toWorld, Matrix())
            } finally {
                if (remapped !== e) remapped.recycle()
            }
            strokeId = id
            strokePages[id] = activePage
            strokeTools[id] = t
            strokeFamilies[id] = famHint
        }
        if (shouldTrackHold()) postDelayed(holdRunnable, gestureConfig.holdDelayMs)
    }

    private fun appendCompatSamples(live: CompatibleLiveStroke, remapped: MotionEvent, pid: Int) {
        val pIdx = remapped.findPointerIndex(pid)
        if (pIdx < 0) return
        val page = live.pageIndex
        for (h in 0 until remapped.historySize) {
            val (lx, ly) = toLocal(remapped.getHistoricalX(pIdx, h), remapped.getHistoricalY(pIdx, h), page)
            live.addSample(lx, ly, remapped.getHistoricalPressure(pIdx, h), remapped.getHistoricalEventTime(h))
        }
        val (lx, ly) = toLocal(remapped.getX(pIdx), remapped.getY(pIdx), page)
        live.addSample(lx, ly, remapped.getPressure(pIdx), remapped.eventTime)
    }

    private fun shouldTrackHold(): Boolean =
        strokeTool == Tool.SHAPE ||
            strokeTool == Tool.HIGHLIGHTER ||
            (settings.holdToShape && strokeTool in setOf(Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT))

    private fun finishInk(e: MotionEvent, isTap: Boolean) {
        val compat = compatLiveStroke
        val id = strokeId
        val activeKey: Any = compat?.id ?: id ?: return
        if (holdFired) {
            cancelActiveWetStroke(e)
            return
        }
        val p = pages[activePage]
        val (tx, ty) = points.first()
        if (isTap && p.items.any { it is TapeItem && it.bounds.contains(tx, ty) }) {
            cancelActiveWetStroke(e)
            toggleTapeAt(activePage, tx, ty)
            return
        }
        if (isTap && strokeTool == Tool.PEN && settings.toolDefaults.tapSelect) {
            topSelectableItemAt(activePage, tx, ty)?.let { hit ->
                cancelActiveWetStroke(e)
                selectItems(activePage, setOf(hit))
                return
            }
        }
        // Scribble-to-erase: only active for Pen & Crayon (never Highlighter) and strictly paused during active writing cadence.
        val writingCadenceActive = isInActiveWritingCadence(e.downTime, activePage, points)
        if (!isTap && (strokeTool == Tool.PEN || strokeTool == Tool.CRAYON) && settings.scribbleToErase &&
            isDeliberateScribble(
                points = points,
                pageToDp = scale / density,
                durationMs = e.eventTime - e.downTime,
                config = gestureConfig,
                activeWritingCadence = writingCadenceActive,
            )) {
            val hit = scribbleHitIds(activePage, points)
            val wordErase = scribbleEraseTextWords(activePage, points)
            if (hit.isNotEmpty() || wordErase != null) {
                cancelActiveWetStroke(e)
                lastCommittedInkUpTimeMs = 0L
                lastCommittedInkBounds = null
                val erasedInkItems = if (hit.isNotEmpty()) p.items.filter { it.id in hit } else emptyList()
                var updatedItems = wordErase?.items ?: p.items
                if (hit.isNotEmpty()) {
                    updatedItems = updatedItems.filterNot { it.id in hit }
                }
                layer.fadeOutErased(activePage, erasedInkItems, wordErase?.fadingWords.orEmpty())
                host.beginEdit(activePage)
                updatePage(activePage, updatedItems)
                com.pronotes.app.ui.ProHaptics.confirm(this, settings.haptics)
                syncFeel(); feel.cue(PaperFeel.Cue.TAP)
                host.onScribbleErased()
                return
            }
        }
        if (strokeTool == Tool.SHAPE) {
            val shapes = ShapeRecognizer.recognizeMulti(points, forceNearest = true)
            if (shapes != null) {
                cancelActiveWetStroke(e)
                addShapes(shapes, fillable = shapes.size == 1 && isClosedLoop(shapes.first(), gestureConfig))
                buzz(); syncFeel(); feel.cue(PaperFeel.Cue.SNAP)
                return
            }
            // Nothing matched: silently keep the freehand stroke editable.
        }
        // Highlighter: STRAIGHT always snaps cleanly; AUTO straightens hand-drawn highlights (and centers onto text lines)
        // while keeping intentional curves, loops, and brackets freehand.
        if (strokeTool == Tool.HIGHLIGHTER && points.size > 1) {
            val hMode = settings.highlighterMode
            if (hMode != com.pronotes.app.data.HighlighterMode.FREEHAND) {
                val hlSize = host.brush(Tool.HIGHLIGHTER).size
                val snapped = straightenHighlighterLine(
                    pts = points,
                    forceStraight = hMode == com.pronotes.app.data.HighlighterMode.STRAIGHT,
                    brushSize = hlSize,
                    config = gestureConfig,
                )
                if (snapped != null) {
                    cancelActiveWetStroke(e)
                    var (a, b) = snapped
                    // In AUTO mode, gently center horizontal highlights onto any overlapped text line so letters are framed evenly.
                    if (hMode == com.pronotes.app.data.HighlighterMode.AUTO && abs(a.second - b.second) < 0.5f) {
                        val minX = min(a.first, b.first)
                        val maxX = max(a.first, b.first)
                        val midY = a.second
                        var bestLineY: Float? = null
                        var bestDist = Float.MAX_VALUE
                        for (item in p.items) {
                            if (item !is TextItem || item.rot != 0f) continue
                            val r = item.raw
                            if (r.right < minX || r.left > maxX) continue
                            val lineCount = item.text.count { it == '\n' } + 1
                            val lineH = (r.height() / lineCount.coerceAtLeast(1)).coerceAtLeast(item.size * 1.05f)
                            val snapTol = max(hlSize * 0.72f, lineH * 0.52f)
                            for (li in 0 until lineCount) {
                                val lineCenterY = r.top + (li + 0.5f) * lineH
                                val d = abs(midY - lineCenterY)
                                if (d <= snapTol && d < bestDist) {
                                    bestDist = d
                                    bestLineY = lineCenterY
                                }
                            }
                        }
                        if (bestLineY != null) {
                            a = a.first to bestLineY
                            b = b.first to bestLineY
                        }
                    }
                    addStraightHighlight(a, b, preserveAxis = true)
                    return
                }
            }
        }
        // Offer unified circle-to-select when a closed pen or auto-handwriting loop encloses selectable content.
        if (settings.circleToLasso &&
            (strokeTool == Tool.PEN || strokeTool == Tool.AUTO_TEXT) &&
            (tool == Tool.PEN || tool == Tool.AUTO_TEXT) &&
            !sideButtonHeld(e) &&
            circleDetector.isValidLoopCandidate(points, scale, density, gestureConfig)
        ) {
            val ids = loopSelects(activePage, points)
            if (ids.isNotEmpty()) {
                val cand = circleDetector.offerCandidate(activeKey, activePage, ids, points, SystemClock.uptimeMillis())
                if (cand != null) {
                    val loopBox = RectF(points.minOf { it.first }, points.minOf { it.second }, points.maxOf { it.first }, points.maxOf { it.second })
                    host.onCircleCandidate(pageToScreen(activePage, loopBox))
                    layer.invalidate()
                }
            }
        }
        if (!isTap && points.size >= 2 && (strokeTool == Tool.PEN || strokeTool == Tool.CRAYON || strokeTool == Tool.AUTO_TEXT)) {
            lastCommittedInkUpTimeMs = e.eventTime
            lastCommittedInkPage = activePage
            lastCommittedInkBounds = RectF(
                points.minOf { it.first },
                points.minOf { it.second },
                points.maxOf { it.first },
                points.maxOf { it.second },
            )
        }
        if (compat != null) {
            compatLiveStroke = null
            val remapped = remapInkEvent(e, activePointer)
            try {
                appendCompatSamples(compat, remapped, activePointer)
            } finally {
                if (remapped !== e) remapped.recycle()
            }
            val built = compat.toFinishedStroke()
            if (built != null) {
                commitFinishedStrokes(mapOf(compat.id to built))
            } else {
                strokePages.remove(compat.id)
                strokeTools.remove(compat.id)
                strokeFamilies.remove(compat.id)
            }
            layer.invalidate()
            return
        }
        if (id == null) return
        strokeId = null
        val remapped = remapInkEvent(e, activePointer)
        try {
            wetInk.finishStroke(remapped, activePointer, id)
        } finally {
            if (remapped !== e) remapped.recycle()
        }
    }

    private fun isInActiveWritingCadence(strokeDownMs: Long, pageIdx: Int, strokePts: List<Pt>): Boolean {
        val prevBox = lastCommittedInkBounds ?: return false
        if (lastCommittedInkPage != pageIdx) return false
        return isActiveWritingCadence(
            strokePoints = strokePts,
            downTimeMs = strokeDownMs,
            lastInkUpTimeMs = lastCommittedInkUpTimeMs,
            lastInkLeft = prevBox.left,
            lastInkTop = prevBox.top,
            lastInkRight = prevBox.right,
            lastInkBottom = prevBox.bottom,
            pageToDp = scale / density,
        )
    }

    /** What a hand-drawn loop would select: anything mostly or partly inside. */
    private fun loopSelects(page: Int, loop: List<Pt>): Set<Long> {
        val p = pages.getOrNull(page) ?: return emptySet()
        val lasso = Lasso(loop, true, minInside = 0.01f)
        return p.items.filter { lassoAllows(it) && lasso.selects(it) }.map { it.id }.toSet()
    }

    internal val circleDetector = CircleDetector()
    private var armedDownEvent: MotionEvent? = null
    private val circleHoldRunnable = Runnable { fireCircleHold() }

    /** Activates circle selection cleanly for both live-hold and post-lift hold. */
    private fun activateCircleSelection(
        page: Int,
        loop: List<Pt>,
        targetIds: Set<Long>,
        grabLocalX: Float,
        grabLocalY: Float,
        itemIdToRemove: Long = -1L,
    ) {
        val p = pages.getOrNull(page) ?: return
        if (itemIdToRemove != -1L) {
            host.beginEdit(page)
            updatePage(page, p.items.filterNot { it.id == itemIdToRemove })
        }
        val latest = pages.getOrNull(page) ?: return
        val presentIds = latest.items.mapTo(HashSet()) { it.id }
        val ids = (targetIds + loopSelects(page, loop)).filterTo(HashSet()) { it in presentIds }
        if (ids.isEmpty()) return
        buzz()
        val screen = loop.map { (x, y) ->
            val a = floatArrayOf(x, y)
            pageMatrix(page, tmpMatrix).mapPoints(a)
            a[0] to a[1]
        }
        // Preserve the drawn circle/loop outline so the selection stays in the drawn shape.
        selectItems(page, ids, outline = loop)
        if (!circleSelect) { circleSelect = true; host.onCircleSelect(true) }
        layer.playLassoMorph(screen) {}
        activePage = page
        grab = Grab.MOVE
        mode = Mode.MOVE
        grabStartX = grabLocalX; grabStartY = grabLocalY
        val grabPt = floatArrayOf(grabLocalX, grabLocalY)
        pageMatrix(page, tmpMatrix).mapPoints(grabPt)
        startEdgeScroll(grabPt[0], grabPt[1])
        liveScale = 1f; liveScaleX = 1f; liveScaleY = 1f; liveDeg = 0f
        liveMatrix = Matrix()
    }

    /** The end of the loop was held: the loop ink becomes the lasso and the pen can drag at once. */
    private fun fireCircleHold() {
        val (pc, downScreen) = circleDetector.triggerArmedHold() ?: return
        armedDownEvent?.recycle(); armedDownEvent = null
        host.onCircleCandidate(null)
        if (pc.itemId == -1L && pc.strokeKey is InProgressStrokeId) {
            consumedCircleStrokes += pc.strokeKey
        }
        val (lx, ly) = toLocal(downScreen.first, downScreen.second, pc.page)
        activateCircleSelection(
            page = pc.page,
            loop = pc.loop,
            targetIds = pc.targetIds,
            grabLocalX = lx,
            grabLocalY = ly,
            itemIdToRemove = pc.itemId,
        )
    }

    /** The loop was held still before lifting: its ink becomes the lasso and the pen can drag it straight away. */
    private fun fireLiveCircle(ids: Set<Long>) {
        holdFired = true
        val page = activePage
        val loop = ArrayList(points)
        cancelActiveWetStroke()
        clearCircleCandidate()
        val (lx, ly) = points.last()
        activateCircleSelection(
            page = page,
            loop = loop,
            targetIds = ids,
            grabLocalX = lx,
            grabLocalY = ly,
        )
    }

    private fun addStraightHighlight(a: Pt, b0: Pt, preserveAxis: Boolean = false) {
        val p = pages.getOrNull(activePage) ?: return
        var start = a
        var end = b0
        if (!preserveAxis) {
            val dx = end.first - start.first
            val dy = end.second - start.second
            when {
                abs(dx) > 12f && abs(dy) < abs(dx) * 0.20f -> {
                    val midY = (start.second + end.second) * 0.5f
                    start = start.first to midY
                    end = end.first to midY
                }
                abs(dy) > 12f && abs(dx) < abs(dy) * 0.20f -> {
                    val midX = (start.first + end.first) * 0.5f
                    start = midX to start.second
                    end = midX to end.second
                }
            }
        }
        val stroke = InkCodec.strokeFromPoints(densifyPublic(listOf(start, end)), host.brush(Tool.HIGHLIGHTER))
        host.beginEdit(activePage)
        updatePage(activePage, p.items + InkItem(ItemIds.next(), stroke))
        layer.invalidate()
    }

    private fun trackHold(cur: Pt) {
        val last = lastMovePt
        val jitterSlopDp = if (strokeTool == Tool.SHAPE) 8.5f else 6.5f
        if (last == null || hypot(cur.first - last.first, cur.second - last.second) * scale > jitterSlopDp * density) {
            lastMovePt = cur
            removeCallbacks(holdRunnable)
            if (shouldTrackHold()) postDelayed(holdRunnable, gestureConfig.holdDelayMs)
        }
    }

    /** Pen held still at the end of a stroke: snap cleanly into a crisp adjustable geometric shape. */
    private fun onHold() {
        if (mode != Mode.INK || holdFired || SystemClock.uptimeMillis() - downTime < gestureConfig.holdDelayMs) return
        if ((strokeId == null && compatLiveStroke == null) || tool != strokeTool) return
        pages.getOrNull(activePage) ?: return
        if (points.size < 5 || pathLength(points) < 28f) return
        val spanScreenDp = max(
            points.maxOf { it.first } - points.minOf { it.first },
            points.maxOf { it.second } - points.minOf { it.second },
        ) * scale / density
        if (spanScreenDp < 18f) return
        // A scribble that ends with a pause is still a scribble (erase), never a shape (Highlighter excluded).
        if ((strokeTool == Tool.PEN || strokeTool == Tool.CRAYON) && settings.scribbleToErase &&
            isDeliberateScribble(
                points = points,
                pageToDp = scale / density,
                durationMs = SystemClock.uptimeMillis() - downTime,
                config = gestureConfig,
                activeWritingCadence = isInActiveWritingCadence(downTime, activePage, points),
            ) &&
            (scribbleHitIds(activePage, points).isNotEmpty() || scribbleEraseTextWords(activePage, points) != null)) return

        // Draw-and-hold snaps to shapes (never hijacks into lasso).
        // Converting a loop to lasso only happens when pressing & holding the pulsing circle indicator after lifting.

        // Highlighter holds snap to shapes or straight highlight lines and remain live-adjustable while held.
        if (strokeTool == Tool.HIGHLIGHTER) {
            holdFired = true
            cancelActiveWetStroke()
            val shape = if (isClosedLoop(points, gestureConfig)) ShapeRecognizer.recognize(points) else null
            if (shape != null) {
                enterHoldShapeAdjust(
                    shapes = listOf(shape),
                    fillable = false,
                    brushTool = Tool.HIGHLIGHTER,
                    isHighlighterLine = false,
                )
            } else {
                val a = points.first()
                var b = points.last()
                if (abs(b.second - a.second) < abs(b.first - a.first) * 0.12f) b = b.first to a.second
                enterHoldShapeAdjust(
                    shapes = listOf(listOf(a, b)),
                    fillable = false,
                    brushTool = Tool.HIGHLIGHTER,
                    isHighlighterLine = true,
                )
            }
            buzz()
            return
        }
        if (strokeTool == Tool.SHAPE || (settings.holdToShape && strokeTool in setOf(Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT))) {
            val shapes = ShapeRecognizer.recognizeMulti(
                rawInput = points,
                forceNearest = (strokeTool == Tool.SHAPE),
                isHoldSnap = true,
            ) ?: return
            holdFired = true
            cancelActiveWetStroke()
            enterHoldShapeAdjust(
                shapes = shapes,
                fillable = strokeTool == Tool.SHAPE && shapes.size == 1 && isClosedLoop(shapes.first(), gestureConfig),
                brushTool = strokeTool,
                isHighlighterLine = false,
            )
            buzz(); syncFeel(); feel.cue(PaperFeel.Cue.SNAP)
        }
    }

    /** Switches a hold-snapped stroke into live adjustment mode so continuing to drag resizes/re-aims it before lift. */
    private fun enterHoldShapeAdjust(
        shapes: List<List<Pt>>,
        fillable: Boolean,
        brushTool: Tool,
        isHighlighterLine: Boolean,
    ) {
        val allPts = shapes.flatten()
        if (allPts.isEmpty()) return
        val firstStroke = shapes.first()
        val isOpenLine = isHighlighterLine || (
            shapes.size == 1 &&
                firstStroke.size >= 2 &&
                hypot(firstStroke.first().first - firstStroke.last().first, firstStroke.first().second - firstStroke.last().second) > 20f &&
                !isClosedLoop(firstStroke, gestureConfig)
            )
        holdShapeBasePts = shapes
        holdShapeFillable = fillable
        holdShapeBrushTool = brushTool
        holdShapeIsLine = isOpenLine
        holdShapeIsHighlighterLine = isHighlighterLine
        val tip = points.lastOrNull() ?: firstStroke.last()
        if (isOpenLine) {
            holdShapeAnchorX = firstStroke.first().first
            holdShapeAnchorY = firstStroke.first().second
            holdShapeRefDist = hypot(tip.first - holdShapeAnchorX, tip.second - holdShapeAnchorY).coerceAtLeast(12f)
            holdShapeRefAngle = kotlin.math.atan2(tip.second - holdShapeAnchorY, tip.first - holdShapeAnchorX)
        } else {
            val minX = allPts.minOf { it.first }
            val maxX = allPts.maxOf { it.first }
            val minY = allPts.minOf { it.second }
            val maxY = allPts.maxOf { it.second }
            holdShapeAnchorX = (minX + maxX) * 0.5f
            holdShapeAnchorY = (minY + maxY) * 0.5f
            holdShapeRefDist = hypot(tip.first - holdShapeAnchorX, tip.second - holdShapeAnchorY).coerceAtLeast(18f)
            holdShapeRefAngle = kotlin.math.atan2(tip.second - holdShapeAnchorY, tip.first - holdShapeAnchorX)
        }
        mode = Mode.HOLD_SHAPE_ADJUST
        layer.shapePreview = shapes
        layer.invalidate()
    }

    private fun updateHoldShapePreview(cx: Float, cy: Float) {
        if (holdShapeBasePts.isEmpty()) return
        if (holdShapeIsLine) {
            val ax = holdShapeAnchorX
            val ay = holdShapeAnchorY
            var bx = cx
            var by = cy
            val dx = bx - ax
            val dy = by - ay
            val len = hypot(dx, dy)
            if (len < 6f) return
            // Soft snap to horizontal, vertical, or 45-degree diagonals when within ~5.5 degrees
            val deg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble()))
            val nearest45 = kotlin.math.round(deg / 45.0) * 45.0
            if (abs(deg - nearest45) < 5.5) {
                val rad = Math.toRadians(nearest45)
                bx = ax + (len * kotlin.math.cos(rad)).toFloat()
                by = ay + (len * kotlin.math.sin(rad)).toFloat()
            }
            val orig = holdShapeBasePts.first()
            // Preserve arrowhead/multi-segment open shapes by rotating & scaling from start point; plain line uses clean 2-point stretch
            layer.shapePreview = if (holdShapeIsHighlighterLine || orig.size <= 3 || holdShapeBasePts.size == 1 && isStraightSegment(orig)) {
                listOf(densifyPublic(listOf(ax to ay, bx to by)))
            } else {
                val newDist = hypot(bx - ax, by - ay).coerceAtLeast(10f)
                val s = (newDist / holdShapeRefDist).coerceIn(0.2f, 6f)
                val dAngle = kotlin.math.atan2(by - ay, bx - ax) - holdShapeRefAngle
                val cosA = kotlin.math.cos(dAngle); val sinA = kotlin.math.sin(dAngle)
                holdShapeBasePts.map { poly ->
                    poly.map { (px, py) ->
                        val vx = (px - ax) * s
                        val vy = (py - ay) * s
                        (ax + vx * cosA - vy * sinA) to (ay + vx * sinA + vy * cosA)
                    }
                }
            }
        } else {
            // Closed shapes (circle, square, rectangle, triangle, diamond, etc.):
            // smoothly resize & rotate around the snapped shape's center while still holding!
            val ax = holdShapeAnchorX
            val ay = holdShapeAnchorY
            val curDist = hypot(cx - ax, cy - ay).coerceAtLeast(12f)
            val s = (curDist / holdShapeRefDist).coerceIn(0.25f, 5.5f)
            val rawDelta = kotlin.math.atan2(cy - ay, cx - ax) - holdShapeRefAngle
            // Soft magnetic angular detents at 0°, ±45°, ±90°, ±135°, ±180° (~5° capture window)
            val deg = Math.toDegrees(rawDelta.toDouble())
            val nearest45 = kotlin.math.round(deg / 45.0) * 45.0
            val dAngle = if (abs(deg - nearest45) < 5.0) Math.toRadians(nearest45).toFloat() else rawDelta
            val cosA = kotlin.math.cos(dAngle)
            val sinA = kotlin.math.sin(dAngle)
            layer.shapePreview = holdShapeBasePts.map { poly ->
                poly.map { (px, py) ->
                    val vx = (px - ax) * s
                    val vy = (py - ay) * s
                    (ax + vx * cosA - vy * sinA) to (ay + vx * sinA + vy * cosA)
                }
            }
        }
    }

    private fun isStraightSegment(pts: List<Pt>): Boolean {
        if (pts.size < 2) return true
        val a = pts.first(); val b = pts.last()
        val dx = b.first - a.first; val dy = b.second - a.second
        val len = hypot(dx, dy).coerceAtLeast(1f)
        for (p in pts) {
            val dist = abs(dy * p.first - dx * p.second + b.first * a.second - b.second * a.first) / len
            if (dist > 3.5f) return false
        }
        return true
    }

    private fun cancelActiveWetStroke(event: MotionEvent? = lastTouchEvent) {
        compatLiveStroke?.let { live ->
            compatLiveStroke = null
            strokePages.remove(live.id)
            strokeTools.remove(live.id)
            strokeFamilies.remove(live.id)
            layer.invalidate()
        }
        val id = strokeId ?: return
        strokeId = null
        strokePages.remove(id)
        strokeTools.remove(id)
        strokeFamilies.remove(id)
        val ev = if (event != null) {
            MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
        } else {
            val now = SystemClock.uptimeMillis()
            MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        }
        try {
            wetInk.cancelStroke(id, ev)
        } finally {
            ev.recycle()
        }
    }

    /** Lasso filter from settings: which kinds of content can be selected. */
    internal fun lassoAllows(item: PageItem): Boolean {
        val f = settings.lassoFilter
        return when (item) {
            is InkItem -> if (item.isHighlighter) f.highlighter else f.ink
            is TextItem -> f.text
            is ImageItem -> f.images
            is FillItem -> f.ink
            else -> f.other
        }
    }

    private fun addShapes(shapes: List<List<Pt>>, fillable: Boolean = false, brushTool: Tool = Tool.SHAPE) {
        val p = pages.getOrNull(activePage) ?: return
        val effectiveBrushTool = when (brushTool) {
            Tool.PEN, Tool.CRAYON, Tool.AUTO_TEXT, Tool.HIGHLIGHTER -> brushTool
            else -> Tool.SHAPE
        }
        val brush = host.brush(effectiveBrushTool)
        val items = ArrayList<PageItem>()
        val fill = if (fillable) host.shapeFill() else null
        val outline = shapes.firstOrNull()
        if (fill != null && outline != null && outline.size > 2) {
            val arr = FloatArray(outline.size * 2)
            outline.forEachIndexed { i, (x, y) -> arr[i * 2] = x; arr[i * 2 + 1] = y }
            items += FillItem(ItemIds.next(), arr, fill)
        }
        shapes.filter { it.size > 1 }.forEach { items += InkItem(ItemIds.next(), InkCodec.strokeFromPoints(it, brush)) }
        if (items.isEmpty()) return
        host.beginEdit(activePage)
        updatePage(activePage, p.items + items)
        if (settings.lassoAfterShape) selectItems(activePage, items.map { it.id }.toSet())
    }

    // ------------------------------------------------------- circle to select

    /** The user tapped the "Select" chip: turn the drawn loop into a selection. */
    fun acceptCircle() {
        val pc = circleDetector.activeCandidate(SystemClock.uptimeMillis(), gestureConfig) ?: return
        pc.pendingRemoval = true
        circleDetector.reset()
        host.onCircleCandidate(null)
        if (pc.itemId == -1L && pc.strokeKey is InProgressStrokeId) {
            consumedCircleStrokes += pc.strokeKey
        }
        val p = pages.getOrNull(pc.page) ?: return
        if (pc.itemId != -1L) updatePage(pc.page, p.items.filterNot { it.id == pc.itemId })
        val latest = pages.getOrNull(pc.page) ?: return
        selectItems(pc.page, pc.targetIds.filter { id -> latest.items.any { it.id == id } }.toSet())
        buzz()
    }

    fun clearCircleCandidate() {
        if (circleDetector.state == CircleDetector.State.Idle) return
        circleDetector.reset()
        armedDownEvent?.recycle(); armedDownEvent = null
        removeCallbacks(circleHoldRunnable)
        host.onCircleCandidate(null)
    }

    /** Keeps points at least 8 units apart, averaging neighbours for a smooth tape path. */
    private fun simplifyForTape(pts: List<Pt>): List<Pt> {
        val spaced = ArrayList<Pt>()
        for (p in pts) if (spaced.isEmpty() || hypot(p.first - spaced.last().first, p.second - spaced.last().second) > 8f) spaced += p
        if (spaced.size < 3) return spaced.ifEmpty { pts.take(2) }
        return spaced.mapIndexed { i, p ->
            if (i == 0 || i == spaced.size - 1) p
            else ((spaced[i - 1].first + p.first * 2 + spaced[i + 1].first) / 4f) to ((spaced[i - 1].second + p.second * 2 + spaced[i + 1].second) / 4f)
        }
    }

    private fun tapeRect(x0: Float, y0: Float, x1: Float, y1: Float): RectF {
        val thick = 46f
        return if (abs(x1 - x0) >= abs(y1 - y0)) RectF(min(x0, x1), y0 - thick / 2, max(x0, x1), y0 + thick / 2)
        else RectF(x0 - thick / 2, min(y0, y1), x0 + thick / 2, max(y0, y1))
    }

    private fun addTape(r: RectF) {
        if (r.width() < 30f && r.height() < 30f) return
        val p = pages[activePage]
        host.beginEdit(activePage)
        updatePage(activePage, p.items + TapeItem(ItemIds.next(), r.left, r.top, r.width(), r.height(), host.tapeColor(), pattern = host.tapePattern()))
    }

    private fun toggleTapeAt(page: Int, x: Float, y: Float) {
        val p = pages.getOrNull(page) ?: return
        val hit = p.items.lastOrNull { it is TapeItem && it.bounds.contains(x, y) } as TapeItem? ?: return
        updatePage(page, p.items.map { if (it.id == hit.id) hit.copy(revealed = !hit.revealed) else it })
        buzz(HapticFeedbackConstants.CLOCK_TICK)
    }

    private var pendingCheckStrokeId: InProgressStrokeId? = null
    private val wetAssertionRunnable = Runnable {
        if (!BuildConfig.DEBUG) return@Runnable
        val staleId = pendingCheckStrokeId
        pendingCheckStrokeId = null
        val leaked = !touchActive && mode == Mode.NONE &&
            (strokeId != null || (staleId != null && staleId in strokePages))
        if (leaked) {
            android.util.Log.w("NoteCanvasView", "In-progress stroke survived pen-up")
        }
    }

    private fun assertNoSurvivingWetStroke(reason: String, finishedId: InProgressStrokeId? = null) {
        if (!BuildConfig.DEBUG) return
        if (strokeId != null || (reason == "cancel" && strokePages.isNotEmpty())) {
            android.util.Log.w("NoteCanvasView", "In-progress stroke survived $reason")
            return
        }
        if (finishedId != null && finishedId in strokePages) {
            pendingCheckStrokeId = finishedId
            removeCallbacks(wetAssertionRunnable)
            postDelayed(wetAssertionRunnable, 350L)
        }
    }

    private fun clearTransientExitState(
        cancelWetEvent: MotionEvent?,
        clearWet: Boolean,
        preserveStylusHandoff: Boolean = false,
    ) {
        removeCallbacks(holdRunnable)
        removeCallbacks(circleHoldRunnable)
        removeCallbacks(linkLongRunnable)
        removeCallbacks(textPressRunnable)
        removeCallbacks(penEmptyPressRunnable)
        stopEdgeScroll()
        fingerGrabPointer = -1
        selectionScrollPointer = -1
        stylusButtons.clearStrokeLatch(preserveHandoff = preserveStylusHandoff)
        penBtnTransformSawLiveButton = false
        holdShapeBasePts = emptyList()
        feel.stop()
        if (clearWet) {
            cancelActiveWetStroke(cancelWetEvent)
            if (circleDetector.isHoldArmed()) {
                circleDetector.reset()
                host.onCircleCandidate(null)
            }
        }
        armedDownEvent?.recycle(); armedDownEvent = null
        if (mode == Mode.LASSO) layer.stopAnts()
        layer.lasso = null
        layer.shapePreview = null
        layer.tapePreview = null
        layer.tapeFree = null
        layer.writeBoxPreview = null
        layer.eraserAt = null
        clearHover()
        liveMatrix = null
        lastErase = null
        holdFired = false
        capturingDrag = false
        dragMindId = -1L
        dragMindMoved = false
        dragMindOrigPos = emptyMap()
        clearStickyDrag()
        mode = Mode.NONE
        activePointer = -1
        layer.invalidate()
    }

    private fun cancelCurrent(e: MotionEvent?, preserveStylusHandoff: Boolean = false) {
        clearTransientExitState(
            cancelWetEvent = e ?: lastTouchEvent,
            clearWet = true,
            preserveStylusHandoff = preserveStylusHandoff,
        )
        assertNoSurvivingWetStroke("cancel", null)
    }

    // ------------------------------------------------------------- laser

    /** Laser is strictly a pointer and never converts to a lasso selection. */
    private fun laserUp() {
        layer.laserEnd()
    }

    // ----------------------------------------------------------- selection & gesture state (implementations in NoteCanvasEraser/Selection/Gestures/DocLayer.kt)

    /** Page-space loop drawn around a lasso selection (null = plain box). */
    internal var selectionOutline: List<Pt>? = null
    private var circleSelect = false
    internal val tmpMatrix = Matrix()

    fun selectItems(page: Int, ids: Set<Long>, outline: List<Pt>? = null) {
        if (selectionPage != page || selection != ids) selectionTransformEnabled = false
        selection = ids
        selectionPage = page
        selectionOutline = outline?.takeIf { it.size >= 3 }
        if (ids.isNotEmpty()) {
            layer.startAnts()
            layer.popSelection()
            syncFeel()
            feel.cue(PaperFeel.Cue.SELECT)
        } else {
            layer.stopAnts()
        }
        layer.invalidate()
        reportSelection()
    }

    fun clearSelection() {
        if (circleSelect) { circleSelect = false; host.onCircleSelect(false) }
        if (selection.isEmpty()) return
        selection = emptySet()
        selectionTransformEnabled = false
        selectionOutline = null
        liveMatrix = null
        layer.stopAnts()
        layer.invalidate()
        reportSelection()
    }

    internal var textSelecting = false
    internal var textPage = 0
    private fun isEmptyPaper(pageIndex: Int, screenX: Float, screenY: Float): Boolean {
        val page = pages.getOrNull(pageIndex) ?: return false
        val (x, y) = toLocal(screenX, screenY, pageIndex)
        if (x !in 0f..page.width || y !in 0f..page.height) return false
        return page.items.none { it.bounds.contains(x, y) }
    }

    private val penEmptyPressRunnable = Runnable {
        if (stylusPointer == -1 || !isEmptyPaper(activePage, downX, downY)) return@Runnable
        val page = activePage
        val x = downX
        val y = downY
        val (localX, localY) = toLocal(x, y, page)
        cancelCurrent(lastTouchEvent)
        mode = Mode.IGNORE
        host.onPenActive(false)
        buzz()
        host.onEmptyPageLongPress(page, localX, localY, x, y)
    }

    internal val textPressRunnable = Runnable {
        if (fingerMoved || maxFingers != 1 || mode != Mode.PAN) return@Runnable
        val (dx, dy) = toDoc(fingerStartX, fingerStartY)
        val pi = pageAt(dx, dy)
        val (lx, ly) = toLocal(fingerStartX, fingerStartY, pi)
        if (host.onTextPress(pi, lx, ly)) {
            textSelecting = true; textPage = pi
            scroller.forceFinished(true)
            buzz()
            layer.invalidate()
        } else if (!readOnly && isEmptyPaper(pi, fingerStartX, fingerStartY)) {
            mode = Mode.NONE
            velocity?.recycle(); velocity = null
            buzz(HapticFeedbackConstants.LONG_PRESS)
            host.onEmptyPageLongPress(pi, lx, ly, fingerStartX, fingerStartY)
        } else if (!readOnly) {
            val target = pages.getOrNull(pi)?.items?.lastOrNull { lassoAllows(it) && it.bounds.contains(lx, ly) }
            if (target != null) {
                selectItems(pi, setOf(target.id))
                fingerMoved = true
                if (beginGrab(fingerStartX, fingerStartY)) {
                    activePointer = fingerContactPointer
                    fingerGrabPointer = fingerContactPointer
                }
                buzz(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    /** Double-tap with a finger: zoom in to 2x around the tap, or back to fit. */
    internal var zoomAnim: ValueAnimator? = null

    fun resetWhiteboardView() {
        if (pages.isEmpty() || width == 0) return
        zoomAnim?.cancel()
        scroller.forceFinished(true)
        val page = currentIndex
        val p = pages[page]
        val fromS = scale; val fromX = transX; val fromY = transY
        val toS = fitScale(page)
        val toX = (width - p.width * toS) / 2f - ox(page) * toS
        val toY = (height - p.height * toS) / 2f - oy(page) * toS
        zoomAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (settings.animationsRemoved()) 180L else 280L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                scale = fromS + (toS - fromS) * t
                transX = fromX + (toX - fromX) * t
                transY = fromY + (toY - fromY) * t
                updateMatrix()
            }
            start()
        }
    }

    // ------------------------------------------------ pen button click / double click (hovering & BLE key)
    internal var lastPenTouchAt = 0L      // last time the pen touched the screen
    internal var pendingClick: Runnable? = null
    internal val hoverTimeout = Runnable { clearHover() }

    private fun updateHoverVisuals(x: Float, y: Float, sideHeld: Boolean, toolTypeEraser: Boolean) {
        if (selection.isNotEmpty() && !capturing && !linkPicking) {
            if (sideHeld && resolvedSideButtonAction() != SideButton.ERASER && !penBtnTransformActive) {
                penBtnTransformActive = true
                selectionTransformEnabled = true
            } else if (!sideHeld && penBtnTransformActive && mode != Mode.MOVE) {
                penBtnTransformActive = false
                selectionTransformEnabled = false
            }
        } else if (penBtnTransformActive && !sideHeld && mode != Mode.MOVE) {
            penBtnTransformActive = false
            selectionTransformEnabled = false
        }
        val erasing = !penBtnTransformActive && (
            toolTypeEraser ||
                (sideHeld && resolvedSideButtonAction() == SideButton.ERASER) ||
                (!sideHeld && tool == Tool.ERASER)
            )
        layer.hoverAt = if (erasing && stylusPointer == -1) x to y else null
        // Hover preview: custom imported hover cursor or a dot in the pen's colour and size.
        val hasCustomHover = settings.customHoverIconPath.isNotBlank()
        layer.hoverDot = if (!erasing && !penBtnTransformActive && settings.hoverCursor && stylusPointer == -1 && mode == Mode.NONE &&
            (hasCustomHover || tool == Tool.PEN || tool == Tool.CRAYON || tool == Tool.AUTO_TEXT || tool == Tool.HIGHLIGHTER || tool == Tool.SHAPE)
        ) {
            (host.hoverInk() ?: (0xFF3D6CF4.toInt() to 6f)).let { (c, s) -> Triple(x, y, c to s * scale) }
        } else {
            null
        }
        layer.invalidate()
        // Some pens never send HOVER_EXIT: drop the dot when hover reports stop.
        removeCallbacks(hoverTimeout); postDelayed(hoverTimeout, 350)
    }

    internal fun handleStylusKeyEvent(event: KeyEvent): Boolean {
        if (readOnly || !isAttachedToWindow || !isShown) return false
        val descriptor = event.device?.descriptor.orEmpty()
        val binding = com.pronotes.app.data.SettingsStore.get(context).pens.value.asSequence()
            .flatMap { it.keyBindings.asSequence() }
            .firstOrNull { descriptor.isNotBlank() && it.device == descriptor && it.code == event.keyCode }
        if (binding != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                val hx = if (lastHoverX.isNaN()) width * .5f else lastHoverX
                val hy = if (lastHoverY.isNaN()) height * .5f else lastHoverY
                host.onPenButton(false, hx, hy, event.device?.name.orEmpty(), binding.action)
            }
            return true
        }
        val mapped = if (event.keyCode > 0) com.pronotes.app.data.SettingsStore.get(context).pens.value.firstOrNull {
            it.buttonCode == event.keyCode && it.buttonDevice.isNotBlank() &&
                it.buttonDevice == event.device?.descriptor
        } else null
        if (mapped == null && !StylusButtonTracker.isStylusKeyEvent(event)) return false
        val now = SystemClock.uptimeMillis()
        lastStylusTime = now
        sawStylus = true
        if (mapped == null) event.device?.name?.takeIf { it.isNotBlank() && lastStylusDeviceName.isBlank() }?.let { devName ->
            lastStylusDeviceName = devName
            penSide = host.penProfile(devName).sideButton
        }
        val hx = if (lastHoverX.isNaN()) width * 0.5f else lastHoverX
        val hy = if (lastHoverY.isNaN()) height * 0.5f else lastHoverY
        val prof = mapped ?: host.penProfile(lastStylusDeviceName)
        val outcome = stylusButtons.onStylusKeyEvent(
            nowMs = now,
            action = event.action,
            repeatCount = event.repeatCount,
            isTouchingCanvas = stylusPointer != -1,
            suppressClick = selection.isNotEmpty() || penBtnTransformActive,
            lastPenTouchAtMs = lastPenTouchAt,
            doubleClickWindowMs = settings.penClickDelay.ms,
            hasDoubleClickAction = prof.doubleClick != com.pronotes.app.data.PenAction.NONE,
        )
        if (event.action == KeyEvent.ACTION_DOWN) applyHeldSideActionAtContact()
        if (stylusHovering && stylusPointer == -1) {
            updateHoverVisuals(hx, hy, stylusButtons.isCurrentlyHeld(), toolTypeEraser = false)
        }
        dispatchPenButtonOutcome(outcome, hx, hy, prof.name)
        return true
    }

    private fun applyHeldSideActionAtContact() {
        val action = resolvedSideButtonAction()
        if (stylusPointer == -1 || action == SideButton.NONE || !stylusButtons.isCurrentlyHeld()) return
        if (mode != Mode.INK && !circleDetector.isHoldArmed()) return
        val contact = lastTouchEvent ?: return
        if (contact.findPointerIndex(stylusPointer) < 0) return
        handleDraw(contact, MotionEvent.ACTION_MOVE, stylusPointer)
    }

    // Stylus hover & side button events: show the eraser ring when the side button is held over the page,
    // preserve hover-to-touch button handoff across ACTION_HOVER_EXIT (critical on Samsung Galaxy Tab S7+),
    // handle legacy Samsung hover actions (215..218), and return true so One UI / Compose do not swallow
    // stylus button presses as context clicks.
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val tt = event.getToolType(0)
        val action = event.actionMasked
        val isButtonEvent = action == MotionEvent.ACTION_BUTTON_PRESS || action == MotionEvent.ACTION_BUTTON_RELEASE
        val isLegacyHover = action in 215..218
        val isStylusEvent = tt == MotionEvent.TOOL_TYPE_STYLUS ||
            tt == MotionEvent.TOOL_TYPE_ERASER ||
            isLegacyHover ||
            isStylusPointer(event, 0) ||
            (isButtonEvent && stylusButtons.buttonDown && tt != MotionEvent.TOOL_TYPE_MOUSE)
        if (isStylusEvent && action != MotionEvent.ACTION_SCROLL) {
            val now = SystemClock.uptimeMillis()
            lastStylusTime = now; sawStylus = true
            event.device?.name?.takeIf { it.isNotBlank() }?.let { devName ->
                lastStylusDeviceName = devName
                penSide = host.penProfile(devName).sideButton
            }
            when (action) {
                MotionEvent.ACTION_HOVER_EXIT, 216, 218 -> {
                    // Android always dispatches ACTION_HOVER_EXIT right before ACTION_DOWN (often with buttonState == 0 on Tab S7+).
                    // Preserve the button-held handoff timestamp instead of wiping it or treating hover exit as a click!
                    stylusHovering = false
                    val heldOnExit = sideButtonHeld(event, 0) || tt == MotionEvent.TOOL_TYPE_ERASER
                    stylusButtons.onHoverExit(now, heldOnExit)
                    if (penBtnTransformActive && mode != Mode.MOVE) {
                        penBtnTransformActive = false
                        selectionTransformEnabled = false
                    }
                    clearHover()
                    return true
                }
                MotionEvent.ACTION_HOVER_MOVE,
                MotionEvent.ACTION_HOVER_ENTER,
                215, 217,
                MotionEvent.ACTION_BUTTON_PRESS,
                MotionEvent.ACTION_BUTTON_RELEASE -> {
                    lastHoverX = event.x
                    lastHoverY = event.y
                    if (action == MotionEvent.ACTION_HOVER_ENTER || action == MotionEvent.ACTION_HOVER_MOVE || action == 215 || action == 217) {
                        stylusHovering = true
                    }
                    trackPenButton(event)
                    if (action == MotionEvent.ACTION_BUTTON_PRESS || action == 215) applyHeldSideActionAtContact()
                    val sideHeld = sideButtonHeld(event, 0) || stylusButtons.isCurrentlyHeld()
                    if (stylusPointer == -1) {
                        updateHoverVisuals(
                            x = event.x,
                            y = event.y,
                            sideHeld = sideHeld,
                            toolTypeEraser = tt == MotionEvent.TOOL_TYPE_ERASER && resolvedSideButtonAction() == SideButton.ERASER,
                        )
                    }
                    return true
                }
            }
        }
        return super.dispatchGenericMotionEvent(event)
    }

    fun refresh() = layer.invalidate()
}

/** Keep offscreen retained state from widening a visible range to thousands of pages. */
internal fun boundedViewportRange(first: Int, last: Int, pageCount: Int, current: Int, active: Int, selection: Int): IntRange {
    if (pageCount <= 0) return IntRange.EMPTY
    val currentPage = current.coerceIn(0, pageCount - 1)
    if (first > last || first >= pageCount || last < 0) return currentPage..currentPage
    var low = first.coerceAtLeast(0)
    var high = last.coerceAtMost(pageCount - 1)
    if (currentPage in (low - 1)..(high + 1)) {
        low = minOf(low, (currentPage - 1).coerceAtLeast(0))
        high = maxOf(high, (currentPage + 1).coerceAtMost(pageCount - 1))
    }
    // activePage initially points to zero and can remain there for the entire reading session.
    if (active in 0 until pageCount && active in (low - 1)..(high + 1)) {
        low = minOf(low, (active - 1).coerceAtLeast(0))
        high = maxOf(high, (active + 1).coerceAtMost(pageCount - 1))
    }
    if (selection in 0 until pageCount && selection in (low - 1)..(high + 1)) {
        low = minOf(low, selection)
        high = maxOf(high, selection)
    }
    return low..high
}

internal fun findPageAt(
    pages: List<Page>,
    origins: FloatArray,
    vertical: Boolean,
    originsMonotonic: Boolean,
    dx: Float,
    dy: Float,
): Int {
    val count = pages.size
    if (count == 0) return -1
    fun ox(i: Int) = if (i * 2 < origins.size) origins[i * 2] else 0f
    fun oy(i: Int) = if (i * 2 + 1 < origins.size) origins[i * 2 + 1] else 0f

    if (originsMonotonic && count > 12) {
        val coord = if (vertical) dy else dx
        var lo = 0
        var hi = count - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val p = pages[mid]
            val s = if (vertical) oy(mid) else ox(mid)
            val e = s + if (vertical) p.height else p.width
            if (coord < s) {
                hi = mid - 1
            } else if (coord > e) {
                lo = mid + 1
            } else {
                return mid
            }
        }
        val a = hi.coerceIn(0, count - 1)
        val b = lo.coerceIn(0, count - 1)
        if (a == b) return a
        val pa = pages[a]
        val pb = pages[b]
        val da = abs(coord - ((if (vertical) oy(a) else ox(a)) + (if (vertical) pa.height else pa.width) * 0.5f))
        val db = abs(coord - ((if (vertical) oy(b) else ox(b)) + (if (vertical) pb.height else pb.width) * 0.5f))
        return if (da <= db) a else b
    }
    for (i in 0 until count) {
        val p = pages[i]
        if (dx >= ox(i) && dx <= ox(i) + p.width && dy >= oy(i) && dy <= oy(i) + p.height) return i
    }
    var best = 0
    var bestD = Float.MAX_VALUE
    for (i in 0 until count) {
        val p = pages[i]
        val d = if (vertical) abs(dy - (oy(i) + p.height / 2f)) else abs(dx - (ox(i) + p.width / 2f))
        if (d < bestD) {
            bestD = d
            best = i
        }
    }
    return best
}

