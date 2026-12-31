package io.github.omochice.mochifolium.reader

import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.shared.publication.Layout
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url

/**
 * Finds and changes the chapter shown by a navigator.
 *
 * @param coveredTopInDp how much of the page the status bar covers.
 */
internal class TableOfContents(
    private val publication: Publication,
    private val navigator: Navigator,
    private val coveredTopInDp: Float,
) {
    /** Empty when the book has no table of contents. */
    val chapters: List<Chapter> = publication.chapters()

    // Each file is a single page then, so there is nothing to scroll to.
    private val isFixedLayout = publication.metadata.layout == Layout.FIXED

    /** Where the reader is now. */
    val position: ReadingPosition
        get() = navigator.readingPosition

    /** @return null when the reader is before the first chapter. */
    suspend fun currentChapter(): Chapter? {
        val locator = navigator.currentLocator.value
        return if (navigator is EpubNavigatorFragment) chapterInFile(navigator, locator.href)
        else locator.locations.position?.let(::chapterOnPage)
    }

    private fun chapterOnPage(page: Int): Chapter? {
        val first = chapters.firstOrNull { it.target?.order == page }
        return chapters.currentAt(page) { it == first?.target }
    }

    private suspend fun chapterInFile(navigator: EpubNavigatorFragment, href: Url): Chapter? =
        publication.fileIndexOf(Link(href = href))?.let { file ->
            val anchors =
                chapters
                    .mapNotNull { it.target }
                    .filter { it.order == file }
                    .mapNotNull { it.anchor }
            // A page that is still loading must not keep the list from opening.
            val reached =
                withTimeoutOrNull(ANSWER_LIMIT_MS) { navigator.reachedAnchors(anchors) }.orEmpty()
            chapters.currentAt(file) { isFixedLayout || it.anchor == null || it.anchor in reached }
        }

    /** Shows the start of a chapter. */
    suspend fun goTo(target: ChapterTarget) {
        navigator.go(target.link)
        if (navigator is EpubNavigatorFragment && target.anchor != null && !isFixedLayout) {
            withTimeoutOrNull(LOADING_LIMIT_MS) {
                while (!navigator.finishJumpTo(target.anchor, coveredTopInDp)) delay(RETRY_DELAY_MS)
            }
        }
    }

    /** Returns to a [position] from before a jump. */
    fun goBack(position: ReadingPosition) {
        navigator.returnTo(position)
    }

    private companion object {
        const val ANSWER_LIMIT_MS = 500L
        const val LOADING_LIMIT_MS = 2_000L
        const val RETRY_DELAY_MS = 50L
    }
}
