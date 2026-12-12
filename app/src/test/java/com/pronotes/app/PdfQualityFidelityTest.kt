package com.pronotes.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.Repository
import com.pronotes.app.editor.Page
import com.pronotes.app.editor.PdfColorPipeline
import com.pronotes.app.editor.PdfQualityPolicy
import com.pronotes.app.editor.PdfToolsPack
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfQualityFidelityTest {

    @Test
    fun zoomedPagesLeaveCacheSpaceForNeighbours() {
        val bytes = 32 * 1024 * 1024
        for (aspect in listOf(0.5f, 1.414f, 8f, 24f)) {
            val width = PdfQualityPolicy.cachedPageWidth(2688, aspect, bytes)
            val height = (width * aspect).toInt()
            assertTrue(width > 0 && height in 1..8192)
            assertTrue(width.toLong() * height * 4 * 3 <= bytes)
        }
        assertEquals(1080, PdfQualityPolicy.cachedPageWidth(1080, 1.414f, bytes))
    }

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun createVectorPdf(file: File, pagesSpec: List<Pair<String, PDRectangle>>) {
        PdfColorPipeline.init(app)
        PdfColorPipeline.ensurePdfBoxInitialized()
        PDDocument().use { doc ->
            for ((text, rect) in pagesSpec) {
                val page = PDPage(rect)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA, 14f)
                    cs.newLineAtOffset(72f, rect.height - 96f)
                    cs.showText(text)
                    cs.endText()
                }
            }
            doc.save(file)
        }
    }

    @Test
    fun pdfQualityPolicy_preservesNativeDisplayAndZoomSharpness() {
        val a4Aspect = 1.414f
        // Standard 1080p display must never drop to a blurry 920px width.
        val phoneBase = PdfQualityPolicy.editorBaseRenderWidth(1080, a4Aspect)
        assertTrue("Expected >= 1080px on 1080p display, got $phoneBase", phoneBase >= 1080)

        // High-DPI tablet / zoomed page should exceed the legacy 1600px cap.
        val tabletBase = PdfQualityPolicy.editorBaseRenderWidth(2200, a4Aspect)
        assertTrue("Expected >= 2176px on tablet display, got $tabletBase", tabletBase >= 2176)

        // Detail tile retains 1:1 display pixels up to 3840px while staying inside pixel budget.
        val (tileW, tileH) = PdfQualityPolicy.editorDetailTileSize(800f, 600f, 3.5f)
        assertEquals(2800, tileW)
        assertEquals(2100, tileH)
        val (hugeW, hugeH) = PdfQualityPolicy.editorDetailTileSize(2000f, 2000f, 4.0f)
        assertTrue("Detail tile must stay within OOM pixel cap", hugeW.toLong() * hugeH.toLong() <= PdfQualityPolicy.EDITOR_DETAIL_PIXEL_BUDGET.toLong() + 10_000L)

        // Detail tile trigger activates whenever zoom exceeds cached bitmap sharpness, and stays quiet otherwise.
        assertFalse(PdfQualityPolicy.shouldRequestDetailTile(1200f, 1280))
        assertFalse(PdfQualityPolicy.shouldRequestDetailTile(2000f, 2048))
        assertTrue(PdfQualityPolicy.shouldRequestDetailTile(2400f, 2048))

        // Book Reader scales crisply with zoom past the legacy 1640px cap.
        val readerNormal = PdfQualityPolicy.bookReaderRenderWidth(1080f, 1.0f)
        val readerZoomed = PdfQualityPolicy.bookReaderRenderWidth(1080f, 2.2f)
        assertTrue("Expected crisp Book Reader base width >= 1280, got $readerNormal", readerNormal >= 1280)
        assertTrue("Expected zoomed Book Reader width >= 2560, got $readerZoomed", readerZoomed >= 2560)
    }

    @Test
    fun exportPdf_retainsOriginalVectorTextAndExactDimensionsLosslessly() = runBlocking {
        val repo = Repository.get(app)
        val noteId = "pdf_fidelity_${System.currentTimeMillis()}"
        val noteDir = repo.noteDir(noteId)
        try {
            val srcPdf = repo.pdfFile(noteId)
            createVectorPdf(
                srcPdf,
                listOf(
                    "ProNotes True Vector Quality Page One" to PDRectangle.LETTER,
                    "ProNotes Extended Vector Quality Page Two" to PDRectangle.A4,
                ),
            )
            val pages = listOf(
                Page(
                    id = "p0",
                    width = PDRectangle.LETTER.width * 2f,
                    height = PDRectangle.LETTER.height * 2f,
                    paper = PaperStyle.BLANK,
                    pdfPage = 0,
                ),
                Page(
                    id = "p1",
                    width = PDRectangle.A4.width * 2f + 300f,
                    height = PDRectangle.A4.height * 2f,
                    paper = PaperStyle.BLANK,
                    pdfPage = 1,
                    extRight = 300f,
                ),
            )
            val out = ByteArrayOutputStream()
            repo.exportPdf(noteId, pages, out)
            val exportedBytes = out.toByteArray()
            assertTrue("Exported PDF must be non-empty", exportedBytes.isNotEmpty())

            PDDocument.load(exportedBytes).use { exported ->
                assertEquals(2, exported.numberOfPages)
                val p0Box = exported.getPage(0).mediaBox
                assertEquals(PDRectangle.LETTER.width, p0Box.width, 0.5f)
                assertEquals(PDRectangle.LETTER.height, p0Box.height, 0.5f)

                val p1Box = exported.getPage(1).mediaBox
                assertTrue("Extended page width should exceed base A4 width", p1Box.width > PDRectangle.A4.width + 100f)

                val extracted = PDFTextStripper().getText(exported)
                assertTrue(
                    "Page 1 vector text must remain selectable (not rasterized); got: $extracted",
                    extracted.contains("ProNotes True Vector Quality Page One"),
                )
                assertTrue(
                    "Page 2 extended vector text must remain selectable (not rasterized); got: $extracted",
                    extracted.contains("ProNotes Extended Vector Quality Page Two"),
                )
            }
        } finally {
            noteDir.deleteRecursively()
        }
    }

    @Test
    fun mergePdfFiles_mergesLosslesslyWithoutRasterizingVectors() {
        val dir = File(app.cacheDir, "pdf_merge_test_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val a = File(dir, "a.pdf")
            val b = File(dir, "b.pdf")
            val merged = File(dir, "merged.pdf")
            createVectorPdf(a, listOf("Source Alpha Crisp Vector Text" to PDRectangle.LETTER))
            createVectorPdf(b, listOf("Source Beta Crisp Vector Text" to PDRectangle.A4))

            val ok = PdfToolsPack.mergePdfFiles(listOf(a, b), merged)
            assertTrue("Lossless PDF merge must succeed", ok)
            assertTrue("Merged PDF must exist", merged.exists() && merged.length() > 0L)

            PDDocument.load(merged).use { doc ->
                assertEquals(2, doc.numberOfPages)
                val text = PDFTextStripper().getText(doc)
                assertTrue("Merged PDF must retain first source vector text", text.contains("Source Alpha Crisp Vector Text"))
                assertTrue("Merged PDF must retain second source vector text", text.contains("Source Beta Crisp Vector Text"))
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}
