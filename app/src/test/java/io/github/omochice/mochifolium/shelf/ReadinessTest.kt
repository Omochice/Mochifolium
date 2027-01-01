package io.github.omochice.mochifolium.shelf

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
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
class ReadinessTest {
    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    private val books = BookRepository(database.bookDao())
    private val downloaded = mutableSetOf<Long>()
    private val shelf =
        ShelfRepository(database.shelfDao(), books) {
            it.sourceType == BookSourceType.LOCAL_SAF || it.id in downloaded
        }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `the shelf tells which books still have to be downloaded`() = runTest {
        books.addBook(book("device", BookSourceType.LOCAL_SAF))
        val remoteId = books.addBook(book("remote", BookSourceType.SMB))

        shelf.refreshReadiness()
        assertEquals(setOf(remoteId), shelf.observeShelf().first().unreadyBookIds)

        downloaded += remoteId
        shelf.refreshReadiness()
        assertEquals(emptySet<Long>(), shelf.observeShelf().first().unreadyBookIds)
    }

    private fun book(title: String, sourceType: BookSourceType) =
        NewBook(
            uri = title,
            sourceType = sourceType,
            mediaType = "application/pdf",
            title = title,
        )
}
