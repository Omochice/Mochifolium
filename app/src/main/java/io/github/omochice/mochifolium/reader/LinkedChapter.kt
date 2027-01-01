package io.github.omochice.mochifolium.reader

import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication

/** A chapter with what Readium needs to go there. */
internal class LinkedChapter(val chapter: Chapter, val link: Link)

/** @return every chapter at every depth, in the order of the table of contents. */
internal fun Publication.linkedChapters(): List<LinkedChapter> {
    val targetOf = if (conformsTo(Publication.Profile.PDF)) ::pdfTargetOf else ::epubTargetOf
    fun flatten(links: List<Link>, depth: Int): List<LinkedChapter> = links.flatMap { link ->
        val title = link.title?.trim().orEmpty()
        val own =
            if (title.isEmpty()) emptyList()
            else listOf(LinkedChapter(Chapter(title, depth, targetOf(link)), link))
        own + flatten(link.children, depth + own.size)
    }
    return flatten(tableOfContents, depth = 0)
}

/** @return the index of the file [link] leads to, or null when it is not part of the text. */
internal fun Publication.fileIndexOf(link: Link): Int? {
    val file = link.url().removeFragment()
    return readingOrder.indexOfFirst { it.url().isEquivalent(file) }.takeIf { it >= 0 }
}

private fun Publication.epubTargetOf(link: Link): ChapterTarget? =
    fileIndexOf(link)?.let { ChapterTarget(it, link.url().fragment?.ifEmpty { null }) }

private fun Publication.pdfTargetOf(link: Link): ChapterTarget? =
    link
        .url()
        .fragment
        ?.removePrefix("page=")
        ?.toIntOrNull()
        ?.takeIf { it > 0 }
        ?.let(::ChapterTarget)
