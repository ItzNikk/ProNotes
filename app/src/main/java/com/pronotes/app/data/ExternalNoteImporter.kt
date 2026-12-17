package com.pronotes.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.util.Xml
import androidx.ink.brush.InputToolType
import androidx.ink.strokes.MutableStrokeInputBatch
import com.pronotes.app.editor.Brushes
import com.pronotes.app.editor.InkCodec
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationTextMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Direct cross-app importer for ProNotes:
 * - Annotated PDFs (from Flexcil, GoodNotes, Notability, Samsung Notes, Xodo, Adobe, OneNote):
 *   extracts PDF Outlines/Bookmarks, editable Vector Ink strokes, Highlight spans, FreeText, and Sticky Notes,
 *   and strips extracted annotations from the local PDF copy so there is zero double-rendering.
 * - Flexcil archives (.flx, .flex, .flxbackup)
 * - Xournal++ / Xournal notebooks (.xopp, .xoj) — lossless editable vector strokes, highlights, text & images
 * - GoodNotes (.goodnotes), Notability (.note), Samsung Notes (.sdocx, .spd), and note backup .zip files
 */
object ExternalNoteImporter {

    private val ARCHIVE_EXTENSIONS = setOf(
        "flx", "flex", "flxbackup",
        "goodnotes",
        "xopp", "xoj",
        "note",
        "sdocx", "spd",
        "zip",
    )

    @Volatile
    private var pdfBoxReady = false

    private fun ensurePdfBox(context: Context) {
        if (!pdfBoxReady) {
            runCatching {
                PDFBoxResourceLoader.init(context.applicationContext)
                pdfBoxReady = true
            }
        }
    }

