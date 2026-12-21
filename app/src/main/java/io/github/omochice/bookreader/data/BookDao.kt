package io.github.omochice.bookreader.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Database access for books and their reading progress. */
@Dao
interface BookDao {
    @Insert suspend fun insertBook(book: BookEntity): Long

    @Query("DELETE FROM books WHERE id = :bookId") suspend fun deleteBook(bookId: Long)

    @Query("SELECT * FROM books WHERE id = :bookId") suspend fun findBook(bookId: Long): BookEntity?

    @Query("SELECT * FROM books WHERE coverPath IS NULL")
    suspend fun findBooksWithoutCover(): List<BookEntity>

    @Query("UPDATE books SET coverPath = :coverPath WHERE id = :bookId")
    suspend fun updateCoverPath(bookId: Long, coverPath: String)

    @Upsert suspend fun upsertProgress(progress: ReadingProgressEntity)

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    suspend fun findProgress(bookId: Long): ReadingProgressEntity?

    @Query(
        """
        SELECT b.id, b.title, b.mediaType, b.coverPath, p.totalProgression
        FROM books b LEFT JOIN reading_progress p ON p.bookId = b.id
        ORDER BY b.addedAt DESC
        """
    )
    fun observeShelf(): Flow<List<ShelfItem>>
}
