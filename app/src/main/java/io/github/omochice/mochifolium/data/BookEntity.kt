package io.github.omochice.mochifolium.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.shelf.KeptBook

/** The stored form of [Book]. */
@Entity(
    tableName = "books",
    foreignKeys =
        [
            ForeignKey(
                entity = FolderEntity::class,
                parentColumns = ["id"],
                childColumns = ["folderId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
    indices = [Index(value = ["uri"], unique = true), Index(value = ["folderId"])],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val sourceType: BookSourceType,
    val mediaType: String,
    val title: String,
    val coverPath: String?,
    /** Epoch milliseconds. */
    val addedAt: Long,
    /** The folder the book was found in, or null when the file was picked on its own. */
    @ColumnInfo(defaultValue = "NULL") val folderId: Long? = null,
    /**
     * Path from the folder to the directory holding the file, separated by `/`; empty at the top.
     */
    @ColumnInfo(defaultValue = "") val relativeDir: String = "",
    /**
     * Whether the last scan of the folder did not find the file.
     *
     * Such a book is hidden rather than deleted, so its reading position survives a storage that
     * was briefly unreachable or a file that was put back.
     */
    @ColumnInfo(defaultValue = "0") val isMissing: Boolean = false,
    /**
     * Changes whenever the content of the file does, or null when the storage cannot tell.
     *
     * It has no meaning beyond being equal or not.
     */
    @ColumnInfo(defaultValue = "NULL") val revision: String? = null,
)

internal fun BookEntity.toBook(): Book =
    Book(
        id = id,
        uri = uri,
        sourceType = sourceType,
        mediaType = mediaType,
        title = title,
        revision = revision,
    )

internal fun BookEntity.toKeptBook(): KeptBook = KeptBook(id, uri, isMissing)
