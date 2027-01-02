package io.github.omochice.mochifolium.reader

/**
 * One line of the table of contents.
 *
 * @property depth how many chapters this one is nested in.
 * @property target null when the book does not say where the chapter is.
 */
internal data class Chapter(val title: String, val depth: Int, val target: ChapterTarget?)

/**
 * Where a chapter starts.
 *
 * @property order the page of a PDF, or the index of the file in an EPUB.
 * @property anchor the element of the file the chapter starts at, or null for its beginning.
 */
internal data class ChapterTarget(val order: Int, val anchor: String? = null)

/**
 * Finds the chapter being read.
 *
 * @param order the page or file being read, counted as in [ChapterTarget.order].
 * @param isReached whether a chapter that starts in that very page or file has begun yet.
 */
internal fun List<Chapter>.currentAt(
    order: Int,
    isReached: (ChapterTarget) -> Boolean,
): Chapter? {
    val begun = filter {
        val target = it.target
        target != null && (target.order < order || target.order == order && isReached(target))
    }
    val latest = begun.maxOfOrNull { it.target?.order ?: 0 }
    return begun.lastOrNull { it.target?.order == latest }
}

/**
 * Finds the chapter being read in a PDF, where several may start on the same page.
 *
 * @return the first of those, because the top of the page is what the reader sees.
 */
internal fun List<Chapter>.currentOnPage(page: Int): Chapter? =
    firstOrNull { it.target?.order == page } ?: currentAt(page) { false }
