package io.github.omochice.mochifolium.shelf

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.shelf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LastReadTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: BookRepository
    private lateinit var shelf: ShelfRepository
    private var now = 0L

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        repository = BookRepository(database.bookDao(), clock = { now })
        shelf = database.shelf()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `the last read book is the one read most recently, wherever it is on the shelf`() =
        runTest {
            val folderId = shelf.addFolder("content://tree/novels", "Novels")
            val loose = shelf.addBook(book("loose"))
            val nested = shelf.addBook(book("nested", dir = "Soseki"), folderId)

            read(nested, at = 1)
            read(loose, at = 2)
            assertEquals("loose", lastRead()?.title)

            read(nested, at = 3)
            assertEquals("nested", lastRead()?.title)
        }

    @Test
    fun `a book whose file is gone is not the last read book`() = runTest {
        val folderId = shelf.addFolder("content://tree/novels", "Novels")
        val present = shelf.addBook(book("present"))
        val gone = shelf.addBook(book("gone"), folderId)
        read(present, at = 1)
        read(gone, at = 2)

        shelf.syncFolder(folderId, emptyList())

        assertEquals("present", lastRead()?.title)
    }

    @Test
    fun `there is no last read book until one is opened`() = runTest {
        shelf.addBook(book("unopened"))

        assertNull(lastRead())
    }

    private suspend fun lastRead(): ShelfItem? = shelf.observeLastRead().first()

    private suspend fun read(bookId: Long, at: Long) {
        now = at
        repository.saveProgress(
            bookId,
            Locator(
                href = Url("publication.pdf")!!,
                mediaType = MediaType.PDF,
                locations = Locator.Locations(totalProgression = 0.5, position = 10),
            ),
        )
    }

    private fun book(title: String, dir: String = "") =
        NewBook(
            uri = "content://tree/novels/document/$dir/$title.pdf",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/pdf",
            title = title,
            relativeDir = dir,
        )
}
