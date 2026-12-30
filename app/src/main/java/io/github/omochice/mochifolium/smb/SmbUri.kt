package io.github.omochice.mochifolium.smb

import android.net.Uri

/**
 * Where a file or folder is, in the form that is stored with it.
 *
 * It names the server by its id rather than its address, so that a server that moves to another
 * address keeps its books and their reading positions.
 */
data class SmbUri(val serverId: Long, val path: SmbPath) {
    override fun toString(): String =
        Uri.Builder()
            .scheme(SCHEME)
            .authority(serverId.toString())
            .appendPath(path.share)
            .apply { path.path.split('/').filter { it.isNotEmpty() }.forEach(::appendPath) }
            .build()
            .toString()

    /** Reads what [toString] has written. */
    companion object {
        private const val SCHEME = "smb"

        /** @throws IllegalArgumentException when [uri] is not one of an SMB server. */
        fun parse(uri: String): SmbUri {
            val parsed = Uri.parse(uri)
            val serverId = parsed.authority?.toLongOrNull()
            require(parsed.scheme == SCHEME && serverId != null) { "Not an SMB URI: $uri" }
            val segments = parsed.pathSegments
            require(segments.isNotEmpty()) { "No shared folder: $uri" }
            return SmbUri(
                serverId,
                SmbPath(segments.first(), segments.drop(1).joinToString("/")),
            )
        }
    }
}
