package io.github.omochice.mochifolium.book

/**
 * Details of a book about to be added to the shelf.
 *
 * @param relativeDir path from the folder it was found in, separated by `/`; empty otherwise.
 * @param revision changes whenever the content of the file does; null when unknown.
 */
data class NewBook(
    val uri: String,
    val sourceType: BookSourceType,
    val mediaType: String,
    val title: String,
    val coverPath: String? = null,
    val relativeDir: String = "",
    val revision: String? = null,
)
