package io.github.omochice.mochifolium.smb

import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmbFoldersTest {
    private val servers = SmbServers(MemoryServerStore(), MemoryPasswordStore())
    private val nas = FakeNas()
    private val added = mutableListOf<Pair<String, String>>()
    private val folders =
        SmbFolders(servers, nas) { uri, name ->
            added += uri to name
            true
        }

    @Test
    fun `a login is kept once the server has accepted it`() = runTest {
        nas.password = "secret"

        val refused = runCatching { folders.logIn("nas", "reader", "wrong") }
        assertTrue(refused.exceptionOrNull() is SmbLoginException)
        assertNull(folders.lastServer())

        assertEquals(listOf(FakeNas.SHARE), folders.logIn("nas", "reader", "secret")?.shares)
        assertEquals("nas", folders.lastServer()?.address)
    }

    @Test
    fun `a server that does not answer is not kept`() = runTest {
        nas.isAway = true

        val failed = runCatching { folders.logIn("nas", "reader", "secret") }

        assertTrue(failed.exceptionOrNull() is IOException)
        assertNull(folders.lastServer())
    }

    @Test
    fun `an empty password stands for the one kept for the server`() = runTest {
        nas.password = "secret"
        servers.save(SmbLogin("nas", "reader", "secret"))

        assertNotNull(folders.logIn("nas", "reader", ""))
        assertNull(folders.logIn("other", "reader", ""))
    }

    @Test
    fun `folders are listed by name without files and what the server keeps for itself`() =
        runTest {
            nas.files =
                mapOf("b/1.pdf" to "1", "A/1.pdf" to "1", "@eaDir/1.pdf" to "1", "loose.pdf" to "1")

            assertEquals(listOf("A", "b"), folders.foldersIn(opened(), SmbPath(FakeNas.SHARE)))
        }

    @Test
    fun `a folder goes to the shelf under its own name`() = runTest {
        val server = opened()

        folders.add(server, SmbPath(FakeNas.SHARE, "comics/A"))
        folders.add(server, SmbPath(FakeNas.SHARE))

        assertEquals(listOf("A", FakeNas.SHARE), added.map { (_, name) -> name })
        assertEquals(
            SmbUri(server.id, SmbPath(FakeNas.SHARE, "comics/A")),
            SmbUri.parse(added.first().first),
        )
    }

    @Test
    fun `the way up ends at the shared folder`() {
        val comics = SmbPath("books", "comics")

        assertEquals(comics, SmbPath("books", "comics/A").parent)
        assertEquals(SmbPath("books"), comics.parent)
        assertNull(SmbPath("books").parent)
    }

    @Test
    fun `the URL of a server is as good as its address`() {
        assertEquals("nas.local:4450", serverAddressIn(" smb://nas.local:4450/ "))
        assertEquals("nas", serverAddressIn("nas"))
    }

    private suspend fun opened() = checkNotNull(folders.logIn("nas", "reader", "secret"))
}
