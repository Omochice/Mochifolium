package io.github.omochice.mochifolium.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** The last reading position of a book. */
@Entity(
    tableName = "reading_progress",
    foreignKeys =
        [
            ForeignKey(
                entity = BookEntity::class,
                parentColumns = ["id"],
                childColumns = ["bookId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
)
data class ReadingProgressEntity(
    @PrimaryKey val bookId: Long,
    /** A Readium `Locator` serialized with `Locator.toJSON()`, which only the reader reads. */
    val locatorJson: String,
    /** Duplicated from the locator so the shelf can show progress without parsing JSON per row. */
    val totalProgression: Double?,
    /** Epoch milliseconds. */
    val updatedAt: Long,
)
