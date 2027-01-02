package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CoverCacheTest {
    private val store = MemoryShelfStore()
    private val drawn = mutableListOf<Long>()

    @Test
    fun `the place of a drawn cover is kept for its book`() = runTest {
        val bookId = addBook()

        cacheDrawing("cover.jpg").fillMissing()

        assertEquals("cover.jpg", store.coverPathOf(bookId))
    }

    @Test
    fun `a book that already has a cover is not drawn again`() = runTest {
        addBook()
        val cache = cacheDrawing("cover.jpg")

        cache.fillMissing()
        cache.fillMissing()

        assertEquals(1, drawn.size)
    }

    @Test
    fun `a book whose cover cannot be drawn is tried only once`() = runTest {
        addBook()
        val cache = cacheDrawing(null)

        cache.fillMissing()
        cache.fillMissing()

        assertEquals(1, drawn.size)
        assertEquals(1, store.findShownBooksWithoutCover().size)
    }

    @Test
    fun `a book that is not ready is left alone until it is`() = runTest {
        val bookId = addBook()
        var isReady = false
        val cache =
            CoverCache(store, { isReady }) { book ->
                drawn += book.id
                "cover.jpg"
            }

        cache.fillMissing()
        assertEquals(emptyList<Long>(), drawn)

        isReady = true
        cache.fillMissing()
        assertEquals(listOf(bookId), drawn)
    }

    private fun cacheDrawing(path: String?) =
        CoverCache(store) { book ->
            drawn += book.id
            path
        }

    private suspend fun addBook(): Long =
        store
            .addBook(
                NewBook(
                    uri = "content://example/book.epub",
                    sourceType = BookSourceType.LOCAL_SAF,
                    mediaType = "application/epub+zip",
                    title = "Book",
                ),
                folderId = null,
                addedAt = 0,
            )
            .id
}
