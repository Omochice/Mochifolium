package io.github.omochice.mochifolium.shelf

import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.RoomShelfStore
import io.github.omochice.mochifolium.data.shelf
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
    private lateinit var store: RoomShelfStore
    private lateinit var shelf: ShelfRepository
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
        store = RoomShelfStore(database.bookDao(), database.shelfDao())
        shelf = database.shelf()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a book without a cover gets one stored as a file`() = runTest {
        val bookId = shelf.addBook(sampleBook())

        cacheRendering { sampleBitmap() }.fillMissing()

        val coverPath = coverPathOf(bookId)
        assertTrue(File(checkNotNull(coverPath)).isFile)
    }

    @Test
    fun `a book that already has a cover is not rendered again`() = runTest {
        shelf.addBook(sampleBook())
        val cache = cacheRendering { sampleBitmap() }

        cache.fillMissing()
        cache.fillMissing()

        assertEquals(1, rendered.size)
    }

    @Test
    fun `a book whose cover cannot be rendered is tried only once`() = runTest {
        val bookId = shelf.addBook(sampleBook())
        val cache = cacheRendering { null }

        cache.fillMissing()
        cache.fillMissing()

        assertNull(coverPathOf(bookId))
        assertEquals(1, rendered.size)
    }

    @Test
    fun `a book that is not ready is left alone until it is`() = runTest {
        val bookId = shelf.addBook(sampleBook())
        var isReady = false
        val cache = CoverCache(store, { isReady }, filesRendering { sampleBitmap() }::draw)

        cache.fillMissing()
        assertNull(coverPathOf(bookId))

        isReady = true
        cache.fillMissing()
        assertNotNull(coverPathOf(bookId))
    }

    private fun cacheRendering(render: () -> Bitmap?) =
        CoverCache(store, draw = filesRendering(render)::draw)

    private fun filesRendering(render: () -> Bitmap?) =
        CoverFiles(folder.root) { book: Book ->
            rendered += book.id
            render()
        }

    private suspend fun coverPathOf(bookId: Long): String? =
        shelf.observeShelf().first().books.single { it.id == bookId }.coverPath

    private fun sampleBook() =
        NewBook(
            uri = "content://example/book.epub",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/epub+zip",
            title = "Book",
        )

    private fun sampleBitmap(): Bitmap = Bitmap.createBitmap(4, 6, Bitmap.Config.ARGB_8888)
}
