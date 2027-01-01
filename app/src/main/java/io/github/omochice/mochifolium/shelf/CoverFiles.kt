package io.github.omochice.mochifolium.shelf

import android.graphics.Bitmap
import io.github.omochice.mochifolium.book.Book
import java.io.File

/**
 * Writes the covers of books as image files.
 *
 * @param directory where the files are written.
 * @param render returns the cover of the book, or null when it has none or cannot be opened.
 */
class CoverFiles(private val directory: File, private val render: suspend (Book) -> Bitmap?) {
    /** @return the path of the file with the cover, or null when the book has none to show. */
    suspend fun draw(book: Book): String? = render(book)?.let { write(book.id, it).path }

    private fun write(bookId: Long, cover: Bitmap): File {
        directory.mkdirs()
        val file = File(directory, "$bookId.jpg")
        file.outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        return file
    }

    private companion object {
        const val JPEG_QUALITY = 85
    }
}
