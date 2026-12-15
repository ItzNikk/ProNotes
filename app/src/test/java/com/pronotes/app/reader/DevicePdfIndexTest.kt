package com.pronotes.app.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.concurrent.CancellationException

class DevicePdfIndexTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun nestedBooksAreUniqueAndPrivateFoldersAreSkipped() {
        val root = temp.root
        val nested = temp.newFolder("Download", "School")
        val first = nested.resolve("Study.PDF").apply { writeText("one") }
        root.resolve("Study.pdf").writeText("two")
        temp.newFolder("Android").resolve("private.pdf").writeText("x")
        temp.newFolder(".hidden").resolve("secret.pdf").writeText("x")
        root.resolve("Empty.pdf").createNewFile()
        root.resolve("other.pdf.txt").writeText("x")
        val books = indexDeviceBooks(listOf(root, nested, root)) {}
        assertEquals(2, books.size)
        assertEquals(2, books.map { it.identity }.distinct().size)
        val old = books.single { it.file == first }.identity
        first.appendText(" new version")
        assertNotEquals(old, indexDeviceBooks(listOf(nested)) {}.single().identity)
    }

    @Test(expected = CancellationException::class)
    fun cancellationStopsTraversal() {
        indexDeviceBooks(listOf(temp.root)) { throw CancellationException() }
    }
}
