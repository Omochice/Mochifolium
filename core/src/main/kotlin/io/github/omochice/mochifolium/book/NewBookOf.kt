package io.github.omochice.mochifolium.book

/**
 * Describes a picked document as a book.
 *
 * @return null when [mimeType] is not one of [SUPPORTED_MEDIA_TYPES].
 */
fun newBookOf(uri: String, mimeType: String?, displayName: String?): NewBook? {
    if (mimeType == null || mimeType !in SUPPORTED_MEDIA_TYPES) return null
    val title = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: uri
    return NewBook(
        uri = uri,
        sourceType = BookSourceType.LOCAL_SAF,
        mediaType = mimeType,
        title = title,
    )
}
