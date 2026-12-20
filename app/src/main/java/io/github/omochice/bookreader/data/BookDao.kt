package io.github.omochice.bookreader.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert

/** Database access for books and their reading progress. */
@Dao
interface BookDao {
    @Insert suspend fun insertBook(book: BookEntity): Long

    @Query("DELETE FROM books WHERE id = :bookId") suspend fun deleteBook(bookId: Long)

    @Query("SELECT * FROM books WHERE id = :bookId") suspend fun findBook(bookId: Long): BookEntity?

    @Upsert suspend fun upsertProgress(progress: ReadingProgressEntity)

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    suspend fun findProgress(bookId: Long): ReadingProgressEntity?
}
