package io.github.omochice.mochifolium.book

/**
 * The files of all books, wherever each of them is kept.
 *
 * @param storageOf returns the storage that holds the files of that type.
 */
class BookFiles(
    // A map would need every storage to be there from the start.
    // That of a server would then be set up even for someone who only has books on the device.
    private val storageOf: (BookSourceType) -> BookStorage
) {
    /**
     * @return what [BookStorage.scan] finds in the folder, which is null when it cannot be read.
     */
    suspend fun scan(folderUri: String, sourceType: BookSourceType): List<NewBook>? =
        storageOf(sourceType).scan(folderUri)

    /** @return whether [locate] would answer without a wait. */
    suspend fun isReady(book: Book): Boolean = storageOf(book.sourceType).isReady(book)

    /**
     * Makes the file of the book ready to be read, which may take a while.
     *
     * @param onProgress receives how much of the wait is over, from 0.0 to 1.0, if there is one.
     * @return the URI to read it from, or null when the file cannot be reached.
     */
    suspend fun locate(book: Book, onProgress: (Float) -> Unit): String? =
        storageOf(book.sourceType).locate(book, onProgress)
}
