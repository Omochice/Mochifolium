package io.github.omochice.mochifolium.smb

/**
 * A server that has accepted the login.
 *
 * @param shares the names of its shared folders.
 */
class OpenServer(val id: Long, val login: SmbLogin, val shares: List<String>)

/**
 * Finds folders on servers and adds them to the shelf.
 *
 * @param addToShelf adds the folder at the URI under the name, and returns whether it could be
 *   read.
 */
class SmbFolders(
    private val servers: SmbServers,
    private val connector: SmbConnector,
    private val addToShelf: suspend (uri: String, name: String) -> Boolean,
) {
    /** @return the server added last, or null when there is none. */
    suspend fun lastServer(): SmbServer? = servers.findServers().firstOrNull()

    /**
     * Logs in, and keeps the login for the next time.
     *
     * @param password when empty, the one kept for this server is used.
     * @return null when no password was given and none is kept.
     * @throws SmbLoginException when the login is refused.
     * @throws java.io.IOException when the server cannot be reached.
     */
    suspend fun logIn(address: String, user: String, password: String): OpenServer? {
        val login =
            if (password.isEmpty()) servers.findLogin(address, user)
            else SmbLogin(address, user, password)
        if (login == null) return null
        val shares = connector.connect(login) { it.shares() }
        // Kept only now that the server has accepted it.
        return OpenServer(servers.save(login), login, sorted(shares))
    }

    /**
     * @param folder the folder to look into, or null for the list of shared folders.
     * @return the names of the folders directly in it, without those the server keeps for itself.
     * @throws java.io.IOException when the folder cannot be read.
     */
    suspend fun foldersIn(server: OpenServer, folder: SmbPath?): List<String> {
        val names =
            connector.connect(server.login) { session ->
                if (folder == null) session.shares()
                else session.list(folder).filter { it.isFolder }.map { it.name }
            }
        return sorted(names.filterNot(::isHidden))
    }

    /** @return whether the books in the folder are on the shelf as well. */
    suspend fun add(server: OpenServer, folder: SmbPath): Boolean =
        addToShelf(SmbUri(server.id, folder).toString(), folder.name)

    private fun sorted(names: List<String>) = names.sortedWith(String.CASE_INSENSITIVE_ORDER)
}

/** @return the address in [entered], which may be the URL of the server as well. */
fun serverAddressIn(entered: String): String = entered.trim().removePrefix("smb://").trimEnd('/')
