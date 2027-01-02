package io.github.omochice.mochifolium.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomShelfStoreTest {
    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    private val store = RoomShelfStore(database.bookDao(), database.shelfDao())

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a stored cover is shown, and the book needs no other`() = runTest {
        val bookId = store.addBook(book("vol1"), folderId = null, addedAt = 1).id
        assertEquals(listOf(bookId), store.findShownBooksWithoutCover().map { it.id })

        store.saveCoverPath(bookId, "1.jpg")

        assertEquals(emptyList<Book>(), store.findShownBooksWithoutCover())
        assertEquals(
            listOf("1.jpg"),
            database.shelf().observeShelf().first().books.map { it.coverPath },
        )
    }

    @Test
    fun `a hidden book is not among those shown`() = runTest {
        val bookId = store.addBook(book("vol1"), folderId = null, addedAt = 1).id
        store.addBook(book("vol2"), folderId = null, addedAt = 1)

        store.setMissing(bookId, true)

        assertEquals(listOf("vol2"), store.findShownBooks().map { it.title })
        assertEquals(listOf("vol2"), store.findShownBooksWithoutCover().map { it.title })
    }

    private fun book(title: String) =
        NewBook(
            uri = "content://documents/$title.pdf",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/pdf",
            title = title,
        )
}
