package io.github.omochice.mochifolium.shelf

import kotlinx.coroutines.flow.Flow

/** What is on the shelf, without the hidden books, reported again after every change. */
interface ShelfContents {
    /** The added folders by name. */
    fun observeFolders(): Flow<List<AddedFolder>>

    /** The folder, or null when it is not on the shelf. */
    fun observeFolder(folderId: Long): Flow<AddedFolder?>

    /** Every directory of the folder that holds a book, as paths relative to the folder. */
    fun observeDirs(folderId: Long): Flow<List<String>>

    /** The books that were picked on their own, the one added last first. */
    fun observePickedBooks(): Flow<List<ShelfItem>>

    /** The books directly in the directory of the folder, by title. */
    fun observeBooksIn(folderId: Long, relativeDir: String): Flow<List<ShelfItem>>

    /** The book read most recently, or null when no book has been read. */
    fun observeLastRead(): Flow<ShelfItem?>
}
