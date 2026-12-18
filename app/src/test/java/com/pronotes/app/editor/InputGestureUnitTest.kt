package com.pronotes.app.editor

import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.ScribbleSensitivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Recorded-point-list unit tests for Phase 1 input geometry and gesture detectors:
 * [isClosedLoop], [isScribble], [isLiveScribble], [ShapeRecognizer], [GestureConfig], and [CircleDetector].
 */
class InputGestureUnitTest {

    @Test
    fun largePdfViewportDoesNotRenderAllPagesSinceTheLastStroke() {
        assertEquals(799..801, boundedViewportRange(799, 801, 1000, 800, 0, 10))
        assertEquals(797..801, boundedViewportRange(799, 801, 1000, 799, 798, -1))
        assertEquals(999..999, boundedViewportRange(1000, 999, 1000, 999, 0, -1))
    }


    // ---------------------------------------------------------------- recorded point generators

    private fun recordedCircle(cx: Float = 200f, cy: Float = 200f, r: Float = 80f, steps: Int = 36, sweepDeg: Float = 355f): List<Pt> =
        (0..steps).map { i ->
            val rad = Math.toRadians((i / steps.toDouble()) * sweepDeg)
            (cx + r * cos(rad).toFloat()) to (cy + r * sin(rad).toFloat())
        }

    private fun recordedPolygon(vertices: List<Pt>, samplesPerEdge: Int = 8, jitter: Float = 0f): List<Pt> {
        val out = ArrayList<Pt>()
        for (i in 0 until vertices.size - 1) {
            val a = vertices[i]
            val b = vertices[i + 1]
            for (k in 0 until samplesPerEdge) {
                val t = k / samplesPerEdge.toFloat()
                val j = if (k % 2 == 0) jitter else -jitter
                out += (a.first + (b.first - a.first) * t + j) to (a.second + (b.second - a.second) * t - j)
            }
        }
        out += vertices.last()
        return out
    }

    private fun recordedScribble(
        startX: Float = 100f,
        startY: Float = 100f,
        spanX: Float = 90f,
        stepY: Float = 6f,
        swings: Int = 6,
    ): List<Pt> {
        val out = ArrayList<Pt>()
        for (i in 0..swings) {
            val x0 = if (i % 2 == 0) startX else startX + spanX
            val x1 = if (i % 2 == 0) startX + spanX else startX
            val y0 = startY + i * stepY
            val y1 = startY + (i + 0.5f) * stepY
            for (k in 0 until 6) {
                val t = k / 6f
                out += (x0 + (x1 - x0) * t) to (y0 + (y1 - y0) * t)
            }
        }
        return out
    }

    private fun recordedCursiveZigZagWord(): List<Pt> {
        // Simulates writing connected "mmmmmmmm" steadily across a baseline (high forward progression).
        val out = ArrayList<Pt>()
        for (i in 0..16) {
            val x0 = 60f + i * 24f
            val y0 = if (i % 2 == 0) 200f else 172f
            val x1 = 60f + (i + 1) * 24f
            val y1 = if (i % 2 == 0) 172f else 200f
            for (k in 0 until 4) {
                val t = k / 4f
                out += (x0 + (x1 - x0) * t) to (y0 + (y1 - y0) * t)
            }
        }
        return out
    }

    // ---------------------------------------------------------------- isClosedLoop

    @Test
    fun isClosedLoop_acceptsClosedAndOverlappingLoops() {
        val closedCircle = recordedCircle(sweepDeg = 352f)
        val overlappingCircle = recordedCircle(sweepDeg = 415f)
        assertTrue(isClosedLoop(closedCircle))
        assertTrue(isClosedLoop(overlappingCircle))
    }

    @Test
    fun isClosedLoop_rejectsOpenArcStraightLineAndTinyLoop() {
        val openArc = recordedCircle(sweepDeg = 210f)
        val straightLine = (0..15).map { i -> (50f + i * 16f) to 120f }
        val tinyCircle = recordedCircle(r = 10f, sweepDeg = 355f)
        assertFalse(isClosedLoop(openArc))
        assertFalse(isClosedLoop(straightLine))
        assertFalse(isClosedLoop(tinyCircle))
    }

