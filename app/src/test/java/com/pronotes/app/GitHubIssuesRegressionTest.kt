package com.pronotes.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.pronotes.app.data.AtomicFiles
import com.pronotes.app.data.ExternalNoteImporter
import com.pronotes.app.data.PageDoc
import com.pronotes.app.data.PageSize
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.Repository
import com.pronotes.app.data.SettingsStore
import com.pronotes.app.editor.EditorViewModel
import com.pronotes.app.editor.Page
import com.pronotes.app.editor.PdfColorPipeline
import com.pronotes.app.library.isSymbolFolderBadge
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GitHubIssuesRegressionTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test
    fun issue18_quickBoxSupportsTenShortcutsPerSide() {
        assertEquals(10, com.pronotes.app.editor.QUICK_PEN_SLOTS_PER_SIDE)
    }

    @Test
    fun issue20_eachHardwareKeyRetainsItsOwnActionAndDevice() {
        val store = SettingsStore.get(app)
        val pen = store.registerPen("pen-regression-${UUID.randomUUID()}", brand = "Regression stylus")
        val a = com.pronotes.app.data.StylusKeyBinding(601, "test-device-a", com.pronotes.app.data.PenAction.NEXT_COLOR)
        val b = com.pronotes.app.data.StylusKeyBinding(602, "test-device-a", com.pronotes.app.data.PenAction.TOGGLE_ERASER)
        val c = com.pronotes.app.data.StylusKeyBinding(601, "test-device-b", com.pronotes.app.data.PenAction.UNDO)
        try {
            listOf(a, b, c).forEach { store.assignStylusKey(pen.name, it) }
            assertEquals(setOf(a, b, c), store.pens.value.first { it.name == pen.name }.keyBindings.toSet())
            val updated = a.copy(action = com.pronotes.app.data.PenAction.LAST_TOOL)
            store.assignStylusKey(pen.name, updated)
            assertEquals(setOf(updated, b, c), store.pens.value.first { it.name == pen.name }.keyBindings.toSet())
        } finally {
            store.forgetPen(pen.name)
        }
    }

    @Test
    fun issue11_largeNotebookSavesPerPageWithoutMonolithicNoteJson() = runBlocking {
        val repo = Repository.get(app)
        val noteId = repo.createNotebook("Large Notebook", null, 0xFF3D6CF4.toInt(), PaperStyle.RULED)
        val pages = (1..30).map { idx ->
            Page(
                id = "page_$idx",
                width = PageSize.WIDTH,
                height = PageSize.HEIGHT,
                paper = PaperStyle.RULED,
            )
        }
        repo.savePages(noteId, pages, dirtyPageIds = null, structureChanged = true, writeFullSnapshot = true)

        val dir = repo.noteDir(noteId)
        assertTrue("Manifest should exist", File(dir, "pages.index.json").exists())
        assertFalse("Large notebook should not allocate monolithic note.json", File(dir, "note.json").exists())
        assertTrue("hasStoredPages should be true", repo.hasStoredPages(noteId))

        // Verify streaming round-trip reload
        val reloaded = repo.loadPages(noteId)
        assertEquals(30, reloaded.size)
        assertEquals("page_1", reloaded.first().id)
        assertEquals("page_30", reloaded.last().id)
    }

    @Test
    fun issue11_atomicFilesStreamsJsonEncryptedAndPlaintext() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val doc = PageDoc(
            id = "stream-page-1",
            width = PageSize.WIDTH,
            height = PageSize.HEIGHT,
            paper = PaperStyle.DOTTED,
            bookmarked = true,
            bookmarkTitle = "Chapter 1",
        )
        val plainFile = File(app.cacheDir, "test_plain_${UUID.randomUUID()}.json")
        val encFile = File(app.cacheDir, "test_enc_${UUID.randomUUID()}.json")
        try {
            AtomicFiles.writeJsonAutoEncrypted(app, plainFile, json, PageDoc.serializer(), doc, encrypt = false)
            val readPlain = AtomicFiles.readJsonAutoDecrypted(app, plainFile, json, PageDoc.serializer())
            assertEquals(doc, readPlain)

            AtomicFiles.writeJsonAutoEncrypted(app, encFile, json, PageDoc.serializer(), doc, encrypt = true)
            val readEnc = AtomicFiles.readJsonAutoDecrypted(app, encFile, json, PageDoc.serializer())
            assertEquals(doc, readEnc)
        } finally {
            plainFile.delete()
            encFile.delete()
        }
    }

    @Test
    fun issue10_editorViewModelInitializesStudyStoreBeforeInit() = runBlocking {
        val repo = Repository.get(app)
        val noteId = repo.createNotebook("Study Init Test", null, 0xFF3D6CF4.toInt(), PaperStyle.RULED)
        val vm = EditorViewModel(app, noteId)
        assertNotNull("StudyStore must never be null after construction", vm.study)
        assertNotNull("Thumbs cache must be initialized", vm.thumbs)
        assertFalse("Fresh notebook should not be marked loadFailed", vm.loadFailed)
    }

    @Test
    fun issue9_flexArchiveStreamsFromDiskWithBookmarksAndPrefixWrapper() {
        val flexFile = File(app.cacheDir, "GROSS ANATOMY_${UUID.randomUUID()}.flex")
        val targetPdf = File(app.cacheDir, "target_${UUID.randomUUID()}.pdf")
        try {
            // Write a Flexcil-style ZIP archive containing JSON bookmarks + note metadata
            ZipOutputStream(FileOutputStream(flexFile)).use { zos ->
                zos.putNextEntry(ZipEntry("meta/bookmarks.json"))
                zos.write(
                    """{"bookmarks":[{"pageNumber":1,"title":"Thorax"},{"pageNumber":3,"title":"Burns"}]}""".toByteArray(Charsets.UTF_8),
                )
                zos.closeEntry()
            }
            assertTrue(ExternalNoteImporter.isExternalNoteArchive("GROSS ANATOMY.flex", "application/octet-stream"))
            val result = ExternalNoteImporter.importExternalArchiveFile(
                context = app,
                archiveFile = flexFile,
                title = "GROSS ANATOMY",
                ext = "flex",
                sourceApp = "Flexcil",
                targetPdfFile = targetPdf,
                saveAssetBytes = { _, _ -> null },
            )
            assertEquals("Flexcil", result.sourceApp)
            assertTrue("Should preserve bookmarks from Flexcil JSON sidecar", result.stats.bookmarkCount >= 2)
            assertEquals("Thorax", result.pages[0].bookmarkTitle)
            assertEquals("Burns", result.pages[2].bookmarkTitle)
        } finally {
            flexFile.delete()
            targetPdf.delete()
        }
    }

    @Test
    fun issue9_folderBadgeClassifiesWordTagsVsEmojiSymbols() {
        assertFalse("Word label 'Study' must render as chip, not clipped circle text", isSymbolFolderBadge("Study"))
        assertFalse("Word label 'Med' must render as chip", isSymbolFolderBadge("Med"))
        assertTrue("Single letter renders cleanly in circle", isSymbolFolderBadge("A"))
        assertTrue("Emoji symbol renders cleanly in circle", isSymbolFolderBadge("📚"))
        assertFalse("Blank tag is not a badge", isSymbolFolderBadge("   "))
    }

    @Test
    fun issue9_librarySortAndPdfColorPreferencePersistAcrossReload() {
        val store = SettingsStore.get(app)
        store.update { it.copy(librarySort = "NAME", libraryListView = true, pdfAccurateColors = true) }
        assertEquals("NAME", store.settings.value.librarySort)
        assertTrue(store.settings.value.libraryListView)
        assertTrue(store.settings.value.pdfAccurateColors)
        assertTrue(PdfColorPipeline.userForceAccurateColors)

        // Reset defaults after verifying SharedPreferences write
        val prefs = app.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
        assertEquals("NAME", prefs.getString("librarySort", null))
        assertTrue(prefs.getBoolean("libraryListView", false))
        assertTrue(prefs.getBoolean("pdfAccurateColors", false))

        store.update { it.copy(librarySort = "MODIFIED", libraryListView = false, pdfAccurateColors = false) }
    }

    @Test
    fun issue9_pdfColorPipelineDetectsAndFixesRedBlueSwap() {
        val probeBytes = PdfColorPipeline.buildRedColorProbePdf()
        val header = String(probeBytes, 0, 8, Charsets.US_ASCII)
        assertTrue("Probe must be a valid PDF header", header.startsWith("%PDF-1.4"))
        assertTrue("Probe must include SMask patch", String(probeBytes, Charsets.ISO_8859_1).contains("/SMask"))

        // Pure blue (swapped red) is flagged; pure red is not
        assertTrue(PdfColorPipeline.isRedBlueSwapped(Color.rgb(20, 30, 210)))
        assertFalse(PdfColorPipeline.isRedBlueSwapped(Color.rgb(210, 30, 20)))

        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(25, 110, 220))
        PdfColorPipeline.swapRedBlueInPlace(bmp)
        val fixed = bmp.getPixel(2, 2)
        assertEquals(220, Color.red(fixed))
        assertEquals(110, Color.green(fixed))
        assertEquals(25, Color.blue(fixed))
        bmp.recycle()
    }
}
