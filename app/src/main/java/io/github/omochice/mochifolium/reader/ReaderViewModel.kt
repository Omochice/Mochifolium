package io.github.omochice.mochifolium.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.readium.BookSource
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

/** What came of opening a book. */
sealed interface OpenResult

/** An opened publication with the position to start reading from. */
class OpenedBook(val publication: Publication, val initialLocator: Locator?) : OpenResult

/** Why a book could not be opened. */
enum class OpenFailure : OpenResult {
    /** The book is not on the shelf, or its file is gone or cannot be parsed. */
    UNREADABLE,

    /** The file could not be downloaded. */
    NOT_DOWNLOADED,
}

/**
 * Opens one book and records how far it has been read.
 *
 * @param clock returns the current time in epoch milliseconds.
 * @param saveDelayMillis how long the reading position must stay unchanged before it is saved.
 */
class ReaderViewModel(
    private val bookId: Long,
    private val store: ReaderStore,
    private val files: BookFiles,
    private val bookSource: BookSource,
    clock: () -> Long = System::currentTimeMillis,
    saveDelayMillis: Long = 500,
) : ViewModel() {
    private var opened: OpenedBook? = null
    private var opening: Deferred<OpenResult>? = null

    private val _download = MutableStateFlow<Download?>(null)

    /** The download being waited for, or null when there is none. */
    val download: StateFlow<Download?> = _download.asStateFlow()

    // Scrolling emits a locator for nearly every frame.
    // Only the last position matters, so writing each one would load the disk for nothing.
    private val progressSaver =
        DebouncedSaver<Locator>(viewModelScope, saveDelayMillis) { locator ->
            // The final flush runs while the screen closes and viewModelScope is being cancelled.
            // The write must still finish, or the last position would be lost.
            withContext(NonCancellable) {
                store.savePosition(bookId, locator.toKeptPosition(), readAt = clock())
            }
        }

    /**
     * Opens the book once; later calls, such as after a configuration change, reuse it.
     *
     * A reused book starts at the current reading position.
     */
    suspend fun open(): OpenResult {
        opened?.let {
            return it
        }
        // Not in the scope of the caller, because a rotation would start the download over.
        val current = opening ?: viewModelScope.async { load() }.also { opening = it }
        return current.await()
    }

    private suspend fun load(): OpenResult {
        val book = store.findBook(bookId) ?: return OpenFailure.UNREADABLE
        val isReady = files.isReady(book)
        if (!isReady) _download.value = Download(book.title)
        val publication = bookSource.open(book, ::onDownloaded)
        _download.value = null
        return if (publication == null) failureOf(book)
        else OpenedBook(publication, store.findPosition(bookId)?.toLocator()).also { opened = it }
    }

    private suspend fun failureOf(book: Book): OpenFailure =
        if (files.isReady(book)) OpenFailure.UNREADABLE else OpenFailure.NOT_DOWNLOADED

    private fun onDownloaded(progress: Float) = _download.update { it?.reaching(progress) }

    /** Records [locator] as the current reading position. */
    fun onLocatorChanged(locator: Locator) {
        opened = opened?.let { OpenedBook(it.publication, locator) }
        progressSaver.update(locator)
    }

    /** Saves the latest position now, for when the screen is no longer visible. */
    fun flushProgress() = progressSaver.flush()

    override fun onCleared() {
        opened?.publication?.close()
    }
}
