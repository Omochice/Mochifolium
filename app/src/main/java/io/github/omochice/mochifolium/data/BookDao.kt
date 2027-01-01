package io.github.omochice.mochifolium.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import io.github.omochice.mochifolium.shelf.ShelfItem
import kotlinx.coroutines.flow.Flow

/** Database access for single books and their reading progress. */
@Dao
interface BookDao {
    /** @return the new row id, or -1 when a book with the same URI is already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertBook(book: BookEntity): Long

    @Query("DELETE FROM books WHERE id = :bookId") suspend fun deleteBook(bookId: Long)

    @Query("SELECT * FROM books WHERE id = :bookId") suspend fun findBook(bookId: Long): BookEntity?

    @Query("SELECT * FROM books WHERE uri = :uri")
    suspend fun findBookByUri(uri: String): BookEntity?

    @Query("SELECT * FROM books WHERE isMissing = 0") suspend fun findShownBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE folderId IS NULL")
    suspend fun findPickedBooks(): List<BookEntity>

    @Query("UPDATE books SET isMissing = :isMissing WHERE id = :bookId")
    suspend fun updateMissing(bookId: Long, isMissing: Boolean)

    @Query("UPDATE books SET coverPath = :coverPath WHERE id = :bookId")
    suspend fun updateCoverPath(bookId: Long, coverPath: String)

    @Upsert suspend fun upsertProgress(progress: ReadingProgressEntity)

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    suspend fun findProgress(bookId: Long): ReadingProgressEntity?

    @Query(
        """
        SELECT b.id, b.title, b.mediaType, b.coverPath, p.totalProgression
        FROM books b JOIN reading_progress p ON p.bookId = b.id
        WHERE b.isMissing = 0
        ORDER BY p.updatedAt DESC
        LIMIT 1
        """
    )
    fun observeLastRead(): Flow<ShelfItem?>
}
