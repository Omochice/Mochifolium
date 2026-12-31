package io.github.omochice.mochifolium.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.mochifolium.data.BookEntity
import io.github.omochice.mochifolium.data.BookRepository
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
 * A download that has to finish before the book opens.
 *
 * @param progress from 0.0 to 1.0, or null before the first part has arrived.
 */
data class Download(val title: String, val progress: Float? = null)

/** Opens one book and records how far it has been read. */
class ReaderViewModel(
    private val bookId: Long,
    private val repository: BookRepository,
    private val bookSource: BookSource,
) : ViewModel() {
    private var opened: OpenedBook? = null
    private var opening: Deferred<OpenResult>? = null

    private val _download = MutableStateFlow<Download?>(null)

    /** The download being waited for, or null when there is none. */
    val download: StateFlow<Download?> = _download.asStateFlow()

    // Scrolling emits a locator for nearly every frame.
    // Only the last position matters, so writing each one would load the disk for nothing.
    private val progressSaver =
        DebouncedSaver<Locator>(viewModelScope, SAVE_DELAY_MS) { locator ->
            // The final flush runs while the screen closes and viewModelScope is being cancelled.
            // The write must still finish, or the last position would be lost.
            withContext(NonCancellable) { repository.saveProgress(bookId, locator) }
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
        val book = repository.findBook(bookId) ?: return OpenFailure.UNREADABLE
        val isReady = bookSource.isReady(book)
        if (!isReady) _download.value = Download(book.title)
        val publication = bookSource.open(book, ::onDownloaded)
        _download.value = null
        return if (publication == null) failureOf(book)
        else OpenedBook(publication, repository.loadLocator(bookId)).also { opened = it }
    }

    private suspend fun failureOf(book: BookEntity): OpenFailure =
        if (bookSource.isReady(book)) OpenFailure.UNREADABLE else OpenFailure.NOT_DOWNLOADED

    // Parts arrive in parallel, so a smaller number may be reported after a larger one.
    private fun onDownloaded(progress: Float) = _download.update {
        it?.copy(progress = maxOf(progress, it.progress ?: 0f))
    }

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

    private companion object {
        const val SAVE_DELAY_MS = 500L
    }
}
