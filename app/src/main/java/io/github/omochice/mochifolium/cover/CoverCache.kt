package io.github.omochice.mochifolium.cover

import android.graphics.Bitmap
import io.github.omochice.mochifolium.data.BookEntity
import io.github.omochice.mochifolium.data.BookRepository
import java.io.File
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Stores a cover image file for each book on the shelf.
 *
 * The shelf shows these files so that it never has to open a book.
 *
 * @param directory where the cover files are written.
 * @param isReady tells whether the book can be opened without waiting for its file.
 * @param render returns the cover of the book, or null when it has none or cannot be opened.
 */
class CoverCache(
    private val directory: File,
    private val repository: BookRepository,
    private val isReady: suspend (BookEntity) -> Boolean = { true },
    private val render: suspend (BookEntity) -> Bitmap?,
) {
    private val mutex = Mutex()

    // Kept in memory rather than in the database, so a book that failed is retried on next launch.
    // The file may have been unreachable only for a while, as with a NAS that was asleep.
    private val failedBookIds = mutableSetOf<Long>()

    /**
     * Stores the covers of the books that do not have one yet.
     *
     * Books that are not ready are left out, or this would download the whole library.
     */
    suspend fun fillMissing() = mutex.withLock {
        repository
            .findBooksWithoutCover()
            .filter { it.id !in failedBookIds && isReady(it) }
            .forEach { book ->
                val cover = render(book)
                if (cover == null) {
                    failedBookIds += book.id
                } else {
                    repository.saveCoverPath(book.id, write(book.id, cover).path)
                }
            }
    }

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
