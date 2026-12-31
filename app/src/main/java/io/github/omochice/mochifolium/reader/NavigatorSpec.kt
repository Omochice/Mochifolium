package io.github.omochice.mochifolium.reader

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory
import com.github.barteksc.pdfviewer.PDFView
import org.readium.adapter.pdfium.navigator.PdfiumDefaults
import org.readium.adapter.pdfium.navigator.PdfiumEngineProvider
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.epub.css.RsProperties
import org.readium.r2.navigator.pdf.PdfNavigatorFactory
import org.readium.r2.navigator.pdf.PdfNavigatorFragment
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Layout
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication

/**
 * The navigator fragment to show and the factory that can instantiate it.
 *
 * @property swipedChapters the chapters the app turns by a swipe, empty when the navigator does it.
 * @property scrollsBehindStatusBar whether the page itself leaves room for the status bar at its
 *   start.
 */
internal class NavigatorSpec(
    val fragmentFactory: FragmentFactory,
    val fragmentClass: Class<out Fragment>,
    val swipedChapters: List<Link> = emptyList(),
    val scrollsBehindStatusBar: Boolean = false,
)

/**
 * Chooses the navigator for the opened book's format.
 *
 * Display preferences are assembled here so per-book settings such as right-to-left reading can be
 * added in one place later.
 *
 * @param coveredTopInDp the height of the status bar above the page.
 * @return null when no navigator supports the publication.
 */
@OptIn(ExperimentalReadiumApi::class)
internal fun navigatorSpecFor(opened: OpenedBook, coveredTopInDp: Float): NavigatorSpec? {
    val publication = opened.publication
    return when {
        publication.conformsTo(Publication.Profile.EPUB) -> epubSpecFor(opened, coveredTopInDp)
        publication.conformsTo(Publication.Profile.PDF) ->
            NavigatorSpec(
                PdfNavigatorFactory(
                        publication,
                        PdfiumEngineProvider(
                            defaults = PdfiumDefaults(scroll = true),
                            listener = PageWidthFitter,
                        ),
                    )
                    .createFragmentFactory(initialLocator = opened.initialLocator),
                PdfNavigatorFragment::class.java,
            )
        else -> null
    }
}

/** Makes every page of a PDF as wide as the screen. */
@OptIn(ExperimentalReadiumApi::class)
private object PageWidthFitter : PdfiumEngineProvider.Listener {
    // Not left to Readium, which zooms the whole book until the page it opens at fills the screen.
    // Any wider page would then stick out sideways.
    override fun onConfigurePdfView(configurator: PDFView.Configurator) {
        configurator.fitEachPage(true)
    }
}

@OptIn(ExperimentalReadiumApi::class)
private fun epubSpecFor(opened: OpenedBook, coveredTopInDp: Float): NavigatorSpec {
    val factory = EpubNavigatorFactory(opened.publication)
    val preferences = EpubPreferences(scroll = true)
    // Vertical text is read by scrolling sideways, and only Readium knows when it reached an edge.
    val scrollsDown =
        opened.publication.metadata.layout != Layout.FIXED &&
            !factory.createPreferencesEditor(preferences).verticalText.effectiveValue
    return NavigatorSpec(
        factory.createFragmentFactory(
            initialLocator = opened.initialLocator,
            initialPreferences = preferences,
            // Readium takes any drift of the finger for a swipe, and that cannot be tuned.
            configuration =
                EpubNavigatorFragment.Configuration(
                    readiumCssRsProperties =
                        if (scrollsDown)
                            RsProperties(overrides = mapOf("padding-top" to "${coveredTopInDp}px"))
                        else RsProperties(),
                    disablePageTurnsWhileScrolling = scrollsDown,
                    // Readium would pad for the display cutout on top of the padding of this app.
                    shouldApplyInsetsPadding = false,
                ),
        ),
        EpubNavigatorFragment::class.java,
        scrollsBehindStatusBar = scrollsDown,
        swipedChapters = if (scrollsDown) opened.publication.readingOrder else emptyList(),
    )
}
