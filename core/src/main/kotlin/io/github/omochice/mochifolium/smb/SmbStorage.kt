package io.github.omochice.mochifolium.smb

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFormat
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import io.github.omochice.mochifolium.book.NewBook
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.logging.Level
import java.util.logging.Logger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads books in the shared folders of SMB servers, by downloading each before it is read. */
class SmbStorage(
    private val servers: SmbServers,
    private val connector: SmbConnector,
    private val copies: BookCopies,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BookStorage {
    // Two downloads of one book at once would write to the same file.
    private val mutex = Mutex()

    override suspend fun scan(folderUri: String): List<NewBook>? {
        val folder = SmbUri.parse(folderUri)
        return try {
            withLogin(folder.serverId) { session ->
                buildList { walk(session, folder, "", this) }
            }
        } catch (e: IOException) {
            log.log(Level.WARNING, "Cannot list $folderUri", e)
            null
        }
    }

    override suspend fun isReady(book: Book): Boolean =
        withContext(ioDispatcher) { copies.find(book) != null }

    override suspend fun locate(book: Book, onProgress: (Float) -> Unit): String? =
        withContext(ioDispatcher) {
            val copy = mutex.withLock {
                try {
                    copies.find(book) ?: download(book, onProgress)
                } catch (e: IOException) {
                    log.log(Level.WARNING, "Cannot download ${book.uri}", e)
                    // An older edition is better than nothing while the server is away.
                    copies.findAny(book)
                }
            }
            copy?.let {
                copies.markUsed(it)
                // Not toURI(), which leaves out the empty host that Android writes.
                URI("file", "", it.absolutePath, null).toString()
            }
        }

    private suspend fun download(book: Book, onProgress: (Float) -> Unit): File {
        val uri = SmbUri.parse(book.uri)
        return copies.store(book) { file ->
            withLogin(uri.serverId) { it.download(uri.path, file, onProgress) }
        }
    }

    private suspend fun <T> withLogin(serverId: Long, block: suspend (SmbSession) -> T): T {
        val login = servers.findLogin(serverId) ?: throw IOException("No password for $serverId")
        return connector.connect(login, block)
    }

    private suspend fun walk(
        session: SmbSession,
        folder: SmbUri,
        dir: String,
        into: MutableList<NewBook>,
    ) {
        session
            .list(folder.path)
            .filterNot { isHidden(it.name) }
            .forEach { entry ->
                val child = folder.copy(path = folder.path.child(entry.name))
                if (entry.isFolder) {
                    walk(
                        session,
                        child,
                        if (dir.isEmpty()) entry.name else "$dir/${entry.name}",
                        into,
                    )
                } else {
                    newBookOf(child, entry)?.copy(relativeDir = dir)?.let(into::add)
                }
            }
    }

    private fun newBookOf(uri: SmbUri, entry: SmbEntry): NewBook? {
        val extension = entry.name.substringAfterLast('.', "").lowercase()
        val format = BookFormat.entries.find { it.extension == extension } ?: return null
        return NewBook(
            uri = uri.toString(),
            sourceType = BookSourceType.SMB,
            mediaType = format.mediaType,
            title = entry.name.substringBeforeLast('.'),
            revision = "${entry.size}-${entry.modifiedAt}",
        )
    }

    private companion object {
        // The log of Android is out of reach for a rule, but it shows this one as well.
        val log: Logger = Logger.getLogger("SmbStorage")
    }
}

/**
 * Whether the entry is not meant for the owner of the files.
 *
 * A leading dot hides files on Unix and marks the metadata macOS leaves behind, while a leading `@`
 * or `#` marks the thumbnails and the recycle bin that a NAS keeps between the files.
 */
internal fun isHidden(name: String): Boolean = name.firstOrNull() in setOf('.', '@', '#')
