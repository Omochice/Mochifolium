package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.Book
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Stores a cover image file for each book on the shelf.
 *
 * The shelf shows these files so that it never has to open a book.
 *
 * @param isReady tells whether the book can be opened without waiting for its file.
 * @param draw stores the cover of the book and returns the path of the file, or null when the book
 *   has none or cannot be opened.
 */
class CoverCache(
    private val store: ShelfStore,
    private val isReady: suspend (Book) -> Boolean = { true },
    private val draw: suspend (Book) -> String?,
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
        store
            .findShownBooksWithoutCover()
            .filter { it.id !in failedBookIds && isReady(it) }
            .forEach { book ->
                val path = draw(book)
                if (path == null) failedBookIds += book.id else store.saveCoverPath(book.id, path)
            }
    }
}
