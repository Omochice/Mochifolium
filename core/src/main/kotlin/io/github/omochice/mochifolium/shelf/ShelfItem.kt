package io.github.omochice.mochifolium.shelf

/** What the shelf needs to show a book, without opening the publication. */
data class ShelfItem(
    val id: Long,
    val title: String,
    val mediaType: String,
    val coverPath: String?,
    /** From 0.0 to 1.0, or null when the book has never been opened. */
    val totalProgression: Double?,
)
