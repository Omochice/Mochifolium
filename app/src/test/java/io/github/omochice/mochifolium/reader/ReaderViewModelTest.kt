package io.github.omochice.mochifolium.reader

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.book.SafStorage
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.RoomReaderStore
import io.github.omochice.mochifolium.data.shelf
import io.github.omochice.mochifolium.readium.BookSource
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReaderViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            // Not on threads of its own, where a save left over from a test could outlive it.
            .setQueryExecutor { it.run() }
            .build()
    private val store = RoomReaderStore(database.bookDao())
    private val shelf = database.shelf()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
    }

    @Test
    fun `a book opened again after a rotation starts where it was read last`() = runTest {
        val epub = folder.newFile("book.epub").also(::writeEpub)
        FakeStorage(
                onOpen = {
                    ParcelFileDescriptor.open(epub, ParcelFileDescriptor.MODE_READ_ONLY)
                }
            )
            .install(context, AUTHORITY)
        val bookId = shelf.addBook(epubBook())
        store.savePosition(bookId, startOf("chapter1.xhtml").toKeptPosition(), readAt = 1)
        val viewModel = viewModelOf(bookId, SafStorage(context.contentResolver))
        viewModel.open()

        viewModel.onLocatorChanged(startOf("chapter2.xhtml"))

        assertEquals(startOf("chapter2.xhtml"), openedBy(viewModel).initialLocator)
    }

    @Test
    fun `the last position is kept with its time once the screen is left`() = runTest {
        val older = shelf.addBook(epubBook().copy(uri = "older"))
        store.savePosition(older, KeptPosition("{}", 0.5), readAt = NOW - 1)
        val bookId = shelf.addBook(epubBook())
        val viewModel = viewModelOf(bookId, SlowStorage())

        viewModel.onLocatorChanged(startOf("chapter1.xhtml"))
        viewModel.onLocatorChanged(startOf("chapter2.xhtml"))
        viewModel.flushProgress()

        assertEquals(startOf("chapter2.xhtml"), store.findPosition(bookId)?.toLocator())
        assertEquals(bookId, shelf.observeLastRead().first()?.id)
    }

    @Test
    fun `a download goes on and is not started again after a rotation`() = runTest {
        val storage = SlowStorage()
        val viewModel = viewModelReadingFrom(storage)
        val beforeRotation = launch { viewModel.open() }
        storage.started.join()
        beforeRotation.cancel()

        val afterRotation = async { viewModel.open() }
        storage.file.complete(folder.newFile("book.epub").also(::writeEpub))

        assertTrue(afterRotation.await() is OpenedBook)
        assertEquals(1, storage.downloads)
    }

    @Test
    fun `a download is shown until it is over`() = runTest {
        val storage = SlowStorage()
        val viewModel = viewModelReadingFrom(storage)
        assertNull(viewModel.download.value)

        val opening = launch { viewModel.open() }
        val report = storage.started.await()
        assertEquals(Download("book"), viewModel.download.value)
        report(0.5f)
        report(0.25f)
        assertEquals(Download("book", 0.5f), viewModel.download.value)

        storage.file.complete(folder.newFile("book.epub").also(::writeEpub))
        opening.join()
        assertNull(viewModel.download.value)
    }

    @Test
    fun `a book that could not be downloaded is told from a broken one`() = runTest {
        val away = SlowStorage().apply { file.complete(null) }
        val broken = SlowStorage().apply { file.complete(folder.newFile("empty.epub")) }

        assertEquals(OpenFailure.NOT_DOWNLOADED, viewModelReadingFrom(away).open())
        assertEquals(OpenFailure.UNREADABLE, viewModelReadingFrom(broken).open())
    }

    private suspend fun viewModelReadingFrom(storage: BookStorage) =
        viewModelOf(shelf.addBook(epubBook()), storage)

    private fun viewModelOf(bookId: Long, storage: BookStorage): ReaderViewModel {
        val files = BookFiles { storage }
        return ReaderViewModel(
            bookId,
            store,
            files,
            BookSource(context, files),
            clock = { NOW },
            saveDelayMillis = Long.MAX_VALUE,
        )
    }

    private suspend fun openedBy(viewModel: ReaderViewModel) = viewModel.open() as OpenedBook

    private fun epubBook() =
        NewBook(
            uri = "content://$AUTHORITY/book.epub",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/epub+zip",
            title = "book",
        )

    private fun startOf(chapter: String) =
        Locator(
            href = Url(chapter)!!,
            mediaType = MediaType.XHTML,
            locations = Locator.Locations(progression = 0.0),
        )

    private fun writeEpub(file: File) =
        ZipOutputStream(file.outputStream()).use { zip ->
            EPUB_ENTRIES.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }

    private companion object {
        const val AUTHORITY = "storage.fake"
        const val NOW = 1_000L

        val EPUB_ENTRIES =
            mapOf(
                "mimetype" to "application/epub+zip",
                "META-INF/container.xml" to
                    """
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="book.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                    """
                        .trimIndent(),
                "book.opf" to
                    """
                    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="id">book</dc:identifier>
                        <dc:title>book</dc:title>
                        <dc:language>en</dc:language>
                      </metadata>
                      <manifest>
                        <item id="c1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine><itemref idref="c1"/></spine>
                    </package>
                    """
                        .trimIndent(),
                "chapter1.xhtml" to "<html xmlns=\"http://www.w3.org/1999/xhtml\"><body/></html>",
            )
    }
}

/** Has one book, which arrives when the test says so. */
private class SlowStorage : BookStorage {
    /** Completed with what the download reports its progress to. */
    val started = CompletableDeferred<(Float) -> Unit>()

    /** To be completed with the downloaded file, or null for a failed download. */
    val file = CompletableDeferred<File?>()
    var downloads = 0
        private set

    override suspend fun scan(folderUri: String): List<NewBook>? = null

    override suspend fun isReady(book: Book): Boolean = started.isCompleted && file.await() != null

    override suspend fun locate(book: Book, onProgress: (Float) -> Unit): String? {
        downloads++
        started.complete(onProgress)
        return file.await()?.let { Uri.fromFile(it).toString() }
    }
}
