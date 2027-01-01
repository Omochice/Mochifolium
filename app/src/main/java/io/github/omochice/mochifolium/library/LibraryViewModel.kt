package io.github.omochice.mochifolium.library

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.SafBookImporter
import io.github.omochice.mochifolium.shelf.FolderSync
import io.github.omochice.mochifolium.shelf.Shelf
import io.github.omochice.mochifolium.shelf.ShelfItem
import io.github.omochice.mochifolium.shelf.ShelfLocation
import io.github.omochice.mochifolium.shelf.ShelfRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State of the shelf screen.
 *
 * @param fillMissingCovers stores the covers of the books that do not have one yet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val repository: BookRepository,
    private val shelfRepository: ShelfRepository,
    private val importer: SafBookImporter,
    private val folderSync: FolderSync,
    private val fillMissingCovers: suspend () -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _location = MutableStateFlow<ShelfLocation>(ShelfLocation.Root)

    /** The place on the shelf being shown. */
    val location: StateFlow<ShelfLocation> = _location.asStateFlow()

    /** What the shelf shows at [location]. */
    val shelf: StateFlow<Shelf> =
        _location
            .flatMapLatest { shelfRepository.observeShelf(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), Shelf.EMPTY)

    /** The book to continue, or null when no book has been read. */
    val lastRead: StateFlow<ShelfItem?> =
        repository
            .observeLastRead()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        // Files may have changed while the app was closed, and new books need covers.
        viewModelScope.launch(ioDispatcher) {
            repository.syncPickedBooks { importer.exists(Uri.parse(it)) }
            folderSync.syncAll()
            shelfRepository.refreshReadiness()
            fillMissingCovers()
        }
    }

    /** Shows which books have been downloaded since, with their covers. */
    fun onShown() {
        viewModelScope.launch(ioDispatcher) {
            shelfRepository.refreshReadiness()
            fillMissingCovers()
        }
    }

    /** Shows the shelf at [target]. */
    fun open(target: ShelfLocation) {
        _location.value = target
    }

    /** Shows the place one level up; does nothing at the top. */
    fun goUp() {
        _location.value.parent?.let { _location.value = it }
    }

    /** Adds the picked document to the shelf; unsupported documents are skipped. */
    fun addBook(uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            importer.import(uri)?.let { repository.addBook(it) }
            fillMissingCovers()
        }
    }

    /** Adds the picked folder and every supported file under it to the shelf. */
    fun addFolder(treeUri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            try {
                folderSync.add(treeUri.toString(), importer.takeFolder(treeUri))
            } catch (e: SecurityException) {
                Log.w(TAG, "Cannot keep access to $treeUri", e)
                return@launch
            }
            fillMissingCovers()
        }
    }

    private companion object {
        const val TAG = "LibraryViewModel"

        /** Keeps the query alive across configuration changes, which finish well within this. */
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
