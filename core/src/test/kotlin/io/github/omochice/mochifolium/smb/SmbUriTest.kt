package io.github.omochice.mochifolium.smb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SmbUriTest {
    @Test
    fun `a stored location is read back unchanged`() {
        listOf(
                SmbUri(1, SmbPath("books")),
                SmbUri(2, SmbPath("books", "comics/vol 1.pdf")),
                SmbUri(3, SmbPath("本棚", "100% #1?/a+b & c.epub")),
                // The server would not know a name whose accents were joined with their letters.
                SmbUri(4, SmbPath("Bücher", "か\u3099 📚/e\u0301.pdf")),
            )
            .forEach { assertEquals(it, SmbUri.parse(it.toString())) }
    }

    @Test
    fun `the location of another storage is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SmbUri.parse("content://docs/1") }
    }
}
