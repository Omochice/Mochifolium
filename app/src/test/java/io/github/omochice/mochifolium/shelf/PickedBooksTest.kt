package io.github.omochice.mochifolium.shelf

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.RoomReaderStore
import io.github.omochice.mochifolium.data.shelf
import io.github.omochice.mochifolium.reader.KeptPosition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PickedBooksTest {
    private lateinit var database: AppDatabase
    private lateinit var reading: RoomReaderStore
    private lateinit var shelf: ShelfRepository

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        reading = RoomReaderStore(database.bookDao())
        shelf = database.shelf()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a picked book is hidden once its file is gone`() = runTest {
        shelf.addBook(book("kept"))
        shelf.addBook(book("gone"))

        shelf.syncPickedBooks { it != uriOf("gone") }

        assertEquals(listOf("kept"), shownAt(ShelfLocation.Root))
    }

    @Test
    fun `a picked book returns with its reading position when its file is back`() = runTest {
        val bookId = shelf.addBook(book("vol1"))
        reading.savePosition(bookId, KeptPosition("{}", 0.5), readAt = 1)

        shelf.syncPickedBooks { false }
        shelf.syncPickedBooks { true }

        val shown = shelf.observeShelf(ShelfLocation.Root).first().books.single()
        assertEquals(bookId, shown.id)
        assertEquals(0.5, shown.totalProgression)
    }

    @Test
    fun `books from folders are left to the scan of their folder`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")
        shelf.syncFolder(folderId, listOf(book("vol1")))

        shelf.syncPickedBooks { false }

        assertEquals(listOf("vol1"), shownAt(ShelfLocation.InFolder(folderId)))
    }

    @Test
    fun `picking a hidden book again shows it`() = runTest {
        shelf.addBook(book("vol1"))
        shelf.syncPickedBooks { false }

        shelf.addBook(book("vol1"))

        assertEquals(listOf("vol1"), shownAt(ShelfLocation.Root))
    }

    private suspend fun shownAt(location: ShelfLocation): List<String> =
        shelf.observeShelf(location).first().books.map { it.title }

    private fun uriOf(title: String) = "content://documents/$title.pdf"

    private fun book(title: String) =
        NewBook(
            uri = uriOf(title),
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/pdf",
            title = title,
        )
}
