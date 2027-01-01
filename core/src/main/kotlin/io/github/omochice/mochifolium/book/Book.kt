package io.github.omochice.mochifolium.book

/** A book on the shelf, identified independently of where its file lives. */
data class Book(
    val id: Long,
    val uri: String,
    val sourceType: BookSourceType,
    val mediaType: String,
    val title: String,
    /**
     * Changes whenever the content of the file does, or null when the storage cannot tell.
     *
     * It has no meaning beyond being equal or not.
     */
    val revision: String?,
)
