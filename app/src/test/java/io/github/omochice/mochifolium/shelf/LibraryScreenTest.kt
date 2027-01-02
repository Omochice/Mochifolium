package io.github.omochice.mochifolium.shelf

import android.os.Looper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
// Otherwise every letter is one pixel wide, and no title is ever too long.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibraryScreenTest {
    @Test
    fun `books with the same title are told apart by their format`() {
        val shown =
            textsOfTiles(
                bookOf(id = 1, mediaType = "application/epub+zip"),
                bookOf(id = 2, mediaType = "application/pdf"),
            )

        assertEquals(
            listOf(listOf("EPUB"), listOf("PDF")),
            shown.map { texts -> texts.filter { it in FORMATS } },
        )
    }

    @Test
    fun `a long title in place of a cover stays clear of the format`() {
        val title = "Mosses, Liverworts and Hornworts ".repeat(10)
        val texts =
            show(bookOf(id = 1, mediaType = "application/pdf", title = title))
                .unmergedRootSemanticsNode
                .withDescendants()
                .toList()

        val format = texts.single { it.texts() == listOf("PDF") }
        val onCover = texts.first { it.texts() == listOf(title) }
        assertFalse(format.boundsInRoot.overlaps(onCover.boundsInRoot))
    }

    /** What each tile of the shelf says, in the order of the books. */
    private fun textsOfTiles(vararg books: ShelfItem): List<List<String>> =
        show(*books)
            .rootSemanticsNode
            .withDescendants()
            .map { it.texts() }
            .filter { it.isNotEmpty() }
            .toList()

    private fun show(vararg books: ShelfItem): SemanticsOwner {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            LibraryScreen(
                shelf = Shelf.EMPTY.copy(books = books.toList()),
                onOpenBook = {},
                onOpenFolder = {},
                contentPadding = PaddingValues(),
            )
        }
        shadowOf(Looper.getMainLooper()).idle()
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        return content.descendants.filterIsInstance<RootForTest>().first().semanticsOwner
    }

    private fun SemanticsNode.texts(): List<String> =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    private fun SemanticsNode.withDescendants(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.withDescendants() }

    private fun bookOf(id: Long, mediaType: String, title: String = "Field Guide to Moss") =
        ShelfItem(
            id = id,
            title = title,
            mediaType = mediaType,
            coverPath = null,
            totalProgression = null,
        )

    private companion object {
        val FORMATS = setOf("EPUB", "PDF")
    }
}
