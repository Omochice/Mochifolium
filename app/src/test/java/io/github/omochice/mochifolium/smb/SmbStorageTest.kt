package io.github.omochice.mochifolium.smb

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookEntity
import io.github.omochice.mochifolium.data.BookSourceType
import io.github.omochice.mochifolium.data.NewBook
import java.io.File
import java.io.IOException
import javax.crypto.KeyGenerator
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class SmbStorageTest {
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
    private val nas = FakeNas()
    private val storage by lazy {
        SmbStorage(servers, nas, BookCopies(File(folder.root, "books"), Long.MAX_VALUE))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `books are found in subfolders by their extension`() = runTest {
        nas.files =
            mapOf(
                "top.PDF" to "1",
                "Series/A/vol1.epub" to "1",
                "Series/notes.txt" to "1",
            )

        val found = checkNotNull(scan())

        assertEquals(
            setOf(
                Triple("top", "", "application/pdf"),
                Triple("vol1", "Series/A", "application/epub+zip"),
            ),
            found.map { Triple(it.title, it.relativeDir, it.mediaType) }.toSet(),
        )
    }

    @Test
    fun `what the storage keeps for itself is left out`() = runTest {
        nas.files =
            mapOf("#recycle/a.pdf" to "1", "@eaDir/b.pdf" to "1", "._c.pdf" to "1", "d.pdf" to "1")

        assertEquals(listOf("d"), scan()?.map { it.title })
    }

    @Test
    fun `a server that does not answer gives no result rather than an empty one`() = runTest {
        nas.isAway = true

        assertNull(scan())
    }

    @Test
    fun `a server whose password is not kept gives no result`() = runTest {
        assertNull(storage.scan(SmbUri(99, SmbPath("books")).toString()))
    }

    @Test
    fun `a book is ready only once it has been downloaded`() = runTest {
        nas.files = mapOf("a.pdf" to "first")
        val book = onlyBook()
        assertFalse(storage.isReady(book))

        assertEquals("first", read(book))

        assertTrue(storage.isReady(book))
    }

    @Test
    fun `a downloaded book is read without the server`() = runTest {
        nas.files = mapOf("a.pdf" to "first")
        val book = onlyBook()
        read(book)

        nas.isAway = true

        assertEquals("first", read(book))
    }

    @Test
    fun `a book changed on the server is downloaded again`() = runTest {
        nas.files = mapOf("a.pdf" to "first")
        val before = onlyBook()
        read(before)

        nas.files = mapOf("a.pdf" to "second")
        val after = onlyBook()

        assertNotEquals(before.revision, after.revision)
        assertFalse(storage.isReady(after))
        assertEquals("second", read(after))
    }

    @Test
    fun `a changed book falls back to its former copy while the server is away`() = runTest {
        nas.files = mapOf("a.pdf" to "first")
        read(onlyBook())
        nas.files = mapOf("a.pdf" to "second")
        val changed = onlyBook()

        nas.isAway = true

        assertEquals("first", read(changed))
    }

    @Test
    fun `a book never downloaded cannot be read while the server is away`() = runTest {
        nas.files = mapOf("a.pdf" to "first")
        val book = onlyBook()

        nas.isAway = true

        assertNull(read(book))
    }

    private suspend fun scan(): List<NewBook>? {
        val serverId = servers.save(SmbLogin("nas", "reader", "secret"))
        return storage.scan(SmbUri(serverId, SmbPath(FakeNas.SHARE)).toString())
    }

    private suspend fun onlyBook(): BookEntity {
        val found = checkNotNull(scan()).single()
        return BookEntity(
            id = 1,
            uri = found.uri,
            sourceType = BookSourceType.SMB,
            mediaType = found.mediaType,
            title = found.title,
            coverPath = null,
            addedAt = 0,
            revision = found.revision,
        )
    }

    private suspend fun read(book: BookEntity): String? =
        storage.locate(book) {}?.let { File(checkNotNull(Uri.parse(it).path)).readText() }
}

/** A server with one shared folder. */
private class FakeNas : SmbConnector {
    /** Contents by path within the shared folder. */
    var files: Map<String, String> = emptyMap()
    var isAway = false

    override suspend fun <T> connect(login: SmbLogin, block: suspend (SmbSession) -> T): T {
        if (isAway) throw IOException("No route to host")
        return block(Session())
    }

    private inner class Session : SmbSession {
        override suspend fun shares(): List<String> = listOf(SHARE)

        override suspend fun list(folder: SmbPath): List<SmbEntry> {
            val prefix = if (folder.path.isEmpty()) "" else "${folder.path}/"
            return files
                .filterKeys { it.startsWith(prefix) }
                .map { (path, content) ->
                    val rest = path.removePrefix(prefix)
                    SmbEntry(
                        name = rest.substringBefore('/'),
                        isFolder = '/' in rest,
                        size = content.length.toLong(),
                        modifiedAt = 0,
                    )
                }
                .distinctBy { it.name }
        }

        override suspend fun download(file: SmbPath, into: File, onProgress: (Float) -> Unit) =
            into.writeText(files.getValue(file.path))
    }

    companion object {
        const val SHARE = "books"
    }
}