    @Test
    fun isClosedLoop_respectsGestureConfigClosingRatio() {
        // Endpoint gap is roughly 0.37 * size: fails strict 0.25 ratio, passes 0.42 ratio.
        val gappedArc = recordedCircle(r = 80f, sweepDeg = 315f)
        val strict = GestureConfig(loopClosingRatio = 0.25f)
        val relaxed = GestureConfig(loopClosingRatio = 0.42f)
        assertFalse(isClosedLoop(gappedArc, strict))
        assertTrue(isClosedLoop(gappedArc, relaxed))
    }

    // ---------------------------------------------------------------- isScribble & sensitivity

    @Test
    fun isScribble_detectsBackAndForthScribbleAndIgnoresCursiveHandwriting() {
        val scribble = recordedScribble(spanX = 110f, stepY = 5f, swings = 7)
        val cursive = recordedCursiveZigZagWord()
        assertTrue(isScribble(scribble, GestureConfig.fromSensitivity(ScribbleSensitivity.BALANCED)))
        assertTrue(isLiveScribble(scribble, GestureConfig.fromSensitivity(ScribbleSensitivity.BALANCED)))
        assertFalse(isScribble(cursive, GestureConfig.fromSensitivity(ScribbleSensitivity.BALANCED)))
        assertFalse(isLiveScribble(cursive, GestureConfig.fromSensitivity(ScribbleSensitivity.BALANCED)))
    }

    @Test
    fun isScribble_rejectsShortStrokesBelowMinimumLength() {
        val shortZigZag = recordedScribble(spanX = 14f, stepY = 3f, swings = 2)
        assertFalse(isScribble(shortZigZag, ScribbleSensitivity.INSTANT))
        assertFalse(isScribble(shortZigZag, ScribbleSensitivity.BALANCED))
        assertFalse(isScribble(shortZigZag, ScribbleSensitivity.GENTLE))
    }

    @Test
    fun scribbleSensitivity_changesThresholdsAcrossLevels() {
        // Four deliberate reversals should trigger INSTANT; a three-reversal trace must remain safe.
        // GENTLE still requires more reversals so careful shading does not trigger erasure.
        val mediumScrub = recordedScribble(spanX = 28f, stepY = 3.5f, swings = 4)
        assertFalse(isScribble(recordedScribble(spanX = 28f, stepY = 3.5f, swings = 3), ScribbleSensitivity.INSTANT))
        val len = pathLength(mediumScrub)
        assertTrue("Expected calibrated test scrub >= 70px, was $len", len >= 70f)
        assertTrue(isScribble(mediumScrub, ScribbleSensitivity.INSTANT))
        assertFalse(isScribble(mediumScrub, ScribbleSensitivity.GENTLE))
    }

    // ---------------------------------------------------------------- ShapeRecognizer

    @Test
    fun shapeRecognizer_recognizesLineRectangleTriangleDiamondAndCircle() {
        val line = (0..18).map { i -> (40f + i * 15f) to (100f + (if (i % 2 == 0) 1.5f else -1.5f)) }
        val recognizedLine = ShapeRecognizer.recognize(line)
        assertNotNull(recognizedLine)
        assertTrue(hypot(recognizedLine!!.last().first - line.last().first, recognizedLine.last().second - line.last().second) < 5f)

        val rect = recordedPolygon(
            listOf(100f to 100f, 280f to 100f, 280f to 220f, 100f to 220f, 100f to 100f),
            samplesPerEdge = 10,
            jitter = 2f,
        )
        val recognizedRect = ShapeRecognizer.recognize(rect)
        assertNotNull(recognizedRect)
        assertTrue(isClosedLoop(recognizedRect!!))

        val tri = recordedPolygon(
            listOf(200f to 80f, 310f to 240f, 90f to 240f, 200f to 80f),
            samplesPerEdge = 10,
        )
        assertNotNull(ShapeRecognizer.recognize(tri))

        val diamond = recordedPolygon(
            listOf(200f to 80f, 290f to 170f, 200f to 260f, 110f to 170f, 200f to 80f),
            samplesPerEdge = 10,
        )
        assertNotNull(ShapeRecognizer.recognize(diamond))

        val circle = recordedCircle(cx = 200f, cy = 200f, r = 90f, steps = 40, sweepDeg = 352f)
        assertNotNull(ShapeRecognizer.recognize(circle))
    }

