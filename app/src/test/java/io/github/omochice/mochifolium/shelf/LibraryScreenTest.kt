package io.github.omochice.mochifolium.shelf

import android.os.Looper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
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

    /** What each tile of the shelf says, in the order of the books. */
    private fun textsOfTiles(vararg books: ShelfItem): List<List<String>> {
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
        val compose = content.descendants.filterIsInstance<RootForTest>().first()
        return compose.semanticsOwner.rootSemanticsNode
            .withDescendants()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.Text) }
            .map { texts -> texts.map { it.text } }
            .toList()
    }

    private fun SemanticsNode.withDescendants(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.withDescendants() }

    private fun bookOf(id: Long, mediaType: String) =
        ShelfItem(
            id = id,
            title = "Field Guide to Moss",
            mediaType = mediaType,
            coverPath = null,
            totalProgression = null,
        )

    private companion object {
        val FORMATS = setOf("EPUB", "PDF")
    }
}
