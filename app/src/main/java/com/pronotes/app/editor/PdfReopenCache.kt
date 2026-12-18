package com.pronotes.app.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.pronotes.app.data.SecureVault
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

/**
 * A private, encrypted, bounded cache of PDF background rasters (never annotations).
 * The source fingerprint, renderer strategy and dimensions invalidate stale entries.
 * Failure to read/write a cache entry never prevents opening the original PDF.
 */
internal class PdfReopenCache(private val context: Context, source: File) {
    private val folder = File(context.cacheDir, "pdf-reopen-v1")
    private val fingerprint = digest("${source.absolutePath}|${source.length()}|${source.lastModified()}")
    private fun entry(index: Int, width: Int, height: Int, strategy: String) =
        File(folder, "$fingerprint-$index-$width-$height-$strategy.bin")

    fun read(index: Int, width: Int, height: Int, strategy: String): Bitmap? = synchronized(lock) {
        val file = entry(index, width, height, strategy)
        if (!file.isFile || file.length() !in 1L..MAX_ENTRY_BYTES) return@synchronized null
        val bitmap = runCatching {
            val data = SecureVault.decryptLocalBytes(context, file.readBytes())
            BitmapFactory.decodeByteArray(data, 0, data.size)?.takeIf {
                it.width == width && it.height == height
            }?.also { file.setLastModified(System.currentTimeMillis()) }
        }.getOrNull()
        if (bitmap == null) file.delete()
        bitmap
    }

    fun write(index: Int, width: Int, height: Int, strategy: String, bitmap: Bitmap) {
        // Keep disk work small; high-resolution detail tiles are deliberately not persisted.
        if (bitmap.width != width || bitmap.height != height || bitmap.allocationByteCount > 16 * 1024 * 1024) return
        // Do not delay returning the freshly rendered page. Bound pending bitmaps.
        writer.execute { persist(index, width, height, strategy, bitmap) }
    }

    private fun persist(index: Int, width: Int, height: Int, strategy: String, bitmap: Bitmap) {
        runCatching {
            val file = entry(index, width, height, strategy)
            if (file.isFile) return
            val png = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)) return
            val encrypted = SecureVault.encryptLocalBytes(context, png.toByteArray())
            if (encrypted.size.toLong() > MAX_ENTRY_BYTES) return
            synchronized(lock) {
                folder.mkdirs()
                val temp = File.createTempFile("raster-", ".tmp", folder)
                try {
                    temp.writeBytes(encrypted)
                    if (!temp.renameTo(file)) return@synchronized
                    prune()
                } finally {
                    temp.delete()
                }
            }
        }
    }

    private fun prune() {
        val entries = folder.listFiles()?.filter { it.extension == "bin" }?.sortedBy { it.lastModified() }.orEmpty()
        var size = entries.sumOf { it.length() }
        for (file in entries) {
            if (size <= MAX_CACHE_BYTES) break
            val length = file.length()
            if (file.delete()) size -= length
        }
    }

    private companion object {
        val lock = Any()
        val writer = java.util.concurrent.ThreadPoolExecutor(
            1, 1, 15L, java.util.concurrent.TimeUnit.SECONDS,
            java.util.concurrent.ArrayBlockingQueue<Runnable>(2),
            java.util.concurrent.ThreadPoolExecutor.DiscardPolicy(),
        ).apply { allowCoreThreadTimeOut(true) }
        const val MAX_CACHE_BYTES = 96L * 1024 * 1024
        const val MAX_ENTRY_BYTES = 12L * 1024 * 1024
        fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
