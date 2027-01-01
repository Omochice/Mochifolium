package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.reader.KeptPosition
import io.github.omochice.mochifolium.reader.ReaderStore

/** Keeps how far each book has been read in the database. */
class RoomReaderStore(private val dao: BookDao) : ReaderStore {
    override suspend fun findBook(bookId: Long): Book? = dao.findBook(bookId)?.toBook()

    override suspend fun savePosition(bookId: Long, position: KeptPosition, readAt: Long) =
        dao.upsertProgress(
            ReadingProgressEntity(
                bookId = bookId,
                locatorJson = position.place,
                totalProgression = position.totalProgression,
                updatedAt = readAt,
            )
        )

    override suspend fun findPosition(bookId: Long): KeptPosition? =
        dao.findProgress(bookId)?.let { KeptPosition(it.locatorJson, it.totalProgression) }
}
