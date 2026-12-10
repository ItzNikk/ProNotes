package com.pronotes.app

import androidx.compose.animation.EnterExitState
import androidx.compose.ui.unit.dp
import com.pronotes.app.editor.ImageLayoutPlanner
import com.pronotes.app.editor.QuickCalculatorEngine
import com.pronotes.app.ui.OneFlowMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorOneFlowImagePageTest {

    @Test
    fun quickCalculatorEvaluatesPrecedenceScientificAndFloatingPointCleanly() {
        assertEquals("14", QuickCalculatorEngine.evaluateFormatted("2 + 3 × 4"))
        assertEquals("20", QuickCalculatorEngine.evaluateFormatted("(2 + 3) × 4"))
        assertEquals("2.5", QuickCalculatorEngine.evaluateFormatted("10 ÷ 4"))
        assertEquals("30", QuickCalculatorEngine.evaluateFormatted("200 × 15%"))
        assertEquals("10", QuickCalculatorEngine.evaluateFormatted("√(81) + 1"))
        assertEquals("9", QuickCalculatorEngine.evaluateFormatted("3^2"))
        // Cleans IEEE-754 0.1 + 0.2 = 0.30000000000000004 noise
        assertEquals("0.3", QuickCalculatorEngine.evaluateFormatted("0.1 + 0.2"))
        // Division by zero safely yields null instead of crashing
        assertNull(QuickCalculatorEngine.evaluate("12 ÷ 0"))
        assertNull(QuickCalculatorEngine.evaluate("√(-9)"))
    }

    @Test
    fun quickCalculatorTokenEditingHandlesOperatorsAndSignCleanly() {
        var expr = ""
        expr = QuickCalculatorEngine.appendToken(expr, "5")
        expr = QuickCalculatorEngine.appendToken(expr, "+")
        expr = QuickCalculatorEngine.appendToken(expr, "×") // replaces previous op
        assertEquals("5×", expr)
        expr = QuickCalculatorEngine.appendToken(expr, "(")
        expr = QuickCalculatorEngine.appendToken(expr, "2")
        expr = QuickCalculatorEngine.appendToken(expr, "+")
        expr = QuickCalculatorEngine.appendToken(expr, "3")
        expr = QuickCalculatorEngine.appendToken(expr, ")")
        assertEquals("25", QuickCalculatorEngine.evaluateFormatted(expr))

        val implicitMul = QuickCalculatorEngine.appendToken("2", "π")
        assertEquals("2×π", implicitMul)
        assertNotNull(QuickCalculatorEngine.evaluate(implicitMul))

        assertEquals("−42", QuickCalculatorEngine.toggleSign("42"))
        assertEquals("42", QuickCalculatorEngine.toggleSign("−42"))
        assertEquals("12", QuickCalculatorEngine.backspace("12√("))
    }

    @Test
    fun oneFlowMotionBlursAndRecedesBackgroundOnlyWhileTransitioning() {
        assertEquals(0.dp, OneFlowMotion.backdropBlurDp(EnterExitState.Visible, reduceMotion = false, reduceEffects = false))
        assertEquals(20.dp, OneFlowMotion.backdropBlurDp(EnterExitState.PostExit, reduceMotion = false, reduceEffects = false))
        assertEquals(0.dp, OneFlowMotion.backdropBlurDp(EnterExitState.PostExit, reduceMotion = true, reduceEffects = false))
        assertEquals(0.dp, OneFlowMotion.backdropBlurDp(EnterExitState.PostExit, reduceMotion = false, reduceEffects = true))

        assertEquals(1f, OneFlowMotion.backdropScale(EnterExitState.Visible, reduceMotion = false), 0.001f)
        assertTrue(OneFlowMotion.backdropScale(EnterExitState.PostExit, reduceMotion = false) < 0.98f)
        assertEquals(0f, OneFlowMotion.backdropScrimAlpha(EnterExitState.Visible, reduceMotion = false, darkUi = true), 0.001f)
        assertTrue(OneFlowMotion.backdropScrimAlpha(EnterExitState.PostExit, reduceMotion = false, darkUi = true) > 0.1f)
    }

    @Test
    fun imageLayoutPlannerPlacesMultiSelectGridAndSizesImagePages() {
        val rects = ImageLayoutPlanner.planMultiImageRects(
            imageSizes = listOf(1200f to 800f, 800f to 1200f, 1000f to 1000f, 1600f to 900f),
            pageWidth = 1240f,
            pageHeight = 1754f,
        )
        assertEquals(4, rects.size)
        // All rects stay cleanly within page boundaries
        for (r in rects) {
            assertTrue(r.left >= 16f)
            assertTrue(r.top >= 16f)
            assertTrue(r.left + r.width <= 1240f)
            assertTrue(r.top + r.height <= 1754f)
        }
        // First two are side-by-side in top row without horizontal overlap
        assertTrue(rects[0].left + rects[0].width < rects[1].left)

        // Landscape photo with matchImageAspect = true produces landscape page
        val (lw, lh) = ImageLayoutPlanner.computeImagePageSize(
            imgWidth = 1920f,
            imgHeight = 1080f,
            basePageWidth = 1240f,
            basePageHeight = 1754f,
            matchImageAspect = true,
        )
        assertTrue(lw > lh)
        assertEquals(1080f / 1920f, lh / lw, 0.02f)

        // matchImageAspect = false keeps standard base page size
        val (fw, fh) = ImageLayoutPlanner.computeImagePageSize(
            imgWidth = 1920f,
            imgHeight = 1080f,
            basePageWidth = 1240f,
            basePageHeight = 1754f,
            matchImageAspect = false,
        )
        assertEquals(1240f, fw, 0.01f)
        assertEquals(1754f, fh, 0.01f)
    }

    @Test
    fun scribbleToEraseNeverTriggersOnHandwritingOrSlowDrawing() {
        val balanced = com.pronotes.app.editor.GestureConfig.fromSensitivity(com.pronotes.app.data.ScribbleSensitivity.BALANCED)
        val instant = com.pronotes.app.editor.GestureConfig.fromSensitivity(com.pronotes.app.data.ScribbleSensitivity.INSTANT)

        // 1. Writing "www" / "mmm" (up-down zig-zag progressing left to right)
        val writingWww = buildList {
            for (i in 0..32) {
                val x = 100f + i * 4.5f
                val y = 200f + if (i % 4 < 2) -18f else 18f
                add(x to y)
            }
        }
        org.junit.Assert.assertFalse(
            com.pronotes.app.editor.isDeliberateScribble(writingWww, pageToDp = 1f, durationMs = 450L, config = balanced),
        )
        org.junit.Assert.assertFalse(
            com.pronotes.app.editor.isDeliberateScribble(writingWww, pageToDp = 1f, durationMs = 450L, config = instant),
        )

        // 2. Writing a figure-8 / letter "8" or "B" in place
        val figureEight = buildList {
            for (i in 0..36) {
                val t = (i / 36f) * (2.0 * Math.PI)
                val x = 150f + (16f * kotlin.math.sin(t)).toFloat()
                val y = 200f + (26f * kotlin.math.sin(2.0 * t)).toFloat()
                add(x to y)
            }
        }
        org.junit.Assert.assertFalse(
            com.pronotes.app.editor.isDeliberateScribble(figureEight, pageToDp = 1f, durationMs = 420L, config = balanced),
        )

        // 3. Tiny single-letter stroke (span < 26dp)
        val tinyStroke = buildList {
            for (i in 0..20) {
                val x = 80f + if (i % 2 == 0) 0f else 18f
                val y = 80f + i * 0.5f
                add(x to y)
            }
        }
        org.junit.Assert.assertFalse(
            com.pronotes.app.editor.isDeliberateScribble(tinyStroke, pageToDp = 1f, durationMs = 260L, config = balanced),
        )

        // 4. Slow deliberate shading (low speed ~75 dp/s < 115 dp/s) must never erase
        val slowShading = buildList {
            val swings = 5
            val stepsPerSwing = 5
            for (s in 0 until swings) {
                val fromX = if (s % 2 == 0) 100f else 145f
                val toX = if (s % 2 == 0) 145f else 100f
                val y0 = 200f + s * 2.5f
                for (k in 0 until stepsPerSwing) {
                    val f = k.toFloat() / stepsPerSwing
                    add((fromX + (toX - fromX) * f) to (y0 + f * 2.5f))
                }
            }
        }
        org.junit.Assert.assertFalse(
            com.pronotes.app.editor.isDeliberateScribble(slowShading, pageToDp = 1f, durationMs = 3100L, config = balanced),
        )

        // 5. Fast energetic localized back-and-forth scrub MUST still erase reliably!
        val deliberateScrub = buildList {
            val swings = 6
            val stepsPerSwing = 5
            for (s in 0 until swings) {
                val fromX = if (s % 2 == 0) 100f else 185f
                val toX = if (s % 2 == 0) 185f else 100f
                val y0 = 200f + s * 2.5f
                for (k in 0 until stepsPerSwing) {
                    val f = k.toFloat() / stepsPerSwing
                    add((fromX + (toX - fromX) * f) to (y0 + f * 2.5f))
                }
            }
        }
        assertTrue(
            com.pronotes.app.editor.isDeliberateScribble(deliberateScrub, pageToDp = 1f, durationMs = 420L, config = balanced),
        )
    }

    @Test
    fun samsungNotesPageSizeAndHoldToShapeArcWorkCleanly() {
        // Samsung Notes spacious 1:1.414 canvas page size
        assertEquals(1440f, com.pronotes.app.data.PageSize.WIDTH, 0.01f)
        assertEquals(2036f, com.pronotes.app.data.PageSize.HEIGHT, 0.01f)
        assertEquals(com.pronotes.app.data.PagePreset.SAMSUNG_NOTES, com.pronotes.app.data.AppSettings().defaultPreset)
        assertTrue(com.pronotes.app.data.PagePreset.SAMSUNG_NOTES.recommended)
        assertEquals(420f, com.pronotes.app.data.PagePreset.SAMSUNG_LONG.hMm, 0.01f)

        // Hold-to-Shape snaps smooth open circular arcs when isHoldSnap = true
        val openArc = (0..32).map { i ->
            val ang = Math.toRadians(20.0 + i * (140.0 / 32.0))
            (300f + (120f * kotlin.math.cos(ang)).toFloat()) to (300f + (120f * kotlin.math.sin(ang)).toFloat())
        }
        val snappedArc = com.pronotes.app.editor.ShapeRecognizer.recognizeMulti(openArc, isHoldSnap = true)
        assertNotNull(snappedArc)
        assertEquals(1, snappedArc!!.size)
        assertTrue(snappedArc.first().size >= 24)
    }
}
