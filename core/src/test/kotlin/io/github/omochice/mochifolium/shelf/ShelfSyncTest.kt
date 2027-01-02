package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import io.github.omochice.mochifolium.book.NewBook
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfSyncTest {
    private val inFolder = mutableListOf<String>()
    private val deleted = mutableSetOf<String>()
    private val drawn = mutableListOf<String>()
    private val store = MemoryShelfStore()
    private val shelf = ShelfRepository(store, NoContents)
    private val sync =
        ShelfSync(
            shelf,
            FolderSync(shelf, BookFiles { ListedFiles(inFolder) }),
            CoverCache(store) { book ->
                drawn += book.title
                "${book.id}.jpg"
            },
            exists = { it !in deleted },
        )

    @Test
    fun `a book put into a folder while the app was closed gets a cover at once`() = runTest {
        sync.addFolder("content://tree/comics", "Comics")
        inFolder += "vol1"

        sync.catchUp()

        assertEquals(listOf("vol1"), drawn)
    }

    @Test
    fun `no cover is drawn for a book deleted while the app was closed`() = runTest {
        shelf.addBook(bookAt("gone"))
        deleted += "gone"

        sync.catchUp()

        assertEquals(emptyList<String>(), drawn)
        assertEquals(emptyList<Book>(), store.findShownBooks())
    }

    @Test
    fun `an added book and the books of an added folder get their covers`() = runTest {
        inFolder += "vol1"

        sync.addBook(bookAt("picked"))
        sync.addFolder("content://tree/comics", "Comics")

        assertEquals(listOf("picked", "vol1"), drawn)
    }
}

/** Has the same files in every folder. */
private class ListedFiles(private val uris: List<String>) : BookStorage {
    override suspend fun scan(folderUri: String): List<NewBook> = uris.map(::bookAt)

    override suspend fun isReady(book: Book): Boolean = true

    override suspend fun locate(book: Book, onProgress: (Float) -> Unit): String = book.uri
}

private fun bookAt(uri: String) =
    NewBook(
        uri = uri,
        sourceType = BookSourceType.LOCAL_SAF,
        mediaType = "application/pdf",
        title = uri,
    )
