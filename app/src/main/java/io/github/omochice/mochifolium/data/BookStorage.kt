package io.github.omochice.mochifolium.data

/** A place that holds the files of books, such as the device. */
interface BookStorage {
    /**
     * Lists every supported file under the folder, including subfolders.
     *
     * @return null when any directory cannot be read, so that a partial result is never taken for
     *   files having been removed.
     */
    suspend fun scan(folderUri: String): List<NewBook>?

    /**
     * Makes the file of the book ready to be read.
     *
     * @return the URI to read it from, or null when the file cannot be reached.
     */
    suspend fun locate(book: BookEntity): String?
}
