package io.github.omochice.mochifolium.smb

import io.github.omochice.mochifolium.data.ServerDao
import io.github.omochice.mochifolium.data.ServerEntity

/** The servers that folders on the shelf are read from, with what it takes to log in to them. */
class SmbServers(private val dao: ServerDao, private val passwords: PasswordStore) {
    /**
     * Keeps the login, replacing the password of a server that is already kept.
     *
     * @return the id of the server.
     */
    suspend fun save(login: SmbLogin): Long {
        val inserted = dao.insertServer(ServerEntity(address = login.address, user = login.user))
        val id =
            if (inserted > 0) inserted
            else checkNotNull(dao.findServerByLogin(login.address, login.user)).id
        passwords.save(id, login.password)
        return id
    }

    /** @return null when the server is unknown or its password is not kept on this device. */
    suspend fun findLogin(serverId: Long): SmbLogin? {
        val server = dao.findServer(serverId)
        val password = passwords.load(serverId)
        if (server == null || password == null) return null
        return SmbLogin(server.address, server.user, password)
    }

    /** @return the login kept for the user of the server, or null when there is none. */
    suspend fun findLogin(address: String, user: String): SmbLogin? =
        dao.findServerByLogin(address, user)?.let { findLogin(it.id) }

    /** @return the servers, the one added last first. */
    suspend fun findServers(): List<ServerEntity> = dao.findServers()
}
