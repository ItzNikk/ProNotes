package com.pronotes.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.pronotes.app.editor.InkCodec
import com.pronotes.app.editor.Page
import com.pronotes.app.editor.PageRenderer
import com.pronotes.app.editor.PdfPages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.OutputStream
import java.util.UUID

// A plain PDF page needs only its original geometry until the first edit.
@Serializable
private data class PdfBasePage(val index: Int, val width: Float, val height: Float) {
    fun toDoc(id: String) = PageDoc(id, width, height, PaperStyle.BLANK, pdfPage = index)
}

@Serializable
private data class PagesManifest(
    val version: Int = 2,
    val updatedAt: Long = 0L,
    val pageIds: List<String> = emptyList(),
    val pdfBase: Map<String, PdfBasePage> = emptyMap(),
)

data class BatchImportResult(
    val createdNoteIds: List<String>,
    val createdFoldersCount: Int = 0,
    val skippedCount: Int = 0,
)

/**
 * File-based storage:
 *   files/library.json                   folders + notebook metadata
 *   files/notes/<id>/note.json           consolidated pages snapshot
 *   files/notes/<id>/pages.index.json    ordered page IDs for incremental loading
 *   files/notes/<id>/pages/<pid>.json    single-page document for fast incremental saves
 *   files/notes/<id>/source.pdf          imported PDF (optional)
 *   files/notes/<id>/thumb.png           first-page thumbnail
 *   files/notes/<id>/img_*.png           inserted images
 */
