package io.github.omochice.mochifolium.smb

/** Forgets the servers with the test. */
internal class MemoryServerStore : ServerStore {
    private val servers = mutableListOf<SmbServer>()

    override suspend fun add(address: String, user: String): Long {
        find(address, user)?.let {
            return it.id
        }
        return SmbServer(servers.size + 1L, address, user).also(servers::add).id
    }

    override suspend fun find(serverId: Long): SmbServer? = servers.find { it.id == serverId }

    override suspend fun find(address: String, user: String): SmbServer? = servers.find {
        it.address == address && it.user == user
    }

    override suspend fun findAll(): List<SmbServer> = servers.reversed()
}

/** Forgets the passwords with the test, or earlier when asked to. */
internal class MemoryPasswordStore : PasswordStore {
    private val passwords = mutableMapOf<Long, String>()

    override fun save(serverId: Long, password: String) {
        passwords[serverId] = password
    }

    override fun load(serverId: Long): String? = passwords[serverId]

    fun forgetAll() = passwords.clear()
}
