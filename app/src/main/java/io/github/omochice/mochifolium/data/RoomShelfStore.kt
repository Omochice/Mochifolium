package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.shelf.AddedFolder
import io.github.omochice.mochifolium.shelf.KeptBook
import io.github.omochice.mochifolium.shelf.ShelfStore

/** Keeps the folders and books of the shelf in the database. */
class RoomShelfStore(private val books: BookDao, private val shelf: ShelfDao) : ShelfStore {
    override suspend fun addFolder(
        uri: String,
        name: String,
        sourceType: BookSourceType,
        addedAt: Long,
    ): Long {
        val id =
            shelf.insertFolder(
                FolderEntity(uri = uri, name = name, addedAt = addedAt, sourceType = sourceType)
            )
        return if (id == NOT_INSERTED) checkNotNull(shelf.findFolderByUri(uri)).id else id
    }

    override suspend fun findFolders(): List<AddedFolder> =
        shelf.findFolders().map { it.toAddedFolder() }

    override suspend fun addBook(book: NewBook, folderId: Long?, addedAt: Long): KeptBook {
        val id =
            books.insertBook(
                BookEntity(
                    uri = book.uri,
                    sourceType = book.sourceType,
                    mediaType = book.mediaType,
                    title = book.title,
                    coverPath = book.coverPath,
                    addedAt = addedAt,
                    folderId = folderId,
                    relativeDir = book.relativeDir,
                    revision = book.revision,
                )
            )
        return if (id == NOT_INSERTED) checkNotNull(books.findBookByUri(book.uri)).toKeptBook()
        else KeptBook(id, book.uri, isMissing = false)
    }

    override suspend fun findPickedBooks(): List<KeptBook> =
        books.findPickedBooks().map { it.toKeptBook() }

    override suspend fun findBooksIn(folderId: Long): List<KeptBook> =
        shelf.findBooksInFolder(folderId).map { it.toKeptBook() }

    override suspend fun findShownBooks(): List<Book> = books.findShownBooks().map { it.toBook() }

    override suspend fun findShownBooksWithoutCover(): List<Book> =
        books.findShownBooks().filter { it.coverPath == null }.map { it.toBook() }

    override suspend fun setMissing(bookId: Long, isMissing: Boolean) =
        books.updateMissing(bookId, isMissing)

    override suspend fun updateFound(bookId: Long, book: NewBook) =
        shelf.updateFoundBook(
            bookId,
            relativeDir = book.relativeDir,
            title = book.title,
            mediaType = book.mediaType,
            revision = book.revision,
        )

    override suspend fun saveCoverPath(bookId: Long, coverPath: String) =
        books.updateCoverPath(bookId, coverPath)
}
