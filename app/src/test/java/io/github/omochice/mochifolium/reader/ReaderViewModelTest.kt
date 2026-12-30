package io.github.omochice.mochifolium.reader

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.BookSourceType
import io.github.omochice.mochifolium.data.NewBook
import io.github.omochice.mochifolium.data.SafStorage
import io.github.omochice.mochifolium.readium.BookSource
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReaderViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    private val repository = BookRepository(database.bookDao())

    @After
    fun tearDown() {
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
        val bookId = repository.addBook(epubBook())
        repository.saveProgress(bookId, startOf("chapter1.xhtml"))
        val viewModel =
            ReaderViewModel(
                bookId,
                repository,
                BookSource(context) { SafStorage(context.contentResolver) },
            )
        viewModel.open()

        viewModel.onLocatorChanged(startOf("chapter2.xhtml"))

        assertEquals(startOf("chapter2.xhtml"), viewModel.open()?.initialLocator)
    }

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