    fun isExternalNoteArchive(fileName: String, mimeType: String = ""): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext in ARCHIVE_EXTENSIONS) return true
        val mime = mimeType.lowercase(Locale.US)
        return mime.contains("flexcil") ||
            mime.contains("goodnotes") ||
            mime.contains("xournal") ||
            mime.contains("sdocx") ||
            mime == "application/zip" ||
            mime == "application/x-zip-compressed" ||
            mime == "application/gzip" ||
            mime == "application/x-gzip"
    }

    internal fun hasArchiveMagic(bytes: ByteArray): Boolean {
        if (bytes.size < 2) return false
        if (isZip(bytes) || isGzip(bytes)) return true
        // Detect ZIP local file header after a proprietary Flexcil wrapper prefix
        return containsBytes(bytes, byteArrayOf(0x50, 0x4B, 0x03, 0x04))
    }

    internal fun isPdfMagic(bytes: ByteArray): Boolean = isPdfHeader(bytes)

    internal fun isProbablyReadableTextBytes(bytes: ByteArray, decodedText: String? = null): Boolean {
        if (bytes.isEmpty()) return false
        val sampleLen = min(bytes.size, 8192)
        if (isZip(bytes) || isGzip(bytes) || isPdfHeader(bytes) || looksLikeSqlite(bytes)) return false
        // Reject PNG/JPEG/GIF/ELF/PostScript headers
        if (sampleLen >= 4 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        ) return false
        if (sampleLen >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        ) return false
        var controlCount = 0
        for (i in 0 until sampleLen) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return false
            if (b < 0x20 && b != 0x09 && b != 0x0A && b != 0x0D && b != 0x0C) {
                controlCount++
            }
        }
        if (controlCount * 40 > sampleLen) return false
        val text = decodedText ?: runCatching { bytes.copyOf(sampleLen).toString(Charsets.UTF_8) }.getOrNull() ?: return false
        if (text.isEmpty()) return false
        val replacementCount = text.count { it == '\uFFFD' }
        return replacementCount * 60 <= text.length
    }

    fun sourceAppLabel(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "flx", "flex", "flxbackup" -> "Flexcil"
            "goodnotes" -> "GoodNotes"
            "xopp", "xoj" -> "Xournal++"
            "note" -> "Notability"
            "sdocx", "spd" -> "Samsung Notes"
            else -> "External Note"
        }
    }

    data class PdfEnrichmentStats(
        val bookmarkCount: Int = 0,
        val inkCount: Int = 0,
        val highlightCount: Int = 0,
        val noteCount: Int = 0,
    )

    data class ExternalImportResult(
        val title: String,
        val pages: List<PageDoc>,
        val hasPdfBackground: Boolean,
        val sourceApp: String,
        val stats: PdfEnrichmentStats = PdfEnrichmentStats(),
    )

    /**
     * Parses PDF Bookmarks/Outlines + editable Ink, Highlight, FreeText, and Sticky Note annotations
     * directly from [pdfFile] using PDFBox, attaches them onto [pages], and removes extracted
     * interactive annotations from [pdfFile] so they render once as native editable ProNotes items.
     */
    fun enrichPdfPagesWithAnnotationsAndBookmarks(
        context: Context,
        pdfFile: File,
        pages: List<PageDoc>,
    ): Pair<List<PageDoc>, PdfEnrichmentStats> {
        if (pages.isEmpty() || !pdfFile.exists()) return pages to PdfEnrichmentStats()
        ensurePdfBox(context)

        val mutablePages = pages.toMutableList()
        var bookmarkCount = 0
        var inkCount = 0
        var highlightCount = 0
        var noteCount = 0
        var strippedAnyAnnotation = false

        runCatching {
            PDDocument.load(
                pdfFile,
                "",
                com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly(),
            ).use { doc ->
                // 1. Extract PDF Bookmarks / Outlines -> PageDoc.bookmarked & bookmarkTitle
                val outline = doc.documentCatalog?.documentOutline
                if (outline != null) {
                    val pageBookmarks = LinkedHashMap<Int, String>()
                    collectOutlineBookmarks(doc, outline.firstChild, 0, pageBookmarks)
                    for ((pdfPageIdx, bmTitle) in pageBookmarks) {
                        val targetIdx = mutablePages.indexOfFirst { it.pdfPage == pdfPageIdx }
                        if (targetIdx >= 0) {
                            val cur = mutablePages[targetIdx]
                            mutablePages[targetIdx] = cur.copy(
                                bookmarked = true,
                                bookmarkTitle = cur.bookmarkTitle.ifBlank { bmTitle },
                            )
                            bookmarkCount++
                        }
                    }
                }

                // 2. Extract editable PDF annotations (Ink, Highlight, Text, FreeText) per page
                val pdfPageCount = doc.numberOfPages
                for (i in mutablePages.indices) {
                    val pageDoc = mutablePages[i]
                    val pdfIdx = pageDoc.pdfPage
                    if (pdfIdx !in 0 until pdfPageCount) continue
                    val pdPage = doc.getPage(pdfIdx)
                    val annots = runCatching { pdPage.annotations }.getOrNull().orEmpty()
                    if (annots.isEmpty()) continue

                    val extractedItems = ArrayList<ItemDoc>()
                    val remainingAnnots = ArrayList<PDAnnotation>(annots.size)

                    for (annot in annots) {
                        val sub = annot.subtype.orEmpty()
                        when (sub) {
                            "Ink" -> {
                                val inks = extractPdfInkAnnotation(annot, pdPage, pageDoc)
                                if (inks.isNotEmpty()) {
                                    extractedItems.addAll(inks)
                                    inkCount += inks.size
                                    strippedAnyAnnotation = true
                                } else {
                                    remainingAnnots.add(annot)
                                }
                            }
                            "Highlight", "Underline", "Squiggly", "StrikeOut" -> {
                                val hls = extractPdfHighlightAnnotation(annot, pdPage, pageDoc, sub)
                                if (hls.isNotEmpty()) {
                                    extractedItems.addAll(hls)
                                    highlightCount += hls.size
                                    strippedAnyAnnotation = true
                                } else {
                                    remainingAnnots.add(annot)
                                }
                            }
                            "Text" -> {
                                val sticky = extractPdfStickyAnnotation(annot, pdPage, pageDoc)
                                if (sticky != null) {
                                    extractedItems.add(sticky)
                                    noteCount++
                                    strippedAnyAnnotation = true
                                } else {
                                    remainingAnnots.add(annot)
                                }
                            }
                            "FreeText" -> {
                                val txt = extractPdfFreeTextAnnotation(annot, pdPage, pageDoc)
                                if (txt != null) {
                                    extractedItems.add(txt)
                                    noteCount++
                                    strippedAnyAnnotation = true
                                } else {
                                    remainingAnnots.add(annot)
                                }
                            }
                            else -> remainingAnnots.add(annot)
                        }
                    }

                    if (extractedItems.isNotEmpty()) {
                        mutablePages[i] = pageDoc.copy(items = pageDoc.items + extractedItems)
                        runCatching { pdPage.annotations = remainingAnnots }
                    }
                }

                // Persist the cleaned copy of the PDF only if interactive annotations were promoted AND the saved file validates cleanly
                if (strippedAnyAnnotation && !doc.isEncrypted) {
                    val tempClean = File(pdfFile.parentFile, "${pdfFile.name}.clean.tmp")
                    runCatching {
                        doc.save(tempClean)
                        val validClean = tempClean.exists() && tempClean.length() > 128L && runCatching {
                            PdfRenderer(ParcelFileDescriptor.open(tempClean, ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
                                r.pageCount > 0
                            }
                        }.getOrDefault(false)
                        if (validClean) {
                            if (!tempClean.renameTo(pdfFile)) {
                                tempClean.copyTo(pdfFile, overwrite = true)
                                tempClean.delete()
                            }
                        } else {
                            tempClean.delete()
                        }
                    }.onFailure {
                        runCatching { tempClean.delete() }
                    }
                }
            }
        }

        return mutablePages to PdfEnrichmentStats(
            bookmarkCount = bookmarkCount,
            inkCount = inkCount,
            highlightCount = highlightCount,
            noteCount = noteCount,
        )
    }

    private fun collectOutlineBookmarks(
        doc: PDDocument,
        first: PDOutlineItem?,
        depth: Int,
        out: MutableMap<Int, String>,
    ) {
        if (first == null || depth > 6 || out.size >= 500) return
        var cur: PDOutlineItem? = first
        var guard = 0
        while (cur != null && guard++ < 500 && out.size < 500) {
            val title = cur.title?.trim().orEmpty().take(80)
            if (title.isNotEmpty()) {
                val destPage = runCatching { cur.findDestinationPage(doc) }.getOrNull()
                if (destPage != null) {
                    val pageIdx = doc.pages.indexOf(destPage)
                    if (pageIdx >= 0 && !out.containsKey(pageIdx)) {
                        out[pageIdx] = title
                    }
                }
            }
            if (cur.firstChild != null) {
                collectOutlineBookmarks(doc, cur.firstChild, depth + 1, out)
            }
            cur = cur.nextSibling
        }
    }

    /** Transforms a PDF user-space point (origin bottom-left) into ProNotes page coordinates (origin top-left). */
    private fun pdfPointToPage(
        px: Float,
        py: Float,
        pdPage: PDPage,
        pageDoc: PageDoc,
    ): Pair<Float, Float> {
        val box = pdPage.cropBox ?: pdPage.mediaBox
        val bx = box.lowerLeftX
        val by = box.lowerLeftY
        val bw = box.width.coerceAtLeast(1f)
        val bh = box.height.coerceAtLeast(1f)
        val nx = ((px - bx) / bw).coerceIn(-0.1f, 1.1f)
        val nyBottom = ((py - by) / bh).coerceIn(-0.1f, 1.1f)
        val nyTop = 1f - nyBottom
        val rot = ((pdPage.rotation % 360) + 360) % 360
        val (rx, ry) = when (rot) {
            90 -> nyTop to nx
            180 -> (1f - nx) to (1f - nyTop)
            270 -> (1f - nyTop) to (1f - nx)
            else -> nx to nyTop
        }
        return (rx * pageDoc.width) to (ry * pageDoc.height)
    }

    private fun pdColorToArgb(pdColor: PDColor?, opacity: Float, defaultColor: Int): Int {
        val comps = pdColor?.components
        val rgb = when {
            comps == null || comps.isEmpty() -> defaultColor and 0x00FFFFFF
            comps.size == 1 -> {
                val g = (comps[0].coerceIn(0f, 1f) * 255f).toInt()
                (g shl 16) or (g shl 8) or g
            }
            comps.size == 3 -> {
                val r = (comps[0].coerceIn(0f, 1f) * 255f).toInt()
                val g = (comps[1].coerceIn(0f, 1f) * 255f).toInt()
                val b = (comps[2].coerceIn(0f, 1f) * 255f).toInt()
                (r shl 16) or (g shl 8) or b
            }
            comps.size >= 4 -> {
                val c = comps[0].coerceIn(0f, 1f)
                val m = comps[1].coerceIn(0f, 1f)
                val y = comps[2].coerceIn(0f, 1f)
                val k = comps[3].coerceIn(0f, 1f)
                val r = ((1f - c) * (1f - k) * 255f).toInt().coerceIn(0, 255)
                val g = ((1f - m) * (1f - k) * 255f).toInt().coerceIn(0, 255)
                val b = ((1f - y) * (1f - k) * 255f).toInt().coerceIn(0, 255)
                (r shl 16) or (g shl 8) or b
            }
            else -> defaultColor and 0x00FFFFFF
        }
        val a = (opacity.coerceIn(0.15f, 1f) * 255f).toInt().coerceIn(0, 255)
        return (a shl 24) or rgb
    }

    private fun extractPdfInkAnnotation(
        annot: PDAnnotation,
        pdPage: PDPage,
        pageDoc: PageDoc,
    ): List<ItemDoc.Ink> {
        val dict = annot.cosObject ?: return emptyList()
        val inkListObj: COSBase = dict.getDictionaryObject(COSName.getPDFName("InkList")) ?: return emptyList()
        val inkList = inkListObj as? COSArray ?: return emptyList()

        val box = pdPage.cropBox ?: pdPage.mediaBox
        val scale = (pageDoc.width / box.width.coerceAtLeast(1f)).coerceIn(0.5f, 6f)
        val rawOpacity = (dict.getFloat(COSName.getPDFName("CA"), 1f)).let { if (it.isFinite() && it > 0f) it else 1f }
        val bsDict = dict.getDictionaryObject(COSName.getPDFName("BS")) as? COSDictionary
        val rawWidth = bsDict?.getFloat(COSName.getPDFName("W"), 2f)?.takeIf { it.isFinite() && it > 0f } ?: 2f
        val isHighlighter = rawOpacity < 0.72f && rawWidth >= 5f
        val strokeSize = (rawWidth * scale).coerceIn(if (isHighlighter) 10f else 1.5f, if (isHighlighter) 64f else 28f)
        val argb = pdColorToArgb(
            annot.color,
            if (isHighlighter) 1f else rawOpacity,
            if (isHighlighter) 0xFFFFEA61.toInt() else 0xFF1A1E2E.toInt(),
        )
        val family = if (isHighlighter) Brushes.HIGHLIGHTER else Brushes.PEN

        val out = ArrayList<ItemDoc.Ink>()
        for (i in 0 until inkList.size()) {
            val poly = inkList.getObject(i) as? COSArray ?: continue
            if (poly.size() < 4) continue
            val pts = ArrayList<Pair<Float, Float>>(poly.size() / 2)
            var j = 0
            while (j + 1 < poly.size()) {
                val xNum = poly.getObject(j) as? COSNumber
                val yNum = poly.getObject(j + 1) as? COSNumber
                if (xNum != null && yNum != null) {
                    pts.add(pdfPointToPage(xNum.floatValue(), yNum.floatValue(), pdPage, pageDoc))
                }
                j += 2
            }
            encodePolylineToInkDoc(pts, family, argb, strokeSize)?.let { out.add(it) }
        }
        return out
    }

    private fun extractPdfHighlightAnnotation(
        annot: PDAnnotation,
        pdPage: PDPage,
        pageDoc: PageDoc,
        subtype: String,
    ): List<ItemDoc.Ink> {
        val markup = annot as? PDAnnotationTextMarkup
        val quads = markup?.quadPoints
        val argb = pdColorToArgb(annot.color, 1f, 0xFFFFEA61.toInt())
        val isUnderline = subtype == "Underline" || subtype == "Squiggly"
        val isStrike = subtype == "StrikeOut"
        val family = if (isUnderline || isStrike) Brushes.PEN else Brushes.HIGHLIGHTER
        val out = ArrayList<ItemDoc.Ink>()

        if (quads != null && quads.size >= 8) {
            var q = 0
            while (q + 7 < quads.size) {
                val p1 = pdfPointToPage(quads[q], quads[q + 1], pdPage, pageDoc)
                val p2 = pdfPointToPage(quads[q + 2], quads[q + 3], pdPage, pageDoc)
                val p3 = pdfPointToPage(quads[q + 4], quads[q + 5], pdPage, pageDoc)
                val p4 = pdfPointToPage(quads[q + 6], quads[q + 7], pdPage, pageDoc)
                val minX = min(min(p1.first, p2.first), min(p3.first, p4.first))
                val maxX = max(max(p1.first, p2.first), max(p3.first, p4.first))
                val minY = min(min(p1.second, p2.second), min(p3.second, p4.second))
                val maxY = max(max(p1.second, p2.second), max(p3.second, p4.second))
                val spanH = (maxY - minY).coerceAtLeast(8f)
                val y = when {
                    isUnderline -> maxY - 2f
                    isStrike -> (minY + maxY) * 0.5f
                    else -> (minY + maxY) * 0.5f
                }
                val size = if (isUnderline || isStrike) 3.2f else (spanH * 0.88f).coerceIn(14f, 48f)
                if (maxX - minX >= 4f) {
                    encodePolylineToInkDoc(listOf(minX to y, maxX to y), family, argb, size)?.let { out.add(it) }
                }
                q += 8
            }
        } else {
            val r = annot.rectangle ?: return emptyList()
            val tl = pdfPointToPage(r.lowerLeftX, r.upperRightY, pdPage, pageDoc)
            val br = pdfPointToPage(r.upperRightX, r.lowerLeftY, pdPage, pageDoc)
            val minX = min(tl.first, br.first)
            val maxX = max(tl.first, br.first)
            val midY = (tl.second + br.second) * 0.5f
            val spanH = abs(br.second - tl.second).coerceAtLeast(10f)
            val size = if (isUnderline || isStrike) 3.2f else (spanH * 0.88f).coerceIn(14f, 48f)
            if (maxX - minX >= 4f) {
                encodePolylineToInkDoc(listOf(minX to midY, maxX to midY), family, argb, size)?.let { out.add(it) }
            }
        }
        return out
    }

    private fun extractPdfStickyAnnotation(
        annot: PDAnnotation,
        pdPage: PDPage,
        pageDoc: PageDoc,
    ): ItemDoc.Sticky? {
        val text = annot.contents?.trim().orEmpty()
        if (text.isEmpty()) return null
        val r = annot.rectangle ?: return null
        val pos = pdfPointToPage(r.lowerLeftX, r.upperRightY, pdPage, pageDoc)
        val w = 260f.coerceAtMost(pageDoc.width - 48f)
        val h = 180f.coerceAtMost(pageDoc.height - 48f)
        val x = pos.first.coerceIn(24f, (pageDoc.width - w - 24f).coerceAtLeast(24f))
        val y = pos.second.coerceIn(24f, (pageDoc.height - h - 24f).coerceAtLeast(24f))
        val color = pdColorToArgb(annot.color, 1f, 0xFFFFF0A6.toInt())
        return ItemDoc.Sticky(
            x = x,
            y = y,
            w = w,
            h = h,
            color = color,
            text = text,
            collapsed = true,
            title = "Imported Note",
        )
    }

    private fun extractPdfFreeTextAnnotation(
        annot: PDAnnotation,
        pdPage: PDPage,
        pageDoc: PageDoc,
    ): ItemDoc.Text? {
        val text = annot.contents?.trim().orEmpty()
        if (text.isEmpty()) return null
        val r = annot.rectangle ?: return null
        val tl = pdfPointToPage(r.lowerLeftX, r.upperRightY, pdPage, pageDoc)
        val color = pdColorToArgb(annot.color, 1f, 0xFF1A1E2E.toInt())
        return ItemDoc.Text(
            text = text,
            x = tl.first.coerceIn(20f, (pageDoc.width - 120f).coerceAtLeast(20f)),
            y = tl.second.coerceIn(20f, (pageDoc.height - 48f).coerceAtLeast(20f)),
            size = 24f,
            color = color,
            font = "SANS",
        )
    }

    private const val STREAM_BUF_SIZE = 64 * 1024
    private const val MAX_JSON_ENTRY_BYTES = 12 * 1024 * 1024L
    private const val MAX_SQLITE_ENTRY_BYTES = 32 * 1024 * 1024L
    private const val MAX_IMAGE_ENTRY_BYTES = 20 * 1024 * 1024L
    private const val MAX_IMAGE_PAGES = 160
    private const val MAX_NESTED_DEPTH = 2

    /**
     * Imports external note-app archives (.flx, .flex, .flxbackup, .goodnotes, .xopp, .xoj, .note, .sdocx, .zip)
     * directly into editable ProNotes pages using disk-backed streaming (supports 1.7GB+ Flexcil archives
     * with minimal heap usage), preserving embedded PDFs, handwriting/ink strokes, highlights, text notes,
     * images, and bookmarks wherever present.
     */
    fun importExternalArchive(
        context: Context,
        uri: Uri,
        displayName: String,
        targetPdfFile: File,
        saveAssetBytes: (ByteArray, String) -> String?,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
    ): ExternalImportResult {
        val title = displayName.substringBeforeLast('.').ifBlank { "Imported Notebook" }
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        val sourceApp = sourceAppLabel(displayName)
        onProgress?.invoke(title, 0, 1)

        val safeExt = ext.filter { it.isLetterOrDigit() }.ifBlank { "bin" }.take(12)
        val stagedFile = File.createTempFile("ext_import_", ".$safeExt", context.cacheDir)
        try {
            (context.contentResolver.openInputStream(uri) ?: error("Could not open $displayName")).use { input ->
                BufferedOutputStream(FileOutputStream(stagedFile), STREAM_BUF_SIZE).use { out ->
                    input.copyTo(out, STREAM_BUF_SIZE)
                    out.flush()
                }
            }
            if (!stagedFile.exists() || stagedFile.length() == 0L) {
                error("Could not read $displayName")
            }
            return importExternalArchiveFile(
                context = context,
                archiveFile = stagedFile,
                title = title,
                ext = ext,
                sourceApp = sourceApp,
                targetPdfFile = targetPdfFile,
                saveAssetBytes = saveAssetBytes,
                onProgress = onProgress,
                depth = 0,
            )
        } finally {
            runCatching { stagedFile.delete() }
        }
    }

    internal fun importExternalArchiveFile(
        context: Context,
        archiveFile: File,
        title: String,
        ext: String,
        sourceApp: String,
        targetPdfFile: File,
        saveAssetBytes: (ByteArray, String) -> String?,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
        depth: Int = 0,
    ): ExternalImportResult {
        val header = readHeaderBytes(archiveFile, 16)

        // 1. Xournal++ / Xournal (.xopp, .xoj) — GZIP or plain XML (streamed from disk)
        if (ext == "xopp" || ext == "xoj" || isGzip(header)) {
            val parsed = runCatching {
                BufferedInputStream(FileInputStream(archiveFile), STREAM_BUF_SIZE).use { bis ->
                    val stream: InputStream = if (isGzip(header)) GZIPInputStream(bis, STREAM_BUF_SIZE) else bis
                    parseXournalXmlStream(stream, saveAssetBytes)
                }
            }.getOrNull()
            if (parsed != null && parsed.pages.isNotEmpty()) {
                return parsed.copy(title = title, sourceApp = "Xournal++")
            }
        }

        // 2. Direct PDF disguised under another extension
        if (isPdfHeader(header)) {
            streamCopyFileAtomic(archiveFile, targetPdfFile)
            val (pdfPages, stats) = loadAndEnrichPdfFile(context, targetPdfFile, title, onProgress)
            return ExternalImportResult(
                title = title,
                pages = pdfPages,
                hasPdfBackground = true,
                sourceApp = sourceApp,
                stats = stats,
            )
        }

        // 3. ZIP-based note archives: Flexcil (.flx/.flex/.flxbackup), GoodNotes (.goodnotes),
        //    Notability (.note), Samsung Notes (.sdocx/.spd), or generic note .zip
        if (isZip(header)) {
            val zipRes = runCatching {
                importZipFileNoteArchive(
                    context = context,
                    archiveFile = archiveFile,
                    title = title,
                    sourceApp = sourceApp,
                    targetPdfFile = targetPdfFile,
                    saveAssetBytes = saveAssetBytes,
                    onProgress = onProgress,
                    depth = depth,
                )
            }.getOrNull()
            if (zipRes != null) return zipRes
        }

        // 4. Flexcil / proprietary binary wrapper with a leading header before an embedded ZIP or PDF stream
        val zipOffset = findMagicOffset(archiveFile, byteArrayOf(0x50, 0x4B, 0x03, 0x04), maxScanBytes = 512 * 1024L)
        if (zipOffset > 0L) {
            val slicedZip = File.createTempFile("ext_zipslice_", ".zip", context.cacheDir)
            try {
                copyFromOffset(archiveFile, zipOffset, slicedZip)
                val zipRes = runCatching {
                    importZipFileNoteArchive(
                        context = context,
                        archiveFile = slicedZip,
                        title = title,
                        sourceApp = sourceApp,
                        targetPdfFile = targetPdfFile,
                        saveAssetBytes = saveAssetBytes,
                        onProgress = onProgress,
                        depth = depth,
                    )
                }.getOrNull()
                if (zipRes != null) return zipRes
            } finally {
                runCatching { slicedZip.delete() }
            }
        }

        val pdfOffset = findMagicOffset(archiveFile, "%PDF-".toByteArray(Charsets.US_ASCII), maxScanBytes = 2L * 1024L * 1024L)
        if (pdfOffset >= 0L) {
            val slicedPdf = File.createTempFile("ext_pdfslice_", ".pdf", context.cacheDir)
            try {
                copyFromOffset(archiveFile, pdfOffset, slicedPdf)
                streamCopyFileAtomic(slicedPdf, targetPdfFile)
                val loaded = runCatching { loadAndEnrichPdfFile(context, targetPdfFile, title, onProgress) }.getOrNull()
                if (loaded != null && loaded.first.isNotEmpty()) {
                    return ExternalImportResult(
                        title = title,
                        pages = loaded.first,
                        hasPdfBackground = true,
                        sourceApp = sourceApp,
                        stats = loaded.second,
                    )
                }
            } finally {
                runCatching { slicedPdf.delete() }
            }
        }

        // Fallback for genuine small plain-text/JSON files only — never dump binary bytes into notebook pages!
        val sampleBytes = readHeaderBytes(archiveFile, 8192)
        val canReadAsPlainText = archiveFile.length() <= 256 * 1024L &&
            !hasArchiveMagic(sampleBytes) &&
            isProbablyReadableTextBytes(sampleBytes)
        val text = if (canReadAsPlainText) {
            val fullBytes = runCatching { archiveFile.readBytes() }.getOrNull()
            val decoded = fullBytes?.let { runCatching { it.toString(Charsets.UTF_8) }.getOrNull() }
            if (fullBytes != null && decoded != null && isProbablyReadableTextBytes(fullBytes, decoded)) {
                decoded
            } else ""
        } else ""
        if (text.isBlank()) {
            error("Archive contains no readable PDFs or notes")
        }
        val fallbackPage = PageDoc(
            id = UUID.randomUUID().toString(),
            width = PageSize.WIDTH,
            height = PageSize.HEIGHT,
            paper = PaperStyle.RULED,
            items = listOf(ItemDoc.Text(text.take(4000), 64f, 84f, 24f, 0xFF1A1E2E.toInt())),
        )
        return ExternalImportResult(title, listOf(fallbackPage), hasPdfBackground = false, sourceApp = sourceApp)
    }

    private fun readHeaderBytes(file: File, count: Int): ByteArray {
        val buf = ByteArray(count)
        val n = runCatching { FileInputStream(file).use { it.read(buf) } }.getOrDefault(0).coerceAtLeast(0)
        return if (n == count) buf else buf.copyOf(n)
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun isGzip(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()

    private fun isPdfHeader(bytes: ByteArray): Boolean =
        bytes.size >= 5 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()

    private fun findMagicOffset(file: File, magic: ByteArray, maxScanBytes: Long): Long {
        if (magic.isEmpty() || !file.exists()) return -1L
        val buf = ByteArray(STREAM_BUF_SIZE)
        var filePos = 0L
        var carry = 0
        FileInputStream(file).use { fis ->
            while (filePos < maxScanBytes) {
                val read = fis.read(buf, carry, buf.size - carry)
                if (read <= 0) break
                val total = carry + read
                val limit = total - magic.size
                for (i in 0..limit) {
                    var match = true
                    for (j in magic.indices) {
                        if (buf[i + j] != magic[j]) {
                            match = false
                            break
                        }
                    }
                    if (match) return filePos - carry + i
                }
                filePos += read
                carry = (magic.size - 1).coerceAtMost(total)
                if (carry > 0) System.arraycopy(buf, total - carry, buf, 0, carry)
            }
        }
        return -1L
    }

    private fun copyFromOffset(source: File, offset: Long, target: File) {
        FileInputStream(source).use { fis ->
            var remaining = offset
            while (remaining > 0L) {
                val skipped = fis.skip(remaining)
                if (skipped <= 0L) break
                remaining -= skipped
            }
            BufferedOutputStream(FileOutputStream(target), STREAM_BUF_SIZE).use { out ->
                fis.copyTo(out, STREAM_BUF_SIZE)
                out.flush()
            }
        }
    }

    private fun streamCopyFileAtomic(source: File, target: File) {
        AtomicFiles.writeBytesAtomic(target) { out ->
            BufferedInputStream(FileInputStream(source), STREAM_BUF_SIZE).use { bis ->
                bis.copyTo(out, STREAM_BUF_SIZE)
            }
        }
    }

    /**
     * Ensures [pdfFile] begins cleanly at `%PDF-` (stripping any leading Flexcil/app wrapper bytes),
     * opens it via Android [PdfRenderer] — or repairs owner-locked/non-standard PDFs via PDFBox —
     * and enriches pages with native bookmarks & editable annotations.
     */
    internal fun loadAndEnrichPdfFile(
        context: Context,
        pdfFile: File,
        title: String,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)?,
        fastLargeImport: Boolean = false,
    ): Pair<List<PageDoc>, PdfEnrichmentStats> {
        if (!pdfFile.exists() || pdfFile.length() < 32L) error("Extracted PDF is empty")

        // 1. Strip any leading non-PDF wrapper bytes before %PDF- (some Flexcil exports prepend a header)
        val hdr = readHeaderBytes(pdfFile, 8)
        if (!isPdfHeader(hdr)) {
            val offset = findMagicOffset(pdfFile, "%PDF-".toByteArray(Charsets.US_ASCII), maxScanBytes = 64 * 1024L)
            if (offset > 0L) {
                val trimmed = File(pdfFile.parentFile ?: context.cacheDir, "${pdfFile.name}.trim.tmp")
                try {
                    copyFromOffset(pdfFile, offset, trimmed)
                    streamCopyFileAtomic(trimmed, pdfFile)
                } finally {
                    runCatching { trimmed.delete() }
                }
            }
        }

        fun pageGeometry(doc: PDDocument, count: Int): List<PageDoc> {
            val extracted = ArrayList<PageDoc>(count)
            for ((i, pdPage) in doc.pages.withIndex()) {
                if (i % 100 == 0) onProgress?.invoke(title, i, count)
                val box = pdPage.cropBox ?: pdPage.mediaBox
                val rot = ((pdPage.rotation % 360) + 360) % 360
                val rawW = (if (rot == 90 || rot == 270) box.height else box.width).coerceAtLeast(72f)
                val rawH = (if (rot == 90 || rot == 270) box.width else box.height).coerceAtLeast(72f)
                val k = (PageSize.WIDTH / minOf(rawW, rawH)).coerceIn(1f, 4f)
                extracted += PageDoc(UUID.randomUUID().toString(), rawW * k, rawH * k, PaperStyle.BLANK, pdfPage = i)
            }
            onProgress?.invoke(title, extracted.size, count)
            return extracted
        }

        fun readPagesViaPdfRenderer(file: File): List<PageDoc> {
            val pages = ArrayList<PageDoc>()
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
                val total = r.pageCount.coerceAtLeast(1)
                onProgress?.invoke(title, 0, total)
                // Read the page tree once. Opening thousands of native pages can parse
                // every content stream before the first page becomes visible.
                if (fastLargeImport && total >= Repository.LARGE_PDF_PAGES) {
                    val geometry = try {
                        ensurePdfBox(context)
                        PDDocument.load(file, "", com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                            pageGeometry(doc, total)
                        }
                    } catch (_: Exception) { null }
                    if (geometry?.size == total && geometry.all { it.width.isFinite() && it.height.isFinite() }) {
                        return geometry
                    }
                }
                val step = maxOf(total / 100, if (total > 24) 8 else 4)
                for (i in 0 until r.pageCount) {
                    r.openPage(i).use { p ->
                        val k = (PageSize.WIDTH / minOf(p.width, p.height).toFloat()).coerceIn(1f, 4f)
                        pages += PageDoc(UUID.randomUUID().toString(), p.width * k, p.height * k, PaperStyle.BLANK, pdfPage = i)
                    }
                    if ((i + 1) % step == 0 || i == r.pageCount - 1) {
                        onProgress?.invoke(title, i + 1, total)
                    }
                }
            }
            return pages
        }

        var pages = runCatching { readPagesViaPdfRenderer(pdfFile) }.getOrNull().orEmpty()

        // 2. If Android PdfRenderer rejected the PDF (e.g. owner-password restriction or Flexcil xref quirk),
        //    repair & normalize with PDFBox so PdfRenderer (or PdfPages' PDFBox fallback) loads it reliably.
        if (pages.isEmpty()) {
            ensurePdfBox(context)
            val repairedTmp = File(pdfFile.parentFile ?: context.cacheDir, "${pdfFile.name}.repair.tmp")
            var pdfBoxPages: List<PageDoc> = emptyList()
            try {
                PDDocument.load(
                    pdfFile,
                    "",
                    com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly(),
                ).use { doc ->
                    val count = doc.numberOfPages
                    if (count > 0) {
                        onProgress?.invoke(title, 0, count)
                        val extracted = pageGeometry(doc, count)
                        pdfBoxPages = extracted
                        if (doc.isEncrypted) {
                            runCatching { doc.setAllSecurityToBeRemoved(true) }
                        }
                        runCatching {
                            doc.save(repairedTmp)
                            if (repairedTmp.exists() && repairedTmp.length() > 128L) {
                                val reopened = runCatching { readPagesViaPdfRenderer(repairedTmp) }.getOrNull().orEmpty()
                                if (reopened.isNotEmpty()) {
                                    streamCopyFileAtomic(repairedTmp, pdfFile)
                                    pages = reopened
                                }
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Keep pdfBoxPages if populated, otherwise propagate error below
            } finally {
                runCatching { repairedTmp.delete() }
            }
            if (pages.isEmpty() && pdfBoxPages.isNotEmpty()) {
                pages = pdfBoxPages
            }
        }

        if (pages.isEmpty()) error("PDF has no readable pages")
        // Preserve the source PDF byte-for-byte instead of parsing and rewriting it again.
        if (fastLargeImport && pages.size >= Repository.LARGE_PDF_PAGES) return pages to PdfEnrichmentStats()
        return enrichPdfPagesWithAnnotationsAndBookmarks(context, pdfFile, pages)
    }

    data class ArchiveDocumentEntry(
        val title: String,
        val folderPath: List<String>,
        val pages: List<PageDoc>,
        val hasPdfBackground: Boolean,
        val sourceApp: String,
        val stats: PdfEnrichmentStats = PdfEnrichmentStats(),
    )

    data class MultiArchiveImportSummary(
        val importedCount: Int,
        val skippedCount: Int,
        val archiveTitle: String,
    )

    internal data class ArchiveHierarchyMetadata(
        val foldersById: MutableMap<String, FolderMetaRecord> = LinkedHashMap(),
        val docsByKey: MutableMap<String, DocMetaRecord> = LinkedHashMap(),
    ) {
        data class FolderMetaRecord(val id: String, val name: String, val parentId: String?)
        data class DocMetaRecord(val title: String, val folderId: String?, val folderPath: List<String> = emptyList())

        fun resolveFolderPath(folderId: String?): List<String> {
            if (folderId.isNullOrBlank()) return emptyList()
            val chain = ArrayList<String>()
            val seen = HashSet<String>()
            var cur: String? = folderId.trim()
            while (!cur.isNullOrBlank() && seen.add(cur.lowercase(Locale.US)) && chain.size < 12) {
                val rec = foldersById[cur] ?: foldersById[cur.lowercase(Locale.US)] ?: break
                val cleanName = rec.name.trim()
                if (cleanName.isNotEmpty() && !isNoiseFolderSegment(cleanName) && !looksLikeUuid(cleanName)) {
                    chain.add(cleanName)
                }
                cur = rec.parentId
            }
            chain.reverse()
            return chain
        }

        fun findDoc(vararg candidateKeys: String): DocMetaRecord? {
            for (raw in candidateKeys) {
                val k = raw.trim()
                if (k.isEmpty()) continue
                docsByKey[k]?.let { return it }
                docsByKey[k.lowercase(Locale.US)]?.let { return it }
                val stem = k.substringAfterLast('/').substringBeforeLast('.').trim()
                if (stem.isNotEmpty()) {
                    docsByKey[stem]?.let { return it }
                    docsByKey[stem.lowercase(Locale.US)]?.let { return it }
                }
            }
            return null
        }

        fun mergeFrom(other: ArchiveHierarchyMetadata) {
            other.foldersById.forEach { (k, v) -> foldersById.putIfAbsent(k, v) }
            other.docsByKey.forEach { (k, v) -> docsByKey.putIfAbsent(k, v) }
        }
    }

    /**
     * Multi-document, folder-preserving archive importer for Flexcil (.flex / .flx / .flxbackup),
     * GoodNotes, Notability, and backup .zip files.
     *
     * Discovers EVERY embedded PDF and EVERY nested .flex/.flx/.zip archive recursively,
     * reconstructs folder trees and human-readable titles from Flexcil SQLite/JSON metadata
     * and ZIP directory paths, and streams each PDF directly to disk one at a time.
     */
    fun importExternalArchiveMulti(
        context: Context,
        uri: Uri,
        displayName: String,
        createPdfTarget: () -> Pair<String, File>,
        saveAssetBytes: (noteId: String, bytes: ByteArray, ext: String) -> String?,
        onDocumentReady: (noteId: String, doc: ArchiveDocumentEntry) -> Unit,
        onProgress: ((title: String, item: Int, total: Int) -> Unit)? = null,
    ): MultiArchiveImportSummary {
        val archiveTitle = displayName.substringBeforeLast('.').ifBlank { "Imported Archive" }
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        val sourceApp = sourceAppLabel(displayName)
        onProgress?.invoke(archiveTitle, 0, 1)

        val safeExt = ext.filter { it.isLetterOrDigit() }.ifBlank { "bin" }.take(12)
        val stagedFile = File.createTempFile("ext_multi_", ".$safeExt", context.cacheDir)
        try {
            (context.contentResolver.openInputStream(uri) ?: error("Could not open $displayName")).use { input ->
                BufferedOutputStream(FileOutputStream(stagedFile), STREAM_BUF_SIZE).use { out ->
                    input.copyTo(out, STREAM_BUF_SIZE)
                    out.flush()
                }
            }
            if (!stagedFile.exists() || stagedFile.length() == 0L) {
                error("Could not read $displayName")
            }
            return importExternalArchiveFileMulti(
                context = context,
                archiveFile = stagedFile,
                archiveTitle = archiveTitle,
                ext = ext,
                sourceApp = sourceApp,
                parentFolderPath = emptyList(),
                createPdfTarget = createPdfTarget,
                saveAssetBytes = saveAssetBytes,
                onDocumentReady = onDocumentReady,
                onProgress = onProgress,
                depth = 0,
            )
        } finally {
            runCatching { stagedFile.delete() }
        }
    }

    internal fun importExternalArchiveFileMulti(
        context: Context,
        archiveFile: File,
        archiveTitle: String,
        ext: String,
        sourceApp: String,
        parentFolderPath: List<String>,
        createPdfTarget: () -> Pair<String, File>,
        saveAssetBytes: (noteId: String, bytes: ByteArray, ext: String) -> String?,
        onDocumentReady: (noteId: String, doc: ArchiveDocumentEntry) -> Unit,
        onProgress: ((title: String, item: Int, total: Int) -> Unit)? = null,
        depth: Int = 0,
    ): MultiArchiveImportSummary {
        val header = readHeaderBytes(archiveFile, 16)

        // Single-file non-ZIP formats (.xopp/.xoj or raw disguised PDF) -> delegate to single-note importer
        if (ext == "xopp" || ext == "xoj" || isGzip(header) || isPdfHeader(header)) {
            val (noteId, targetPdf) = createPdfTarget()
            val single = importExternalArchiveFile(
                context = context,
                archiveFile = archiveFile,
                title = archiveTitle,
                ext = ext,
                sourceApp = sourceApp,
                targetPdfFile = targetPdf,
                saveAssetBytes = { bytes, aExt -> saveAssetBytes(noteId, bytes, aExt) },
                onProgress = onProgress,
                depth = depth,
            )
            onDocumentReady(
                noteId,
                ArchiveDocumentEntry(
                    title = single.title,
                    folderPath = parentFolderPath,
                    pages = single.pages,
                    hasPdfBackground = single.hasPdfBackground,
                    sourceApp = single.sourceApp,
                    stats = single.stats,
                ),
            )
            return MultiArchiveImportSummary(importedCount = 1, skippedCount = 0, archiveTitle = archiveTitle)
        }

        // Locate ZIP container (directly at offset 0 or after a binary Flexcil header prefix)
        var slicedZip: File? = null
        val zipFileToRead: File? = when {
            isZip(header) -> archiveFile
            else -> {
                val zipOffset = findMagicOffset(archiveFile, byteArrayOf(0x50, 0x4B, 0x03, 0x04), maxScanBytes = 512 * 1024L)
                if (zipOffset > 0L) {
                    val tmp = File.createTempFile("ext_mzip_", ".zip", context.cacheDir)
                    copyFromOffset(archiveFile, zipOffset, tmp)
                    slicedZip = tmp
                    tmp
                } else null
            }
        }

        if (zipFileToRead != null) {
            try {
                val multi = runCatching {
                    importZipFileArchiveMulti(
                        context = context,
                        zipArchiveFile = zipFileToRead,
                        archiveTitle = archiveTitle,
                        sourceApp = sourceApp,
                        parentFolderPath = parentFolderPath,
                        createPdfTarget = createPdfTarget,
                        saveAssetBytes = saveAssetBytes,
                        onDocumentReady = onDocumentReady,
                        onProgress = onProgress,
                        depth = depth,
                    )
                }.getOrNull()
                if (multi != null && multi.importedCount > 0) {
                    return multi
                }
            } finally {
                runCatching { slicedZip?.delete() }
            }
        }

        // Fallback to single-archive importer (embedded raw PDF slice, images, or text fallback)
        val (noteId, targetPdf) = createPdfTarget()
        val fallback = importExternalArchiveFile(
            context = context,
            archiveFile = archiveFile,
            title = archiveTitle,
            ext = ext,
            sourceApp = sourceApp,
            targetPdfFile = targetPdf,
            saveAssetBytes = { bytes, aExt -> saveAssetBytes(noteId, bytes, aExt) },
            onProgress = onProgress,
            depth = depth,
        )
        onDocumentReady(
            noteId,
            ArchiveDocumentEntry(
                title = fallback.title,
                folderPath = parentFolderPath,
                pages = fallback.pages,
                hasPdfBackground = fallback.hasPdfBackground,
                sourceApp = fallback.sourceApp,
                stats = fallback.stats,
            ),
        )
        return MultiArchiveImportSummary(importedCount = 1, skippedCount = 0, archiveTitle = archiveTitle)
    }

    private fun importZipFileArchiveMulti(
        context: Context,
        zipArchiveFile: File,
        archiveTitle: String,
        sourceApp: String,
        parentFolderPath: List<String>,
        createPdfTarget: () -> Pair<String, File>,
        saveAssetBytes: (noteId: String, bytes: ByteArray, ext: String) -> String?,
        onDocumentReady: (noteId: String, doc: ArchiveDocumentEntry) -> Unit,
        onProgress: ((title: String, item: Int, total: Int) -> Unit)?,
        depth: Int,
    ): MultiArchiveImportSummary {
        ZipFile(zipArchiveFile).use { zip ->
            val allEntries = ArrayList<ZipEntry>()
            val enumeration = zip.entries()
            while (enumeration.hasMoreElements()) {
                val entry = enumeration.nextElement()
                val safeName = entry.name.replace('\\', '/')
                if (!entry.isDirectory && !safeName.contains("..") && !safeName.startsWith("__MACOSX/")) {
                    allEntries += entry
                }
            }
            if (allEntries.isEmpty()) {
                return MultiArchiveImportSummary(0, 0, archiveTitle)
            }

            fun peekEntryBytes(entry: ZipEntry, maxBytes: Int): ByteArray = runCatching {
                zip.getInputStream(entry).use { ins ->
                    val buf = ByteArray(maxBytes)
                    var total = 0
                    while (total < maxBytes) {
                        val n = ins.read(buf, total, maxBytes - total)
                        if (n <= 0) break
                        total += n
                    }
                    if (total == maxBytes) buf else buf.copyOf(total)
                }
            }.getOrDefault(ByteArray(0))

            fun readEntryBytesCapped(entry: ZipEntry, maxBytes: Long): ByteArray? {
                if (entry.size > maxBytes) return null
                return runCatching {
                    zip.getInputStream(entry).use { ins ->
                        val baos = ByteArrayOutputStream(entry.size.coerceIn(1024L, 256 * 1024L).toInt())
                        val buf = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val r = ins.read(buf)
                            if (r <= 0) break
                            total += r
                            if (total > maxBytes) return@use null
                            baos.write(buf, 0, r)
                        }
                        baos.toByteArray()
                    }
                }.getOrNull()
            }

            // 1. Parse folder & document metadata from SQLite databases & JSON manifests inside the archive
            val hierarchy = ArchiveHierarchyMetadata()
            val jsonEntries = ArrayList<ZipEntry>()
            val sqliteEntries = ArrayList<ZipEntry>()
            var metaJsonParsed = 0L

            for (entry in allEntries) {
                val norm = entry.name.replace('\\', '/')
                val low = norm.lowercase(Locale.US)
                when {
                    low.endsWith(".sqlite") || low.endsWith(".sqlite3") || low.endsWith(".db") || low.endsWith(".realm") -> {
                        if (entry.size <= MAX_SQLITE_ENTRY_BYTES) {
                            sqliteEntries += entry
                            extractArchiveHierarchyFromSqlite(context, zip, entry, hierarchy)
                        }
                    }
                    low.endsWith(".json") || low.endsWith(".iteminfo") -> {
                        if (low.endsWith(".json")) jsonEntries += entry
                        if (metaJsonParsed < 24 * 1024 * 1024L && entry.size <= MAX_JSON_ENTRY_BYTES) {
                            val hdr = if (low.endsWith(".iteminfo")) peekEntryBytes(entry, 16) else null
                            if (hdr == null || looksLikeJson(hdr)) {
                                val bytes = readEntryBytesCapped(entry, MAX_JSON_ENTRY_BYTES)
                                if (bytes != null) {
                                    metaJsonParsed += bytes.size
                                    val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull()
                                    if (!text.isNullOrBlank()) {
                                        extractArchiveHierarchyFromJson(text, norm, hierarchy)
                                    }
                                }
                            }
                        }
                    }
                    !low.substringAfterLast('/').contains('.') && (entry.size == -1L || entry.size in 16L..MAX_SQLITE_ENTRY_BYTES) -> {
                        val hdr = peekEntryBytes(entry, 16)
                        if (looksLikeSqlite(hdr)) {
                            sqliteEntries += entry
                            extractArchiveHierarchyFromSqlite(context, zip, entry, hierarchy)
                        } else if (looksLikeJson(hdr) && metaJsonParsed < 24 * 1024 * 1024L && entry.size <= MAX_JSON_ENTRY_BYTES) {
                            jsonEntries += entry
                            val bytes = readEntryBytesCapped(entry, MAX_JSON_ENTRY_BYTES)
                            if (bytes != null) {
                                metaJsonParsed += bytes.size
                                val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull()
                                if (!text.isNullOrBlank()) {
                                    extractArchiveHierarchyFromJson(text, norm, hierarchy)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Discover ALL PDF entries and ALL nested note archives (.flex/.flx/.flxbackup/.zip)
            val pdfMagic = "%PDF-".toByteArray(Charsets.US_ASCII)
            val pdfEntries = ArrayList<ZipEntry>()
            val nestedArchiveEntries = ArrayList<ZipEntry>()

            for (entry in allEntries) {
                val norm = entry.name.replace('\\', '/')
                val low = norm.lowercase(Locale.US)
                val baseName = low.substringAfterLast('/')
                if (baseName.startsWith("._") || baseName == ".ds_store") continue

                val isNestedExt = low.endsWith(".flex") || low.endsWith(".flx") || low.endsWith(".flxbackup") ||
                    low.endsWith(".goodnotes") || low.endsWith(".note") || low.endsWith(".zip")
                if (isNestedExt && entry.size !in 0L..64L) {
                    nestedArchiveEntries += entry
                    continue
                }

                if (low.endsWith(".pdf")) {
                    if (entry.size !in 0L..64L) pdfEntries += entry
                    continue
                }

                // Skip known non-PDF/non-archive extensions before peeking
                val skipPeek = low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") ||
                    low.endsWith(".webp") || low.endsWith(".gif") || low.endsWith(".json") ||
                    low.endsWith(".iteminfo") || low.endsWith(".xml") || low.endsWith(".plist") ||
                    low.endsWith(".sqlite") || low.endsWith(".sqlite3") || low.endsWith(".db") ||
                    low.endsWith(".txt") || low.endsWith(".mp3") || low.endsWith(".m4a") ||
                    low.endsWith(".wav") || low.endsWith(".ttf") || low.endsWith(".otf") ||
                    low.endsWith(".css") || low.endsWith(".html") || low.endsWith(".svg") ||
                    low.endsWith(".docx") || low.endsWith(".pptx") || low.endsWith(".xlsx") ||
                    low.endsWith(".epub")
                if (skipPeek || entry.size in 0L..256L) continue

                val probe = peekEntryBytes(entry, 1024)
                if (containsBytes(probe, pdfMagic)) {
                    pdfEntries += entry
                } else if (depth < MAX_NESTED_DEPTH && hasArchiveMagic(probe) && !baseName.contains('.')) {
                    // Extensionless nested ZIP archive (Flexcil sometimes stores inner document containers without extension)
                    nestedArchiveEntries += entry
                }
            }

            // Sort PDFs and nested archives deterministically
            pdfEntries.sortWith(compareBy { naturalSortKey(it.name) })
            nestedArchiveEntries.sortWith(compareBy { naturalSortKey(it.name) })

            val totalWork = pdfEntries.size + nestedArchiveEntries.size
            if (totalWork == 0) {
                return MultiArchiveImportSummary(0, 0, archiveTitle)
            }

            // If there is ONLY 1 PDF and NO nested archives and NO discovered folder metadata/subfolders,
            // run single-document import directly so all sidecar JSON/SQLite annotations attach to that single PDF!
            if (pdfEntries.size == 1 && nestedArchiveEntries.isEmpty()) {
                val onlyEntry = pdfEntries.first()
                val (resolvedTitle, resolvedFolders) = resolveEntryTitleAndFolderPath(
                    entryPath = onlyEntry.name.replace('\\', '/'),
                    hierarchy = hierarchy,
                    fallbackTitle = archiveTitle,
                )
                val fullFolderPath = parentFolderPath + resolvedFolders
                val (noteId, targetPdf) = createPdfTarget()
                val single = importZipFileNoteArchive(
                    context = context,
                    archiveFile = zipArchiveFile,
                    title = resolvedTitle,
                    sourceApp = sourceApp,
                    targetPdfFile = targetPdf,
                    saveAssetBytes = { bytes, aExt -> saveAssetBytes(noteId, bytes, aExt) },
                    onProgress = onProgress,
                    depth = depth,
                )
                onDocumentReady(
                    noteId,
                    ArchiveDocumentEntry(
                        title = single.title,
                        folderPath = fullFolderPath,
                        pages = single.pages,
                        hasPdfBackground = single.hasPdfBackground,
                        sourceApp = single.sourceApp,
                        stats = single.stats,
                    ),
                )
                return MultiArchiveImportSummary(importedCount = 1, skippedCount = 0, archiveTitle = archiveTitle)
            }

            var importedCount = 0
            var skippedCount = 0
            var processed = 0

            // 3. Extract EVERY discovered PDF entry, preserving its folder hierarchy & matching sidecar annotations
            for ((idx, pdfEntry) in pdfEntries.withIndex()) {
                val entryNorm = pdfEntry.name.replace('\\', '/')
                val (docTitle, entryFolders) = resolveEntryTitleAndFolderPath(
                    entryPath = entryNorm,
                    hierarchy = hierarchy,
                    fallbackTitle = if (pdfEntries.size == 1) archiveTitle else "$archiveTitle (${idx + 1})",
                )
                val fullFolderPath = parentFolderPath + entryFolders
                onProgress?.invoke(docTitle, processed, totalWork)

                val (noteId, targetPdf) = createPdfTarget()
                val ok = runCatching {
                    targetPdf.parentFile?.mkdirs()
                    AtomicFiles.writeBytesAtomic(targetPdf) { out ->
                        zip.getInputStream(pdfEntry).use { ins -> ins.copyTo(out, STREAM_BUF_SIZE) }
                    }
                    val (loadedPages, stats) = loadAndEnrichPdfFile(context, targetPdf, docTitle, null)
                    val pages = loadedPages.toMutableList()

                    // Overlay scoped sidecar JSON annotations/bookmarks that live in the same directory or match the PDF stem
                    val entryDir = entryNorm.substringBeforeLast('/', "")
                    val entryStem = entryNorm.substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.US)
                    val sidecarBookmarks = LinkedHashMap<Int, String>()
                    val sidecarInks = LinkedHashMap<Int, MutableList<ItemDoc.Ink>>()
                    val sidecarNotes = LinkedHashMap<Int, MutableList<ItemDoc>>()

                    for (je in jsonEntries) {
                        val jNorm = je.name.replace('\\', '/')
                        val jDir = jNorm.substringBeforeLast('/', "")
                        val jLow = jNorm.lowercase(Locale.US)
                        val sameDir = entryDir.isNotEmpty() && jDir.equals(entryDir, ignoreCase = true)
                        val sameStem = entryStem.length >= 6 && jLow.contains(entryStem)
                        if (!sameDir && !sameStem) continue
                        val jBytes = readEntryBytesCapped(je, MAX_JSON_ENTRY_BYTES) ?: continue
                        val jText = runCatching { jBytes.toString(Charsets.UTF_8) }.getOrNull() ?: continue
                        parseGenericNoteJson(
                            rawJson = jText,
                            pageWidth = pages.firstOrNull()?.width ?: PageSize.WIDTH,
                            pageHeight = pages.firstOrNull()?.height ?: PageSize.HEIGHT,
                            bookmarksOut = sidecarBookmarks,
                            inksOut = sidecarInks,
                            notesOut = sidecarNotes,
                        )
                    }

                    var extraBm = 0
                    var extraInk = 0
                    var extraNotes = 0
                    for (pi in pages.indices) {
                        var p = pages[pi]
                        val bm = sidecarBookmarks[pi]
                        if (bm != null && !p.bookmarked) {
                            p = p.copy(bookmarked = true, bookmarkTitle = bm)
                            extraBm++
                        }
                        val addedInks = sidecarInks[pi].orEmpty()
                        val addedNotes = sidecarNotes[pi].orEmpty()
                        if (addedInks.isNotEmpty() || addedNotes.isNotEmpty()) {
                            p = p.copy(items = p.items + addedInks + addedNotes)
                            extraInk += addedInks.size
                            extraNotes += addedNotes.size
                        }
                        pages[pi] = p
                    }

                    onDocumentReady(
                        noteId,
                        ArchiveDocumentEntry(
                            title = docTitle,
                            folderPath = fullFolderPath,
                            pages = pages,
                            hasPdfBackground = true,
                            sourceApp = sourceApp,
                            stats = PdfEnrichmentStats(
                                bookmarkCount = stats.bookmarkCount + extraBm,
                                inkCount = stats.inkCount + extraInk,
                                highlightCount = stats.highlightCount,
                                noteCount = stats.noteCount + extraNotes,
                            ),
                        ),
                    )
                    true
                }.getOrElse {
                    runCatching { targetPdf.delete() }
                    runCatching { targetPdf.parentFile?.deleteRecursively() }
                    false
                }
                if (ok) importedCount++ else skippedCount++
                processed++
                onProgress?.invoke(docTitle, processed, totalWork)
            }

            // 4. Recursively extract EVERY nested .flex / .flx / .flxbackup / .zip archive!
            if (depth < MAX_NESTED_DEPTH) {
                for (nestedEntry in nestedArchiveEntries) {
                    val nestedNorm = nestedEntry.name.replace('\\', '/')
                    val (nestedTitle, nestedFolders) = resolveEntryTitleAndFolderPath(
                        entryPath = nestedNorm,
                        hierarchy = hierarchy,
                        fallbackTitle = nestedNorm.substringAfterLast('/').substringBeforeLast('.').ifBlank { archiveTitle },
                    )
                    val fullNestedFolderPath = parentFolderPath + nestedFolders
                    onProgress?.invoke(nestedTitle, processed, totalWork)

                    val nestedTmp = File.createTempFile("ext_nested_m_", ".zip", context.cacheDir)
                    try {
                        BufferedOutputStream(FileOutputStream(nestedTmp), STREAM_BUF_SIZE).use { out ->
                            zip.getInputStream(nestedEntry).use { ins -> ins.copyTo(out, STREAM_BUF_SIZE) }
                            out.flush()
                        }
                        val nestedExt = nestedNorm.substringAfterLast('.', "flex").lowercase(Locale.US)
                        val sub = runCatching {
                            importExternalArchiveFileMulti(
                                context = context,
                                archiveFile = nestedTmp,
                                archiveTitle = nestedTitle,
                                ext = nestedExt,
                                sourceApp = sourceApp,
                                parentFolderPath = fullNestedFolderPath,
                                createPdfTarget = createPdfTarget,
                                saveAssetBytes = saveAssetBytes,
                                onDocumentReady = onDocumentReady,
                                onProgress = null,
                                depth = depth + 1,
                            )
                        }.getOrNull()
                        if (sub != null && sub.importedCount > 0) {
                            importedCount += sub.importedCount
                            skippedCount += sub.skippedCount
                        } else {
                            skippedCount++
                        }
                    } finally {
                        runCatching { nestedTmp.delete() }
                    }
                    processed++
                    onProgress?.invoke(nestedTitle, processed, totalWork)
                }
            }

            return MultiArchiveImportSummary(
                importedCount = importedCount,
                skippedCount = skippedCount,
                archiveTitle = archiveTitle,
            )
        }
    }

    internal fun resolveEntryTitleAndFolderPath(
        entryPath: String,
        hierarchy: ArchiveHierarchyMetadata,
        fallbackTitle: String,
    ): Pair<String, List<String>> {
        val norm = entryPath.replace('\\', '/').trim('/')
        val segments = norm.split('/').filter { it.isNotBlank() }
        val fileName = segments.lastOrNull().orEmpty()
        val fileStem = fileName.substringBeforeLast('.').trim()
        val dirSegments = if (segments.size > 1) segments.dropLast(1) else emptyList()
        val immediateParent = dirSegments.lastOrNull().orEmpty()

        // Try matching document metadata by full path, fileName, fileStem, or parent UUID directory
        val docMeta = hierarchy.findDoc(
            norm,
            fileName,
            fileStem,
            immediateParent,
            *dirSegments.asReversed().toTypedArray(),
        )

        val folderPath = when {
            docMeta != null && docMeta.folderPath.isNotEmpty() -> docMeta.folderPath
            docMeta != null && !docMeta.folderId.isNullOrBlank() -> hierarchy.resolveFolderPath(docMeta.folderId)
            else -> {
                // Fall back to meaningful ZIP directory segments (stripping noise roots & raw UUID directories)
                val fromDirs = ArrayList<String>()
                for (seg in dirSegments) {
                    val trimmed = seg.trim()
                    if (trimmed.isEmpty() || isNoiseFolderSegment(trimmed)) continue
                    if (looksLikeUuid(trimmed)) {
                        // Check if this UUID directory maps to a folder in metadata!
                        val resolved = hierarchy.resolveFolderPath(trimmed)
                        if (resolved.isNotEmpty()) {
                            fromDirs.clear()
                            fromDirs.addAll(resolved)
                        }
                        continue
                    }
                    fromDirs.add(trimmed)
                }
                fromDirs
            }
        }

        val resolvedTitle = when {
            docMeta != null && docMeta.title.isNotBlank() && !looksLikeUuid(docMeta.title) ->
                docMeta.title.removeSuffix(".pdf").removeSuffix(".PDF").trim()
            fileStem.isNotBlank() && !isGenericPdfFileStem(fileStem) && !looksLikeUuid(fileStem) ->
                fileStem
            immediateParent.isNotBlank() && !isNoiseFolderSegment(immediateParent) && !looksLikeUuid(immediateParent) ->
                immediateParent
            else -> fallbackTitle
        }.ifBlank { fallbackTitle }.take(120)

        return resolvedTitle to folderPath
    }

    private fun containsBytes(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        val limit = haystack.size - needle.size
        for (i in 0..limit) {
            var match = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    match = false
                    break
                }
            }
            if (match) return true
        }
        return false
    }

    internal fun looksLikeUuid(s: String): Boolean {
        val clean = s.trim()
        if (clean.length < 16) return false
        val hexOnly = clean.replace("-", "").replace("_", "")
        return hexOnly.length >= 24 && hexOnly.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }

    private fun isNoiseFolderSegment(seg: String): Boolean {
        val low = seg.trim().lowercase(Locale.US)
        return low in setOf(
            "backup", "backups", "flexcil", "flexcil_backup", "flexcil-backup", "flexcilbackup",
            "flexcil_data", "flexcil2", "backup_data", "documents", "document",
            "docs", "doc", "files", "file", "data", "pdfs", "pdf", "storage", "content",
            "contents", "export", "exports", "items", "item", "notes", "note", "attachments",
            "attachment", "resources", "resource", "media", "assets", "root", "library",
            "user", "users", "default", "internal", "external", "temp", "tmp",
            "ink", "inks", "page", "pages", "thumb", "thumbs", "thumbnail", "thumbnails",
            "meta", "metadata",
        )
    }

    private fun isGenericPdfFileStem(stem: String): Boolean {
        val low = stem.trim().lowercase(Locale.US)
        return low in setOf(
            "original", "source", "document", "doc", "pdf", "file", "content",
            "main", "book", "paper", "attachment", "export", "annotated", "merged",
        )
    }

    /** Extracts folder hierarchy & document titles from Flexcil / note-app SQLite metadata databases. */
    internal fun extractArchiveHierarchyFromSqlite(
        context: Context,
        zip: ZipFile,
        entry: ZipEntry,
        out: ArchiveHierarchyMetadata,
    ) {
        val tmp = File(context.cacheDir, "ext_hier_${UUID.randomUUID()}.db")
        try {
            BufferedOutputStream(FileOutputStream(tmp), STREAM_BUF_SIZE).use { fos ->
                zip.getInputStream(entry).use { ins ->
                    val buf = ByteArray(16 * 1024)
                    var copied = 0L
                    while (true) {
                        val n = ins.read(buf)
                        if (n <= 0) break
                        copied += n
                        if (copied > MAX_SQLITE_ENTRY_BYTES) return
                        fos.write(buf, 0, n)
                    }
                    fos.flush()
                }
            }
            if (!looksLikeSqlite(readHeaderBytes(tmp, 16))) return
            extractHierarchyFromSqliteFile(tmp, out)
        } catch (_: Throwable) {
            // Ignore unreadable or encrypted SQLite sidecars
        } finally {
            runCatching { tmp.delete() }
        }
    }

    internal fun extractHierarchyFromSqliteFile(dbFile: File, out: ArchiveHierarchyMetadata) {
        SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val tables = ArrayList<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) tables += c.getString(0)
            }

            fun cleanCol(col: String): String =
                col.lowercase(Locale.US).removePrefix("z_").removePrefix("z").replace("_", "")

            // Pass 1: Folder / Category tables
            for (table in tables) {
                val low = table.lowercase(Locale.US)
                val looksLikeFolderTable = low.contains("folder") || low.contains("category") ||
                    low.contains("directory") || low.contains("group") || low.contains("collection")
                if (!looksLikeFolderTable) continue
                runCatching {
                    db.rawQuery("SELECT * FROM \"$table\" LIMIT 2000", null).use { c ->
                        val normCols = c.columnNames.map { cleanCol(it) }
                        val idIdx = normCols.indexOfFirst { it in setOf("uuid", "guid", "folderid", "categoryid", "id", "pk") }
                        val altIdIdx = normCols.indexOfFirst { it in setOf("pk", "id") }
                        val nameIdx = normCols.indexOfFirst { it in setOf("name", "title", "displayname", "foldername", "label") }
                        val parentIdx = normCols.indexOfFirst { it in setOf("parentid", "parentuuid", "parentfolderid", "parent", "superfolder") }
                        if (nameIdx >= 0 && (idIdx >= 0 || altIdIdx >= 0)) {
                            while (c.moveToNext()) {
                                val name = runCatching { c.getString(nameIdx) }.getOrNull().orEmpty().trim()
                                if (name.isBlank()) continue
                                val primaryId = if (idIdx >= 0) runCatching { c.getString(idIdx) }.getOrNull().orEmpty().trim() else ""
                                val secondaryId = if (altIdIdx >= 0) runCatching { c.getString(altIdIdx) }.getOrNull().orEmpty().trim() else ""
                                val parentId = if (parentIdx >= 0) runCatching { c.getString(parentIdx) }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() && it != "0" && it != "-1" } else null
                                val rec = ArchiveHierarchyMetadata.FolderMetaRecord(
                                    id = primaryId.ifBlank { secondaryId },
                                    name = name,
                                    parentId = parentId,
                                )
                                if (primaryId.isNotBlank()) {
                                    out.foldersById[primaryId] = rec
                                    out.foldersById[primaryId.lowercase(Locale.US)] = rec
                                }
                                if (secondaryId.isNotBlank() && secondaryId != primaryId) {
                                    out.foldersById[secondaryId] = rec
                                    out.foldersById[secondaryId.lowercase(Locale.US)] = rec
                                }
                            }
                        }
                    }
                }
            }

            // Pass 2: Document / File / Book / PDF tables
            for (table in tables) {
                val low = table.lowercase(Locale.US)
                val looksLikeDocTable = low.contains("doc") || low.contains("file") ||
                    low.contains("book") || low.contains("pdf") || low.contains("item") || low.contains("note")
                if (!looksLikeDocTable || low.contains("bookmark") || low.contains("annotation") || low.contains("stroke")) continue
                runCatching {
                    db.rawQuery("SELECT * FROM \"$table\" LIMIT 5000", null).use { c ->
                        val normCols = c.columnNames.map { cleanCol(it) }
                        val titleIdx = normCols.indexOfFirst { it in setOf("title", "name", "displayname", "docname", "originalfilename", "filename") }
                        if (titleIdx < 0) return@use
                        val folderIdx = normCols.indexOfFirst { it in setOf("folderid", "folderuuid", "parentid", "parentuuid", "categoryid", "folder", "parent", "group", "groupid") }
                        val keyIndices = normCols.mapIndexedNotNull { idx, col ->
                            if (col in setOf("uuid", "guid", "id", "pk", "docid", "documentid", "fileid", "filename", "filepath", "pdfpath", "path", "storagepath", "localpath", "contentid")) idx else null
                        }
                        while (c.moveToNext()) {
                            val title = runCatching { c.getString(titleIdx) }.getOrNull().orEmpty().trim()
                            if (title.isBlank()) continue
                            val fId = if (folderIdx >= 0) runCatching { c.getString(folderIdx) }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() && it != "0" && it != "-1" } else null
                            val rec = ArchiveHierarchyMetadata.DocMetaRecord(title = title, folderId = fId)
                            for (ki in keyIndices) {
                                val rawKey = runCatching { c.getString(ki) }.getOrNull().orEmpty().trim()
                                if (rawKey.isBlank()) continue
                                out.docsByKey.putIfAbsent(rawKey, rec)
                                out.docsByKey.putIfAbsent(rawKey.lowercase(Locale.US), rec)
                                val stem = rawKey.replace('\\', '/').substringAfterLast('/').substringBeforeLast('.').trim()
                                if (stem.isNotBlank()) {
                                    out.docsByKey.putIfAbsent(stem, rec)
                                    out.docsByKey.putIfAbsent(stem.lowercase(Locale.US), rec)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** Extracts folder trees & document titles from Flexcil JSON manifests or per-document metadata JSONs. */
    internal fun extractArchiveHierarchyFromJson(
        rawJson: String,
        entryPath: String,
        out: ArchiveHierarchyMetadata,
    ) {
        val trimmed = rawJson.trimStart()
        val entryDirStem = entryPath.replace('\\', '/').substringBeforeLast('/', "").substringAfterLast('/')
        val entryFileStem = entryPath.replace('\\', '/').substringAfterLast('/').substringBeforeLast('.')

        fun optCleanStr(obj: JSONObject, vararg keys: String): String {
            for (k in keys) {
                if (obj.has(k) && !obj.isNull(k)) {
                    val v = obj.optString(k, "").trim()
                    if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) return v
                }
            }
            return ""
        }

        fun walkObj(obj: JSONObject, currentFolderPath: List<String>, depth: Int, parentKey: String = "") {
            if (depth > 14) return
            val id = optCleanStr(obj, "uuid", "id", "documentId", "folderId")
            val name = optCleanStr(obj, "title", "name", "displayName", "fileName")
            val parentId = optCleanStr(obj, "parentId", "parent_id", "parentUuid", "folderId", "folder_id")
                .takeIf { it.isNotEmpty() }
            val typeStr = optCleanStr(obj, "type", "kind", "itemType").lowercase(Locale.US)
            val filePath = optCleanStr(obj, "path", "filePath", "pdfPath", "file")
            val pLow = parentKey.lowercase(Locale.US)
            val fromFolderContainer = pLow == "folders" || pLow == "folder" || pLow == "subfolders" ||
                pLow == "directories" || pLow == "dirs" || pLow == "categories"
            val fromDocContainer = pLow == "documents" || pLow == "docs" || pLow == "files" || pLow == "notes"
            val isFolderNode = typeStr.contains("folder") || typeStr.contains("dir") || typeStr.contains("category") ||
                obj.has("children") || obj.has("subFolders") || obj.has("subfolders") ||
                obj.has("documents") || obj.has("files") || (fromFolderContainer && !fromDocContainer)

            var nextFolderPath = currentFolderPath
            if (isFolderNode && name.isNotBlank() && !isNoiseFolderSegment(name) && !looksLikeUuid(name)) {
                if (id.isNotBlank()) {
                    val fRec = ArchiveHierarchyMetadata.FolderMetaRecord(id, name, parentId)
                    out.foldersById.putIfAbsent(id, fRec)
                    out.foldersById.putIfAbsent(id.lowercase(Locale.US), fRec)
                }
                if (obj.has("children") || obj.has("subFolders") || obj.has("subfolders") || obj.has("documents") || obj.has("files")) {
                    nextFolderPath = currentFolderPath + name
                }
            } else if (name.isNotBlank() && !isFolderNode) {
                val explicitFolderName = optCleanStr(obj, "folderName", "folder", "category")
                val docFolders = when {
                    explicitFolderName.isNotEmpty() && !isNoiseFolderSegment(explicitFolderName) && !looksLikeUuid(explicitFolderName) ->
                        explicitFolderName.split('/').map { it.trim() }.filter { it.isNotEmpty() }
                    currentFolderPath.isNotEmpty() -> currentFolderPath
                    else -> emptyList()
                }
                val docRec = ArchiveHierarchyMetadata.DocMetaRecord(
                    title = name,
                    folderId = parentId,
                    folderPath = docFolders,
                )
                val keys = buildList {
                    if (id.isNotBlank()) add(id)
                    if (filePath.isNotBlank()) add(filePath)
                    // Per-document sibling metadata JSON (e.g. <uuid>/info.json or <uuid>.json)
                    if (depth == 0) {
                        if (entryDirStem.isNotBlank() && !isNoiseFolderSegment(entryDirStem)) add(entryDirStem)
                        if (entryFileStem.isNotBlank() && !entryFileStem.equals("info", true) && !entryFileStem.equals("meta", true) && !entryFileStem.equals("metadata", true)) {
                            add(entryFileStem)
                        }
                    }
                }
                for (k in keys) {
                    out.docsByKey.putIfAbsent(k, docRec)
                    out.docsByKey.putIfAbsent(k.lowercase(Locale.US), docRec)
                    val stem = k.replace('\\', '/').substringAfterLast('/').substringBeforeLast('.').trim()
                    if (stem.isNotBlank()) {
                        out.docsByKey.putIfAbsent(stem, docRec)
                        out.docsByKey.putIfAbsent(stem.lowercase(Locale.US), docRec)
                    }
                }
            }

            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                when (val v = obj.opt(k)) {
                    is JSONObject -> walkObj(v, nextFolderPath, depth + 1, k)
                    is JSONArray -> {
                        for (i in 0 until v.length().coerceAtMost(5000)) {
                            val el = v.opt(i)
                            if (el is JSONObject) walkObj(el, nextFolderPath, depth + 1, k)
                        }
                    }
                }
            }
        }

        runCatching {
            when {
                trimmed.startsWith("{") -> walkObj(JSONObject(trimmed), emptyList(), 0, "")
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    for (i in 0 until arr.length().coerceAtMost(5000)) {
                        val el = arr.opt(i)
                        if (el is JSONObject) walkObj(el, emptyList(), 0, "")
                    }
                }
            }
        }
    }

    /**
     * Disk-backed ZIP importer using [ZipFile] so multi-gigabyte Flexcil (.flex / .flx / .flxbackup),
     * GoodNotes, Notability, and Samsung Notes archives stream cleanly without OOM.
     */
    private fun importZipFileNoteArchive(
        context: Context,
        archiveFile: File,
        title: String,
        sourceApp: String,
        targetPdfFile: File,
        saveAssetBytes: (ByteArray, String) -> String?,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)?,
        depth: Int,
    ): ExternalImportResult {
        ZipFile(archiveFile).use { zip ->
            val allEntries = ArrayList<ZipEntry>()
            val enumeration = zip.entries()
            while (enumeration.hasMoreElements()) {
                val entry = enumeration.nextElement()
                val safeName = entry.name.replace('\\', '/')
                if (!entry.isDirectory && !safeName.contains("..") && !safeName.startsWith("__MACOSX/")) {
                    allEntries += entry
                }
            }
            if (allEntries.isEmpty()) {
                return ExternalImportResult(
                    title = title,
                    pages = listOf(PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED)),
                    hasPdfBackground = false,
                    sourceApp = sourceApp,
                )
            }

            fun peekEntryHeader(entry: ZipEntry, maxBytes: Int = 16): ByteArray = runCatching {
                zip.getInputStream(entry).use { ins ->
                    val buf = ByteArray(maxBytes)
                    val n = ins.read(buf).coerceAtLeast(0)
                    if (n == maxBytes) buf else buf.copyOf(n)
                }
            }.getOrDefault(ByteArray(0))

            fun readEntryBytesCapped(entry: ZipEntry, maxBytes: Long): ByteArray? {
                if (entry.size > maxBytes) return null
                return runCatching {
                    zip.getInputStream(entry).use { ins ->
                        val baos = ByteArrayOutputStream(entry.size.coerceIn(1024L, 256 * 1024L).toInt())
                        val buf = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val r = ins.read(buf)
                            if (r <= 0) break
                            total += r
                            if (total > maxBytes) return@use null
                            baos.write(buf, 0, r)
                        }
                        baos.toByteArray()
                    }
                }.getOrNull()
            }

            // 0. Check if a .xopp / .xoj sits inside the zip
            val xoppEntry = allEntries.firstOrNull { e ->
                val low = e.name.lowercase(Locale.US)
                low.endsWith(".xopp") || low.endsWith(".xoj")
            }
            if (xoppEntry != null) {
                val hdr = peekEntryHeader(xoppEntry, 4)
                val parsed = runCatching {
                    zip.getInputStream(xoppEntry).use { ins ->
                        val stream: InputStream = if (isGzip(hdr)) GZIPInputStream(ins, STREAM_BUF_SIZE) else ins
                        parseXournalXmlStream(stream, saveAssetBytes)
                    }
                }.getOrNull()
                if (parsed != null && parsed.pages.isNotEmpty()) {
                    return parsed.copy(title = title)
                }
            }

            // 1. Find embedded PDF(s) by extension or %PDF- magic header (Flexcil often stores PDFs with UUID filenames!)
            val pdfCandidates = allEntries.filter { e ->
                val low = e.name.lowercase(Locale.US)
                if (low.endsWith(".pdf")) return@filter true
                // Skip obvious non-PDF small/media extensions before peeking
                val skipPeek = low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") ||
                    low.endsWith(".webp") || low.endsWith(".json") || low.endsWith(".iteminfo") ||
                    low.endsWith(".xml") || low.endsWith(".plist") || low.endsWith(".sqlite") ||
                    low.endsWith(".db") || low.endsWith(".txt") || low.endsWith(".mp3") ||
                    low.endsWith(".m4a") || low.endsWith(".wav") || low.endsWith(".ttf") ||
                    low.endsWith(".otf") || low.endsWith(".epub") || low.endsWith(".docx") ||
                    low.endsWith(".pptx") || low.endsWith(".xlsx")
                if (skipPeek || (e.size in 0L..512L)) return@filter false
                isPdfHeader(peekEntryHeader(e, 6))
            }
            val bestPdfEntry = pdfCandidates.maxByOrNull { it.size.coerceAtLeast(0L) }

            var hasPdf = false
            var stats = PdfEnrichmentStats()
            val pages = ArrayList<PageDoc>()

            if (bestPdfEntry != null) {
                AtomicFiles.writeBytesAtomic(targetPdfFile) { out ->
                    zip.getInputStream(bestPdfEntry).use { ins ->
                        ins.copyTo(out, STREAM_BUF_SIZE)
                    }
                }
                val loaded = runCatching { loadAndEnrichPdfFile(context, targetPdfFile, title, onProgress) }.getOrNull()
                if (loaded != null && loaded.first.isNotEmpty()) {
                    pages.addAll(loaded.first)
                    stats = loaded.second
                    hasPdf = true
                }
            }

            // 1b. If no top-level PDF was found, check for nested Flexcil/note archives (.flex / .flx / .zip) inside a backup!
            if (!hasPdf && depth < MAX_NESTED_DEPTH) {
                val nestedArchive = allEntries
                    .filter { e ->
                        val low = e.name.lowercase(Locale.US)
                        low.endsWith(".flex") || low.endsWith(".flx") || low.endsWith(".flxbackup") ||
                            low.endsWith(".goodnotes") || low.endsWith(".note") || low.endsWith(".zip")
                    }
                    .maxByOrNull { it.size.coerceAtLeast(0L) }
                if (nestedArchive != null) {
                    val nestedTmp = File.createTempFile("ext_nested_", ".zip", context.cacheDir)
                    try {
                        BufferedOutputStream(FileOutputStream(nestedTmp), STREAM_BUF_SIZE).use { out ->
                            zip.getInputStream(nestedArchive).use { ins -> ins.copyTo(out, STREAM_BUF_SIZE) }
                            out.flush()
                        }
                        val nestedExt = nestedArchive.name.substringAfterLast('.', "flex").lowercase(Locale.US)
                        val nestedRes = runCatching {
                            importExternalArchiveFile(
                                context = context,
                                archiveFile = nestedTmp,
                                title = title,
                                ext = nestedExt,
                                sourceApp = sourceApp,
                                targetPdfFile = targetPdfFile,
                                saveAssetBytes = saveAssetBytes,
                                onProgress = onProgress,
                                depth = depth + 1,
                            )
                        }.getOrNull()
                        if (nestedRes != null && (nestedRes.hasPdfBackground || nestedRes.pages.any { it.items.isNotEmpty() })) {
                            return nestedRes
                        }
                    } finally {
                        runCatching { nestedTmp.delete() }
                    }
                }
            }

            // 2. Parse app metadata / bookmarks / vector strokes / notes from bounded JSON and SQLite sidecars
            val sidecarBookmarks = LinkedHashMap<Int, String>()
            val sidecarInks = LinkedHashMap<Int, MutableList<ItemDoc.Ink>>()
            val sidecarNotes = LinkedHashMap<Int, MutableList<ItemDoc>>()
            var jsonBytesParsed = 0L

            for (entry in allEntries) {
                if (entry === bestPdfEntry) continue
                val low = entry.name.lowercase(Locale.US)
                val sizeKnown = entry.size
                when {
                    low.endsWith(".json") -> {
                        if (jsonBytesParsed >= 36 * 1024 * 1024L) continue
                        val bytes = readEntryBytesCapped(entry, MAX_JSON_ENTRY_BYTES) ?: continue
                        jsonBytesParsed += bytes.size
                        val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull() ?: continue
                        parseGenericNoteJson(
                            rawJson = text,
                            pageWidth = pages.firstOrNull()?.width ?: PageSize.WIDTH,
                            pageHeight = pages.firstOrNull()?.height ?: PageSize.HEIGHT,
                            bookmarksOut = sidecarBookmarks,
                            inksOut = sidecarInks,
                            notesOut = sidecarNotes,
                        )
                    }
                    low.endsWith(".sqlite") || low.endsWith(".sqlite3") || low.endsWith(".db") -> {
                        if (sizeKnown > MAX_SQLITE_ENTRY_BYTES) continue
                        parseSqliteZipEntry(context, zip, entry, sidecarBookmarks, sidecarNotes)
                    }
                    !low.substringAfterLast('/').contains('.') && (sizeKnown == -1L || sizeKnown in 16L..MAX_JSON_ENTRY_BYTES) -> {
                        val hdr = peekEntryHeader(entry, 16)
                        if (looksLikeSqlite(hdr)) {
                            parseSqliteZipEntry(context, zip, entry, sidecarBookmarks, sidecarNotes)
                        } else if (looksLikeJson(hdr) && jsonBytesParsed < 36 * 1024 * 1024L) {
                            val bytes = readEntryBytesCapped(entry, MAX_JSON_ENTRY_BYTES) ?: continue
                            jsonBytesParsed += bytes.size
                            val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull() ?: continue
                            parseGenericNoteJson(
                                rawJson = text,
                                pageWidth = pages.firstOrNull()?.width ?: PageSize.WIDTH,
                                pageHeight = pages.firstOrNull()?.height ?: PageSize.HEIGHT,
                                bookmarksOut = sidecarBookmarks,
                                inksOut = sidecarInks,
                                notesOut = sidecarNotes,
                            )
                        }
                    }
                }
            }

            // 3. If no embedded PDF existed, build pages from embedded page images (streamed one-by-one)
            if (pages.isEmpty()) {
                val imageEntries = allEntries
                    .filter { e ->
                        val low = e.name.lowercase(Locale.US)
                        val isImgExt = low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".webp")
                        val notThumb = !low.contains("thumb") && !low.contains("icon") && !low.contains("preview")
                        val okSize = e.size !in 0L..4_096L && e.size <= MAX_IMAGE_ENTRY_BYTES
                        isImgExt && notThumb && okSize
                    }
                    .sortedWith(compareBy { naturalSortKey(it.name) })
                    .take(MAX_IMAGE_PAGES)

                if (imageEntries.isNotEmpty()) {
                    for ((idx, entry) in imageEntries.withIndex()) {
                        onProgress?.invoke(title, idx + 1, imageEntries.size)
                        val imgBytes = readEntryBytesCapped(entry, MAX_IMAGE_ENTRY_BYTES) ?: continue
                        if (imgBytes.size <= 4_096) continue
                        val imgExt = entry.name.substringAfterLast('.', "png").lowercase(Locale.US)
                        val savedName = saveAssetBytes(imgBytes, imgExt) ?: continue
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size, opts)
                        val bw = opts.outWidth.coerceAtLeast(100).toFloat()
                        val bh = opts.outHeight.coerceAtLeast(100).toFloat()
                        val scale = (PageSize.WIDTH / minOf(bw, bh)).coerceIn(0.4f, 4f)
                        val pw = (bw * scale).coerceIn(600f, 2600f)
                        val ph = (bh * scale).coerceIn(600f, 3400f)
                        pages += PageDoc(
                            id = UUID.randomUUID().toString(),
                            width = pw,
                            height = ph,
                            paper = PaperStyle.BLANK,
                            items = listOf(ItemDoc.Image(savedName, 0f, 0f, pw, ph)),
                        )
                    }
                }
            }

            // Ensure enough pages exist for any sidecar ink/bookmarks/notes
            val maxNeededPage = maxOf(
                sidecarBookmarks.keys.maxOrNull() ?: -1,
                sidecarInks.keys.maxOrNull() ?: -1,
                sidecarNotes.keys.maxOrNull() ?: -1,
            )
            while (pages.size <= maxNeededPage && pages.size < 200) {
                pages += PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED)
            }
            if (pages.isEmpty()) {
                pages += PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED)
            }

            // 4. Overlay extracted sidecar bookmarks, editable strokes, and notes onto matching pages
            var extraBookmarks = 0
            var extraInks = 0
            var extraNotes = 0
            for (idx in pages.indices) {
                var p = pages[idx]
                val bm = sidecarBookmarks[idx]
                if (bm != null && !p.bookmarked) {
                    p = p.copy(bookmarked = true, bookmarkTitle = bm)
                    extraBookmarks++
                }
                val addedInks = sidecarInks[idx].orEmpty()
                val addedNotes = sidecarNotes[idx].orEmpty()
                if (addedInks.isNotEmpty() || addedNotes.isNotEmpty()) {
                    p = p.copy(items = p.items + addedInks + addedNotes)
                    extraInks += addedInks.size
                    extraNotes += addedNotes.size
                }
                pages[idx] = p
            }

            return ExternalImportResult(
                title = title,
                pages = pages,
                hasPdfBackground = hasPdf,
                sourceApp = sourceApp,
                stats = PdfEnrichmentStats(
                    bookmarkCount = stats.bookmarkCount + extraBookmarks,
                    inkCount = stats.inkCount + extraInks,
                    highlightCount = stats.highlightCount,
                    noteCount = stats.noteCount + extraNotes,
                ),
            )
        }
    }

    /** Lossless Xournal++ (.xopp / .xoj) XML parser from byte array (kept for tests). */
    internal fun parseXournalXml(
        xmlBytes: ByteArray,
        saveAssetBytes: (ByteArray, String) -> String?,
    ): ExternalImportResult? = parseXournalXmlStream(ByteArrayInputStream(xmlBytes), saveAssetBytes)

    /** Lossless streaming Xournal++ (.xopp / .xoj) XML parser: pages, paper style, strokes, highlights, text & base64 images. */
    internal fun parseXournalXmlStream(
        xmlStream: InputStream,
        saveAssetBytes: (ByteArray, String) -> String?,
    ): ExternalImportResult? = runCatching {
        val parser = Xml.newPullParser()
        parser.setInput(xmlStream, "UTF-8")

        val pages = ArrayList<PageDoc>()
        var curW = PageSize.WIDTH
        var curH = PageSize.HEIGHT
        var curScale = 1f
        var curPaper = PaperStyle.RULED
        var curPaperColor: Int? = null
        var curItems = ArrayList<ItemDoc>()
        var inPage = false
        var inkCount = 0
        var hlCount = 0
        var noteCount = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.lowercase(Locale.US)) {
                        "page" -> {
                            inPage = true
                            val rawW = parser.getAttributeValue(null, "width")?.toFloatOrNull()?.coerceAtLeast(100f) ?: 612f
                            val rawH = parser.getAttributeValue(null, "height")?.toFloatOrNull()?.coerceAtLeast(100f) ?: 792f
                            curScale = (PageSize.WIDTH / minOf(rawW, rawH)).coerceIn(0.8f, 4f)
                            curW = rawW * curScale
                            curH = rawH * curScale
                            curPaper = PaperStyle.BLANK
                            curPaperColor = null
                            curItems = ArrayList()
                        }
                        "background" -> if (inPage) {
                            val style = parser.getAttributeValue(null, "style")?.lowercase(Locale.US).orEmpty()
                            curPaper = when {
                                style.contains("lined") || style.contains("ruled") -> PaperStyle.RULED
                                style.contains("graph") -> PaperStyle.GRID
                                style.contains("dotted") -> PaperStyle.DOTTED
                                style.contains("isometric") -> PaperStyle.ISOMETRIC
                                else -> PaperStyle.BLANK
                            }
                            val bgCol = parser.getAttributeValue(null, "color")
                            if (!bgCol.isNullOrBlank() && !bgCol.equals("white", true)) {
                                curPaperColor = parseXournalColor(bgCol)
                            }
                        }
                        "stroke" -> if (inPage) {
                            val tool = parser.getAttributeValue(null, "tool")?.lowercase(Locale.US).orEmpty()
                            val colAttr = parser.getAttributeValue(null, "color").orEmpty()
                            val widthAttr = parser.getAttributeValue(null, "width").orEmpty()
                            val body = runCatching { parser.nextText() }.getOrDefault("").trim()
                            val widthNums = widthAttr.split(Regex("\\s+")).mapNotNull { it.toFloatOrNull() }
                            val baseWidth = (widthNums.firstOrNull() ?: 1.8f) * curScale
                            val isHl = tool == "highlighter"
                            val argb = parseXournalColor(colAttr, defaultColor = if (isHl) 0xFFFFEA61.toInt() else 0xFF1A1E2E.toInt())
                            val coords = body.split(Regex("\\s+")).mapNotNull { it.toFloatOrNull() }
                            if (coords.size >= 4) {
                                val pts = ArrayList<Pair<Float, Float>>(coords.size / 2)
                                val pressures = ArrayList<Float>(coords.size / 2)
                                val refW = baseWidth.coerceAtLeast(0.8f)
                                var ci = 0
                                var segIdx = 0
                                while (ci + 1 < coords.size) {
                                    pts.add((coords[ci] * curScale) to (coords[ci + 1] * curScale))
                                    val segW = widthNums.getOrNull(segIdx + 1)?.times(curScale)
                                    val pNorm = if (segW != null && !isHl) (segW / (refW * 1.4f)).coerceIn(0.12f, 1.0f) else 0.55f
                                    pressures.add(pNorm)
                                    ci += 2
                                    segIdx++
                                }
                                encodePolylineToInkDoc(
                                    points = pts,
                                    family = if (isHl) Brushes.HIGHLIGHTER else Brushes.PEN,
                                    color = argb,
                                    size = baseWidth.coerceIn(if (isHl) 10f else 1.4f, if (isHl) 72f else 32f),
                                    pressures = pressures,
                                )?.let {
                                    curItems.add(it)
                                    if (isHl) hlCount++ else inkCount++
                                }
                            }
                        }
                        "text" -> if (inPage) {
                            val x = (parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 40f) * curScale
                            val y = (parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 40f) * curScale
                            val sz = ((parser.getAttributeValue(null, "size")?.toFloatOrNull() ?: 14f) * curScale).coerceIn(14f, 72f)
                            val col = parseXournalColor(parser.getAttributeValue(null, "color").orEmpty())
                            val txt = runCatching { parser.nextText() }.getOrDefault("").trim()
                            if (txt.isNotEmpty()) {
                                curItems.add(ItemDoc.Text(txt, x, y, sz, col))
                                noteCount++
                            }
                        }
                        "image" -> if (inPage) {
                            val left = (parser.getAttributeValue(null, "left")?.toFloatOrNull() ?: 40f) * curScale
                            val top = (parser.getAttributeValue(null, "top")?.toFloatOrNull() ?: 40f) * curScale
                            val right = (parser.getAttributeValue(null, "right")?.toFloatOrNull() ?: 340f) * curScale
                            val bottom = (parser.getAttributeValue(null, "bottom")?.toFloatOrNull() ?: 240f) * curScale
                            val b64 = runCatching { parser.nextText() }.getOrDefault("").trim()
                            if (b64.isNotEmpty()) {
                                val imgBytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                                if (imgBytes != null && imgBytes.isNotEmpty()) {
                                    val saved = saveAssetBytes(imgBytes, "png")
                                    if (saved != null) {
                                        curItems.add(
                                            ItemDoc.Image(
                                                file = saved,
                                                x = left,
                                                y = top,
                                                w = (right - left).coerceAtLeast(32f),
                                                h = (bottom - top).coerceAtLeast(32f),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("page", ignoreCase = true) && inPage) {
                        pages += PageDoc(
                            id = UUID.randomUUID().toString(),
                            width = curW,
                            height = curH,
                            paper = curPaper,
                            paperColor = curPaperColor,
                            items = curItems.toList(),
                        )
                        inPage = false
                    }
                }
            }
            event = parser.next()
        }

        if (pages.isEmpty()) null else ExternalImportResult(
            title = "Xournal Notebook",
            pages = pages,
            hasPdfBackground = false,
            sourceApp = "Xournal++",
            stats = PdfEnrichmentStats(inkCount = inkCount, highlightCount = hlCount, noteCount = noteCount),
        )
    }.getOrNull()

    /** Parses Flexcil / generic note-app JSON metadata for bookmarks, editable vector strokes, and text notes. */
    internal fun parseGenericNoteJson(
        rawJson: String,
        pageWidth: Float,
        pageHeight: Float,
        bookmarksOut: MutableMap<Int, String>,
        inksOut: MutableMap<Int, MutableList<ItemDoc.Ink>>,
        notesOut: MutableMap<Int, MutableList<ItemDoc>>,
    ) {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return
        runCatching {
            when {
                trimmed.startsWith("{") -> walkJsonObject(JSONObject(trimmed), 0, 0, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
                trimmed.startsWith("[") -> walkJsonArray(JSONArray(trimmed), 0, 0, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
            }
        }
    }

    private fun walkJsonArray(
        arr: JSONArray,
        defaultPage: Int,
        depth: Int,
        pageWidth: Float,
        pageHeight: Float,
        bookmarksOut: MutableMap<Int, String>,
        inksOut: MutableMap<Int, MutableList<ItemDoc.Ink>>,
        notesOut: MutableMap<Int, MutableList<ItemDoc>>,
    ) {
        if (depth > 8) return
        for (i in 0 until arr.length().coerceAtMost(2000)) {
            when (val el = arr.opt(i)) {
                is JSONObject -> walkJsonObject(el, defaultPage, depth + 1, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
                is JSONArray -> walkJsonArray(el, defaultPage, depth + 1, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
            }
        }
    }

    private fun walkJsonObject(
        obj: JSONObject,
        defaultPage: Int,
        depth: Int,
        pageWidth: Float,
        pageHeight: Float,
        bookmarksOut: MutableMap<Int, String>,
        inksOut: MutableMap<Int, MutableList<ItemDoc.Ink>>,
        notesOut: MutableMap<Int, MutableList<ItemDoc>>,
    ) {
        if (depth > 8) return
        val pageIdx = extractPageIndex(obj) ?: defaultPage

        // Detect bookmark objects (Flexcil / GoodNotes / generic bookmark records)
        val hasBookmarkFlag = obj.optBoolean("isBookmarked", false) ||
            obj.optBoolean("bookmarked", false) ||
            obj.optString("type", "").equals("bookmark", true)
        if (hasBookmarkFlag && pageIdx >= 0) {
            val bmTitle = obj.optString("bookmarkTitle")
                .ifBlank { obj.optString("title") }
                .ifBlank { obj.optString("name") }
                .ifBlank { "Bookmark" }
                .take(80)
            bookmarksOut.putIfAbsent(pageIdx, bmTitle)
        }

        // Detect bookmark arrays under known keys
        for (bmKey in listOf("bookmarks", "Bookmarks", "outlines", "Outlines")) {
            val bmArr = obj.optJSONArray(bmKey) ?: continue
            for (i in 0 until bmArr.length().coerceAtMost(500)) {
                when (val el = bmArr.opt(i)) {
                    is Number -> {
                        val p = el.toInt().coerceAtLeast(0)
                        bookmarksOut.putIfAbsent(p, "Bookmark ${p + 1}")
                    }
                    is JSONObject -> {
                        val p = extractPageIndex(el) ?: continue
                        if (p >= 0) {
                            val t = el.optString("title")
                                .ifBlank { el.optString("name") }
                                .ifBlank { el.optString("label") }
                                .ifBlank { "Bookmark ${p + 1}" }
                                .take(80)
                            bookmarksOut.putIfAbsent(p, t)
                        }
                    }
                }
            }
        }

        // Detect vector stroke object: has "points" / "pts" / "vertices" array
        val ptsArr = obj.optJSONArray("points") ?: obj.optJSONArray("pts") ?: obj.optJSONArray("vertices")
        if (ptsArr != null && ptsArr.length() >= 2) {
            val parsedPts = ArrayList<Pair<Float, Float>>(ptsArr.length())
            val parsedPressures = ArrayList<Float>(ptsArr.length())
            var maxCoord = 0f
            for (i in 0 until ptsArr.length().coerceAtMost(4000)) {
                when (val pt = ptsArr.opt(i)) {
                    is JSONObject -> {
                        val x = pt.optDouble("x", Double.NaN).toFloat()
                        val y = pt.optDouble("y", Double.NaN).toFloat()
                        if (x.isFinite() && y.isFinite()) {
                            parsedPts.add(x to y)
                            maxCoord = maxOf(maxCoord, abs(x), abs(y))
                            val pr = pt.optDouble("pressure", pt.optDouble("p", 0.55)).toFloat()
                            parsedPressures.add(if (pr.isFinite()) pr.coerceIn(0.08f, 1f) else 0.55f)
                        }
                    }
                    is JSONArray -> if (pt.length() >= 2) {
                        val x = pt.optDouble(0, Double.NaN).toFloat()
                        val y = pt.optDouble(1, Double.NaN).toFloat()
                        if (x.isFinite() && y.isFinite()) {
                            parsedPts.add(x to y)
                            maxCoord = maxOf(maxCoord, abs(x), abs(y))
                            val pr = if (pt.length() >= 3) pt.optDouble(2, 0.55).toFloat() else 0.55f
                            parsedPressures.add(if (pr.isFinite()) pr.coerceIn(0.08f, 1f) else 0.55f)
                        }
                    }
                }
            }
            if (parsedPts.size >= 2) {
                // Support normalized 0..1 coordinates automatically (used by Flexcil & mobile ink exporters!)
                val scaledPts = if (maxCoord in 0.001f..1.05f) {
                    parsedPts.map { (nx, ny) -> (nx * pageWidth) to (ny * pageHeight) }
                } else {
                    parsedPts
                }
                val toolStr = (obj.optString("tool") + " " + obj.optString("type") + " " + obj.optString("brush")).lowercase(Locale.US)
                val isHl = obj.optBoolean("isHighlighter", false) || toolStr.contains("highlight") || toolStr.contains("marker")
                val rawWidth = obj.optDouble("width", obj.optDouble("thickness", obj.optDouble("size", if (isHl) 24.0 else 3.5))).toFloat()
                val strokeW = rawWidth.coerceIn(if (isHl) 10f else 1.4f, if (isHl) 64f else 30f)
                val colVal = obj.opt("color")
                val argb = parseDynamicColor(colVal, if (isHl) 0xFFFFEA61.toInt() else 0xFF1A1E2E.toInt())
                encodePolylineToInkDoc(
                    points = scaledPts,
                    family = if (isHl) Brushes.HIGHLIGHTER else Brushes.PEN,
                    color = argb,
                    size = strokeW,
                    pressures = parsedPressures,
                )?.let { inkDoc ->
                    inksOut.getOrPut(pageIdx.coerceAtLeast(0)) { mutableListOf() }.add(inkDoc)
                }
            }
        }

        // Detect text note / memo objects
        val noteBody = obj.optString("memo").ifBlank { obj.optString("noteText") }.ifBlank { obj.optString("annotationText") }.trim()
        if (noteBody.length >= 2 && pageIdx >= 0) {
            notesOut.getOrPut(pageIdx) { mutableListOf() }.add(
                ItemDoc.Sticky(
                    x = 72f,
                    y = (80f + notesOut[pageIdx].orEmpty().size * 42f).coerceAtMost(pageHeight - 200f),
                    w = 260f,
                    h = 180f,
                    color = 0xFFFFF0A6.toInt(),
                    text = noteBody.take(1200),
                    collapsed = true,
                    title = "Imported Note",
                ),
            )
        }

        // Recurse into children (tracking per-page index inside "pages" arrays)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            when (val v = obj.opt(k)) {
                is JSONObject -> walkJsonObject(v, pageIdx, depth + 1, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
                is JSONArray -> {
                    val isPagesArr = k.equals("pages", true) || k.equals("pageList", true)
                    if (isPagesArr) {
                        for (pi in 0 until v.length().coerceAtMost(500)) {
                            val el = v.opt(pi)
                            if (el is JSONObject) {
                                walkJsonObject(el, pi, depth + 1, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
                            }
                        }
                    } else {
                        walkJsonArray(v, pageIdx, depth + 1, pageWidth, pageHeight, bookmarksOut, inksOut, notesOut)
                    }
                }
            }
        }
    }

    private fun extractPageIndex(obj: JSONObject): Int? {
        for (k in listOf("pageIndex", "page_index", "pageNo", "page_no", "pageNumber", "page_number", "page")) {
            if (!obj.has(k)) continue
            val v = obj.opt(k)
            if (v is Number) {
                val raw = v.toInt()
                // pageNumber / pageNo are often 1-based; pageIndex is 0-based
                return if (k.contains("Number", true) || k.contains("No", true)) (raw - 1).coerceAtLeast(0) else raw.coerceAtLeast(0)
            }
        }
        return null
    }

    /** Streams a SQLite sidecar entry directly to a temp file (no ByteArray RAM spike) and reads bookmarks/notes. */
    private fun parseSqliteZipEntry(
        context: Context,
        zip: ZipFile,
        entry: ZipEntry,
        bookmarksOut: MutableMap<Int, String>,
        notesOut: MutableMap<Int, MutableList<ItemDoc>>,
    ) {
        val tmp = File(context.cacheDir, "ext_import_${UUID.randomUUID()}.db")
        try {
            BufferedOutputStream(FileOutputStream(tmp), STREAM_BUF_SIZE).use { out ->
                zip.getInputStream(entry).use { ins ->
                    val buf = ByteArray(16 * 1024)
                    var copied = 0L
                    while (true) {
                        val n = ins.read(buf)
                        if (n <= 0) break
                        copied += n
                        if (copied > MAX_SQLITE_ENTRY_BYTES) return
                        out.write(buf, 0, n)
                    }
                    out.flush()
                }
            }
            if (!looksLikeSqlite(readHeaderBytes(tmp, 16))) return
            SQLiteDatabase.openDatabase(tmp.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val tables = ArrayList<String>()
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) tables += c.getString(0)
                }
                for (table in tables) {
                    val low = table.lowercase(Locale.US)
                    if (low.contains("bookmark")) {
                        runCatching {
                            db.rawQuery("SELECT * FROM \"$table\" LIMIT 500", null).use { c ->
                                val cols = c.columnNames.map { it.lowercase(Locale.US) }
                                val pageCol = cols.indexOfFirst { it.contains("page") }
                                val titleCol = cols.indexOfFirst { it.contains("title") || it.contains("name") || it.contains("label") }
                                if (pageCol >= 0) {
                                    while (c.moveToNext()) {
                                        val p = c.getInt(pageCol).coerceAtLeast(0)
                                        val t = if (titleCol >= 0) c.getString(titleCol).orEmpty().trim() else ""
                                        bookmarksOut.putIfAbsent(p, t.ifBlank { "Bookmark ${p + 1}" }.take(80))
                                    }
                                }
                            }
                        }
                    } else if (low.contains("memo") || low.contains("annotation") || low.contains("note")) {
                        runCatching {
                            db.rawQuery("SELECT * FROM \"$table\" LIMIT 200", null).use { c ->
                                val cols = c.columnNames.map { it.lowercase(Locale.US) }
                                val pageCol = cols.indexOfFirst { it.contains("page") }
                                val textCol = cols.indexOfFirst { it == "text" || it == "content" || it == "body" || it == "memo" }
                                if (textCol >= 0) {
                                    while (c.moveToNext()) {
                                        val body = c.getString(textCol).orEmpty().trim()
                                        if (body.length < 2) continue
                                        val p = if (pageCol >= 0) c.getInt(pageCol).coerceAtLeast(0) else 0
                                        notesOut.getOrPut(p) { mutableListOf() }.add(
                                            ItemDoc.Sticky(
                                                x = 72f,
                                                y = 90f,
                                                w = 260f,
                                                h = 180f,
                                                color = 0xFFFFF0A6.toInt(),
                                                text = body.take(1200),
                                                collapsed = true,
                                                title = "Imported Note",
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Non-standard or encrypted SQLite sidecar — ignore gracefully while keeping PDF/images.
        } finally {
            runCatching { tmp.delete() }
        }
    }

    internal fun encodePolylineToInkDoc(
        points: List<Pair<Float, Float>>,
        family: String,
        color: Int,
        size: Float,
        pressures: List<Float>? = null,
    ): ItemDoc.Ink? = runCatching {
        if (points.size < 2) return@runCatching null
        val batch = MutableStrokeInputBatch()
        var t = 0L
        var added = 0
        var lastX = Float.NaN
        var lastY = Float.NaN
        for (i in points.indices) {
            val (x, y) = points[i]
            if (!x.isFinite() || !y.isFinite()) continue
            if (x == lastX && y == lastY) continue
            val pr = pressures?.getOrNull(i)?.coerceIn(0.08f, 1.0f) ?: 0.55f
            val ok = runCatching {
                batch.add(InputToolType.STYLUS, x, y, t, 0f, pr, 0f, 0f)
            }.isSuccess
            if (ok) {
                added++
                lastX = x
                lastY = y
                t += 8L
            }
        }
        if (added < 2) return@runCatching null
        val encoded = InkCodec.encodeInputs(batch)
        ItemDoc.Ink(
            inputs = encoded,
            brush = BrushDoc(family = family, color = color, size = size, epsilon = 0.1f),
        )
    }.getOrNull()

    private fun looksLikeJson(bytes: ByteArray): Boolean {
        if (bytes.isEmpty() || bytes.size > 12_000_000) return false
        for (b in bytes) {
            val ch = b.toInt().toChar()
            if (ch.isWhitespace()) continue
            return ch == '{' || ch == '['
        }
        return false
    }

    private fun looksLikeSqlite(bytes: ByteArray): Boolean =
        bytes.size >= 16 && String(bytes, 0, 15, Charsets.US_ASCII) == "SQLite format 3"

    private fun parseXournalColor(raw: String, defaultColor: Int = 0xFF1A1E2E.toInt()): Int {
        val c = raw.trim().lowercase(Locale.US)
        if (c.isEmpty()) return defaultColor
        return when (c) {
            "black" -> 0xFF1A1E2E.toInt()
            "blue" -> 0xFF2563EB.toInt()
            "red" -> 0xFFDC2626.toInt()
            "green" -> 0xFF16A34A.toInt()
            "gray", "grey" -> 0xFF6B7280.toInt()
            "lightblue" -> 0xFF38BDF8.toInt()
            "lightgreen" -> 0xFF4ADE80.toInt()
            "magenta" -> 0xFFD946EF.toInt()
            "orange" -> 0xFFF97316.toInt()
            "yellow" -> 0xFFFFEA61.toInt()
            "white" -> 0xFFFFFFFF.toInt()
            else -> {
                if (c.startsWith("#")) {
                    val hex = c.removePrefix("#")
                    when (hex.length) {
                        8 -> {
                            // Xournal uses #RRGGBBAA -> convert to Android ARGB
                            val r = hex.substring(0, 2).toIntOrNull(16) ?: return defaultColor
                            val g = hex.substring(2, 4).toIntOrNull(16) ?: return defaultColor
                            val b = hex.substring(4, 6).toIntOrNull(16) ?: return defaultColor
                            val a = hex.substring(6, 8).toIntOrNull(16) ?: 255
                            (a shl 24) or (r shl 16) or (g shl 8) or b
                        }
                        6 -> runCatching { Color.parseColor("#$hex") }.getOrDefault(defaultColor)
                        else -> defaultColor
                    }
                } else defaultColor
            }
        }
    }

    private fun parseDynamicColor(value: Any?, defaultColor: Int): Int = when (value) {
        is Number -> {
            val v = value.toLong()
            if (v in 0L..0xFFFFFFL) (0xFF000000L or v).toInt() else v.toInt()
        }
        is String -> parseXournalColor(value, defaultColor)
        else -> defaultColor
    }

    private fun naturalSortKey(path: String): String =
        Regex("\\d+").replace(path.lowercase(Locale.US)) { m -> m.value.padStart(8, '0') }
}
