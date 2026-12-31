package io.github.omochice.mochifolium.smb

import java.io.File
import java.io.IOException

/** A server with one shared folder. */
internal class FakeNas : SmbConnector {
    /** Contents by path within the shared folder. */
    var files: Map<String, String> = emptyMap()
    var isAway = false

    /** The only password it accepts, or null to accept any. */
    var password: String? = null

    override suspend fun <T> connect(login: SmbLogin, block: suspend (SmbSession) -> T): T {
        if (isAway) throw IOException("No route to host")
        if (login.password != (password ?: login.password)) {
            throw SmbLoginException(IOException("Wrong password"))
        }
        return block(Session())
    }

    private inner class Session : SmbSession {
        override suspend fun shares(): List<String> = listOf(SHARE)

        override suspend fun list(folder: SmbPath): List<SmbEntry> {
            val prefix = if (folder.path.isEmpty()) "" else "${folder.path}/"
            return files
                .filterKeys { it.startsWith(prefix) }
                .map { (path, content) ->
                    val rest = path.removePrefix(prefix)
                    SmbEntry(
                        name = rest.substringBefore('/'),
                        isFolder = '/' in rest,
                        size = content.length.toLong(),
                        modifiedAt = 0,
                    )
                }
                .distinctBy { it.name }
        }

        override suspend fun download(file: SmbPath, into: File, onProgress: (Float) -> Unit) =
            into.writeText(files.getValue(file.path))
    }

    companion object {
        const val SHARE = "books"
    }
}
