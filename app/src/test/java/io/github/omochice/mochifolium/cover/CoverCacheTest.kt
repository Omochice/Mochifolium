package io.github.omochice.mochifolium.cover

import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.shelf.ShelfRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoverCacheTest {
    @get:Rule val folder = TemporaryFolder()

    private lateinit var database: AppDatabase
    private lateinit var repository: BookRepository
    private val rendered = mutableListOf<Long>()

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        repository = BookRepository(database.bookDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a book without a cover gets one stored as a file`() = runTest {
        val bookId = repository.addBook(sampleBook())

        cacheRendering { sampleBitmap() }.fillMissing()

        val coverPath = coverPathOf(bookId)
        assertTrue(File(checkNotNull(coverPath)).isFile)
    }

    @Test
    fun `a book that already has a cover is not rendered again`() = runTest {
        repository.addBook(sampleBook())
        val cache = cacheRendering { sampleBitmap() }

        cache.fillMissing()
        cache.fillMissing()

        assertEquals(1, rendered.size)
    }

    @Test
    fun `a book whose cover cannot be rendered is tried only once`() = runTest {
        val bookId = repository.addBook(sampleBook())
        val cache = cacheRendering { null }

        cache.fillMissing()
        cache.fillMissing()

        assertNull(coverPathOf(bookId))
        assertEquals(1, rendered.size)
    }

    @Test
    fun `a book that is not ready is left alone until it is`() = runTest {
        val bookId = repository.addBook(sampleBook())
        var isReady = false
        val cache = CoverCache(folder.root, repository, { isReady }) { sampleBitmap() }

        cache.fillMissing()
        assertNull(coverPathOf(bookId))

        isReady = true
        cache.fillMissing()
        assertNotNull(coverPathOf(bookId))
    }

    private fun cacheRendering(render: () -> Bitmap?) =
        CoverCache(folder.root, repository) { book: Book ->
            rendered += book.id
            render()
        }

    private suspend fun coverPathOf(bookId: Long): String? =
        ShelfRepository(database.shelfDao(), repository)
            .observeShelf()
            .first()
            .books
            .single { it.id == bookId }
            .coverPath

    private fun sampleBook() =
        NewBook(
            uri = "content://example/book.epub",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/epub+zip",
            title = "Book",
        )

    private fun sampleBitmap(): Bitmap = Bitmap.createBitmap(4, 6, Bitmap.Config.ARGB_8888)
}
