package io.github.omochice.mochifolium.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadTest {
    @Test
    fun `the progress of a download never goes back`() {
        val download = Download("book").reaching(0.5f)

        assertEquals(0.5f, download.reaching(0.25f).progress)
        assertEquals(0.75f, download.reaching(0.75f).progress)
    }

    @Test
    fun `a download that reports nothing yet has no progress`() {
        assertEquals(null, Download("book").progress)
        assertEquals(0f, Download("book").reaching(0f).progress)
    }
}
