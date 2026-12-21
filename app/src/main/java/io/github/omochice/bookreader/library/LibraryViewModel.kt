package io.github.omochice.bookreader.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.bookreader.data.BookRepository
import io.github.omochice.bookreader.data.SafBookImporter
import io.github.omochice.bookreader.data.ShelfItem
import io.github.omochice.bookreader.data.ShelfRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State of the shelf screen.
 *
 * @param fillMissingCovers stores the covers of the books that do not have one yet.
 */
class LibraryViewModel(
    private val repository: BookRepository,
    shelfRepository: ShelfRepository,
    private val importer: SafBookImporter,
    private val fillMissingCovers: suspend () -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    /** Books on the shelf, most recently added first. */
    val shelf: StateFlow<List<ShelfItem>> =
        shelfRepository
            .observeShelf()
            .map { it.books }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        // Books added before covers were stored, or whose cover failed last time, get one here.
        viewModelScope.launch(ioDispatcher) { fillMissingCovers() }
    }

    /** Adds the picked document to the shelf; unsupported documents are skipped. */
    fun addBook(uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            importer.import(uri)?.let { repository.addBook(it) }
            fillMissingCovers()
        }
    }

    private companion object {
        /** Keeps the query alive across configuration changes, which finish well within this. */
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