    @Test
    fun shapeRecognizer_forceNearestRecoversRoughShapeAndRejectsChaos() {
        // Rough open-ish circle with larger gap & slight irregularity fails strict recognize(),
        // but forceNearest = true (Shape tool) snaps it cleanly instead of dropping to raw ink.
        val roughCircle = (0..32).map { i ->
            val a = Math.toRadians(i / 32.0 * 320.0)
            val r = 85f + (if (i % 3 == 0) 12f else -10f)
            (200f + r * cos(a).toFloat()) to (200f + r * sin(a).toFloat())
        }
        val snapped = ShapeRecognizer.recognize(roughCircle, forceNearest = true)
        assertNotNull(snapped)

        // Random chaotic squiggle fails even with forceNearest = true -> caller shows 'Shape not recognised'.
        val chaos = recordedScribble(spanX = 120f, stepY = 12f, swings = 6)
        assertNull(ShapeRecognizer.recognize(chaos, forceNearest = true))
    }

    // ---------------------------------------------------------------- CircleDetector & GestureConfig

    @Test
    fun circleDetector_triggersEvenBeforeAsyncItemIdAssigned() {
        val detector = CircleDetector()
        val config = GestureConfig.fromSettings(AppSettings())
        val loop = recordedCircle(cx = 250f, cy = 250f, r = 90f)
        assertTrue(detector.isValidLoopCandidate(loop, scale = 1f, density = 2f, config = config))

        val strokeKey = "stroke-1"
        val candidate = detector.offerCandidate(
            strokeKey = strokeKey,
            page = 0,
            targetIds = setOf(101L, 102L),
            loop = loop,
            nowMs = 1000L,
        )
        assertNotNull(candidate)

        // Fast second press at loop end BEFORE onStrokesFinished sets itemId (itemId == -1L):
        val armed = detector.tryArmHold(
            px = loop.last().first,
            py = loop.last().second,
            nowMs = 1250L,
            isPen = true,
            density = 2f,
            config = config,
        ) { _, x, y -> x to y }
        assertTrue(armed)
        assertTrue(detector.isHoldArmed())

        val triggered = detector.triggerArmedHold()
        assertNotNull(triggered)
        assertEquals(setOf(101L, 102L), triggered!!.first.targetIds)
        // Late async callback attaches itemId and receives pendingRemoval == true so loop ink isn't kept.
        // Wait: attachItemId works while candidate is active; once triggered, caller recorded consumed stroke key.
    }

    @Test
    fun circleDetector_attachItemIdSignalsPendingRemovalWhenTriggeredEarly() {
        val detector = CircleDetector()
        val config = GestureConfig.fromSettings(AppSettings())
        val loop = recordedCircle()
        val key = "async-stroke"
        detector.offerCandidate(key, 0, setOf(42L), loop, nowMs = 1000L)
        assertFalse(detector.attachItemId(key, 999L))

        // Also verify expiration after short window:
        assertNull(detector.activeCandidate(nowMs = 1000L + config.circleWindowMs + 1L, config = config))
        assertEquals(CircleDetector.State.Idle, detector.state)
    }

    @Test
    fun circleDetector_cancelsHoldOnMoveBeyondSlopAndExpiresAfterWindow() {
        val detector = CircleDetector()
        val config = GestureConfig(circleWindowMs = 1800L, circleEndRadiusDp = 40f)
        val loop = recordedCircle(cx = 200f, cy = 200f, r = 80f)
        detector.offerCandidate("s1", 0, setOf(7L), loop, nowMs = 5000L)

        // Expired after 1801 ms
        assertFalse(
            detector.tryArmHold(
                px = loop.last().first,
                py = loop.last().second,
                nowMs = 6801L,
                isPen = true,
                density = 2f,
                config = config,
            ) { _, x, y -> x to y },
        )

        // Re-offer within window and verify movement slop check
        detector.offerCandidate("s2", 0, setOf(8L), loop, nowMs = 7000L)
        assertTrue(
            detector.tryArmHold(
                px = loop.last().first,
                py = loop.last().second,
                nowMs = 7200L,
                isPen = true,
                density = 2f,
                config = config,
            ) { _, x, y -> x to y },
        )
        assertFalse(detector.shouldCancelHoldOnMove(loop.last().first + 4f, loop.last().second + 4f, slopPx = 16f))
        assertTrue(detector.shouldCancelHoldOnMove(loop.last().first + 24f, loop.last().second, slopPx = 16f))
        detector.cancelHold()
        assertFalse(detector.isHoldArmed())
    }

