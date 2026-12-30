package io.github.omochice.mochifolium.smb

import com.hierynomus.security.AEADBlockCipher
import com.hierynomus.security.Cipher
import com.hierynomus.security.DerivationFunction
import com.hierynomus.security.Mac
import com.hierynomus.security.MessageDigest
import com.hierynomus.security.SecurityException
import com.hierynomus.security.SecurityProvider
import com.hierynomus.security.bc.BCSecurityProvider
import com.hierynomus.security.jce.JceSecurityProvider

/**
 * Cryptography of the platform, which uses the instructions of the CPU.
 *
 * Every packet is signed, so the pure Java implementation that smbj picks on Android slows down
 * every download. It is still needed for the outdated algorithms of the login, which the platform
 * leaves out.
 */
internal class PlatformFirstSecurity : SecurityProvider {
    private val platform = JceSecurityProvider()
    private val fallback = BCSecurityProvider()

    override fun getDigest(name: String): MessageDigest = firstOf { getDigest(name) }

    override fun getMac(name: String): Mac = firstOf { getMac(name) }

    override fun getCipher(name: String): Cipher = firstOf { getCipher(name) }

    override fun getAEADBlockCipher(name: String): AEADBlockCipher = firstOf {
        getAEADBlockCipher(name)
    }

    override fun getDerivationFunction(name: String): DerivationFunction = firstOf {
        getDerivationFunction(name)
    }

    private fun <T> firstOf(create: SecurityProvider.() -> T): T =
        try {
            platform.create()
        } catch (_: SecurityException) {
            fallback.create()
        }
}
