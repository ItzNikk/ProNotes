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
}
