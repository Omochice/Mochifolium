package io.github.omochice.mochifolium.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator

/**
 * Details of a book about to be added to the shelf.
 *
 * @param relativeDir path from the folder it was found in, separated by `/`; empty otherwise.
 * @param revision changes whenever the content of the file does; null when unknown.
 */
data class NewBook(
    val uri: String,
    val sourceType: BookSourceType,
    val mediaType: String,
    val title: String,
    val coverPath: String? = null,
    val relativeDir: String = "",
    val revision: String? = null,
)

/**
 * Books and their reading positions.
 *
 * @param clock returns the current time in epoch milliseconds.
 */
class BookRepository(
    private val dao: BookDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /**
     * @param folderId the folder the book was found in, or null when it was picked on its own.
     * @return the id of the added book, or of the stored one with the same URI.
     */
    suspend fun addBook(book: NewBook, folderId: Long? = null): Long {
        val id =
            dao.insertBook(
                BookEntity(
                    uri = book.uri,
                    sourceType = book.sourceType,
                    mediaType = book.mediaType,
                    title = book.title,
                    coverPath = book.coverPath,
                    addedAt = clock(),
                    folderId = folderId,
                    relativeDir = book.relativeDir,
                    revision = book.revision,
                )
            )
        if (id != NOT_INSERTED) return id
        val stored = checkNotNull(dao.findBookByUri(book.uri))
        if (stored.isMissing) dao.updateMissing(stored.id, false)
        return stored.id
    }

    /**
     * Hides the books picked on their own whose file is gone, and shows those whose file is back.
     *
     * @param exists tells whether the document at a URI can still be found.
     */
    suspend fun syncPickedBooks(exists: suspend (String) -> Boolean) =
        dao.findPickedBooks().forEach { book ->
            val isMissing = !exists(book.uri)
            if (isMissing != book.isMissing) dao.updateMissing(book.id, isMissing)
        }

    /** Removes the book and its reading progress. */
    suspend fun removeBook(bookId: Long) = dao.deleteBook(bookId)

    /** @return the book, or null when it is not on the shelf. */
    suspend fun findBook(bookId: Long): BookEntity? = dao.findBook(bookId)

    /** @return every book that is shown on the shelf. */
    suspend fun findShownBooks(): List<BookEntity> = dao.findShownBooks()

    /** @return the books whose cover has not been stored yet. */
    suspend fun findBooksWithoutCover(): List<BookEntity> =
        findShownBooks().filter { it.coverPath == null }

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

    /** The book read most recently, or null when no book has been read. */
    fun observeLastRead(): Flow<ShelfItem?> = dao.observeLastRead()
}

/** What Room returns from an insert that the IGNORE conflict strategy skipped. */
internal const val NOT_INSERTED = -1L
