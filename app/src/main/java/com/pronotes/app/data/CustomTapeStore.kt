package com.pronotes.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID

/**
 * Persists user-imported custom tape textures permanently inside app-private storage
 * (`filesDir/custom_tapes/`) at crisp high resolution so imported tapes stay available
 * across all notebooks and sessions without blur or pixelation.
 */
object CustomTapeStore {
    private const val DIR_NAME = "custom_tapes"
    private const val MAX_IMPORT_DIM = 4096
    private const val MAX_TAPE_COUNT = 48

    @Volatile
    private var cachedBaseDir: File? = null

    fun baseDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
            cachedBaseDir = this
        }

    fun resolveBaseDir(noteDir: File?): File? {
        cachedBaseDir?.let { if (it.exists()) return it }
        val appFiles = noteDir?.parentFile?.parentFile ?: return null
        return File(appFiles, DIR_NAME).takeIf { it.exists() }
    }

    private fun safeTapeFile(dir: File, fileName: String): File? {
        val clean = fileName.trim()
        if (clean.isEmpty() || clean.contains('/') || clean.contains('\\') || clean.contains("..")) return null
        if (!clean.endsWith(".png", ignoreCase = true) && !clean.endsWith(".jpg", ignoreCase = true) && !clean.endsWith(".webp", ignoreCase = true)) {
            return null
        }
        val candidate = File(dir, clean)
        val baseCanon = runCatching { dir.canonicalPath }.getOrNull() ?: return null
        val candCanon = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!candCanon.startsWith(baseCanon + File.separator)) return null
        return candidate
    }

    fun listTapes(context: Context): List<String> {
        val dir = baseDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".png", true) || it.name.endsWith(".jpg", true) || it.name.endsWith(".webp", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.name }
            .orEmpty()
    }

    private fun decodeUriHighQuality(appCtx: Context, uri: Uri, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 28) {
            val decoded = runCatching {
                val src = android.graphics.ImageDecoder.createSource(appCtx.contentResolver, uri)
                android.graphics.ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val longest = maxOf(w, h)
                    if (longest > maxDim) {
                        val scale = maxDim.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appCtx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = appCtx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null
        val orient = runCatching {
            appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                android.media.ExifInterface(stream).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: android.media.ExifInterface.ORIENTATION_NORMAL
        return applyExifOrientation(raw, orient)
    }

    private fun applyExifOrientation(raw: Bitmap, orient: Int): Bitmap {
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

    fun importTape(context: Context, uri: Uri): String? {
        val dir = baseDir(context)
        val appCtx = context.applicationContext
        val decoded = runCatching { decodeUriHighQuality(appCtx, uri, MAX_IMPORT_DIM) }.getOrNull() ?: return null

        val finalBmp = try {
            val longest = maxOf(decoded.width, decoded.height)
            if (longest > MAX_IMPORT_DIM) {
                val ratio = MAX_IMPORT_DIM.toFloat() / longest.toFloat()
                val nw = (decoded.width * ratio).toInt().coerceAtLeast(16)
                val nh = (decoded.height * ratio).toInt().coerceAtLeast(16)
                Bitmap.createScaledBitmap(decoded, nw, nh, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        } catch (_: Throwable) {
            decoded.recycle()
            return null
        }

        val fileName = "tape_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png"
        val outFile = safeTapeFile(dir, fileName) ?: run {
            finalBmp.recycle()
            return null
        }
        val saved = runCatching {
            outFile.outputStream().use { out ->
                finalBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }.getOrDefault(false)
        finalBmp.recycle()
        if (!saved) {
            outFile.delete()
            return null
        }

        // Trim very old entries only if the user exceeds the generous cap.
        val all = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()
        if (all.size > MAX_TAPE_COUNT) {
            all.drop(MAX_TAPE_COUNT).forEach { runCatching { it.delete() } }
        }
        return fileName
    }

    fun loadBitmap(context: Context, fileName: String, maxDim: Int = 4096): Bitmap? =
        loadBitmapFromDir(baseDir(context), fileName, maxDim)

    fun loadBitmapForRenderer(noteDir: File?, fileName: String, maxDim: Int = 4096): Bitmap? {
        val dir = resolveBaseDir(noteDir) ?: return null
        return loadBitmapFromDir(dir, fileName, maxDim)
    }

    private fun loadBitmapFromDir(dir: File, fileName: String, maxDim: Int): Bitmap? {
        val file = safeTapeFile(dir, fileName) ?: return null
        if (!file.exists()) return null
        if (Build.VERSION.SDK_INT >= 28) {
            val decoded = runCatching {
                val src = android.graphics.ImageDecoder.createSource(file)
                android.graphics.ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val longest = maxOf(w, h)
                    if (longest > maxDim) {
                        val scale = maxDim.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / (sample * 2) >= maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun deleteTape(context: Context, fileName: String): Boolean {
        val file = safeTapeFile(baseDir(context), fileName) ?: return false
        return runCatching { file.delete() }.getOrDefault(false)
    }
}
