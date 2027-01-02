package io.github.omochice.mochifolium.shelf

import io.github.omochice.mochifolium.book.NewBook

/**
 * Keeps the whole shelf in step with the files of its books.
 *
 * @param exists tells whether the document at a URI can still be found.
 */
class ShelfSync(
    private val shelf: ShelfRepository,
    private val folders: FolderSync,
    private val covers: CoverCache,
    private val exists: suspend (String) -> Boolean,
) {
    /** Takes in what has happened to the files while the app was closed. */
    suspend fun catchUp() {
        shelf.syncPickedBooks(exists)
        folders.syncAll()
        refresh()
    }

    /** Shows which books have been downloaded since, with their covers. */
    suspend fun refresh() {
        shelf.refreshReadiness()
        covers.fillMissing()
    }

    /** Adds a book that was picked on its own, with its cover. */
    suspend fun addBook(book: NewBook) {
        shelf.addBook(book)
        covers.fillMissing()
    }

    /** Adds a folder of the device and every supported file under it, with their covers. */
    suspend fun addFolder(uri: String, name: String) {
        folders.add(uri, name)
        covers.fillMissing()
    }
}
