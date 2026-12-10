package com.pronotes.app.editor

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Lossless PDF utilities (Merge, High-Quality Compress) powered by PDFBox so merged PDFs
 * retain 100% of their original vector text, fonts, paths, and embedded image fidelity.
 */
object PdfToolsPack {
    /**
     * Losslessly merges [inputFiles] into [outFile] using PDFBox without rasterizing pages.
     * Preserves original vector text, selectable content, fonts, and embedded images.
     */
    fun mergePdfFiles(inputFiles: List<File>, outFile: File): Boolean {
        if (inputFiles.isEmpty()) return false
        return runCatching {
            PdfColorPipeline.ensurePdfBoxInitialized()
            val memSetting = MemoryUsageSetting.setupTempFileOnly()
            val merger = PDFMergerUtility()
            val outDoc = PDDocument(memSetting)
            try {
                for (file in inputFiles) {
                    if (!file.exists() || file.length() <= 0L) continue
                    PDDocument.load(file, memSetting).use { srcDoc ->
                        merger.appendDocument(outDoc, srcDoc)
                    }
                }
                if (outDoc.numberOfPages == 0) return false
                outFile.parentFile?.mkdirs()
                outDoc.save(outFile)
                true
            } finally {
                runCatching { outDoc.close() }
            }
        }.getOrDefault(false)
    }

    suspend fun mergePdfs(context: Context, inputUris: List<Uri>, outFile: File): Boolean =
        withContext(Dispatchers.IO) {
            if (inputUris.isEmpty()) return@withContext false
            PdfColorPipeline.init(context.applicationContext)
            val temps = ArrayList<File>(inputUris.size)
            try {
                for (uri in inputUris) {
                    val temp = File.createTempFile("merge_src", ".pdf", context.cacheDir)
                    temps += temp
                    val input = context.contentResolver.openInputStream(uri) ?: return@withContext false
                    input.use { inp ->
                        FileOutputStream(temp).use { out -> inp.copyTo(out) }
                    }
                }
                mergePdfFiles(temps, outFile)
            } catch (_: Throwable) {
                false
            } finally {
                temps.forEach { runCatching { it.delete() } }
            }
        }

    /**
     * Re-encodes a PDF at a clean readable resolution (preserving exact page dimensions in points
     * and full sRGB color accuracy) with tuned JPEG compression so text stays legible.
     */
    suspend fun compressPdf(context: Context, srcUri: Uri, outFile: File, scale: Float = 0.72f): Boolean =
        withContext(Dispatchers.IO) {
            PdfColorPipeline.init(context.applicationContext)
            PdfColorPipeline.ensurePdfBoxInitialized()
            val temp = File.createTempFile("comp_src", ".pdf", context.cacheDir)
            try {
                val input = context.contentResolver.openInputStream(srcUri) ?: return@withContext false
                input.use { inp ->
                    FileOutputStream(temp).use { out -> inp.copyTo(out) }
                }
                val memSetting = MemoryUsageSetting.setupTempFileOnly()
                val pdfPages = PdfPages(temp)
                val outDoc = PDDocument(memSetting)
                try {
                    PDDocument.load(temp, memSetting).use { srcDoc ->
                        val effectiveScale = (scale.coerceIn(0.5f, 1.0f) * 2.5f).coerceIn(1.5f, 2.8f)
                        val jpegQuality = (0.76f + (scale.coerceIn(0.5f, 1.0f) - 0.5f) * 0.24f).coerceIn(0.76f, 0.90f)
                        for (i in 0 until srcDoc.numberOfPages) {
                            val srcPage = srcDoc.getPage(i)
                            val box = srcPage.cropBox ?: srcPage.mediaBox
                            val rot = ((srcPage.rotation % 360) + 360) % 360
                            val visW = if (rot == 90 || rot == 270) box.height else box.width
                            val visH = if (rot == 90 || rot == 270) box.width else box.height
                            val rawW = (visW * effectiveScale).coerceAtLeast(360f)
                            val rawH = (visH * effectiveScale).coerceAtLeast(360f)
                            val clamp = minOf(1f, 2400f / maxOf(rawW, rawH))
                            val renderW = (rawW * clamp).toInt().coerceAtLeast(360)
                            val renderH = (rawH * clamp).toInt().coerceAtLeast(360)
                            val bmp = pdfPages.render(i, renderW, renderH, useCache = false) ?: continue
                            try {
                                val destPage = PDPage(PDRectangle(visW, visH))
                                outDoc.addPage(destPage)
                                val pdImg = JPEGFactory.createFromImage(outDoc, bmp, jpegQuality)
                                PDPageContentStream(outDoc, destPage).use { cs ->
                                    cs.drawImage(pdImg, 0f, 0f, visW, visH)
                                }
                            } finally {
                                bmp.recycle()
                            }
                        }
                    }
                    if (outDoc.numberOfPages == 0) return@withContext false
                    outFile.parentFile?.mkdirs()
                    outDoc.save(outFile)
                    true
                } finally {
                    runCatching { outDoc.close() }
                    runCatching { pdfPages.close() }
                }
            } catch (_: Throwable) {
                false
            } finally {
                runCatching { temp.delete() }
            }
        }
}
