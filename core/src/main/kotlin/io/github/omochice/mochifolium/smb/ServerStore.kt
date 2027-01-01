package io.github.omochice.mochifolium.smb

/** A server that folders on the shelf are read from, as one of its users. */
data class SmbServer(val id: Long, val address: String, val user: String)

/** Keeps the servers, without their passwords. */
interface ServerStore {
    /** @return the id of the server, which is the former one when it is already kept. */
    suspend fun add(address: String, user: String): Long

    /** @return null when no such server is kept. */
    suspend fun find(serverId: Long): SmbServer?

    /** @return null when the server is not kept for this user. */
    suspend fun find(address: String, user: String): SmbServer?

    /** @return the servers, the one added last first. */
    suspend fun findAll(): List<SmbServer>
}
