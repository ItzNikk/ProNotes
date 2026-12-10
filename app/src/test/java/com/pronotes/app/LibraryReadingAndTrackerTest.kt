package com.pronotes.app

import com.pronotes.app.data.AppSettings
import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.ProgressTrackerEngine
import com.pronotes.app.data.TrackerCategory
import com.pronotes.app.library.CustomShelfCategory
import com.pronotes.app.library.ShelfCategorizer
import com.pronotes.app.library.ShelfCategoryCodec
import com.pronotes.app.ui.EasterEggCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryReadingAndTrackerTest {

    private fun sampleNote(
        id: String,
        title: String,
        fromPdf: Boolean = false,
        isWhiteboard: Boolean = false,
        pageCount: Int = 1,
        opened: Long = 1_000L,
        created: Long = 500L,
        deletedAt: Long? = null,
        shelfCategory: String = "",
        favorite: Boolean = false,
        tags: List<String> = emptyList(),
    ) = NotebookMeta(
        id = id,
        title = title,
        coverColor = 0xFF2E4A7A.toInt(),
        fromPdf = fromPdf,
        isWhiteboard = isWhiteboard,
        pageCount = pageCount,
        opened = opened,
        created = created,
        modified = opened,
        deletedAt = deletedAt,
        shelfCategory = shelfCategory,
        favorite = favorite,
        tags = tags,
    )

    @Test
    fun readingModeStrictlyIncludesOnlyLiveImportedPdfs() {
        val all = listOf(
            sampleNote(id = "n1", title = "Daily Journal", fromPdf = false, pageCount = 12, opened = 5000L),
            sampleNote(id = "wb1", title = "System Architecture", fromPdf = false, isWhiteboard = true, opened = 6000L),
            sampleNote(id = "pdf1", title = "Quantum Mechanics Textbook", fromPdf = true, pageCount = 240, opened = 4000L),
            sampleNote(id = "pdf2", title = "Classic Short Stories", fromPdf = true, pageCount = 85, opened = 7000L),
            sampleNote(id = "pdfTrashed", title = "Old Draft PDF", fromPdf = true, pageCount = 30, deletedAt = 9999L, opened = 8000L),
        )

        val readingPdfs = ShelfCategorizer.filterReadingPdfsOnly(all)

        assertEquals(2, readingPdfs.size)
        assertEquals(listOf("pdf2", "pdf1"), readingPdfs.map { it.id })
        assertTrue(readingPdfs.all { it.fromPdf && it.deletedAt == null })
    }

    @Test
    fun readingStatsCountOnlyImportedPdfsAndTrackProgress() {
        val pdfs = listOf(
            sampleNote(id = "p1", title = "Physics Textbook", fromPdf = true, pageCount = 100),
            sampleNote(id = "p2", title = "Research Paper", fromPdf = true, pageCount = 20),
            sampleNote(id = "p3", title = "Unread Novel", fromPdf = true, pageCount = 200),
        )
        val savedPages = mapOf(
            "p1" to 24,  // page 25 of 100 -> in progress
            "p2" to 19,  // page 20 of 20 -> completed
            "p3" to 0,   // unopened -> 0 pages read
        )

        val stats = ShelfCategorizer.computeReadingStats(pdfs) { savedPages[it] ?: 0 }

        assertEquals(3, stats.totalPdfBooks)
        assertEquals(1, stats.inProgressCount)
        assertEquals(1, stats.completedCount)
        assertEquals(45, stats.pagesRead)
        assertEquals(320, stats.totalPages)
        assertEquals(14, stats.overallPercent)
    }

    @Test
    fun bookshelfGroupingSupportsCustomCategoriesAndAutoClassification() {
        val pdfs = listOf(
            sampleNote(id = "p1", title = "Linear Algebra Lecture Notes", fromPdf = true, pageCount = 80),
            sampleNote(id = "p2", title = "Attention Is All You Need Paper", fromPdf = true, pageCount = 15),
            sampleNote(id = "p3", title = "Custom Shelf Pick", fromPdf = true, pageCount = 50, shelfCategory = "Weekend Reads"),
            sampleNote(id = "p4", title = "Finished Guide", fromPdf = true, pageCount = 40),
        )
        val saved = mapOf("p4" to 39)

        val groups = ShelfCategorizer.groupPdfsForReadingShelves(pdfs) { saved[it] ?: 0 }
        val names = groups.map { it.categoryName }

        assertTrue("Study & Textbooks" in names)
        assertTrue("Research & Papers" in names)
        assertTrue("Weekend Reads" in names)
        assertTrue("Completed Reads" in names)

        val libItems = listOf(
            sampleNote(id = "n1", title = "Meeting Notes", fromPdf = false),
            sampleNote(id = "w1", title = "Mindmap", isWhiteboard = true),
            sampleNote(id = "f1", title = "Starred", favorite = true),
            sampleNote(id = "c1", title = "Biology", shelfCategory = "Exam Prep"),
        )
        val libGroups = ShelfCategorizer.groupLibraryForShelves(libItems).map { it.categoryName }
        assertTrue("Studio Notebooks" in libGroups)
        assertTrue("Infinite Whiteboards" in libGroups)
        assertTrue("Pinned Favorites" in libGroups)
        assertTrue("Exam Prep" in libGroups)
    }

    @Test
    fun customShelfCategoriesPersistAndAppearEvenWhenEmpty() {
        var json = ShelfCategoryCodec.addCategory("", "  Philosophy  ", 0xFF8B5CF6L)
        json = ShelfCategoryCodec.addCategory(json, "Architecture", 0xFF10B981L)
        // Case-insensitive update replaces accent instead of duplicating
        json = ShelfCategoryCodec.addCategory(json, "philosophy", 0xFFEF4444L)

        val decoded = ShelfCategoryCodec.decode(json)
        assertEquals(2, decoded.size)
        assertEquals("philosophy", decoded[0].name)
        assertEquals(0xFFEF4444L, decoded[0].accentArgb)
        assertEquals("Architecture", decoded[1].name)

        val libGroups = ShelfCategorizer.groupLibraryForShelves(
            notes = listOf(sampleNote(id = "n1", title = "Sketchbook")),
            customCategories = decoded,
        )
        val archShelf = libGroups.firstOrNull { it.categoryName == "Architecture" }
        assertNotNull(archShelf)
        assertTrue(archShelf!!.isCustom)
        assertTrue(archShelf.books.isEmpty())
        assertEquals("EMPTY SHELF", archShelf.subtitle)

        val readerGroups = ShelfCategorizer.groupPdfsForReadingShelves(
            pdfBooks = emptyList(),
            customCategories = listOf(CustomShelfCategory("Sci-Fi Classics", 0xFF3B82F6L)),
        ) { 0 }
        assertEquals(1, readerGroups.size)
        assertEquals("Sci-Fi Classics", readerGroups.first().categoryName)
        assertTrue(readerGroups.first().isCustom)

        val renamedJson = ShelfCategoryCodec.renameCategory(json, "Architecture", "Modern Design", 0xFF8B5CF6L)
        val afterRename = ShelfCategoryCodec.decode(renamedJson)
        assertEquals(2, afterRename.size)
        assertTrue(afterRename.any { it.name == "Modern Design" && it.accentArgb == 0xFF8B5CF6L })
        assertFalse(afterRename.any { it.name == "Architecture" })

        val afterRemove = ShelfCategoryCodec.decode(ShelfCategoryCodec.removeCategory(json, "Architecture"))
        assertEquals(1, afterRemove.size)
    }

    @Test
    fun progressTrackerIsOptionalOffByDefaultAndSupportsToggleAndNotes() {
        val defaults = AppSettings()
        assertFalse(defaults.showProgressTracker)
        assertEquals("", defaults.customShelfCategoriesJson)

        val initial = ProgressTrackerEngine.starterGoals(nowMs = 100L)
        assertEquals(2, initial.size)

        val added = ProgressTrackerEngine.addGoal(
            goals = initial,
            title = "  Organic Chemistry  ",
            category = TrackerCategory.EXAM,
            target = 20,
            unit = "topics",
            current = 5,
            note = "Finish spectroscopy review",
            nowMs = 200L,
        )
        assertEquals(3, added.size)
        val created = added.first()
        assertEquals("Organic Chemistry", created.title)
        assertEquals("Finish spectroscopy review", created.note)
        assertEquals(25, created.percent)
        assertFalse(created.isCompleted)

        val toggledDone = ProgressTrackerEngine.toggleComplete(added, created.id, nowMs = 250L)
        assertTrue(toggledDone.first { it.id == created.id }.isCompleted)
        val toggledBack = ProgressTrackerEngine.toggleComplete(toggledDone, created.id, nowMs = 260L)
        assertEquals(0, toggledBack.first { it.id == created.id }.current)

        val stepped = ProgressTrackerEngine.stepProgress(added, created.id, +20, nowMs = 300L)
        val completedGoal = stepped.first { it.id == created.id }
        assertEquals(20, completedGoal.current)
        assertEquals(100, completedGoal.percent)
        assertTrue(completedGoal.isCompleted)

        val clampedDown = ProgressTrackerEngine.stepProgress(stepped, created.id, -50, nowMs = 400L)
        assertEquals(0, clampedDown.first { it.id == created.id }.current)

        val encoded = ProgressTrackerEngine.encode(stepped)
        val decoded = ProgressTrackerEngine.decode(encoded)
        assertEquals(stepped, decoded)

        assertTrue(ProgressTrackerEngine.overallCompletion(stepped) > 0.5f)
    }

    @Test
    fun easterEggSearchSecretsMatchExpectedKeywordsOnly() {
        assertNotNull(EasterEggCatalog.matchSearchSecret("42"))
        assertNotNull(EasterEggCatalog.matchSearchSecret("  KONAMI "))
        assertNotNull(EasterEggCatalog.matchSearchSecret("coffee"))
        assertNotNull(EasterEggCatalog.matchSearchSecret("owl"))
        assertNotNull(EasterEggCatalog.matchSearchSecret("magic"))
        assertNotNull(EasterEggCatalog.matchSearchSecret("pronotes"))
        assertNull(EasterEggCatalog.matchSearchSecret("physics homework"))
        assertNull(EasterEggCatalog.matchSearchSecret(""))
    }

    @Test
    fun customShelfMoveCategoryReordersAndReadingPdfsHonorCustomCategoryPriority() {
        var json = ShelfCategoryCodec.addCategory("", "First", 0xFFEF4444L)
        json = ShelfCategoryCodec.addCategory(json, "Second", 0xFF10B981L)
        json = ShelfCategoryCodec.addCategory(json, "Third", 0xFF3B82F6L)

        val movedUp = ShelfCategoryCodec.decode(ShelfCategoryCodec.moveCategory(json, "Third", -1))
        assertEquals(listOf("First", "Third", "Second"), movedUp.map { it.name })

        val movedDown = ShelfCategoryCodec.decode(ShelfCategoryCodec.moveCategory(json, "First", +1))
        assertEquals(listOf("Second", "First", "Third"), movedDown.map { it.name })

        // Reading PDFs placed explicitly on a custom shelf appear first even if opened near completion
        val completedButCategorized = sampleNote(
            id = "p_custom",
            title = "Categorized Treatise",
            fromPdf = true,
            pageCount = 40,
            shelfCategory = "Physics",
        )
        val shelves = ShelfCategorizer.groupPdfsForReadingShelves(
            pdfBooks = listOf(completedButCategorized),
            customCategories = listOf(CustomShelfCategory("Physics", 0xFF6366F1L)),
        ) { 39 }
        val physicsShelf = shelves.first { it.categoryName == "Physics" }
        assertTrue(physicsShelf.isCustom)
        assertEquals(1, physicsShelf.books.size)
        assertFalse(shelves.any { it.categoryName == "Completed Reads" })
    }
}
