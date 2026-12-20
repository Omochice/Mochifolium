package io.github.omochice.bookreader.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.bookreader.data.BookRepository
import io.github.omochice.bookreader.data.ShelfItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** State of the shelf screen. */
class LibraryViewModel(repository: BookRepository) : ViewModel() {
    /** Books on the shelf, most recently added first. */
    val shelf: StateFlow<List<ShelfItem>> =
        repository
            .observeShelf()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private companion object {
        /** Keeps the query alive across configuration changes, which finish well within this. */
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
