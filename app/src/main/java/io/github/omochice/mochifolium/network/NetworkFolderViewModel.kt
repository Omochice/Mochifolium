package io.github.omochice.mochifolium.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.mochifolium.smb.OpenServer
import io.github.omochice.mochifolium.smb.SmbFolders
import io.github.omochice.mochifolium.smb.SmbLoginException
import io.github.omochice.mochifolium.smb.SmbPath
import io.github.omochice.mochifolium.smb.serverAddressIn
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
    private val folders: SmbFolders,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow<NetworkFolderState>(NetworkFolderState.Login())

    /** What the screen shows. */
    val state: StateFlow<NetworkFolderState> = _state.asStateFlow()

    private var server: OpenServer? = null
    private var job: Job? = null

    init {
        viewModelScope.launch(ioDispatcher) {
            val last = folders.lastServer() ?: return@launch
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
        val form = NetworkFolderState.Login(serverAddressIn(address), user.trim())
        _state.value = form.copy(isBusy = true)
        run(onError = { form.copy(error = it) }) {
            val opened = folders.logIn(form.address, form.user, password)
            if (opened == null) {
                _state.value = form.copy(error = ConnectionError.PASSWORD_MISSING)
                return@run
            }
            server = opened
            _state.value = NetworkFolderState.Browse(null, opened.shares)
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
        if (current.path == null) {
            val login = server?.login
            _state.value = NetworkFolderState.Login(login?.address.orEmpty(), login?.user.orEmpty())
            return
        }
        browse(current, current.path.parent)
    }

    /** Adds the open folder to the shelf. */
    fun add() {
        val current = _state.value as? NetworkFolderState.Browse ?: return
        val path = current.path ?: return
        _state.value = current.copy(isBusy = true, error = null)
        run(onError = { current.copy(error = it) }) {
            val isRead = folders.add(checkNotNull(server), path)
            _state.value = NetworkFolderState.Added(isRead)
        }
    }

    private fun browse(from: NetworkFolderState.Browse, target: SmbPath?) {
        val opened = server ?: return
        _state.value = from.copy(isBusy = true, error = null)
        run(onError = { from.copy(isBusy = false, error = it) }) {
            _state.value = NetworkFolderState.Browse(target, folders.foldersIn(opened, target))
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
}
