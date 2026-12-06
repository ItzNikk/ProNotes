package com.pronotes.app.editor

import android.app.Application
import android.graphics.RectF
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.pronotes.app.data.PaperStyle
import com.pronotes.app.data.Repository
import com.pronotes.app.ui.ProMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StickyNavAndMotionUnitTest {

    private lateinit var app: Application
    private lateinit var repo: Repository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        repo = Repository.get(app)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun makeSticky(
        id: Long,
        x: Float,
        y: Float,
        collapsed: Boolean = true,
        pinned: Boolean = false,
        pages: List<String> = listOf("Note $id"),
        currentPage: Int = 0,
    ): StickyItem = StickyItem(
        id = id,
        x = x,
        y = y,
        w = 320f,
        h = 260f,
        color = 0xFFFFF3A3.toInt(),
        text = pages.getOrElse(currentPage) { "" },
        pages = pages,
        currentPage = currentPage,
        collapsed = collapsed,
        pinned = pinned,
    )

    private suspend fun createLoadedVm(title: String): EditorViewModel {
        val noteId = repo.createNotebook(title, null, 0xFF24483F.toInt(), PaperStyle.BLANK)
        val vm = EditorViewModel(app, noteId)
        val deadline = System.currentTimeMillis() + 3000L
        while (!vm.loaded && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(5L)
        }
        return vm
    }

    @Test
    fun stickyNav_jumpsBackAndForthAcrossCollapsibleStickiesAndPages() = runBlocking {
        val vm = createLoadedVm("Sticky Nav Test")
        val s1 = makeSticky(id = 101L, x = 80f, y = 100f, collapsed = false, pinned = false)
        val s2 = makeSticky(id = 102L, x = 420f, y = 260f, collapsed = true, pinned = false)
        val s3 = makeSticky(id = 103L, x = 140f, y = 120f, collapsed = true, pinned = true)
        vm.pages.clear()
        vm.pages += Page(id = "p0", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, items = listOf(s1, s2))
        vm.pages += Page(id = "p1", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, items = listOf(s3))

        val focused = ArrayList<Triple<Int, RectF, Boolean>>()
        vm.onFocusRect = { pg, rect, anim -> focused += Triple(pg, RectF(rect), anim) }

        val ordered = vm.orderedStickyTargets()
        assertEquals(listOf(101L, 102L, 103L), ordered.map { it.item.id })
        assertEquals(1 to 3, vm.stickyNavStatus(101L))
        assertEquals(2 to 3, vm.stickyNavStatus(102L))
        assertEquals(3 to 3, vm.stickyNavStatus(103L))

        // Forward from s1 -> s2 (same page): folds unlocked s1, unfolds s2, focuses s2.
        val jump1 = vm.jumpToAdjacentSticky(0, 101L, delta = +1, openPopup = false)
        assertNotNull(jump1)
        assertEquals(0, jump1!!.page)
        assertEquals(102L, jump1.item.id)
        assertFalse(jump1.item.collapsed)
        val p0StickiesAfter1 = vm.pages[0].items.filterIsInstance<StickyItem>().associateBy { it.id }
        assertTrue(p0StickiesAfter1.getValue(101L).collapsed)
        assertFalse(p0StickiesAfter1.getValue(102L).collapsed)

        // Forward from s2 -> s3 (cross page): folds s2, unfolds s3 on page 1, opens popup cleanly.
        val jump2 = vm.jumpToAdjacentSticky(0, 102L, delta = +1, openPopup = true)
        assertNotNull(jump2)
        assertEquals(1, jump2!!.page)
        assertEquals(103L, jump2.item.id)
        assertFalse(jump2.item.collapsed)
        assertTrue(vm.pages[0].items.filterIsInstance<StickyItem>().first { it.id == 102L }.collapsed)
        assertEquals(103L, vm.stickyEdit?.item?.id)

        // Forward from locked s3 -> wraps to s1, keeping locked s3 unfolded.
        val jump3 = vm.jumpToAdjacentSticky(1, 103L, delta = +1, openPopup = false)
        assertNotNull(jump3)
        assertEquals(0, jump3!!.page)
        assertEquals(101L, jump3.item.id)
        assertFalse(vm.pages[1].items.filterIsInstance<StickyItem>().first { it.id == 103L }.collapsed)
        assertFalse(vm.pages[0].items.filterIsInstance<StickyItem>().first { it.id == 101L }.collapsed)

        // Backward from s1 wraps right back to s3.
        val backJump = vm.jumpToAdjacentSticky(0, 101L, delta = -1, openPopup = false)
        assertNotNull(backJump)
        assertEquals(1, backJump!!.page)
        assertEquals(103L, backJump.item.id)
        assertEquals(4, focused.size)
        assertTrue(focused[0].third)
        assertFalse(focused[1].third)
    }

    @Test
    fun flipStickyPage_navigatesMultiPageInternallyAndJumpsAcrossStickiesAtBoundary() = runBlocking {
        val vm = createLoadedVm("Sticky Boundary Test")
        val multi = makeSticky(
            id = 201L,
            x = 90f,
            y = 100f,
            collapsed = false,
            pages = listOf("Page A", "Page B"),
            currentPage = 0,
        )
        val single = makeSticky(id = 202L, x = 480f, y = 260f, collapsed = true)
        vm.pages.clear()
        vm.pages += Page(id = "p0", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, items = listOf(multi, single))

        // Inside multi-page sticky: forward moves to internal page 2 instead of leaving sticky.
        vm.flipStickyPage(0, multi, +1)
        val afterInner = vm.pages[0].items.filterIsInstance<StickyItem>().first { it.id == 201L }
        assertEquals(1, afterInner.currentPage)
        assertEquals("Page B", afterInner.text)

        // At last internal page: forward jumps to the next collapsible sticky and unfolds it.
        vm.flipStickyPage(0, afterInner, +1)
        val p0Map = vm.pages[0].items.filterIsInstance<StickyItem>().associateBy { it.id }
        assertTrue(p0Map.getValue(201L).collapsed)
        assertFalse(p0Map.getValue(202L).collapsed)

        // Backward from 1-page sticky jumps straight back to sticky 201.
        vm.flipStickyPage(0, p0Map.getValue(202L), -1)
        val p0Map2 = vm.pages[0].items.filterIsInstance<StickyItem>().associateBy { it.id }
        assertFalse(p0Map2.getValue(201L).collapsed)
        assertTrue(p0Map2.getValue(202L).collapsed)
    }

    @Test
    fun stickyHitZones_noteArrowsDoNotOverlapAddOrResizeZones() {
        val rect = RectF(100f, 100f, 420f, 360f) // 320x260 default sticky
        val add = StickyHitZones.addPageHitRect(rect)
        val prevNote = StickyHitZones.prevNoteHitRect(rect)
        val nextNote = StickyHitZones.nextNoteHitRect(rect)
        val resize = StickyHitZones.resizeHitRect(rect)

        assertNotNull(add)
        assertNotNull(prevNote)
        assertNotNull(nextNote)
        assertFalse(RectF.intersects(add!!, prevNote!!))
        assertFalse(RectF.intersects(prevNote, nextNote!!))
        assertFalse(RectF.intersects(nextNote, resize))

        val narrow = RectF(0f, 0f, 220f, 180f)
        assertNull(StickyHitZones.prevNoteHitRect(narrow))
        assertNull(StickyHitZones.nextNoteHitRect(narrow))
    }

    @Test
    fun proMotion_reduceMotionKillsDocOpeningZoomWhileKeepingSubtleFades() {
        assertEquals(EnterTransition.None, ProMotion.documentEnter(reduceMotion = true, reduceEffects = false))
        assertEquals(ExitTransition.None, ProMotion.documentPopExit(reduceMotion = true, reduceEffects = false))
        assertEquals(ExitTransition.None, ProMotion.libraryToDocumentExit(reduceMotion = true, reduceEffects = false))
        assertEquals(EnterTransition.None, ProMotion.libraryFromDocumentPopEnter(reduceMotion = true, reduceEffects = false))

        assertNotEquals(EnterTransition.None, ProMotion.screenEnter(reduceMotion = true))
        assertNotEquals(ExitTransition.None, ProMotion.screenExit(reduceMotion = true))
        assertNotEquals(EnterTransition.None, ProMotion.barEnter(fromTop = true, reduceMotion = true))
        assertNotEquals(ExitTransition.None, ProMotion.barExit(fromTop = false, reduceMotion = true))
        assertNotEquals(EnterTransition.None, ProMotion.anchoredPopEnter(reduceMotion = true))
        assertNotEquals(ExitTransition.None, ProMotion.anchoredPopExit(reduceMotion = true))
    }

    @Test
    fun readAloud_bottomCaptionsDefaultOffAndPersistWhenToggled() {
        val defaults = com.pronotes.app.data.AppSettings()
        assertFalse(defaults.showReadAloudCaptions)
        assertFalse(com.pronotes.app.audio.ReadAloudUiState().showCaptions)

        val store = com.pronotes.app.data.SettingsStore.get(app)
        store.update { it.copy(showReadAloudCaptions = true) }
        assertTrue(store.settings.value.showReadAloudCaptions)
        store.update { it.copy(showReadAloudCaptions = false) }
        assertFalse(store.settings.value.showReadAloudCaptions)
    }

    @Test
    fun readAloudLetterTrack_resolvesPerCharacterRectsWithoutWholeWordBoxes() = runBlocking {
        val vm = createLoadedVm("Read Aloud Track Test")
        val sentence = "Hello world"
        val typed = TextItem(
            id = 501L,
            text = sentence,
            x = 120f,
            y = 180f,
            size = 28f,
            color = 0xFF111827.toInt(),
        )
        vm.pages.clear()
        vm.pages += Page(id = "p0", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, items = listOf(typed))

        val track = vm.readAloudLetterTrack(0, sentence)
        assertNotNull(track)
        assertEquals(sentence.length, track!!.charRects.size)
        assertTrue(track.lineRects.isNotEmpty())
        // Spaces map to null so letter highlights skip gaps cleanly.
        assertNull(track.charRects[5])
        // Individual letter boxes advance left-to-right across the word.
        val firstChar = track.charRects[0]!!
        val secondChar = track.charRects[1]!!
        assertTrue(secondChar.left >= firstChar.left)
        assertTrue(firstChar.width() < track.lineRects.first().width() * 0.25f)
    }

    @Test
    fun readAloudLetterTrack_multiLineTextItemMapsWordsOntoTheirOwnLineBounds() = runBlocking {
        val vm = createLoadedVm("MultiLine Read Aloud Test")
        val twoLines = "First line words\nSecond line words"
        val typed = TextItem(
            id = 502L,
            text = twoLines,
            x = 120f,
            y = 180f,
            size = 28f,
            color = 0xFF111827.toInt(),
        )
        vm.pages.clear()
        vm.pages += Page(id = "p0", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, items = listOf(typed))

        val track = vm.readAloudLetterTrack(0, twoLines)
        assertNotNull(track)
        assertEquals(2, track!!.lineRects.size)
        val line1 = track.lineRects[0]
        val line2 = track.lineRects[1]
        assertTrue(line2.top > line1.top + 20f)

        val firstLineChar = track.charRects[0]!!
        val secondLineStart = twoLines.indexOf("Second")
        val secondLineChar = track.charRects[secondLineStart]!!
        assertTrue(secondLineChar.top > firstLineChar.top + 20f)
        assertEquals(line1.top, firstLineChar.top, 1f)
        assertEquals(line2.top, secondLineChar.top, 1f)
    }

    @Test
    fun bookmarkTitle_roundTripsThroughInkCodecAndRenameBookmarkUpdatesPage() = runBlocking {
        val vm = createLoadedVm("Bookmark Rename Test")
        vm.pages.clear()
        vm.pages += Page(id = "p0", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, bookmarked = false, bookmarkTitle = "")
        vm.pages += Page(id = "p1", width = 1200f, height = 1600f, paper = PaperStyle.BLANK, bookmarked = true, bookmarkTitle = "Old Mark")

        vm.renameBookmark(0, "  Key Formula  ")
        assertTrue(vm.pages[0].bookmarked)
        assertEquals("Key Formula", vm.pages[0].bookmarkTitle)

        // Blank title preserves bookmark status and clears custom name cleanly.
        vm.renameBookmark(1, "   ")
        assertTrue(vm.pages[1].bookmarked)
        assertEquals("", vm.pages[1].bookmarkTitle)

        // Round-trip via PageDoc / InkCodec preserves bookmarkTitle.
        val doc = InkCodec.toDoc(vm.pages[0])
        assertEquals("Key Formula", doc.bookmarkTitle)
        val restored = InkCodec.fromDoc(doc)
        assertTrue(restored.bookmarked)
        assertEquals("Key Formula", restored.bookmarkTitle)
    }

    @Test
    fun screenRefreshRateAndCompactReadAloudPlayer_persistCleanly() {
        val defaults = com.pronotes.app.data.AppSettings()
        assertEquals(com.pronotes.app.data.ScreenRefreshRate.AUTO_MAX, defaults.screenRefreshRate)
        assertTrue(defaults.showReadAloudPlayer)
        assertEquals(120f, com.pronotes.app.data.ScreenRefreshRate.HZ_120.targetHz)
        assertEquals(144f, com.pronotes.app.data.ScreenRefreshRate.HZ_144.targetHz)

        val store = com.pronotes.app.data.SettingsStore.get(app)
        store.update {
            it.copy(
                screenRefreshRate = com.pronotes.app.data.ScreenRefreshRate.HZ_120,
                showReadAloudPlayer = false,
            )
        }
        assertEquals(com.pronotes.app.data.ScreenRefreshRate.HZ_120, store.settings.value.screenRefreshRate)
        assertFalse(store.settings.value.showReadAloudPlayer)

        // Dismiss/restore ReadAloud floating pill state works independently of playback.
        com.pronotes.app.audio.ReadAloudEngine.dismissPlayer()
        assertTrue(com.pronotes.app.audio.ReadAloudEngine.state.value.playerDismissed)
        com.pronotes.app.audio.ReadAloudEngine.restorePlayer()
        assertFalse(com.pronotes.app.audio.ReadAloudEngine.state.value.playerDismissed)

        store.update {
            it.copy(
                screenRefreshRate = com.pronotes.app.data.ScreenRefreshRate.AUTO_MAX,
                showReadAloudPlayer = true,
            )
        }
    }

    @Test
    fun pdfDisplayMode_cyclesPersistsAndSyncsLegacyDarkPdfFlag() {
        assertEquals(com.pronotes.app.data.PdfDisplayMode.WARM, com.pronotes.app.data.PdfDisplayMode.LIGHT.next())
        assertEquals(com.pronotes.app.data.PdfDisplayMode.DARK, com.pronotes.app.data.PdfDisplayMode.WARM.next())
        assertEquals(com.pronotes.app.data.PdfDisplayMode.LIGHT, com.pronotes.app.data.PdfDisplayMode.DARK.next())

        val store = com.pronotes.app.data.SettingsStore.get(app)
        store.update { it.copy(pdfDisplayMode = com.pronotes.app.data.PdfDisplayMode.WARM, darkPdf = false) }
        assertEquals(com.pronotes.app.data.PdfDisplayMode.WARM, store.settings.value.pdfDisplayMode)
        assertFalse(store.settings.value.darkPdf)

        store.update { it.copy(pdfDisplayMode = com.pronotes.app.data.PdfDisplayMode.DARK, darkPdf = true) }
        assertEquals(com.pronotes.app.data.PdfDisplayMode.DARK, store.settings.value.pdfDisplayMode)
        assertTrue(store.settings.value.darkPdf)

        val renderer = PageRenderer(app.cacheDir)
        renderer.pdfDisplayMode = com.pronotes.app.data.PdfDisplayMode.WARM
        assertFalse(renderer.darkPdf)
        renderer.darkPdf = true
        assertEquals(com.pronotes.app.data.PdfDisplayMode.DARK, renderer.pdfDisplayMode)
        renderer.darkPdf = false
        assertEquals(com.pronotes.app.data.PdfDisplayMode.LIGHT, renderer.pdfDisplayMode)

        store.update { it.copy(pdfDisplayMode = com.pronotes.app.data.PdfDisplayMode.LIGHT, darkPdf = false) }
    }

    @Test
    fun studioPrismUi_persistsToggleAndMeetsContrastAndSpectralTokens() {
        val defaults = com.pronotes.app.data.AppSettings()
        assertFalse(defaults.studioPrismUiExperimental)

        val store = com.pronotes.app.data.SettingsStore.get(app)
        store.update { it.copy(studioPrismUiExperimental = true) }
        assertTrue(store.settings.value.studioPrismUiExperimental)
        store.update { it.copy(studioPrismUiExperimental = false) }
        assertFalse(store.settings.value.studioPrismUiExperimental)

        fun contrastRatio(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Float {
            val l1 = fg.luminance()
            val l2 = bg.luminance()
            val lighter = maxOf(l1, l2)
            val darker = minOf(l1, l2)
            return (lighter + 0.05f) / (darker + 0.05f)
        }

        for (accent in com.pronotes.app.data.AccentColor.entries) {
            val light = com.pronotes.app.ui.StudioPrism.lightScheme(accent)
            assertTrue(contrastRatio(light.onBackground, light.background) >= 4.5f)
            assertTrue(contrastRatio(light.onSurface, light.surface) >= 4.5f)

            val dark = com.pronotes.app.ui.StudioPrism.darkScheme(accent)
            assertTrue(contrastRatio(dark.onBackground, dark.background) >= 4.5f)
            assertTrue(contrastRatio(dark.onSurface, dark.surface) >= 4.5f)
        }

        assertEquals(6, com.pronotes.app.ui.StudioPrism.energyColors(dark = false).distinct().size)
        assertEquals(6, com.pronotes.app.ui.StudioPrism.energyColors(dark = true).distinct().size)
        assertEquals(6, com.pronotes.app.ui.StudioPrism.paletteCycle(dark = false).distinct().size)
        assertEquals(6, com.pronotes.app.ui.StudioPrism.paletteCycle(dark = true).distinct().size)
        assertNotEquals(
            com.pronotes.app.ui.StudioPrism.accentAt(0, dark = false),
            com.pronotes.app.ui.StudioPrism.accentAt(1, dark = false),
        )

        assertEquals("Good morning", com.pronotes.app.library.studioPrismGreeting(9))
        assertEquals("Good afternoon", com.pronotes.app.library.studioPrismGreeting(14))
        assertEquals("Good evening", com.pronotes.app.library.studioPrismGreeting(21))

        val now = 1_765_000_000_000L
        assertEquals("Just now", com.pronotes.app.library.studioPrismRelativeTime(now - 30_000L, now))
        assertEquals("25m ago", com.pronotes.app.library.studioPrismRelativeTime(now - 25 * 60_000L, now))
        assertEquals("3h ago", com.pronotes.app.library.studioPrismRelativeTime(now - 3 * 3_600_000L, now))
        assertEquals("2d ago", com.pronotes.app.library.studioPrismRelativeTime(now - 2 * 86_400_000L, now))
    }
}
