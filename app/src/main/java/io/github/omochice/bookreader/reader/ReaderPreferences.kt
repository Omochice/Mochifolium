package io.github.omochice.bookreader.reader

import org.readium.r2.navigator.epub.EpubPreferences

/**
 * Display preferences for EPUB.
 *
 * Kept in one place so per-book settings such as right-to-left reading can be added here later.
 */
@OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)
internal fun epubPreferences(): EpubPreferences = EpubPreferences(scroll = true)
