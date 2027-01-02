package io.github.omochice.mochifolium.data

import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.shelf.ShelfRepository

/** A shelf kept in this database. */
internal fun AppDatabase.shelf(
    clock: () -> Long = System::currentTimeMillis,
    isReady: suspend (Book) -> Boolean = { true },
): ShelfRepository =
    ShelfRepository(
        RoomShelfStore(bookDao(), shelfDao()),
        RoomShelfContents(bookDao(), shelfDao()),
        clock,
        isReady,
    )
