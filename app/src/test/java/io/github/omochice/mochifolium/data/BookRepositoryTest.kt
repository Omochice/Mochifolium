package io.github.omochice.mochifolium.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.shelf.ShelfRepository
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
class BookRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: BookRepository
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
        repository = BookRepository(database.bookDao(), clock = { now })
        shelf = ShelfRepository(database.shelfDao(), repository, clock = { now })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `saved locator is restored with the same position`() = runTest {
        val bookId = repository.addBook(sampleBook())
        val locator = sampleLocator(progression = 0.25, totalProgression = 0.4)

        repository.saveProgress(bookId, locator)

        assertEquals(locator, repository.loadLocator(bookId))
    }

    @Test
    fun `saving progress again keeps only the latest locator`() = runTest {
        val bookId = repository.addBook(sampleBook())

        repository.saveProgress(bookId, sampleLocator(progression = 0.1, totalProgression = 0.1))
        val latest = sampleLocator(progression = 0.9, totalProgression = 0.8)
        repository.saveProgress(bookId, latest)

        assertEquals(latest, repository.loadLocator(bookId))
    }

    @Test
    fun `a book never opened has no locator`() = runTest {
        val bookId = repository.addBook(sampleBook())

        assertNull(repository.loadLocator(bookId))
    }

    @Test
    fun `removing a book also removes its progress`() = runTest {
        val bookId = repository.addBook(sampleBook())
        repository.saveProgress(bookId, sampleLocator(progression = 0.5, totalProgression = 0.5))

        repository.removeBook(bookId)

        assertNull(repository.loadLocator(bookId))
    }

    @Test
    fun `shelf lists books with their total progression, newest first`() = runTest {
        now = 1_000L
        val older = repository.addBook(sampleBook(title = "Older"))
        now = 2_000L
        val newer = repository.addBook(sampleBook(title = "Newer"))
        repository.saveProgress(older, sampleLocator(progression = 0.3, totalProgression = 0.6))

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

    private fun sampleLocator(progression: Double, totalProgression: Double) =
        Locator(
            href = Url("chapter1.xhtml")!!,
            mediaType = MediaType.XHTML,
            locations =
                Locator.Locations(
                    progression = progression,
                    totalProgression = totalProgression,
                    position = 3,
                ),
        )
}
