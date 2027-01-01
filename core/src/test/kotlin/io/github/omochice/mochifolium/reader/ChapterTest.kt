package io.github.omochice.mochifolium.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterTest {
    @Test
    fun `the current chapter is the last one that started in an earlier file`() {
        val chapters = listOf(chapter("One", 0), chapter("Two", 0, "x"), chapter("Three", 2))

        assertEquals("Two", chapters.currentAt(order = 1) { false }?.title)
    }

    @Test
    fun `chapters of the current file count only once they are reached`() {
        val chapters = listOf(chapter("One", 0), chapter("Two", 1, "x"), chapter("Three", 1, "y"))

        assertEquals("One", chapters.currentAt(order = 1) { false }?.title)
        assertEquals("Two", chapters.currentAt(order = 1) { it.anchor == "x" }?.title)
        assertEquals("Three", chapters.currentAt(order = 1) { true }?.title)
    }

    @Test
    fun `there is no current chapter before the first one`() {
        assertNull(listOf(chapter("One", 1)).currentAt(order = 0) { true })
    }

    @Test
    fun `the first of several chapters on one page of a PDF is the current one`() {
        val chapters = listOf(chapter("One", 1), chapter("Two", 3), chapter("Three", 3))

        assertEquals("One", chapters.currentOnPage(2)?.title)
        assertEquals("Two", chapters.currentOnPage(3)?.title)
        assertEquals("Three", chapters.currentOnPage(4)?.title)
    }

    @Test
    fun `a chapter without a target is never the current one`() {
        val chapters = listOf(chapter("One", 1), Chapter("Heading", depth = 0, target = null))

        assertEquals("One", chapters.currentAt(order = 2) { true }?.title)
        assertEquals("One", chapters.currentOnPage(2)?.title)
    }

    private fun chapter(title: String, order: Int, anchor: String? = null) =
        Chapter(title, depth = 0, ChapterTarget(order, anchor))
}
