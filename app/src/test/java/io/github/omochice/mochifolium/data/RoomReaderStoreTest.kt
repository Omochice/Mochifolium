package io.github.omochice.mochifolium.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.reader.KeptPosition
import io.github.omochice.mochifolium.shelf.ShelfRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomReaderStoreTest {
    private lateinit var database: AppDatabase
    private lateinit var store: RoomReaderStore
    private lateinit var shelf: ShelfRepository
    private var now = 1_000L

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        store = RoomReaderStore(database.bookDao())
        shelf = database.shelf(clock = { now })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a saved position is found again unchanged`() = runTest {
        val bookId = shelf.addBook(sampleBook())
        val position = KeptPosition("""{"href":"chapter1.xhtml"}""", 0.4)

        store.savePosition(bookId, position, readAt = 1)

        assertEquals(position, store.findPosition(bookId))
    }

    @Test
    fun `saving again keeps only the latest position`() = runTest {
        val bookId = shelf.addBook(sampleBook())

        store.savePosition(bookId, KeptPosition("first", 0.1), readAt = 1)
        store.savePosition(bookId, KeptPosition("latest", 0.8), readAt = 2)

        assertEquals(KeptPosition("latest", 0.8), store.findPosition(bookId))
    }

    @Test
    fun `a book never opened has no position`() = runTest {
        val bookId = shelf.addBook(sampleBook())

        assertNull(store.findPosition(bookId))
    }

    @Test
    fun `shelf lists books with their total progression, newest first`() = runTest {
        now = 1_000L
        val older = shelf.addBook(sampleBook(title = "Older"))
        now = 2_000L
        val newer = shelf.addBook(sampleBook(title = "Newer"))
        store.savePosition(older, KeptPosition("{}", 0.6), readAt = 1)

        val books = shelf.observeShelf().first().books

        assertEquals(listOf(newer, older), books.map { it.id })
        assertEquals(listOf(null, 0.6), books.map { it.totalProgression })
    }

    private fun sampleBook(title: String = "Sample") =
        NewBook(
            uri = "content://example/$title",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/epub+zip",
            title = title,
        )
}
