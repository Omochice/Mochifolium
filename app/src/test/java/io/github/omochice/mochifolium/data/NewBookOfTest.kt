package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewBookOfTest {
    @Test
    fun `an EPUB document becomes a book titled by its file name without extension`() {
        val book = newBookOf("content://docs/1", "application/epub+zip", "My Novel.epub")

        assertEquals(
            NewBook(
                uri = "content://docs/1",
                sourceType = BookSourceType.LOCAL_SAF,
                mediaType = "application/epub+zip",
                title = "My Novel",
            ),
            book,
        )
    }

    @Test
    fun `a PDF document is accepted`() {
        val book = newBookOf("content://docs/2", "application/pdf", "paper.pdf")

        assertEquals("application/pdf", book?.mediaType)
    }

    @Test
    fun `a document of another type is rejected`() {
        assertNull(newBookOf("content://docs/3", "text/plain", "notes.txt"))
    }

    @Test
    fun `a document without a display name is titled by its uri`() {
        val book = newBookOf("content://docs/4", "application/pdf", null)

        assertEquals("content://docs/4", book?.title)
    }
}
