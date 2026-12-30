package io.github.omochice.mochifolium.smb

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.data.AppDatabase
import java.io.File
import javax.crypto.KeyGenerator
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmbServersTest {
    @get:Rule val folder = TemporaryFolder()

    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    private val key = KeyGenerator.getInstance("AES").generateKey()
    private val servers by lazy {
        SmbServers(database.serverDao(), PasswordStore(File(folder.root, "passwords")) { key })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `saving a login again changes the password of the same server`() = runTest {
        val first = servers.save(SmbLogin("nas", "reader", "old"))
        val second = servers.save(SmbLogin("nas", "reader", "new"))

        assertEquals(first, second)
        assertEquals("new", servers.findLogin(first)?.password)
    }

    @Test
    fun `another user of the same server is kept apart`() = runTest {
        val one = servers.save(SmbLogin("nas", "reader", "a"))
        val other = servers.save(SmbLogin("nas", "guest", "b"))

        assertNotEquals(one, other)
        assertEquals("reader", servers.findLogin(one)?.user)
    }

    @Test
    fun `a server restored from a backup is known but has no password`() = runTest {
        val id = servers.save(SmbLogin("nas", "reader", "secret"))
        assertTrue(File(folder.root, "passwords").deleteRecursively())

        assertNull(servers.findLogin(id))
        assertEquals(listOf("nas"), servers.findServers().map { it.address })
    }
}
