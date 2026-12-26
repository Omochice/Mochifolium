package io.github.omochice.mochifolium.reader

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory
import org.readium.adapter.pdfium.navigator.PdfiumDefaults
import org.readium.adapter.pdfium.navigator.PdfiumEngineProvider
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.pdf.PdfNavigatorFactory
import org.readium.r2.navigator.pdf.PdfNavigatorFragment
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Publication

/** The navigator fragment to show and the factory that can instantiate it. */
internal class NavigatorSpec(
    val fragmentFactory: FragmentFactory,
    val fragmentClass: Class<out Fragment>,
)

/**
 * Chooses the navigator for the opened book's format.
 *
 * Display preferences are assembled here so per-book settings such as right-to-left reading can be
 * added in one place later.
 *
 * @return null when no navigator supports the publication.
 */
@OptIn(ExperimentalReadiumApi::class)
internal fun navigatorSpecFor(opened: OpenedBook): NavigatorSpec? {
    val publication = opened.publication
    return when {
        publication.conformsTo(Publication.Profile.EPUB) ->
            NavigatorSpec(
                EpubNavigatorFactory(publication)
                    .createFragmentFactory(
                        initialLocator = opened.initialLocator,
                        initialPreferences = EpubPreferences(scroll = true),
                    ),
                EpubNavigatorFragment::class.java,
            )
        publication.conformsTo(Publication.Profile.PDF) ->
            NavigatorSpec(
                PdfNavigatorFactory(
                        publication,
                        PdfiumEngineProvider(defaults = PdfiumDefaults(scroll = true)),
                    )
                    .createFragmentFactory(initialLocator = opened.initialLocator),
                PdfNavigatorFragment::class.java,
            )
        else -> null
    }
}
