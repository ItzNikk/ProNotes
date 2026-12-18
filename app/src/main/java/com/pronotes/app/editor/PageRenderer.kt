package com.pronotes.app.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import com.pronotes.app.data.PaperStyle
import java.io.File

@RequiresApi(29)
private object Api29PageRendererHelper {
    fun drawCachedPaperNode(
        canvas: Canvas,
        cache: LruCache<String, Any>,
        key: String,
        w: Int,
        h: Int,
        record: (Canvas) -> Unit,
    ) {
        var node = cache.get(key) as? android.graphics.RenderNode
        if (node == null || !node.hasDisplayList()) {
            node = android.graphics.RenderNode("paper_$key").apply {
                setPosition(0, 0, w.coerceAtLeast(1), h.coerceAtLeast(1))
                val rc = beginRecording()
                try {
                    record(rc)
                } finally {
                    endRecording()
                }
            }
            cache.put(key, node)
        }
        canvas.drawRenderNode(node)
    }

    fun setLighten(paint: Paint) {
        paint.blendMode = android.graphics.BlendMode.LIGHTEN
    }

    fun setMultiply(paint: Paint) {
        paint.blendMode = android.graphics.BlendMode.MULTIPLY
    }
}

/**
 * Self-calibrating PDF color pipeline that detects and automatically fixes Android/OEM PdfRenderer
 * Red<->Blue (BGR vs RGB) channel swap bugs (including partial embedded-image / SMask BGR bugs on
 * HyperOS and Android 15/16 MediaProvider builds) with zero overhead on healthy devices.
 */
object PdfColorPipeline {
    enum class Strategy {
        NATIVE_DISPLAY,
        NATIVE_PRINT,
        SWAP_RB_DISPLAY,
        PDFBOX_ACCURATE,
    }

    @Volatile private var appContext: android.content.Context? = null
    @Volatile private var pdfBoxInitialized = false
    @Volatile private var detectedStrategy: Strategy? = null
    @Volatile var userForceAccurateColors: Boolean = false

    fun init(context: android.content.Context) {
        appContext = context.applicationContext
        userForceAccurateColors = runCatching {
            com.pronotes.app.data.SettingsStore.get(context).settings.value.pdfAccurateColors
        }.getOrDefault(false)
    }

    internal fun ensurePdfBoxInitialized() {
        if (pdfBoxInitialized) return
        val ctx = appContext ?: return
        synchronized(this) {
            if (!pdfBoxInitialized) {
                runCatching {
                    com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(ctx)
                    pdfBoxInitialized = true
                }
            }
        }
    }

    fun createSrgbWhiteBitmap(width: Int, height: Int): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val bmp = if (android.os.Build.VERSION.SDK_INT >= 26) {
            runCatching {
                Bitmap.createBitmap(
                    w,
                    h,
                    Bitmap.Config.ARGB_8888,
                    true,
                    android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB),
                )
            }.getOrElse { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
        } else {
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }
        bmp.eraseColor(Color.WHITE)
        return bmp
    }

    internal fun isRedBlueSwapped(argb: Int): Boolean {
        val r = Color.red(argb)
        val b = Color.blue(argb)
        return b > r + 60
    }

    internal fun swapRedBlueInPlace(bmp: Bitmap) {
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0 || !bmp.isMutable) return
        val row = IntArray(w)
        for (y in 0 until h) {
            bmp.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                val p = row[x]
                val a = p and 0xFF000000.toInt()
                val r = (p ushr 16) and 0xFF
                val g = p and 0x0000FF00
                val b = p and 0xFF
                row[x] = a or (b shl 16) or g or r
            }
            bmp.setPixels(row, 0, w, 0, y, w, 1)
        }
    }

    fun effectiveStrategy(cacheDirHint: File? = null): Strategy {
        if (userForceAccurateColors) return Strategy.PDFBOX_ACCURATE
        detectedStrategy?.let { return it }
        synchronized(this) {
            detectedStrategy?.let { return it }
            val resolved = runProbe(cacheDirHint ?: appContext?.cacheDir)
            detectedStrategy = resolved
            return resolved
        }
    }

    private fun runProbe(dir: File?): Strategy {
        val baseDir = dir?.takeIf { it.exists() || it.mkdirs() } ?: return Strategy.NATIVE_DISPLAY
        val probeFile = File(baseDir, ".pronotes_pdf_color_probe.pdf")
        return try {
            probeFile.writeBytes(buildRedColorProbePdf())
            PdfRenderer(ParcelFileDescriptor.open(probeFile, ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
                if (r.pageCount <= 0) return Strategy.NATIVE_DISPLAY
                r.openPage(0).use { page ->
                    val dispBmp = createSrgbWhiteBitmap(48, 16)
                    try {
                        page.render(dispBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val vecSwapped = isRedBlueSwapped(dispBmp.getPixel(8, 8))
                        val imgSwapped = isRedBlueSwapped(dispBmp.getPixel(24, 8))
                        val smaskSwapped = isRedBlueSwapped(dispBmp.getPixel(40, 8))
                        if (!vecSwapped && !imgSwapped && !smaskSwapped) {
                            return Strategy.NATIVE_DISPLAY
                        }
                        // Check if RENDER_MODE_FOR_PRINT avoids the swap natively
                        val printBmp = createSrgbWhiteBitmap(48, 16)
                        try {
                            page.render(printBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val pVec = isRedBlueSwapped(printBmp.getPixel(8, 8))
                            val pImg = isRedBlueSwapped(printBmp.getPixel(24, 8))
                            val pSmask = isRedBlueSwapped(printBmp.getPixel(40, 8))
                            if (!pVec && !pImg && !pSmask) {
                                return Strategy.NATIVE_PRINT
                            }
                        } finally {
                            printBmp.recycle()
                        }
                        if (vecSwapped && imgSwapped && smaskSwapped) {
                            Strategy.SWAP_RB_DISPLAY
                        } else {
                            // Partial bug: vector is RGB while embedded image/SMask is BGR -> use PDFBox sRGB renderer
                            Strategy.PDFBOX_ACCURATE
                        }
                    } finally {
                        dispBmp.recycle()
                    }
                }
            }
        } catch (_: Throwable) {
            Strategy.NATIVE_DISPLAY
        } finally {
            runCatching { probeFile.delete() }
        }
    }

    /** Synthesizes a valid 48x16 1-page PDF with 3 pure-red patches: vector, raw DeviceRGB image, and Flate+SMask image. */
    internal fun buildRedColorProbePdf(): ByteArray {
        val baos = java.io.ByteArrayOutputStream(1024)
        val offsets = IntArray(8)
        fun writeAscii(s: String) = baos.write(s.toByteArray(Charsets.US_ASCII))
        fun startObj(n: Int) {
            offsets[n] = baos.size()
            writeAscii("$n 0 obj\n")
        }
        fun endObj() = writeAscii("\nendobj\n")

        val contentStream = "1 0 0 rg 0 0 16 16 re f\nq 16 0 0 16 16 0 cm /Im1 Do Q\nq 16 0 0 16 32 0 cm /Im2 Do Q\n"
        val rawRed2x2 = byteArrayOf(
            0xFF.toByte(), 0x00, 0x00, 0xFF.toByte(), 0x00, 0x00,
            0xFF.toByte(), 0x00, 0x00, 0xFF.toByte(), 0x00, 0x00,
        )
        val flateRed2x2 = java.io.ByteArrayOutputStream().also { out ->
            java.util.zip.DeflaterOutputStream(out).use { it.write(rawRed2x2) }
        }.toByteArray()
        val alphaMask2x2 = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())

        writeAscii("%PDF-1.4\n")
        startObj(1); writeAscii("<< /Type /Catalog /Pages 2 0 R >>"); endObj()
        startObj(2); writeAscii("<< /Type /Pages /Kids [3 0 R] /Count 1 >>"); endObj()
        startObj(3); writeAscii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 48 16] /Resources << /XObject << /Im1 5 0 R /Im2 6 0 R >> >> /Contents 4 0 R >>"); endObj()
        startObj(4); writeAscii("<< /Length ${contentStream.length} >>\nstream\n$contentStream\nendstream"); endObj()
        startObj(5)
        writeAscii("<< /Type /XObject /Subtype /Image /Width 2 /Height 2 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Length ${rawRed2x2.size} >>\nstream\n")
        baos.write(rawRed2x2)
        writeAscii("\nendstream")
        endObj()
        startObj(6)
        writeAscii("<< /Type /XObject /Subtype /Image /Width 2 /Height 2 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /SMask 7 0 R /Length ${flateRed2x2.size} >>\nstream\n")
        baos.write(flateRed2x2)
        writeAscii("\nendstream")
        endObj()
        startObj(7)
        writeAscii("<< /Type /XObject /Subtype /Image /Width 2 /Height 2 /ColorSpace /DeviceGray /BitsPerComponent 8 /Length ${alphaMask2x2.size} >>\nstream\n")
        baos.write(alphaMask2x2)
        writeAscii("\nendstream")
        endObj()

        val xrefPos = baos.size()
        writeAscii("xref\n0 8\n0000000000 65535 f \n")
        for (i in 1..7) {
            writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        writeAscii("trailer\n<< /Size 8 /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return baos.toByteArray()
    }
}

/**
 * Central resolution and tile-sizing policy ensuring PDFs retain crisp native sharpness
 * across editor views, deep zoom, Reader Mode, and Book Reader without OOM.
 */
object PdfQualityPolicy {
    const val CACHE_SHARPNESS_THRESHOLD = 0.95f
    const val EDITOR_MIN_BASE_WIDTH_PX = 1080
    const val EDITOR_MAX_BASE_WIDTH_PX = 2688
    const val EDITOR_BASE_PIXEL_BUDGET = 9_500_000f
    const val EDITOR_DETAIL_MAX_DIM_PX = 3840f
    const val EDITOR_DETAIL_PIXEL_BUDGET = 12_000_000f
    const val READER_MIN_WIDTH_PX = 960
    const val READER_MAX_WIDTH_PX = 2800
    const val BOOK_READER_MIN_WIDTH_PX = 1080
    const val BOOK_READER_MAX_WIDTH_PX = 2880

    // Leave room for two adjacent pages. Deep zoom uses separate detail tiles.
    fun cachedPageWidth(target: Int, aspect: Float, cacheBytes: Int): Int {
        val ratio = if (aspect.isFinite() && aspect > 0f) aspect.toDouble() else 1.0
        val pixelLimit = cacheBytes / 12.0
        return minOf(target, kotlin.math.sqrt(pixelLimit / ratio).toInt(), (8192 / ratio).toInt())
            .coerceAtLeast(1)
    }

    fun editorBaseRenderWidth(displayedWidthPx: Int, aspectRatio: Float): Int {
        val safeAspect = aspectRatio.coerceIn(0.2f, 8f)
        var want = (((displayedWidthPx.coerceAtLeast(1) + 127) / 128) * 128)
            .coerceIn(EDITOR_MIN_BASE_WIDTH_PX, EDITOR_MAX_BASE_WIDTH_PX)
        if (want.toFloat() * want.toFloat() * safeAspect > EDITOR_BASE_PIXEL_BUDGET) {
            want = kotlin.math.sqrt(EDITOR_BASE_PIXEL_BUDGET / safeAspect).toInt()
                .coerceAtLeast(768)
        }
        return want
    }

    fun editorDetailTileSize(regionWidth: Float, regionHeight: Float, screenScale: Float): Pair<Int, Int> {
        val rawW = (regionWidth * screenScale).coerceAtLeast(1f)
        val rawH = (regionHeight * screenScale).coerceAtLeast(1f)
        var k = minOf(1f, EDITOR_DETAIL_MAX_DIM_PX / rawW, EDITOR_DETAIL_MAX_DIM_PX / rawH)
        val px = rawW * k * rawH * k
        if (px > EDITOR_DETAIL_PIXEL_BUDGET) {
            k *= kotlin.math.sqrt(EDITOR_DETAIL_PIXEL_BUDGET / px)
        }
        val ow = (rawW * k).toInt().coerceAtLeast(1)
        val oh = (rawH * k).toInt().coerceAtLeast(1)
        return ow to oh
    }

    fun shouldRequestDetailTile(displayedPdfWidthPx: Float, cachedBitmapWidth: Int?): Boolean {
        if (displayedPdfWidthPx < 1350f) return false
        if (cachedBitmapWidth == null) return displayedPdfWidthPx >= 2400f
        return displayedPdfWidthPx > cachedBitmapWidth * 1.04f
    }

    fun bookReaderRenderWidth(perPagePx: Float, zoom: Float): Int {
        val raw = (perPagePx.coerceAtLeast(320f) * zoom.coerceIn(1f, 2.5f) * 1.15f).toInt()
        return (((raw + 159) / 160) * 160).coerceIn(BOOK_READER_MIN_WIDTH_PX, BOOK_READER_MAX_WIDTH_PX)
    }
}

/** Renders PDF backgrounds with color-accurate sRGB output and keeps a bounded bitmap cache. */
class PdfPages(private val file: File, cacheContext: android.content.Context? = null) {
    private val diskCache = cacheContext?.applicationContext?.let { PdfReopenCache(it, file) }
    private var renderer: PdfRenderer? = null
    private var pdDoc: com.tom_roush.pdfbox.pdmodel.PDDocument? = null
    private var pdRenderer: com.tom_roush.pdfbox.rendering.PDFRenderer? = null
    @Volatile private var closed = false
    // Bounded memory cache of rendered ARGB_8888 sRGB PDF pages.
    private val cache = object : LruCache<Int, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 8).coerceIn(32L * 1024 * 1024, 128L * 1024 * 1024).toInt(),
    ) {
        override fun sizeOf(key: Int, value: Bitmap) = value.allocationByteCount
    }
    private val memoryTrimListener = com.pronotes.app.data.MemoryTrimRegistry.Listener { level ->
        if (com.pronotes.app.data.MemoryTrimRegistry.isCriticalLevel(level)) {
            cache.evictAll()
        } else {
            cache.trimToSize(cache.maxSize() / 2)
        }
    }

    init {
        com.pronotes.app.data.MemoryTrimRegistry.register(memoryTrimListener)
    }

    val exists: Boolean get() = file.exists()

    @Synchronized
    private fun open(): PdfRenderer? {
        if (closed) return null
        if (renderer == null && file.exists()) {
            renderer = runCatching {
                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfRenderer(fd)
                } catch (failure: Throwable) {
                    fd.close()
                    throw failure
                }
            }.getOrNull()
        }
        return renderer
    }

    @Synchronized
    private fun openPdfBox(): com.tom_roush.pdfbox.rendering.PDFRenderer? {
        if (closed || !file.exists()) return null
        if (pdRenderer == null) {
            PdfColorPipeline.ensurePdfBoxInitialized()
            val doc = runCatching {
                com.tom_roush.pdfbox.pdmodel.PDDocument.load(
                    file,
                    "",
                    com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly(),
                )
            }.getOrNull() ?: return null
            pdDoc = doc
            pdRenderer = com.tom_roush.pdfbox.rendering.PDFRenderer(doc).apply {
                // Keep full embedded image detail instead of downsampling PDF photos/diagrams.
                isSubsamplingAllowed = false
            }
        }
        return pdRenderer
    }

    fun cached(index: Int): Bitmap? = cache.get(index)?.takeUnless { it.isRecycled }

    fun fitWidth(target: Int, aspect: Float) =
        PdfQualityPolicy.cachedPageWidth(target, aspect, cache.maxSize())

    fun evictCache() {
        cache.evictAll()
    }

    private fun renderViaPdfBox(index: Int, width: Int, height: Int): Bitmap? {
        val pr = openPdfBox() ?: return null
        val doc = pdDoc ?: return null
        if (index !in 0 until doc.numberOfPages) return null
        return runCatching {
            val pdPage = doc.getPage(index)
            val box = pdPage.cropBox ?: pdPage.mediaBox
            val rot = ((pdPage.rotation % 360) + 360) % 360
            val pageW = if (rot == 90 || rot == 270) box.height else box.width
            val scale = (width.coerceAtLeast(1) / pageW.coerceAtLeast(1f)).coerceIn(0.15f, 6.5f)
            val rendered = pr.renderImage(index, scale, com.tom_roush.pdfbox.rendering.ImageType.RGB)
            if (rendered.width == width && rendered.height == height) {
                rendered
            } else {
                val out = PdfColorPipeline.createSrgbWhiteBitmap(width, height)
                Canvas(out).drawBitmap(
                    rendered,
                    null,
                    RectF(0f, 0f, width.toFloat(), height.toFloat()),
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG),
                )
                rendered.recycle()
                out
            }
        }.getOrNull()
    }

    /** Blocking; call from a background thread. */
    @Synchronized
    fun render(index: Int, width: Int, height: Int, useCache: Boolean = true): Bitmap? {
        if (closed) return null
        // Reuse a cached page only when it matches the requested sharpness closely.
        if (useCache) cache.get(index)?.let {
            if (!it.isRecycled && it.width >= width * PdfQualityPolicy.CACHE_SHARPNESS_THRESHOLD) return it
        }
        val strategy = PdfColorPipeline.effectiveStrategy(file.parentFile)
        if (useCache) diskCache?.read(index, width, height, strategy.name)?.let { bitmap ->
            cache.put(index, bitmap)
            bitmap.prepareToDraw()
            return bitmap
        }
        fun rememberRendered(bitmap: Bitmap) {
            cache.put(index, bitmap)
            bitmap.prepareToDraw()
            diskCache?.write(index, width, height, strategy.name, bitmap)
        }
        if (strategy == PdfColorPipeline.Strategy.PDFBOX_ACCURATE) {
            val boxBmp = runCatching { renderViaPdfBox(index, width, height) }.getOrNull()
            if (boxBmp != null) {
                if (useCache && !closed) {
                    rememberRendered(boxBmp)
                }
                return boxBmp
            }
        }
        fun fallback(): Bitmap? {
            if (strategy == PdfColorPipeline.Strategy.PDFBOX_ACCURATE) return null
            return runCatching { renderViaPdfBox(index, width, height) }.getOrNull()?.also {
                if (useCache && !closed) rememberRendered(it)
            }
        }
        val r = open() ?: return fallback()
        if (index !in 0 until r.pageCount) return fallback()
        val mode = if (strategy == PdfColorPipeline.Strategy.NATIVE_PRINT) {
            PdfRenderer.Page.RENDER_MODE_FOR_PRINT
        } else {
            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
        }
        return runCatching {
            r.openPage(index).use { page ->
                val bmp = PdfColorPipeline.createSrgbWhiteBitmap(width, height)
                page.render(bmp, null, null, mode)
                if (strategy == PdfColorPipeline.Strategy.SWAP_RB_DISPLAY) {
                    PdfColorPipeline.swapRedBlueInPlace(bmp)
                }
                if (useCache && !closed) {
                    rememberRendered(bmp)
                }
                bmp
            }
        }.getOrNull() ?: fallback()
    }

    /**
     * Renders only [region] of a page (page units; the whole page is [pageW] units wide) into an
     * [outW] x [outH] bitmap. Used for sharp detail when zoomed in, without a giant full-page bitmap.
     */
    @Synchronized
    fun renderRegion(index: Int, pageW: Float, region: RectF, outW: Int, outH: Int): Bitmap? {
        if (closed || outW <= 0 || outH <= 0) return null
        val strategy = PdfColorPipeline.effectiveStrategy(file.parentFile)
        fun boxTile(): Bitmap? {
            val pr = runCatching { openPdfBox() }.getOrNull()
            val doc = pdDoc
            if (pr != null && doc != null && index in 0 until doc.numberOfPages) {
                val boxRegion = runCatching {
                    val pdPage = doc.getPage(index)
                    val box = pdPage.cropBox ?: pdPage.mediaBox
                    val rot = ((pdPage.rotation % 360) + 360) % 360
                    val ptW = if (rot == 90 || rot == 270) box.height else box.width
                    val u2p = ptW / pageW.coerceAtLeast(1f)
                    val s = (outW / (region.width() * u2p).coerceAtLeast(1f)).coerceIn(0.2f, 8.0f)
                    val bmp = PdfColorPipeline.createSrgbWhiteBitmap(outW, outH)
                    val canvas = Canvas(bmp)
                    canvas.scale(s, s)
                    canvas.translate(-region.left * u2p, -region.top * u2p)
                    pr.renderPageToGraphics(index, Paint(), canvas, 1f)
                    bmp.prepareToDraw()
                    bmp
                }.getOrNull()
                return boxRegion
            }
            return null
        }
        val preferBox = strategy == PdfColorPipeline.Strategy.PDFBOX_ACCURATE
        if (preferBox) boxTile()?.let { return it }
        fun retryTile() = if (preferBox) null else boxTile()
        val r = open() ?: return retryTile()
        if (index !in 0 until r.pageCount) return retryTile()
        val mode = if (strategy == PdfColorPipeline.Strategy.NATIVE_PRINT) {
            PdfRenderer.Page.RENDER_MODE_FOR_PRINT
        } else {
            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
        }
        return runCatching {
            r.openPage(index).use { page ->
                val u2p = page.width / pageW                    // page units -> PDF points
                val s = outW / (region.width() * u2p)           // PDF points -> bitmap pixels
                val m = android.graphics.Matrix().apply {
                    setTranslate(-region.left * u2p, -region.top * u2p)
                    postScale(s, s)
                }
                val bmp = PdfColorPipeline.createSrgbWhiteBitmap(outW, outH)
                page.render(bmp, null, m, mode)
                if (strategy == PdfColorPipeline.Strategy.SWAP_RB_DISPLAY) {
                    PdfColorPipeline.swapRedBlueInPlace(bmp)
                }
                bmp.prepareToDraw()
                bmp
            }
        }.getOrNull() ?: retryTile()
    }

    @Synchronized
    fun close() {
        closed = true
        runCatching { renderer?.close() }
        renderer = null
        runCatching { pdDoc?.close() }
        pdDoc = null
        pdRenderer = null
        cache.evictAll()
    }
}

