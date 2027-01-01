package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadinessTest {
    private val downloaded = mutableSetOf<Long>()
    private val shelf =
        ShelfRepository(MemoryShelfStore(), NoContents) {
            it.sourceType == BookSourceType.LOCAL_SAF || it.id in downloaded
        }

    @Test
    fun `the shelf tells which books still have to be downloaded`() = runTest {
        shelf.addBook(book("device", BookSourceType.LOCAL_SAF))
        val remoteId = shelf.addBook(book("remote", BookSourceType.SMB))

        shelf.refreshReadiness()
        assertEquals(setOf(remoteId), shelf.observeShelf().first().unreadyBookIds)

        downloaded += remoteId
        shelf.refreshReadiness()
        assertEquals(emptySet<Long>(), shelf.observeShelf().first().unreadyBookIds)
    }

    private fun book(title: String, sourceType: BookSourceType) =
        NewBook(
            uri = title,
            sourceType = sourceType,
            mediaType = "application/pdf",
            title = title,
        )
}
