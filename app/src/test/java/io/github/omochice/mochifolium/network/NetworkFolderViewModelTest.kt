package io.github.omochice.mochifolium.network

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.FolderSync
import io.github.omochice.mochifolium.data.ShelfLocation
import io.github.omochice.mochifolium.data.ShelfRepository
import io.github.omochice.mochifolium.smb.BookCopies
import io.github.omochice.mochifolium.smb.FakeNas
import io.github.omochice.mochifolium.smb.MemoryPasswordStore
import io.github.omochice.mochifolium.smb.MemoryServerStore
import io.github.omochice.mochifolium.smb.SmbFolders
import io.github.omochice.mochifolium.smb.SmbLogin
import io.github.omochice.mochifolium.smb.SmbPath
import io.github.omochice.mochifolium.smb.SmbServers
import io.github.omochice.mochifolium.smb.SmbStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NetworkFolderViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AppDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    private val servers = SmbServers(MemoryServerStore(), MemoryPasswordStore())
    private val nas = FakeNas()
    private val shelf = ShelfRepository(database.shelfDao(), BookRepository(database.bookDao()))
    private val viewModel by lazy {
        val storage = SmbStorage(servers, nas, BookCopies(folder.root, Long.MAX_VALUE))
        val sync = FolderSync(shelf, BookFiles { storage })
        NetworkFolderViewModel(
            SmbFolders(servers, nas) { uri, name -> sync.add(uri, name, BookSourceType.SMB) }
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
    }

    @Test
    fun `a chosen folder is added to the shelf with its books`() = runTest {
        nas.files = mapOf("comics/A/vol1.pdf" to "1", "novels/b.epub" to "1")

        viewModel.connect("smb://nas/", "reader", "secret")
        assertEquals(NetworkFolderState.Browse(null, listOf(FakeNas.SHARE)), settled())
        viewModel.open(FakeNas.SHARE)
        assertEquals(
            NetworkFolderState.Browse(SmbPath(FakeNas.SHARE), listOf("comics", "novels")),
            settled(),
        )
        viewModel.open("comics")
        settled()
        viewModel.add()
        assertEquals(NetworkFolderState.Added(isRead = true), settled())

        val added = shelf.observeShelf(ShelfLocation.Root).first().folders.single()
        assertEquals("comics", added.name)
        val inside = shelf.observeShelf(added.location.child("A")).first()
        assertEquals(listOf("vol1"), inside.books.map { it.title })
    }

    @Test
    fun `going up leads through the shared folders back to the login`() = runTest {
        nas.files = mapOf("comics/a.pdf" to "1")
        viewModel.connect("nas", "reader", "secret")
        settled()
        viewModel.open(FakeNas.SHARE)
        settled()

        viewModel.goUp()
        assertEquals(NetworkFolderState.Browse(null, listOf(FakeNas.SHARE)), settled())
        viewModel.goUp()
        assertEquals(NetworkFolderState.Login("nas", "reader"), settled())
    }

    @Test
    fun `a refused login is told and not kept`() = runTest {
        nas.password = "secret"

        viewModel.connect("nas", "reader", "wrong")

        assertEquals(ConnectionError.LOGIN_REFUSED, settled().error)
        assertEquals(emptyList<String>(), servers.findServers().map { it.address })
    }

    @Test
    fun `an empty password stands for the one kept for the server`() = runTest {
        nas.password = "secret"
        servers.save(SmbLogin("nas", "reader", "secret"))

        viewModel.connect("nas", "reader", "")
        assertEquals(NetworkFolderState.Browse(null, listOf(FakeNas.SHARE)), settled())

        viewModel.connect("other", "reader", "")
        assertEquals(ConnectionError.PASSWORD_MISSING, settled().error)
    }

    @Test
    fun `a folder that cannot be opened leaves the former one on the screen`() = runTest {
        viewModel.connect("nas", "reader", "secret")
        val shares = settled() as NetworkFolderState.Browse

        nas.isAway = true
        viewModel.open(FakeNas.SHARE)

        assertEquals(shares.copy(error = ConnectionError.UNREACHABLE), settled())
    }

    @Test
    fun `the server added last is suggested`() = runTest {
        servers.save(SmbLogin("old", "reader", "a"))
        servers.save(SmbLogin("new", "reader", "b"))

        val suggested = viewModel.state.first { it != NetworkFolderState.Login() }

        assertEquals(NetworkFolderState.Login("new", "reader"), suggested)
    }

    private suspend fun settled(): NetworkFolderState = viewModel.state.first { !it.isBusy }
}
