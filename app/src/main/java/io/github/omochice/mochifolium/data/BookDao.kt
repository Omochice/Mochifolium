package io.github.omochice.mochifolium.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert

/** Database access for single books and their reading progress. */
@Dao
interface BookDao {
    /** @return the new row id, or -1 when a book with the same URI is already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertBook(book: BookEntity): Long

    @Query("DELETE FROM books WHERE id = :bookId") suspend fun deleteBook(bookId: Long)

    @Query("SELECT * FROM books WHERE id = :bookId") suspend fun findBook(bookId: Long): BookEntity?

    @Query("SELECT * FROM books WHERE uri = :uri")
    suspend fun findBookByUri(uri: String): BookEntity?

    @Query("SELECT * FROM books WHERE coverPath IS NULL AND isMissing = 0")
    suspend fun findBooksWithoutCover(): List<BookEntity>

    @Query("UPDATE books SET coverPath = :coverPath WHERE id = :bookId")
    suspend fun updateCoverPath(bookId: Long, coverPath: String)

    @Upsert suspend fun upsertProgress(progress: ReadingProgressEntity)

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    suspend fun findProgress(bookId: Long): ReadingProgressEntity?
}
