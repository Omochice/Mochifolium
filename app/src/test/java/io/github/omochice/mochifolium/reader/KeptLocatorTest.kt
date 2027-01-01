package io.github.omochice.mochifolium.reader

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeptLocatorTest {
    @Test
    fun `a place in a book is the same after it was kept`() {
        val locator =
            Locator(
                href = Url("chapter1.xhtml")!!,
                mediaType = MediaType.XHTML,
                locations =
                    Locator.Locations(progression = 0.25, totalProgression = 0.4, position = 3),
            )

        val kept = locator.toKeptPosition()

        assertEquals(0.4, kept.totalProgression)
        assertEquals(locator, kept.toLocator())
    }
}
