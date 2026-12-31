package io.github.omochice.mochifolium.smb

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HostAndPortTest {
    @Test
    fun `an address without a port uses the standard one`() {
        assertEquals("nas.local" to 445, hostAndPort("nas.local"))
    }

    @Test
    fun `a port after the address is used`() {
        assertEquals("192.0.2.1" to 4450, hostAndPort("192.0.2.1:4450"))
    }

    @Test
    fun `the colons of an IPv6 address are not taken for a port`() {
        assertEquals("2001:db8::1" to 445, hostAndPort("2001:db8::1"))
    }

    @Test
    fun `a port that is not a number is rejected`() {
        assertThrows(IOException::class.java) { hostAndPort("nas.local:files") }
    }
}
