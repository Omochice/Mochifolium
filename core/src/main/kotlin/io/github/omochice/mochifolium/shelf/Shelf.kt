package io.github.omochice.mochifolium.shelf

/** A place on the shelf: the top, or a directory inside an added folder. */
sealed interface ShelfLocation {
    /** The place one level up, or null at the top. */
    val parent: ShelfLocation?

    /** Books picked on their own, and the added folders. */
    data object Root : ShelfLocation {
        override val parent: ShelfLocation? = null
    }

    /** @param relativeDir path from the folder, separated by `/`; empty at the folder itself. */
    data class InFolder(val folderId: Long, val relativeDir: String = "") : ShelfLocation {
        override val parent: ShelfLocation
            get() =
                if (relativeDir.isEmpty()) Root
                else InFolder(folderId, relativeDir.substringBeforeLast('/', ""))

        /** The subfolder [name] directly under this place. */
        fun child(name: String): InFolder =
            copy(relativeDir = if (relativeDir.isEmpty()) name else "$relativeDir/$name")
    }
}

/** A folder shown on the shelf that leads to [location]. */
data class ShelfFolder(val name: String, val location: ShelfLocation.InFolder)

/**
 * What the shelf shows at one [ShelfLocation].
 *
 * @param title the path of the place, or null at the top.
 * @param name the last part of the path, or null at the top.
 * @param unreadyBookIds the books that cannot be opened without waiting for their file.
 */
data class Shelf(
    val title: String?,
    val folders: List<ShelfFolder>,
    val books: List<ShelfItem>,
    val name: String? = null,
    val unreadyBookIds: Set<Long> = emptySet(),
) {
    companion object {
        /** A shelf with nothing on it. */
        val EMPTY = Shelf(title = null, folders = emptyList(), books = emptyList())
    }
}

/**
 * @param dirs every directory holding a book, as paths relative to the folder.
 * @return the names of the directories directly under [parent], sorted by name.
 */
internal fun childDirs(dirs: Collection<String>, parent: String): List<String> {
    val prefix = if (parent.isEmpty()) "" else "$parent/"
    return dirs
        .filter { it.startsWith(prefix) && it.length > prefix.length }
        .map { it.removePrefix(prefix).substringBefore('/') }
        .distinct()
        .sortedWith(String.CASE_INSENSITIVE_ORDER)
}
