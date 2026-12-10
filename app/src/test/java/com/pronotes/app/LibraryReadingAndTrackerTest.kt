package com.pronotes.app

import com.pronotes.app.data.NotebookMeta
import com.pronotes.app.data.ProgressTrackerEngine
import com.pronotes.app.data.TrackerCategory
import com.pronotes.app.library.ShelfCategorizer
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
    fun progressTrackerEngineUpdatesClampsAndPersistsCleanly() {
        val initial = ProgressTrackerEngine.starterGoals(nowMs = 100L)
        assertEquals(2, initial.size)

        val added = ProgressTrackerEngine.addGoal(
            goals = initial,
            title = "  Organic Chemistry  ",
            category = TrackerCategory.EXAM,
            target = 20,
            unit = "topics",
            current = 5,
            nowMs = 200L,
        )
        assertEquals(3, added.size)
        val created = added.first()
        assertEquals("Organic Chemistry", created.title)
        assertEquals(25, created.percent)
        assertFalse(created.isCompleted)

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
}
