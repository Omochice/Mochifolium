package io.github.omochice.mochifolium.reader

import org.json.JSONObject
import org.readium.r2.shared.publication.Locator

/** @return the form in which this place is kept. */
internal fun Locator.toKeptPosition(): KeptPosition =
    KeptPosition(toJSON().toString(), locations.totalProgression)

/** @return the place in the book, or null when Readium does not understand it. */
internal fun KeptPosition.toLocator(): Locator? = Locator.fromJSON(JSONObject(place))
