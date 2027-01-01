package io.github.omochice.mochifolium.shelf

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.SafStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolderSyncTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    private val shelf = ShelfRepository(database.shelfDao(), BookRepository(database.bookDao()))
    private val folderSync = FolderSync(shelf, BookFiles { SafStorage(context.contentResolver) })
    private var answer: () -> Cursor? = { null }

    @Before
    fun setUp() {
        FakeStorage(onQuery = { answer() }).install(context, AUTHORITY)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `an added folder shows the books found in it`() = runTest {
        answer = { documents("vol1") }

        folderSync.add(TREE_URI, "Comics")

        assertEquals(listOf("vol1"), shownInFolder())
    }

    @Test
    fun `a later scan shows new books and hides those that are gone`() = runTest {
        answer = { documents("vol1") }
        folderSync.add(TREE_URI, "Comics")

        answer = { documents("vol2") }
        folderSync.syncAll()

        assertEquals(listOf("vol2"), shownInFolder())
    }

    @Test
    fun `a folder that cannot be read keeps its books`() = runTest {
        answer = { documents("vol1") }
        folderSync.add(TREE_URI, "Comics")

        answer = { null }
        folderSync.syncAll()

        assertEquals(listOf("vol1"), shownInFolder())
    }

    @Test
    fun `each folder is scanned by its own storage, the device first`() = runTest {
        val scanned = mutableListOf<BookSourceType>()
        val folderSync =
            FolderSync(shelf, BookFiles { type -> RecordingStorage { scanned += type } })
        folderSync.add("smb://1/books", "Books", BookSourceType.SMB)
        folderSync.add("content://tree/comics", "Comics", BookSourceType.LOCAL_SAF)
        scanned.clear()

        folderSync.syncAll()

        assertEquals(listOf(BookSourceType.LOCAL_SAF, BookSourceType.SMB), scanned)
    }

    @Test
    fun `adding a folder tells whether it could be read`() = runTest {
        answer = { null }
        assertFalse(folderSync.add(TREE_URI, "Comics"))

        answer = { documents("vol1") }
        assertTrue(folderSync.add(TREE_URI, "Comics"))
    }

    private suspend fun shownInFolder(): List<String> {
        val folder = shelf.observeShelf(ShelfLocation.Root).first().folders.single()
        return shelf.observeShelf(folder.location).first().books.map { it.title }
    }

    private fun documents(vararg titles: String) =
        MatrixCursor(
                arrayOf(
                    Document.COLUMN_DOCUMENT_ID,
                    Document.COLUMN_DISPLAY_NAME,
                    Document.COLUMN_MIME_TYPE,
                )
            )
            .apply { titles.forEach { addRow(arrayOf(it, "$it.pdf", "application/pdf")) } }

    private companion object {
        const val AUTHORITY = "storage.fake"
        val TREE_URI = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "comics").toString()
    }
}

private class RecordingStorage(private val onScan: () -> Unit) : BookStorage {
    override suspend fun scan(folderUri: String): List<NewBook> {
        onScan()
        return emptyList()
    }

    override suspend fun isReady(book: Book): Boolean = true

    override suspend fun locate(book: Book, onProgress: (Float) -> Unit): String? = null
}
