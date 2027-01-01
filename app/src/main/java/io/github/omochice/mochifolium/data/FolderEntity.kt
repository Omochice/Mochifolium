package io.github.omochice.mochifolium.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.shelf.AddedFolder

/** A folder whose books, including those in subfolders, are kept on the shelf. */
@Entity(tableName = "folders", indices = [Index(value = ["uri"], unique = true)])
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Understood only by the storage that holds the folder. */
    val uri: String,
    val name: String,
    /** Epoch milliseconds. */
    val addedAt: Long,
    @ColumnInfo(defaultValue = "LOCAL_SAF")
    val sourceType: BookSourceType = BookSourceType.LOCAL_SAF,
)

internal fun FolderEntity.toAddedFolder(): AddedFolder = AddedFolder(id, uri, name, sourceType)
