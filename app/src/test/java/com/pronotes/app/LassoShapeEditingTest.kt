package com.pronotes.app

import com.pronotes.app.editor.FillItem
import com.pronotes.app.editor.ItemIds
import com.pronotes.app.editor.LassoShapeEditEngine
import com.pronotes.app.editor.ShapeBuilder
import com.pronotes.app.editor.ShapeKind
import com.pronotes.app.ui.extractEditorialUpdateLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LassoShapeEditingTest {

    private fun makeRectFillItem(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        fillColor: Int = 0xFFCDE2FB.toInt(),
    ): FillItem {
        val outline = ShapeBuilder.build(ShapeKind.RECT, x0, y0, x1, y1).first()
        val arr = FloatArray(outline.size * 2)
        outline.forEachIndexed { idx, (x, y) ->
            arr[idx * 2] = x
            arr[idx * 2 + 1] = y
        }
        return FillItem(ItemIds.next(), arr, fillColor)
    }

    @Test
    fun shapeSelectionInspect_andStyleUpdatesWorkOnFillShapes() {
        val fill = makeRectFillItem(100f, 100f, 400f, 300f, fillColor = 0xAACDE2FB.toInt())
        val items = listOf(fill)
        val ids = setOf(fill.id)

        assertTrue(LassoShapeEditEngine.hasEditableShape(items, ids))
        val info = LassoShapeEditEngine.inspectSelection(items, ids, 0xFF18181B.toInt(), 4f, 0xFFCDE2FB.toInt())
        assertNotNull(info)
        assertTrue(info!!.hasFill)
        assertEquals(0xAACDE2FB.toInt(), info.fillColor)

        // Recoloring fill preserves selection and updates color cleanly
        val (recolored, recoloredIds) = LassoShapeEditEngine.applyShapeStyle(
            allItems = items,
            selectedIds = ids,
            fillColor = 0xCC93C5FD.toInt(),
        )
        assertEquals(ids, recoloredIds)
        assertEquals(0xCC93C5FD.toInt(), (recolored.first() as FillItem).color)

        // Disabling fill removes FillItem and cleans selection
        val (removed, removedIds) = LassoShapeEditEngine.applyShapeStyle(
            allItems = recolored,
            selectedIds = recoloredIds,
            fillEnabled = false,
        )
        assertTrue(removed.isEmpty())
        assertTrue(removedIds.isEmpty())
    }

    @Test
    fun squareSelectionBounds_snapsRectangleToCenteredOneToOneSquare() {
        val fill = makeRectFillItem(100f, 200f, 500f, 400f, fillColor = 0xFFCDE2FB.toInt())
        val items = listOf(fill)
        val ids = setOf(fill.id)

        val (squaredItems, squaredIds) = LassoShapeEditEngine.squareSelectionBounds(items, ids)
        assertEquals(ids, squaredIds)
        val info = LassoShapeEditEngine.inspectSelection(squaredItems, squaredIds, 0xFF000000.toInt(), 4f, 0xFFCDE2FB.toInt())!!
        assertTrue(
            "Expected 1:1 square bounds, got ${info.bounds.width()}x${info.bounds.height()}",
            abs(info.bounds.width() - info.bounds.height()) <= 2f,
        )
        assertEquals(300f, info.bounds.centerX(), 2f)
        assertEquals(300f, info.bounds.centerY(), 2f)
    }

    @Test
    fun shapeBuilder_generatesValidPolylinesForAllEditableShapeKinds() {
        val editableKinds = ShapeKind.entries.filter { it != ShapeKind.AUTO }
        assertTrue(editableKinds.size >= 20)
        for (kind in editableKinds) {
            val lines = ShapeBuilder.build(kind, 100f, 100f, 340f, 260f)
            assertTrue("Shape $kind should produce at least 1 polyline", lines.isNotEmpty())
            assertTrue("Shape $kind polyline must have >1 point", lines.first().size > 1)
        }
        assertFalse(ShapeKind.ARROW.closed)
        assertTrue(ShapeKind.STAR.closed)
        assertTrue(ShapeKind.RECT.closed)
    }

    @Test
    fun updateScreen_extractsCleanEditorialHighlightsFromMarkdown() {
        val md = """
            ## v2.5.0 - 2026-12-10
            ### Highlights
            - **Scribble and handwriting mechanics improved**
            - 60% faster `canvas` stroke rendering
            * Spaced repetition flashcards and review
            ---
        """.trimIndent()
        val lines = extractEditorialUpdateLines(md)
        assertEquals(
            listOf(
                "Scribble and handwriting mechanics improved",
                "60% faster canvas stroke rendering",
                "Spaced repetition flashcards and review",
            ),
            lines,
        )
        assertTrue("Blank notes should provide fallback highlights", extractEditorialUpdateLines("  ").isNotEmpty())
    }
}