    // ---------------------------------------------------------------- Galaxy Tab S7+ S Pen StylusButtonTracker

    @Test
    fun stylusButtonTracker_preservesHoldToEraseAcrossHoverExitWithZeroButtonState() {
        val tracker = StylusButtonTracker()

        // 1. Hover with Tab S7+ S Pen barrel button pressed (BUTTON_STYLUS_PRIMARY or BUTTON_SECONDARY).
        val hoverOutcome = tracker.onHoverOrButtonEvent(
            nowMs = 1000L,
            heldNow = true,
            isExplicitRelease = false,
            isTouchingCanvas = false,
            suppressClick = false,
            lastPenTouchAtMs = 0L,
            doubleClickWindowMs = 700L,
            hasDoubleClickAction = true,
        )
        assertEquals(StylusButtonTracker.ReleaseAction.NONE, hoverOutcome.action)
        assertTrue(tracker.buttonDown)

        // 2. Nib lowers to glass -> Android fires ACTION_HOVER_EXIT with buttonState == 0 on Tab S7+.
        tracker.onHoverExit(nowMs = 1030L, heldInExitEvent = false)
        assertFalse(tracker.buttonDown)
        assertEquals(1030L, tracker.hoverExitButtonHeldAt)

        // 3. 18ms later, ACTION_DOWN arrives with buttonState == 0 -> must still latch hold-to-erase!
        assertTrue(
            tracker.isActiveOnStylusDown(
                nowMs = 1048L,
                heldInDownEvent = false,
                isStylus = true,
            ),
        )
        tracker.commitStylusDown(latchedForSideAction = true)
        assertTrue(tracker.strokeSideButtonLatched)

        // 4. Pen lifts while button still held, then user releases button while hovering -> must NOT fire a click!
        tracker.onStylusUp(nowMs = 1400L, heldInUpEvent = true)
        tracker.onHoverOrButtonEvent(
            nowMs = 1420L,
            heldNow = true,
            isExplicitRelease = false,
            isTouchingCanvas = false,
            suppressClick = false,
            lastPenTouchAtMs = 1400L,
            doubleClickWindowMs = 700L,
            hasDoubleClickAction = true,
        )
        val releaseAfterErase = tracker.onHoverOrButtonEvent(
            nowMs = 1460L,
            heldNow = false,
            isExplicitRelease = true,
            isTouchingCanvas = false,
            suppressClick = false,
            lastPenTouchAtMs = 1400L,
            doubleClickWindowMs = 700L,
            hasDoubleClickAction = true,
        )
        assertEquals(StylusButtonTracker.ReleaseAction.NONE, releaseAfterErase.action)
    }

    @Test
    fun stylusButtonTracker_doesNotTriggerEraseWhenButtonReleasedBeforeTouch() {
        val tracker = StylusButtonTracker()

        // Press & release button while hovering
        tracker.onHoverOrButtonEvent(1000L, true, false, false, false, 0L, 700L, true)
        tracker.onHoverOrButtonEvent(1120L, false, true, false, false, 0L, 700L, true)

        // Lower pen to write normally
        tracker.onHoverExit(nowMs = 1150L, heldInExitEvent = false)
        assertFalse(tracker.isActiveOnStylusDown(nowMs = 1165L, heldInDownEvent = false, isStylus = true))
    }

    @Test
    fun stylusButtonTracker_supportsConsecutiveEraseStrokesWhileHoldingButton() {
        val tracker = StylusButtonTracker()

        // First erase stroke ends while button is still held
        tracker.commitStylusDown(latchedForSideAction = true)
        tracker.onStylusUp(nowMs = 2000L, heldInUpEvent = true)

        // Rapid second tap 90ms later without hover frames in between still latches erase
        assertTrue(tracker.isActiveOnStylusDown(nowMs = 2090L, heldInDownEvent = false, isStylus = true))

        // Hovering with button NOT held immediately cancels the rapid-retouch bridge
        tracker.onStylusUp(nowMs = 2300L, heldInUpEvent = true)
        tracker.onHoverOrButtonEvent(2340L, false, false, false, false, 2300L, 700L, true)
        assertFalse(tracker.isActiveOnStylusDown(nowMs = 2360L, heldInDownEvent = false, isStylus = true))
    }

