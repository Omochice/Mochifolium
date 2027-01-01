package io.github.omochice.mochifolium.smb

import java.io.File
import java.io.IOException

/**
 * What it takes to log in to an SMB server.
 *
 * @param address a host name or an IP address, optionally followed by `:` and a port.
 */
class SmbLogin(val address: String, val user: String, val password: String)

/**
 * A file or folder in a shared folder.
 *
 * @param path separated by `/`; empty for the shared folder itself.
 */
data class SmbPath(val share: String, val path: String = "") {
    /** The last part of the path, or the name of the shared folder itself. */
    val name: String
        get() = path.substringAfterLast('/').ifEmpty { share }

    /** The folder one level up, or null at the shared folder itself. */
    val parent: SmbPath?
        get() = if (path.isEmpty()) null else copy(path = path.substringBeforeLast('/', ""))

    /** The entry called [name] directly in this folder. */
    fun child(name: String): SmbPath = copy(path = if (path.isEmpty()) name else "$path/$name")
}

/**
 * One entry of a folder.
 *
 * @param size in bytes.
 * @param modifiedAt epoch milliseconds.
 */
data class SmbEntry(
    val name: String,
    val isFolder: Boolean,
    val size: Long,
    val modifiedAt: Long,
)

/** The server did not accept the user name or the password. */
class SmbLoginException(cause: Throwable) : IOException("Login refused", cause)

/** Connects to SMB servers. */
interface SmbConnector {
    /**
     * Runs [block] while logged in to the server.
     *
     * @throws SmbLoginException when the login is refused.
     * @throws IOException when the server cannot be reached or a request in [block] fails.
     */
    suspend fun <T> connect(login: SmbLogin, block: suspend (SmbSession) -> T): T
}

/** Requests that can be made while logged in. */
interface SmbSession {
    /** @return the names of the shared folders, without the hidden ones. */
    suspend fun shares(): List<String>

    /** @return what is directly in the folder. */
    suspend fun list(folder: SmbPath): List<SmbEntry>

    /**
     * Copies the whole file.
     *
     * @param onProgress receives the copied share of the file, from 0.0 to 1.0.
     */
    suspend fun download(file: SmbPath, into: File, onProgress: (Float) -> Unit)
}
