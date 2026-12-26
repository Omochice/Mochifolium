package io.github.omochice.mochifolium.data

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log

/** Finds the books under a folder granted through the Storage Access Framework. */
class SafFolderScanner(private val resolver: ContentResolver) {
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
            .query(rootUri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: treeUri.lastPathSegment.orEmpty()
    }

    /**
     * Lists every supported file under the folder, including subfolders.
     *
     * @return null when any directory cannot be read, so that a partial result is never taken for
     *   files having been removed.
     */
    fun scan(treeUri: Uri): List<NewBook>? =
        try {
            buildList { walk(treeUri, DocumentsContract.getTreeDocumentId(treeUri), "", this) }
        } catch (e: SecurityException) {
            Log.w(TAG, "No access to $treeUri", e)
            null
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Cannot list $treeUri", e)
            null
        } catch (e: UnreadableDirectoryException) {
            Log.w(TAG, "Cannot list $treeUri", e)
            null
        }

    // One query per directory, because DocumentFile.listFiles() queries again for every file.
    private fun walk(treeUri: Uri, documentId: String, dir: String, into: MutableList<NewBook>) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val cursor =
            resolver.query(childrenUri, PROJECTION, null, null, null)
                ?: throw UnreadableDirectoryException(childrenUri)
        val children = cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(Child(it.getString(0), it.getString(1), it.getString(2)))
                }
            }
        }
        children.forEach { child ->
            if (child.mimeType == Document.MIME_TYPE_DIR) {
                val name = child.name ?: child.documentId
                val childDir = if (dir.isEmpty()) name else "$dir/$name"
                walk(treeUri, child.documentId, childDir, into)
            } else {
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, child.documentId)
                newBookOf(uri.toString(), child.mimeType, child.name)
                    ?.copy(relativeDir = dir)
                    ?.let(into::add)
            }
        }
    }

    private data class Child(val documentId: String, val name: String?, val mimeType: String?)

    private class UnreadableDirectoryException(uri: Uri) : Exception("No cursor for $uri")

    private companion object {
        const val TAG = "SafFolderScanner"
        val PROJECTION =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
            )
    }
}
