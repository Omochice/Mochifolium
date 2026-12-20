package io.github.omochice.bookreader.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A book on the shelf, identified independently of where its file lives. */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val sourceType: BookSourceType,
    val mediaType: String,
    val title: String,
    val coverPath: String?,
    /** Epoch milliseconds. */
    val addedAt: Long,
)

/** Where a book's file is read from. */
enum class BookSourceType {
    /** A document granted through the Storage Access Framework with a persistable permission. */
    LOCAL_SAF
}
