package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.NewBook

/** A place that holds the files of books, such as the device. */
interface BookStorage {
    /**
     * Lists every supported file under the folder, including subfolders.
     *
     * @return null when any directory cannot be read, so that a partial result is never taken for
     *   files having been removed.
     */
    suspend fun scan(folderUri: String): List<NewBook>?

    /** @return whether [locate] would answer without a wait. */
    suspend fun isReady(book: BookEntity): Boolean

    /**
     * Makes the file of the book ready to be read, which may take a while.
     *
     * @param onProgress receives how much of the wait is over, from 0.0 to 1.0, if there is one.
     * @return the URI to read it from, or null when the file cannot be reached.
     */
    suspend fun locate(book: BookEntity, onProgress: (Float) -> Unit): String?
}
