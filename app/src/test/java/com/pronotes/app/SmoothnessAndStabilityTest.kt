package com.pronotes.app

import android.app.Application
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.pronotes.app.data.PageSize
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.ScreenRefreshRate
import com.pronotes.app.editor.Page
import com.pronotes.app.editor.findPageAt
import com.pronotes.app.ui.DisplayRefreshController
import com.pronotes.app.ui.RefreshModeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmoothnessAndStabilityTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test
    fun refreshController_autoMaxPicksHighestRateOnSameResolution() {
        val modes = listOf(
            RefreshModeSpec(modeId = 1, physicalWidth = 1440, physicalHeight = 3120, rate = 60f),
            RefreshModeSpec(modeId = 2, physicalWidth = 1440, physicalHeight = 3120, rate = 90f),
            RefreshModeSpec(modeId = 3, physicalWidth = 1440, physicalHeight = 3120, rate = 120f),
            RefreshModeSpec(modeId = 4, physicalWidth = 1440, physicalHeight = 3120, rate = 144f),
        )
        val picked = DisplayRefreshController.selectBestSpec(modes, 1440, 3120, ScreenRefreshRate.AUTO_MAX)
        assertNotNull(picked)
        assertEquals(144f, picked!!.rate, 0.1f)
        assertEquals(4, picked.modeId)
    }

    @Test
    fun refreshController_autoMaxUnlocks120HzSiblingModeWhenCurrentResCappedAt60() {
        val modes = listOf(
            RefreshModeSpec(modeId = 1, physicalWidth = 1440, physicalHeight = 3120, rate = 60f),
            RefreshModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2340, rate = 120f),
        )
        val picked = DisplayRefreshController.selectBestSpec(modes, 1440, 3120, ScreenRefreshRate.AUTO_MAX)
        assertNotNull(picked)
        assertEquals(120f, picked!!.rate, 0.1f)
        assertEquals(2, picked.modeId)
    }

    @Test
    fun refreshController_respectsExplicitTargetAndEmptyList() {
        val modes = listOf(
            RefreshModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, rate = 60f),
            RefreshModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, rate = 90f),
            RefreshModeSpec(modeId = 3, physicalWidth = 1080, physicalHeight = 2400, rate = 120f),
        )
        val picked90 = DisplayRefreshController.selectBestSpec(modes, 1080, 2400, ScreenRefreshRate.HZ_90)
        assertEquals(90f, picked90!!.rate, 0.1f)

        val picked60 = DisplayRefreshController.selectBestSpec(modes, 1080, 2400, ScreenRefreshRate.HZ_60)
        assertEquals(60f, picked60!!.rate, 0.1f)

        assertNull(DisplayRefreshController.selectBestSpec(emptyList(), 1080, 2400, ScreenRefreshRate.AUTO_MAX))
    }

    @Test
    fun refreshController_viewTreeAndPopupBoostNeverThrow() {
        val root = FrameLayout(app)
        val child = FrameLayout(app)
        root.addView(child)
        DisplayRefreshController.boostViewTree(root, ScreenRefreshRate.AUTO_MAX)
        DisplayRefreshController.applyToPopupView(child, ScreenRefreshRate.AUTO_MAX)
        assertTrue(root.childCount == 1)
    }

    @Test
    fun findPageAt_binarySearchMatchesLinearScanAcrossLargeVerticalAndHorizontalDocs() {
        val count = 200
        val gap = 56f
        val pages = (0 until count).map { i ->
            Page(
                id = "p_$i",
                width = PageSize.WIDTH,
                height = PageSize.HEIGHT,
                paper = PaperStyle.BLANK,
            )
        }

        // Empty list returns -1
        assertEquals(-1, findPageAt(emptyList(), FloatArray(0), vertical = true, originsMonotonic = true, dx = 0f, dy = 0f))

        // Vertical layout
        val vOrigins = FloatArray(count * 2)
        var cursorY = gap
        for (i in 0 until count) {
            vOrigins[i * 2] = 0f
            vOrigins[i * 2 + 1] = cursorY
            cursorY += pages[i].height + gap
        }
        for (idx in listOf(0, 1, 13, 77, 150, 198, 199)) {
            val cx = pages[idx].width * 0.5f
            val cy = vOrigins[idx * 2 + 1] + pages[idx].height * 0.5f
            val fast = findPageAt(pages, vOrigins, vertical = true, originsMonotonic = true, dx = cx, dy = cy)
            val linear = findPageAt(pages, vOrigins, vertical = true, originsMonotonic = false, dx = cx, dy = cy)
            assertEquals("Vertical interior page $idx", idx, fast)
            assertEquals("Binary matches linear at page $idx", linear, fast)
        }
        assertEquals(0, findPageAt(pages, vOrigins, vertical = true, originsMonotonic = true, dx = 100f, dy = -400f))
        assertEquals(count - 1, findPageAt(pages, vOrigins, vertical = true, originsMonotonic = true, dx = 100f, dy = cursorY + 400f))

        // Gap between page 40 and page 41
        val gapTop = vOrigins[40 * 2 + 1] + pages[40].height
        assertEquals(40, findPageAt(pages, vOrigins, vertical = true, originsMonotonic = true, dx = 100f, dy = gapTop + gap * 0.2f))
        assertEquals(41, findPageAt(pages, vOrigins, vertical = true, originsMonotonic = true, dx = 100f, dy = gapTop + gap * 0.8f))

        // Horizontal layout
        val hOrigins = FloatArray(count * 2)
        var cursorX = gap
        for (i in 0 until count) {
            hOrigins[i * 2] = cursorX
            hOrigins[i * 2 + 1] = 0f
            cursorX += pages[i].width + gap
        }
        for (idx in listOf(0, 12, 85, 199)) {
            val cx = hOrigins[idx * 2] + pages[idx].width * 0.5f
            val cy = pages[idx].height * 0.5f
            val fast = findPageAt(pages, hOrigins, vertical = false, originsMonotonic = true, dx = cx, dy = cy)
            val linear = findPageAt(pages, hOrigins, vertical = false, originsMonotonic = false, dx = cx, dy = cy)
            assertEquals("Horizontal interior page $idx", idx, fast)
            assertEquals("Horizontal binary matches linear at $idx", linear, fast)
        }
    }
}