/** Shared drawing code for the live canvas, thumbnails, previews and PDF export. */
class PageRenderer(
    private val noteDir: File?,
    private val isBackgroundRenderer: Boolean = false,
) {
    private class CachedPageBitmap(
        val itemsHash: Int,
        val bucket: Int,
        val bitmap: Bitmap,
        val rect: RectF,
    )

    private val pageBitmapCache = LruCache<String, CachedPageBitmap>(4)
    private val pageCacheInFlight = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val bgExecutor: java.util.concurrent.ExecutorService? = if (isBackgroundRenderer) null else {
        java.util.concurrent.Executors.newSingleThreadExecutor { r ->
            Thread(r, "ProNotes-PageCache").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
            }
        }
    }
    private val bgRenderer: PageRenderer by lazy { PageRenderer(noteDir, isBackgroundRenderer = true) }
    private val cacheMatrixVals = FloatArray(9)
    @Volatile var stickyNavLookup: ((Long) -> Pair<Int, Int>?)? = null

    private val cacheLock = Any()
    private val visibilityCache = java.util.IdentityHashMap<List<PageItem>, Pair<Set<Long>, Set<Long>>>()

    private fun visibilityMetadata(items: List<PageItem>): Pair<Set<Long>, Set<Long>> {
        synchronized(cacheLock) {
            visibilityCache[items]?.let { return it }
        }
        val converted = HashSet<Long>()
        val collapsedAttached = HashSet<Long>()
        for (item in items) when (item) {
            is WriteBoxItem -> if (item.isConverted) converted.addAll(item.inkItemIds)
            is StickyItem -> if (item.collapsed && item.attachedIds.isNotEmpty()) collapsedAttached.addAll(item.attachedIds)
            else -> Unit
        }
        val res = converted to collapsedAttached
        synchronized(cacheLock) {
            if (visibilityCache.size >= 8) visibilityCache.clear()
            visibilityCache[items] = res
        }
        return res
    }
    private val memoryTrimListener = com.pronotes.app.data.MemoryTrimRegistry.Listener { level ->
        if (com.pronotes.app.data.MemoryTrimRegistry.isCriticalLevel(level)) {
            evictCaches()
        } else {
            images.trimToSize(images.maxSize() / 2)
        }
    }
    init {
        com.pronotes.app.data.MemoryTrimRegistry.register(memoryTrimListener)
    }

    private val paperNodeCache: LruCache<String, Any>? = if (android.os.Build.VERSION.SDK_INT >= 29) {
        object : LruCache<String, Any>(16) {
            override fun entryRemoved(evicted: Boolean, key: String, oldValue: Any, newValue: Any?) {
                if (android.os.Build.VERSION.SDK_INT >= 29 && oldValue is android.graphics.RenderNode) {
                    runCatching { oldValue.discardDisplayList() }
                }
            }
        }
    } else null
    private val stickyLayoutCache = LruCache<String, StaticLayout>(64)
    private val mindLayoutCache = LruCache<String, StaticLayout>(64)
    private val texturedStrokeCache = java.util.WeakHashMap<InkItem, TexturedStrokePaths>()
    private val textLineCache = java.util.WeakHashMap<TextItem, CachedTextLines>()
    private val mindMapScratchPt = FloatArray(2)
    private val paperRectScratch = RectF()

    private class TexturedStrokePaths(
        val baseW: Float,
        val tiers: Array<Path?>,
        val tierWidths: FloatArray,
        val tierAlphas: IntArray,
        val accentTiers: Array<Path?>,
        val accentWidths: FloatArray,
        val accentAlphas: IntArray,
    )

    private class CachedTextLines(
        val lines: List<List<StyledTextSpan>>,
        val spanWidths: List<FloatArray>,
        val widths: FloatArray,
        val gradient: android.graphics.LinearGradient?,
        val styleHash: Int,
    )

    /** Optional per-item visible character cap used during quick letter-by-letter Auto-Text reveal. */
    internal val textRevealAlpha = HashMap<Long, Int>()
    internal val textRevealProgress = HashMap<Long, Float>()

    fun evictCaches() {
        synchronized(cacheLock) {
            images.evictAll()
            tapeTiles.clear()
            partsCache.clear()
            visibilityCache.clear()
            hiddenMindCache.clear()
            spatialCache.clear()
            texturedStrokeCache.clear()
            compatibleStrokeCache.clear()
            textLineCache.clear()
        }
        paperNodeCache?.evictAll()
        synchronized(pageBitmapCache) { pageBitmapCache.evictAll() }
        pageCacheInFlight.clear()
        stickyLayoutCache.evictAll()
        mindLayoutCache.evictAll()
    }
    private val strokeRendererOrNull: CanvasStrokeRenderer? by lazy {
        runCatching { CanvasStrokeRenderer.create() }.getOrNull()
    }

    var paperColor: Int = Color.WHITE

    /** Highlighter ink goes under pen ink, like a real highlighter under printed text. */
    var highlighterBehind: Boolean = true

    /** Currently selected mind-map node (gets an active focus ring). */
    var activeMindNodeId: Long? = null

    /** Text item currently being edited inline on-page (hidden on canvas to prevent double rendering). */
    var hiddenTextItemId: Long? = null
    var hiddenStickyItemId: Long? = null

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    /** PDF reading appearance: Light (original), Warm (eye-comfort amber tint), or Dark (low-glare night invert). */
    var pdfDisplayMode: com.pronotes.app.data.PdfDisplayMode = com.pronotes.app.data.PdfDisplayMode.LIGHT

    /** Convenience alias for Dark PDF mode (kept for backward compatibility). */
    var darkPdf: Boolean
        get() = pdfDisplayMode == com.pronotes.app.data.PdfDisplayMode.DARK
        set(value) {
            pdfDisplayMode = when {
                value -> com.pronotes.app.data.PdfDisplayMode.DARK
                pdfDisplayMode == com.pronotes.app.data.PdfDisplayMode.DARK -> com.pronotes.app.data.PdfDisplayMode.LIGHT
                else -> pdfDisplayMode
            }
        }

    private val invertPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = android.graphics.ColorMatrixColorFilter(
            floatArrayOf(
                -0.86f, 0f, 0f, 0f, 238f,
                0f, -0.86f, 0f, 0f, 240f,
                0f, 0f, -0.86f, 0f, 244f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }

    private val warmPdfPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = android.graphics.ColorMatrixColorFilter(
            floatArrayOf(
                0.975f, 0f, 0f, 0f, 3f,
                0f, 0.920f, 0f, 0f, 0f,
                0f, 0f, 0.795f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }

    private fun pdfPaint(): Paint = when (pdfDisplayMode) {
        com.pronotes.app.data.PdfDisplayMode.LIGHT -> bitmapPaint
        com.pronotes.app.data.PdfDisplayMode.WARM -> warmPdfPaint
        com.pronotes.app.data.PdfDisplayMode.DARK -> invertPaint
    }

    private fun pdfPageBgArgb(): Int = when (pdfDisplayMode) {
        com.pronotes.app.data.PdfDisplayMode.LIGHT -> Color.WHITE
        com.pronotes.app.data.PdfDisplayMode.WARM -> 0xFFFAF1DC.toInt()
        com.pronotes.app.data.PdfDisplayMode.DARK -> 0xFF131519.toInt()
    }

    private val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val softShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
    private val boldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 3f }
    private val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66EB5757; strokeWidth = 2f }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 26f }
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val tapeStripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF; strokeWidth = 10f }
    private val stickyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stickyText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; color = 0xFF2B2B2B.toInt() }
    private val stickyTitleText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; isFakeBoldText = true; color = 0xFF1F2430.toInt() }
    private val stickyStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.4f }
    private val writeBoxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val writeBoxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.4f }
    private val writeBoxText = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val linkCardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linkCardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f }
    private val linkTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { isFakeBoldText = true; textSize = 24f }
    private val linkMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 17f }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFD60A }
    private val activeHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99FF9F0A.toInt() }
    private val images = object : LruCache<String, Bitmap>(
        if (isBackgroundRenderer) {
            (Runtime.getRuntime().maxMemory() / 20).coerceIn(8L * 1024 * 1024, 16L * 1024 * 1024).toInt()
        } else {
            (Runtime.getRuntime().maxMemory() / 8).coerceIn(24L * 1024 * 1024, 64L * 1024 * 1024).toInt()
        },
    ) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val scratch = Matrix()

    private var currentBg = Color.WHITE
    private val isDark get() = Color.luminance(currentBg) < 0.4f

    private val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mindLinkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val mindFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; setShadowLayer(14f, 0f, 5f, 0x24000000) }
    private val mindStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val mindTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val mindSubTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val mindPath = Path()
    private val wbOriginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val tapeTiles = HashMap<String, Bitmap>()

    /** Repeating tile for patterned and picture tapes; null for plain colour and the classic stripes. */
    private fun tapeShader(item: TapeItem): android.graphics.Shader? {
        val pat = item.pattern
        if (pat == "stripes" || pat == "plain" || pat.isBlank()) return null
        val key = "$pat:${item.color}"
        val tile = tapeTiles[key] ?: run {
            val t = when {
                pat.startsWith("apptape:") -> {
                    val fileName = pat.removePrefix("apptape:")
                    com.pronotes.app.data.CustomTapeStore.loadBitmapForRenderer(noteDir, fileName, maxDim = 2048) ?: return null
                }
                pat.startsWith("image:") -> {
                    image(pat.removePrefix("image:"), maxDimPx = 2048) ?: return null
                }
                else -> TapePatterns.tile(pat, item.color)
            }
            if (tapeTiles.size > 24) tapeTiles.clear()
            tapeTiles[key] = t
            t
        }
        val sh = android.graphics.BitmapShader(tile, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
        val m = Matrix()
        val isCustomImage = pat.startsWith("apptape:") || pat.startsWith("image:")
        if (isCustomImage && item.pts == null) {
            // For straight strips OR rectangular custom tapes: preserve aspect ratio cleanly.
            // If it's a tall rectangle tape, scale to cover nicely or repeat cleanly without blurry stretching.
            val rw = item.raw.width().coerceAtLeast(8f)
            val rh = item.raw.height().coerceAtLeast(8f)
            val isRectangleBox = rw > 90f && rh > 90f
            val scale = if (isRectangleBox) {
                // Fit tile neatly across the shorter edge so patterns/photos stay crisp inside rectangle tapes
                val targetTileSpan = minOf(rw, rh).coerceIn(96f, 360f)
                (targetTileSpan / minOf(tile.width, tile.height).coerceAtLeast(1)).coerceAtLeast(0.05f)
            } else {
                val stripThickness = minOf(rw, rh).coerceAtLeast(16f)
                (stripThickness / tile.height.coerceAtLeast(1)).coerceAtLeast(0.05f)
            }
            m.setScale(scale, scale)
            m.postTranslate(item.x, item.y)
        } else {
            val th = if (item.pts != null) item.thick else minOf(item.raw.width(), item.raw.height()).coerceAtLeast(36f)
            val s = (th / tile.height.coerceAtLeast(1)).coerceAtLeast(0.05f)
            m.setScale(s, s)
            if (item.pts == null) m.postTranslate(item.x, item.y)
        }
        sh.setLocalMatrix(m)
        return sh
    }

    /** Sharp zoomed-in part of a PDF page, drawn over the base page bitmap. */
    fun drawPdfDetail(canvas: Canvas, bmp: Bitmap, region: RectF) {
        if (!bmp.isRecycled) {
            canvas.drawBitmap(bmp, null, region, pdfPaint())
        }
    }

    /** A notebook cover drawn as a full page, so it can be written on. */
    fun drawCover(canvas: Canvas, r: RectF, spec: String) {
        val parts = spec.split(':')
        if (parts.firstOrNull() == "image") {
            val bmp = image(parts.drop(1).joinToString(":"))
            if (bmp != null && !bmp.isRecycled) {
                // Centre-crop the photo to the page.
                val s = maxOf(r.width() / bmp.width, r.height() / bmp.height)
                val w = r.width() / s; val h = r.height() / s
                val src = android.graphics.Rect(
                    ((bmp.width - w) / 2).toInt(), ((bmp.height - h) / 2).toInt(),
                    ((bmp.width + w) / 2).toInt(), ((bmp.height + h) / 2).toInt(),
                )
                canvas.drawBitmap(bmp, src, r, bitmapPaint)
                return
            }
        }
        val color = (parts.lastOrNull()?.toLongOrNull() ?: 0xFF3D6CF4).toInt()
        coverPaint.shader = null
        coverPaint.color = color
        canvas.drawRect(r, coverPaint)
        val w = r.width(); val h = r.height()
        val pattern = if (parts.firstOrNull() == "pattern") parts.getOrNull(1) else null
        canvas.save()
        canvas.translate(r.left, r.top)
        canvas.clipRect(0f, 0f, w, h)
        val light = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x47FFFFFF }
        drawCoverPattern(canvas, pattern, color, w, h, light)
        // Spine shading (all covers) and classic right-side elastic band (solid & tactile covers only).
        coverPaint.shader = android.graphics.LinearGradient(0f, 0f, w * 0.08f, 0f, 0x38000000, 0x00000000, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w * 0.08f, h, coverPaint)
        val skipElasticBand = pattern in setOf(
            "composition", "botanical", "arch", "two_tone", "color_block",
            "minimal_frame", "celestial", "horizon", "gold_foil", "gingham",
            "seigaiha", "spiral", "terrazzo",
        )
        if (!skipElasticBand) {
            coverPaint.shader = null
            coverPaint.color = 0x29000000
            canvas.drawRect(w * 0.82f, 0f, w * 0.87f, h, coverPaint)
        }
        canvas.restore()
    }

    private fun mixCoverColor(base: Int, target: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = ((android.graphics.Color.red(base) * (1f - t)) + (android.graphics.Color.red(target) * t)).toInt().coerceIn(0, 255)
        val g = ((android.graphics.Color.green(base) * (1f - t)) + (android.graphics.Color.green(target) * t)).toInt().coerceIn(0, 255)
        val b = ((android.graphics.Color.blue(base) * (1f - t)) + (android.graphics.Color.blue(target) * t)).toInt().coerceIn(0, 255)
        return android.graphics.Color.argb(255, r, g, b)
    }

    /** Cover textures & GoodNotes-inspired editorial covers, all vector-rendered for infinite crispness. */
    private fun drawCoverPattern(canvas: Canvas, pattern: String?, color: Int, w: Float, h: Float, light: Paint) {
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x24000000 }
        val rnd = java.util.Random(pattern.hashCode().toLong() * 31 + color)
        when (pattern) {
            "dots" -> {
                val st = w / 8; var y = st / 2; var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) st / 2 else st
                    while (x < w) { canvas.drawCircle(x, y, st * 0.18f, light); x += st }
                    y += st; row++
                }
            }
            "grid" -> {
                light.strokeWidth = w / 220f
                val st = w / 7
                var x = 0f
                while (x < w) { canvas.drawLine(x, 0f, x, h, light); x += st }
                var y = 0f
                while (y < h) { canvas.drawLine(0f, y, w, y, light); y += st }
            }
            "waves" -> {
                light.style = Paint.Style.STROKE; light.strokeWidth = h / 40
                val st = h / 9; var y = 0f
                while (y < h + st) {
                    val path = Path(); path.moveTo(0f, y)
                    var x = 0f
                    while (x <= w) { path.lineTo(x, y + kotlin.math.sin(x / w * 12.56f) * st * 0.3f); x += w / 60 }
                    canvas.drawPath(path, light); y += st
                }
            }
            "scales" -> {
                light.style = Paint.Style.STROKE; light.strokeWidth = w / 60
                val r = w / 6; var y = 0f; var row = 0
                while (y < h + r) {
                    var x = if (row % 2 == 0) 0f else r
                    while (x < w + r) { canvas.drawCircle(x, y, r, light); x += r * 2 }
                    y += r * 0.9f; row++
                }
            }
            "linen" -> {
                val a = Paint().apply { this.color = 0x14FFFFFF; strokeWidth = w / 300 }
                val b = Paint().apply { this.color = 0x10000000; strokeWidth = w / 300 }
                var y = 0f; while (y < h) { canvas.drawLine(0f, y, w, y, a); y += w / 120 }
                var x = 0f; while (x < w) { canvas.drawLine(x, 0f, x, h, b); x += w / 120 }
            }
            "leather" -> {
                // Pebbled grain plus stitched border.
                repeat(1400) { canvas.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, w / 180 + rnd.nextFloat() * w / 160, if (it % 2 == 0) dark else light.apply { alpha = 26 }) }
                val stitch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = w / 160; this.color = 0x66FFFFFF
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(w / 40, w / 60), 0f)
                }
                canvas.drawRoundRect(RectF(w * 0.06f, h * 0.04f, w * 0.94f, h * 0.96f), w * 0.04f, w * 0.04f, stitch)
            }
            "kraft" -> {
                val fibre = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = w / 400 }
                repeat(900) {
                    fibre.color = if (rnd.nextBoolean()) 0x22FFFFFF else 0x1A000000
                    val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h; val l = w / 30 * rnd.nextFloat()
                    canvas.drawLine(x, y, x + l, y + l * (rnd.nextFloat() - 0.5f), fibre)
                }
            }
            "marble" -> {
                val vein = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
                repeat(14) {
                    vein.color = if (it % 3 == 0) 0x55FFFFFF else 0x22FFFFFF; vein.strokeWidth = w / 200 + rnd.nextFloat() * w / 90
                    val path = Path(); var x = rnd.nextFloat() * w; var y = -h * 0.1f
                    path.moveTo(x, y)
                    while (y < h * 1.1f) { x += (rnd.nextFloat() - 0.45f) * w / 6; y += h / 14; path.lineTo(x, y) }
                    canvas.drawPath(path, vein)
                }
            }
            "gradient" -> {
                val g = Paint().apply {
                    shader = android.graphics.LinearGradient(0f, 0f, w, h, intArrayOf(0x55FFFFFF, 0x00FFFFFF, 0x33000000), null, android.graphics.Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w, h, g)
            }
            "geometric" -> {
                val st = w / 4
                var y = 0f; var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) 0f else -st / 2
                    while (x < w) {
                        val path = Path().apply { moveTo(x, y + st); lineTo(x + st / 2, y); lineTo(x + st, y + st); close() }
                        canvas.drawPath(path, if ((row + (x / st).toInt()) % 2 == 0) light.apply { alpha = 38 } else dark)
                        x += st / 2
                    }
                    y += st; row++
                }
            }
            "terrazzo" -> {
                val chip = Paint(Paint.ANTI_ALIAS_FLAG)
                val tones = intArrayOf(0x66FFFFFF, 0x33000000, 0x55FFD6A5, 0x55A0C4FF, 0x55FFADAD)
                repeat(180) {
                    chip.color = tones[rnd.nextInt(tones.size)]
                    val cx = rnd.nextFloat() * w; val cy = rnd.nextFloat() * h; val s = w / 60 + rnd.nextFloat() * w / 30
                    val path = Path().apply {
                        moveTo(cx, cy - s); lineTo(cx + s * rnd.nextFloat() + s / 2, cy); lineTo(cx, cy + s * 0.8f); lineTo(cx - s, cy + s * 0.2f); close()
                    }
                    canvas.drawPath(path, chip)
                }
            }
            "plaid" -> {
                val band = Paint().apply { this.color = 0x22FFFFFF }
                val thin = Paint().apply { this.color = 0x33000000 }
                val st = w / 5
                var x = 0f; while (x < w) { canvas.drawRect(x, 0f, x + st * 0.35f, h, band); canvas.drawRect(x + st * 0.6f, 0f, x + st * 0.65f, h, thin); x += st }
                var y = 0f; while (y < h) { canvas.drawRect(0f, y, w, y + st * 0.35f, band); canvas.drawRect(0f, y + st * 0.6f, w, y + st * 0.65f, thin); y += st }
            }
            "spiral" -> {
                // Spiral binding down the left edge.
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = w / 90; this.color = 0xFFB8BEC8.toInt() }
                val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x55000000 }
                var y = h * 0.05f
                while (y < h * 0.96f) { canvas.drawCircle(w * 0.07f, y, w / 70, hole); canvas.drawArc(RectF(-w * 0.01f, y - w / 28, w * 0.09f, y + w / 28), 200f, 220f, false, ring); y += h / 22 }
            }
            "stripes" -> {
                light.strokeWidth = w / 14
                val st = w / 5
                var x = -h
                while (x < w) { canvas.drawLine(x, h, x + h, 0f, light); x += st }
            }
            "composition" -> {
                // Iconic marble-speckled composition notebook with cloth binding tape & cream label plate.
                val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                val lightTint = mixCoverColor(color, 0xFFFDFBF7.toInt(), 0.88f)
                val softTint = mixCoverColor(color, 0xFFFFFFFF.toInt(), 0.56f)
                repeat(460) { idx ->
                    speckPaint.color = if (idx % 3 == 0) softTint else lightTint
                    val cx = w * 0.10f + rnd.nextFloat() * w * 0.92f
                    val cy = rnd.nextFloat() * h
                    val rad = (w / 72f) + rnd.nextFloat() * (w / 32f)
                    val path = Path().apply {
                        moveTo(cx - rad * 0.8f, cy - rad * 0.3f)
                        lineTo(cx + rad * 0.4f, cy - rad * 0.85f)
                        lineTo(cx + rad * 0.95f, cy + rad * 0.2f)
                        lineTo(cx + rad * 0.1f, cy + rad * 0.8f)
                        lineTo(cx - rad * 0.7f, cy + rad * 0.45f)
                        close()
                    }
                    canvas.drawPath(path, speckPaint)
                }
                // Matte cloth binding tape down left spine
                val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = mixCoverColor(color, 0xFF0E1014.toInt(), 0.68f)
                }
                canvas.drawRect(0f, 0f, w * 0.135f, h, tapePaint)
                val tapeEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = 0x26FFFFFF; strokeWidth = (w / 220f).coerceAtLeast(1f)
                }
                canvas.drawLine(w * 0.135f, 0f, w * 0.135f, h, tapeEdge)
                // Centered classic white-cream rounded label plate with double outline & ruled lines
                val labelRect = RectF(w * 0.25f, h * 0.20f, w * 0.85f, h * 0.44f)
                val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFFFAF6EC.toInt() }
                canvas.drawRoundRect(labelRect, w * 0.045f, w * 0.045f, platePaint)
                val plateBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w / 140f).coerceAtLeast(1.2f)
                    this.color = 0xFF22252A.toInt()
                }
                canvas.drawRoundRect(labelRect, w * 0.045f, w * 0.045f, plateBorder)
                val innerRect = RectF(labelRect.left + w * 0.02f, labelRect.top + w * 0.02f, labelRect.right - w * 0.02f, labelRect.bottom - w * 0.02f)
                plateBorder.strokeWidth = (w / 260f).coerceAtLeast(0.8f)
                canvas.drawRoundRect(innerRect, w * 0.028f, w * 0.028f, plateBorder)
                val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = 0x4422252A; strokeWidth = (w / 240f).coerceAtLeast(0.8f)
                }
                for (i in 1..3) {
                    val ly = innerRect.top + innerRect.height() * (0.28f + i * 0.175f)
                    canvas.drawLine(innerRect.left + w * 0.06f, ly, innerRect.right - w * 0.06f, ly, lineP)
                }
            }
            "bound" -> {
                // Classic GoodNotes stitched hardcover with left cloth spine & bottom bookmark ribbon tip.
                val spinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = mixCoverColor(color, 0xFF0A0C0F.toInt(), 0.55f)
                }
                canvas.drawRect(0f, 0f, w * 0.11f, h, spinePaint)
                val creaseLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = 0x36FFFFFF; strokeWidth = (w / 220f).coerceAtLeast(1f)
                }
                canvas.drawLine(w * 0.11f, 0f, w * 0.11f, h, creaseLine)
                val stitch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w / 190f).coerceAtLeast(1f)
                    this.color = 0x5CECE6D8
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(w / 44f, w / 64f), 0f)
                }
                canvas.drawRoundRect(RectF(w * 0.15f, h * 0.045f, w * 0.945f, h * 0.955f), w * 0.03f, w * 0.03f, stitch)
                // Debossed cream label bar across upper-middle
                val titleBar = RectF(w * 0.24f, h * 0.22f, w * 0.74f, h * 0.30f)
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xCCF5EFE2.toInt() }
                canvas.drawRoundRect(titleBar, w * 0.02f, w * 0.02f, barPaint)
                // Swallowtail ribbon peeking at bottom
                val ribX = w * 0.68f
                val ribW = w * 0.055f
                val ribPath = Path().apply {
                    moveTo(ribX, h * 0.92f)
                    lineTo(ribX + ribW, h * 0.92f)
                    lineTo(ribX + ribW, h)
                    lineTo(ribX + ribW * 0.5f, h * 0.975f)
                    lineTo(ribX, h)
                    close()
                }
                val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFFD9B26F.toInt() }
                canvas.drawPath(ribPath, ribPaint)
            }
            "botanical" -> {
                // Fine framed aesthetic cover with hand-sketched botanical foliage silhouette.
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w / 200f).coerceAtLeast(1f)
                    this.color = 0x80FDF9F0.toInt()
                }
                canvas.drawRect(w * 0.09f, h * 0.055f, w * 0.91f, h * 0.945f, framePaint)
                val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = (w / 100f).coerceAtLeast(1.5f)
                    this.color = mixCoverColor(color, 0xFFFCF7EC.toInt(), 0.78f)
                }
                val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = mixCoverColor(color, 0xFFFCF7EC.toInt(), 0.72f)
                }
                val accentLeaf = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = mixCoverColor(color, 0xFFE9D8A6.toInt(), 0.68f)
                }
                // Primary sweeping stem rising from lower right
                val stem = Path().apply {
                    moveTo(w * 0.74f, h * 0.945f)
                    quadTo(w * 0.66f, h * 0.68f, w * 0.44f, h * 0.42f)
                }
                canvas.drawPath(stem, stemPaint)
                val sideStem = Path().apply {
                    moveTo(w * 0.65f, h * 0.78f)
                    quadTo(w * 0.80f, h * 0.68f, w * 0.86f, h * 0.56f)
                }
                canvas.drawPath(sideStem, stemPaint)
                fun drawLeaf(cx: Float, cy: Float, angleDeg: Float, rx: Float, ry: Float, p: Paint) {
                    canvas.save()
                    canvas.translate(cx, cy)
                    canvas.rotate(angleDeg)
                    val lp = Path().apply {
                        moveTo(0f, -ry)
                        quadTo(rx, -ry * 0.1f, 0f, ry)
                        quadTo(-rx, -ry * 0.1f, 0f, -ry)
                        close()
                    }
                    canvas.drawPath(lp, p)
                    canvas.restore()
                }
                drawLeaf(w * 0.44f, h * 0.40f, -24f, w * 0.055f, h * 0.055f, accentLeaf)
                drawLeaf(w * 0.43f, h * 0.51f, -62f, w * 0.055f, h * 0.06f, leafPaint)
                drawLeaf(w * 0.59f, h * 0.50f, 38f, w * 0.058f, h * 0.064f, leafPaint)
                drawLeaf(w * 0.51f, h * 0.64f, -54f, w * 0.064f, h * 0.07f, accentLeaf)
                drawLeaf(w * 0.68f, h * 0.61f, 32f, w * 0.062f, h * 0.068f, leafPaint)
                drawLeaf(w * 0.59f, h * 0.76f, -48f, w * 0.065f, h * 0.072f, leafPaint)
                drawLeaf(w * 0.84f, h * 0.55f, 22f, w * 0.048f, h * 0.052f, accentLeaf)
                drawLeaf(w * 0.81f, h * 0.67f, 56f, w * 0.055f, h * 0.06f, leafPaint)
            }
            "arch" -> {
                // Bauhaus / GoodNotes warm minimalist layered arches + sun orb.
                val upperCream = mixCoverColor(color, 0xFFF7F1E5.toInt(), 0.84f)
                val pFill = Paint(Paint.ANTI_ALIAS_FLAG)
                pFill.color = upperCream
                canvas.drawRect(0f, 0f, w, h, pFill)
                // Sun circle upper right
                pFill.color = mixCoverColor(color, 0xFFE9C46A.toInt(), 0.48f)
                canvas.drawCircle(w * 0.75f, h * 0.22f, w * 0.095f, pFill)
                // Outer arch
                pFill.color = mixCoverColor(color, 0xFFF2E8D5.toInt(), 0.22f)
                val arch1 = RectF(w * 0.14f, h * 0.34f, w * 0.86f, h * 1.15f)
                canvas.drawRoundRect(arch1, w * 0.36f, w * 0.36f, pFill)
                // Middle warm arch
                pFill.color = color
                val arch2 = RectF(w * 0.24f, h * 0.48f, w * 0.76f, h * 1.15f)
                canvas.drawRoundRect(arch2, w * 0.26f, w * 0.26f, pFill)
                // Inner deep arch
                pFill.color = mixCoverColor(color, 0xFF1F2429.toInt(), 0.36f)
                val arch3 = RectF(w * 0.35f, h * 0.63f, w * 0.65f, h * 1.15f)
                canvas.drawRoundRect(arch3, w * 0.15f, w * 0.15f, pFill)
            }
            "two_tone" -> {
                // GoodNotes signature split editorial band cover.
                val topColor = mixCoverColor(color, 0xFFFAF6EE.toInt(), 0.82f)
                val spineColor = mixCoverColor(color, 0xFF181B20.toInt(), 0.48f)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG)
                fill.color = topColor
                canvas.drawRect(0f, 0f, w, h * 0.38f, fill)
                // Crisp metallic/cream divider band
                fill.color = mixCoverColor(color, 0xFFE8D5B5.toInt(), 0.55f)
                canvas.drawRect(0f, h * 0.37f, w, h * 0.395f, fill)
                // Left cloth spine ribbon
                fill.color = spineColor
                canvas.drawRect(0f, 0f, w * 0.105f, h, fill)
                // Crisp corner notch bar bottom-right
                fill.color = 0x26FFFFFF
                canvas.drawRect(w * 0.18f, h * 0.86f, w * 0.86f, h * 0.872f, fill)
            }
            "color_block" -> {
                // Modernist 4-quadrant color block with crisp cream grid dividers.
                val fill = Paint(Paint.ANTI_ALIAS_FLAG)
                val tl = mixCoverColor(color, 0xFFF4EDE0.toInt(), 0.72f)
                val tr = mixCoverColor(color, 0xFFE8B4A0.toInt(), 0.45f)
                val bl = color
                val br = mixCoverColor(color, 0xFF283442.toInt(), 0.42f)
                val splitX = w * 0.54f
                val splitY = h * 0.44f
                fill.color = tl; canvas.drawRect(0f, 0f, splitX, splitY, fill)
                fill.color = tr; canvas.drawRect(splitX, 0f, w, splitY, fill)
                fill.color = bl; canvas.drawRect(0f, splitY, splitX, h, fill)
                fill.color = br; canvas.drawRect(splitX, splitY, w, h, fill)
                val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = 0xFFFBF8F1.toInt()
                    strokeWidth = (w / 68f).coerceAtLeast(2f)
                }
                canvas.drawLine(splitX, 0f, splitX, h, rule)
                canvas.drawLine(0f, splitY, w, splitY, rule)
            }
            "minimal_frame" -> {
                // Subtle linen shimmer + luxury double geometric frame & center rule.
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w / 220f).coerceAtLeast(1f)
                    this.color = 0x8CEFE8DA.toInt()
                }
                canvas.drawRect(w * 0.10f, h * 0.06f, w * 0.90f, h * 0.94f, line)
                line.alpha = 110
                canvas.drawRect(w * 0.135f, h * 0.085f, w * 0.865f, h * 0.915f, line)
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xAAEFE8DA.toInt() }
                canvas.drawRect(w * 0.28f, h * 0.34f, w * 0.72f, h * 0.348f, bar)
                canvas.drawCircle(w * 0.50f, h * 0.78f, w * 0.022f, bar)
            }
            "celestial" -> {
                // Deep midnight aesthetic sky with delicate golden constellations & crescent moon.
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFFF5D88E.toInt() }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = 0x55F5D88E; strokeWidth = (w / 280f).coerceAtLeast(0.8f)
                }
                // Crescent moon (top-right area)
                val moonX = w * 0.68f
                val moonY = h * 0.26f
                val moonR = w * 0.095f
                canvas.drawCircle(moonX, moonY, moonR, starPaint)
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                canvas.drawCircle(moonX + moonR * 0.42f, moonY - moonR * 0.22f, moonR * 0.86f, maskPaint)
                // Constellation points & lines
                val pts = listOf(
                    w * 0.22f to h * 0.24f,
                    w * 0.34f to h * 0.18f,
                    w * 0.44f to h * 0.28f,
                    w * 0.30f to h * 0.48f,
                    w * 0.52f to h * 0.54f,
                    w * 0.72f to h * 0.62f,
                    w * 0.60f to h * 0.78f,
                    w * 0.36f to h * 0.74f,
                )
                val edges = listOf(0 to 1, 1 to 2, 2 to 4, 3 to 4, 4 to 5, 5 to 6, 6 to 7)
                edges.forEach { (a, b) -> canvas.drawLine(pts[a].first, pts[a].second, pts[b].first, pts[b].second, linePaint) }
                fun drawSparkle(sx: Float, sy: Float, r: Float) {
                    val p = Path().apply {
                        moveTo(sx, sy - r); lineTo(sx + r * 0.28f, sy - r * 0.28f)
                        lineTo(sx + r, sy); lineTo(sx + r * 0.28f, sy + r * 0.28f)
                        lineTo(sx, sy + r); lineTo(sx - r * 0.28f, sy + r * 0.28f)
                        lineTo(sx - r, sy); lineTo(sx - r * 0.28f, sy - r * 0.28f)
                        close()
                    }
                    canvas.drawPath(p, starPaint)
                }
                pts.forEachIndexed { idx, (px, py) ->
                    if (idx % 2 == 0) drawSparkle(px, py, w * 0.030f) else canvas.drawCircle(px, py, w * 0.012f, starPaint)
                }
                repeat(28) {
                    starPaint.alpha = 110 + (it % 4) * 35
                    canvas.drawCircle(w * 0.10f + rnd.nextFloat() * w * 0.85f, h * 0.06f + rnd.nextFloat() * h * 0.88f, w * 0.007f, starPaint)
                }
            }
            "horizon" -> {
                // Warm aesthetic pastel sunset gradient with layered undulating landscape dunes.
                val skyTop = mixCoverColor(color, 0xFFFFF1E0.toInt(), 0.74f)
                val skyMid = mixCoverColor(color, 0xFFF7C9AE.toInt(), 0.42f)
                val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f, 0f, 0f, h * 0.72f,
                        intArrayOf(skyTop, skyMid, color),
                        floatArrayOf(0f, 0.55f, 1f),
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, w, h, skyPaint)
                // Soft sun disc
                val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xCCFFF8EB.toInt() }
                canvas.drawCircle(w * 0.50f, h * 0.44f, w * 0.135f, sunPaint)
                // Distant hill
                val hillBack = Path().apply {
                    moveTo(0f, h * 0.58f)
                    cubicTo(w * 0.28f, h * 0.48f, w * 0.62f, h * 0.66f, w, h * 0.54f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = mixCoverColor(color, 0xFF1D2430.toInt(), 0.26f) }
                canvas.drawPath(hillBack, hillPaint)
                // Foreground dune
                val hillFront = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.34f, h * 0.80f, w * 0.68f, h * 0.62f, w, h * 0.74f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                hillPaint.color = mixCoverColor(color, 0xFF141820.toInt(), 0.52f)
                canvas.drawPath(hillFront, hillPaint)
            }
            "gold_foil" -> {
                // Luxury hardcover with metallic gold filigree corners & diamond emblem.
                val foil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w / 150f).coerceAtLeast(1.2f)
                    shader = android.graphics.LinearGradient(
                        0f, 0f, w, h,
                        intArrayOf(0xFFF3D57C.toInt(), 0xFFD4A742.toInt(), 0xFFF8E39B.toInt()),
                        null,
                        android.graphics.Shader.TileMode.CLAMP,
                    )
                }
                val l = w * 0.11f; val t = h * 0.065f; val r = w * 0.89f; val b = h * 0.935f
                canvas.drawRect(l, t, r, b, foil)
                val inset = w * 0.028f
                foil.strokeWidth = (w / 260f).coerceAtLeast(0.8f)
                canvas.drawRect(l + inset, t + inset, r - inset, b - inset, foil)
                // Filigree corner L-squares
                val arm = w * 0.085f
                val corner = w * 0.045f
                val corners = listOf(l to t, r to t, r to b, l to b)
                corners.forEachIndexed { idx, (cx, cy) ->
                    val sx = if (idx == 0 || idx == 3) 1f else -1f
                    val sy = if (idx == 0 || idx == 1) 1f else -1f
                    canvas.drawRect(
                        minOf(cx, cx + sx * corner),
                        minOf(cy, cy + sy * corner),
                        maxOf(cx, cx + sx * corner),
                        maxOf(cy, cy + sy * corner),
                        foil,
                    )
                    canvas.drawLine(cx, cy + sy * arm, cx + sx * arm, cy + sy * arm, foil)
                }
                // Center diamond medallion
                val mx = w * 0.5f; val my = h * 0.5f; val mr = w * 0.11f
                val diamond = Path().apply {
                    moveTo(mx, my - mr); lineTo(mx + mr, my); lineTo(mx, my + mr); lineTo(mx - mr, my); close()
                }
                canvas.drawPath(diamond, foil)
            }
            "gingham" -> {
                // Soft pastel aesthetic gingham woven squares.
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x52FFFFFF }
                val step = w / 6f
                val stripeW = step * 0.5f
                var x = 0f
                while (x < w) {
                    canvas.drawRect(x, 0f, x + stripeW, h, bandPaint)
                    x += step
                }
                var y = 0f
                while (y < h) {
                    canvas.drawRect(0f, y, w, y + stripeW, bandPaint)
                    y += step
                }
                // Fine inner cream border stitch
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = (w / 220f).coerceAtLeast(1f); this.color = 0x80FFFFFF.toInt()
                }
                canvas.drawRoundRect(RectF(w * 0.07f, h * 0.045f, w * 0.93f, h * 0.955f), w * 0.03f, w * 0.03f, border)
            }
            "seigaiha" -> {
                // Traditional Japanese scalloped fan wave motif with clean cream left spine band.
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w / 180f).coerceAtLeast(1f)
                    this.color = 0x7CF7F0DF
                }
                val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                val r = w / 5f
                var row = 0
                var cy = r * 0.45f
                while (cy < h + r) {
                    var cx = if (row % 2 == 0) 0f else r
                    while (cx < w + r) {
                        canvas.drawCircle(cx, cy, r, bgFill)
                        canvas.drawCircle(cx, cy, r * 0.96f, arcPaint)
                        canvas.drawCircle(cx, cy, r * 0.68f, arcPaint)
                        canvas.drawCircle(cx, cy, r * 0.40f, arcPaint)
                        cx += r * 2f
                    }
                    cy += r * 0.52f
                    row++
                }
                val spine = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = mixCoverColor(color, 0xFFFAF6EE.toInt(), 0.85f) }
                canvas.drawRect(0f, 0f, w * 0.10f, h, spine)
            }
            else -> Unit
        }
    }

    fun image(name: String, maxDimPx: Int = 8192): Bitmap? {
        val dir = noteDir ?: return null
        val targetMax = maxDimPx.coerceIn(128, 8192)
        val cacheKey = if (targetMax >= 8192) name else "$name@$targetMax"
        images.get(cacheKey)?.takeUnless { it.isRecycled }?.let { return it }
        images.get(name)?.takeUnless { it.isRecycled }?.let { return it }
        val f = File(dir, name)
        if (!f.exists()) return null
        val bmp = decodeHighQualityImageBitmap(f, targetMax) ?: return null
        images.put(cacheKey, bmp)
        return bmp
    }

    private fun decodeHighQualityImageBitmap(f: File, targetMax: Int): Bitmap? {
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            val decoded = runCatching {
                val src = android.graphics.ImageDecoder.createSource(f)
                android.graphics.ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val longest = maxOf(w, h)
                    if (longest > targetMax) {
                        val scale = targetMax.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, opts)
        var sample = 1
        while (opts.outWidth / (sample * 2) >= targetMax && opts.outHeight / (sample * 2) >= targetMax) {
            sample *= 2
        }
        val raw = BitmapFactory.decodeFile(
            f.path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: return null
        val orient = runCatching {
            android.media.ExifInterface(f.path).getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(android.media.ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orient) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
            else -> return raw
        }
        val rotated = runCatching { Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true) }.getOrNull()
        if (rotated != null && rotated !== raw) {
            raw.recycle()
            return rotated
        }
        return raw
    }

    private val pdfSkeletonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pdfSkeletonTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    private val extensionSeamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private fun drawPageExtensionSeams(canvas: Canvas, page: Page) {
        // Extended wings blend seamlessly with the page without extension labels or borders.
    }

    fun drawPaper(canvas: Canvas, page: Page, pdf: Bitmap?, shadow: Boolean, loaderPhase: Float = -1f) {
        paperRectScratch.set(0f, 0f, page.width, page.height)
        val rect = paperRectScratch
        val extBg = page.paperColor ?: paperColor
        val pdfBg = pdfPageBgArgb()
        val bg = if (page.pdfPage >= 0 && !page.hasExtension) pdfBg else extBg
        currentBg = if (page.pdfPage >= 0 && darkPdf) pdfBg else bg
        if (shadow) {
            // A live blur shadow is redrawn every frame while scrolling; a few soft layers look alike and are far cheaper.
            for (k in 1..4) {
                softShadow.alpha = 14
                val g = k * 5f
                canvas.drawRoundRect(rect.left - g, rect.top - g + 6f, rect.right + g, rect.bottom + g + 6f, g, g, softShadow)
            }
        }
        pagePaint.color = bg
        canvas.drawRect(rect, pagePaint)
        page.cover?.let { drawCover(canvas, rect, it); return }
        val targetPdfRect = if (page.hasExtension) page.baseRect else rect
        // Custom page: the user's own picture as the background (kept anchored to baseRect on extended pages).
        page.bgImage?.let { name ->
            drawCover(canvas, targetPdfRect, "image:$name")
            if (page.hasExtension) drawPageExtensionSeams(canvas, page)
            return
        }
        val line = page.lineColor ?: if (isDark) 0xFF3A3F48.toInt() else 0xFFD5DEEA.toInt()
        val g = page.lineScale.coerceIn(0.5f, 2.5f)
        if (page.pdfPage >= 0 && page.hasExtension) {
            val extStyle = if (page.paper == PaperStyle.BLANK) PaperStyle.DOTTED else page.paper
            drawPaperPattern(canvas, extStyle, page.width, page.height, line, g, page.extLeft, page.extTop)
        }
        if (pdf != null) {
            if (page.hasExtension) {
                pagePaint.color = pdfBg
                canvas.drawRect(targetPdfRect, pagePaint)
            }
            // Dark PDF pages (light text on a dark slide) need highlights blended the other way.
            currentBg = if (isDarkBitmap(pdf) != darkPdf) Color.BLACK else pdfBg
            canvas.drawBitmap(pdf, null, targetPdfRect, pdfPaint())
            if (page.hasExtension) drawPageExtensionSeams(canvas, page)
            return
        }
        if (page.pdfPage >= 0) {
            canvas.save()
            canvas.translate(targetPdfRect.left, targetPdfRect.top)
            drawPdfLoaderPreview(
                canvas,
                page.copy(width = targetPdfRect.width(), height = targetPdfRect.height(), extLeft = 0f, extRight = 0f, extTop = 0f, extBottom = 0f),
                loaderPhase,
            )
            canvas.restore()
            if (page.hasExtension) drawPageExtensionSeams(canvas, page)
            return
        }
        currentBg = bg
        if (page.paper == PaperStyle.BLANK) {
            if (page.hasExtension) drawPageExtensionSeams(canvas, page)
            return
        }
        val w = page.width; val h = page.height
        if (!page.hasExtension && android.os.Build.VERSION.SDK_INT >= 29 && canvas.isHardwareAccelerated && paperNodeCache != null) {
            val key = "${page.paper.ordinal}:${w.toInt()}x${h.toInt()}:$bg:$line:${(g * 100f).toInt()}"
            Api29PageRendererHelper.drawCachedPaperNode(
                canvas = canvas,
                cache = paperNodeCache,
                key = key,
                w = w.toInt(),
                h = h.toInt(),
            ) { rc -> drawPaperPattern(rc, page.paper, w, h, line, g) }
            return
        }
        drawPaperPattern(canvas, page.paper, w, h, line, g, page.extLeft, page.extTop)
        if (page.hasExtension) drawPageExtensionSeams(canvas, page)
    }

    private fun drawPaperPattern(
        canvas: Canvas,
        paperStyle: PaperStyle,
        w: Float,
        h: Float,
        line: Int,
        g: Float,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
    ) {
        linePaint.color = line; boldLine.color = line; boxPaint.color = line
        dotPaint.color = if (isDark) 0xFF4A505A.toInt() else 0xFFC3CCD8.toInt()
        labelPaint.color = if (isDark) 0xFF8A93A3.toInt() else 0xFF9AA4B2.toInt()
        fun alignedStart(origin: Float, step: Float, minEdge: Float = 0f): Float {
            if (step <= 0.1f) return origin
            var v = origin
            while (v - step > minEdge) v -= step
            while (v < minEdge) v += step
            return v
        }
        fun ruled(start: Float, gap: Float, left: Float = 0f, right: Float = w) {
            val step = gap * g
            var y = if (offsetY > 0.5f) alignedStart(offsetY + start, step, 36f) else start
            while (y < h - 40f) { canvas.drawLine(left, y, right, y, linePaint); y += step }
        }
        fun grid(step0: Float, paint: Paint = linePaint) {
            val step = step0 * g
            var x = if (offsetX > 0.5f) alignedStart(offsetX, step, 0.5f) else step
            while (x < w) { canvas.drawLine(x, 0f, x, h, paint); x += step }
            var y = if (offsetY > 0.5f) alignedStart(offsetY, step, 0.5f) else step
            while (y < h) { canvas.drawLine(0f, y, w, y, paint); y += step }
        }
        when (paperStyle) {
            PaperStyle.BLANK -> Unit
            PaperStyle.RULED -> { ruled(180f, 52f); canvas.drawLine(offsetX + 130f, 0f, offsetX + 130f, h, marginPaint) }
            PaperStyle.NARROW -> { ruled(160f, 38f); canvas.drawLine(offsetX + 110f, 0f, offsetX + 110f, h, marginPaint) }
            PaperStyle.GRID -> grid(40f)
            PaperStyle.DOTTED -> {
                val st = 40f * g
                val startX = if (offsetX > 0.5f) alignedStart(offsetX, st, 0.5f) else st
                var y = if (offsetY > 0.5f) alignedStart(offsetY, st, 0.5f) else st
                while (y < h) {
                    var x = startX
                    while (x < w) { canvas.drawCircle(x, y, 2.6f, dotPaint); x += st }
                    y += st
                }
            }
            PaperStyle.COLLEGE -> { ruled(170f, 42f); canvas.drawLine(offsetX + 120f, 0f, offsetX + 120f, h, marginPaint) }
            PaperStyle.WIDE -> { ruled(190f, 64f); canvas.drawLine(offsetX + 140f, 0f, offsetX + 140f, h, marginPaint) }
            PaperStyle.LEGAL -> {
                ruled(220f, 50f)
                canvas.drawLine(offsetX + 150f, 0f, offsetX + 150f, h, marginPaint); canvas.drawLine(offsetX + 158f, 0f, offsetX + 158f, h, marginPaint)
                canvas.drawLine(0f, offsetY + 160f, w, offsetY + 160f, marginPaint)
            }
            PaperStyle.HANDWRITING -> {
                // Three-line penmanship: solid top, dashed middle, bold base line.
                val dash = Paint(linePaint).apply { pathEffect = android.graphics.DashPathEffect(floatArrayOf(14f, 10f), 0f) }
                var y = 180f
                val band = 96f * g
                while (y + band < h - 60f) {
                    canvas.drawLine(70f, y, w - 70f, y, linePaint)
                    canvas.drawLine(70f, y + band / 2f, w - 70f, y + band / 2f, dash)
                    canvas.drawLine(70f, y + band, w - 70f, y + band, boldLine)
                    y += band * 1.6f
                }
            }
            PaperStyle.SMALL_GRID -> grid(24f)
            PaperStyle.GRAPH -> {
                grid(20f)
                grid(100f, Paint(linePaint).apply { strokeWidth = 2.6f })
            }
            PaperStyle.ISOMETRIC -> {
                val st = 46f * g
                val rowH = st * 0.866f
                var row = 0
                var y = rowH
                while (y < h) {
                    var x = if (row % 2 == 0) st / 2f else st
                    while (x < w) { canvas.drawCircle(x, y, 2.4f, dotPaint); x += st }
                    y += rowH; row++
                }
            }
            PaperStyle.HEX -> {
                val r = 34f * g
                val hh = r * 1.732f
                val p = android.graphics.Path()
                val stroke = Paint(linePaint).apply { style = Paint.Style.STROKE }
                var col = 0
                var cx = r
                while (cx < w + r) {
                    var cy = if (col % 2 == 0) hh / 2f else hh
                    while (cy < h + hh) {
                        p.reset()
                        for (k in 0..6) {
                            val a = Math.toRadians(60.0 * k)
                            val px = cx + r * kotlin.math.cos(a).toFloat(); val py = cy + r * kotlin.math.sin(a).toFloat()
                            if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        canvas.drawPath(p, stroke)
                        cy += hh
                    }
                    cx += r * 1.5f; col++
                }
            }
            PaperStyle.DAILY -> {
                canvas.drawText("DATE", 80f, 110f, labelPaint)
                canvas.drawLine(170f, 112f, w * 0.5f, 112f, linePaint)
                val split = w * 0.55f
                var y = 200f; var hour = 7
                while (y < h - 80f && hour <= 21) {
                    canvas.drawText("%02d:00".format(hour), 70f, y - 8f, labelPaint)
                    canvas.drawLine(160f, y, split - 30f, y, linePaint)
                    y += (h - 280f) / 15f; hour++
                }
                canvas.drawLine(split, 160f, split, h - 80f, boldLine)
                canvas.drawText("TOP 3", split + 30f, 130f, labelPaint)
                for (k in 0 until 3) canvas.drawRoundRect(RectF(split + 30f, 160f + k * 70f, split + 64f, 194f + k * 70f), 6f, 6f, boxPaint)
                canvas.drawText("NOTES", split + 30f, 420f, labelPaint)
                var ny = 470f
                while (ny < h - 80f) { canvas.drawLine(split + 30f, ny, w - 60f, ny, linePaint); ny += 52f * g }
            }
            PaperStyle.MONTHLY -> {
                canvas.drawText("MONTH", 70f, 110f, labelPaint)
                val names = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
                val top = 180f; val cw = (w - 100f) / 7f; val ch = (h - top - 60f) / 6f
                names.forEachIndexed { i, n -> canvas.drawText(n, 50f + i * cw + 10f, top - 14f, labelPaint) }
                for (r in 0 until 6) for (c in 0 until 7) canvas.drawRect(RectF(50f + c * cw, top + r * ch, 50f + (c + 1) * cw, top + (r + 1) * ch), boxPaint)
            }
            PaperStyle.MEETING -> {
                listOf("MEETING", "DATE", "ATTENDEES").forEachIndexed { i, l ->
                    val y = 110f + i * 60f
                    canvas.drawText(l, 70f, y, labelPaint); canvas.drawLine(250f, y + 4f, w - 70f, y + 4f, linePaint)
                }
                canvas.drawLine(0f, 300f, w, 300f, boldLine)
                canvas.drawText("NOTES", 70f, 350f, labelPaint)
                var y = 400f
                while (y < h * 0.78f - 20f) { canvas.drawLine(70f, y, w - 70f, y, linePaint); y += 52f * g }
                canvas.drawLine(0f, h * 0.78f, w, h * 0.78f, boldLine)
                canvas.drawText("ACTION ITEMS", 70f, h * 0.78f + 44f, labelPaint)
            }
            PaperStyle.STUDY -> {
                canvas.drawText("TOPIC", 70f, 110f, labelPaint); canvas.drawLine(190f, 114f, w - 70f, 114f, linePaint)
                canvas.drawRoundRect(RectF(60f, 160f, w - 60f, 330f), 18f, 18f, boxPaint)
                canvas.drawText("KEY IDEAS", 84f, 200f, labelPaint)
                var y = 390f
                while (y < h - 330f) { canvas.drawLine(70f, y, w - 70f, y, linePaint); y += 52f * g }
                canvas.drawRoundRect(RectF(60f, h - 300f, w - 60f, h - 70f), 18f, 18f, boxPaint)
                canvas.drawText("REMEMBER", 84f, h - 260f, labelPaint)
            }
            PaperStyle.TWO_COLUMN -> {
                canvas.drawLine(w / 2f, 120f, w / 2f, h - 60f, boldLine)
                ruled(160f, 52f, 40f, w / 2f - 20f); ruled(160f, 52f, w / 2f + 20f, w - 40f)
            }
            PaperStyle.STORYBOARD -> {
                val cw = (w - 120f) / 2; val ch = (h - 160f) / 3
                for (r in 0 until 3) for (c in 0 until 2) {
                    val x = 60f + c * cw; val y = 80f + r * ch
                    canvas.drawRoundRect(RectF(x + 10f, y + 10f, x + cw - 10f, y + ch * 0.68f), 10f, 10f, boxPaint)
                    canvas.drawLine(x + 10f, y + ch * 0.78f, x + cw - 10f, y + ch * 0.78f, linePaint)
                    canvas.drawLine(x + 10f, y + ch * 0.9f, x + cw - 10f, y + ch * 0.9f, linePaint)
                }
            }
            PaperStyle.CHECKLIST -> {
                canvas.drawText("CHECKLIST", 80f, 120f, labelPaint)
                var y = 200f
                while (y < h - 80f) {
                    canvas.drawCircle(98f, y - 16f, 16f, boxPaint)
                    canvas.drawLine(140f, y, w - 80f, y, linePaint)
                    y += 64f * g
                }
            }
            PaperStyle.TABLATURE -> {
                var y = 180f
                val gap = 18f * g
                while (y + 5 * gap < h - 60f) {
                    for (k in 0 until 6) canvas.drawLine(80f, y + k * gap, w - 80f, y + k * gap, linePaint)
                    canvas.drawText("T", 52f, y + gap * 1.6f, labelPaint); canvas.drawText("A", 52f, y + gap * 3f, labelPaint); canvas.drawText("B", 52f, y + gap * 4.4f, labelPaint)
                    y += 5 * gap + 90f
                }
            }
            PaperStyle.CORNELL -> {
                canvas.drawLine(0f, 200f, w, 200f, boldLine)
                canvas.drawLine(w * 0.3f, 200f, w * 0.3f, h * 0.8f, boldLine)
                canvas.drawLine(0f, h * 0.8f, w, h * 0.8f, boldLine)
                var y = 252f
                while (y < h * 0.8f - 20f) { canvas.drawLine(w * 0.3f, y, w, y, linePaint); y += 52f }
                canvas.drawText("CUES", 40f, 240f, labelPaint)
                canvas.drawText("SUMMARY", 40f, h * 0.8f + 40f, labelPaint)
            }
            PaperStyle.TODO -> {
                var y = 200f
                while (y < h - 80f) {
                    canvas.drawRoundRect(RectF(80f, y - 34f, 114f, y), 6f, 6f, boxPaint)
                    canvas.drawLine(140f, y, w - 80f, y, linePaint)
                    y += 72f
                }
                canvas.drawText("TO DO", 80f, 120f, labelPaint)
            }
            PaperStyle.PLANNER -> {
                val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN", "NOTES")
                val top = 140f; val cellH = (h - top - 40f) / 4f; val cellW = (w - 80f) / 2f
                days.forEachIndexed { i, d ->
                    val cx = 40f + (i % 2) * cellW; val cy = top + (i / 2) * cellH
                    canvas.drawRoundRect(RectF(cx + 8f, cy + 8f, cx + cellW - 8f, cy + cellH - 8f), 16f, 16f, boxPaint)
                    canvas.drawText(d, cx + 28f, cy + 48f, labelPaint)
                }
            }
            PaperStyle.MUSIC -> {
                var y = 180f
                while (y + 4 * 16f < h - 60f) {
                    for (k in 0 until 5) canvas.drawLine(80f, y + k * 16f, w - 80f, y + k * 16f, linePaint)
                    y += 150f
                }
            }
            PaperStyle.SEYES -> {
                // Classic French Seyès grid: 8mm vertical + 2mm horizontal sub-lines, bold every 4th line.
                val sub = 18f * g
                val major = sub * 4f
                val subPaint = Paint(linePaint).apply { strokeWidth = 1.2f; alpha = 120 }
                var y = 140f
                var row = 0
                while (y < h - 40f) {
                    canvas.drawLine(0f, y, w, y, if (row % 4 == 0) boldLine else subPaint)
                    y += sub; row++
                }
                var x = major
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h, subPaint)
                    x += major
                }
                canvas.drawLine(145f, 0f, 145f, h, marginPaint)
            }
            PaperStyle.CALLIGRAPHY -> {
                // Penmanship baseline + x-height + ascender/descender + 55-degree slant guides.
                val band = 110f * g
                val slantPaint = Paint(linePaint).apply { strokeWidth = 1.1f; alpha = 95 }
                val dash = Paint(linePaint).apply { pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 10f), 0f) }
                // 55 deg slant lines across page
                val dx = (h / kotlin.math.tan(Math.toRadians(55.0))).toFloat()
                var sx = -dx
                while (sx < w + dx) {
                    canvas.drawLine(sx, h, sx + dx, 0f, slantPaint)
                    sx += 68f * g
                }
                var y = 160f
                while (y + band < h - 60f) {
                    canvas.drawLine(60f, y, w - 60f, y, dash)
                    canvas.drawLine(60f, y + band * 0.35f, w - 60f, y + band * 0.35f, linePaint)
                    canvas.drawLine(60f, y + band * 0.72f, w - 60f, y + band * 0.72f, boldLine)
                    canvas.drawLine(60f, y + band, w - 60f, y + band, dash)
                    y += band * 1.45f
                }
            }
            PaperStyle.ENGINEERING -> {
                // Classic engineering calculation pad: subtle green minor/major grid + top title header & margin frame.
                val engMinor = Paint(linePaint).apply { color = if (isDark) 0x3036B37E else 0x302E8B57; strokeWidth = 1.1f }
                val engMajor = Paint(linePaint).apply { color = if (isDark) 0x6636B37E else 0x552E8B57; strokeWidth = 2.2f }
                val frame = Paint(boldLine).apply { color = if (isDark) 0x9936B37E.toInt() else 0x882E8B57.toInt(); style = Paint.Style.STROKE }
                val left = 96f; val top = 160f; val right = w - 64f; val bottom = h - 72f
                val step = 24f * g
                var x = left
                var ci = 0
                while (x <= right) {
                    canvas.drawLine(x, top, x, bottom, if (ci % 5 == 0) engMajor else engMinor)
                    x += step; ci++
                }
                var y = top
                var ri = 0
                while (y <= bottom) {
                    canvas.drawLine(left, y, right, y, if (ri % 5 == 0) engMajor else engMinor)
                    y += step; ri++
                }
                canvas.drawRect(left, top, right, bottom, frame)
                // Header boxes across top
                canvas.drawRect(left, 64f, right, 132f, frame)
                canvas.drawLine(left + (right - left) * 0.55f, 64f, left + (right - left) * 0.55f, 132f, frame)
                canvas.drawLine(left + (right - left) * 0.80f, 64f, left + (right - left) * 0.80f, 132f, frame)
                canvas.drawText("PROJECT / TOPIC", left + 16f, 92f, labelPaint)
                canvas.drawText("DATE", left + (right - left) * 0.55f + 16f, 92f, labelPaint)
                canvas.drawText("SHEET", left + (right - left) * 0.80f + 16f, 92f, labelPaint)
            }
            PaperStyle.CORNELL_GRID -> {
                canvas.drawLine(0f, 200f, w, 200f, boldLine)
                canvas.drawLine(w * 0.3f, 200f, w * 0.3f, h * 0.8f, boldLine)
                canvas.drawLine(0f, h * 0.8f, w, h * 0.8f, boldLine)
                val step = 36f * g
                var x = w * 0.3f + step
                while (x < w - 20f) { canvas.drawLine(x, 200f, x, h * 0.8f, linePaint); x += step }
                var y = 200f + step
                while (y < h * 0.8f - 10f) { canvas.drawLine(w * 0.3f, y, w, y, linePaint); y += step }
                canvas.drawText("CUES", 40f, 240f, labelPaint)
                canvas.drawText("NOTES (GRID)", w * 0.3f + 24f, 175f, labelPaint)
                canvas.drawText("SUMMARY", 40f, h * 0.8f + 44f, labelPaint)
            }
            PaperStyle.DOT_CORNELL -> {
                canvas.drawLine(0f, 200f, w, 200f, boldLine)
                canvas.drawLine(w * 0.3f, 200f, w * 0.3f, h * 0.8f, boldLine)
                canvas.drawLine(0f, h * 0.8f, w, h * 0.8f, boldLine)
                val st = 38f * g
                var y = 200f + st
                while (y < h * 0.8f - 12f) {
                    var x = w * 0.3f + st
                    while (x < w - 16f) { canvas.drawCircle(x, y, 2.5f, dotPaint); x += st }
                    y += st
                }
                canvas.drawText("CUES", 40f, 240f, labelPaint)
                canvas.drawText("DOT NOTES", w * 0.3f + 24f, 175f, labelPaint)
                canvas.drawText("SUMMARY", 40f, h * 0.8f + 44f, labelPaint)
            }
            PaperStyle.HABIT_TRACKER -> {
                canvas.drawText("HABIT TRACKER", 70f, 110f, labelPaint)
                canvas.drawText("MONTH:", w * 0.58f, 110f, labelPaint)
                canvas.drawLine(w * 0.68f, 114f, w - 70f, 114f, linePaint)
                val top = 180f; val left = 60f; val nameCol = 320f; val right = w - 60f
                val days = 31
                val cellW = (right - (left + nameCol)) / days
                val rows = 14
                val rowH = ((h - top - 110f) / rows).coerceIn(48f, 88f)
                val smallLbl = TextPaint(labelPaint).apply { textSize = 15f; textAlign = Paint.Align.CENTER }
                canvas.drawText("HABIT", left + 16f, top - 16f, labelPaint)
                for (d in 1..days) {
                    val cx = left + nameCol + (d - 0.5f) * cellW
                    canvas.drawText("$d", cx, top - 16f, smallLbl)
                }
                for (r in 0..rows) {
                    val ry = top + r * rowH
                    canvas.drawLine(left, ry, right, ry, if (r == 0) boldLine else linePaint)
                }
                canvas.drawLine(left, top, left, top + rows * rowH, boldLine)
                canvas.drawLine(left + nameCol, top, left + nameCol, top + rows * rowH, boldLine)
                for (d in 1..days) {
                    val vx = left + nameCol + d * cellW
                    canvas.drawLine(vx, top, vx, top + rows * rowH, linePaint)
                }
            }
            PaperStyle.DAY_TIMEBLOCK -> {
                canvas.drawText("TIME-BLOCK SCHEDULE", 70f, 108f, labelPaint)
                canvas.drawLine(400f, 112f, w - 70f, 112f, linePaint)
                val split = w * 0.58f
                val top = 175f
                val hours = 16 // 06:00 to 21:00
                val rowH = (h - top - 80f) / hours
                for (idx in 0 until hours) {
                    val hy = top + idx * rowH
                    canvas.drawText("%02d:00".format(6 + idx), 64f, hy + 26f, labelPaint)
                    canvas.drawRoundRect(RectF(165f, hy + 4f, split - 24f, hy + rowH - 6f), 10f, 10f, boxPaint)
                }
                // Right column: Top Priorities, Deep Work, Reflection
                val rx = split + 20f
                val rw = w - rx - 60f
                canvas.drawText("PRIORITY GOALS", rx, 198f, labelPaint)
                canvas.drawRoundRect(RectF(rx, 214f, rx + rw, 460f), 16f, 16f, boxPaint)
                for (k in 0 until 3) {
                    val cy = 264f + k * 62f
                    canvas.drawCircle(rx + 28f, cy - 8f, 12f, boxPaint)
                    canvas.drawLine(rx + 54f, cy, rx + rw - 20f, cy, linePaint)
                }
                canvas.drawText("DEEP WORK / TASKS", rx, 520f, labelPaint)
                canvas.drawRoundRect(RectF(rx, 536f, rx + rw, h * 0.75f), 16f, 16f, boxPaint)
                var ty = 590f
                while (ty < h * 0.75f - 24f) { canvas.drawLine(rx + 20f, ty, rx + rw - 20f, ty, linePaint); ty += 52f * g }
                canvas.drawText("END-OF-DAY REFLECTION", rx, h * 0.75f + 56f, labelPaint)
                canvas.drawRoundRect(RectF(rx, h * 0.75f + 72f, rx + rw, h - 80f), 16f, 16f, boxPaint)
            }
            PaperStyle.COMIC_PANELS -> {
                val panelPaint = Paint(boldLine).apply { style = Paint.Style.STROKE; strokeWidth = 4.2f }
                val padX = 72f; val padY = 96f; val gutter = 28f
                val availW = w - padX * 2f; val availH = h - padY * 2f
                val rowH = (availH - gutter * 2f) / 3f
                // Row 1: Wide hero panel
                canvas.drawRect(padX, padY, padX + availW, padY + rowH, panelPaint)
                // Row 2: Two side-by-side panels (60% / 40%)
                val r2Top = padY + rowH + gutter
                val split1 = padX + availW * 0.56f
                canvas.drawRect(padX, r2Top, split1 - gutter / 2f, r2Top + rowH, panelPaint)
                canvas.drawRect(split1 + gutter / 2f, r2Top, padX + availW, r2Top + rowH, panelPaint)
                // Row 3: Three equal beat panels
                val r3Top = r2Top + rowH + gutter
                val colW = (availW - gutter * 2f) / 3f
                for (c in 0 until 3) {
                    val cx = padX + c * (colW + gutter)
                    canvas.drawRect(cx, r3Top, cx + colW, r3Top + rowH, panelPaint)
                }
            }
        }
    }

    private val wbInvMatrix = Matrix()
    private val wbWorldRect = RectF()
    private val wbOriginRect = RectF()

    /** Unbounded whiteboard backdrop: infinite grid/dots across the viewport plus a subtle origin frame. */
    fun drawInfiniteBackdrop(canvas: Canvas, pageWorldToScreen: Matrix, viewW: Float, viewH: Float, page: Page) {
        val bg = page.paperColor ?: paperColor
        currentBg = bg
        pagePaint.color = bg
        canvas.drawRect(0f, 0f, viewW, viewH, pagePaint)
        if (!pageWorldToScreen.invert(wbInvMatrix)) return
        wbWorldRect.set(0f, 0f, viewW, viewH)
        wbInvMatrix.mapRect(wbWorldRect)
        val world = wbWorldRect

        val line = page.lineColor ?: if (isDark) 0xFF333944.toInt() else 0xFFD9E1EC.toInt()
        val dotCol = if (isDark) 0xFF474E5C.toInt() else 0xFFC0CAD8.toInt()
        val g = page.lineScale.coerceIn(0.5f, 2.5f)
        val baseStep = when (page.paper) {
            PaperStyle.SMALL_GRID -> 28f
            PaperStyle.GRAPH -> 24f
            else -> 44f
        } * g
        val step = if (world.width() / baseStep > 90f) baseStep * 4f else baseStep

        canvas.save()
        canvas.concat(pageWorldToScreen)
        if (page.paper == PaperStyle.GRID || page.paper == PaperStyle.SMALL_GRID || page.paper == PaperStyle.GRAPH) {
            linePaint.color = line
            linePaint.strokeWidth = (if (page.paper == PaperStyle.GRAPH) 1.4f else 1.8f)
            var x = kotlin.math.floor((world.left / step).toDouble()).toFloat() * step
            while (x <= world.right) {
                canvas.drawLine(x, world.top, x, world.bottom, linePaint)
                x += step
            }
            var y = kotlin.math.floor((world.top / step).toDouble()).toFloat() * step
            while (y <= world.bottom) {
                canvas.drawLine(world.left, y, world.right, y, linePaint)
                y += step
            }
        } else {
            dotPaint.color = dotCol
            val radius = (2.2f).coerceAtLeast(1.4f)
            val startX = kotlin.math.floor((world.left / step).toDouble()).toFloat() * step
            val startY = kotlin.math.floor((world.top / step).toDouble()).toFloat() * step
            var y = startY
            while (y <= world.bottom) {
                var x = startX
                while (x <= world.right) {
                    canvas.drawCircle(x, y, radius, dotPaint)
                    x += step
                }
                y += step
            }
        }
        // Keep the starting sheet outline.
        wbOriginPaint.color = if (isDark) 0x33FFFFFF else 0x26000000
        wbOriginRect.set(0f, 0f, page.width, page.height)
        canvas.drawRoundRect(wbOriginRect, 14f, 14f, wbOriginPaint)
        canvas.restore()
    }

    private val hiddenMindCache = java.util.IdentityHashMap<List<PageItem>, Set<Long>>()

    /** IDs of mind-map nodes whose ancestor is collapsed (cached by immutable item-list identity). */
    fun hiddenMindNodeIds(items: List<PageItem>): Set<Long> {
        hiddenMindCache[items]?.let { return it }
        if (hiddenMindCache.size > 16) hiddenMindCache.clear()
        val nodes = items.filterIsInstance<MindNodeItem>()
        if (nodes.isEmpty()) {
            hiddenMindCache[items] = emptySet()
            return emptySet()
        }
        val byId = nodes.associateBy { it.id }
        val hidden = HashSet<Long>()
        for (n in nodes) {
            var cur = n.parentId
            val seen = HashSet<Long>()
            while (cur != null && seen.add(cur)) {
                val p = byId[cur] ?: break
                if (p.collapsed) {
                    hidden += n.id
                    break
                }
                cur = p.parentId
            }
        }
        hiddenMindCache[items] = hidden
        return hidden
    }

    /** Lightweight 256-unit spatial hash grid for O(visible) culling on dense pages while preserving exact z-order. */
    private class SpatialGrid(val items: List<PageItem>) {
        val cells = HashMap<Long, IntArray>()
        val counts = HashMap<Long, Int>()
        val oversized: IntArray
        val stamps = IntArray(items.size)
        var hitBuf = IntArray(minOf(items.size, 256).coerceAtLeast(32))
        var token = 1

        init {
            val invCell = 1f / CELL_SIZE
            val big = ArrayList<Int>(4)
            for (idx in items.indices) {
                val item = items[idx]
                val l: Float; val t: Float; val r: Float; val b: Float
                when (item) {
                    is InkItem -> {
                        val lb = item.localBounds
                        val pad = (item.stroke.brush.size * 1.5f).coerceAtLeast(36f)
                        l = lb.left + item.dx - pad; t = lb.top + item.dy - pad
                        r = lb.right + item.dx + pad; b = lb.bottom + item.dy + pad
                    }
                    is WriteBoxItem -> {
                        val wb = item.bounds
                        l = wb.left - 32f; t = wb.top - 32f; r = wb.right + 32f; b = wb.bottom + 32f
                    }
                    else -> {
                        val ob = item.bounds
                        l = ob.left - 64f; t = ob.top - 64f; r = ob.right + 64f; b = ob.bottom + 64f
                    }
                }
                if (!l.isFinite() || !t.isFinite() || !r.isFinite() || !b.isFinite()) {
                    big.add(idx)
                    continue
                }
                val x0 = kotlin.math.floor((l * invCell).toDouble()).toInt()
                val x1 = kotlin.math.floor((r * invCell).toDouble()).toInt()
                val y0 = kotlin.math.floor((t * invCell).toDouble()).toInt()
                val y1 = kotlin.math.floor((b * invCell).toDouble()).toInt()
                val span = (x1 - x0 + 1).toLong() * (y1 - y0 + 1).toLong()
                // Large spanning items (big images, long strokes, fills) go into oversized so they are NEVER truncated or dropped.
                if (span <= 0L || span > 64L) {
                    big.add(idx)
                    continue
                }
                for (cy in y0..y1) {
                    for (cx in x0..x1) {
                        val key = packCell(cx, cy)
                        val curCount = counts[key] ?: 0
                        var arr = cells[key]
                        if (arr == null) {
                            arr = IntArray(8)
                            cells[key] = arr
                        } else if (curCount >= arr.size) {
                            arr = arr.copyOf(arr.size * 2)
                            cells[key] = arr
                        }
                        arr[curCount] = idx
                        counts[key] = curCount + 1
                    }
                }
            }
            oversized = IntArray(big.size) { big[it] }
        }

        fun queryVisible(
            rect: RectF,
            transformIds: Set<Long>,
            out: ArrayList<PageItem>,
        ) {
            out.clear()
            val invCell = 1f / CELL_SIZE
            val x0 = kotlin.math.floor((rect.left * invCell).toDouble()).toInt()
            val x1 = kotlin.math.floor((rect.right * invCell).toDouble()).toInt()
            val y0 = kotlin.math.floor((rect.top * invCell).toDouble()).toInt()
            val y1 = kotlin.math.floor((rect.bottom * invCell).toDouble()).toInt()
            // If viewport covers an enormous area (very zoomed out whiteboard or unclipped export), return full list directly.
            val cellCount = (x1 - x0 + 1).toLong() * (y1 - y0 + 1).toLong()
            if (cellCount <= 0L || cellCount > 600L) {
                out.addAll(items)
                return
            }
            token++
            if (token == Int.MAX_VALUE) {
                stamps.fill(0)
                token = 1
            }
            val tok = token
            var hitCount = 0
            // Always include oversized spanning items so nothing can ever vanish at page edges.
            for (k in oversized.indices) {
                val idx = oversized[k]
                if (stamps[idx] != tok) {
                    stamps[idx] = tok
                    if (hitCount >= hitBuf.size) hitBuf = hitBuf.copyOf(hitBuf.size * 2)
                    hitBuf[hitCount++] = idx
                }
            }
            for (cy in y0..y1) {
                for (cx in x0..x1) {
                    val key = packCell(cx, cy)
                    val arr = cells[key] ?: continue
                    val n = counts[key] ?: 0
                    for (k in 0 until n) {
                        val idx = arr[k]
                        if (stamps[idx] != tok) {
                            stamps[idx] = tok
                            if (hitCount >= hitBuf.size) hitBuf = hitBuf.copyOf(hitBuf.size * 2)
                            hitBuf[hitCount++] = idx
                        }
                    }
                }
            }
            if (transformIds.isNotEmpty()) {
                for (idx in items.indices) {
                    if (stamps[idx] != tok && items[idx].id in transformIds) {
                        stamps[idx] = tok
                        if (hitCount >= hitBuf.size) hitBuf = hitBuf.copyOf(hitBuf.size * 2)
                        hitBuf[hitCount++] = idx
                    }
                }
            }
            if (hitCount > 1) java.util.Arrays.sort(hitBuf, 0, hitCount)
            for (k in 0 until hitCount) out.add(items[hitBuf[k]])
        }

        companion object {
            const val CELL_SIZE = 256f
            fun packCell(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)
        }
    }

    private val spatialCache = java.util.IdentityHashMap<List<PageItem>, SpatialGrid>()
    private val culledScratch = ArrayList<PageItem>(128)
    private val culledFillsScratch = ArrayList<PageItem>(32)
    private val culledHighlightsScratch = ArrayList<PageItem>(32)
    private val culledRestScratch = ArrayList<PageItem>(128)
    private val hlClipRect = RectF()
    private val hlVisibleScratch = ArrayList<PageItem>(32)

    private fun spatialCandidates(
        items: List<PageItem>,
        transformIds: Set<Long>,
        scratchList: ArrayList<PageItem> = culledScratch,
    ): List<PageItem> {
        if (items.size < 48 || visible.width() > 1e6f) return items
        var grid = synchronized(cacheLock) { spatialCache[items] }
        if (grid == null) {
            val built = SpatialGrid(items)
            synchronized(cacheLock) {
                if (spatialCache.size > 24) spatialCache.clear()
                spatialCache[items] = built
            }
            grid = built
        }
        grid.queryVisible(visible, transformIds, scratchList)
        return scratchList
    }

    /**
     * Race-free async offscreen bitmap layer cache for heavy static pages:
     * renders dense handwritten/annotated pages in ONE GPU quad (<0.15ms/frame) during pan/zoom/scroll/wet-ink
     * with zero UI-thread stalls and zero RenderNode mesh corruption.
     */
    fun drawPageItemsCached(
        canvas: Canvas,
        page: Page,
        items: List<PageItem>,
        worldToScreen: Matrix,
    ) {
        if (items.isEmpty()) return
        val parts = partsOf(items)
        val cacheItems = if (parts.hasHighlight) parts.rest else items
        worldToScreen.getValues(cacheMatrixVals)
        val zoom = kotlin.math.hypot(cacheMatrixVals[Matrix.MSCALE_X].toDouble(), cacheMatrixVals[Matrix.MSKEW_Y].toDouble()).toFloat()

        val hasSharpMedia = parts.hasSharpMedia
        val canUseBitmapCache = !isBackgroundRenderer &&
            !page.isWhiteboard &&
            cacheItems.size >= 16 &&
            hiddenTextItemId == null &&
            hiddenStickyItemId == null &&
            !hasSharpMedia &&
            zoom <= 2.25f &&
            page.width > 1f &&
            page.height > 1f

        if (!canUseBitmapCache) {
            drawItems(canvas, items, worldToScreen)
            return
        }

        // If the page has highlighters, blend fills + highlighters directly against paper/PDF first,
        // then composite the cached crisp foreground layer (pen, text, shapes, stickies, images) on top!
        if (parts.hasHighlight) {
            drawFillsAndHighlightsOnly(canvas, items, parts, worldToScreen)
        }

        val itemsHash = System.identityHashCode(items) * 31 +
            (if (highlighterBehind) 1 else 0) * 7 +
            (activeMindNodeId?.hashCode() ?: 0)
        val desiredBucket = when {
            zoom < 0.72f -> 1
            zoom < 1.38f -> 2
            else -> 3
        }
        val cached = synchronized(pageBitmapCache) { pageBitmapCache.get(page.id) }
        if (cached != null && cached.itemsHash == itemsHash && !cached.bitmap.isRecycled) {
            canvas.drawBitmap(cached.bitmap, null, cached.rect, bitmapPaint)
            if (cached.bucket < desiredBucket) {
                schedulePageBitmapRender(page.id, page.width, page.height, cacheItems, items, itemsHash, desiredBucket)
            }
            return
        }

        // Instant zero-flicker live draw on the first frame while the background bitmap prepares off-thread.
        if (parts.hasHighlight) {
            if (parts.rest.isNotEmpty()) {
                val clip = canvas.clipBounds
                if (clip.isEmpty || clip.width() <= 0 || clip.height() <= 0) {
                    visible.set(-1e7f, -1e7f, 1e7f, 1e7f)
                } else {
                    visible.set(clip.left - 180f, clip.top - 180f, clip.right + 180f, clip.bottom + 180f)
                }
                val hiddenNodes = hiddenMindNodeIds(items)
                if (parts.hasMindNodes) {
                    val nodes = items.filterIsInstance<MindNodeItem>().filter { it.id !in hiddenNodes }
                    if (nodes.isNotEmpty()) drawMindConnectors(canvas, items, nodes, null, emptySet())
                }
                drawSeq(canvas, spatialCandidates(parts.rest, emptySet(), culledRestScratch), worldToScreen, null, emptySet(), hiddenNodes, items)
            }
        } else {
            drawItems(canvas, items, worldToScreen)
        }
        schedulePageBitmapRender(page.id, page.width, page.height, cacheItems, items, itemsHash, desiredBucket)
    }

    private fun schedulePageBitmapRender(
        pageId: String,
        pageW: Float,
        pageH: Float,
        renderItems: List<PageItem>,
        allItems: List<PageItem>,
        itemsHash: Int,
        bucket: Int,
    ) {
        val exec = bgExecutor ?: return
        if (!pageCacheInFlight.add(pageId)) return
        val paperTint = paperColor
        val hlBehind = highlighterBehind
        val activeMind = activeMindNodeId
        val navLookup = stickyNavLookup
        exec.execute {
            try {
                val maxEdge = when (bucket) {
                    1 -> 1200f
                    2 -> 1800f
                    else -> 2400f
                }
                val sc = (maxEdge / maxOf(pageW, pageH)).coerceIn(0.3f, 2.4f)
                val bw = (pageW * sc).toInt().coerceIn(64, 2400)
                val bh = (pageH * sc).toInt().coerceIn(64, 2400)
                val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                val bc = Canvas(bmp)
                val m = Matrix().apply { setScale(bw / pageW, bh / pageH) }
                bc.concat(m)
                bgRenderer.paperColor = paperTint
                bgRenderer.highlighterBehind = hlBehind
                bgRenderer.activeMindNodeId = activeMind
                bgRenderer.stickyNavLookup = navLookup
                bgRenderer.visible.set(-1e7f, -1e7f, 1e7f, 1e7f)
                val hiddenNodes = bgRenderer.hiddenMindNodeIds(allItems)
                if (allItems.any { it is MindNodeItem }) {
                    val nodes = allItems.filterIsInstance<MindNodeItem>().filter { it.id !in hiddenNodes }
                    if (nodes.isNotEmpty()) bgRenderer.drawMindConnectors(bc, allItems, nodes, null, emptySet())
                }
                bgRenderer.drawSeq(bc, renderItems, m, null, emptySet(), hiddenNodes, allItems)
                bmp.prepareToDraw()
                val entry = CachedPageBitmap(itemsHash, bucket, bmp, RectF(0f, 0f, pageW, pageH))
                synchronized(pageBitmapCache) {
                    pageBitmapCache.put(pageId, entry)
                }
            } catch (_: Throwable) {
                // Fall back seamlessly to live vector rendering if memory is tight.
            } finally {
                pageCacheInFlight.remove(pageId)
            }
        }
    }

    private fun drawFillsAndHighlightsOnly(
        canvas: Canvas,
        items: List<PageItem>,
        parts: Parts,
        worldToScreen: Matrix,
    ) {
        val clip = canvas.clipBounds
        if (clip.isEmpty || clip.width() <= 0 || clip.height() <= 0) {
            visible.set(-1e7f, -1e7f, 1e7f, 1e7f)
        } else {
            visible.set(clip.left - 180f, clip.top - 180f, clip.right + 180f, clip.bottom + 180f)
        }
        val hiddenNodes = hiddenMindNodeIds(items)
        if (parts.fills.isNotEmpty()) {
            drawSeq(canvas, spatialCandidates(parts.fills, emptySet(), culledFillsScratch), worldToScreen, null, emptySet(), hiddenNodes, items)
        }
        drawHighlightsLayer(canvas, items, parts, worldToScreen, null, emptySet(), hiddenNodes)
    }

    private fun drawHighlightsLayer(
        canvas: Canvas,
        items: List<PageItem>,
        parts: Parts,
        worldToScreen: Matrix,
        transform: Matrix?,
        transformIds: Set<Long>,
        hiddenNodes: Set<Long>,
    ) {
        hlVisibleScratch.clear()
        var hlL = Float.POSITIVE_INFINITY
        var hlT = Float.POSITIVE_INFINITY
        var hlR = Float.NEGATIVE_INFINITY
        var hlB = Float.NEGATIVE_INFINITY
        val hlCandidates = spatialCandidates(parts.highlights, transformIds, culledHighlightsScratch)
        for (hl in hlCandidates) {
            val moved = transform != null && hl.id in transformIds
            if (moved) {
                hlVisibleScratch.add(hl)
                hlL = minOf(hlL, visible.left); hlT = minOf(hlT, visible.top)
                hlR = maxOf(hlR, visible.right); hlB = maxOf(hlB, visible.bottom)
            } else if (onScreen(hl)) {
                hlVisibleScratch.add(hl)
                if (hl is InkItem) {
                    val b = hl.localBounds
                    val pad = (hl.stroke.brush.size * 1.5f).coerceAtLeast(48f)
                    hlL = minOf(hlL, b.left + hl.dx - pad)
                    hlT = minOf(hlT, b.top + hl.dy - pad)
                    hlR = maxOf(hlR, b.right + hl.dx + pad)
                    hlB = maxOf(hlB, b.bottom + hl.dy + pad)
                } else {
                    val b = hl.bounds
                    hlL = minOf(hlL, b.left - 48f); hlT = minOf(hlT, b.top - 48f)
                    hlR = maxOf(hlR, b.right + 48f); hlB = maxOf(hlB, b.bottom + 48f)
                }
            }
        }
        if (hlVisibleScratch.isNotEmpty() && hlL < hlR && hlT < hlB) {
            hlClipRect.set(hlL, hlT, hlR, hlB)
            if (hlClipRect.intersect(visible)) {
                val layer = canvas.saveLayer(hlClipRect, if (isDark) lightenPaint else multiplyPaint)
                drawSeq(canvas, hlVisibleScratch, worldToScreen, transform, transformIds, hiddenNodes, items)
                canvas.restoreToCount(layer)
            }
        }
    }

    /**
     * Draws page content. [worldToScreen] must already be applied to [canvas];
     * it is passed again so Ink can pick the right level of detail.
     */
    fun drawItems(
        canvas: Canvas,
        items: List<PageItem>,
        worldToScreen: Matrix,
        transform: Matrix? = null,
        transformIds: Set<Long> = emptySet(),
        dimmedIds: Set<Long> = emptySet(),
    ) {
        if (items.isEmpty()) return
        // The part of the page currently on screen, in page coordinates. Generous overscan prevents edge pops;
        // if clipBounds is empty (e.g. unclipped software/export canvas), disable culling completely.
        val clip = canvas.clipBounds
        if (clip.isEmpty || clip.width() <= 0 || clip.height() <= 0) {
            visible.set(-1e7f, -1e7f, 1e7f, 1e7f)
        } else {
            visible.set(
                clip.left.toFloat() - 180f,
                clip.top.toFloat() - 180f,
                clip.right.toFloat() + 180f,
                clip.bottom.toFloat() + 180f,
            )
        }
        val hiddenNodes = hiddenMindNodeIds(items)
        val parts = partsOf(items)
        if (parts.hasMindNodes) {
            val nodes = items.filterIsInstance<MindNodeItem>().filter { it.id !in hiddenNodes }
            if (nodes.isNotEmpty()) drawMindConnectors(canvas, items, nodes, transform, transformIds)
        }
        if (parts.hasHighlight) {
            if (parts.fills.isNotEmpty()) {
                drawSeq(canvas, spatialCandidates(parts.fills, transformIds, culledFillsScratch), worldToScreen, transform, transformIds, hiddenNodes, items, dimmedIds)
            }
            drawHighlightsLayer(canvas, items, parts, worldToScreen, transform, transformIds, hiddenNodes)
            if (parts.rest.isNotEmpty()) {
                drawSeq(canvas, spatialCandidates(parts.rest, transformIds, culledRestScratch), worldToScreen, transform, transformIds, hiddenNodes, items, dimmedIds)
            }
        } else {
            drawSeq(canvas, spatialCandidates(items, transformIds, culledScratch), worldToScreen, transform, transformIds, hiddenNodes, items, dimmedIds)
        }
    }

    private fun drawMindConnectors(
        canvas: Canvas,
        allItems: List<PageItem>,
        visibleNodes: List<MindNodeItem>,
        transform: Matrix?,
        transformIds: Set<Long>,
    ) {
        val map = allItems.filterIsInstance<MindNodeItem>().associateBy { it.id }
        val pt = mindMapScratchPt
        for (child in visibleNodes) {
            val pid = child.parentId ?: continue
            val parent = map[pid] ?: continue
            var px = parent.x + parent.w / 2f
            var py = parent.y + parent.h / 2f
            var cx = child.x + child.w / 2f
            var cy = child.y + child.h / 2f
            if (transform != null && parent.id in transformIds) {
                pt[0] = px; pt[1] = py; transform.mapPoints(pt); px = pt[0]; py = pt[1]
            }
            if (transform != null && child.id in transformIds) {
                pt[0] = cx; pt[1] = cy; transform.mapPoints(pt); cx = pt[0]; cy = pt[1]
            }
            // Viewport cull mind-map connectors whose cubic curve bounding box lies off-screen.
            val minX = minOf(px, cx) - 48f
            val maxX = maxOf(px, cx) + 48f
            val minY = minOf(py, cy) - 48f
            val maxY = maxOf(py, cy) + 48f
            if (maxX < visible.left || minX > visible.right || maxY < visible.top || minY > visible.bottom) continue
            val horiz = kotlin.math.abs(cx - px) >= kotlin.math.abs(cy - py) * 0.72f
            mindPath.reset()
            mindPath.moveTo(px, py)
            if (horiz) {
                val dx = (cx - px) * 0.5f
                mindPath.cubicTo(px + dx, py, cx - dx, cy, cx, cy)
            } else {
                val dy = (cy - py) * 0.5f
                mindPath.cubicTo(px, py + dy, cx, cy - dy, cx, cy)
            }
            val fromRoot = parent.parentId == null
            val baseW = if (fromRoot) 5.6f else 3.8f
            // Crisp branch curve
            mindLinkPaint.color = (child.color and 0x00FFFFFF) or (0xD8 shl 24)
            mindLinkPaint.strokeWidth = baseW
            canvas.drawPath(mindPath, mindLinkPaint)
            // Anchor junction dots
            fillPaint.color = child.color
            canvas.drawCircle(px, py, baseW * 0.85f, fillPaint)
            canvas.drawCircle(cx, cy, baseW * 0.7f, fillPaint)
        }
    }

    private val visible = RectF()

    /** Items split into fills / highlights / the rest, remembered per list so we do not rebuild it every frame. */
    private class Parts(
        original: List<PageItem>,
        val behind: Boolean,
        val fills: List<PageItem>,
        val highlights: List<PageItem>,
        val rest: List<PageItem>,
        val hasMindNodes: Boolean,
    ) {
        val hasHighlight get() = highlights.isNotEmpty()
        // Parts are reused for the lifetime of this immutable page snapshot.
        val hasSharpMedia = (if (hasHighlight) rest else original).any {
            it is ImageItem || it is TableItem || it is DiagramItem
        }
    }

    private val partsCache = java.util.IdentityHashMap<List<PageItem>, Parts>()

    private fun partsOf(items: List<PageItem>): Parts {
        synchronized(cacheLock) {
            partsCache[items]?.let { if (it.behind == highlighterBehind) return it }
        }
        val hasMind = items.any { it is MindNodeItem }
        val built = if (!highlighterBehind) {
            Parts(items, false, emptyList(), emptyList(), items, hasMind)
        } else {
            val expandedStickies = items.filterIsInstance<StickyItem>().filter { !it.collapsed }
            val fills = ArrayList<PageItem>(); val hl = ArrayList<PageItem>(); val rest = ArrayList<PageItem>()
            for (it in items) when {
                it is FillItem || it is TableItem || it is DiagramItem -> fills += it
                it is InkItem && it.isHighlighter -> {
                    // Highlighters drawn on top of an expanded sticky note stay in `rest` so they appear above the sticky paper.
                    val onSticky = expandedStickies.any { s -> s.paperBounds.contains(it.bounds.centerX(), it.bounds.centerY()) }
                    if (onSticky) rest += it else hl += it
                }
                else -> rest += it
            }
            Parts(items, true, fills, hl, rest, hasMind)
        }
        synchronized(cacheLock) {
            if (partsCache.size > 16) partsCache.clear()
            partsCache[items] = built
        }
        return built
    }

    private fun onScreen(item: PageItem): Boolean {
        if (visible.width() > 1e6f) return true
        return when (item) {
            is InkItem -> {
                val b = item.localBounds
                val pad = (item.stroke.brush.size * 1.5f).coerceAtLeast(36f)
                RectF.intersects(visible, tmp.apply { set(b.left + item.dx - pad, b.top + item.dy - pad, b.right + item.dx + pad, b.bottom + item.dy + pad) })
            }
            is WriteBoxItem -> RectF.intersects(visible, item.bounds)
            else -> {
                val b = item.bounds
                // Padding accounts for drop shadows, rotation corners, and connectors.
                val pad = 64f
                RectF.intersects(visible, tmp.apply { set(b.left - pad, b.top - pad, b.right + pad, b.bottom + pad) })
            }
        }
    }
    private val tmp = RectF()
    private val lightenPaint = Paint().apply {
        if (android.os.Build.VERSION.SDK_INT >= 29) Api29PageRendererHelper.setLighten(this)
        else xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.LIGHTEN)
    }
    private val darkness = java.util.WeakHashMap<Bitmap, Boolean>()

    /** Average brightness of a PDF page, sampled on a 12 x 12 grid and remembered per bitmap. */
    private fun isDarkBitmap(b: Bitmap): Boolean = darkness.getOrPut(b) {
        if (b.config == Bitmap.Config.HARDWARE) return@getOrPut false
        var sum = 0.0
        for (i in 0 until 12) for (j in 0 until 12) {
            sum += Color.luminance(b.getPixel(((i + 0.5f) / 12f * b.width).toInt(), ((j + 0.5f) / 12f * b.height).toInt()))
        }
        sum / 144.0 < 0.4
    }
    private val multiplyPaint = Paint().apply {
        if (android.os.Build.VERSION.SDK_INT >= 29) Api29PageRendererHelper.setMultiply(this)
        else xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.MULTIPLY)
    }

    private fun drawSeq(
        canvas: Canvas,
        ordered: List<PageItem>,
        worldToScreen: Matrix,
        transform: Matrix?,
        transformIds: Set<Long>,
        hiddenNodes: Set<Long>,
        allItems: List<PageItem>,
        dimmedIds: Set<Long> = emptySet(),
    ) {
        val (convertedInkIds, collapsedAttachedIds) = visibilityMetadata(allItems)
        for (item in ordered) {
            if (item is MindNodeItem && item.id in hiddenNodes) continue
            if (item is InkItem && item.id in convertedInkIds) continue
            if (item.id in collapsedAttachedIds) continue
            if (item is TextItem && item.id == hiddenTextItemId) continue
            if (item is StickyItem && item.id == hiddenStickyItemId) continue
            val activeTransform = transform
            val moved = activeTransform != null && item.id in transformIds
            if (!moved && !onScreen(item)) continue
            if (moved && activeTransform != null) {
                canvas.save()
                canvas.concat(activeTransform)
            }
            val dimSave = if (dimmedIds.isNotEmpty() && item.id in dimmedIds) {
                canvas.saveLayerAlpha(null, 58)
            } else -1
            when (item) {
                is InkItem -> {
                    canvas.save()
                    canvas.translate(item.dx, item.dy)
                    when {
                        item.isCrayon -> drawCrayonStroke(canvas, item)
                        item.isPencil -> drawPencilStroke(canvas, item)
                        useCompatibleInkPaths -> drawCompatibleInkPath(canvas, item)
                        item.isBrushPen -> drawBrushStroke(canvas, item, worldToScreen, activeTransform, moved)
                        else -> {
                            scratch.set(worldToScreen)
                            if (moved && activeTransform != null) scratch.preConcat(activeTransform)
                            scratch.preTranslate(item.dx, item.dy)
                            strokeRendererOrNull?.draw(canvas, item.stroke, scratch)
                        }
                    }
                    canvas.restore()
                }
                is TextItem -> drawText(canvas, item)
                is FillItem -> {
                    fillPaint.color = item.color
                    canvas.save(); canvas.translate(item.dx, item.dy); canvas.drawPath(item.path, fillPaint); canvas.restore()
                }
                is ImageItem -> {
                    val bmp = image(item.file, if (isBackgroundRenderer) 4096 else 8192)
                    if (bmp != null && !bmp.isRecycled) rotated(canvas, item.raw, item.rot) { canvas.drawBitmap(bmp, null, item.raw, bitmapPaint) }
                }
                is TapeItem -> {
                    tapePaint.color = if (item.revealed) (item.color and 0x00FFFFFF) or (0x40 shl 24) else item.color
                    // Patterned or picture tape: a repeating tile used as the paint's shader.
                    tapePaint.shader = if (item.revealed) null else tapeShader(item)
                    val tp = item.path
                    if (tp != null) {
                        tapePaint.style = Paint.Style.STROKE; tapePaint.strokeWidth = item.thick
                        tapePaint.strokeCap = Paint.Cap.SQUARE; tapePaint.strokeJoin = Paint.Join.ROUND
                        canvas.save(); canvas.translate(item.x, item.y); canvas.drawPath(tp, tapePaint); canvas.restore()
                        tapePaint.style = Paint.Style.FILL
                        tapePaint.shader = null
                        if (item.locked) drawLockBadge(canvas, item.bounds)
                        if (dimSave != -1) canvas.restoreToCount(dimSave)
                        if (moved) canvas.restore()
                        continue
                    }
                    val r = item.raw
                    rotated(canvas, r, item.rot) {
                        canvas.drawRoundRect(r, 6f, 6f, tapePaint)
                        if (!item.revealed && item.pattern == "stripes") {
                            canvas.save(); canvas.clipRect(r)
                            var x = r.left - r.height()
                            while (x < r.right) { canvas.drawLine(x, r.bottom, x + r.height(), r.top, tapeStripe); x += 28f }
                            canvas.restore()
                        }
                    }
                    tapePaint.shader = null
                }
                is StickyItem -> drawSticky(canvas, item, allItems)
                is WebLinkItem -> drawWebLink(canvas, item)
                is MindNodeItem -> drawMindNode(canvas, item, allItems)
                is WriteBoxItem -> drawWriteBox(canvas, item)
                is TableItem -> drawTable(canvas, item)
                is DiagramItem -> DiagramRenderer.drawDiagram(canvas, item, isDark)
            }
            if (item !is StickyItem && item.isLocked) {
                drawLockBadge(canvas, item.bounds)
            }
            if (dimSave != -1) canvas.restoreToCount(dimSave)
            if (moved) canvas.restore()
        }
    }

    private fun drawLockBadge(canvas: Canvas, bounds: RectF) {
        val cx = (bounds.right - 14f).coerceAtLeast(bounds.left + 12f)
        val cy = (bounds.top + 14f).coerceAtMost(bounds.bottom - 12f)
        fillPaint.color = 0xE6F59E0B.toInt()
        canvas.drawCircle(cx, cy, 10.5f, fillPaint)
        stickyStroke.color = 0xFFFFFFFF.toInt()
        stickyStroke.strokeWidth = 1.8f
        // Compact padlock shackle & body inside badge
        val shackle = RectF(cx - 3.6f, cy - 5.2f, cx + 3.6f, cy + 1.0f)
        canvas.drawArc(shackle, 180f, 180f, false, stickyStroke)
        fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawRoundRect(RectF(cx - 4.8f, cy - 0.8f, cx + 4.8f, cy + 5.6f), 1.8f, 1.8f, fillPaint)
    }

    private val useCompatibleInkPaths = CompatibleInkDevice.needsCompatibleInkPaths
    private val compatibleStrokeCache = java.util.WeakHashMap<InkItem, CompatibleDryStrokePaths>()
    private val compatibleInkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private fun drawCompatibleInkPath(canvas: Canvas, item: InkItem) {
        val cached = compatibleStrokeCache[item] ?: CompatibleDryInkRenderer.buildCache(item).also {
            if (compatibleStrokeCache.size > 512) compatibleStrokeCache.clear()
            compatibleStrokeCache[item] = it
        }
        CompatibleDryInkRenderer.draw(canvas, item, cached, compatibleInkPaint)
    }

    private val crayonShaders = HashMap<Int, android.graphics.BitmapShader>()
    private val crayonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val crayonPath = Path()

    /** Generates a repeating waxy paper-tooth grain tile in [color] for authentic Crayon rendering. */
    private fun crayonShaderFor(color: Int): android.graphics.BitmapShader {
        crayonShaders[color]?.let { return it }
        if (crayonShaders.size > 24) crayonShaders.clear()
        val sz = 48
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val r = Color.red(color); val g = Color.green(color); val b = Color.blue(color)
        val baseA = ((color ushr 24) and 0xFF).coerceIn(90, 255)
        val rnd = java.util.Random(0xC8A701L)
        val pixels = IntArray(sz * sz)
        for (i in pixels.indices) {
            // Wax texture: dense paper grain peaks with porous micro-gaps
            val n1 = rnd.nextFloat()
            val n2 = rnd.nextFloat()
            val grain = if (n1 < 0.24f) 0.14f else if (n1 < 0.45f) 0.52f else (0.78f + 0.22f * n2)
            val a = (baseA * grain).toInt().coerceIn(0, 255)
            // Subtle warm wax highlight variation
            val jitter = ((n2 - 0.5f) * 14f).toInt()
            val rr = (r + jitter).coerceIn(0, 255)
            val gg = (g + jitter).coerceIn(0, 255)
            val bb = (b + jitter).coerceIn(0, 255)
            pixels[i] = Color.argb(a, rr, gg, bb)
        }
        bmp.setPixels(pixels, 0, sz, 0, 0, sz, sz)
        return android.graphics.BitmapShader(bmp, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
            .also { crayonShaders[color] = it }
    }

    private fun buildTexturedStrokeCache(item: InkItem, isCrayon: Boolean): TexturedStrokePaths {
        val inputs = item.stroke.inputs
        val n = inputs.size
        val baseW = item.stroke.brush.size.coerceAtLeast(if (isCrayon) 4f else 1.6f)
        val tiers = arrayOfNulls<Path>(4)
        val accentTiers = arrayOfNulls<Path>(4)
        val tierWidths = FloatArray(4)
        val tierAlphas = IntArray(4)
        val accentWidths = FloatArray(4)
        val accentAlphas = IntArray(4)
        for (t in 0 until 4) {
            val pr = 0.18f + t * 0.27f
            if (isCrayon) {
                val segW = baseW * (0.48f + 1.04f * pr)
                tierWidths[t] = segW
                tierAlphas[t] = (165 + (pr * 85f).toInt()).coerceIn(145, 250)
                accentWidths[t] = segW * 0.72f
                accentAlphas[t] = (95 + (pr * 60f).toInt()).coerceIn(80, 165)
            } else {
                val segW = baseW * (0.44f + 1.04f * pr)
                tierWidths[t] = segW
                tierAlphas[t] = (95 + (pr * 150f).toInt()).coerceIn(88, 245)
                accentWidths[t] = segW * 1.28f
                accentAlphas[t] = (42 + (pr * 72f).toInt()).coerceIn(36, 122)
            }
        }
        val minDistSq = if (isCrayon) 1.8f else 1.2f
        if (n >= 2) {
            var prev = inputs.get(0)
            for (i in 1 until n) {
                val cur = inputs.get(i)
                val dx = cur.x - prev.x
                val dy = cur.y - prev.y
                if (i < n - 1 && dx * dx + dy * dy < minDistSq) continue
                val pA = if (prev.pressure in 0.01f..1.5f) prev.pressure.coerceIn(0.05f, 1f) else 0.55f
                val pB = if (cur.pressure in 0.01f..1.5f) cur.pressure.coerceIn(0.05f, 1f) else 0.55f
                val pr = (pA + pB) * 0.5f
                val tier = ((pr * 3.99f).toInt()).coerceIn(0, 3)
                val pMain = tiers[tier] ?: Path().also { tiers[tier] = it }
                pMain.moveTo(prev.x, prev.y)
                pMain.lineTo(cur.x, cur.y)
                val pAcc = accentTiers[tier] ?: Path().also { accentTiers[tier] = it }
                if (isCrayon) {
                    val ox = tierWidths[tier] * 0.10f
                    val oy = -tierWidths[tier] * 0.08f
                    pAcc.moveTo(prev.x + ox, prev.y + oy)
                    pAcc.lineTo(cur.x + ox, cur.y + oy)
                } else {
                    pAcc.moveTo(prev.x, prev.y)
                    pAcc.lineTo(cur.x, cur.y)
                }
                prev = cur
            }
        }
        return TexturedStrokePaths(baseW, tiers, tierWidths, tierAlphas, accentTiers, accentWidths, accentAlphas)
    }

    /** Renders a Crayon InkItem using cached pressure-tiered Paths for fast GPU rendering. */
    private fun drawCrayonStroke(canvas: Canvas, item: InkItem) {
        val inputs = item.stroke.inputs
        val n = inputs.size
        if (n == 0) return
        val color = item.stroke.brush.colorIntArgb
        val baseW = item.stroke.brush.size.coerceAtLeast(4f)
        crayonPaint.shader = crayonShaderFor(color)
        if (n == 1) {
            val p0 = inputs.get(0)
            val pr = if (p0.pressure in 0.01f..1.5f) p0.pressure.coerceIn(0.05f, 1f) else 0.55f
            crayonPaint.strokeWidth = baseW * (0.48f + 1.04f * pr)
            crayonPaint.alpha = (165 + (pr * 85f).toInt()).coerceIn(145, 250)
            canvas.drawPoint(p0.x, p0.y, crayonPaint)
            crayonPaint.shader = null
            return
        }
        val cached = texturedStrokeCache[item] ?: buildTexturedStrokeCache(item, isCrayon = true).also {
            if (texturedStrokeCache.size > 512) texturedStrokeCache.clear()
            texturedStrokeCache[item] = it
        }
        for (t in 0 until 4) {
            val mainPath = cached.tiers[t] ?: continue
            crayonPaint.strokeWidth = cached.tierWidths[t]
            crayonPaint.alpha = cached.tierAlphas[t]
            canvas.drawPath(mainPath, crayonPaint)
            cached.accentTiers[t]?.let { acc ->
                crayonPaint.strokeWidth = cached.accentWidths[t]
                crayonPaint.alpha = cached.accentAlphas[t]
                canvas.drawPath(acc, crayonPaint)
            }
        }
        crayonPaint.shader = null
    }

    private val pencilShaders = HashMap<Int, android.graphics.BitmapShader>()
    private val pencilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pencilPath = Path()
    private val brushWashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val brushWashPath = Path()

    /** Generates a fine dry graphite paper-tooth grain tile in [color] for authentic Pencil rendering. */
    private fun pencilShaderFor(color: Int): android.graphics.BitmapShader {
        pencilShaders[color]?.let { return it }
        if (pencilShaders.size > 24) pencilShaders.clear()
        val sz = 64
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val r = Color.red(color); val g = Color.green(color); val b = Color.blue(color)
        val baseA = ((color ushr 24) and 0xFF).coerceIn(72, 215)
        val rnd = java.util.Random(0x68A917L)
        val pixels = IntArray(sz * sz)
        for (y in 0 until sz) {
            for (x in 0 until sz) {
                val n1 = rnd.nextFloat()
                val n2 = rnd.nextFloat()
                val weave = if (((x + y) and 3) == 0) 0.86f else 1.0f
                val grain = when {
                    n1 < 0.34f -> 0.08f
                    n1 < 0.62f -> 0.42f + 0.25f * n2
                    else -> 0.72f + 0.28f * n2
                } * weave
                val a = (baseA * grain).toInt().coerceIn(0, 225)
                pixels[y * sz + x] = Color.argb(a, r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, sz, 0, 0, sz, sz)
        return android.graphics.BitmapShader(bmp, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT)
            .also { pencilShaders[color] = it }
    }

    /** Renders a Pencil InkItem using cached pressure-tiered Paths for fast GPU rendering. */
    private fun drawPencilStroke(canvas: Canvas, item: InkItem) {
        val inputs = item.stroke.inputs
        val n = inputs.size
        if (n == 0) return
        val color = item.stroke.brush.colorIntArgb
        val baseW = item.stroke.brush.size.coerceAtLeast(1.6f)
        pencilPaint.shader = pencilShaderFor(color)
        if (n == 1) {
            val p0 = inputs.get(0)
            val pr = if (p0.pressure in 0.01f..1.5f) p0.pressure.coerceIn(0.05f, 1f) else 0.55f
            pencilPaint.strokeWidth = baseW * (0.44f + 1.04f * pr)
            pencilPaint.alpha = (95 + (pr * 150f).toInt()).coerceIn(88, 245)
            canvas.drawPoint(p0.x, p0.y, pencilPaint)
            pencilPaint.shader = null
            return
        }
        val cached = texturedStrokeCache[item] ?: buildTexturedStrokeCache(item, isCrayon = false).also {
            if (texturedStrokeCache.size > 512) texturedStrokeCache.clear()
            texturedStrokeCache[item] = it
        }
        for (t in 0 until 4) {
            val mainPath = cached.tiers[t] ?: continue
            pencilPaint.strokeWidth = cached.tierWidths[t]
            pencilPaint.alpha = cached.tierAlphas[t]
            canvas.drawPath(mainPath, pencilPaint)
            cached.accentTiers[t]?.let { acc ->
                pencilPaint.strokeWidth = cached.accentWidths[t]
                pencilPaint.alpha = cached.accentAlphas[t]
                canvas.drawPath(acc, pencilPaint)
            }
        }
        pencilPaint.shader = null
    }

    /** Renders a Brush Pen InkItem with soft painterly wet-edge wash over the expressive Jetpack Ink stroke. */
    private fun drawBrushStroke(
        canvas: Canvas,
        item: InkItem,
        worldToScreen: Matrix,
        transform: Matrix?,
        moved: Boolean,
    ) {
        val inputs = item.stroke.inputs
        val n = inputs.size
        if (n >= 2) {
            val color = item.stroke.brush.colorIntArgb
            val baseA = ((color ushr 24) and 0xFF).coerceIn(40, 255)
            brushWashPath.reset()
            val p0 = inputs.get(0)
            brushWashPath.moveTo(p0.x, p0.y)
            var prevX = p0.x
            var prevY = p0.y
            for (i in 1 until n) {
                val p = inputs.get(i)
                val dx = p.x - prevX
                val dy = p.y - prevY
                if (i < n - 1 && dx * dx + dy * dy < 1.5f) continue
                brushWashPath.quadTo(prevX, prevY, (prevX + p.x) * 0.5f, (prevY + p.y) * 0.5f)
                prevX = p.x
                prevY = p.y
            }
            brushWashPath.lineTo(prevX, prevY)
            // Soft outer watercolor/sumi brush glaze
            brushWashPaint.color = (color and 0x00FFFFFF) or ((baseA * 0.22f).toInt().coerceIn(14, 58) shl 24)
            brushWashPaint.strokeWidth = (item.stroke.brush.size * 1.24f).coerceAtLeast(3f)
            canvas.drawPath(brushWashPath, brushWashPaint)
        }
        scratch.set(worldToScreen)
        if (moved && transform != null) scratch.preConcat(transform)
        scratch.preTranslate(item.dx, item.dy)
        strokeRendererOrNull?.draw(canvas, item.stroke, scratch)
    }

    private val stickyClipPath = Path()
    private val stickyCornerPath = Path()
    private val stickyTmpRect = RectF()
    private val stickyBtnRect = RectF()

    private fun resolveStickyTypeface(fontKey: String): android.graphics.Typeface {
        if (fontKey.contains('/') || fontKey.endsWith(".ttf", true) || fontKey.endsWith(".otf", true)) {
            CustomFontRegistry.loadTypeface(fontKey)?.let { return it }
        }
        TextFont.entries.firstOrNull { it.name.equals(fontKey, ignoreCase = true) }?.let { return it.typeface }
        return when (fontKey.uppercase()) {
            "SERIF" -> android.graphics.Typeface.SERIF
            "MONO" -> android.graphics.Typeface.MONOSPACE
            "HAND" -> android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL)
            else -> android.graphics.Typeface.SANS_SERIF
        }
    }

    private fun drawSticky(canvas: Canvas, item: StickyItem, allItems: List<PageItem>) {
        val r = item.raw
        val style = item.style
        val lum = Color.luminance(item.color)
        val isTranslucentStyle = style == "outline" || style == "glass" || style == "tinted"
        val fg = if (isTranslucentStyle) {
            if (isDark) 0xFFF1F5F9.toInt() else 0xFF1B1F2A.toInt()
        } else {
            if (lum < 0.36f) Color.WHITE else 0xFF1B1F2A.toInt()
        }
        val fgMuted = (fg and 0x00FFFFFF) or (0x99 shl 24)

        // Notein compact 48x48 anchor pin badge
        if (item.collapsed) {
            rotated(canvas, r, item.rot) {
                val radius = 15f
                stickyTmpRect.set(r.left, r.top + 2.5f, r.right, r.bottom + 3.5f)
                fillPaint.color = if (isDark) 0x48000000 else 0x22000000
                canvas.drawRoundRect(stickyTmpRect, radius, radius, fillPaint)

                stickyPaint.color = if (style == "outline") {
                    if (isDark) 0xF01C2029.toInt() else 0xFAFFFFFF.toInt()
                } else item.color
                canvas.drawRoundRect(r, radius, radius, stickyPaint)

                stickyStroke.color = if (style == "outline") item.color else 0x2A000000
                stickyStroke.strokeWidth = if (style == "outline") 2.4f else 1.4f
                canvas.drawRoundRect(r, radius, radius, stickyStroke)

                // Notein pin glyph: clean 2 note lines inside rounded pill
                val cx = r.centerX()
                val cy = r.centerY()
                stickyStroke.color = (fg and 0x00FFFFFF) or (0xCC shl 24)
                stickyStroke.strokeWidth = 2.4f
                stickyStroke.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(cx - 10f, cy - 5f, cx + 10f, cy - 5f, stickyStroke)
                canvas.drawLine(cx - 10f, cy + 4f, cx + 5f, cy + 4f, stickyStroke)

                // Top-right badge for multi-page or pinned lock
                if (item.pinned) {
                    fillPaint.color = 0xFFC2410C.toInt()
                    canvas.drawCircle(r.right - 8f, r.top + 8f, 4f, fillPaint)
                } else if (item.pageCount() > 1) {
                    fillPaint.color = 0xFF2563EB.toInt()
                    canvas.drawCircle(r.right - 8f, r.top + 8f, 4f, fillPaint)
                }
            }
            return
        }

        rotated(canvas, r, item.rot) {
            val radius = 16f
            // Soft ambient shadow under expanded on-page sticky card
            stickyTmpRect.set(r.left, r.top + 3f, r.right, r.bottom + 4f)
            fillPaint.color = if (isDark) 0x36000000 else 0x1A000000
            canvas.drawRoundRect(stickyTmpRect, radius, radius, fillPaint)

            canvas.save()
            stickyClipPath.reset()
            stickyClipPath.addRoundRect(r, radius, radius, Path.Direction.CW)
            canvas.clipPath(stickyClipPath)

            when (style) {
                "glass", "tinted" -> {
                    val fillAlpha = if (style == "tinted") 0x72 else 0x56
                    stickyPaint.color = (item.color and 0x00FFFFFF) or (fillAlpha shl 24)
                    canvas.drawRoundRect(r, radius, radius, stickyPaint)
                    stickyStroke.color = (item.color and 0x00FFFFFF) or (0xC0 shl 24)
                    stickyStroke.strokeWidth = 2.2f
                    canvas.drawRoundRect(r, radius, radius, stickyStroke)
                }
                "outline" -> {
                    stickyPaint.color = if (isDark) 0xF0181C24.toInt() else 0xF9FFFFFF.toInt()
                    canvas.drawRoundRect(r, radius, radius, stickyPaint)
                    stickyStroke.color = item.color
                    stickyStroke.strokeWidth = 2.8f
                    stickyTmpRect.set(r)
                    stickyTmpRect.inset(1.4f, 1.4f)
                    canvas.drawRoundRect(stickyTmpRect, radius - 1f, radius - 1f, stickyStroke)
                }
                else -> {
                    stickyPaint.color = item.color
                    canvas.drawRoundRect(r, radius, radius, stickyPaint)
                    stickyStroke.color = 0x1A000000
                    stickyStroke.strokeWidth = 1.5f
                    canvas.drawRoundRect(r, radius, radius, stickyStroke)
                }
            }

            // Sleek Notein top header bar (drag to move; crisp vector icon buttons on right: Pin, Edit, Fold)
            val barH = minOf(r.height(), 38f)
            fillPaint.color = if (style == "outline") ((item.color and 0x00FFFFFF) or (0x24 shl 24)) else 0x10000000
            canvas.drawRect(r.left, r.top, r.right, r.top + barH, fillPaint)
            stickyStroke.color = (fg and 0x00FFFFFF) or (0x16 shl 24)
            stickyStroke.strokeWidth = 1.1f
            canvas.drawLine(r.left, r.top + barH, r.right, r.top + barH, stickyStroke)

            val btnSize = 26f
            val btnTop = r.top + (barH - btnSize) * 0.5f
            val btnGap = 12f

            // 1. Fold / Collapse-to-pin icon button (far right: aligned with StickyHitZones.foldHitRect)
            val foldCx = r.right - 20f
            val foldCy = r.top + barH * 0.5f
            stickyBtnRect.set(foldCx - btnSize * 0.5f, btnTop, foldCx + btnSize * 0.5f, btnTop + btnSize)
            fillPaint.color = 0x16000000
            canvas.drawRoundRect(stickyBtnRect, 8f, 8f, fillPaint)
            stickyStroke.color = fg
            stickyStroke.strokeWidth = 2.1f
            stickyStroke.strokeCap = Paint.Cap.ROUND
            stickyStroke.strokeJoin = Paint.Join.ROUND
            // Clean inward collapse chevron (↘ + ↖ style fold-in mark)
            canvas.drawLine(foldCx - 5f, foldCy + 2f, foldCx, foldCy - 3.5f, stickyStroke)
            canvas.drawLine(foldCx, foldCy - 3.5f, foldCx + 5f, foldCy + 2f, stickyStroke)
            canvas.drawLine(foldCx - 4.5f, foldCy + 5.2f, foldCx + 4.5f, foldCy + 5.2f, stickyStroke)

            // 2. Edit / Open Pop-up icon button (aligned with StickyHitZones.editHitRect)
            val editCx = r.right - 59f
            val editCy = foldCy
            stickyBtnRect.set(editCx - btnSize * 0.5f, btnTop, editCx + btnSize * 0.5f, btnTop + btnSize)
            fillPaint.color = 0x12000000
            canvas.drawRoundRect(stickyBtnRect, 8f, 8f, fillPaint)
            stickyStroke.color = fg
            stickyStroke.strokeWidth = 2.0f
            // Crisp diagonal pencil icon
            canvas.drawLine(editCx - 4.5f, editCy + 4.5f, editCx + 3.8f, editCy - 3.8f, stickyStroke)
            canvas.drawLine(editCx + 1.4f, editCy - 5.2f, editCx + 5.2f, editCy - 1.4f, stickyStroke)
            canvas.drawLine(editCx - 5.2f, editCy + 5.2f, editCx - 2.2f, editCy + 4.8f, stickyStroke)

            // 3. Pin / Lock icon button (aligned with StickyHitZones.pinHitRect when wide enough)
            var rightReserved = 86f
            if (r.width() >= 195f) {
                val pinCx = r.right - 97f
                val pinCy = foldCy
                stickyBtnRect.set(pinCx - btnSize * 0.5f, btnTop, pinCx + btnSize * 0.5f, btnTop + btnSize)
                fillPaint.color = if (item.pinned) 0x3AD97706 else 0x10000000
                canvas.drawRoundRect(stickyBtnRect, 8f, 8f, fillPaint)
                stickyStroke.color = if (item.pinned) 0xFFC2410C.toInt() else fgMuted
                stickyStroke.strokeWidth = 1.9f
                // Clean padlock glyph
                stickyTmpRect.set(pinCx - 4.8f, pinCy - 0.5f, pinCx + 4.8f, pinCy + 5.8f)
                canvas.drawRoundRect(stickyTmpRect, 2.2f, 2.2f, stickyStroke)
                stickyTmpRect.set(pinCx - 3.2f, pinCy - 5.5f, pinCx + 3.2f, pinCy + 0.8f)
                canvas.drawArc(stickyTmpRect, 180f, if (item.pinned) 180f else 135f, false, stickyStroke)
                rightReserved += 38f
            }

            val headerTitle = item.title.trim()
            if (headerTitle.isNotBlank()) {
                stickyTitleText.color = fg
                stickyTitleText.textSize = (barH * 0.42f).coerceIn(13f, 17.5f)
                val maxTitleW = r.width() - rightReserved - 18f
                val tTitle = android.text.TextUtils.ellipsize(headerTitle, stickyTitleText, maxTitleW.coerceAtLeast(24f), android.text.TextUtils.TruncateAt.END).toString()
                canvas.drawText(tTitle, r.left + 14f, r.top + barH / 2f + stickyTitleText.textSize * 0.35f, stickyTitleText)
            } else if (r.width() > 135f) {
                // Subtle Notein header drag handle bar
                fillPaint.color = (fg and 0x00FFFFFF) or (if (item.pinned) 0x22 else 0x3C shl 24)
                val gripW = minOf(36f, (r.width() - rightReserved - 28f).coerceAtLeast(16f))
                stickyBtnRect.set(r.left + 14f, r.top + barH * 0.5f - 2.0f, r.left + 14f + gripW, r.top + barH * 0.5f + 2.0f)
                canvas.drawRoundRect(stickyBtnRect, 2.0f, 2.0f, fillPaint)
            }

            // Notein paper templates inside expanded sticky note
            when (style) {
                "lined" -> {
                    stickyStroke.color = (fg and 0x00FFFFFF) or (0x20 shl 24)
                    stickyStroke.strokeWidth = 1.3f
                    val step = (item.fontSize * 1.45f).coerceIn(24f, 44f)
                    var ly = r.top + barH + step
                    while (ly < r.bottom - 14f) {
                        canvas.drawLine(r.left + 14f, ly, r.right - 14f, ly, stickyStroke)
                        ly += step
                    }
                }
                "grid" -> {
                    stickyStroke.color = (fg and 0x00FFFFFF) or (0x18 shl 24)
                    stickyStroke.strokeWidth = 1.0f
                    val step = (item.fontSize * 1.25f).coerceIn(22f, 38f)
                    var gx = r.left + 14f
                    while (gx < r.right - 14f) {
                        canvas.drawLine(gx, r.top + barH, gx, r.bottom - 14f, stickyStroke)
                        gx += step
                    }
                    var gy = r.top + barH + step
                    while (gy < r.bottom - 14f) {
                        canvas.drawLine(r.left + 14f, gy, r.right - 14f, gy, stickyStroke)
                        gy += step
                    }
                }
                "dotted" -> {
                    fillPaint.color = (fg and 0x00FFFFFF) or (0x2C shl 24)
                    val step = (item.fontSize * 1.25f).coerceIn(22f, 38f)
                    var gx = r.left + 16f
                    while (gx < r.right - 14f) {
                        var gy = r.top + barH + step
                        while (gy < r.bottom - 14f) {
                            canvas.drawCircle(gx, gy, 1.7f, fillPaint)
                            gy += step
                        }
                        gx += step
                    }
                }
            }

            // Subtle bottom-right resize grip when unlocked
            if (r.width() > 72f && r.height() > 72f) {
                val ear = 22f
                stickyCornerPath.reset()
                stickyCornerPath.moveTo(r.right - ear, r.bottom)
                stickyCornerPath.lineTo(r.right, r.bottom - ear)
                stickyCornerPath.lineTo(r.right - ear, r.bottom - ear)
                stickyCornerPath.close()
                fillPaint.color = 0x18000000
                canvas.drawPath(stickyCornerPath, fillPaint)

                if (!item.pinned) {
                    stickyStroke.color = (fg and 0x00FFFFFF) or (0x4D shl 24)
                    stickyStroke.strokeWidth = 1.8f
                    stickyStroke.strokeCap = Paint.Cap.ROUND
                    canvas.drawLine(r.right - 14f, r.bottom - 5f, r.right - 5f, r.bottom - 14f, stickyStroke)
                    canvas.drawLine(r.right - 9.5f, r.bottom - 5f, r.right - 5f, r.bottom - 9.5f, stickyStroke)
                }
            }

            val activeText = item.activePageText()
            val footerTop = r.bottom - StickyHitZones.FOOTER_HEIGHT
            val hasFooter = r.width() >= 165f && r.height() >= 110f
            val bodyBottom = if (hasFooter) footerTop - 3f else r.bottom - 10f

            if (hasFooter) {
                fillPaint.color = if (style == "outline") ((item.color and 0x00FFFFFF) or (0x16 shl 24)) else 0x0A000000
                canvas.drawRect(r.left, footerTop, r.right, r.bottom, fillPaint)
                stickyStroke.color = (fg and 0x00FFFFFF) or (0x14 shl 24)
                stickyStroke.strokeWidth = 1f
                canvas.drawLine(r.left, footerTop, r.right - 22f, footerTop, stickyStroke)

                val pageIdx = item.activePageIndex()
                val pageTotal = item.pageCount()
                val fCy = footerTop + StickyHitZones.FOOTER_HEIGHT * 0.5f
                val noteNav = stickyNavLookup?.invoke(item.id) ?: run {
                    val samePageStickies = allItems.filterIsInstance<StickyItem>()
                    if (samePageStickies.size <= 1) null
                    else {
                        val sorted = samePageStickies.sortedWith(compareBy<StickyItem>({ it.y }, { it.x }, { it.id }))
                        val idx = sorted.indexOfFirst { it.id == item.id }
                        if (idx >= 0) (idx + 1) to sorted.size else null
                    }
                }
                val canGoPrev = pageIdx > 0 || noteNav != null
                val canGoNext = pageIdx < pageTotal - 1 || noteNav != null

                StickyHitZones.prevPageHitRect(r)?.let { pr ->
                    stickyBtnRect.set(pr.left + 4f, fCy - 11f, pr.right - 4f, fCy + 11f)
                    fillPaint.color = if (canGoPrev) 0x14000000 else 0x06000000
                    canvas.drawRoundRect(stickyBtnRect, 7f, 7f, fillPaint)
                    stickyStroke.color = if (canGoPrev) fg else fgMuted
                    stickyStroke.strokeWidth = 2f
                    val px = stickyBtnRect.centerX()
                    canvas.drawLine(px + 2.5f, fCy - 4f, px - 2.5f, fCy, stickyStroke)
                    canvas.drawLine(px - 2.5f, fCy, px + 2.5f, fCy + 4f, stickyStroke)
                }

                stickyTitleText.color = fgMuted
                stickyTitleText.textSize = 12.5f
                val pageLabel = "${pageIdx + 1}/$pageTotal"
                val lw = stickyTitleText.measureText(pageLabel)
                canvas.drawText(pageLabel, r.left + 61f - lw * 0.5f, fCy + 4.5f, stickyTitleText)

                StickyHitZones.nextPageHitRect(r)?.let { nr ->
                    stickyBtnRect.set(nr.left + 4f, fCy - 11f, nr.right - 4f, fCy + 11f)
                    fillPaint.color = if (canGoNext) 0x14000000 else 0x06000000
                    canvas.drawRoundRect(stickyBtnRect, 7f, 7f, fillPaint)
                    stickyStroke.color = if (canGoNext) fg else fgMuted
                    stickyStroke.strokeWidth = 2f
                    val nx = stickyBtnRect.centerX()
                    canvas.drawLine(nx - 2.5f, fCy - 4f, nx + 2.5f, fCy, stickyStroke)
                    canvas.drawLine(nx + 2.5f, fCy, nx - 2.5f, fCy + 4f, stickyStroke)
                }

                StickyHitZones.addPageHitRect(r)?.let { ar ->
                    stickyBtnRect.set(ar.left + 4f, fCy - 11f, ar.right - 4f, fCy + 11f)
                    fillPaint.color = 0x14000000
                    canvas.drawRoundRect(stickyBtnRect, 7f, 7f, fillPaint)
                    stickyStroke.color = fg
                    stickyStroke.strokeWidth = 2f
                    val ax = stickyBtnRect.centerX()
                    canvas.drawLine(ax - 4.5f, fCy, ax + 4.5f, fCy, stickyStroke)
                    canvas.drawLine(ax, fCy - 4.5f, ax, fCy + 4.5f, stickyStroke)
                }

                if (noteNav != null) {
                    val pnr = StickyHitZones.prevNoteHitRect(r)
                    val nnr = StickyHitZones.nextNoteHitRect(r)
                    if (pnr != null && nnr != null) {
                        stickyBtnRect.set(pnr.left + 3f, fCy - 11f, pnr.right - 3f, fCy + 11f)
                        fillPaint.color = 0x14000000
                        canvas.drawRoundRect(stickyBtnRect, 7f, 7f, fillPaint)
                        stickyStroke.color = fg
                        stickyStroke.strokeWidth = 1.9f
                        val cx1 = stickyBtnRect.centerX()
                        canvas.drawLine(cx1 + 2.2f, fCy - 3.8f, cx1 - 2.2f, fCy, stickyStroke)
                        canvas.drawLine(cx1 - 2.2f, fCy, cx1 + 2.2f, fCy + 3.8f, stickyStroke)

                        stickyTitleText.color = fgMuted
                        stickyTitleText.textSize = 11.5f
                        val noteLabel = "#${noteNav.first}/${noteNav.second}"
                        val nlw = stickyTitleText.measureText(noteLabel)
                        val labelCx = (pnr.right + nnr.left) * 0.5f
                        canvas.drawText(noteLabel, labelCx - nlw * 0.5f, fCy + 4f, stickyTitleText)

                        stickyBtnRect.set(nnr.left + 3f, fCy - 11f, nnr.right - 3f, fCy + 11f)
                        fillPaint.color = 0x14000000
                        canvas.drawRoundRect(stickyBtnRect, 7f, 7f, fillPaint)
                        stickyStroke.color = fg
                        stickyStroke.strokeWidth = 1.9f
                        val cx2 = stickyBtnRect.centerX()
                        canvas.drawLine(cx2 - 2.2f, fCy - 3.8f, cx2 + 2.2f, fCy, stickyStroke)
                        canvas.drawLine(cx2 + 2.2f, fCy, cx2 - 2.2f, fCy + 3.8f, stickyStroke)
                    }
                }
            }

            if (activeText.isNotEmpty()) {
                stickyText.typeface = resolveStickyTypeface(item.font)
                val fSize = StickyPagination.optimalFontSize(activeText, r.width(), r.height(), item.font)
                    stickyText.textSize = fSize
                    val availW = (r.width() - 24f).toInt().coerceAtLeast(16)
                    val lines = activeText.split('\n')
                    val hasChecklist = lines.any {
                        val tr = it.trimStart()
                        tr.startsWith("- [ ] ") || tr.startsWith("- [x] ", ignoreCase = true) || tr.startsWith("☐ ") || tr.startsWith("☑ ")
                    }
                    canvas.save()
                    canvas.clipRect(r.left + 10f, r.top + barH + 3f, r.right - 10f, bodyBottom)
                    if (!hasChecklist) {
                        stickyText.color = fg
                        stickyText.isStrikeThruText = false
                        val cacheKey = "${item.id}:${activeText.hashCode()}:${item.font}:${(fSize * 10f).toInt()}:$availW:$fg"
                        val layout = stickyLayoutCache.get(cacheKey) ?: StaticLayout.Builder
                            .obtain(activeText, 0, activeText.length, TextPaint(stickyText), availW)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(1f, 1.10f)
                            .setMaxLines(60)
                            .build()
                            .also { stickyLayoutCache.put(cacheKey, it) }
                        canvas.translate(r.left + 12f, r.top + barH + 8f)
                        layout.draw(canvas)
                    } else {
                        var cy = r.top + barH + 7f
                        val checkCol = if (isTranslucentStyle) item.color else 0xFF3D6CF4.toInt()
                        for (line in lines) {
                            if (cy > bodyBottom - 4f) break
                            val tr = line.trimStart()
                            val checked = tr.startsWith("- [x] ", ignoreCase = true) || tr.startsWith("☑ ")
                            val unchecked = tr.startsWith("- [ ] ") || tr.startsWith("☐ ")
                            if (checked || unchecked) {
                                val label = tr.removePrefix("- [x] ").removePrefix("- [X] ").removePrefix("- [ ] ")
                                    .removePrefix("☑ ").removePrefix("☐ ")
                                val boxSz = (fSize * 0.85f).coerceIn(14f, 28f)
                                val bx = r.left + 16f
                                val by = cy + fSize * 0.14f
                                val boxR = RectF(bx, by, bx + boxSz, by + boxSz)
                                if (checked) {
                                    fillPaint.color = checkCol
                                    canvas.drawRoundRect(boxR, 5f, 5f, fillPaint)
                                    stickyStroke.color = Color.WHITE
                                    stickyStroke.strokeWidth = 2.2f
                                    canvas.drawLine(bx + boxSz * 0.22f, by + boxSz * 0.52f, bx + boxSz * 0.44f, by + boxSz * 0.74f, stickyStroke)
                                    canvas.drawLine(bx + boxSz * 0.44f, by + boxSz * 0.74f, bx + boxSz * 0.78f, by + boxSz * 0.28f, stickyStroke)
                                } else {
                                    stickyStroke.color = fgMuted
                                    stickyStroke.strokeWidth = 2f
                                    canvas.drawRoundRect(boxR, 5f, 5f, stickyStroke)
                                }
                                stickyText.color = if (checked) fgMuted else fg
                                stickyText.isStrikeThruText = checked
                                val textAvail = (availW - boxSz.toInt() - 10).coerceAtLeast(16)
                                val lineKey = "chk:${item.id}:${label.hashCode()}:${item.font}:${(fSize * 10f).toInt()}:$textAvail:$checked:${stickyText.color}"
                                val lay = stickyLayoutCache.get(lineKey) ?: StaticLayout.Builder
                                    .obtain(label, 0, label.length, TextPaint(stickyText), textAvail)
                                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                                    .setLineSpacing(2f, 1.08f)
                                    .setMaxLines(4)
                                    .build()
                                    .also { stickyLayoutCache.put(lineKey, it) }
                                canvas.save()
                                canvas.translate(bx + boxSz + 10f, cy)
                                lay.draw(canvas)
                                canvas.restore()
                                cy += maxOf(boxSz + 8f, lay.height + 6f)
                            } else {
                                stickyText.color = fg
                                stickyText.isStrikeThruText = false
                                val lineKey = "pln:${item.id}:${line.hashCode()}:${item.font}:${(fSize * 10f).toInt()}:$availW:${stickyText.color}"
                                val lay = stickyLayoutCache.get(lineKey) ?: StaticLayout.Builder
                                    .obtain(line, 0, line.length, TextPaint(stickyText), availW)
                                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                                    .setLineSpacing(2f, 1.08f)
                                    .setMaxLines(6)
                                    .build()
                                    .also { stickyLayoutCache.put(lineKey, it) }
                                canvas.save()
                                canvas.translate(r.left + 16f, cy)
                                lay.draw(canvas)
                                canvas.restore()
                                cy += lay.height + 4f
                            }
                        }
                        stickyText.isStrikeThruText = false
                    }
                    canvas.restore()
            }
            canvas.restore()
        }
    }

    private fun drawWriteBox(canvas: Canvas, item: WriteBoxItem) {
        val r = item.raw
        rotated(canvas, r, item.rot) {
            canvas.save()
            writeBoxFill.color = item.fillColor
            canvas.drawRoundRect(r, 14f, 14f, writeBoxFill)

            writeBoxBorder.color = item.strokeColor
            canvas.drawRoundRect(r, 14f, 14f, writeBoxBorder)

            // Top-right indicator badge
            val badge = if (item.isConverted) "CONVERTED TEXT · Tap for Ink" else "WRITE BOX · Tap to Convert"
            stickyTitleText.textSize = 11.5f
            val bw = stickyTitleText.measureText(badge) + 18f
            val badgeRect = RectF(r.right - bw - 10f, r.top + 6f, r.right - 10f, r.top + 26f)
            fillPaint.color = (item.strokeColor and 0x00FFFFFF) or (0x32 shl 24)
            canvas.drawRoundRect(badgeRect, 8f, 8f, fillPaint)
            stickyTitleText.color = if (isDark) 0xFFE2E8F0.toInt() else 0xFF1E3A8A.toInt()
            canvas.drawText(badge, badgeRect.left + 9f, badgeRect.top + 14.5f, stickyTitleText)

            if (item.isConverted && item.convertedText.isNotBlank()) {
                writeBoxText.textSize = item.fontSize
                writeBoxText.typeface = item.font.typeface
                writeBoxText.color = if (isDark) 0xFFF1F5F9.toInt() else 0xFF1E293B.toInt()
                val lines = item.convertedText.lines()
                var baseline = r.top + item.lineSpacing - 8f
                for (line in lines) {
                    if (baseline >= r.bottom - 4f) break
                    canvas.drawText(line, r.left + 18f, baseline, writeBoxText)
                    baseline += item.lineSpacing
                }
            }
            canvas.restore()
        }
    }

    private val tableBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val tableGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tableTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

    private fun drawTable(canvas: Canvas, item: TableItem) {
        val r = item.raw
        val rows = item.rows.coerceAtLeast(1)
        val cols = item.cols.coerceAtLeast(1)
        val accent = item.color
        val cardBg = if (isDark) 0xDC161B24.toInt() else 0xECFFFFFF.toInt()
        val headerBg = (accent and 0x00FFFFFF) or (if (isDark) 0x3D shl 24 else 0x24 shl 24)
        val zebraBg = if (isDark) 0x10FFFFFF else 0x080F172A
        val borderCol = (accent and 0x00FFFFFF) or (if (isDark) 0x99 shl 24 else 0x88 shl 24)
        val innerLineCol = if (isDark) 0x44CBD5E1 else 0x36334155
        val textCol = if (isDark) 0xFFF1F5F9.toInt() else 0xFF0F172A.toInt()

        rotated(canvas, r, item.rot) {
            val radius = 12f
            val clipPath = Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)

            // Crisp translucent card background so table is readable on both blank paper and dense PDF pages
            tableBgPaint.color = cardBg
            canvas.drawRect(r, tableBgPaint)

            val rowH = r.height() / rows
            val colW = r.width() / cols

            // Shaded header row + subtle alternating row tint
            if (item.headerRow) {
                tableBgPaint.color = headerBg
                canvas.drawRect(r.left, r.top, r.right, r.top + rowH, tableBgPaint)
            }
            tableBgPaint.color = zebraBg
            for (row in (if (item.headerRow) 2 else 1) until rows step 2) {
                val top = r.top + row * rowH
                canvas.drawRect(r.left, top, r.right, top + rowH, tableBgPaint)
            }

            // Internal horizontal & vertical grid lines
            tableGridPaint.color = innerLineCol
            tableGridPaint.strokeWidth = 1.5f
            for (row in 1 until rows) {
                val y = r.top + row * rowH
                if (item.headerRow && row == 1) {
                    tableGridPaint.color = borderCol
                    tableGridPaint.strokeWidth = 2.0f
                    canvas.drawLine(r.left, y, r.right, y, tableGridPaint)
                    tableGridPaint.color = innerLineCol
                    tableGridPaint.strokeWidth = 1.5f
                } else {
                    canvas.drawLine(r.left, y, r.right, y, tableGridPaint)
                }
            }
            for (col in 1 until cols) {
                val x = r.left + col * colW
                canvas.drawLine(x, r.top, x, r.bottom, tableGridPaint)
            }

            // Cell text, formulas & interactive checkboxes
            val padX = (colW * 0.08f).coerceIn(8f, 16f)
            val padY = (rowH * 0.12f).coerceIn(6f, 12f)
            for (row in 0 until rows) {
                val isHdr = item.headerRow && row == 0
                val baseTextSize = (if (isHdr) item.fontSize * 1.02f else item.fontSize).coerceIn(13f, 44f)
                for (col in 0 until cols) {
                    val rawTxt = item.cellText(row, col)
                    if (rawTxt.isEmpty()) continue
                    val cx = r.left + col * colW
                    val cy = r.top + row * rowH
                    val chk = if (!isHdr) TableEngine.parseCheckboxCell(rawTxt) else null
                    val (displayTxt, isFormula) = if (chk != null) {
                        chk.second to false
                    } else {
                        TableEngine.evaluateCell(item, row, col)
                    }

                    tableTextPaint.textSize = baseTextSize
                    tableTextPaint.typeface = if (isHdr || isFormula) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
                    tableTextPaint.flags = if (chk?.first == true) {
                        tableTextPaint.flags or Paint.STRIKE_THRU_TEXT_FLAG
                    } else {
                        tableTextPaint.flags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                    }
                    tableTextPaint.color = when {
                        isFormula -> accent
                        chk?.first == true -> (textCol and 0x00FFFFFF) or (0x88 shl 24)
                        else -> textCol
                    }

                    val boxSize = if (chk != null) (baseTextSize * 0.92f).coerceIn(14f, minOf(rowH * 0.52f, 24f)) else 0f
                    val textStartX = cx + padX + if (chk != null) boxSize + 8f else 0f
                    val availW = (cx + colW - padX - textStartX).toInt().coerceAtLeast(16)

                    canvas.save()
                    canvas.clipRect(cx + padX * 0.4f, cy + padY * 0.4f, cx + colW - padX * 0.4f, cy + rowH - padY * 0.4f)

                    if (chk != null) {
                        val bx = cx + padX
                        val by = cy + (rowH - boxSize) * 0.5f
                        val boxRect = RectF(bx, by, bx + boxSize, by + boxSize)
                        val boxRadius = (boxSize * 0.26f).coerceIn(3f, 6f)
                        if (chk.first) {
                            tableBgPaint.color = accent
                            canvas.drawRoundRect(boxRect, boxRadius, boxRadius, tableBgPaint)
                            tableGridPaint.color = Color.WHITE
                            tableGridPaint.strokeWidth = 2.4f
                            tableGridPaint.strokeCap = Paint.Cap.ROUND
                            tableGridPaint.strokeJoin = Paint.Join.ROUND
                            canvas.drawLine(bx + boxSize * 0.24f, by + boxSize * 0.54f, bx + boxSize * 0.44f, by + boxSize * 0.74f, tableGridPaint)
                            canvas.drawLine(bx + boxSize * 0.44f, by + boxSize * 0.74f, bx + boxSize * 0.78f, by + boxSize * 0.30f, tableGridPaint)
                        } else {
                            tableGridPaint.color = borderCol
                            tableGridPaint.strokeWidth = 2.0f
                            canvas.drawRoundRect(boxRect, boxRadius, boxRadius, tableGridPaint)
                        }
                    }

                    if (displayTxt.isNotEmpty()) {
                        val layout = StaticLayout.Builder.obtain(displayTxt, 0, displayTxt.length, tableTextPaint, availW)
                            .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                            .setIncludePad(false)
                            .build()
                        val ty = cy + ((rowH - layout.height) * 0.5f).coerceAtLeast(padY)
                        canvas.translate(textStartX, ty)
                        layout.draw(canvas)
                    }
                    canvas.restore()
                }
            }
            tableTextPaint.flags = tableTextPaint.flags and Paint.STRIKE_THRU_TEXT_FLAG.inv()

            canvas.restore()

            // Crisp outer rounded frame
            tableGridPaint.color = borderCol
            tableGridPaint.strokeWidth = 2.2f
            canvas.drawRoundRect(r, radius, radius, tableGridPaint)

            // Subtle bottom-right resize corner grip on unlocked tables
            if (!item.locked && r.width() > 140f && r.height() > 96f) {
                tableGridPaint.color = borderCol
                tableGridPaint.strokeWidth = 2.0f
                tableGridPaint.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(r.right - 15f, r.bottom - 5f, r.right - 5f, r.bottom - 15f, tableGridPaint)
                canvas.drawLine(r.right - 9.5f, r.bottom - 5f, r.right - 5f, r.bottom - 9.5f, tableGridPaint)
            }
        }
    }

    private fun drawWebLink(canvas: Canvas, item: WebLinkItem) {
        val r = item.raw
        rotated(canvas, r, item.rot) {
            val cardBg = if (isDark) 0xEE181D27.toInt() else 0xF8FFFFFF.toInt()
            val fg = if (isDark) 0xFFF1F5F9.toInt() else 0xFF151924.toInt()
            val fgMuted = if (isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
            val accent = item.color

            linkCardFill.color = cardBg
            canvas.drawRoundRect(r, 18f, 18f, linkCardFill)
            linkCardStroke.color = (accent and 0x00FFFFFF) or (0x66 shl 24)
            canvas.drawRoundRect(r, 18f, 18f, linkCardStroke)

            // Left vertical accent pill
            fillPaint.color = accent
            canvas.drawRoundRect(RectF(r.left + 8f, r.top + 12f, r.left + 14f, r.bottom - 12f), 3f, 3f, fillPaint)

            // Globe icon badge on left
            val badgeR = minOf(22f, r.height() * 0.24f)
            val cx = r.left + 44f
            val cy = r.top + minOf(r.height() / 2f, 44f)
            fillPaint.color = (accent and 0x00FFFFFF) or (0x22 shl 24)
            canvas.drawCircle(cx, cy, badgeR, fillPaint)
            stickyStroke.color = accent
            stickyStroke.strokeWidth = 2f
            canvas.drawCircle(cx, cy, badgeR * 0.56f, stickyStroke)
            canvas.drawLine(cx - badgeR * 0.56f, cy, cx + badgeR * 0.56f, cy, stickyStroke)
            canvas.drawOval(RectF(cx - badgeR * 0.28f, cy - badgeR * 0.56f, cx + badgeR * 0.28f, cy + badgeR * 0.56f), stickyStroke)

            // Top-right external launch arrow glyph (↗)
            val ax = r.right - 28f
            val ay = r.top + 28f
            fillPaint.color = (accent and 0x00FFFFFF) or (0x22 shl 24)
            canvas.drawCircle(ax, ay, 16f, fillPaint)
            stickyStroke.color = accent
            stickyStroke.strokeWidth = 2.2f
            canvas.drawLine(ax - 6f, ay + 6f, ax + 6f, ay - 6f, stickyStroke)
            canvas.drawLine(ax - 2f, ay - 6f, ax + 6f, ay - 6f, stickyStroke)
            canvas.drawLine(ax + 6f, ay - 6f, ax + 6f, ay + 2f, stickyStroke)

            // Text area
            val textLeft = r.left + 78f
            val textRight = r.right - 52f
            val availW = (textRight - textLeft).toInt().coerceAtLeast(40)
            val dom = item.domain
            val displayTitle = item.title.ifBlank { dom }

            linkTitlePaint.color = fg
            linkTitlePaint.textSize = 23f
            val titleLay = StaticLayout.Builder.obtain(displayTitle, 0, displayTitle.length, linkTitlePaint, availW)
                .setMaxLines(1)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.clipRect(r.left + 16f, r.top + 8f, r.right - 12f, r.bottom - 8f)
            canvas.translate(textLeft, r.top + 16f)
            titleLay.draw(canvas)

            linkMetaPaint.color = accent
            linkMetaPaint.textSize = 16f
            linkMetaPaint.isFakeBoldText = true
            canvas.translate(0f, titleLay.height + 4f)
            val domStr = android.text.TextUtils.ellipsize(dom, linkMetaPaint, availW.toFloat(), android.text.TextUtils.TruncateAt.END).toString()
            canvas.drawText(domStr, 0f, 16f, linkMetaPaint)
            linkMetaPaint.isFakeBoldText = false

            if (item.note.isNotBlank() && r.height() > 86f) {
                linkMetaPaint.color = fgMuted
                canvas.translate(0f, 24f)
                val noteLay = StaticLayout.Builder.obtain(item.note.trim(), 0, item.note.trim().length, linkMetaPaint, availW)
                    .setMaxLines(2)
                    .setEllipsize(android.text.TextUtils.TruncateAt.END)
                    .build()
                noteLay.draw(canvas)
            }
            canvas.restore()
        }
    }

    private fun drawMindNode(canvas: Canvas, item: MindNodeItem, allItems: List<PageItem>) {
        val r = RectF(item.x, item.y, item.x + item.w, item.y + item.h)
        val isRoot = item.parentId == null
        val isSelected = item.id == activeMindNodeId

        if (isRoot && item.shape != "diamond") {
            val halo = RectF(r).apply { inset(-6f, -6f) }
            mindStrokePaint.color = (item.color and 0x00FFFFFF) or (0x38 shl 24)
            mindStrokePaint.strokeWidth = 3f
            val hRad = if (item.shape == "circle") minOf(halo.width(), halo.height()) / 2f else if (item.shape == "rect") 22f else minOf(halo.width(), halo.height()) / 2f
            canvas.drawRoundRect(halo, hRad, hRad, mindStrokePaint)
        }

        mindFillPaint.color = item.color
        mindStrokePaint.color = if (isSelected) 0xFFFFD60A.toInt() else (0x66FFFFFF)
        mindStrokePaint.strokeWidth = if (isSelected) 5.5f else if (isRoot) 3.5f else 2f

        when (item.shape) {
            "diamond" -> {
                mindPath.reset()
                mindPath.moveTo(r.centerX(), r.top)
                mindPath.lineTo(r.right, r.centerY())
                mindPath.lineTo(r.centerX(), r.bottom)
                mindPath.lineTo(r.left, r.centerY())
                mindPath.close()
                canvas.drawPath(mindPath, mindFillPaint)
                canvas.drawPath(mindPath, mindStrokePaint)
            }
            "circle" -> {
                canvas.drawOval(r, mindFillPaint)
                canvas.drawOval(r, mindStrokePaint)
            }
            "rect" -> {
                canvas.drawRoundRect(r, 18f, 18f, mindFillPaint)
                canvas.drawRoundRect(r, 18f, 18f, mindStrokePaint)
            }
            else -> {
                val rad = minOf(r.width(), r.height()) / 2f
                canvas.drawRoundRect(r, rad, rad, mindFillPaint)
                canvas.drawRoundRect(r, rad, rad, mindStrokePaint)
            }
        }

        val lum = Color.luminance(item.color)
        val fg = if (lum > 0.56f) 0xFF1B1F2A.toInt() else Color.WHITE
        val fgMuted = if (lum > 0.56f) 0xBB2E3440.toInt() else 0xCCF1F5F9.toInt()

        // Optional compact tag chip on upper edge
        val tag = item.tag.trim()
        if (tag.isNotEmpty() && item.shape != "diamond") {
            mindSubTextPaint.textSize = 13f
            mindSubTextPaint.isFakeBoldText = true
            val labelT = tag.take(16)
            val tw = mindSubTextPaint.measureText(labelT) + 16f
            val chipR = RectF(r.centerX() - tw / 2f, r.top - 12f, r.centerX() + tw / 2f, r.top + 12f)
            fillPaint.color = 0xFF151822.toInt()
            canvas.drawRoundRect(chipR, 12f, 12f, fillPaint)
            mindStrokePaint.color = item.color
            mindStrokePaint.strokeWidth = 2f
            canvas.drawRoundRect(chipR, 12f, 12f, mindStrokePaint)
            mindSubTextPaint.color = Color.WHITE
            mindSubTextPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(labelT, chipR.centerX(), chipR.centerY() + 4.5f, mindSubTextPaint)
            mindSubTextPaint.textAlign = Paint.Align.LEFT
        }

        mindTextPaint.color = fg
        mindTextPaint.textSize = if (isRoot) 26f else 21f
        mindTextPaint.isFakeBoldText = isRoot || item.notes.isNotBlank()
        val padX = if (item.shape == "diamond") r.width() * 0.22f else 18f
        val availW = (r.width() - padX * 2f).toInt().coerceAtLeast(24)
        val txt = item.label.ifBlank { "Idea" }
        val hasNotes = item.notes.isNotBlank() && r.height() >= 76f && item.shape != "diamond"
        val titleMaxLines = if (hasNotes) 2 else 4
        val titleKey = "mt:${item.id}:$availW:$isRoot:${item.notes.isNotBlank()}:$titleMaxLines:${txt.hashCode()}:$fg"
        val layout = mindLayoutCache.get(titleKey) ?: StaticLayout.Builder.obtain(txt, 0, txt.length, mindTextPaint, availW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(titleMaxLines)
            .build()
            .also { mindLayoutCache.put(titleKey, it) }

        var noteLayout: StaticLayout? = null
        if (hasNotes) {
            mindSubTextPaint.color = fgMuted
            mindSubTextPaint.textSize = 15f
            mindSubTextPaint.isFakeBoldText = false
            val nTxt = item.notes.trim().replace('\n', ' ')
            val noteKey = "mn:${item.id}:$availW:${nTxt.hashCode()}:$fgMuted"
            noteLayout = mindLayoutCache.get(noteKey) ?: StaticLayout.Builder.obtain(nTxt, 0, nTxt.length, mindSubTextPaint, availW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
                .also { mindLayoutCache.put(noteKey, it) }
        }
        val totalH = layout.height + (noteLayout?.let { it.height + 6 } ?: 0)
        canvas.save()
        canvas.translate(r.left + (r.width() - availW) / 2f, r.centerY() - totalH / 2f)
        layout.draw(canvas)
        if (noteLayout != null) {
            canvas.translate(0f, layout.height + 6f)
            noteLayout.draw(canvas)
        }
        canvas.restore()

        if (item.collapsed) {
            fun countDescendants(rootId: Long): Int {
                var c = 0
                for (it in allItems) {
                    if (it is MindNodeItem && it.parentId == rootId) {
                        c += 1 + countDescendants(it.id)
                    }
                }
                return c
            }
            val hiddenCount = countDescendants(item.id)
            val badge = if (hiddenCount > 0) "+$hiddenCount" else "+"
            val bx = r.right - 4f
            val by = r.centerY()
            fillPaint.color = 0xFF151822.toInt()
            canvas.drawCircle(bx, by, 17f, fillPaint)
            mindStrokePaint.color = Color.WHITE
            mindStrokePaint.strokeWidth = 2f
            canvas.drawCircle(bx, by, 17f, mindStrokePaint)
            mindTextPaint.color = Color.WHITE
            mindTextPaint.textSize = 14f
            mindTextPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(badge, bx, by + 5f, mindTextPaint)
            mindTextPaint.textAlign = Paint.Align.LEFT
        }
    }

    private inline fun rotated(canvas: Canvas, r: RectF, deg: Float, block: () -> Unit) {
        if (deg == 0f) { block(); return }
        canvas.save(); canvas.rotate(deg, r.centerX(), r.centerY()); block(); canvas.restore()
    }

    fun drawText(canvas: Canvas, item: TextItem) {
        if (item.rot != 0f) { canvas.save(); canvas.rotate(item.rot, item.raw.centerX(), item.raw.centerY()) }
        drawTextUnrotated(canvas, item)
        if (item.rot != 0f) canvas.restore()
    }

    private fun drawTextUnrotated(canvas: Canvas, item: TextItem) {
        val b = item.raw
        val styleHash = item.style.hashCode() * 31 + item.size.toBits() * 17 + item.color
        val cached = textLineCache[item]?.takeIf { it.styleHash == styleHash } ?: run {
            val splitLines = item.text.split('\n')
            val parsedLines = ArrayList<List<StyledTextSpan>>(splitLines.size)
            val spanWidthsList = ArrayList<FloatArray>(splitLines.size)
            val widths = FloatArray(splitLines.size) { idx ->
                val spans = parseInlineBoldLine(splitLines[idx], item.style.bold)
                parsedLines += spans
                var lineW = 0f
                val sw = FloatArray(spans.size) { sIdx ->
                    val sp = spans[sIdx]
                    if (sp.text.isEmpty()) 0f else {
                        applyTextStyle(textPaint, item.size, if (sp.bold == item.style.bold) item.style else item.style.copy(bold = sp.bold))
                        textPaint.measureText(sp.text).also { lineW += it }
                    }
                }
                spanWidthsList += sw
                lineW
            }
            val g = item.style.gradient
            val grad = if (g != null) android.graphics.LinearGradient(
                b.left, b.top, b.right, b.bottom, item.color, g, android.graphics.Shader.TileMode.CLAMP,
            ) else null
            CachedTextLines(parsedLines, spanWidthsList, widths, grad, styleHash).also {
                if (textLineCache.size > 512) textLineCache.clear()
                textLineCache[item] = it
            }
        }
        val lh = item.size * 1.3f
        val align = item.style.align
        val lines = cached.lines
        val spanWidths = cached.spanWidths
        val widths = cached.widths
        val boldStyle = if (item.style.bold) item.style else item.style.copy(bold = true)
        val regularStyle = if (!item.style.bold) item.style else item.style.copy(bold = false)
        val revealAlpha = textRevealAlpha[item.id] ?: 255
        if (revealAlpha == 0) return
        val revealProgress = textRevealProgress[item.id]
        val animatingReveal = revealProgress != null && revealProgress < 0.999f
        val revealSave = if (animatingReveal) {
            val t = revealProgress.coerceIn(0f, 1f)
            // Simple crisp fade + gentle pop scale (0.92 -> slight overshoot 1.015 -> 1.0)
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            val pop = 0.92f + 0.08f * eased + 0.018f * kotlin.math.sin(t * Math.PI).toFloat()
            canvas.save().also {
                canvas.scale(pop, pop, b.centerX(), b.centerY())
            }
        } else null
        val fadeLayer = if (revealAlpha < 255) canvas.saveLayerAlpha(null, revealAlpha) else null
        for (i in lines.indices) {
            val w = widths[i]
            var curX = when (align) {
                TextAlign.LEFT -> b.left
                TextAlign.CENTER -> b.left + (b.width() - w) / 2f
                TextAlign.RIGHT -> b.right - w
            }
            val baselineY = item.y + item.size + i * lh
            val lineSpans = lines[i]
            val sw = spanWidths[i]
            for (sIdx in lineSpans.indices) {
                val sp = lineSpans[sIdx]
                if (sp.text.isEmpty()) continue
                applyTextStyle(textPaint, item.size, if (sp.bold) boldStyle else regularStyle)
                textPaint.color = item.color
                textPaint.shader = cached.gradient
                canvas.drawText(sp.text, curX, baselineY, textPaint)
                curX += sw[sIdx]
            }
        }
        textPaint.shader = null
        if (fadeLayer != null) canvas.restoreToCount(fadeLayer)
        if (revealSave != null) canvas.restoreToCount(revealSave)
    }

    /** Search hits, in page coordinates (viewport culled with safe margin). */
    fun drawHighlights(canvas: Canvas, rects: List<RectF>, active: RectF?) {
        if (rects.isEmpty()) return
        val clip = canvas.clipBounds
        val cull = !clip.isEmpty
        val cl = clip.left.toFloat() - 32f
        val ct = clip.top.toFloat() - 32f
        val cr = clip.right.toFloat() + 32f
        val cb = clip.bottom.toFloat() + 32f
        for (r in rects) {
            if (cull && (r.right < cl || r.left > cr || r.bottom < ct || r.top > cb)) continue
            canvas.drawRoundRect(r, 4f, 4f, if (r == active) activeHighlight else highlightPaint)
        }
    }

    /** Renders a whole page into [canvas] scaled by [scale]. Used by export and thumbnails. */
    fun renderPage(canvas: Canvas, page: Page, scale: Float, pdf: Bitmap?) {
        val m = Matrix().apply { setScale(scale, scale) }
        canvas.save()
        canvas.concat(m)
        drawPaper(canvas, page, pdf, shadow = false)
        drawItems(canvas, page.items.map { if (it is TapeItem && it.revealed) it.copy(revealed = false) else it }, m)
        canvas.restore()
    }

    /**
     * Renders only user annotations (ink, translucent highlights, text, shapes, images, stickies,
     * tapes) onto a transparent overlay canvas so lossless PDF export can keep the underlying PDF
     * page completely vector and untouched.
     */
    fun renderAnnotationsOnly(canvas: Canvas, page: Page, scale: Float, offsetX: Float = 0f, offsetY: Float = 0f) {
        if (page.items.isEmpty()) return
        val prevBehind = highlighterBehind
        val prevBg = currentBg
        // Draw highlights with their native translucency instead of MULTIPLY against empty transparent pixels.
        highlighterBehind = false
        currentBg = Color.WHITE
        try {
            val m = Matrix().apply {
                setTranslate(offsetX, offsetY)
                postScale(scale, scale)
            }
            canvas.save()
            canvas.concat(m)
            drawItems(canvas, page.items.map { if (it is TapeItem && it.revealed) it.copy(revealed = false) else it }, m)
            canvas.restore()
        } finally {
            highlighterBehind = prevBehind
            currentBg = prevBg
        }
    }

    private fun drawPdfLoaderPreview(canvas: Canvas, page: Page, loaderPhase: Float) {
        val w = page.width.coerceAtLeast(100f)
        val h = page.height.coerceAtLeast(100f)
        val isWarmPdf = pdfDisplayMode == com.pronotes.app.data.PdfDisplayMode.WARM
        val bgColor = when {
            darkPdf -> 0xFF161920.toInt()
            isWarmPdf -> 0xFFF7EEDB.toInt()
            else -> 0xFFF8F9FC.toInt()
        }
        val lineColor = when {
            darkPdf -> 0xFF2B3140.toInt()
            isWarmPdf -> 0xFFE6D9BE.toInt()
            else -> 0xFFE2E8F0.toInt()
        }
        val accentColor = when {
            darkPdf -> 0xFF2D436B.toInt()
            isWarmPdf -> 0xFFE7CFA4.toInt()
            else -> 0xFFD9E6FB.toInt()
        }
        val boxColor = when {
            darkPdf -> 0xFF222733.toInt()
            isWarmPdf -> 0xFFEFE4CC.toInt()
            else -> 0xFFEEF2F7.toInt()
        }
        val badgeBg = when {
            darkPdf -> 0xFF242A36.toInt()
            isWarmPdf -> 0xFFFFF9EC.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
        val badgeBorder = when {
            darkPdf -> 0xFF3E485C.toInt()
            isWarmPdf -> 0xFFD4C19C.toInt()
            else -> 0xFFCBD5E1.toInt()
        }
        val badgeText = when {
            darkPdf -> 0xFFE2E8F0.toInt()
            isWarmPdf -> 0xFF4A3A24.toInt()
            else -> 0xFF334155.toInt()
        }

        pdfSkeletonPaint.shader = null
        pdfSkeletonPaint.style = Paint.Style.FILL
        pdfSkeletonPaint.color = bgColor
        canvas.drawRect(0f, 0f, w, h, pdfSkeletonPaint)

        val padX = w * 0.085f
        val padY = h * 0.075f
        val contentW = w - padX * 2f

        // Header block
        pdfSkeletonPaint.color = accentColor
        canvas.drawRoundRect(RectF(padX, padY, padX + contentW * 0.44f, padY + h * 0.036f), 14f, 14f, pdfSkeletonPaint)

        // Subheader bar
        pdfSkeletonPaint.color = lineColor
        canvas.drawRoundRect(RectF(padX, padY + h * 0.056f, padX + contentW * 0.72f, padY + h * 0.076f), 10f, 10f, pdfSkeletonPaint)

        // Mock figure / diagram card
        val diagramTop = padY + h * 0.115f
        val diagramBot = diagramTop + h * 0.24f
        pdfSkeletonPaint.color = boxColor
        canvas.drawRoundRect(RectF(padX, diagramTop, w - padX, diagramBot), 20f, 20f, pdfSkeletonPaint)

        // Paragraph skeleton bars
        val lineRatios = floatArrayOf(0.94f, 0.88f, 0.96f, 0.74f, 0.91f, 0.62f, 0.86f, 0.54f)
        var y = diagramBot + h * 0.048f
        val lineH = h * 0.020f
        val stepY = h * 0.042f
        pdfSkeletonPaint.color = lineColor
        for (ratio in lineRatios) {
            if (y + lineH > h - padY) break
            canvas.drawRoundRect(RectF(padX, y, padX + contentW * ratio, y + lineH), 10f, 10f, pdfSkeletonPaint)
            y += stepY
        }

        // Animated diagonal shimmer highlight across the wireframe while loading
        if (loaderPhase >= 0f) {
            val sweepX = -w * 0.35f + (w * 1.7f) * (loaderPhase % 1f)
            val sweepW = w * 0.34f
            pdfSkeletonPaint.shader = android.graphics.LinearGradient(
                sweepX,
                0f,
                sweepX + sweepW,
                h * 0.28f,
                intArrayOf(0x00FFFFFF, if (darkPdf) 0x22FFFFFF else 0x88FFFFFF.toInt(), 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, pdfSkeletonPaint)
            pdfSkeletonPaint.shader = null
        }

        // Centered status pill
        val label = "Loading PDF · Page ${page.pdfPage + 1}"
        pdfSkeletonTextPaint.textSize = (w * 0.024f).coerceIn(22f, 36f)
        pdfSkeletonTextPaint.isFakeBoldText = true
        val textW = pdfSkeletonTextPaint.measureText(label)
        val pillW = textW + 64f
        val pillH = pdfSkeletonTextPaint.textSize * 2.1f
        val pillRect = RectF((w - pillW) / 2f, h * 0.50f - pillH / 2f, (w + pillW) / 2f, h * 0.50f + pillH / 2f)

        pdfSkeletonPaint.style = Paint.Style.FILL
        pdfSkeletonPaint.color = badgeBg
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pdfSkeletonPaint)

        pdfSkeletonPaint.style = Paint.Style.STROKE
        pdfSkeletonPaint.strokeWidth = 2.5f
        pdfSkeletonPaint.color = badgeBorder
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pdfSkeletonPaint)
        pdfSkeletonPaint.style = Paint.Style.FILL

        pdfSkeletonTextPaint.color = badgeText
        val fm = pdfSkeletonTextPaint.fontMetrics
        val baseline = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, pillRect.centerX(), baseline, pdfSkeletonTextPaint)
    }

    companion object {
        fun templateLineSpacing(paper: com.pronotes.app.data.PaperStyle?, lineScale: Float = 1f): Float {
            val g = lineScale.coerceIn(0.5f, 2.5f)
            return when (paper) {
                com.pronotes.app.data.PaperStyle.RULED -> 52f * g
                com.pronotes.app.data.PaperStyle.NARROW -> 38f * g
                com.pronotes.app.data.PaperStyle.COLLEGE -> 42f * g
                com.pronotes.app.data.PaperStyle.WIDE -> 64f * g
                com.pronotes.app.data.PaperStyle.LEGAL -> 50f * g
                com.pronotes.app.data.PaperStyle.GRID -> 40f * g
                com.pronotes.app.data.PaperStyle.SMALL_GRID -> 24f * g
                com.pronotes.app.data.PaperStyle.GRAPH -> 20f * g
                com.pronotes.app.data.PaperStyle.SEYES -> 72f * g
                com.pronotes.app.data.PaperStyle.CORNELL -> 52f * g
                com.pronotes.app.data.PaperStyle.CORNELL_GRID -> 36f * g
                com.pronotes.app.data.PaperStyle.HANDWRITING -> 96f * g * 1.6f
                com.pronotes.app.data.PaperStyle.DAILY,
                com.pronotes.app.data.PaperStyle.MEETING,
                com.pronotes.app.data.PaperStyle.STUDY -> 52f * g
                com.pronotes.app.data.PaperStyle.TWO_COLUMN -> 52f * g
                else -> 48f * g
            }
        }

        fun templateFirstLineY(paper: com.pronotes.app.data.PaperStyle?, lineScale: Float = 1f): Float {
            val g = lineScale.coerceIn(0.5f, 2.5f)
            return when (paper) {
                com.pronotes.app.data.PaperStyle.RULED -> 180f
                com.pronotes.app.data.PaperStyle.NARROW -> 160f
                com.pronotes.app.data.PaperStyle.COLLEGE -> 170f
                com.pronotes.app.data.PaperStyle.WIDE -> 190f
                com.pronotes.app.data.PaperStyle.LEGAL -> 220f
                com.pronotes.app.data.PaperStyle.GRID -> 40f * g
                com.pronotes.app.data.PaperStyle.SMALL_GRID -> 24f * g
                com.pronotes.app.data.PaperStyle.GRAPH -> 20f * g
                com.pronotes.app.data.PaperStyle.SEYES -> 140f
                com.pronotes.app.data.PaperStyle.CORNELL -> 252f
                com.pronotes.app.data.PaperStyle.CORNELL_GRID -> 252f
                com.pronotes.app.data.PaperStyle.HANDWRITING -> 180f
                com.pronotes.app.data.PaperStyle.DAILY -> 470f
                com.pronotes.app.data.PaperStyle.MEETING -> 400f
                com.pronotes.app.data.PaperStyle.STUDY -> 390f
                com.pronotes.app.data.PaperStyle.TWO_COLUMN -> 160f
                else -> 64f
            }
        }

        fun snapYToPaperLine(paper: com.pronotes.app.data.PaperStyle?, lineScale: Float, pageH: Float, rawY: Float): Float {
            if (paper == null || paper == com.pronotes.app.data.PaperStyle.BLANK) return rawY
            val startY = templateFirstLineY(paper, lineScale)
            val step = templateLineSpacing(paper, lineScale)
            if (rawY < startY) return rawY
            val lineIndex = kotlin.math.round((rawY - startY) / step).toInt().coerceAtLeast(0)
            val snapped = startY + lineIndex * step
            return snapped.coerceIn(startY, (pageH - step).coerceAtLeast(startY))
        }
    }
}
