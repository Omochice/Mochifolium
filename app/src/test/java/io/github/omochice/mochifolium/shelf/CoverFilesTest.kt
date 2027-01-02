package io.github.omochice.mochifolium.shelf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoverFilesTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `the cover of a book is written to a file that can be shown`() = runTest {
        val files = CoverFiles(File(folder.root, "covers")) { sampleBitmap() }

        val path = checkNotNull(files.draw(sampleBook()))

        assertEquals(4, BitmapFactory.decodeFile(path).width)
    }

    @Test
    fun `no file is written for a book without a cover`() = runTest {
        val directory = File(folder.root, "covers")

        assertNull(CoverFiles(directory) { null }.draw(sampleBook()))
        assertNull(directory.list())
    }

    private fun sampleBook() =
        Book(
            id = 1,
            uri = "content://example/book.epub",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/epub+zip",
            title = "Book",
            revision = null,
        )

    private fun sampleBitmap(): Bitmap = Bitmap.createBitmap(4, 6, Bitmap.Config.ARGB_8888)
}
