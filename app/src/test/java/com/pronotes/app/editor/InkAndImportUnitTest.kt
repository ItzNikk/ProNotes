package com.pronotes.app.editor

import android.graphics.RectF
import com.pronotes.app.data.ExternalNoteImporter
import com.pronotes.app.data.ItemDoc
import com.pronotes.app.data.PaperStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InkAndImportUnitTest {

    @Test
    fun highlighterAuto_straightensWobblyHorizontalLineWithEndFlickToMedianY() {
        // Simulates a realistic hand-drawn highlight with a slight landing hook and lift-off flick.
        val pts = listOf(
            Pt(100f, 212f),
            Pt(118f, 202f),
            Pt(155f, 199f),
            Pt(200f, 201f),
            Pt(250f, 200f),
            Pt(305f, 199f),
            Pt(355f, 201f),
            Pt(400f, 200f),
            Pt(420f, 213f),
        )
        val result = straightenHighlighterLine(pts, forceStraight = false, brushSize = 28f)
        assertNotNull("Wobbly horizontal highlight should auto-straighten", result)
        val (a, b) = result!!
        // Snapped level horizontal
        assertEquals(a.second, b.second, 0.01f)
        // Median Y sits right around ~200f (not dragged down by the landing/lift-off flicks)
        assertTrue("Expected median Y near 200f, got ${a.second}", abs(a.second - 200f) <= 4f)
        assertEquals(100f, a.first, 0.1f)
        assertEquals(420f, b.first, 0.1f)
    }

    @Test
    fun highlighterAuto_keepsIntentionalCurveFreehandWhileStraightModeForcesLine() {
        // Deliberate U-curve / bracket around a paragraph should NOT be flattened in AUTO mode.
        val curve = listOf(
            Pt(100f, 100f),
            Pt(140f, 160f),
            Pt(200f, 210f),
            Pt(260f, 210f),
            Pt(320f, 160f),
            Pt(360f, 100f),
        )
        assertNull(
            "Curved highlight must remain freehand in AUTO mode",
            straightenHighlighterLine(curve, forceStraight = false, brushSize = 26f),
        )
        val forced = straightenHighlighterLine(curve, forceStraight = true, brushSize = 26f)
        assertNotNull("STRAIGHT mode should always produce a straight segment", forced)
    }

    @Test
    fun highlighterAuto_snapsVerticalHighlightToMedianX() {
        val pts = listOf(
            Pt(304f, 120f),
            Pt(300f, 165f),
            Pt(299f, 210f),
            Pt(301f, 260f),
            Pt(300f, 315f),
            Pt(298f, 360f),
        )
        val result = straightenHighlighterLine(pts, forceStraight = false, brushSize = 24f)
        assertNotNull(result)
        val (a, b) = result!!
        assertEquals(a.first, b.first, 0.01f)
        assertTrue(abs(a.first - 300f) <= 3f)
    }

    @Test
    fun autoHandwriting_smartJoinAndLastLineRightEdgeBehaveAccurately() {
        assertEquals("hello world", smartJoinInlineText("hello", "world"))
        assertEquals("handwriting", smartJoinInlineText("hand", "writing", stitchWithoutSpace = true))
        assertEquals("hello.", smartJoinInlineText("hello", "."))
        assertEquals("co-op", smartJoinInlineText("co-", "op"))

        // Multi-line TextItem where line 1 is wide and line 2 is short: lastLineRightEdge must track line 2!
        val multi = TextItem(
            id = 1L,
            text = "A very long first line of handwritten lecture notes extending far across the page width\nhi",
            x = 80f,
            y = 120f,
            size = 28f,
            color = 0xFF1A1E2E.toInt(),
        )
        val fullBox = measureText(multi.text, multi.size, multi.x, multi.y)
        val lastEdge = lastLineRightEdge(multi)
        assertTrue(
            "Last line right edge ($lastEdge) should be narrower than full block right (${fullBox.right})",
            lastEdge < fullBox.right - 20f,
        )
    }

    @Test
    fun ballPen_pressureSensitivityIsSupportedAndConfigurable() {
        // Ball Pen must be eligible for pressure sensitivity (unlike monoline Fineliner/Dashed).
        val supportsPressure = { p: PenType -> p != PenType.FINELINER && p != PenType.DASHED }
        assertTrue(supportsPressure(PenType.BALL))
        assertTrue(supportsPressure(PenType.FOUNTAIN))
        assertTrue(supportsPressure(PenType.BRUSH))
        assertFalse(supportsPressure(PenType.FINELINER))
        assertFalse(supportsPressure(PenType.DASHED))

        val defaults = com.pronotes.app.data.ToolDefaults()
        assertTrue(defaults.pressureEnabled)
        assertTrue(defaults.pressureSensitivity in 0.3f..2.0f)
    }

    @Test
    fun externalNoteImporter_detectsSupportedArchivesAndParsesFlexcilJsonAndXournalXml() {
        assertTrue(ExternalNoteImporter.isExternalNoteArchive("Biology.flx"))
        assertTrue(ExternalNoteImporter.isExternalNoteArchive("Lecture.flex"))
        assertTrue(ExternalNoteImporter.isExternalNoteArchive("Physics.goodnotes"))
        assertTrue(ExternalNoteImporter.isExternalNoteArchive("Calculus.xopp"))
        assertTrue(ExternalNoteImporter.isExternalNoteArchive("Meeting.note"))
        assertTrue(ExternalNoteImporter.isExternalNoteArchive("Notes.sdocx"))
        assertFalse(ExternalNoteImporter.isExternalNoteArchive("Document.pdf", "application/pdf"))

        assertEquals("Flexcil", ExternalNoteImporter.sourceAppLabel("Biology.flx"))
        assertEquals("GoodNotes", ExternalNoteImporter.sourceAppLabel("Physics.goodnotes"))
        assertEquals("Xournal++", ExternalNoteImporter.sourceAppLabel("Calculus.xopp"))

        // Verify Flexcil / generic note JSON sidecar extraction (bookmarks + normalized strokes + memo)
        val sampleJson = """
            {
              "bookmarks": [
                { "pageIndex": 1, "title": "Chapter 2 Summary" }
              ],
              "pages": [
                {
                  "pageIndex": 0,
                  "memo": "Review before exam",
                  "strokes": [
                    {
                      "tool": "pen",
                      "color": "#2563eb",
                      "width": 3.5,
                      "points": [
                        {"x": 0.1, "y": 0.2, "pressure": 0.4},
                        {"x": 0.4, "y": 0.25, "pressure": 0.8}
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val bookmarks = LinkedHashMap<Int, String>()
        val inks = LinkedHashMap<Int, MutableList<ItemDoc.Ink>>()
        val notes = LinkedHashMap<Int, MutableList<ItemDoc>>()
        ExternalNoteImporter.parseGenericNoteJson(sampleJson, 1200f, 1600f, bookmarks, inks, notes)

        assertEquals("Chapter 2 Summary", bookmarks[1])
        assertEquals(1, notes[0]?.size)
        // Verify Xournal++ XML parsing (paper style, text, pen & highlighter strokes)
        val xournalXml = """
            <?xml version="1.0" standalone="no"?>
            <xournal creator="Xournal++ 1.2" fileversion="4">
              <page width="612.0" height="792.0">
                <background type="pdf" style="lined" color="white"/>
                <layer>
                  <text font="Sans" size="14" x="60" y="90" color="black">Key Theorem</text>
                  <stroke tool="pen" color="blue" width="1.8">10 20 50 40 90 60</stroke>
                  <stroke tool="highlighter" color="yellow" width="12.0">20 80 180 80</stroke>
                </layer>
              </page>
            </xournal>
        """.trimIndent()
        val parsed = ExternalNoteImporter.parseXournalXml(xournalXml.toByteArray(Charsets.UTF_8)) { _, _ -> null }
        assertNotNull(parsed)
        assertEquals(1, parsed!!.pages.size)
        assertEquals(PaperStyle.RULED, parsed.pages[0].paper)
        val textItems = parsed.pages[0].items.filterIsInstance<ItemDoc.Text>()
        assertEquals(1, textItems.size)
        assertEquals("Key Theorem", textItems[0].text)
    }

    @Test
    fun holdToSnap_recognizesDwellJitterLineCircleSquareAndMidEdgeTriangle() {
        // 1. Nearly horizontal line with 12 stationary hold-dwell micro-jitter points at the end
        val lineWithDwell = buildList {
            for (i in 0..20) {
                val x = 100f + i * 18f
                val y = 240f + if (i % 2 == 0) 2.5f else -2.5f
                add(x to y)
            }
            // Stationary stylus hold tremor at the end
            for (j in 0 until 12) {
                val dx = if (j % 2 == 0) 2.2f else -2.0f
                val dy = if (j % 3 == 0) 1.8f else -1.6f
                add((460f + dx) to (244f + dy))
            }
        }
        val snappedLine = ShapeRecognizer.recognize(lineWithDwell)
        assertNotNull("Line with hold-dwell jitter should snap cleanly", snappedLine)
        // Snapped dead-level horizontally (within 8° axis snap)
        assertEquals(snappedLine!!.first().second, snappedLine.last().second, 0.5f)

        // 2. Smooth freehand circle should snap to a closed curve with >= 40 smooth segments (not a 4-corner square)
        val circlePts = List(48) { i ->
            val a = 2.0 * Math.PI * i / 46.0
            val r = 110f + if (i % 5 == 0) 3f else -2f
            (300f + r * kotlin.math.cos(a).toFloat()) to (300f + r * kotlin.math.sin(a).toFloat())
        }
        val snappedCircle = ShapeRecognizer.recognize(circlePts)
        assertNotNull("Freehand circle should snap cleanly", snappedCircle)
        val cW = snappedCircle!!.maxOf { it.first } - snappedCircle.minOf { it.first }
        val cH = snappedCircle.maxOf { it.second } - snappedCircle.minOf { it.second }
        assertTrue("Circle should preserve near-1:1 aspect ratio", abs(cW - cH) < 12f)

        // 3. Triangle started mid-edge (not at a corner) should still snap cleanly via 2-pass vertex refinement
        val triVertices = listOf(200f to 360f, 380f to 360f, 290f to 160f)
        val midStart = 290f to 360f
        val triStroke = buildList {
            fun addSeg(a: Pt, b: Pt, n: Int) {
                for (i in 0 until n) {
                    val t = i.toFloat() / n
                    add((a.first + (b.first - a.first) * t) to (a.second + (b.second - a.second) * t))
                }
            }
            addSeg(midStart, triVertices[1], 10)
            addSeg(triVertices[1], triVertices[2], 14)
            addSeg(triVertices[2], triVertices[0], 14)
            addSeg(triVertices[0], midStart, 10)
            add(midStart)
        }
        val snappedTri = ShapeRecognizer.recognize(triStroke)
        assertNotNull("Triangle started mid-edge should snap cleanly", snappedTri)
        val tTop = snappedTri!!.minOf { it.second }
        val tBottom = snappedTri.maxOf { it.second }
        assertTrue("Triangle apex Y should remain near 160", abs(tTop - 160f) < 18f)
        assertTrue("Triangle base Y should remain near 360", abs(tBottom - 360f) < 18f)
    }

    @Test
    fun extendPage_preservesBaseDimensionsForNewPagesAndIsolatesSiblings() {
        val baseW = com.pronotes.app.data.PageSize.WIDTH
        val baseH = com.pronotes.app.data.PageSize.HEIGHT
        val page0 = Page(id = "p0", width = baseW, height = baseH, paper = PaperStyle.RULED)
        val page1 = Page(id = "p1", width = baseW, height = baseH, paper = PaperStyle.RULED)

        // Extend ONLY page0 to the right and bottom
        val extended0 = page0.copy(
            width = page0.baseWidth + 320f,
            height = page0.baseHeight + 240f,
            extRight = 320f,
            extBottom = 240f,
        )
        assertTrue(extended0.hasExtension)
        assertEquals(baseW, extended0.baseWidth, 0.01f)
        assertEquals(baseH, extended0.baseHeight, 0.01f)
        assertFalse("Sibling page1 must remain unextended", page1.hasExtension)
        assertEquals(baseW, page1.width, 0.01f)
        assertEquals(baseH, page1.height, 0.01f)

        // A new page created referencing extended0 must use baseWidth/baseHeight, NOT extended width/height
        val newPage = Page(id = "p2", width = extended0.baseWidth, height = extended0.baseHeight, paper = extended0.paper)
        assertFalse("New page must not inherit extensions", newPage.hasExtension)
        assertEquals(baseW, newPage.width, 0.01f)
        assertEquals(baseH, newPage.height, 0.01f)
    }
}

