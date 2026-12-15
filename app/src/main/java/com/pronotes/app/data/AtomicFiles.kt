package com.pronotes.app.data

import android.content.ComponentCallbacks2
import android.content.Context
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.lang.ref.WeakReference
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Collections

/**
 * Centralized atomic file persistence helper.
 * Always writes to a sibling temporary file, flushes/syncs the descriptor, and atomically replaces
 * [target], checking move errors rather than ignoring `File.renameTo` results.
 */
object AtomicFiles {
    fun writeTextAtomic(target: File, content: String) {
        writeBytesAtomic(target) { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        }
    }

    fun writeTextAutoEncrypted(context: Context?, target: File, content: String, encrypt: Boolean) {
        if (!encrypt) {
            writeTextAtomic(target, content)
            return
        }
        val encrypted = SecureVault.encryptLocalBytes(context, content.toByteArray(Charsets.UTF_8))
        writeBytesAtomic(target) { out ->
            out.write(encrypted)
        }
    }

    fun readTextAutoDecrypted(context: Context?, target: File): String {
        if (!target.exists()) return ""
        val raw = target.readBytes()
        val plain = if (SecureVault.isEncryptedLocalBytes(raw)) {
            SecureVault.decryptLocalBytes(context, raw)
        } else {
            raw
        }
        return String(plain, Charsets.UTF_8)
    }

    /**
     * Streams JSON serialization directly to disk (or into a compact UTF-8 byte buffer when encrypting),
     * avoiding giant intermediate UTF-16 String allocations that can trigger OutOfMemoryError on large notebooks.
     */
    @OptIn(ExperimentalSerializationApi::class)
    fun <T> writeJsonAutoEncrypted(
        context: Context?,
        target: File,
        json: Json,
        serializer: SerializationStrategy<T>,
        value: T,
        encrypt: Boolean,
    ) {
        if (!encrypt) {
            writeBytesAtomic(target) { out ->
                val bos = BufferedOutputStream(out, 32 * 1024)
                json.encodeToStream(serializer, value, bos)
                bos.flush()
            }
            return
        }
        val baos = ByteArrayOutputStream(16 * 1024)
        json.encodeToStream(serializer, value, baos)
        val encrypted = SecureVault.encryptLocalBytes(context, baos.toByteArray())
        writeBytesAtomic(target) { out ->
            out.write(encrypted)
        }
    }

    /**
     * Streams JSON deserialization directly from disk for plaintext files, and decodes directly from
     * decrypted UTF-8 bytes without allocating an intermediate String for encrypted files.
     */
    @OptIn(ExperimentalSerializationApi::class)
    fun <T> readJsonAutoDecrypted(
        context: Context?,
        target: File,
        json: Json,
        deserializer: DeserializationStrategy<T>,
    ): T {
        // Most page files are small. Probe and decode through the same open descriptor.
        val raw = BufferedInputStream(FileInputStream(target), 4096).use { input ->
            val header = ByteArray(24)
            input.mark(header.size)
            val count = input.read(header)
            input.reset()
            if (count < header.size || !SecureVault.isEncryptedLocalBytes(header)) {
                return json.decodeFromStream(deserializer, input)
            }
            input.readBytes()
        }
        val plain = SecureVault.decryptLocalBytes(context, raw)
        return ByteArrayInputStream(plain).use { bais ->
            json.decodeFromStream(deserializer, bais)
        }
    }

    fun writeBytesAtomic(target: File, writer: (OutputStream) -> Unit) {
        val parent = target.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val tmp = File(parent ?: File("."), "${target.name}.${System.nanoTime()}.tmp")
        try {
            FileOutputStream(tmp).use { fos ->
                writer(fos)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            moveAtomically(tmp, target)
        } catch (t: Throwable) {
            runCatching { tmp.delete() }
            throw t
        }
    }

    fun moveAtomically(source: File, target: File) {
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }
}

/**
 * Global registry of evictable bitmap/PDF/thumbnail caches notified by [android.app.Application.onTrimMemory]
 * and [android.app.Application.onLowMemory].
 */
object MemoryTrimRegistry {
    fun interface Listener {
        fun onTrimMemory(level: Int)
    }

    private val listeners = Collections.synchronizedList(ArrayList<WeakReference<Listener>>())

    fun register(listener: Listener) {
        synchronized(listeners) {
            listeners.removeAll { it.get() == null }
            if (listeners.none { it.get() === listener }) {
                listeners.add(WeakReference(listener))
            }
        }
    }

    @Suppress("DEPRECATION")
    fun dispatch(level: Int) {
        val active = synchronized(listeners) {
            listeners.removeAll { it.get() == null }
            listeners.mapNotNull { it.get() }
        }
        for (l in active) {
            runCatching { l.onTrimMemory(level) }
        }
    }

    @Suppress("DEPRECATION")
    fun isCriticalLevel(level: Int): Boolean =
        level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || level == ComponentCallbacks2.TRIM_MEMORY_COMPLETE
}
