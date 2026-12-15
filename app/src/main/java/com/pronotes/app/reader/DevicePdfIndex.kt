package com.pronotes.app.reader

import java.io.File

internal data class DeviceBook(val file: File, val modified: Long, val bytes: Long) {
    val title = file.nameWithoutExtension
    val identity = java.util.UUID.nameUUIDFromBytes((file.path + ":" + modified + ":" + bytes).toByteArray()).toString()
}

internal fun indexDeviceBooks(roots: List<File>, checkActive: () -> Unit): List<DeviceBook> {
    val found = mutableListOf<DeviceBook>()
    val seen = hashSetOf<String>()
    for (root in roots.distinct()) {
        val pending = ArrayDeque<File>()
        pending.add(root)
        while (pending.isNotEmpty()) {
            checkActive()
            val dir = pending.removeFirst()
            val path = runCatching { dir.canonicalPath }.getOrNull() ?: continue
            if (!seen.add(path)) continue
            val children = runCatching { dir.listFiles() }.getOrNull() ?: continue
            for (f in children) {
                checkActive()
                if (f.name.startsWith('.') || f.name.equals("Android", true)) continue
                if (runCatching { java.nio.file.Files.isSymbolicLink(f.toPath()) }.getOrDefault(true)) continue
                if (f.isDirectory) pending.add(f)
                else if (f.extension.equals("pdf", true) && f.isFile && f.canRead() && f.length() > 0L) {
                    found += DeviceBook(f, f.lastModified(), f.length())
                }
            }
        }
    }
    return found.sortedByDescending { it.modified }
}
