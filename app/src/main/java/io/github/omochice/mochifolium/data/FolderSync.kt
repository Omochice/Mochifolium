package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the books of every added folder in step with the files in it.
 *
 * @param storageOf returns the storage that holds the files of that type.
 */
class FolderSync(
    private val shelf: ShelfRepository,
    private val storageOf: (BookSourceType) -> BookStorage,
) {
    // Two scans of one folder at once would both insert the same new books.
    private val mutex = Mutex()

    /**
     * Adds the folder to the shelf and scans it.
     *
     * @return whether the folder could be scanned.
     */
    suspend fun add(
        uri: String,
        name: String,
        sourceType: BookSourceType = BookSourceType.LOCAL_SAF,
    ): Boolean {
        val folderId = shelf.addFolder(uri, name, sourceType)
        return mutex.withLock { sync(folderId, uri, sourceType) }
    }

    /** Scans every added folder; a folder that cannot be read keeps its books as they were. */
    suspend fun syncAll() = mutex.withLock {
        // The device comes first, because a server that does not answer takes seconds to give up.
        shelf
            .findFolders()
            .sortedBy { it.sourceType }
            .forEach { sync(it.id, it.uri, it.sourceType) }
    }

    private suspend fun sync(folderId: Long, uri: String, sourceType: BookSourceType): Boolean {
        val found = storageOf(sourceType).scan(uri) ?: return false
        shelf.syncFolder(folderId, found)
        return true
    }
}