class Repository private constructor(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val root = File(context.filesDir, "notes").apply { mkdirs() }
    private val indexFile = File(context.filesDir, "library.json")
    private val lock = Mutex()
    private val saveLock = Mutex()
    private val thumbSeen = HashMap<String, Page>()
    // Keeps recently opened/created/imported notebooks hot in RAM so reopening takes < 1 ms.
    private val pagesCache = object : android.util.LruCache<String, List<Page>>(8) {}

    /** Outlives screens, so a save started on exit still finishes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val isFirstInstall = !indexFile.exists()
    private val _library = MutableStateFlow(loadIndex())
    val library: StateFlow<LibraryIndex> = _library

    init {
        MemoryTrimRegistry.register { level ->
            if (MemoryTrimRegistry.isCriticalLevel(level)) {
                pagesCache.evictAll()
            } else {
                pagesCache.trimToSize(3)
            }
        }
        appScope.launch {
            runCatching {
                if (isFirstInstall && _library.value.notebooks.isEmpty()) {
                    seedPreloadedWelcomeNotebook()
                }
                purgeTrash()
            }
        }
    }

    private suspend fun seedPreloadedWelcomeNotebook() {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val page1 = PageDoc(
            id = UUID.randomUUID().toString(),
            width = PageSize.WIDTH,
            height = PageSize.HEIGHT,
            paper = PaperStyle.CORNELL,
            items = listOf(
                ItemDoc.Text(
                    text = "Welcome to Pro Notes",
                    x = 76f,
                    y = 74f,
                    size = 38f,
                    color = 0xFF1E293B.toInt(),
                    font = "SANS",
                    bold = true
                ),
                ItemDoc.Text(
                    text = "• Write Box: Tap the Text tool to handwrite in a ruled box that converts to live text, or type directly.\n" +
                        "• Keyboard Mode: Tap the Keyboard icon in the top bar for full-page rich note typing.\n" +
                        "• Eraser Filters: Choose whether to erase pen ink, highlighter, shapes, text, stickies, or images.\n" +
                        "• Multi-Format Import: Import PDF, Word (.docx), PowerPoint (.pptx), Excel/Sheets (.xlsx/.csv), and EPUB.\n" +
                        "• Kindle Mode: Enjoy curved page-turn physics with optional paper-turn audio.",
                    x = 76f,
                    y = 148f,
                    size = 24f,
                    color = 0xFF334155.toInt(),
                    font = "SANS"
                ),
                ItemDoc.WriteBox(
                    x = 76f,
                    y = 430f,
                    w = 760f,
                    h = 260f,
                    lineSpacing = 48f,
                    convertedText = "Write Box — Double-tap or use the Text tool to handwrite or type here.",
                    isConverted = true,
                    font = "SANS",
                    fontSize = 24f
                ),
                ItemDoc.Sticky(
                    x = 860f,
                    y = 430f,
                    w = 300f,
                    h = 240f,
                    color = 0xFFFFF3A3.toInt(),
                    title = "Quick Tip",
                    text = "Dock the toolbar to Top, Bottom, Left, or Right — or switch between 8 UI color schemes in Settings.",
                    fontSize = 21f
                ),
                ItemDoc.MindNode(
                    nodeId = 1001L,
                    x = 180f,
                    y = 820f,
                    w = 240f,
                    h = 84f,
                    label = "Pro Notes",
                    parentId = null,
                    color = 0xFF3D6CF4.toInt(),
                    shape = "pill",
                    tag = "Core"
                ),
                ItemDoc.MindNode(
                    nodeId = 1002L,
                    x = 520f,
                    y = 760f,
                    w = 230f,
                    h = 78f,
                    label = "Write Box & Keyboard Mode",
                    parentId = 1001L,
                    color = 0xFF2BB673.toInt(),
                    shape = "rounded",
                    tag = "Input"
                ),
                ItemDoc.MindNode(
                    nodeId = 1003L,
                    x = 520f,
                    y = 880f,
                    w = 230f,
                    h = 78f,
                    label = "Kindle Mode & Flashcards",
                    parentId = 1001L,
                    color = 0xFFF2994A.toInt(),
                    shape = "rounded",
                    tag = "Study"
                )
            )
        )
        val pages = listOf(page1)
        writePageDocsIncremental(id, pages, dirtyIds = null, structureChanged = true, writeFullSnapshot = true)
        updateIndex { cur ->
            if (cur.notebooks.isNotEmpty()) cur
            else cur.copy(
                notebooks = listOf(
                    NotebookMeta(
                        id = id,
                        title = "Welcome to Pro Notes",
                        folderId = null,
                        coverColor = CoverColors[0],
                        paper = PaperStyle.CORNELL,
                        created = now,
                        modified = now,
                        pageCount = pages.size,
                        favorite = true,
                        tags = listOf("Guide", "Study", "Important"),
                    )
                )
            )
        }
        runCatching {
            val studyStore = StudyStore(noteDir(id))
            val starterCards = listOf(
                Flashcard(
                    id = UUID.randomUUID().toString(),
                    front = "How do you use a Write Box?",
                    back = "Select the Text tool on the canvas, handwrite with your stylus inside the ruled box to convert strokes to text, or switch to Keyboard Mode.",
                    pageId = page1.id,
                    created = now,
                    starred = true,
                    hint = "Look at the Text tool"
                ),
                Flashcard(
                    id = UUID.randomUUID().toString(),
                    front = "What file formats can Pro Notes import?",
                    back = "PDF, Word (.docx/.doc/.odt/.rtf), PowerPoint (.pptx/.ppt/.odp), Excel/Sheets (.xlsx/.xls/.ods/.csv/.tsv), EPUB books, Markdown, Text, and Images.",
                    pageId = page1.id,
                    created = now,
                    hint = "Documents + Books + Notes"
                )
            )
            studyStore.save(StudyData(cards = starterCards))
        }
        runCatching { writeThumbnail(id, pages.map { InkCodec.fromDoc(it) }) }
    }

    private fun saveAssetBytesToNote(noteId: String, bytes: ByteArray, ext: String): String? = runCatching {
        val cleanExt = ext.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "png" }
        val name = "img_${UUID.randomUUID()}.$cleanExt"
        val target = File(noteDir(noteId), name)
        AtomicFiles.writeBytesAtomic(target) { out -> out.write(bytes) }
        name
    }.getOrNull()

    private fun shouldEncryptLocal(): Boolean =
        runCatching { SettingsStore.get(context).settings.value.encryptLocalData }.getOrDefault(true)

    private val indexBackupFile: File get() = File(root, "library.json.bak")
    @Volatile private var indexRecoveryNeeded = false

    private fun decodeIndexFile(file: File): LibraryIndex? {
        if (!file.exists() || file.length() <= 0L) return null
        val raw = AtomicFiles.readTextAutoDecrypted(context, file)
        if (raw.isBlank()) return null
        return json.decodeFromString(LibraryIndex.serializer(), raw)
    }

    private fun loadIndex(): LibraryIndex {
        if (!indexFile.exists() && !indexBackupFile.exists()) return LibraryIndex()
        val primary = runCatching { decodeIndexFile(indexFile) }.getOrNull()
        if (primary != null) {
            indexRecoveryNeeded = false
            return primary
        }
        val backup = runCatching { decodeIndexFile(indexBackupFile) }.getOrNull()
        if (backup != null) {
            indexRecoveryNeeded = false
            // Heal primary from good backup
            runCatching {
                AtomicFiles.writeTextAutoEncrypted(
                    context,
                    indexFile,
                    json.encodeToString(LibraryIndex.serializer(), backup),
                    encrypt = shouldEncryptLocal(),
                )
            }
            return backup
        }
        if (indexFile.exists() && indexFile.length() > 0L) {
            indexRecoveryNeeded = true
            runCatching {
                val quarantine = File(root, "library.corrupt.${System.currentTimeMillis()}.bak")
                if (!quarantine.exists()) indexFile.copyTo(quarantine, overwrite = false)
            }
        }
        return LibraryIndex()
    }

    private suspend fun updateIndex(block: (LibraryIndex) -> LibraryIndex) = withContext(Dispatchers.IO) {
        lock.withLock {
            val next = block(_library.value)
            val encoded = json.encodeToString(LibraryIndex.serializer(), next)
            val encrypt = shouldEncryptLocal()
            if (indexFile.exists() && indexFile.length() > 0L && !indexRecoveryNeeded) {
                runCatching { indexFile.copyTo(indexBackupFile, overwrite = true) }
            }
            AtomicFiles.writeTextAutoEncrypted(
                context,
                indexFile,
                encoded,
                encrypt = encrypt,
            )
            indexRecoveryNeeded = false
            _library.value = next
        }
    }

    /** Pure path helper with ZERO filesystem syscalls (safe to call on the UI thread during scroll). */
    fun noteDirPath(id: String) = File(root, id)
    fun noteDir(id: String) = File(root, id).apply { mkdirs() }
    private fun pagesDir(id: String) = File(noteDir(id), "pages").apply { mkdirs() }
    private fun manifestFile(id: String) = File(noteDir(id), "pages.index.json")
    fun pdfFile(id: String) = File(noteDir(id), "source.pdf")
    fun thumbFile(id: String) = File(noteDir(id), "thumb.png")

    // ------------------------------------------------------------ folders

    suspend fun createFolder(name: String, parentId: String?, color: Int, emoji: String = "") {
        createFolderReturningId(name, parentId, color, emoji)
    }

    suspend fun createFolderReturningId(name: String, parentId: String?, color: Int, emoji: String = ""): String {
        val fid = UUID.randomUUID().toString()
        updateIndex {
            it.copy(folders = it.folders + Folder(fid, name, parentId, color, System.currentTimeMillis(), emoji))
        }
        return fid
    }

    suspend fun updateFolder(id: String, name: String, color: Int, emoji: String) = updateIndex {
        it.copy(folders = it.folders.map { f -> if (f.id == id) f.copy(name = name, color = color, emoji = emoji, modified = System.currentTimeMillis()) else f })
    }

    suspend fun setCover(id: String, cover: String) = updateIndex {
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(cover = cover) else n })
    }

    suspend fun setNotebookTags(id: String, tags: List<String>) {
        val cleaned = tags.map { it.trim().removePrefix("#").trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(12)
        updateIndex { idx ->
            idx.copy(
                notebooks = idx.notebooks.map { n ->
                    if (n.id == id) n.copy(tags = cleaned, modified = System.currentTimeMillis()) else n
                },
            )
        }
    }

    suspend fun markOpened(id: String) = updateIndex {
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(opened = System.currentTimeMillis()) else n })
    }

    /** Copies a picked photo into the notebook folder atomically and returns its cover spec. */
    suspend fun saveCoverImage(id: String, uri: Uri): String = withContext(Dispatchers.IO) {
        val name = "cover_${System.currentTimeMillis()}.img"
        val target = File(noteDir(id), name)
        (context.contentResolver.openInputStream(uri) ?: error("Can't open file")).use { input ->
            AtomicFiles.writeBytesAtomic(target) { out -> input.copyTo(out) }
        }
        "image:$name"
    }

    fun coverFile(id: String, name: String) = File(noteDir(id), name)

    suspend fun renameFolder(id: String, name: String) = updateIndex {
        it.copy(folders = it.folders.map { f -> if (f.id == id) f.copy(name = name) else f })
    }

    /** Deletes a folder and everything inside it. */
    suspend fun deleteFolder(id: String) {
        val idx = _library.value
        val doomed = HashSet<String>().apply { add(id) }
        var grew = true
        while (grew) {
            grew = false
            idx.folders.forEach { f -> if (f.parentId in doomed && doomed.add(f.id)) grew = true }
        }
        // Notebooks inside go to the trash, so nothing is lost by accident.
        val now = System.currentTimeMillis()
        updateIndex { cur ->
            cur.copy(
                folders = cur.folders.filterNot { it.id in doomed },
                notebooks = cur.notebooks.map { n -> if (n.folderId in doomed) n.copy(folderId = null, deletedAt = n.deletedAt ?: now) else n },
            )
        }
    }

    suspend fun moveFolder(id: String, parentId: String?) = updateIndex {
        it.copy(folders = it.folders.map { f -> if (f.id == id && parentId != id) f.copy(parentId = parentId) else f })
    }

    // ---------------------------------------------------------- notebooks

    /**
     * Creates a notebook. With [coverPage], page 1 is the cover itself (drawn from [coverSpec])
     * so it can be written on, and the library shows that page as the cover.
     */
    suspend fun createNotebook(
        title: String, folderId: String?, cover: Int, paper: PaperStyle, coverSpec: String = "",
        width: Float = PageSize.WIDTH, height: Float = PageSize.HEIGHT, paperColor: Int? = null, coverPage: Boolean = false,
        isWhiteboard: Boolean = false,
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val pages = buildList {
            if (coverPage && !isWhiteboard) add(PageDoc(UUID.randomUUID().toString(), width, height, PaperStyle.BLANK, cover = coverSpec.ifBlank { "solid:$cover" }))
            add(PageDoc(UUID.randomUUID().toString(), width, height, paper, paperColor = paperColor, isWhiteboard = isWhiteboard))
        }
        val decodedPages = pages.map { InkCodec.fromDoc(it) }
        pagesCache.put(id, decodedPages)
        withContext(Dispatchers.IO) {
            writePageDocsIncremental(id, pages, dirtyIds = null, structureChanged = true, writeFullSnapshot = true)
        }
        updateIndex {
            it.copy(notebooks = it.notebooks + NotebookMeta(id, title, folderId, cover, paper, now, now, pages.size, cover = if (coverPage && !isWhiteboard) "thumb" else coverSpec, isWhiteboard = isWhiteboard))
        }
        if (coverPage && !isWhiteboard) {
            // Render & compress the cover thumbnail off the critical navigation path so opening the new notebook is instantaneous.
            appScope.launch { runCatching { writeThumbnail(id, decodedPages) } }
        }
        return id
    }

    /** Changes the design of a notebook's cover page, if it has one. */
    suspend fun setCoverPage(id: String, spec: String): Boolean = withContext(Dispatchers.IO) {
        val docs = loadPageDocsSync(id) ?: return@withContext false
        val first = docs.firstOrNull() ?: return@withContext false
        if (first.cover == null) return@withContext false
        val updatedFirst = first.copy(cover = spec)
        val nextPages = listOf(updatedFirst) + docs.drop(1)
        writePageDocsIncremental(id, nextPages, dirtyIds = setOf(updatedFirst.id), structureChanged = false, writeFullSnapshot = true)
        val decoded = nextPages.map { InkCodec.fromDoc(it) }
        pagesCache.put(id, decoded)
        runCatching { writeThumbnail(id, decoded) }
        updateIndex { it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(modified = System.currentTimeMillis(), cover = "thumb") else n }) }
        true
    }

    private fun peekUriHeaderBytes(uri: Uri, maxBytes: Int = 65536): ByteArray = runCatching {
        context.contentResolver.openInputStream(uri)?.use { ins ->
            val buf = ByteArray(maxBytes)
            var total = 0
            while (total < maxBytes) {
                val n = ins.read(buf, total, maxBytes - total)
                if (n <= 0) break
                total += n
            }
            if (total == maxBytes) buf else buf.copyOf(total)
        } ?: ByteArray(0)
    }.getOrDefault(ByteArray(0))

    private fun isPdfUri(uri: Uri, name: String, mime: String, magicHeader: ByteArray? = null): Boolean {
        if (mime == "application/pdf" || name.endsWith(".pdf", true)) return true
        val hdr = magicHeader ?: peekUriHeaderBytes(uri, 16)
        return ExternalNoteImporter.isPdfMagic(hdr)
    }

    private fun looksLikeOpenXmlContainer(headerBytes: ByteArray): Boolean {
        if (headerBytes.size < 30) return false
        val ascii = runCatching { String(headerBytes, 0, minOf(headerBytes.size, 2048), Charsets.US_ASCII) }.getOrDefault("")
        return ascii.contains("mimetypeapplication/epub+zip") ||
            ascii.contains("[Content_Types].xml") ||
            ascii.contains("word/") ||
            ascii.contains("ppt/") ||
            ascii.contains("xl/")
    }

    private fun readSafeUtf8TextOrNull(uri: Uri, maxBytes: Long = 2L * 1024L * 1024L): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { ins ->
            val baos = java.io.ByteArrayOutputStream(16384)
            val buf = ByteArray(16384)
            var total = 0L
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) return@use null
                baos.write(buf, 0, n)
            }
            val bytes = baos.toByteArray()
            if (bytes.isEmpty() || ExternalNoteImporter.hasArchiveMagic(bytes)) return@use null
            if (!ExternalNoteImporter.isProbablyReadableTextBytes(bytes)) return@use null
            val decoded = bytes.toString(Charsets.UTF_8)
            if (!ExternalNoteImporter.isProbablyReadableTextBytes(bytes, decoded)) return@use null
            decoded
        }
    }.getOrNull()

    suspend fun importPdf(
        uri: Uri,
        folderId: String?,
        shelfCategory: String = "",
        preferredTitle: String? = null,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
    ): String = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val target = pdfFile(id)
        val title = preferredTitle ?: displayName(uri)?.removeSuffix(".pdf")?.removeSuffix(".PDF")?.ifBlank { null } ?: "Imported PDF"
        val cleanShelf = shelfCategory.trim().take(32)
        onProgress?.invoke(title, 0, 0)
        try {
            (context.contentResolver.openInputStream(uri) ?: error("Can't open file")).use { input ->
                AtomicFiles.writeBytesAtomic(target) { out -> input.copyTo(out, bufferSize = 64 * 1024) }
            }
            val (enrichedPages, _) = ExternalNoteImporter.loadAndEnrichPdfFile(context, target, title, onProgress, fastLargeImport = true)
            if (enrichedPages.isEmpty()) error("PDF has no readable pages")
            if (enrichedPages.size >= LARGE_PDF_PAGES && enrichedPages.all { page ->
                    page.pdfPage >= 0 && page == PdfBasePage(page.pdfPage, page.width, page.height).toDoc(page.id)
                }) {
                val manifest = PagesManifest(
                    version = 3,
                    updatedAt = System.currentTimeMillis(),
                    pageIds = enrichedPages.map { it.id },
                    pdfBase = enrichedPages.associate { it.id to PdfBasePage(it.pdfPage, it.width, it.height) },
                )
                AtomicFiles.writeJsonAutoEncrypted(context, manifestFile(id), json,
                    PagesManifest.serializer(), manifest, shouldEncryptLocal())
            } else writePageDocsIncremental(
                id = id,
                docs = enrichedPages,
                dirtyIds = null,
                structureChanged = true,
                writeFullSnapshot = false,
            )
            val decoded = enrichedPages.map { InkCodec.fromDoc(it) }
            pagesCache.put(id, decoded)
            val now = System.currentTimeMillis()
            updateIndex {
                it.copy(
                    notebooks = it.notebooks + NotebookMeta(
                        id = id,
                        title = title,
                        folderId = folderId,
                        coverColor = CoverColors[0],
                        paper = PaperStyle.BLANK,
                        created = now,
                        modified = now,
                        pageCount = enrichedPages.size,
                        fromPdf = true,
                        shelfCategory = cleanShelf,
                    ),
                )
            }
            onProgress?.invoke(title, enrichedPages.size, enrichedPages.size)
            // Render page-1 thumbnail off the navigation path so the PDF opens right away.
            appScope.launch { runCatching { writeThumbnail(id, decoded) } }
            id
        } catch (t: Throwable) {
            pagesCache.remove(id)
            runCatching { target.delete() }
            runCatching {
                val dir = noteDir(id)
                if (dir.exists()) dir.deleteRecursively()
            }
            throw t
        }
    }

    /** Imports PDFs, Word, PowerPoint, Excel/Sheets, EPUB, images, Markdown/TXT/HTML/CSV files, or JSON note exports. */
    suspend fun importFiles(
        uris: List<Uri>,
        folderId: String?,
        shelfCategory: String = "",
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
    ): String? = importFilesBatch(uris, folderId, shelfCategory, onProgress = onProgress).createdNoteIds.firstOrNull()

    /** Imports a single external note-app archive (.flx, .flex, .goodnotes, .xopp, .xoj, .note, .sdocx, .zip) as a notebook. */
    suspend fun importExternalNoteArchive(
        uri: Uri,
        folderId: String?,
        shelfCategory: String = "",
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
    ): String = importExternalNoteArchiveBatch(uri, folderId, shelfCategory, onProgress).createdNoteIds.firstOrNull()
        ?: error("No readable documents found in archive")

    /**
     * Imports an external note-app archive (.flex, .flx, .flxbackup, .goodnotes, .xopp, .xoj, .note, .sdocx, .zip),
     * preserving ALL embedded PDFs and mirroring its full folder hierarchy inside [folderId].
     */
    suspend fun importExternalNoteArchiveBatch(
        uri: Uri,
        folderId: String?,
        shelfCategory: String = "",
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
    ): BatchImportResult = withContext(Dispatchers.IO) {
        val displayName = displayName(uri) ?: "Imported Archive"
        val cleanShelf = shelfCategory.trim().take(32)

        data class StagedArchiveDoc(
            val noteId: String,
            val title: String,
            val folderPath: List<String>,
            val pageCount: Int,
            val primaryPaper: PaperStyle,
            val hasPdfBackground: Boolean,
        )

        val stagedDocs = ArrayList<StagedArchiveDoc>()
        val createdNoteIds = ArrayList<String>()

        try {
            val summary = ExternalNoteImporter.importExternalArchiveMulti(
                context = context,
                uri = uri,
                displayName = displayName,
                createPdfTarget = {
                    val noteId = UUID.randomUUID().toString()
                    noteId to pdfFile(noteId)
                },
                saveAssetBytes = { noteId, bytes, ext -> saveAssetBytesToNote(noteId, bytes, ext) },
                onDocumentReady = { noteId, doc ->
                    val finalPages = doc.pages.ifEmpty {
                        listOf(PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED))
                    }
                    writePageDocsIncremental(
                        id = noteId,
                        docs = finalPages,
                        dirtyIds = null,
                        structureChanged = true,
                        writeFullSnapshot = false,
                    )
                    if (stagedDocs.size < 4) {
                        val decoded = finalPages.map { InkCodec.fromDoc(it) }
                        pagesCache.put(noteId, decoded)
                    }
                    stagedDocs += StagedArchiveDoc(
                        noteId = noteId,
                        title = doc.title,
                        folderPath = doc.folderPath,
                        pageCount = finalPages.size,
                        primaryPaper = finalPages.firstOrNull()?.paper ?: PaperStyle.BLANK,
                        hasPdfBackground = doc.hasPdfBackground,
                    )
                },
                onProgress = onProgress,
            )

            if (stagedDocs.isEmpty()) {
                error("No readable PDFs or notes found in $displayName")
            }

            // Mirror discovered folder hierarchy cleanly into ProNotes folders
            val folderCache = HashMap<Pair<String?, String>, String>()
            var createdFolders = 0

            suspend fun ensureFolder(parentId: String?, rawName: String, depth: Int): String {
                val cleanName = rawName.trim().take(64).ifBlank { "Folder" }
                val key = parentId to cleanName.lowercase()
                folderCache[key]?.let { return it }
                val newId = createFolderReturningId(
                    name = cleanName,
                    parentId = parentId,
                    color = FolderColors[depth % FolderColors.size],
                )
                folderCache[key] = newId
                createdFolders++
                return newId
            }

            // If multiple documents have no folder structure at all, group them neatly under a folder named after the archive
            val baseParentId = if (stagedDocs.size > 1 && stagedDocs.all { it.folderPath.isEmpty() }) {
                ensureFolder(folderId, summary.archiveTitle, 0)
            } else {
                folderId
            }

            val now = System.currentTimeMillis()
            val newMetas = ArrayList<NotebookMeta>(stagedDocs.size)
            for ((idx, doc) in stagedDocs.withIndex()) {
                var targetFolder = baseParentId
                for ((depth, seg) in doc.folderPath.withIndex()) {
                    targetFolder = ensureFolder(targetFolder, seg, depth)
                }
                newMetas += NotebookMeta(
                    id = doc.noteId,
                    title = doc.title,
                    folderId = targetFolder,
                    coverColor = CoverColors[idx % CoverColors.size],
                    paper = doc.primaryPaper,
                    created = now + idx,
                    modified = now + idx,
                    pageCount = doc.pageCount,
                    fromPdf = doc.hasPdfBackground,
                    shelfCategory = cleanShelf,
                )
                createdNoteIds += doc.noteId
            }

            updateIndex { cur ->
                cur.copy(notebooks = cur.notebooks + newMetas)
            }

            // Generate cover thumbnails asynchronously for the imported documents (capped to keep I/O snappy)
            appScope.launch {
                for (meta in newMetas.take(12)) {
                    runCatching {
                        val pages = loadPages(meta.id)
                        writeThumbnail(meta.id, pages)
                    }
                }
            }

            BatchImportResult(
                createdNoteIds = createdNoteIds,
                createdFoldersCount = createdFolders,
                skippedCount = summary.skippedCount,
            )
        } catch (t: Throwable) {
            for (doc in stagedDocs) {
                pagesCache.remove(doc.noteId)
                runCatching {
                    val dir = noteDirPath(doc.noteId)
                    if (dir.exists()) dir.deleteRecursively()
                }
            }
            throw t
        }
    }

    /** Imports multiple PDFs and external note archives individually, and bundles other files into a notebook. */
    suspend fun importFilesBatch(
        uris: List<Uri>,
        folderId: String?,
        shelfCategory: String = "",
        askTitle: (suspend (String) -> String)? = null,
        onProgress: ((title: String, page: Int, total: Int) -> Unit)? = null,
    ): BatchImportResult = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext BatchImportResult(emptyList())

        val pdfUris = ArrayList<Uri>()
        val archiveUris = ArrayList<Uri>()
        val otherUris = ArrayList<Uri>()
        for (u in uris) {
            val name = displayName(u).orEmpty()
            val mime = runCatching { context.contentResolver.getType(u) }.getOrNull()?.lowercase().orEmpty()
            val isOffice = OfficeDocumentImporter.isSupportedFile(name, mime)
            val isArchiveByMeta = !isOffice && ExternalNoteImporter.isExternalNoteArchive(name, mime)
            val isKnownPdf = mime == "application/pdf" || name.endsWith(".pdf", true)
            val isKnownImage = mime.startsWith("image/") ||
                name.endsWith(".png", true) || name.endsWith(".jpg", true) ||
                name.endsWith(".jpeg", true) || name.endsWith(".webp", true)
            val sniffHeader = if (!isKnownPdf && !isOffice && !isArchiveByMeta && !isKnownImage) {
                peekUriHeaderBytes(u, 65536)
            } else null
            when {
                isPdfUri(u, name, mime, sniffHeader) -> pdfUris += u
                isArchiveByMeta -> archiveUris += u
                !isOffice && sniffHeader != null &&
                    ExternalNoteImporter.hasArchiveMagic(sniffHeader) &&
                    !looksLikeOpenXmlContainer(sniffHeader) -> archiveUris += u
                else -> otherUris += u
            }
        }

        val createdIds = ArrayList<String>()
        var createdFolders = 0
        var skipped = 0
        var lastError: Throwable? = null

        val names = pdfUris.associateWith { uri ->
            askTitle?.invoke(displayName(uri)?.substringBeforeLast('.')?.ifBlank { null } ?: "Imported PDF")
        }
        if (pdfUris.size == 1 && archiveUris.isEmpty() && otherUris.isEmpty()) {
            val id = importPdf(pdfUris.first(), folderId, shelfCategory, names[pdfUris.first()], onProgress)
            return@withContext BatchImportResult(listOf(id))
        }

        if (archiveUris.size == 1 && pdfUris.isEmpty() && otherUris.isEmpty()) {
            return@withContext importExternalNoteArchiveBatch(archiveUris.first(), folderId, shelfCategory, onProgress)
        }

        for ((index, pdfUri) in pdfUris.withIndex()) {
            val res = runCatching {
                importPdf(pdfUri, folderId, shelfCategory, names[pdfUri]) { title, page, total ->
                    val label = if (pdfUris.size > 1) "[${index + 1}/${pdfUris.size}] $title" else title
                    onProgress?.invoke(label, page, total)
                }
            }
            res.onSuccess { createdIds += it }
                .onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    skipped++
                    lastError = err
                }
        }

        for ((index, archiveUri) in archiveUris.withIndex()) {
            val res = runCatching {
                importExternalNoteArchiveBatch(archiveUri, folderId, shelfCategory) { title, page, total ->
                    val label = if (archiveUris.size > 1) "[${index + 1}/${archiveUris.size}] $title" else title
                    onProgress?.invoke(label, page, total)
                }
            }
            res.onSuccess { batch ->
                createdIds += batch.createdNoteIds
                createdFolders += batch.createdFoldersCount
                skipped += batch.skippedCount
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                skipped++
                lastError = err
            }
        }

        if (otherUris.isEmpty()) {
            if (createdIds.isEmpty() && lastError != null) throw lastError!!
            return@withContext BatchImportResult(createdIds, createdFoldersCount = createdFolders, skippedCount = skipped)
        }

        val first = otherUris.first()
        val firstName = displayName(first) ?: "Imported Note"
        val id = UUID.randomUUID().toString()
        val pageDocs = ArrayList<PageDoc>()
        val coverColor = CoverColors[0]
        var importedTitle = firstName.substringBeforeLast('.').ifBlank { "Imported Notes" }

        val imageUris = otherUris.filter { u ->
            val m = context.contentResolver.getType(u)?.lowercase().orEmpty()
            val n = displayName(u).orEmpty().lowercase()
            m.startsWith("image/") || n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp")
        }
        if (imageUris.size == otherUris.size) {
            for (u in imageUris) {
                val imgName = runCatching { saveImage(id, u) }.getOrNull() ?: continue
                val (bw, bh) = orientedImageBounds(File(noteDir(id), imgName))
                val maxW = PageSize.WIDTH - 120f
                val maxH = PageSize.HEIGHT - 160f
                val sc = minOf(maxW / bw, maxH / bh).coerceAtMost(3f)
                val w = bw * sc
                val h = bh * sc
                val x = (PageSize.WIDTH - w) / 2f
                val y = (PageSize.HEIGHT - h) / 2f
                pageDocs += PageDoc(
                    id = UUID.randomUUID().toString(),
                    width = PageSize.WIDTH,
                    height = PageSize.HEIGHT,
                    paper = PaperStyle.BLANK,
                    items = listOf(ItemDoc.Image(imgName, x, y, w, h)),
                )
            }
            if (imageUris.size > 1) importedTitle = "${firstName.substringBeforeLast('.')} (+${imageUris.size - 1})"
        } else {
            for ((idx, u) in otherUris.withIndex()) {
                val name = displayName(u) ?: "Imported"
                val mime = context.contentResolver.getType(u)?.lowercase().orEmpty()
                onProgress?.invoke(importedTitle, idx, otherUris.size)
                when {
                    OfficeDocumentImporter.isSupportedFile(name, mime) -> {
                        val importedPages = OfficeDocumentImporter.importDocumentPages(
                            context = context,
                            uri = u,
                            displayName = name,
                            mimeType = mime,
                            saveAssetBytes = { bytes, ext -> saveAssetBytesToNote(id, bytes, ext) }
                        )
                        pageDocs += importedPages
                    }
                    mime.startsWith("image/") || name.endsWith(".png", true) || name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) || name.endsWith(".webp", true) -> {
                        val imgName = runCatching { saveImage(id, u) }.getOrNull() ?: continue
                        val (bw, bh) = orientedImageBounds(File(noteDir(id), imgName))
                        val sc = minOf((PageSize.WIDTH - 120f) / bw, (PageSize.HEIGHT - 160f) / bh).coerceAtMost(3f)
                        pageDocs += PageDoc(
                            id = UUID.randomUUID().toString(),
                            width = PageSize.WIDTH,
                            height = PageSize.HEIGHT,
                            paper = PaperStyle.BLANK,
                            items = listOf(ItemDoc.Image(imgName, (PageSize.WIDTH - bw * sc) / 2f, (PageSize.HEIGHT - bh * sc) / 2f, bw * sc, bh * sc)),
                        )
                    }
                    else -> {
                        val raw = readSafeUtf8TextOrNull(u)
                        if (raw.isNullOrBlank()) {
                            skipped++
                            continue
                        }
                        if (name.endsWith(".json", true) || raw.trimStart().startsWith("{")) {
                            val decoded = runCatching { json.decodeFromString(NoteDoc.serializer(), raw) }.getOrNull()
                            if (decoded != null && decoded.pages.isNotEmpty()) {
                                pageDocs += decoded.pages.map { it.copy(id = UUID.randomUUID().toString(), pdfPage = -1) }
                                continue
                            }
                        }
                        val normalized = normalizeImportedText(raw, name)
                        pageDocs += textToPageDocs(name.substringBeforeLast('.'), normalized)
                    }
                }
            }
        }

        if (pageDocs.isEmpty()) {
            if (createdIds.isNotEmpty()) {
                return@withContext BatchImportResult(createdIds, createdFoldersCount = createdFolders, skippedCount = skipped)
            }
            if (lastError != null) throw lastError!!
            error("Unsupported or unreadable binary file: $firstName")
        }
        val primaryPaper = pageDocs.firstOrNull()?.paper ?: PaperStyle.RULED
        val noteFile = File(noteDir(id), "note.json")
        AtomicFiles.writeTextAutoEncrypted(
            context,
            noteFile,
            json.encodeToString(NoteDoc.serializer(), NoteDoc(pages = pageDocs)),
            encrypt = shouldEncryptLocal(),
        )
        val decoded = pageDocs.map { InkCodec.fromDoc(it) }
        pagesCache.put(id, decoded)
        val now = System.currentTimeMillis()
        val cleanShelf = shelfCategory.trim().take(32)
        updateIndex {
            it.copy(
                notebooks = it.notebooks + NotebookMeta(
                    id = id,
                    title = importedTitle,
                    folderId = folderId,
                    coverColor = coverColor,
                    paper = primaryPaper,
                    created = now,
                    modified = now,
                    pageCount = pageDocs.size,
                    shelfCategory = cleanShelf,
                ),
            )
        }
        onProgress?.invoke(importedTitle, pageDocs.size, pageDocs.size)
        appScope.launch { runCatching { writeThumbnail(id, decoded) } }
        createdIds += id
        BatchImportResult(createdIds, createdFoldersCount = createdFolders, skippedCount = skipped)
    }

    /**
     * Recursively scans a user-picked SAF folder tree ([treeUri]) for PDF files, mirrors its folder hierarchy
     * inside [targetFolderId], and imports every PDF directly into its corresponding ProNotes folder.
     */
    suspend fun importPdfFolder(
        treeUri: Uri,
        targetFolderId: String?,
        onProgress: ((title: String, item: Int, total: Int) -> Unit)? = null,
    ): BatchImportResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val rootName = runCatching {
            resolver.query(
                rootDocUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: StorageFolderSync.friendlyFolderName(treeUri).ifBlank { "Imported PDFs" }

        data class ScannedPdf(val name: String, val uri: Uri)
        class ScannedDir(
            val name: String,
            val directPdfs: MutableList<ScannedPdf> = ArrayList(),
            val children: MutableList<ScannedDir> = ArrayList(),
        ) {
            fun countPdfs(): Int = directPdfs.size + children.sumOf { it.countPdfs() }
        }

        val visitedDocIds = HashSet<String>()
        fun scanDir(docId: String, dirName: String, depth: Int): ScannedDir? {
            if (depth > 16 || !visitedDocIds.add(docId)) return null
            val dir = ScannedDir(dirName)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val cols = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
            val subNodes = ArrayList<Pair<String, String>>()
            runCatching {
                resolver.query(childrenUri, cols, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val childName = cursor.getString(1).orEmpty().ifBlank { "Document" }
                        val mime = cursor.getString(2).orEmpty().lowercase()
                        when {
                            mime == DocumentsContract.Document.MIME_TYPE_DIR -> {
                                subNodes += childId to childName
                            }
                            mime == "application/pdf" || childName.endsWith(".pdf", true) -> {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                                dir.directPdfs += ScannedPdf(childName, docUri)
                            }
                        }
                    }
                }
            }
            dir.directPdfs.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            subNodes.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.second })
            for ((childId, childName) in subNodes) {
                val child = scanDir(childId, childName, depth + 1)
                if (child != null && child.countPdfs() > 0) {
                    dir.children += child
                }
            }
            return dir
        }

        val rootDir = scanDir(rootDocId, rootName, 0) ?: return@withContext BatchImportResult(emptyList())
        val totalPdfs = rootDir.countPdfs()
        if (totalPdfs == 0) return@withContext BatchImportResult(emptyList())

        val createdNotes = ArrayList<String>(totalPdfs)
        var createdFolders = 0
        var skipped = 0
        var done = 0
        var lastError: Throwable? = null

        suspend fun importTree(dir: ScannedDir, parentProNotesFolderId: String?, depth: Int) {
            val proFolderId = createFolderReturningId(
                name = dir.name,
                parentId = parentProNotesFolderId,
                color = FolderColors[depth % FolderColors.size],
            )
            createdFolders++
            for (pdf in dir.directPdfs) {
                val label = pdf.name.removeSuffix(".pdf").removeSuffix(".PDF")
                onProgress?.invoke(label, done, totalPdfs)
                val res = runCatching { importPdf(pdf.uri, proFolderId) }
                res.onSuccess { createdNotes += it }
                    .onFailure { err ->
                        if (err is kotlinx.coroutines.CancellationException) throw err
                        skipped++
                        lastError = err
                    }
                done++
                onProgress?.invoke(label, done, totalPdfs)
            }
            for (sub in dir.children) {
                importTree(sub, proFolderId, depth + 1)
            }
        }

        importTree(rootDir, targetFolderId, 0)
        if (createdNotes.isEmpty() && lastError != null) throw lastError!!
        BatchImportResult(
            createdNoteIds = createdNotes,
            createdFoldersCount = createdFolders,
            skippedCount = skipped,
        )
    }

    /** Creates a paginated notebook from pasted notes, Markdown, HTML, or plain text. */
    suspend fun importStructuredText(title: String, rawText: String, folderId: String?): String = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val cleanTitle = title.trim().ifBlank { deriveTitleFromText(rawText) }
        val normalized = normalizeImportedText(rawText, "$cleanTitle.md")
        val pageDocs = textToPageDocs(cleanTitle, normalized).ifEmpty {
            listOf(PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED))
        }
        val noteFile = File(noteDir(id), "note.json")
        AtomicFiles.writeTextAutoEncrypted(
            context,
            noteFile,
            json.encodeToString(NoteDoc.serializer(), NoteDoc(pages = pageDocs)),
            encrypt = shouldEncryptLocal(),
        )
        val decoded = pageDocs.map { InkCodec.fromDoc(it) }
        pagesCache.put(id, decoded)
        val now = System.currentTimeMillis()
        updateIndex {
            it.copy(notebooks = it.notebooks + NotebookMeta(id, cleanTitle, folderId, CoverColors[1], PaperStyle.RULED, now, now, pageDocs.size))
        }
        appScope.launch { runCatching { writeThumbnail(id, decoded) } }
        id
    }

    /** Builds new pages from files/images/Word/PPT/Excel/EPUB to append into an existing notebook. */
    suspend fun buildPagesFromUris(noteId: String, uris: List<Uri>): List<Page> = withContext(Dispatchers.IO) {
        val out = ArrayList<PageDoc>()
        for (u in uris) {
            val name = displayName(u) ?: "Imported"
            val mime = context.contentResolver.getType(u)?.lowercase().orEmpty()
            if (OfficeDocumentImporter.isSupportedFile(name, mime)) {
                out += OfficeDocumentImporter.importDocumentPages(
                    context = context,
                    uri = u,
                    displayName = name,
                    mimeType = mime,
                    saveAssetBytes = { bytes, ext -> saveAssetBytesToNote(noteId, bytes, ext) }
                )
            } else if (mime.startsWith("image/") || name.endsWith(".png", true) || name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) || name.endsWith(".webp", true)) {
                val imgName = runCatching { saveImage(noteId, u) }.getOrNull() ?: continue
                val (bw, bh) = orientedImageBounds(File(noteDir(noteId), imgName))
                val sc = minOf((PageSize.WIDTH - 120f) / bw, (PageSize.HEIGHT - 160f) / bh).coerceAtMost(3f)
                out += PageDoc(
                    id = UUID.randomUUID().toString(),
                    width = PageSize.WIDTH,
                    height = PageSize.HEIGHT,
                    paper = PaperStyle.BLANK,
                    items = listOf(ItemDoc.Image(imgName, (PageSize.WIDTH - bw * sc) / 2f, (PageSize.HEIGHT - bh * sc) / 2f, bw * sc, bh * sc)),
                )
            } else {
                val raw = readSafeUtf8TextOrNull(u)
                if (!raw.isNullOrBlank()) {
                    val decoded = if (name.endsWith(".json", true) || raw.trimStart().startsWith("{")) {
                        runCatching { json.decodeFromString(NoteDoc.serializer(), raw) }.getOrNull()
                    } else null
                    if (decoded != null && decoded.pages.isNotEmpty()) {
                        out += decoded.pages.map { it.copy(id = UUID.randomUUID().toString(), pdfPage = -1) }
                    } else {
                        out += textToPageDocs(name.substringBeforeLast('.'), normalizeImportedText(raw, name))
                    }
                }
            }
        }
        out.map { InkCodec.fromDoc(it) }
    }

    fun buildPagesFromText(title: String, rawText: String): List<Page> =
        textToPageDocs(title.ifBlank { deriveTitleFromText(rawText) }, normalizeImportedText(rawText, "$title.md"))
            .map { InkCodec.fromDoc(it) }


    private fun deriveTitleFromText(raw: String): String {
        val first = raw.lineSequence().map { it.trim().trimStart('#', '-', '*', '>', ' ') }.firstOrNull { it.isNotBlank() } ?: "Imported Note"
        return first.take(42)
    }

    private fun normalizeImportedText(raw: String, filename: String): String {
        val lower = filename.lowercase()
        var txt = raw.replace("\r\n", "\n").replace("\r", "\n")
        if (lower.endsWith(".html") || lower.endsWith(".htm") || (txt.contains("<p", true) && txt.contains("</", true))) {
            txt = txt
                .replace(Regex("""(?is)<style.*?</style>"""), "")
                .replace(Regex("""(?is)<script.*?</script>"""), "")
                .replace(Regex("""(?i)<br\s*/?>"""), "\n")
                .replace(Regex("""(?i)</(p|div|h[1-6]|li|tr|blockquote)>"""), "\n")
                .replace(Regex("""(?i)<li[^>]*>"""), "• ")
                .replace(Regex("""(?i)<h[1-3][^>]*>"""), "## ")
                .replace(Regex("""<[^>]+>"""), "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
        } else if (lower.endsWith(".csv")) {
            txt = txt.lines().filter { it.isNotBlank() }.joinToString("\n") { row ->
                row.split(',').joinToString("  |  ") { it.trim().trim('"') }
            }
        }
        // Clean markdown inline syntax cleanly while keeping visual structure
        return txt
            .replace(Regex("""^- \[x\]\s+""", RegexOption.MULTILINE), "☑ ")
            .replace(Regex("""^- \[ \]\s+""", RegexOption.MULTILINE), "☐ ")
            .replace(Regex("""^[-*]\s+""", RegexOption.MULTILINE), "• ")
            .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
            .replace(Regex("""__(.+?)__"""), "$1")
            .replace(Regex("""`([^`]+)`"""), "$1")
            .trim()
    }

    private fun textToPageDocs(sectionTitle: String, body: String): List<PageDoc> {
        val out = ArrayList<PageDoc>()
        val marginX = 76f
        val maxY = PageSize.HEIGHT - 110f
        var curItems = ArrayList<ItemDoc>()
        var y = 84f

        fun flushPage() {
            if (curItems.isNotEmpty()) {
                out += PageDoc(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED, items = curItems)
                curItems = ArrayList()
                y = 84f
            }
        }

        if (sectionTitle.isNotBlank()) {
            curItems += ItemDoc.Text(sectionTitle, marginX, y, 36f, 0xFF1B1F2A.toInt(), bold = true)
            y += 66f
        }

        val paragraphs = body.split(Regex("""\n{2,}""")).map { it.trim() }.filter { it.isNotEmpty() }
        for (para in paragraphs) {
            val isHeading = para.startsWith("#")
            val isCallout = para.startsWith(">")
            val clean = if (isHeading) para.trimStart('#', ' ') else if (isCallout) para.trimStart('>', ' ') else para
            if (isCallout && clean.length <= 360) {
                if (y + 220f > maxY) flushPage()
                val h = (120f + (clean.length / 36f) * 32f).coerceIn(140f, 300f)
                curItems += ItemDoc.Sticky(marginX, y, PageSize.WIDTH - marginX * 2, h, 0xFFFFF3A3.toInt(), clean, fontSize = 23f)
                y += h + 28f
                continue
            }
            val lines = clean.lines()
            val estHeight = (lines.sumOf { ((it.length / 46) + 1) } * if (isHeading) 42 else 34).toFloat().coerceAtLeast(36f)
            if (y + estHeight > maxY && curItems.isNotEmpty()) flushPage()
            curItems += ItemDoc.Text(
                text = clean,
                x = marginX,
                y = y,
                size = if (isHeading) 30f else 24f,
                color = if (isHeading) 0xFF2855C8.toInt() else 0xFF1B1F2A.toInt(),
                bold = isHeading,
            )
            y += estHeight + if (isHeading) 24f else 20f
        }
        flushPage()
        return out
    }

    private fun displayName(uri: Uri): String? = if (uri.scheme == "file") uri.lastPathSegment else runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    suspend fun renameNotebook(id: String, title: String) = updateIndex {
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(title = title) else n })
    }

    suspend fun moveNotebook(id: String, folderId: String?) = updateIndex {
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(folderId = folderId) else n })
    }

    suspend fun toggleFavorite(id: String) = updateIndex {
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(favorite = !n.favorite) else n })
    }

    suspend fun setNotebookCategory(id: String, category: String) = updateIndex {
        val clean = category.trim().take(32)
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(shelfCategory = clean) else n })
    }

    suspend fun setNotebooksCategory(ids: Set<String>, category: String) {
        if (ids.isEmpty()) return
        val clean = category.trim().take(32)
        updateIndex { cur ->
            cur.copy(notebooks = cur.notebooks.map { n -> if (n.id in ids) n.copy(shelfCategory = clean) else n })
        }
    }

    suspend fun updateShelfAssignments(toAssign: Set<String>, toClear: Set<String>, shelfName: String) {
        if (toAssign.isEmpty() && toClear.isEmpty()) return
        val clean = shelfName.trim().take(32)
        updateIndex { cur ->
            cur.copy(
                notebooks = cur.notebooks.map { n ->
                    when {
                        n.id in toAssign -> n.copy(shelfCategory = clean)
                        n.id in toClear -> n.copy(shelfCategory = "")
                        else -> n
                    }
                },
            )
        }
    }

    /** Moves a notebook to the trash. It stays there for 30 days. */
    suspend fun deleteNotebook(id: String) = updateIndex {
        it.copy(notebooks = it.notebooks.map { n -> if (n.id == id) n.copy(deletedAt = System.currentTimeMillis()) else n })
    }

    suspend fun restoreNotebook(id: String) = updateIndex { cur ->
        val folderIds = cur.folders.map { it.id }.toSet()
        cur.copy(notebooks = cur.notebooks.map { n ->
            if (n.id == id) n.copy(deletedAt = null, folderId = n.folderId?.takeIf { it in folderIds }) else n
        })
    }

    suspend fun deleteForever(id: String) {
        pagesCache.remove(id)
        withContext(Dispatchers.IO) { File(root, id).deleteRecursively() }
        updateIndex { it.copy(notebooks = it.notebooks.filterNot { n -> n.id == id }) }
    }

    suspend fun emptyTrash() {
        _library.value.notebooks.filter { it.deletedAt != null }.forEach { deleteForever(it.id) }
    }

    /** Removes notebooks that have been in the trash for more than 30 days. */
    suspend fun purgeTrash() {
        val cutoff = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
        _library.value.notebooks.filter { (it.deletedAt ?: Long.MAX_VALUE) < cutoff }.forEach { deleteForever(it.id) }
    }

    suspend fun duplicateNotebook(id: String): String? = withContext(Dispatchers.IO) {
        val meta = meta(id) ?: return@withContext null
        val newId = UUID.randomUUID().toString()
        File(root, id).copyRecursively(File(root, newId), overwrite = true)
        val now = System.currentTimeMillis()
        updateIndex { it.copy(notebooks = it.notebooks + meta.copy(id = newId, title = meta.title + " copy", created = now, modified = now, opened = now, favorite = false)) }
        newId
    }

    /** Writes every notebook, folder, voice memo, and sticker into one portable ZIP archive (decrypted inside archive). */
    suspend fun backup(out: OutputStream) = withContext(Dispatchers.IO) {
        java.util.zip.ZipOutputStream(out.buffered()).use { zip ->
            fun addPlainJsonIfEncrypted(file: File, name: String) {
                zip.putNextEntry(java.util.zip.ZipEntry(name))
                if (file.name.endsWith(".json", ignoreCase = true)) {
                    val text = AtomicFiles.readTextAutoDecrypted(context, file)
                    zip.write(text.toByteArray(Charsets.UTF_8))
                } else {
                    file.inputStream().use { it.copyTo(zip) }
                }
                zip.closeEntry()
            }

            fun add(file: File, name: String) {
                if (file.isDirectory) file.listFiles()?.forEach { add(it, "$name/${it.name}") }
                else addPlainJsonIfEncrypted(file, name)
            }
            if (indexFile.exists()) addPlainJsonIfEncrypted(indexFile, "library.json")
            add(root, "notes")
            File(context.filesDir, "stickers").takeIf { it.exists() }?.let { add(it, "stickers") }
        }
    }

    /** Writes a backup encrypted with [passphrase] (if non-blank) or a standard portable ZIP otherwise. */
    suspend fun backupEncrypted(out: OutputStream, passphrase: String?) = withContext(Dispatchers.IO) {
        if (passphrase.isNullOrBlank()) {
            backup(out)
        } else {
            val baos = java.io.ByteArrayOutputStream()
            backup(baos)
            val encrypted = SecureVault.encryptBackupArchive(baos.toByteArray(), passphrase)
            out.write(encrypted)
            out.flush()
        }
    }

    /** Auto-detects `.pnbak` encrypted archives or plain `.zip` archives and restores notebooks cleanly. */
    suspend fun restoreAuto(input: java.io.InputStream, passphrase: String? = null): Int = withContext(Dispatchers.IO) {
        val raw = input.readBytes()
        val zipBytes = if (SecureVault.isEncryptedBackupBytes(raw)) {
            SecureVault.decryptBackupArchive(raw, passphrase.orEmpty())
        } else {
            raw
        }
        restore(java.io.ByteArrayInputStream(zipBytes))
    }

    /** Restores a backup made by [backup]. Notebooks in the backup are added; existing ones are kept. */
    suspend fun restore(input: java.io.InputStream): Int = withContext(Dispatchers.IO) {
        val tmp = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        java.util.zip.ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                val f = File(tmp, e.name).canonicalFile
                if (!f.path.startsWith(tmp.canonicalPath)) continue   // ignore unsafe paths
                if (e.isDirectory) f.mkdirs() else { f.parentFile?.mkdirs(); f.outputStream().use { zip.copyTo(it) } }
            }
        }
        val libFile = File(tmp, "library.json")
        val idx = runCatching {
            json.decodeFromString(LibraryIndex.serializer(), AtomicFiles.readTextAutoDecrypted(context, libFile))
        }.getOrNull() ?: return@withContext 0
        val have = _library.value.notebooks.map { it.id }.toSet()
        val haveFolders = _library.value.folders.map { it.id }.toSet()
        val newNotes = idx.notebooks.filter { it.id !in have }
        val encrypt = shouldEncryptLocal()
        newNotes.forEach { n ->
            val srcDir = File(tmp, "notes/${n.id}")
            if (srcDir.exists()) {
                val dstDir = File(root, n.id)
                srcDir.copyRecursively(dstDir, overwrite = true)
                if (encrypt) {
                    dstDir.walkTopDown().filter { it.isFile && it.name.endsWith(".json") }.forEach { jf ->
                        val plain = AtomicFiles.readTextAutoDecrypted(context, jf)
                        AtomicFiles.writeTextAutoEncrypted(context, jf, plain, encrypt = true)
                    }
                }
            }
        }
        File(tmp, "stickers").takeIf { it.exists() }?.copyRecursively(File(context.filesDir, "stickers"), overwrite = true)
        updateIndex { cur -> cur.copy(folders = cur.folders + idx.folders.filter { it.id !in haveFolders }, notebooks = cur.notebooks + newNotes) }
        tmp.deleteRecursively()
        newNotes.size
    }

    /** Re-encrypts or decrypts all stored library/notebook/voice JSON files on disk in one atomic pass. */
    suspend fun reEncryptLibraryNow(encrypt: Boolean): Int = withContext(Dispatchers.IO) {
        var count = 0
        lock.withLock {
            if (indexFile.exists()) {
                val plain = AtomicFiles.readTextAutoDecrypted(context, indexFile)
                AtomicFiles.writeTextAutoEncrypted(context, indexFile, plain, encrypt = encrypt)
                count++
            }
        }
        saveLock.withLock {
            root.listFiles()?.filter { it.isDirectory }?.forEach { noteFolder ->
                noteFolder.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(".json", ignoreCase = true) }
                    .forEach { jf ->
                        val plain = AtomicFiles.readTextAutoDecrypted(context, jf)
                        AtomicFiles.writeTextAutoEncrypted(context, jf, plain, encrypt = encrypt)
                        count++
                    }
            }
        }
        count
    }

    /**
     * Searches across all active notebooks' decrypted text, multi-page sticky notes, write boxes,
     * and voice memo transcripts off the UI thread and returns `noteId -> snippet`.
     */
    suspend fun searchNotebookContent(query: String): Map<String, String> = withContext(Dispatchers.IO) {
        val needle = query.trim().lowercase()
        if (needle.length < 2) return@withContext emptyMap()
        val active = _library.value.notebooks.filter { it.deletedAt == null }
        val results = HashMap<String, String>()

        fun extractSnippet(haystack: String): String? {
            val idx = haystack.lowercase().indexOf(needle)
            if (idx < 0) return null
            val start = (idx - 22).coerceAtLeast(0)
            val end = (idx + needle.length + 42).coerceAtMost(haystack.length)
            val prefix = if (start > 0) "…" else ""
            val suffix = if (end < haystack.length) "…" else ""
            return prefix + haystack.substring(start, end).replace('\n', ' ').trim() + suffix
        }

        for (meta in active) {
            val docs = loadPageDocsSync(meta.id).orEmpty()
            var snippet: String? = null
            for (page in docs) {
                for (item in page.items) {
                    val candidate = when (item) {
                        is ItemDoc.Text -> item.text
                        is ItemDoc.Sticky -> {
                            val combined = buildString {
                                if (item.title.isNotBlank()) append(item.title).append(' ')
                                append(item.pages.ifEmpty { listOf(item.text) }.joinToString(" "))
                            }
                            combined
                        }
                        is ItemDoc.WriteBox -> item.convertedText
                        is ItemDoc.MindNode -> "${item.label} ${item.notes} ${item.tag}"
                        is ItemDoc.Table -> item.cells.joinToString(" ")
                        is ItemDoc.WebLink -> "${item.title} ${item.note} ${item.url}"
                        else -> ""
                    }
                    if (candidate.isNotBlank()) {
                        snippet = extractSnippet(candidate)
                        if (snippet != null) break
                    }
                }
                if (snippet != null) break
            }
            if (snippet == null) {
                val vmFile = File(noteDirPath(meta.id), "voice_memos.json")
                if (vmFile.exists()) {
                    val rawVm = AtomicFiles.readTextAutoDecrypted(context, vmFile)
                    snippet = extractSnippet(rawVm)?.let { "Voice: $it" }
                }
            }
            if (snippet != null) results[meta.id] = snippet
        }
        results
    }

    fun meta(id: String): NotebookMeta? = _library.value.notebooks.firstOrNull { it.id == id }

    /** Returns true if any persisted page data already exists on disk for [id]. */
    fun hasStoredPages(id: String): Boolean {
        val dir = noteDirPath(id)
        if (File(dir, "pages.index.json").exists()) return true
        if (File(dir, "note.json").exists()) return true
        val pDir = File(dir, "pages")
        return pDir.listFiles()?.any { it.isFile && it.name.endsWith(".json") } == true
    }

    private fun loadPageDocsSync(id: String): List<PageDoc>? {
        val dir = noteDirPath(id)
        val manifestF = File(dir, "pages.index.json")
        val legacyFile = File(dir, "note.json")
        val pDir = File(dir, "pages")

        // Fast path: only read monolithic note.json when it is small (<= 4 MB) and strictly up-to-date.
        // Large notebooks always load page-by-page from pages/{id}.json to prevent OutOfMemoryError spikes.
        if (legacyFile.exists() && legacyFile.length() <= MAX_MONOLITHIC_SNAPSHOT_BYTES) {
            val snapshotFresh = if (!manifestF.exists()) {
                true
            } else {
                val snapTime = legacyFile.lastModified()
                val manifestTime = manifestF.lastModified()
                val latestPageTime = pDir.listFiles()?.maxOfOrNull { it.lastModified() } ?: 0L
                snapTime >= manifestTime && snapTime >= latestPageTime
            }
            if (snapshotFresh) {
                val fastPages = runCatching {
                    AtomicFiles.readJsonAutoDecrypted(context, legacyFile, json, NoteDoc.serializer()).pages
                }.getOrNull()
                if (!fastPages.isNullOrEmpty()) return fastPages
            }
        }

        // Incremental path: read per-page files via streaming without loading a monolithic note.json into RAM.
        var lazyLegacyById: Map<String, PageDoc>? = null
        fun legacyLookup(pid: String): PageDoc? {
            if (lazyLegacyById == null) {
                val parsed = if (legacyFile.exists()) {
                    runCatching {
                        AtomicFiles.readJsonAutoDecrypted(context, legacyFile, json, NoteDoc.serializer()).pages
                    }.getOrNull()
                } else null
                lazyLegacyById = parsed?.associateBy { it.id }.orEmpty()
            }
            return lazyLegacyById?.get(pid)
        }

        if (manifestF.exists()) {
            val manifest = runCatching {
                AtomicFiles.readJsonAutoDecrypted(context, manifestF, json, PagesManifest.serializer())
            }.getOrNull()
            if (manifest != null && manifest.pageIds.isNotEmpty()) {
                val loaded = ArrayList<PageDoc>(manifest.pageIds.size)
                val files = if (!pDir.exists()) emptySet() else pDir.list()?.toHashSet()
                if (manifest.pdfBase.isNotEmpty() && files == null) error("Cannot read PDF edits")
                for (pid in manifest.pageIds) {
                    val pf = File(pDir, "$pid.json")
                    val hasOverride = files?.contains(pf.name) ?: pf.exists()
                    val pd = if (hasOverride) {
                        runCatching {
                            AtomicFiles.readJsonAutoDecrypted(context, pf, json, PageDoc.serializer())
                        }.getOrNull()
                    } else manifest.pdfBase[pid]?.toDoc(pid)
                    val resolved = pd ?: legacyLookup(pid)
                    if (resolved == null && manifest.pdfBase.isNotEmpty()) error("Missing or unreadable PDF page data")
                    if (resolved != null) loaded += resolved
                }
                if (loaded.isNotEmpty()) return loaded
            }
        }

        if (legacyFile.exists()) {
            val fallback = runCatching {
                AtomicFiles.readJsonAutoDecrypted(context, legacyFile, json, NoteDoc.serializer()).pages
            }.getOrNull()
            if (!fallback.isNullOrEmpty()) return fallback
        }

        // Last-resort recovery: scan pages/ directory if both manifest.json and note.json were missing/corrupted
        val recovered = pDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?.sortedBy { it.lastModified() }
            ?.mapNotNull { f ->
                runCatching {
                    AtomicFiles.readJsonAutoDecrypted(context, f, json, PageDoc.serializer())
                }.getOrNull()
            }
            .orEmpty()
        return recovered.takeIf { it.isNotEmpty() }
    }

    private fun writePageDocsIncremental(
        id: String,
        docs: List<PageDoc>,
        dirtyIds: Set<String>?,
        structureChanged: Boolean,
        writeFullSnapshot: Boolean,
    ) {
        if (docs.isEmpty()) return
        val encrypt = shouldEncryptLocal()
        val pDir = pagesDir(id)
        val mf = manifestFile(id)
        // A full snapshot must agree with every page file, even if a cancelled
        // autosave already consumed the caller's dirty-page flags.
        val writeAllPages = writeFullSnapshot || dirtyIds == null || !mf.exists()
        for (doc in docs) {
            val pf = File(pDir, "${doc.id}.json")
            if (writeAllPages || doc.id in dirtyIds || !pf.exists()) {
                AtomicFiles.writeJsonAutoEncrypted(context, pf, json, PageDoc.serializer(), doc, encrypt)
            }
        }
        val keepIds = docs.map { it.id }.toSet()
        val allExist = docs.all { File(pDir, "${it.id}.json").exists() }
        if ((structureChanged || writeFullSnapshot || !mf.exists()) && allExist) {
            AtomicFiles.writeJsonAutoEncrypted(
                context = context,
                target = mf,
                json = json,
                serializer = PagesManifest.serializer(),
                value = PagesManifest(updatedAt = System.currentTimeMillis(), pageIds = docs.map { it.id }),
                encrypt = encrypt,
            )
            pDir.listFiles()?.forEach { child ->
                if (child.isFile && child.name.endsWith(".json")) {
                    val pid = child.name.removeSuffix(".json")
                    if (pid !in keepIds) child.delete()
                }
            }
        }
        val noteFile = File(noteDir(id), "note.json")
        val totalPageBytes = docs.sumOf { File(pDir, "${it.id}.json").length() }
        val allowMonolithicSnapshot = docs.size <= MAX_MONOLITHIC_SNAPSHOT_PAGES &&
            totalPageBytes <= MAX_MONOLITHIC_SNAPSHOT_BYTES
        if (allowMonolithicSnapshot) {
            if (writeFullSnapshot || structureChanged || !noteFile.exists()) {
                AtomicFiles.writeJsonAutoEncrypted(
                    context = context,
                    target = noteFile,
                    json = json,
                    serializer = NoteDoc.serializer(),
                    value = NoteDoc(pages = docs),
                    encrypt = encrypt,
                )
            }
        } else if (mf.exists() && allExist && noteFile.exists()) {
            // Once per-page files + manifest are durably verified on disk, drop stale oversized note.json
            // so neither save nor reload ever tries to allocate a monolithic multi-hundred-MB String.
            runCatching { noteFile.delete() }
        }
    }

    /** Returns up-to-date serialized library index JSON for storage mirroring/sync. */
    fun readSerializedLibraryIndex(): String =
        json.encodeToString(LibraryIndex.serializer(), _library.value)

    /** Returns up-to-date serialized NoteDoc JSON for sync/export without stale snapshot drift. */
    fun readSerializedNoteDoc(id: String): String {
        val docs = loadPageDocsSync(id)
        return if (docs != null) {
            json.encodeToString(NoteDoc.serializer(), NoteDoc(pages = docs))
        } else {
            val f = File(noteDir(id), "note.json")
            if (f.exists()) AtomicFiles.readTextAutoDecrypted(context, f) else "{}"
        }
    }

    /** Atomically imports a serialized NoteDoc JSON from cloud sync into both snapshot & per-page storage. */
    fun writeSerializedNoteDoc(id: String, rawJson: String) {
        pagesCache.remove(id)
        val parsed = runCatching { json.decodeFromString(NoteDoc.serializer(), rawJson) }.getOrNull()
        if (parsed != null && parsed.pages.isNotEmpty()) {
            writePageDocsIncremental(id, parsed.pages, dirtyIds = null, structureChanged = true, writeFullSnapshot = false)
            pagesCache.put(id, parsed.pages.map { InkCodec.fromDoc(it) })
        } else {
            val target = File(noteDir(id), "note.json")
            AtomicFiles.writeTextAutoEncrypted(context, target, rawJson, encrypt = shouldEncryptLocal())
        }
    }

    suspend fun loadPages(id: String): List<Page> {
        pagesCache.get(id)?.takeIf { it.isNotEmpty() }?.let { return it }
        return withContext(Dispatchers.IO) {
            val docs = loadPageDocsSync(id)
            if (docs.isNullOrEmpty() && pdfFile(id).exists()) {
                error("PDF page metadata is unavailable")
            }
            val decoded = when {
                docs.isNullOrEmpty() -> listOf(Page(UUID.randomUUID().toString(), PageSize.WIDTH, PageSize.HEIGHT, PaperStyle.RULED))
                docs.size >= 16 -> withContext(Dispatchers.Default) {
                    val chunks = docs.chunked((docs.size / 4).coerceAtLeast(4))
                    coroutineScope {
                        chunks.map { chunk -> async { chunk.map { InkCodec.fromDoc(it) } } }
                            .flatMap { it.await() }
                    }
                }
                else -> docs.map { InkCodec.fromDoc(it) }
            }
            pagesCache.put(id, decoded)
            decoded
        }
    }

    suspend fun savePages(
        id: String,
        pages: List<Page>,
        dirtyPageIds: Set<String>? = null,
        structureChanged: Boolean = true,
        writeFullSnapshot: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        if (pages.isEmpty()) return@withContext
        pagesCache.put(id, pages.toList())
        saveLock.withLock {
            val encrypt = shouldEncryptLocal()
            val pDir = pagesDir(id)
            val mf = manifestFile(id)
            val needFullManifest = structureChanged || !mf.exists()
            // Edited pages override the immutable base. Never regenerate the other 1,000
            // files on autosave. Older manifests have an empty base map.
            val base = if (mf.exists() && !writeFullSnapshot && dirtyPageIds != null && pdfFile(id).exists()) {
                AtomicFiles.readJsonAutoDecrypted(context, mf, json, PagesManifest.serializer()).pdfBase
            } else emptyMap()
            val writeAllPages = writeFullSnapshot || dirtyPageIds == null || !mf.exists()

            // Convert & stream-write one page at a time so peak heap stays bounded even for huge notebooks.
            for (page in pages) {
                if (page.id in base && dirtyPageIds != null && page.id !in dirtyPageIds) continue
                val pf = File(pDir, "${page.id}.json")
                if (writeAllPages || (dirtyPageIds != null && page.id in dirtyPageIds) || !pf.exists()) {
                    val doc = InkCodec.toDoc(page)
                    AtomicFiles.writeJsonAutoEncrypted(context, pf, json, PageDoc.serializer(), doc, encrypt)
                }
            }

            val keepIds = pages.map { it.id }.toSet()
            val allExist = pages.all { it.id in base || File(pDir, "${it.id}.json").exists() }
            if ((needFullManifest || writeFullSnapshot) && allExist) {
                AtomicFiles.writeJsonAutoEncrypted(
                    context = context,
                    target = mf,
                    json = json,
                    serializer = PagesManifest.serializer(),
                    value = PagesManifest(version = if (base.isEmpty()) 2 else 3, updatedAt = System.currentTimeMillis(),
                        pageIds = pages.map { it.id }, pdfBase = base.filterKeys { it in keepIds }),
                    encrypt = encrypt,
                )
                pDir.listFiles()?.forEach { child ->
                    if (child.isFile && child.name.endsWith(".json")) {
                        val pid = child.name.removeSuffix(".json")
                        if (pid !in keepIds) child.delete()
                    }
                }
            }

            val noteFile = File(noteDir(id), "note.json")
            val allowMonolithicSnapshot = pages.size <= MAX_MONOLITHIC_SNAPSHOT_PAGES &&
                pages.sumOf { File(pDir, "${it.id}.json").length() } <= MAX_MONOLITHIC_SNAPSHOT_BYTES
            if (allowMonolithicSnapshot) {
                if (writeFullSnapshot || needFullManifest || !noteFile.exists()) {
                    val docs = pages.map { InkCodec.toDoc(it) }
                    AtomicFiles.writeJsonAutoEncrypted(
                        context = context,
                        target = noteFile,
                        json = json,
                        serializer = NoteDoc.serializer(),
                        value = NoteDoc(pages = docs),
                        encrypt = encrypt,
                    )
                }
            } else if (mf.exists() && allExist && noteFile.exists()) {
                runCatching { noteFile.delete() }
            }
        }
        // The library thumbnail shows page 1, so only redraw it when page 1 itself changed.
        val first = pages.firstOrNull()
        if (first != null && (thumbSeen[id] !== first || !thumbFile(id).exists())) {
            runCatching { writeThumbnail(id, pages) }
            thumbSeen[id] = first
        }
        updateIndex {
            it.copy(notebooks = it.notebooks.map { n ->
                if (n.id == id) n.copy(modified = System.currentTimeMillis(), pageCount = pages.size) else n
            })
        }
        val primaryTreeUri = SettingsStore.get(context).settings.value.storageFolderUri
        if (primaryTreeUri.isNotBlank()) {
            val title = meta(id)?.title ?: "Notebook"
            appScope.launch(Dispatchers.IO) {
                runCatching {
                    val pDir = pagesDir(id)
                    val totalBytes = pDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
                    // Avoid building a huge monolithic string for SAF mirroring when a single notebook exceeds 16 MB.
                    if (totalBytes > MAX_SAF_MIRROR_BYTES) return@runCatching
                    val libJson = readSerializedLibraryIndex()
                    val noteJson = readSerializedNoteDoc(id)
                    StorageFolderSync.mirrorNotebook(
                        context = context,
                        treeUriStr = primaryTreeUri,
                        libraryJson = libJson,
                        noteId = id,
                        noteTitle = title,
                        noteJson = noteJson,
                    )
                }
            }
        }
    }

    private fun writeThumbnail(id: String, pages: List<Page>) {
        val page = pages.firstOrNull() ?: return
        val targetWidth = SettingsStore.get(context).settings.value.performanceMode.thumbWidthPx.toFloat()
        val scale = (targetWidth / page.width).coerceAtLeast(0.05f)
        val w = (page.width * scale).toInt().coerceAtLeast(1)
        val h = (page.height * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        var pdf: Bitmap? = null
        try {
            pdf = if (page.pdfPage >= 0) {
                val pp = PdfPages(pdfFile(id))
                try {
                    pp.render(page.pdfPage, w, h, useCache = false)
                } finally {
                    pp.close()
                }
            } else null
            // Render the PDF bitmap at thumbnail size, so draw it with scale 1.
            val canvas = Canvas(bmp)
            PageRenderer(noteDir(id)).renderPage(canvas, page, scale, pdf)
            AtomicFiles.writeBytesAtomic(thumbFile(id)) { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        } finally {
            pdf?.recycle()
            bmp.recycle()
        }
    }

    /**
     * Writes the notebook as a high-fidelity PDF.
     * For PDF-backed notebooks, imports original PDF pages losslessly via PDFBox so original
     * vector text, fonts, paths, and embedded images retain 100% of their true quality, and
     * composites user annotations cleanly on top at crisp 300 DPI.
     */
    suspend fun exportPdf(id: String, pages: List<Page>, out: OutputStream) = withContext(Dispatchers.IO) {
        val srcPdfFile = pdfFile(id)
        val hasSourcePdf = srcPdfFile.exists() && pages.any { it.pdfPage >= 0 }
        if (hasSourcePdf) {
            val exportedLosslessly = runCatching {
                exportPdfLossless(id, srcPdfFile, pages, out)
                true
            }.getOrElse { false }
            if (exportedLosslessly) return@withContext
        }
        exportPdfViaAndroidDocument(id, pages, out)
    }

    private fun exportPdfLossless(id: String, srcPdfFile: File, pages: List<Page>, out: OutputStream) {
        com.pronotes.app.editor.PdfColorPipeline.ensurePdfBoxInitialized()
        val memSetting = com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly()
        val srcDoc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(srcPdfFile, memSetting)
        val outDoc = com.tom_roush.pdfbox.pdmodel.PDDocument(memSetting)
        val tempDocs = ArrayList<com.tom_roush.pdfbox.pdmodel.PDDocument>()
        val renderer = PageRenderer(noteDir(id), isBackgroundRenderer = true)
        try {
            val layerUtility = com.tom_roush.pdfbox.multipdf.LayerUtility(outDoc)
            for (page in pages) {
                val hasValidSrcPage = page.pdfPage in 0 until srcDoc.numberOfPages
                when {
                    hasValidSrcPage && !page.hasExtension -> {
                        val imported = outDoc.importPage(srcDoc.getPage(page.pdfPage))
                        if (page.items.isNotEmpty()) {
                            overlayAnnotationsOnImportedPdfPage(outDoc, imported, page, renderer)
                        }
                    }
                    hasValidSrcPage && page.hasExtension -> {
                        val srcPage = srcDoc.getPage(page.pdfPage)
                        val box = srcPage.cropBox ?: srcPage.mediaBox
                        val rot = ((srcPage.rotation % 360) + 360) % 360
                        val visW = if (rot == 90 || rot == 270) box.height else box.width
                        val visH = if (rot == 90 || rot == 270) box.width else box.height
                        val ptPerUnit = visW / page.baseWidth.coerceAtLeast(1f)
                        val extPtW = (page.width * ptPerUnit).coerceAtLeast(visW)
                        val extPtH = (page.height * ptPerUnit).coerceAtLeast(visH)
                        val extPage = com.tom_roush.pdfbox.pdmodel.PDPage(
                            com.tom_roush.pdfbox.pdmodel.common.PDRectangle(extPtW, extPtH),
                        )
                        outDoc.addPage(extPage)
                        val form = layerUtility.importPageAsForm(srcDoc, page.pdfPage)
                        val offsetX = page.extLeft * ptPerUnit
                        val offsetY = (extPtH - page.extTop * ptPerUnit - visH).coerceAtLeast(0f)
                        com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                            outDoc,
                            extPage,
                            com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND,
                            true,
                            true,
                        ).use { cs ->
                            cs.saveGraphicsState()
                            cs.transform(com.tom_roush.pdfbox.util.Matrix.getTranslateInstance(offsetX, offsetY))
                            cs.drawForm(form)
                            cs.restoreGraphicsState()
                        }
                        if (page.items.isNotEmpty()) {
                            overlayAnnotationsOnRect(outDoc, extPage, page, renderer, extPtW, extPtH)
                        }
                    }
                    else -> {
                        // Added blank/ruled note page inside a PDF notebook: render vector via Android PdfDocument
                        // and import cleanly into the PDFBox output document.
                        val vectorBytes = renderStandaloneVectorPageBytes(page, renderer)
                        if (vectorBytes != null) {
                            val tmpDoc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(vectorBytes)
                            tempDocs += tmpDoc
                            if (tmpDoc.numberOfPages > 0) {
                                outDoc.importPage(tmpDoc.getPage(0))
                            }
                        } else {
                            outDoc.addPage(
                                com.tom_roush.pdfbox.pdmodel.PDPage(
                                    com.tom_roush.pdfbox.pdmodel.common.PDRectangle(
                                        (page.width / 2f).coerceAtLeast(72f),
                                        (page.height / 2f).coerceAtLeast(72f),
                                    ),
                                ),
                            )
                        }
                    }
                }
            }
            outDoc.save(out)
        } finally {
            runCatching { outDoc.close() }
            for (td in tempDocs) runCatching { td.close() }
            runCatching { srcDoc.close() }
            runCatching { renderer.evictCaches() }
        }
    }

    private fun overlayAnnotationsOnImportedPdfPage(
        outDoc: com.tom_roush.pdfbox.pdmodel.PDDocument,
        imported: com.tom_roush.pdfbox.pdmodel.PDPage,
        page: Page,
        renderer: PageRenderer,
    ) {
        val box = imported.cropBox ?: imported.mediaBox
        val rot = ((imported.rotation % 360) + 360) % 360
        val visW = if (rot == 90 || rot == 270) box.height else box.width
        val visH = if (rot == 90 || rot == 270) box.width else box.height
        val bmp = renderAnnotationOverlayBitmap(page, renderer, visW, visH, page.baseWidth) ?: return
        try {
            val pdImg = com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory.createFromImage(outDoc, bmp)
            com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                outDoc,
                imported,
                com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND,
                true,
                true,
            ).use { cs ->
                when (rot) {
                    90 -> {
                        cs.saveGraphicsState()
                        cs.transform(com.tom_roush.pdfbox.util.Matrix(0f, box.height, -box.width, 0f, box.upperRightX, box.lowerLeftY))
                        cs.drawImage(pdImg, 0f, 0f, 1f, 1f)
                        cs.restoreGraphicsState()
                    }
                    180 -> {
                        cs.saveGraphicsState()
                        cs.transform(com.tom_roush.pdfbox.util.Matrix(-box.width, 0f, 0f, -box.height, box.upperRightX, box.upperRightY))
                        cs.drawImage(pdImg, 0f, 0f, 1f, 1f)
                        cs.restoreGraphicsState()
                    }
                    270 -> {
                        cs.saveGraphicsState()
                        cs.transform(com.tom_roush.pdfbox.util.Matrix(0f, -box.height, box.width, 0f, box.lowerLeftX, box.upperRightY))
                        cs.drawImage(pdImg, 0f, 0f, 1f, 1f)
                        cs.restoreGraphicsState()
                    }
                    else -> {
                        cs.drawImage(pdImg, box.lowerLeftX, box.lowerLeftY, box.width, box.height)
                    }
                }
            }
        } finally {
            bmp.recycle()
        }
    }

    private fun overlayAnnotationsOnRect(
        outDoc: com.tom_roush.pdfbox.pdmodel.PDDocument,
        pdPage: com.tom_roush.pdfbox.pdmodel.PDPage,
        page: Page,
        renderer: PageRenderer,
        ptW: Float,
        ptH: Float,
    ) {
        val bmp = renderAnnotationOverlayBitmap(page, renderer, ptW, ptH, page.width) ?: return
        try {
            val pdImg = com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory.createFromImage(outDoc, bmp)
            com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                outDoc,
                pdPage,
                com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND,
                true,
                true,
            ).use { cs ->
                cs.drawImage(pdImg, 0f, 0f, ptW, ptH)
            }
        } finally {
            bmp.recycle()
        }
    }

    private fun renderAnnotationOverlayBitmap(
        page: Page,
        renderer: PageRenderer,
        visWpt: Float,
        visHpt: Float,
        pageCoordWidth: Float,
    ): Bitmap? {
        if (page.items.isEmpty()) return null
        val dpiScale = 300f / 72f
        val rawW = (visWpt * dpiScale).coerceAtLeast(1f)
        val rawH = (visHpt * dpiScale).coerceAtLeast(1f)
        val dimScale = minOf(
            1f,
            3200f / maxOf(rawW, rawH),
            kotlin.math.sqrt(9_000_000f / (rawW * rawH)),
        )
        val bmpW = (rawW * dimScale).toInt().coerceAtLeast(1)
        val bmpH = (rawH * dimScale).toInt().coerceAtLeast(1)
        val bmp = runCatching { Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return null
        bmp.eraseColor(android.graphics.Color.TRANSPARENT)
        val scale = bmpW / pageCoordWidth.coerceAtLeast(1f)
        renderer.renderAnnotationsOnly(Canvas(bmp), page, scale)
        return bmp
    }

    private fun renderStandaloneVectorPageBytes(page: Page, renderer: PageRenderer): ByteArray? = runCatching {
        val wPt = (page.width / 2f).toInt().coerceAtLeast(72)
        val hPt = (page.height / 2f).toInt().coerceAtLeast(72)
        val doc = PdfDocument()
        try {
            val pdfPage = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
            renderer.renderPage(pdfPage.canvas, page, 0.5f, null)
            doc.finishPage(pdfPage)
            java.io.ByteArrayOutputStream().also { doc.writeTo(it) }.toByteArray()
        } finally {
            doc.close()
        }
    }.getOrNull()

    private fun exportPdfViaAndroidDocument(id: String, pages: List<Page>, out: OutputStream) {
        val doc = PdfDocument()
        val renderer = PageRenderer(noteDir(id), isBackgroundRenderer = true)
        val pdfPages = PdfPages(pdfFile(id))
        try {
            pages.forEachIndexed { i, page ->
                val wPt = (page.width / 2f).toInt().coerceAtLeast(72)
                val hPt = (page.height / 2f).toInt().coerceAtLeast(72)
                val pdfPage = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, i + 1).create())
                val bg = if (page.pdfPage >= 0 && pdfPages.exists) {
                    // Fallback raster export still targets crisp 300-DPI class quality instead of 144 DPI.
                    val aspect = page.baseHeight / page.baseWidth.coerceAtLeast(1f)
                    val targetW = (page.baseWidth * 2.1f).toInt().coerceIn(1600, 3200)
                    val targetH = (targetW * aspect).toInt().coerceAtLeast(1)
                    pdfPages.render(page.pdfPage, targetW, targetH, useCache = false)
                } else null
                try {
                    renderer.renderPage(pdfPage.canvas, page, 0.5f, bg)
                    doc.finishPage(pdfPage)
                } finally {
                    bg?.recycle()
                }
            }
            doc.writeTo(out)
        } finally {
            doc.close()
            pdfPages.close()
            renderer.evictCaches()
        }
    }

    internal fun orientedImageBounds(file: File): Pair<Float, Float> {
        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { file.inputStream().use { android.graphics.BitmapFactory.decodeStream(it, null, opts) } }
        val rawW = opts.outWidth.coerceAtLeast(1).toFloat()
        val rawH = opts.outHeight.coerceAtLeast(1).toFloat()
        val orient = runCatching {
            android.media.ExifInterface(file.absolutePath).getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(android.media.ExifInterface.ORIENTATION_NORMAL)
        return when (orient) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90,
            android.media.ExifInterface.ORIENTATION_ROTATE_270,
            android.media.ExifInterface.ORIENTATION_TRANSPOSE,
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> rawH to rawW
            else -> rawW to rawH
        }
    }

    suspend fun saveImage(noteId: String, uri: Uri): String = withContext(Dispatchers.IO) {
        val name = "img_${UUID.randomUUID()}.img"
        val target = File(noteDir(noteId), name)
        (context.contentResolver.openInputStream(uri) ?: error("Can't open file")).use { input ->
            AtomicFiles.writeBytesAtomic(target) { out -> input.copyTo(out) }
        }
        name
    }

    companion object {
        private const val MAX_MONOLITHIC_SNAPSHOT_BYTES = 4L * 1024L * 1024L
        internal const val LARGE_PDF_PAGES = 500
        private const val MAX_MONOLITHIC_SNAPSHOT_PAGES = 24
        private const val MAX_SAF_MIRROR_BYTES = 16L * 1024L * 1024L

        @Volatile private var instance: Repository? = null
        fun get(context: Context): Repository =
            instance ?: synchronized(this) { instance ?: Repository(context.applicationContext).also { instance = it } }
    }
}
