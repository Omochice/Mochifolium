package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook

/**
 * A folder whose books, including those in subfolders, are kept on the shelf.
 *
 * @param uri understood only by the storage that holds the folder.
 */
data class AddedFolder(
    val id: Long,
    val uri: String,
    val name: String,
    val sourceType: BookSourceType,
)

/**
 * A book the shelf keeps, whether it is shown or not.
 *
 * @param isMissing whether the book is hidden because its file was not found.
 */
data class KeptBook(val id: Long, val uri: String, val isMissing: Boolean)

/** Keeps the folders and books of the shelf. */
interface ShelfStore {
    /**
     * @param addedAt in epoch milliseconds.
     * @return the id of the folder, which is the former one when its URI is already kept.
     */
    suspend fun addFolder(
        uri: String,
        name: String,
        sourceType: BookSourceType,
        addedAt: Long,
    ): Long

    /** @return the folders on the shelf. */
    suspend fun findFolders(): List<AddedFolder>

    /**
     * @param folderId the folder the book was found in, or null when it was picked on its own.
     * @param addedAt in epoch milliseconds.
     * @return the book as it is kept now, which is the former one when its URI is already kept.
     */
    suspend fun addBook(book: NewBook, folderId: Long?, addedAt: Long): KeptBook

    /** @return the books that were picked on their own, hidden ones included. */
    suspend fun findPickedBooks(): List<KeptBook>

    /** @return the books that were found in the folder, hidden ones included. */
    suspend fun findBooksIn(folderId: Long): List<KeptBook>

    /** @return the books that are not hidden. */
    suspend fun findShownBooks(): List<Book>

    /** @return the books that are not hidden and have no cover stored yet. */
    suspend fun findShownBooksWithoutCover(): List<Book>

    /** Hides the book, or shows it again. */
    suspend fun setMissing(bookId: Long, isMissing: Boolean)

    /** Takes over the details that a file can change, and shows the book. */
    suspend fun updateFound(
        bookId: Long,
        relativeDir: String,
        title: String,
        mediaType: String,
        revision: String?,
    )

    /** Records where the cover image of the book is stored. */
    suspend fun saveCoverPath(bookId: Long, coverPath: String)
}
