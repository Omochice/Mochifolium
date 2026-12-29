package io.github.omochice.mochifolium.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Database access for added folders and for what the shelf shows. */
@Dao
interface ShelfDao {
    /** @return the new row id, or -1 when a folder with the same URI is already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("SELECT * FROM folders WHERE uri = :uri")
    suspend fun findFolderByUri(uri: String): FolderEntity?

    @Query("SELECT * FROM folders") suspend fun findFolders(): List<FolderEntity>

    @Query("SELECT * FROM books WHERE folderId = :folderId")
    suspend fun findBooksInFolder(folderId: Long): List<BookEntity>

    @Query(
        "UPDATE books SET relativeDir = :relativeDir, title = :title, isMissing = 0 WHERE id = :bookId"
    )
    suspend fun updateFoundBook(bookId: Long, relativeDir: String, title: String)

    @Query("UPDATE books SET isMissing = 1 WHERE id = :bookId")
    suspend fun markMissing(bookId: Long)

    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    fun observeFolder(folderId: Long): Flow<FolderEntity?>

    @Query(
        """
        SELECT b.id, b.title, b.mediaType, b.coverPath, p.totalProgression
        FROM books b LEFT JOIN reading_progress p ON p.bookId = b.id
        WHERE b.folderId IS NULL AND b.isMissing = 0
        ORDER BY b.addedAt DESC
        """
    )
    fun observeLooseBooks(): Flow<List<ShelfItem>>

    @Query(
        """
        SELECT b.id, b.title, b.mediaType, b.coverPath, p.totalProgression
        FROM books b LEFT JOIN reading_progress p ON p.bookId = b.id
        WHERE b.folderId = :folderId AND b.relativeDir = :relativeDir AND b.isMissing = 0
        ORDER BY b.title COLLATE NOCASE
        """
    )
    fun observeBooksInDir(folderId: Long, relativeDir: String): Flow<List<ShelfItem>>

    @Query("SELECT DISTINCT relativeDir FROM books WHERE folderId = :folderId AND isMissing = 0")
    fun observeDirs(folderId: Long): Flow<List<String>>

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