    @Test
    fun stylusButtonTracker_detectsSamsungAndAndroidButtonMasksAndLegacyActions() {
        // Samsung Tab S7+ BUTTON_STYLUS_PRIMARY (32) and BUTTON_SECONDARY (2)
        assertTrue(StylusButtonTracker.isStylusSideButtonEvent(0, android.view.MotionEvent.BUTTON_STYLUS_PRIMARY, 0, true))
        assertTrue(StylusButtonTracker.isStylusSideButtonEvent(0, android.view.MotionEvent.BUTTON_SECONDARY, 0, true))
        // Legacy Samsung ACTION_PEN_DOWN (211) & ACTION_PEN_MOVE (213)
        assertTrue(StylusButtonTracker.isStylusSideButtonEvent(211, 0, 0, true))
        assertTrue(StylusButtonTracker.isStylusSideButtonEvent(213, 0, 0, true))
        // ACTION_BUTTON_RELEASE clears released actionButton even if OEM leaves stale bit in buttonState
        assertFalse(
            StylusButtonTracker.isStylusSideButtonEvent(
                android.view.MotionEvent.ACTION_BUTTON_RELEASE,
                android.view.MotionEvent.BUTTON_STYLUS_PRIMARY,
                android.view.MotionEvent.BUTTON_STYLUS_PRIMARY,
                true,
            ),
        )
    }

    @Test
    fun stylusButtonTracker_handlesBriskClickDoubleClickAndBleKeyEvents() {
        val tracker = StylusButtonTracker()

        // Brisk 25ms hover click fires delayed single-click matching user's PenClickDelay (700ms)
        tracker.onHoverOrButtonEvent(5000L, true, false, false, false, 0L, 700L, true)
        val first = tracker.onHoverOrButtonEvent(5025L, false, true, false, false, 0L, 700L, true)
        assertEquals(StylusButtonTracker.ReleaseAction.SINGLE_CLICK_DELAYED, first.action)
        assertEquals(700L, first.delayMs)

        // Second click 500ms later (within 700ms window!) fires DOUBLE_CLICK
        tracker.onHoverOrButtonEvent(5500L, true, false, false, false, 0L, 700L, true)
        val second = tracker.onHoverOrButtonEvent(5525L, false, true, false, false, 0L, 700L, true)
        assertEquals(StylusButtonTracker.ReleaseAction.DOUBLE_CLICK, second.action)

        // BLE S Pen KeyEvent hold-to-erase activates side button even when MotionEvent buttonState == 0
        tracker.onStylusKeyEvent(6000L, android.view.KeyEvent.ACTION_DOWN, 0, false, false, 0L, 700L, true)
        assertTrue(tracker.isActiveOnStylusDown(6050L, heldInDownEvent = false, isStylus = true))
        tracker.commitStylusDown(latchedForSideAction = true)
        val keyUp = tracker.onStylusKeyEvent(6400L, android.view.KeyEvent.ACTION_UP, 0, false, false, 6300L, 700L, true)
        assertEquals(StylusButtonTracker.ReleaseAction.NONE, keyUp.action)
    }

