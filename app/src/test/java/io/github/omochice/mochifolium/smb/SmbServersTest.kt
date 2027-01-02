package io.github.omochice.mochifolium.smb

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmbServersTest {
    private val passwords = MemoryPasswordStore()
    private val servers = SmbServers(MemoryServerStore(), passwords)

    @Test
    fun `saving a login again changes the password of the same server`() = runTest {
        val first = servers.save(SmbLogin("nas", "reader", "old"))
        val second = servers.save(SmbLogin("nas", "reader", "new"))

        assertEquals(first, second)
        assertEquals("new", servers.findLogin(first)?.password)
    }

    @Test
    fun `each user of a server has a login of their own`() = runTest {
        servers.save(SmbLogin("nas", "reader", "a"))
        servers.save(SmbLogin("nas", "guest", "b"))

        assertEquals("a", servers.findLogin("nas", "reader")?.password)
        assertEquals("b", servers.findLogin("nas", "guest")?.password)
    }

    @Test
    fun `a server restored from a backup is known but has no password`() = runTest {
        val id = servers.save(SmbLogin("nas", "reader", "secret"))
        passwords.forgetAll()

        assertNull(servers.findLogin(id))
        assertEquals(listOf("nas"), servers.findServers().map { it.address })
    }
}
