package io.github.omochice.mochifolium.smb

import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.data.BookEntity
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BookCopiesTest {
    @get:Rule val folder = TemporaryFolder()

    private var now = 1_000_000L
    private val copies by lazy { BookCopies(folder.root, limitBytes = 100) { now } }

    @Test
    fun `the copy unused for the longest is removed once the limit is exceeded`() = runTest {
        store(book(1), bytes = 40)
        store(book(2), bytes = 40)
        later { copies.markUsed(checkNotNull(copies.find(book(1)))) }

        store(book(3), bytes = 40)

        assertNotNull(copies.find(book(1)))
        assertNull(copies.find(book(2)))
        assertNotNull(copies.find(book(3)))
    }

    @Test
    fun `a copy larger than the limit is kept until the next one`() = runTest {
        store(book(1), bytes = 200)
        assertNotNull(copies.find(book(1)))

        store(book(2), bytes = 10)
        assertNull(copies.find(book(1)))
    }

    @Test
    fun `a copy of former content is not the current one but still there`() = runTest {
        val former = store(book(1, revision = "a"), bytes = 10)

        assertNull(copies.find(book(1, revision = "b")))
        assertEquals(former, copies.findAny(book(1, revision = "b")))
    }

    @Test
    fun `a new copy replaces the one of the former content`() = runTest {
        store(book(1, revision = "a"), bytes = 10)
        store(book(1, revision = "b"), bytes = 10)

        assertNull(copies.find(book(1, revision = "a")))
        assertNotNull(copies.find(book(1, revision = "b")))
    }

    @Test
    fun `an interrupted copy leaves nothing behind and keeps the former one`() = runTest {
        store(book(1, revision = "a"), bytes = 10)

        val failure = runCatching {
            copies.store(book(1, revision = "b")) {
                it.writeBytes(ByteArray(5))
                throw IOException("Connection lost")
            }
        }

        assertTrue(failure.isFailure)
        assertNull(copies.find(book(1, revision = "b")))
        assertEquals(1, folder.root.listFiles()?.size)
    }

    @Test
    fun `books whose ids start alike are told apart`() = runTest {
        store(book(12), bytes = 10)

        assertNull(copies.findAny(book(1)))
    }

    private suspend fun store(book: BookEntity, bytes: Int): File = later {
        copies.store(book) { it.writeBytes(ByteArray(bytes)) }
    }

    private inline fun <T> later(block: () -> T): T {
        now += 10_000
        return block()
    }

    private fun book(id: Long, revision: String = "1") =
        BookEntity(
            id = id,
            uri = "smb://1/books/$id.pdf",
            sourceType = BookSourceType.SMB,
            mediaType = "application/pdf",
            title = "$id",
            coverPath = null,
            addedAt = 0,
            revision = revision,
        )
}
