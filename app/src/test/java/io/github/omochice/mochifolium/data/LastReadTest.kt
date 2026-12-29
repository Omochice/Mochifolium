package io.github.omochice.mochifolium.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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
        shelf = ShelfRepository(database.shelfDao(), repository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `the last read book is the one read most recently, wherever it is on the shelf`() =
        runTest {
            val folderId = shelf.addFolder("content://tree/novels", "Novels")
            val loose = repository.addBook(book("loose"))
            val nested = repository.addBook(book("nested", dir = "Soseki"), folderId)

            read(nested, at = 1)
            read(loose, at = 2)
            assertEquals("loose", lastRead()?.title)

            read(nested, at = 3)
            assertEquals("nested", lastRead()?.title)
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
