package io.github.omochice.mochifolium.reader

import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.util.Size
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.SafStorage
import java.io.FileNotFoundException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BookSourceTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `a book whose file is gone has no cover`() = runTest {
        assertNull(coverFrom(FakeStorage(onOpen = { throw FileNotFoundException("No such file") })))
    }

    @Test
    fun `a book that may no longer be read has no cover`() = runTest {
        assertNull(coverFrom(FakeStorage(onOpen = { throw SecurityException("Revoked") })))
    }

    @Test
    fun `a book deleted from its folder has no cover`() = runTest {
        assertNull(
            coverFrom(FakeStorage(onOpen = { throw IllegalArgumentException("Not a child") }))
        )
    }

    @Test
    fun `a book deleted after its format was recognized has no cover`() = runTest {
        val pdf = folder.newFile().apply { writeText("%PDF-1.4") }
        var opened = 0
        val storage =
            FakeStorage(
                onOpen = {
                    require(opened++ == 0) { "Not a child" }
                    ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)
                }
            )

        assertNull(coverFrom(storage))
        assertEquals(2, opened)
    }

    @Test
    fun `the log tells why a file cannot be read`() = runTest {
        val cutOff = epub().let { it.copyOf(it.size - 1) }

        assertNull(sourceOn(storageOf(cutOff)).open(storedBook("book.epub", EPUB)))

        val log = ShadowLog.getLogsForTag("BookSource").single().msg
        assertTrue(log, "NotRecognized" in log)
    }

    @Test
    fun `a book written as ZIP64 can be read`() = runTest {
        val book = sourceOn(storageOf(epub())).open(storedBook("book.epub", EPUB))

        val chapter = book?.readingOrder?.single()?.let { book.get(it) }?.read()?.getOrNull()
        assertEquals(CHAPTER, chapter?.decodeToString())
    }

    private fun epub(): ByteArray =
        zip64FileOf(
            mapOf(
                "mimetype" to EPUB,
                "META-INF/container.xml" to CONTAINER,
                "book.opf" to PACKAGE,
                "chapter.xhtml" to CHAPTER,
            )
        )

    private fun storageOf(content: ByteArray): FakeStorage {
        val file = folder.newFile().apply { writeBytes(content) }
        return FakeStorage(
            onOpen = { ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) }
        )
    }

    private suspend fun coverFrom(storage: FakeStorage): Bitmap? =
        sourceOn(storage).cover(storedBook("book.pdf", "application/pdf"), Size(480, 720))

    private fun sourceOn(storage: FakeStorage): BookSource {
        val context = ApplicationProvider.getApplicationContext<Context>()
        storage.install(context, AUTHORITY)
        return BookSource(context, BookFiles { SafStorage(context.contentResolver) })
    }

    private fun storedBook(name: String, mediaType: String) =
        Book(
            id = 1,
            uri = "content://$AUTHORITY/$name",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = mediaType,
            title = "book",
            revision = null,
        )

    private companion object {
        const val AUTHORITY = "storage.fake"
        const val EPUB = "application/epub+zip"
        const val CONTAINER =
            """<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
              <rootfiles>
                <rootfile full-path="book.opf" media-type="application/oebps-package+xml"/>
              </rootfiles>
            </container>"""
        const val PACKAGE =
            """<package version="3.0" unique-identifier="id" xmlns="http://www.idpf.org/2007/opf">
              <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                <dc:identifier id="id">moss</dc:identifier>
                <dc:title>Moss</dc:title>
                <dc:language>en</dc:language>
              </metadata>
              <manifest>
                <item id="chapter" href="chapter.xhtml" media-type="application/xhtml+xml"/>
              </manifest>
              <spine><itemref idref="chapter"/></spine>
            </package>"""
        const val CHAPTER =
            """<html xmlns="http://www.w3.org/1999/xhtml">
              <head><title>Moss</title></head>
              <body><p>Moss grows on stones.</p></body>
            </html>"""
    }
}
