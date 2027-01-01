package io.github.omochice.mochifolium.reader

import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication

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
internal data class ChapterTarget(val link: Link, val order: Int, val anchor: String? = null)

/** @return every chapter at every depth, in the order of the table of contents. */
internal fun Publication.chapters(): List<Chapter> {
    val targetOf = if (conformsTo(Publication.Profile.PDF)) ::pdfTargetOf else ::epubTargetOf
    fun flatten(links: List<Link>, depth: Int): List<Chapter> = links.flatMap { link ->
        val title = link.title?.trim().orEmpty()
        val own =
            if (title.isEmpty()) emptyList() else listOf(Chapter(title, depth, targetOf(link)))
        own + flatten(link.children, depth + own.size)
    }
    return flatten(tableOfContents, depth = 0)
}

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

/** @return the index of the file [link] leads to, or null when it is not part of the text. */
internal fun Publication.fileIndexOf(link: Link): Int? {
    val file = link.url().removeFragment()
    return readingOrder.indexOfFirst { it.url().isEquivalent(file) }.takeIf { it >= 0 }
}

private fun Publication.epubTargetOf(link: Link): ChapterTarget? =
    fileIndexOf(link)?.let { ChapterTarget(link, it, link.url().fragment?.ifEmpty { null }) }

private fun Publication.pdfTargetOf(link: Link): ChapterTarget? =
    link
        .url()
        .fragment
        ?.removePrefix("page=")
        ?.toIntOrNull()
        ?.takeIf { it > 0 }
        ?.let { ChapterTarget(link, it) }
