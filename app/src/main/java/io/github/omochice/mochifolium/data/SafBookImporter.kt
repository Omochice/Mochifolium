package io.github.omochice.mochifolium.data

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.NewBook
import io.github.omochice.mochifolium.book.SUPPORTED_MEDIA_TYPES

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

/** Takes in documents and folders picked through the Storage Access Framework. */
class SafBookImporter(private val resolver: ContentResolver) {
    /**
     * Keeps read access to [uri] across restarts and describes it.
     *
     * @return null when the document is not a supported type.
     * @throws SecurityException when the provider does not grant a persistable permission.
     */
    fun import(uri: Uri): NewBook? {
        val book = newBookOf(uri.toString(), resolver.getType(uri), displayName(uri)) ?: return null
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return book
    }

    /**
     * Keeps read access to the folder across restarts.
     *
     * @return the folder's display name.
     * @throws SecurityException when the provider does not grant a persistable permission.
     */
    fun takeFolder(treeUri: Uri): String {
        resolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val rootUri =
            DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri),
            )
        return resolver
            .query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )
            ?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: treeUri.lastPathSegment.orEmpty()
    }

    /** @return whether the document at [uri] can still be found and read. */
    fun exists(uri: Uri): Boolean =
        try {
            resolver.query(uri, null, null, null, null)?.use { it.moveToFirst() } ?: false
        } catch (e: SecurityException) {
            Log.w(TAG, "No access to $uri", e)
            false
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Cannot find $uri", e)
            false
        }

    private fun displayName(uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private companion object {
        const val TAG = "SafBookImporter"
    }
}
