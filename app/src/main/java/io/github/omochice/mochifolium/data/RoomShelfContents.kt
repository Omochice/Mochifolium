package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.shelf.AddedFolder
import io.github.omochice.mochifolium.shelf.ShelfContents
import io.github.omochice.mochifolium.shelf.ShelfItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Watches the folders and books of the shelf in the database. */
class RoomShelfContents(private val books: BookDao, private val shelf: ShelfDao) : ShelfContents {
    override fun observeFolders(): Flow<List<AddedFolder>> =
        shelf.observeFolders().map { folders -> folders.map { it.toAddedFolder() } }

    override fun observeFolder(folderId: Long): Flow<AddedFolder?> =
        shelf.observeFolder(folderId).map { it?.toAddedFolder() }

    override fun observeDirs(folderId: Long): Flow<List<String>> = shelf.observeDirs(folderId)

    override fun observePickedBooks(): Flow<List<ShelfItem>> = shelf.observeLooseBooks()

    override fun observeBooksIn(folderId: Long, relativeDir: String): Flow<List<ShelfItem>> =
        shelf.observeBooksInDir(folderId, relativeDir)

    override fun observeLastRead(): Flow<ShelfItem?> = books.observeLastRead()
}
