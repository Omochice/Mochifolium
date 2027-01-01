package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.FolderEntity
import io.github.omochice.mochifolium.data.NOT_INSERTED
import io.github.omochice.mochifolium.data.ShelfDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/**
 * Added folders, and what the shelf shows at each place.
 *
 * @param isReady tells whether a book can be opened without waiting for its file.
 * @param clock returns the current time in epoch milliseconds.
 */
class ShelfRepository(
    private val dao: ShelfDao,
    private val books: BookRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val isReady: suspend (Book) -> Boolean = { true },
) {
    // Kept in memory, because a copy can be gone after the backup of the device was restored.
    private val unreadyBookIds = MutableStateFlow(emptySet<Long>())

    /** Finds out again which books are ready; the shelf shows the former answer until then. */
    suspend fun refreshReadiness() {
        unreadyBookIds.value =
            books.findShownBooks().filterNot { isReady(it) }.mapTo(mutableSetOf()) { it.id }
    }

    /**
     * Keeps the folder on the shelf.
     *
     * @return the id of the added folder, or of the stored one with the same URI.
     */
    suspend fun addFolder(
        uri: String,
        name: String,
        sourceType: BookSourceType = BookSourceType.LOCAL_SAF,
    ): Long {
        val id =
            dao.insertFolder(
                FolderEntity(uri = uri, name = name, addedAt = clock(), sourceType = sourceType)
            )
        return if (id == NOT_INSERTED) checkNotNull(dao.findFolderByUri(uri)).id else id
    }

    /** @return the folders on the shelf. */
    suspend fun findFolders(): List<FolderEntity> = dao.findFolders()

    /**
     * Makes the books of the folder match the result of a complete scan.
     *
     * Books no longer found are hidden rather than removed, so their reading positions return with
     * the file.
     *
     * @param found every supported file under the folder.
     */
    suspend fun syncFolder(folderId: Long, found: List<NewBook>) {
        val stored = dao.findBooksInFolder(folderId).associateBy { it.uri }
        found.forEach { book ->
            val current = stored[book.uri]
            if (current == null) {
                books.addBook(book, folderId)
            } else {
                dao.updateFoundBook(current.id, book.relativeDir, book.title, book.revision)
            }
        }
        val foundUris = found.mapTo(mutableSetOf()) { it.uri }
        stored.values
            .filter { !it.isMissing && it.uri !in foundUris }
            .forEach { dao.markMissing(it.id) }
    }

    /**
     * What the shelf shows at [location].
     *
     * At the top, books are listed newest first; inside a folder, by title.
     */
    fun observeShelf(location: ShelfLocation = ShelfLocation.Root): Flow<Shelf> =
        combine(observeStored(location), unreadyBookIds) { shelf, unready ->
            shelf.copy(unreadyBookIds = unready)
        }

    private fun observeStored(location: ShelfLocation): Flow<Shelf> =
        when (location) {
            ShelfLocation.Root ->
                combine(dao.observeFolders(), dao.observeLooseBooks()) { folders, books ->
                    Shelf(
                        title = null,
                        folders =
                            folders.map { ShelfFolder(it.name, ShelfLocation.InFolder(it.id)) },
                        books = books,
                    )
                }
            is ShelfLocation.InFolder -> observeFolderShelf(location)
        }

    private fun observeFolderShelf(location: ShelfLocation.InFolder): Flow<Shelf> =
        combine(
            dao.observeFolder(location.folderId),
            dao.observeDirs(location.folderId),
            dao.observeBooksInDir(location.folderId, location.relativeDir),
        ) { folder, dirs, books ->
            Shelf(
                title =
                    listOfNotNull(folder?.name, location.relativeDir.ifEmpty { null })
                        .joinToString("/"),
                folders =
                    childDirs(dirs, location.relativeDir).map { name ->
                        ShelfFolder(name, location.child(name))
                    },
                books = books,
                name =
                    location.relativeDir.substringAfterLast('/').ifEmpty { folder?.name.orEmpty() },
            )
        }
}
