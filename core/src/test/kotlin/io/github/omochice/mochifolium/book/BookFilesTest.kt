package io.github.omochice.mochifolium.book

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFilesTest {
    @Test
    fun `a folder is scanned by the storage of its type`() = runTest {
        val files = BookFiles { NamedStorage(it.name) }

        assertEquals(
            listOf("LOCAL_SAF:folder"),
            files.scan("folder", BookSourceType.LOCAL_SAF)?.map { it.title },
        )
        assertEquals(
            listOf("SMB:folder"),
            files.scan("folder", BookSourceType.SMB)?.map { it.title },
        )
    }

    @Test
    fun `the file of a book comes from the storage of its type`() = runTest {
        val files = BookFiles { NamedStorage(it.name, ready = it == BookSourceType.LOCAL_SAF) }
        val onDevice = book(BookSourceType.LOCAL_SAF)
        val onServer = book(BookSourceType.SMB)

        assertTrue(files.isReady(onDevice))
        assertFalse(files.isReady(onServer))
        assertEquals("LOCAL_SAF:book", files.locate(onDevice) {})
        assertEquals("SMB:book", files.locate(onServer) {})
    }

    @Test
    fun `the progress of a download is passed on`() = runTest {
        val reported = mutableListOf<Float>()

        BookFiles { NamedStorage(it.name) }.locate(book(BookSourceType.SMB)) { reported += it }

        assertEquals(listOf(1f), reported)
    }

    @Test
    fun `books on the device never set up the storage of a server`() = runTest {
        val files = BookFiles { type ->
            check(type == BookSourceType.LOCAL_SAF) { "$type was set up" }
            NamedStorage(type.name)
        }
        val book = book(BookSourceType.LOCAL_SAF)

        files.scan("folder", BookSourceType.LOCAL_SAF)
        files.isReady(book)
        files.locate(book) {}
    }

    private fun book(sourceType: BookSourceType) =
        Book(
            id = 1,
            uri = "book",
            sourceType = sourceType,
            mediaType = "application/pdf",
            title = "book",
            revision = null,
        )
}

/** Puts its name on everything it returns. */
private class NamedStorage(private val name: String, private val ready: Boolean = true) :
    BookStorage {
    override suspend fun scan(folderUri: String): List<NewBook> =
        listOf(
            NewBook(
                uri = folderUri,
                sourceType = BookSourceType.valueOf(name),
                mediaType = "application/pdf",
                title = "$name:$folderUri",
            )
        )

    override suspend fun isReady(book: Book): Boolean = ready

    override suspend fun locate(book: Book, onProgress: (Float) -> Unit): String {
        onProgress(1f)
        return "$name:${book.uri}"
    }
}
