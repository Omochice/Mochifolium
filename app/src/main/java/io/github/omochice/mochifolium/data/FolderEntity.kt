package io.github.omochice.mochifolium.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A folder whose books, including those in subfolders, are kept on the shelf. */
@Entity(tableName = "folders", indices = [Index(value = ["uri"], unique = true)])
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The tree URI granted through the Storage Access Framework. */
    val uri: String,
    val name: String,
    /** Epoch milliseconds. */
    val addedAt: Long,
)
