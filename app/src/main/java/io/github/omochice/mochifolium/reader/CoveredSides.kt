package io.github.omochice.mochifolium.reader

import androidx.core.graphics.Insets

/**
 * What the system covers at each side of the screen, in pixels.
 *
 * @property all by the system bars or the display cutout.
 * @property cutout left empty at the left and right for the display cutout alone.
 */
internal data class CoveredSides(val all: Insets = Insets.NONE, val cutout: Insets = Insets.NONE)
