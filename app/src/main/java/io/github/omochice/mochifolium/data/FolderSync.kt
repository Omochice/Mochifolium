package io.github.omochice.mochifolium.data

import android.net.Uri
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps the books of every added folder in step with the files in it. */
class FolderSync(private val shelf: ShelfRepository, private val scanner: SafFolderScanner) {
    // Two scans of one folder at once would both insert the same new books.
    private val mutex = Mutex()

    /**
     * Adds the folder to the shelf and scans it.
     *
     * @throws SecurityException when the provider does not grant a persistable permission.
     */
    suspend fun add(treeUri: Uri) {
        val name = scanner.takeFolder(treeUri)
        val folderId = shelf.addFolder(treeUri.toString(), name)
        mutex.withLock { sync(folderId, treeUri) }
    }

    /** Scans every added folder; a folder that cannot be read keeps its books as they were. */
    suspend fun syncAll() = mutex.withLock {
        shelf.findFolders().forEach { sync(it.id, Uri.parse(it.uri)) }
    }

    private suspend fun sync(folderId: Long, treeUri: Uri) {
        scanner.scan(treeUri)?.let { shelf.syncFolder(folderId, it) }
    }
}
