package io.github.omochice.bookreader.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator

/** Details of a book about to be added to the shelf. */
data class NewBook(
    val uri: String,
    val sourceType: BookSourceType,
    val mediaType: String,
    val title: String,
    val coverPath: String? = null,
)

/**
 * The shelf and reading positions.
 *
 * @param clock returns the current time in epoch milliseconds.
 */
class BookRepository(
    private val dao: BookDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** @return the id of the added book. */
    suspend fun addBook(book: NewBook): Long =
        dao.insertBook(
            BookEntity(
                uri = book.uri,
                sourceType = book.sourceType,
                mediaType = book.mediaType,
                title = book.title,
                coverPath = book.coverPath,
                addedAt = clock(),
            )
        )

    /** Removes the book and its reading progress. */
    suspend fun removeBook(bookId: Long) = dao.deleteBook(bookId)

    /** @return the book, or null when it is not on the shelf. */
    suspend fun findBook(bookId: Long): BookEntity? = dao.findBook(bookId)

    /** @return the books whose cover has not been stored yet. */
    suspend fun findBooksWithoutCover(): List<BookEntity> = dao.findBooksWithoutCover()

    /** Records where the cover image of the book is stored. */
    suspend fun saveCoverPath(bookId: Long, coverPath: String) =
        dao.updateCoverPath(bookId, coverPath)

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

    /** Books on the shelf, most recently added first. */
    fun observeShelf(): Flow<List<ShelfItem>> = dao.observeShelf()
}
