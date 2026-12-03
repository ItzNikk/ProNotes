package com.pronotes.app.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Modular PDF Power Pack utilities (Merge, Split/Extract, Compress) powered by Android's
 * native PdfRenderer + PdfDocument without inflating base APK binary size.
 */
object PdfToolsPack {
    suspend fun mergePdfs(context: Context, inputUris: List<Uri>, outFile: File): Boolean =
        withContext(Dispatchers.IO) {
            if (inputUris.isEmpty()) return@withContext false
            runCatching {
                val outDoc = PdfDocument()
                var pageNum = 1
                for (uri in inputUris) {
                    val temp = File.createTempFile("merge_src", ".pdf", context.cacheDir)
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        FileOutputStream(temp).use { out -> inp.copyTo(out) }
                    }
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { srcPage ->
                                    val info = PdfDocument.PageInfo.Builder(srcPage.width, srcPage.height, pageNum++).create()
                                    val destPage = outDoc.startPage(info)
                                    val bmp = Bitmap.createBitmap(srcPage.width, srcPage.height, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(android.graphics.Color.WHITE)
                                    srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    destPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                                    bmp.recycle()
                                    outDoc.finishPage(destPage)
                                }
                            }
                        }
                    }
                    temp.delete()
                }
                FileOutputStream(outFile).use { outDoc.writeTo(it) }
                outDoc.close()
                true
            }.getOrDefault(false)
        }

    suspend fun compressPdf(context: Context, srcUri: Uri, outFile: File, scale: Float = 0.72f): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val temp = File.createTempFile("comp_src", ".pdf", context.cacheDir)
                context.contentResolver.openInputStream(srcUri)?.use { inp ->
                    FileOutputStream(temp).use { out -> inp.copyTo(out) }
                }
                val outDoc = PdfDocument()
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { srcPage ->
                                val w = (srcPage.width * scale).toInt().coerceAtLeast(100)
                                val h = (srcPage.height * scale).toInt().coerceAtLeast(100)
                                val info = PdfDocument.PageInfo.Builder(w, h, i + 1).create()
                                val destPage = outDoc.startPage(info)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                destPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                                bmp.recycle()
                                outDoc.finishPage(destPage)
                            }
                        }
                    }
                }
                temp.delete()
                FileOutputStream(outFile).use { outDoc.writeTo(it) }
                outDoc.close()
                true
            }.getOrDefault(false)
        }
}