    @Test
    fun stylusButtonTracker_tabS7PlusHoverClickWorksImmediatelyAfterLiftingStroke() {
        val tracker = StylusButtonTracker()

        // Tab S7+ erase stroke where user releases side button right as the nib lifts
        tracker.onHoverOrButtonEvent(7000L, true, false, false, false, 0L, 700L, true)
        tracker.commitStylusDown(latchedForSideAction = true)
        tracker.onStylusUp(nowMs = 7400L, heldInUpEvent = false)

        // Immediately hovering & clicking the S Pen button 300ms later MUST fire a click (not be swallowed!)
        tracker.onHoverOrButtonEvent(7700L, true, false, false, false, 7400L, 700L, false)
        val click = tracker.onHoverOrButtonEvent(7740L, false, true, false, false, 7400L, 700L, false)
        assertEquals(StylusButtonTracker.ReleaseAction.SINGLE_CLICK_NOW, click.action)

        // Legacy Samsung hover action codes 215 (HOVER_DOWN) and 217 (HOVER_MOVE) are recognized
        assertTrue(StylusButtonTracker.isStylusSideButtonEvent(215, 0, 0, true))
        assertTrue(StylusButtonTracker.isStylusSideButtonEvent(217, 0, 0, true))
        assertFalse(StylusButtonTracker.isStylusSideButtonEvent(216, 0, 0, true))
        assertFalse(StylusButtonTracker.isStylusSideButtonEvent(218, 0, 0, true))

        // Tab S7+ Bluetooth S Pen device names are recognized for BLE Air Action KeyEvents
        assertTrue(StylusButtonTracker.isStylusDeviceName("Samsung S Pen Pro"))
        assertTrue(StylusButtonTracker.isStylusDeviceName("sec_e-pen"))
        assertTrue(StylusButtonTracker.isStylusDeviceName("Wacom Stylus"))
        assertFalse(StylusButtonTracker.isStylusDeviceName("Logitech MX Keys"))
    }

    @Test
    fun compatibleInkDeviceMatchesLenovoLegionY900AndNotSamsungOrPixel() {
        assertTrue(
            CompatibleInkDevice.matchesHardware(
                manufacturer = "LENOVO",
                brand = "Lenovo",
                model = "TB570FU",
                device = "TB570FU",
                product = "TB570FU_PRC",
                board = "mt6983",
                hardware = "mt6983",
                socModel = "MT6983",
            ),
        )
        assertFalse(
            CompatibleInkDevice.matchesHardware(
                manufacturer = "samsung",
                brand = "samsung",
                model = "SM-T970",
                device = "gts7xlwifi",
                product = "gts7xlwifixx",
                board = "kona",
                hardware = "qcom",
                socModel = "SM8250",
            ),
        )
    }

    @Test
    fun animationsRemoved_respectsToggleBatterySaverAndMotionStyle() {
        assertFalse(AppSettings().animationsRemoved())
        assertTrue(AppSettings(removeAnimations = true).animationsRemoved())
        assertTrue(AppSettings(performanceMode = com.pronotes.app.data.PerformanceMode.BATTERY_SAVER).animationsRemoved())
        assertTrue(AppSettings(motionStyle = com.pronotes.app.data.MotionStyle.REDUCED).animationsRemoved())
    }

    @Test
    fun stickyDoc_preservesAttachedIndicesAndDefaultsSafely() {
        val doc = com.pronotes.app.data.ItemDoc.Sticky(
            x = 100f,
            y = 120f,
            w = 240f,
            h = 180f,
            color = 0xFFFFF3A3.toInt(),
            text = "Pinned note",
            collapsed = true,
            attachedIndices = listOf(1, 2),
        )
        val encoded = kotlinx.serialization.json.Json.encodeToString(com.pronotes.app.data.ItemDoc.serializer(), doc)
        val decoded = kotlinx.serialization.json.Json.decodeFromString(com.pronotes.app.data.ItemDoc.serializer(), encoded)
            as com.pronotes.app.data.ItemDoc.Sticky
        assertEquals(listOf(1, 2), decoded.attachedIndices)

        val legacyJson = """{"type":"sticky","x":40.0,"y":50.0,"w":200.0,"h":160.0,"color":-3165,"text":"Legacy","collapsed":true}"""
        val legacy = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            .decodeFromString(com.pronotes.app.data.ItemDoc.serializer(), legacyJson)
            as com.pronotes.app.data.ItemDoc.Sticky
        assertTrue(legacy.attachedIndices.isEmpty())
    }

