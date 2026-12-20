package io.github.omochice.bookreader.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.omochice.bookreader.data.BookRepository
import io.github.omochice.bookreader.readium.BookSource
import kotlinx.coroutines.launch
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

    /**
     * Opens the book once; later calls, such as after a configuration change, reuse it.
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
        viewModelScope.launch { repository.saveProgress(bookId, locator) }
    }

    override fun onCleared() {
        opened?.publication?.close()
    }
}
