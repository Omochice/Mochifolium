package io.github.omochice.mochifolium.smb

/** The servers that folders on the shelf are read from, with what it takes to log in to them. */
class SmbServers(private val servers: ServerStore, private val passwords: PasswordStore) {
    /**
     * Keeps the login, replacing the password of a server that is already kept.
     *
     * @return the id of the server.
     */
    suspend fun save(login: SmbLogin): Long {
        val id = servers.add(login.address, login.user)
        passwords.save(id, login.password)
        return id
    }

    /** @return null when the server is unknown or its password is not kept on this device. */
    suspend fun findLogin(serverId: Long): SmbLogin? {
        val server = servers.find(serverId)
        val password = passwords.load(serverId)
        if (server == null || password == null) return null
        return SmbLogin(server.address, server.user, password)
    }

    /** @return the login kept for the user of the server, or null when there is none. */
    suspend fun findLogin(address: String, user: String): SmbLogin? =
        servers.find(address, user)?.let { findLogin(it.id) }

    /** @return the servers, the one added last first. */
    suspend fun findServers(): List<SmbServer> = servers.findAll()
}
