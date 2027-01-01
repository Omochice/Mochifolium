package io.github.omochice.mochifolium.reader

import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.readium.BookSource

/** What the screens of the reader need from the application they run in. */
interface ReaderDependencies {
    val readerStore: ReaderStore
    val bookFiles: BookFiles
    val bookSource: BookSource
}
