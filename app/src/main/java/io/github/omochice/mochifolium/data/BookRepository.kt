package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.Book
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator

/**
 * Books and their reading positions.
 *
 * @param clock returns the current time in epoch milliseconds.
 */
class BookRepository(
    private val dao: BookDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** Removes the book and its reading progress. */
    suspend fun removeBook(bookId: Long) = dao.deleteBook(bookId)

    /** @return the book, or null when it is not on the shelf. */
    suspend fun findBook(bookId: Long): Book? = dao.findBook(bookId)?.toBook()

    /** Records [locator] as the last reading position of the book. */
    suspend fun saveProgress(bookId: Long, locator: Locator) =
        dao.upsertProgress(
            ReadingProgressEntity(
                bookId = bookId,
                locatorJson = locator.toJSON().toString(),
                totalProgression = locator.locations.totalProgression,
                updatedAt = clock(),
            )
        )

    /** @return the last reading position, or null when the book has never been read. */
    suspend fun loadLocator(bookId: Long): Locator? =
        dao.findProgress(bookId)?.let { Locator.fromJSON(JSONObject(it.locatorJson)) }
}
