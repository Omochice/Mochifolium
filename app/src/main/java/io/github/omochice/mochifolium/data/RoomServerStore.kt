package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.smb.ServerStore
import io.github.omochice.mochifolium.smb.SmbServer

/** Keeps the servers in the database. */
class RoomServerStore(private val dao: ServerDao) : ServerStore {
    override suspend fun add(address: String, user: String): Long {
        val id = dao.insertServer(ServerEntity(address = address, user = user))
        return if (id == NOT_INSERTED) checkNotNull(dao.findServerByLogin(address, user)).id else id
    }

    override suspend fun find(serverId: Long): SmbServer? = dao.findServer(serverId)?.toServer()

    override suspend fun find(address: String, user: String): SmbServer? =
        dao.findServerByLogin(address, user)?.toServer()

    override suspend fun findAll(): List<SmbServer> = dao.findServers().map { it.toServer() }

    private fun ServerEntity.toServer() = SmbServer(id, address, user)
}