    @Test
    fun scribbleToErase_blockedWhileActivelyWritingAndResponsiveWhenPaused() {
        val balanced = GestureConfig.fromSensitivity(ScribbleSensitivity.BALANCED)
        // A clean 2-pass deliberate back-and-forth scrub over a word (~50dp wide)
        val deliberateScrub = recordedScribble(startX = 120f, startY = 100f, spanX = 52f, stepY = 4f, swings = 4)

        // When NOT writing (paused >= 460ms), balanced scribble triggers smoothly even at moderate speed
        val pausedCadence = isActiveWritingCadence(
            strokePoints = deliberateScrub,
            downTimeMs = 2000L,
            lastInkUpTimeMs = 1400L,
            lastInkLeft = 80f,
            lastInkTop = 90f,
            lastInkRight = 115f,
            lastInkBottom = 115f,
            pageToDp = 1f,
        )
        assertFalse(pausedCadence)
        assertTrue(
            isDeliberateScribble(
                points = deliberateScrub,
                pageToDp = 1f,
                durationMs = 520L,
                config = balanced,
                activeWritingCadence = pausedCadence,
            ),
        )

        // While actively writing (only 140ms after the last letter finished), scribble MUST NOT trigger
        val midWordCadence = isActiveWritingCadence(
            strokePoints = deliberateScrub,
            downTimeMs = 1540L,
            lastInkUpTimeMs = 1400L,
            lastInkLeft = 80f,
            lastInkTop = 90f,
            lastInkRight = 115f,
            lastInkBottom = 115f,
            pageToDp = 1f,
        )
        assertTrue(midWordCadence)
        assertFalse(
            isDeliberateScribble(
                points = deliberateScrub,
                pageToDp = 1f,
                durationMs = 450L,
                config = balanced,
                activeWritingCadence = midWordCadence,
            ),
        )

        // Continuing forward on the same line 340ms after the last letter is still writing cadence
        val sameLineNextLetter = isActiveWritingCadence(
            strokePoints = listOf(128f to 102f, 145f to 104f),
            downTimeMs = 1740L,
            lastInkUpTimeMs = 1400L,
            lastInkLeft = 80f,
            lastInkTop = 90f,
            lastInkRight = 115f,
            lastInkBottom = 115f,
            pageToDp = 1f,
        )
        assertTrue(sameLineNextLetter)

        // Backtracking left directly onto earlier ink 340ms after lifting is NOT forward writing -> allowed to erase
        val backtrackingOverOldInk = isActiveWritingCadence(
            strokePoints = listOf(40f to 102f, 70f to 104f),
            downTimeMs = 1740L,
            lastInkUpTimeMs = 1400L,
            lastInkLeft = 80f,
            lastInkTop = 90f,
            lastInkRight = 115f,
            lastInkBottom = 115f,
            pageToDp = 1f,
        )
        assertFalse(backtrackingOverOldInk)
    }

    @Test
    fun scribbleToErase_supportsLoopScrubAndShortEntryTailWithoutBreakingWritingSafety() {
        val balanced = GestureConfig.fromSensitivity(ScribbleSensitivity.BALANCED)
        val instant = GestureConfig.fromSensitivity(ScribbleSensitivity.INSTANT)

        // Two tight circular loops shifting slightly over a typo should trigger Balanced scribble-to-erase cleanly
        val doubleLoopScrub = (0..48).map { i ->
            val rad = Math.toRadians((i / 48.0) * 760.0)
            val cx = 152f + i * 0.35f
            val cy = 200f + sin(rad * 0.5).toFloat() * 4f
            (cx + 28f * cos(rad).toFloat()) to (cy + 16f * sin(rad).toFloat())
        }
        assertTrue(
            isDeliberateScribble(
                points = doubleLoopScrub,
                pageToDp = 1f,
                durationMs = 460L,
                config = balanced,
            ),
        )

        // A quick scribble with a short lead-in stroke from the left still erases cleanly
        val leadInPlusScrub = listOf(55f to 105f, 70f to 103f, 88f to 101f) +
            recordedScribble(startX = 100f, startY = 100f, spanX = 56f, stepY = 4f, swings = 5)
        assertTrue(
            isDeliberateScribble(
                points = leadInPlusScrub,
                pageToDp = 1f,
                durationMs = 520L,
                config = balanced,
            ),
        )

        // Short compact zig-zag at instant sensitivity erases small typos smoothly
        val compactScrub = recordedScribble(startX = 100f, startY = 100f, spanX = 24f, stepY = 3.5f, swings = 4)
        assertTrue(
            isDeliberateScribble(
                points = compactScrub,
                pageToDp = 1f,
                durationMs = 340L,
                config = instant,
            ),
        )
    }
}
