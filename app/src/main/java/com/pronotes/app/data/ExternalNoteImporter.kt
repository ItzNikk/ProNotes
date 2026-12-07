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
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream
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
            PDDocument.load(pdfFile).use { doc ->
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

                // Persist the cleaned copy of the PDF only if interactive annotations were promoted to ProNotes items
                if (strippedAnyAnnotation && !doc.isEncrypted) {
                    val tempClean = File(pdfFile.parentFile, "${pdfFile.name}.clean.tmp")
                    runCatching {
                        doc.save(tempClean)
                        if (tempClean.exists() && tempClean.length() > 128L) {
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

    /**
     * Imports external note-app archives (.flx, .flex, .goodnotes, .xopp, .xoj, .note, .sdocx, .zip)
     * directly into editable ProNotes pages, preserving embedded PDFs, handwriting/ink strokes,
     * highlights, text notes, images, and bookmarks wherever present.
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

        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read $displayName")

        // 1. Xournal++ / Xournal (.xopp, .xoj) — GZIP or plain XML
        if (ext == "xopp" || ext == "xoj" || isGzip(rawBytes)) {
            val xmlBytes = if (isGzip(rawBytes)) {
                runCatching { GZIPInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() } }.getOrElse { rawBytes }
            } else {
                rawBytes
            }
            val parsed = parseXournalXml(xmlBytes, saveAssetBytes)
            if (parsed != null && parsed.pages.isNotEmpty()) {
                return parsed.copy(title = title, sourceApp = "Xournal++")
            }
        }

        // 2. Direct PDF disguised under another extension
        if (rawBytes.size >= 5 && String(rawBytes, 0, 5, Charsets.US_ASCII) == "%PDF-") {
            AtomicFiles.writeBytesAtomic(targetPdfFile) { it.write(rawBytes) }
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
        if (isZip(rawBytes)) {
            return importZipNoteArchive(
                context = context,
                rawBytes = rawBytes,
                title = title,
                sourceApp = sourceApp,
                targetPdfFile = targetPdfFile,
                saveAssetBytes = saveAssetBytes,
                onProgress = onProgress,
            )
        }

        // Fallback: try reading as plain text/JSON
        val text = runCatching { rawBytes.toString(Charsets.UTF_8) }.getOrDefault("")
        val fallbackPage = PageDoc(
            id = UUID.randomUUID().toString(),
            width = PageSize.WIDTH,
            height = PageSize.HEIGHT,
            paper = PaperStyle.RULED,
            items = if (text.isNotBlank()) {
                listOf(ItemDoc.Text(text.take(4000), 64f, 84f, 24f, 0xFF1A1E2E.toInt()))
            } else emptyList(),
        )
        return ExternalImportResult(title, listOf(fallbackPage), hasPdfBackground = false, sourceApp = sourceApp)
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun isGzip(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()

    private fun loadAndEnrichPdfFile(
        context: Context,
        pdfFile: File,
        title: String,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)?,
    ): Pair<List<PageDoc>, PdfEnrichmentStats> {
        val pages = ArrayList<PageDoc>()
        PdfRenderer(ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
            val total = r.pageCount.coerceAtLeast(1)
            onProgress?.invoke(title, 0, total)
            for (i in 0 until r.pageCount) {
                r.openPage(i).use { p ->
                    val k = (PageSize.WIDTH / minOf(p.width, p.height).toFloat()).coerceIn(1f, 4f)
                    pages += PageDoc(UUID.randomUUID().toString(), p.width * k, p.height * k, PaperStyle.BLANK, pdfPage = i)
                }
                if ((i + 1) % 4 == 0 || i == r.pageCount - 1) {
                    onProgress?.invoke(title, i + 1, total)
                }
            }
        }
        return enrichPdfPagesWithAnnotationsAndBookmarks(context, pdfFile, pages)
    }

    private fun importZipNoteArchive(
        context: Context,
        rawBytes: ByteArray,
        title: String,
        sourceApp: String,
        targetPdfFile: File,
        saveAssetBytes: (ByteArray, String) -> String?,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)?,
    ): ExternalImportResult {
        val entries = readZipEntriesSafe(rawBytes)
        if (entries.isEmpty()) {
            return ExternalImportResult(
                title = title,
                pages = listOf(PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED)),
                hasPdfBackground = false,
                sourceApp = sourceApp,
            )
        }

        // Check if a .xopp sits inside the zip
        val xoppEntry = entries.entries.firstOrNull { (k, _) ->
            val low = k.lowercase(Locale.US)
            low.endsWith(".xopp") || low.endsWith(".xoj")
        }
        if (xoppEntry != null) {
            val xBytes = if (isGzip(xoppEntry.value)) {
                runCatching { GZIPInputStream(ByteArrayInputStream(xoppEntry.value)).use { it.readBytes() } }.getOrElse { xoppEntry.value }
            } else xoppEntry.value
            parseXournalXml(xBytes, saveAssetBytes)?.let { parsed ->
                if (parsed.pages.isNotEmpty()) return parsed.copy(title = title)
            }
        }

        // 1. Look for embedded PDF(s) — Flexcil (.flx/.flex), GoodNotes (.goodnotes), Notability (.note)
        val pdfEntry = entries.entries
            .filter { (name, data) ->
                name.lowercase(Locale.US).endsWith(".pdf") ||
                    (data.size >= 5 && String(data, 0, 5, Charsets.US_ASCII) == "%PDF-")
            }
            .maxByOrNull { it.value.size }

        var hasPdf = false
        var stats = PdfEnrichmentStats()
        val pages = ArrayList<PageDoc>()

        if (pdfEntry != null) {
            AtomicFiles.writeBytesAtomic(targetPdfFile) { it.write(pdfEntry.value) }
            val loaded = runCatching { loadAndEnrichPdfFile(context, targetPdfFile, title, onProgress) }.getOrNull()
            if (loaded != null && loaded.first.isNotEmpty()) {
                pages.addAll(loaded.first)
                stats = loaded.second
                hasPdf = true
            }
        }

        // 2. Parse app metadata / bookmarks / vector strokes / notes from JSON and SQLite sidecars
        val sidecarBookmarks = LinkedHashMap<Int, String>()
        val sidecarInks = LinkedHashMap<Int, MutableList<ItemDoc.Ink>>()
        val sidecarNotes = LinkedHashMap<Int, MutableList<ItemDoc>>()

        for ((entryName, bytes) in entries) {
            val low = entryName.lowercase(Locale.US)
            when {
                low.endsWith(".json") || looksLikeJson(bytes) -> {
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
                low.endsWith(".sqlite") || low.endsWith(".db") || looksLikeSqlite(bytes) -> {
                    parseSqliteNoteSidecar(context, bytes, sidecarBookmarks, sidecarNotes)
                }
            }
        }

        // 3. If no embedded PDF existed, build pages from embedded page images (e.g. Samsung Notes / GoodNotes / Flexcil note export)
        if (pages.isEmpty()) {
            val imageEntries = entries.entries
                .filter { (name, data) ->
                    val low = name.lowercase(Locale.US)
                    val isImgExt = low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".webp")
                    val notThumb = !low.contains("thumb") && !low.contains("icon") && !low.contains("preview")
                    isImgExt && notThumb && data.size > 4_096
                }
                .sortedWith(compareBy { naturalSortKey(it.key) })

            if (imageEntries.isNotEmpty()) {
                for ((idx, entry) in imageEntries.withIndex()) {
                    onProgress?.invoke(title, idx + 1, imageEntries.size)
                    val imgExt = entry.key.substringAfterLast('.', "png").lowercase(Locale.US)
                    val savedName = saveAssetBytes(entry.value, imgExt) ?: continue
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(entry.value, 0, entry.value.size, opts)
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

    /** Lossless Xournal++ (.xopp / .xoj) XML parser: pages, paper style, strokes, highlights, text & base64 images. */
    internal fun parseXournalXml(
        xmlBytes: ByteArray,
        saveAssetBytes: (ByteArray, String) -> String?,
    ): ExternalImportResult? = runCatching {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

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

    /** Safely reads bookmarks & text notes from embedded SQLite databases (used by Flexcil backups & Samsung Notes). */
    private fun parseSqliteNoteSidecar(
        context: Context,
        dbBytes: ByteArray,
        bookmarksOut: MutableMap<Int, String>,
        notesOut: MutableMap<Int, MutableList<ItemDoc>>,
    ) {
        val tmp = File(context.cacheDir, "ext_import_${UUID.randomUUID()}.db")
        try {
            tmp.writeBytes(dbBytes)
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

    private fun readZipEntriesSafe(bytes: ByteArray): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        var totalBytes = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null && map.size < 400) {
                val safeName = entry.name.replace('\\', '/')
                if (!entry.isDirectory && !safeName.contains("..") && entry.size < 60_000_000L && totalBytes < 140_000_000L) {
                    val data = zis.readBytes()
                    totalBytes += data.size
                    map[safeName] = data
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return map
    }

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
