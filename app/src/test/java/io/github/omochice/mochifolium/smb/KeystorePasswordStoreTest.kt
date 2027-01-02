package io.github.omochice.mochifolium.smb

import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeystorePasswordStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private var key: SecretKey = newKey()
    private val store by lazy { KeystorePasswordStore(File(folder.root, "passwords")) { key } }

    @Test
    fun `a saved password is loaded for its server only`() {
        store.save(1, "ひみつ")

        assertEquals("ひみつ", store.load(1))
        assertNull(store.load(2))
    }

    @Test
    fun `the password cannot be read from the files`() {
        store.save(1, "correct horse")

        val contents = folder.root.walk().filter { it.isFile }.map { String(it.readBytes()) }
        assertFalse(contents.any { "correct" in it })
    }

    @Test
    fun `a password saved again replaces the former one`() {
        store.save(1, "old")
        store.save(1, "new")

        assertEquals("new", store.load(1))
    }

    @Test
    fun `a password encrypted with a lost key is as good as none`() {
        store.save(1, "secret")
        key = newKey()

        assertNull(store.load(1))
    }

    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").generateKey()
}
