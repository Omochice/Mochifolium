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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolderShelfTest {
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
    fun `the top of the shelf shows added folders next to books picked on their own`() = runTest {
        shelf.addBook(book("loose"))
        shelf.addFolder("content://tree/comics", "Comics")

        val top = shelf.observeShelf(ShelfLocation.Root).first()

        assertEquals(listOf("Comics"), top.folders.map { it.name })
        assertEquals(listOf("loose"), top.books.map { it.title })
    }

    @Test
    fun `a folder shows its own books and the subfolders directly under it`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")
        shelf.syncFolder(
            folderId,
            listOf(book("top"), book("vol1", dir = "Series/A"), book("vol2", dir = "Series/B")),
        )

        val top = shelf.observeShelf(ShelfLocation.InFolder(folderId)).first()
        val series = shelf.observeShelf(ShelfLocation.InFolder(folderId, "Series")).first()

        assertEquals(listOf("Series"), top.folders.map { it.name })
        assertEquals(listOf("top"), top.books.map { it.title })
        assertEquals(listOf("A", "B"), series.folders.map { it.name })
        assertEquals(ShelfLocation.InFolder(folderId, "Series/A"), series.folders.first().location)
        assertEquals("Comics/Series", series.title)
    }

    @Test
    fun `a place inside a folder is named after the innermost directory`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")

        assertEquals("Comics", nameOf(ShelfLocation.InFolder(folderId)))
        assertEquals("A", nameOf(ShelfLocation.InFolder(folderId, "Series/A")))
        assertNull(nameOf(ShelfLocation.Root))
    }

    @Test
    fun `scanning the same folder again does not duplicate its books`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")

        shelf.syncFolder(folderId, listOf(book("vol1")))
        shelf.syncFolder(folderId, listOf(book("vol1")))

        assertEquals(1, booksIn(folderId).size)
    }

    @Test
    fun `a book gone from its folder is hidden and keeps its reading position`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")
        shelf.syncFolder(folderId, listOf(book("vol1")))
        val bookId = booksIn(folderId).single().id
        reading.savePosition(bookId, KeptPosition("{}", 0.5), readAt = 1)

        shelf.syncFolder(folderId, emptyList())

        assertEquals(emptyList<ShelfItem>(), booksIn(folderId))
        assertNotNull(reading.findPosition(bookId))
    }

    @Test
    fun `a book put back into its folder returns with the same id`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")
        shelf.syncFolder(folderId, listOf(book("vol1")))
        val bookId = booksIn(folderId).single().id

        shelf.syncFolder(folderId, emptyList())
        shelf.syncFolder(folderId, listOf(book("vol1")))

        assertEquals(listOf(bookId), booksIn(folderId).map { it.id })
    }

    @Test
    fun `a file that turned out to be of the other format is shown as that`() = runTest {
        val folderId = shelf.addFolder("content://tree/comics", "Comics")
        shelf.syncFolder(folderId, listOf(book("vol1")))

        shelf.syncFolder(folderId, listOf(book("vol1").copy(mediaType = "application/epub+zip")))

        assertEquals(listOf("application/epub+zip"), booksIn(folderId).map { it.mediaType })
    }

    @Test
    fun `adding the same folder twice keeps one folder`() = runTest {
        val first = shelf.addFolder("content://tree/comics", "Comics")
        val second = shelf.addFolder("content://tree/comics", "Comics")

        assertEquals(first, second)
    }

    private suspend fun nameOf(location: ShelfLocation): String? =
        shelf.observeShelf(location).first().name

    private suspend fun booksIn(folderId: Long): List<ShelfItem> =
        shelf.observeShelf(ShelfLocation.InFolder(folderId)).first().books

    private fun book(title: String, dir: String = "") =
        NewBook(
            uri = "content://tree/comics/document/$dir/$title.pdf",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/pdf",
            title = title,
            relativeDir = dir,
        )
}
