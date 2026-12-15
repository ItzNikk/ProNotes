package com.pronotes.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.pronotes.app.data.ExternalNoteImporter
import com.pronotes.app.editor.PdfColorPipeline
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FlexcilArchiveMultiImportTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun buildPdfBytes(titleLine: String, pages: Int = 2): ByteArray {
        PdfColorPipeline.init(app)
        PdfColorPipeline.ensurePdfBoxInitialized()
        val out = ByteArrayOutputStream()
        PDDocument().use { doc ->
            repeat(pages) { idx ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 14f)
                    cs.newLineAtOffset(64f, page.mediaBox.height - 80f)
                    cs.showText("$titleLine Page ${idx + 1}")
                    cs.endText()
                }
            }
            doc.save(out)
        }
        return out.toByteArray()
    }

    @Test
    fun largePdfRoundTripKeepsOrderAndOnlyWritesEditedPages() = kotlinx.coroutines.runBlocking {
        val source = File.createTempFile("long-book", ".pdf", app.cacheDir)
        try {
            source.writeBytes(buildPdfBytes("Chapter", 1001))
            val repo = com.pronotes.app.data.Repository.get(app)
            val id = repo.importPdf(android.net.Uri.fromFile(source), null)
            val dir = repo.noteDir(id)
            fun edits() = File(dir, "pages").listFiles().orEmpty().filter { it.extension == "json" }
            fun fromDisk() = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                .decodeFromString(com.pronotes.app.data.NoteDoc.serializer(), repo.readSerializedNoteDoc(id)).pages

            assertTrue(edits().isEmpty())
            val original = fromDisk()
            assertEquals((0..1000).toList(), original.map { it.pdfPage })
            val pages = repo.loadPages(id).toMutableList()
            val marked = pages[500].copy(bookmarked = true, bookmarkTitle = "Review")
            pages[500] = marked
            repo.savePages(id, pages, dirtyPageIds = setOf(marked.id), structureChanged = false)
            assertEquals(listOf(marked.id), edits().map { it.nameWithoutExtension })
            val reopened = fromDisk()
            assertEquals(1001, reopened.size)
            assertEquals(original.first(), reopened.first())
            assertEquals(original.last(), reopened.last())
            assertEquals("Review", reopened[500].bookmarkTitle)
            pages.removeAt(1)
            repo.savePages(id, pages, dirtyPageIds = emptySet(), structureChanged = true)
            assertEquals(pages.map { it.id }, fromDisk().map { it.id })
        } finally {
            source.delete()
        }
    }

    @Test
    fun flexArchiveMultiImportExtractsAllPdfsNestedSubArchiveAndFolderHierarchy() {
        val workDir = File(app.cacheDir, "flex_multi_test_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val pdf1Bytes = buildPdfBytes("Quantum Lectures", pages = 2)
            // Prefix pdf2 with synthetic binary Flexcil header bytes to verify %PDF- slicing recovery
            val pdf2Raw = buildPdfBytes("Linear Algebra", pages = 1)
            val pdf2Prefixed = byteArrayOf(0x46, 0x4C, 0x58, 0x00, 0x01, 0x02, 0x03, 0x04) + pdf2Raw
            val pdf3Bytes = buildPdfBytes("Nested SubArchive Paper", pages = 3)

            // Build nested .flx sub-archive containing pdf3 inside "Papers"
            val subArchiveFile = File(workDir, "nested.flx")
            ZipOutputStream(FileOutputStream(subArchiveFile)).use { zos ->
                zos.putNextEntry(ZipEntry("Papers/deep_paper.pdf"))
                zos.write(pdf3Bytes)
                zos.closeEntry()
            }

            // Build top-level .flex archive with manifest JSON describing folders and UUID PDF stems
            val manifestJson = """
                {
                  "folders": [
                    {"id": "f_root", "name": "University", "parentId": null},
                    {"id": "f_sem", "name": "Semester 2", "parentId": "f_root"}
                  ],
                  "documents": [
                    {"id": "11111111-1111-1111-1111-111111111111", "title": "Quantum Lecture Notes", "folderId": "f_sem"},
                    {"id": "22222222-2222-2222-2222-222222222222", "title": "Linear Algebra Workbook", "folderId": "f_root"}
                  ]
                }
            """.trimIndent()

            val flexArchive = File(workDir, "Flexcil_Backup.flex")
            ZipOutputStream(FileOutputStream(flexArchive)).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifestJson.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("documents/11111111-1111-1111-1111-111111111111.pdf"))
                zos.write(pdf1Bytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("documents/22222222-2222-2222-2222-222222222222.pdf"))
                zos.write(pdf2Prefixed)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("Extra/ArchivePack.flx"))
                zos.write(subArchiveFile.readBytes())
                zos.closeEntry()
            }

            var seq = 0
            val targets = HashMap<String, File>()
            val imported = ArrayList<Pair<String, ExternalNoteImporter.ArchiveDocumentEntry>>()

            val summary = ExternalNoteImporter.importExternalArchiveFileMulti(
                context = app,
                archiveFile = flexArchive,
                archiveTitle = "Flexcil_Backup",
                ext = "flex",
                sourceApp = "Flexcil",
                parentFolderPath = emptyList(),
                createPdfTarget = {
                    val noteId = "note_${++seq}"
                    val pdfFile = File(workDir, "$noteId.pdf")
                    targets[noteId] = pdfFile
                    noteId to pdfFile
                },
                saveAssetBytes = { _, _, _ -> null },
                onDocumentReady = { noteId, doc -> imported += noteId to doc },
            )

            assertEquals(3, summary.importedCount)
            assertEquals(0, summary.skippedCount)
            assertEquals(3, imported.size)

            val quantum = imported.firstOrNull { it.second.title == "Quantum Lecture Notes" }
            assertTrue("Expected Quantum Lecture Notes to be imported", quantum != null)
            assertEquals(listOf("University", "Semester 2"), quantum!!.second.folderPath)
            assertEquals(2, quantum.second.pages.size)
            assertTrue(quantum.second.hasPdfBackground)
            assertTrue(targets[quantum.first]!!.exists() && targets[quantum.first]!!.length() > 100L)

            val linear = imported.firstOrNull { it.second.title == "Linear Algebra Workbook" }
            assertTrue("Expected prefixed Linear Algebra PDF to be repaired and imported", linear != null)
            assertEquals(listOf("University"), linear!!.second.folderPath)
            assertEquals(1, linear.second.pages.size)
            assertTrue(targets[linear.first]!!.readBytes().take(5).toByteArray().decodeToString() == "%PDF-")

            val nested = imported.firstOrNull { it.second.title.contains("deep_paper", ignoreCase = true) }
            assertTrue("Expected nested .flx PDF to be imported", nested != null)
            assertEquals(3, nested!!.second.pages.size)
            assertTrue("Expected nested folder path to preserve Extra/ArchivePack/Papers", nested.second.folderPath.contains("Papers"))
        } finally {
            workDir.deleteRecursively()
        }
    }

    @Test
    fun issue14_flexcilBackupWithItemInfoAndExtensionlessUriImportsCleanlyWithoutBinaryDump() = kotlinx.coroutines.runBlocking {
        val workDir = File(app.cacheDir, "issue14_test_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val pdfBytes = buildPdfBytes("Cell Biology Chapter 1", pages = 2)
            val flxBackupFile = File(workDir, "document_no_ext")
            ZipOutputStream(FileOutputStream(flxBackupFile)).use { zos ->
                // Issue #14 structure: flexcilbackup/Documents/Untitled folder/.itemInfo + inner PDF/doc
                zos.putNextEntry(ZipEntry("flexcilbackup/Documents/Untitled folder/.itemInfo"))
                zos.write(
                    """{"id":"doc-14","title":"Cell Biology Lecture","folderName":"Biology 101"}""".toByteArray(Charsets.UTF_8),
                )
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("flexcilbackup/Documents/Untitled folder/doc-14"))
                zos.write(pdfBytes)
                zos.closeEntry()
            }

            // Simulate Android ContentResolver URI with NO extension (only magic bytes reveal Flexcil archive)
            val repo = com.pronotes.app.data.Repository.get(app)
            val batch = repo.importFilesBatch(
                uris = listOf(android.net.Uri.fromFile(flxBackupFile)),
                folderId = null,
            )
            assertEquals(1, batch.createdNoteIds.size)
            val noteId = batch.createdNoteIds.first()
            val meta = repo.library.value.notebooks.first { it.id == noteId }
            assertTrue("Expected Cell Biology title from .itemInfo, got ${meta.title}", meta.title.contains("Cell Biology", ignoreCase = true))
            assertTrue("Expected imported Flexcil backup PDF to preserve PDF background", meta.fromPdf)
            assertEquals(2, meta.pageCount)

            // Ensure "flexcilbackup" noise segment was stripped from created folder hierarchy
            val folderNames = repo.library.value.folders.map { it.name.lowercase() }
            assertTrue("Should not create a flexcilbackup noise folder", "flexcilbackup" !in folderNames)

            // Verify raw corrupt binary file is rejected rather than dumped into garbage text pages
            val rawBin = File(workDir, "corrupt_binary.dat")
            rawBin.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x7F, 0x1B, 0x05, 0x00, 0x10) + ByteArray(512) { 0xFF.toByte() })
            val failed = runCatching {
                repo.importFilesBatch(listOf(android.net.Uri.fromFile(rawBin)), folderId = null)
            }.isFailure
            assertTrue("Corrupt binary stream must be rejected instead of dumped into notebook text pages", failed)
        } finally {
            workDir.deleteRecursively()
        }
    }
}
