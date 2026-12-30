package io.github.omochice.mochifolium.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.readium.BookSource
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

/** An opened publication with the position to start reading from. */
class OpenedBook(val publication: Publication, val initialLocator: Locator?)

/** Opens one book and records how far it has been read. */
class ReaderViewModel(
    private val bookId: Long,
    private val repository: BookRepository,
    private val bookSource: BookSource,
) : ViewModel() {
    private var opened: OpenedBook? = null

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
     *
     * @return null when the book is not on the shelf or its file cannot be opened.
     */
    suspend fun open(): OpenedBook? = opened ?: load()?.also { opened = it }

    private suspend fun load(): OpenedBook? {
        val publication = repository.findBook(bookId)?.let { bookSource.open(it) } ?: return null
        return OpenedBook(publication, repository.loadLocator(bookId))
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
