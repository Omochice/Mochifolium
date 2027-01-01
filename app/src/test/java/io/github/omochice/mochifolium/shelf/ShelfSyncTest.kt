package io.github.omochice.mochifolium.shelf

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.RoomShelfStore
import io.github.omochice.mochifolium.data.shelf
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
class ShelfSyncTest {
    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    private val inFolder = mutableListOf<String>()
    private val deleted = mutableSetOf<String>()
    private val drawn = mutableListOf<String>()
    private val shelf = database.shelf()
    private val sync =
        ShelfSync(
            shelf,
            FolderSync(shelf, BookFiles { ListedFiles(inFolder) }),
            CoverCache(RoomShelfStore(database.bookDao(), database.shelfDao())) { book ->
                drawn += book.title
                "${book.id}.jpg"
            },
            exists = { it !in deleted },
        )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a book put into a folder while the app was closed gets a cover at once`() = runTest {
        sync.addFolder("content://tree/comics", "Comics")
        inFolder += "vol1"

        sync.catchUp()

        assertEquals(listOf("vol1"), drawn)
    }

    @Test
    fun `no cover is drawn for a book deleted while the app was closed`() = runTest {
        shelf.addBook(bookAt("gone"))
        deleted += "gone"

        sync.catchUp()

        assertEquals(emptyList<String>(), drawn)
        assertEquals(emptyList<ShelfItem>(), shelf.observeShelf().first().books)
    }

    @Test
    fun `an added book and the books of an added folder get their covers`() = runTest {
        inFolder += "vol1"

        sync.addBook(bookAt("picked"))
        sync.addFolder("content://tree/comics", "Comics")

        assertEquals(listOf("picked", "vol1"), drawn)
    }
}

/** Has the same files in every folder. */
private class ListedFiles(private val uris: List<String>) : BookStorage {
    override suspend fun scan(folderUri: String): List<NewBook> = uris.map(::bookAt)

    override suspend fun isReady(book: Book): Boolean = true

    override suspend fun locate(book: Book, onProgress: (Float) -> Unit): String = book.uri
}

private fun bookAt(uri: String) =
    NewBook(
        uri = uri,
        sourceType = BookSourceType.LOCAL_SAF,
        mediaType = "application/pdf",
        title = uri,
    )
