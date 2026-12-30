package io.github.omochice.mochifolium.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps the books of every added folder in step with the files in it. */
class FolderSync(private val shelf: ShelfRepository, private val storage: BookStorage) {
    // Two scans of one folder at once would both insert the same new books.
    private val mutex = Mutex()

    /** Adds the folder to the shelf and scans it. */
    suspend fun add(uri: String, name: String) {
        val folderId = shelf.addFolder(uri, name)
        mutex.withLock { sync(folderId, uri) }
    }

    /** Scans every added folder; a folder that cannot be read keeps its books as they were. */
    suspend fun syncAll() = mutex.withLock {
        shelf.findFolders().forEach { sync(it.id, it.uri) }
    }

    private suspend fun sync(folderId: Long, uri: String) {
        storage.scan(uri)?.let { shelf.syncFolder(folderId, it) }
    }
}
