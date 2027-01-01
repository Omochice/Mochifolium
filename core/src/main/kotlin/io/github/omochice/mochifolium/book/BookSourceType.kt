package io.github.omochice.mochifolium.book

/** Where a book's file is read from. */
enum class BookSourceType {
    /** A document granted through the Storage Access Framework with a persistable permission. */
    LOCAL_SAF,

    /** A file in a shared folder of a server, reached through SMB. */
    SMB,
}
