package io.github.omochice.mochifolium.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.data.FolderSync
import io.github.omochice.mochifolium.smb.SmbConnector
import io.github.omochice.mochifolium.smb.SmbLogin
import io.github.omochice.mochifolium.smb.SmbLoginException
import io.github.omochice.mochifolium.smb.SmbPath
import io.github.omochice.mochifolium.smb.SmbServers
import io.github.omochice.mochifolium.smb.SmbUri
import io.github.omochice.mochifolium.smb.isHidden
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Why the server gave no answer that can be shown. */
enum class ConnectionError {
    /** No password was entered, and none is kept for this server. */
    PASSWORD_MISSING,

    /** The user name or the password is wrong. */
    LOGIN_REFUSED,

    /** The server or the folder could not be reached. */
    UNREACHABLE,
}

/** What the screen shows while a folder is being chosen. */
sealed interface NetworkFolderState {
    val isBusy: Boolean
    val error: ConnectionError?

    /** Asks for the server; [address] and [user] are those of the server added last. */
    data class Login(
        val address: String = "",
        val user: String = "",
        override val isBusy: Boolean = false,
        override val error: ConnectionError? = null,
    ) : NetworkFolderState

    /**
     * Shows the folders of the server.
     *
     * @param path the open folder, or null at the list of shared folders.
     * @param folders the names of the folders directly in it.
     */
    data class Browse(
        val path: SmbPath?,
        val folders: List<String>,
        override val isBusy: Boolean = false,
        override val error: ConnectionError? = null,
    ) : NetworkFolderState

    /** The folder is on the shelf; [isRead] tells whether its books are as well. */
    data class Added(val isRead: Boolean) : NetworkFolderState {
        override val isBusy: Boolean = false
        override val error: ConnectionError? = null
    }
}

/** Finds a folder on an SMB server and adds it to the shelf. */
class NetworkFolderViewModel(
    private val servers: SmbServers,
    private val connector: SmbConnector,
    private val folderSync: FolderSync,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow<NetworkFolderState>(NetworkFolderState.Login())

    /** What the screen shows. */
    val state: StateFlow<NetworkFolderState> = _state.asStateFlow()

    private var login: SmbLogin? = null
    private var serverId: Long = 0
    private var job: Job? = null

    init {
        viewModelScope.launch(ioDispatcher) {
            val last = servers.findServers().firstOrNull() ?: return@launch
            _state.compareAndSet(
                NetworkFolderState.Login(),
                NetworkFolderState.Login(last.address, last.user),
            )
        }
    }

    /**
     * Logs in and shows the shared folders.
     *
     * @param password when empty, the one kept for this server is used.
     */
    fun connect(address: String, user: String, password: String) {
        val host = address.trim().removePrefix("smb://").trimEnd('/')
        val form = NetworkFolderState.Login(host, user.trim())
        _state.value = form.copy(isBusy = true)
        run(onError = { form.copy(error = it) }) {
            val entered =
                if (password.isEmpty()) servers.findLogin(form.address, form.user)
                else SmbLogin(form.address, form.user, password)
            if (entered == null) {
                _state.value = form.copy(error = ConnectionError.PASSWORD_MISSING)
                return@run
            }
            val shares = connector.connect(entered) { it.shares() }
            // Kept only now that the server has accepted it.
            serverId = servers.save(entered)
            login = entered
            _state.value = NetworkFolderState.Browse(null, sorted(shares))
        }
    }

    /** Shows what is in the folder called [name]. */
    fun open(name: String) {
        val current = _state.value as? NetworkFolderState.Browse ?: return
        browse(current, current.path?.child(name) ?: SmbPath(name))
    }

    /** Shows the place one level up, which at the shared folders is the login. */
    fun goUp() {
        job?.cancel()
        val current = _state.value as? NetworkFolderState.Browse ?: return
        val path = current.path
        if (path == null) {
            _state.value = NetworkFolderState.Login(login?.address.orEmpty(), login?.user.orEmpty())
            return
        }
        browse(
            current,
            if (path.path.isEmpty()) null
            else path.copy(path = path.path.substringBeforeLast('/', "")),
        )
    }

    /** Adds the open folder to the shelf. */
    fun add() {
        val current = _state.value as? NetworkFolderState.Browse ?: return
        val path = current.path ?: return
        _state.value = current.copy(isBusy = true, error = null)
        val name = path.path.substringAfterLast('/').ifEmpty { path.share }
        run(onError = { current.copy(error = it) }) {
            val isRead = folderSync.add(SmbUri(serverId, path).toString(), name, BookSourceType.SMB)
            _state.value = NetworkFolderState.Added(isRead)
        }
    }

    private fun browse(from: NetworkFolderState.Browse, target: SmbPath?) {
        val entered = login ?: return
        _state.value = from.copy(isBusy = true, error = null)
        run(onError = { from.copy(isBusy = false, error = it) }) {
            val names =
                connector.connect(entered) { session ->
                    if (target == null) session.shares()
                    else session.list(target).filter { it.isFolder }.map { it.name }
                }
            _state.value = NetworkFolderState.Browse(target, sorted(names.filterNot(::isHidden)))
        }
    }

    private fun run(
        onError: (ConnectionError) -> NetworkFolderState,
        block: suspend () -> Unit,
    ) {
        job?.cancel()
        job =
            viewModelScope.launch(ioDispatcher) {
                try {
                    block()
                } catch (_: SmbLoginException) {
                    _state.value = onError(ConnectionError.LOGIN_REFUSED)
                } catch (_: IOException) {
                    _state.value = onError(ConnectionError.UNREACHABLE)
                }
            }
    }

    private fun sorted(names: List<String>) = names.sortedWith(String.CASE_INSENSITIVE_ORDER)
}
