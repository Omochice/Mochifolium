package io.github.omochice.mochifolium.reader

import io.github.omochice.mochifolium.book.Book

/** Keeps how far each book has been read. */
interface ReaderStore {
    /** @return the book, or null when it is not on the shelf. */
    suspend fun findBook(bookId: Long): Book?

    /**
     * Replaces the position kept for the book.
     *
     * @param readAt in epoch milliseconds.
     */
    suspend fun savePosition(bookId: Long, position: KeptPosition, readAt: Long)

    /** @return the last position, or null when the book has never been read. */
    suspend fun findPosition(bookId: Long): KeptPosition?
}

/**
 * How far a book has been read, in the form that is kept.
 *
 * @property place written and understood only by the code that shows the book.
 * @property totalProgression from 0.0 to 1.0, or null when it is not known.
 */
data class KeptPosition(val place: String, val totalProgression: Double?)
