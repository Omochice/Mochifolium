package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Forgets the folders and books with the test. */
internal class MemoryShelfStore : ShelfStore {
    private val folders = mutableListOf<AddedFolder>()
    private val rows = mutableListOf<Row>()

    override suspend fun addFolder(
        uri: String,
        name: String,
        sourceType: BookSourceType,
        addedAt: Long,
    ): Long {
        folders
            .find { it.uri == uri }
            ?.let {
                return it.id
            }
        return AddedFolder(folders.size + 1L, uri, name, sourceType).also(folders::add).id
    }

    override suspend fun findFolders(): List<AddedFolder> = folders.toList()

    override suspend fun addBook(book: NewBook, folderId: Long?, addedAt: Long): KeptBook {
        val row =
            rows.find { it.book.uri == book.uri }
                ?: Row(
                        Book(
                            id = rows.size + 1L,
                            uri = book.uri,
                            sourceType = book.sourceType,
                            mediaType = book.mediaType,
                            title = book.title,
                            revision = book.revision,
                        ),
                        folderId,
                        book.coverPath,
                    )
                    .also(rows::add)
        return row.toKeptBook()
    }

    override suspend fun findPickedBooks(): List<KeptBook> =
        rows.filter { it.folderId == null }.map { it.toKeptBook() }

    override suspend fun findBooksIn(folderId: Long): List<KeptBook> =
        rows.filter { it.folderId == folderId }.map { it.toKeptBook() }

    override suspend fun findShownBooks(): List<Book> =
        rows.filterNot { it.isMissing }.map { it.book }

    override suspend fun findShownBooksWithoutCover(): List<Book> =
        rows.filter { !it.isMissing && it.coverPath == null }.map { it.book }

    override suspend fun setMissing(bookId: Long, isMissing: Boolean) {
        row(bookId).isMissing = isMissing
    }

    override suspend fun updateFound(
        bookId: Long,
        relativeDir: String,
        title: String,
        mediaType: String,
        revision: String?,
    ) {
        val row = row(bookId)
        row.book = row.book.copy(title = title, mediaType = mediaType, revision = revision)
        row.isMissing = false
    }

    override suspend fun saveCoverPath(bookId: Long, coverPath: String) {
        row(bookId).coverPath = coverPath
    }

    /** @return where the cover of the book is stored, or null when it has none yet. */
    fun coverPathOf(bookId: Long): String? = row(bookId).coverPath

    private fun row(bookId: Long) = rows.single { it.book.id == bookId }

    private class Row(
        var book: Book,
        val folderId: Long?,
        var coverPath: String?,
        var isMissing: Boolean = false,
    ) {
        fun toKeptBook() = KeptBook(book.id, book.uri, isMissing)
    }
}

/** Shows nothing at any place, for rules that do not depend on what is shown. */
internal object NoContents : ShelfContents {
    override fun observeFolders(): Flow<List<AddedFolder>> = flowOf(emptyList())

    override fun observeFolder(folderId: Long): Flow<AddedFolder?> = flowOf(null)

    override fun observeDirs(folderId: Long): Flow<List<String>> = flowOf(emptyList())

    override fun observePickedBooks(): Flow<List<ShelfItem>> = flowOf(emptyList())

    override fun observeBooksIn(folderId: Long, relativeDir: String): Flow<List<ShelfItem>> =
        flowOf(emptyList())

    override fun observeLastRead(): Flow<ShelfItem?> = flowOf(null)
}
