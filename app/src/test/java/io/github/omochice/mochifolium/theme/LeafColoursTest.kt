package io.github.omochice.mochifolium.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class LeafColoursTest {
    @Test
    fun `the page is dark only in dark mode`() {
        assertTrue(leafColours(isDark = true).background.luminance() < 0.1f)
        assertTrue(leafColours(isDark = false).background.luminance() > 0.8f)
    }

    @Test
    fun `text is readable in light mode`() {
        assertTextIsReadable(leafColours(isDark = false))
    }

    @Test
    fun `text is readable in dark mode`() {
        assertTextIsReadable(leafColours(isDark = true))
    }

    private fun assertTextIsReadable(colours: ColorScheme) {
        val pairs =
            with(colours) {
                mapOf(
                    "onBackground" to (onBackground to background),
                    "onSurface" to (onSurface to surface),
                    "onSurface in a menu" to (onSurface to surfaceContainer),
                    "onSurfaceVariant" to (onSurfaceVariant to surface),
                    "onSurfaceVariant on a cover" to (onSurfaceVariant to surfaceVariant),
                    "onPrimary" to (onPrimary to primary),
                    "onSecondaryContainer" to (onSecondaryContainer to secondaryContainer),
                    "inverseOnSurface" to (inverseOnSurface to inverseSurface),
                    "inverseSurface on a button" to (inverseSurface to inversePrimary),
                )
            }
        pairs.forEach { (name, pair) ->
            val ratio = contrast(pair.first, pair.second)
            assertTrue("$name has a contrast of $ratio", ratio >= MINIMUM_CONTRAST)
        }
    }

    private fun contrast(one: Color, other: Color): Float {
        val (darker, lighter) = listOf(one.luminance(), other.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        /** The least contrast WCAG 2 accepts for body text at level AA. */
        const val MINIMUM_CONTRAST = 4.5f
    }
}
