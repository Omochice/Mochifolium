package io.github.omochice.mochifolium.smb

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFormat
import java.io.File
import java.io.IOException

/**
 * Copies of books that are stored elsewhere.
 *
 * Once the copies exceed the limit, those not used for the longest are removed.
 *
 * @param limitBytes how much space the copies may take up together.
 * @param clock returns the current time in epoch milliseconds.
 */
class BookCopies(
    private val directory: File,
    private val limitBytes: Long,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** @return the copy of the current content of the book, or null when there is none. */
    fun find(book: Book): File? = fileOf(book).takeIf { it.isFile }

    /** @return a copy of any content the book has had, or null when there is none. */
    fun findAny(book: Book): File? = copiesOf(book).firstOrNull()

    /** Puts off the removal of the copy. */
    fun markUsed(copy: File) {
        copy.setLastModified(clock())
    }

    /**
     * Keeps what [write] puts into the file it is given as the copy of the book.
     *
     * Nothing is kept when [write] fails.
     */
    suspend fun store(book: Book, write: suspend (File) -> Unit): File {
        directory.mkdirs()
        val unfinished = File(directory, "${book.id}$UNFINISHED_SUFFIX")
        val copy = fileOf(book)
        try {
            write(unfinished)
            if (!unfinished.renameTo(copy)) throw IOException("Cannot keep the copy")
        } finally {
            unfinished.delete()
        }
        copiesOf(book).filter { it != copy }.forEach { it.delete() }
        markUsed(copy)
        removeUnused(except = copy)
        return copy
    }

    private fun removeUnused(except: File) {
        val copies = filesIn(directory)
        var total = copies.sumOf { it.length() }
        copies
            .filter { it != except }
            .sortedBy { it.lastModified() }
            .forEach { copy ->
                if (total <= limitBytes) return
                val size = copy.length()
                if (copy.delete()) total -= size
            }
    }

    private fun copiesOf(book: Book): List<File> =
        filesIn(directory).filter { it.name.startsWith("${book.id}-") }

    // The extension tells Readium the format without looking into the file.
    private fun fileOf(book: Book): File {
        val format = BookFormat.ofMediaType(book.mediaType) ?: BookFormat.EPUB
        return File(directory, "${book.id}-${book.revision}.${format.extension}")
    }

    private fun filesIn(directory: File): List<File> = directory.listFiles().orEmpty().toList()

    private companion object {
        const val UNFINISHED_SUFFIX = ".part"
    }
}
