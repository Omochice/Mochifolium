package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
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
    private val store: ShelfStore,
    private val contents: ShelfContents,
    private val clock: () -> Long = System::currentTimeMillis,
    private val isReady: suspend (Book) -> Boolean = { true },
) {
    // Kept in memory, because a copy can be gone after the backup of the device was restored.
    private val unreadyBookIds = MutableStateFlow(emptySet<Long>())

    /** Finds out again which books are ready; the shelf shows the former answer until then. */
    suspend fun refreshReadiness() {
        unreadyBookIds.value =
            store.findShownBooks().filterNot { isReady(it) }.mapTo(mutableSetOf()) { it.id }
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
    ): Long = store.addFolder(uri, name, sourceType, addedAt = clock())

    /** @return the folders on the shelf. */
    suspend fun findFolders(): List<AddedFolder> = store.findFolders()

    /**
     * @param folderId the folder the book was found in, or null when it was picked on its own.
     * @return the id of the added book, or of the stored one with the same URI.
     */
    suspend fun addBook(book: NewBook, folderId: Long? = null): Long {
        val kept = store.addBook(book, folderId, addedAt = clock())
        if (kept.isMissing) store.setMissing(kept.id, false)
        return kept.id
    }

    /**
     * Hides the books picked on their own whose file is gone, and shows those whose file is back.
     *
     * @param exists tells whether the document at a URI can still be found.
     */
    suspend fun syncPickedBooks(exists: suspend (String) -> Boolean) =
        store.findPickedBooks().forEach { book ->
            val isMissing = !exists(book.uri)
            if (isMissing != book.isMissing) store.setMissing(book.id, isMissing)
        }

    /**
     * Makes the books of the folder match the result of a complete scan.
     *
     * Books no longer found are hidden rather than removed, so their reading positions return with
     * the file.
     *
     * @param found every supported file under the folder.
     */
    suspend fun syncFolder(folderId: Long, found: List<NewBook>) {
        val stored = store.findBooksIn(folderId).associateBy { it.uri }
        found.forEach { book ->
            val current = stored[book.uri]
            if (current == null) {
                addBook(book, folderId)
            } else {
                store.updateFound(
                    current.id,
                    book.relativeDir,
                    book.title,
                    book.mediaType,
                    book.revision,
                )
            }
        }
        val foundUris = found.mapTo(mutableSetOf()) { it.uri }
        stored.values
            .filter { !it.isMissing && it.uri !in foundUris }
            .forEach { store.setMissing(it.id, true) }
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

    /** The book read most recently, or null when no book has been read. */
    fun observeLastRead(): Flow<ShelfItem?> = contents.observeLastRead()

    private fun observeStored(location: ShelfLocation): Flow<Shelf> =
        when (location) {
            ShelfLocation.Root ->
                combine(contents.observeFolders(), contents.observePickedBooks()) { added, books ->
                    Shelf(
                        title = null,
                        folders = added.map { ShelfFolder(it.name, ShelfLocation.InFolder(it.id)) },
                        books = books,
                    )
                }
            is ShelfLocation.InFolder -> observeFolderShelf(location)
        }

    private fun observeFolderShelf(location: ShelfLocation.InFolder): Flow<Shelf> =
        combine(
            contents.observeFolder(location.folderId),
            contents.observeDirs(location.folderId),
            contents.observeBooksIn(location.folderId, location.relativeDir),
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
