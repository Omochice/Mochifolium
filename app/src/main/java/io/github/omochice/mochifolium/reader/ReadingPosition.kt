package io.github.omochice.mochifolium.reader

import android.view.ViewGroup
import androidx.core.view.descendants
import com.github.barteksc.pdfviewer.PDFView
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.VisualNavigator
import org.readium.r2.shared.publication.Locator

/**
 * A place in the open book that can be returned to.
 *
 * @property scrolled how far a PDF is scrolled, from 0.0 to 1.0, because its locator only tells the
 *   page.
 */
internal class ReadingPosition(val locator: Locator, val scrolled: Float?)

/** Where the reader is now. */
internal val Navigator.readingPosition: ReadingPosition
    get() = ReadingPosition(currentLocator.value, pdfView()?.positionOffset)

/** Shows [position] again. */
internal fun Navigator.returnTo(position: ReadingPosition) {
    val view = pdfView()
    if (view != null && position.scrolled != null) view.positionOffset = position.scrolled
    else go(position.locator)
}

private fun Navigator.pdfView(): PDFView? =
    ((this as? VisualNavigator)?.publicationView as? ViewGroup)
        ?.descendants
        ?.filterIsInstance<PDFView>()
        ?.firstOrNull()
