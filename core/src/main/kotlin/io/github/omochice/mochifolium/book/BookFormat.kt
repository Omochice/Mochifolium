package io.github.omochice.mochifolium.book

/** A kind of file the reader can open. */
enum class BookFormat(val mediaType: String, val extension: String) {
    EPUB(mediaType = "application/epub+zip", extension = "epub"),
    PDF(mediaType = "application/pdf", extension = "pdf");

    companion object {
        /** @return null when the reader cannot open files of this type. */
        fun ofMediaType(mediaType: String): BookFormat? = entries.find {
            it.mediaType == mediaType
        }
    }
}

/** Media types the reader can open. */
val SUPPORTED_MEDIA_TYPES: List<String> = BookFormat.entries.map { it.mediaType }
