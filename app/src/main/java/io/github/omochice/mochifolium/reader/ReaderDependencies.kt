package io.github.omochice.mochifolium.reader

import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.readium.BookSource

/** What the screens of the reader need from the application they run in. */
interface ReaderDependencies {
    val repository: BookRepository
    val bookSource: BookSource
}
