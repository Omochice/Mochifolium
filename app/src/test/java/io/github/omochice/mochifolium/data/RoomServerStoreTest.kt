package io.github.omochice.mochifolium.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.smb.SmbServer
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomServerStoreTest {
    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    private val store = RoomServerStore(database.serverDao())

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `a server added again keeps its id`() = runTest {
        val id = store.add("nas", "reader")

        assertEquals(id, store.add("nas", "reader"))
        assertEquals(SmbServer(id, "nas", "reader"), store.find(id))
    }

    @Test
    fun `another user of the same server is kept apart`() = runTest {
        val reader = store.add("nas", "reader")
        val guest = store.add("nas", "guest")

        assertNotEquals(reader, guest)
        assertEquals(guest, store.find("nas", "guest")?.id)
        assertNull(store.find("nas", "stranger"))
    }

    @Test
    fun `the server added last comes first`() = runTest {
        store.add("old", "reader")
        store.add("new", "reader")

        assertEquals(listOf("new", "old"), store.findAll().map { it.address })
    }
}
