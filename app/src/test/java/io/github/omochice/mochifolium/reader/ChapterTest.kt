package io.github.omochice.mochifolium.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChapterTest {
    @Test
    fun `nested chapters are listed in reading order with their depth`() {
        val chapters =
            epub(
                    link("a.xhtml", "Part One", link("b.xhtml", "Rain", link("b.xhtml#x", "Roof"))),
                    link("c.xhtml", "Part Two"),
                )
                .chapters()

        assertEquals(
            listOf("Part One" to 0, "Rain" to 1, "Roof" to 2, "Part Two" to 0),
            chapters.map { it.title to it.depth },
        )
    }

    @Test
    fun `a chapter without a title is left out but its children are kept`() {
        val chapters = epub(link("a.xhtml", " ", link("b.xhtml", "Rain"))).chapters()

        assertEquals(listOf("Rain"), chapters.map { it.title })
    }

    @Test
    fun `a chapter that leads outside the text has no target`() {
        val chapters = epub(link("#", "Heading"), link("a.xhtml", "Rain")).chapters()

        assertEquals(listOf(true, false), chapters.map { it.target == null })
    }

    @Test
    fun `a PDF chapter without a page has no target`() {
        val chapters =
            pdf(
                    link("book.pdf#page=null", "Unknown"),
                    link("book.pdf#page=0", "Nowhere"),
                    link("book.pdf#page=3", "Rain"),
                )
                .chapters()

        assertEquals(listOf(null, null, 3), chapters.map { it.target?.order })
    }

    @Test
    fun `the current chapter is the last one that started in an earlier file`() {
        val chapters =
            epub(link("a.xhtml", "One"), link("a.xhtml#x", "Two"), link("c.xhtml", "Three"))
                .chapters()

        assertEquals("Two", chapters.currentAt(order = 1) { false }?.title)
    }

    @Test
    fun `chapters of the current file count only once they are reached`() {
        val chapters =
            epub(link("a.xhtml", "One"), link("b.xhtml#x", "Two"), link("b.xhtml#y", "Three"))
                .chapters()

        assertEquals("One", chapters.currentAt(order = 1) { false }?.title)
        assertEquals("Two", chapters.currentAt(order = 1) { it.anchor == "x" }?.title)
        assertEquals("Three", chapters.currentAt(order = 1) { true }?.title)
    }

    @Test
    fun `there is no current chapter before the first one`() {
        assertNull(epub(link("b.xhtml", "One")).chapters().currentAt(order = 0) { true })
    }

    @Test
    fun `the first of several chapters on one page of a PDF is the current one`() {
        val chapters =
            pdf(
                    link("book.pdf#page=1", "One"),
                    link("book.pdf#page=3", "Two"),
                    link("book.pdf#page=3", "Three"),
                )
                .chapters()

        assertEquals("One", chapters.currentOnPage(2)?.title)
        assertEquals("Two", chapters.currentOnPage(3)?.title)
        assertEquals("Three", chapters.currentOnPage(4)?.title)
    }

    private fun Publication.chapters() = linkedChapters().map { it.chapter }

    private fun link(href: String, title: String, vararg children: Link) =
        Link(href = Url(href)!!, title = title, children = children.toList())

    private fun epub(vararg contents: Link) =
        publication(
            Publication.Profile.EPUB,
            listOf("a.xhtml", "b.xhtml", "c.xhtml").map {
                Link(href = Url(it)!!, mediaType = MediaType.XHTML)
            },
            contents.toList(),
        )

    private fun pdf(vararg contents: Link) =
        publication(
            Publication.Profile.PDF,
            listOf(Link(href = Url("book.pdf")!!, mediaType = MediaType.PDF)),
            contents.toList(),
        )

    private fun publication(
        profile: Publication.Profile,
        readingOrder: List<Link>,
        contents: List<Link>,
    ) =
        Publication(
            Manifest(
                metadata = Metadata(conformsTo = setOf(profile)),
                readingOrder = readingOrder,
                tableOfContents = contents,
            )
        )
}
