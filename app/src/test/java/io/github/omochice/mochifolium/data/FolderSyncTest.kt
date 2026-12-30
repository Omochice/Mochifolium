package io.github.omochice.mochifolium.data

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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
    private val folderSync = FolderSync(shelf, SafFolderScanner(context.contentResolver))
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
