package io.github.omochice.mochifolium.smb

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the password of each server, encrypted.
 *
 * @param directory where the encrypted passwords are written; not part of a backup.
 * @param key returns the key to encrypt with.
 */
class PasswordStore(
    private val directory: File,
    private val key: () -> SecretKey = ::deviceBoundKey,
) {
    /** Replaces the password kept for the server. */
    fun save(serverId: Long, password: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        directory.mkdirs()
        fileOf(serverId).writeBytes(cipher.iv + cipher.doFinal(password.toByteArray()))
    }

    /** @return the password, or null when none is kept or it can no longer be decrypted. */
    fun load(serverId: Long): String? {
        val file = fileOf(serverId)
        if (!file.isFile) return null
        return try {
            decrypt(file.readBytes())
        } catch (e: GeneralSecurityException) {
            Log.w(TAG, "Cannot decrypt the password of server $serverId", e)
            null
        } catch (e: IOException) {
            Log.w(TAG, "Cannot read the password of server $serverId", e)
            null
        }
    }

    private fun decrypt(stored: ByteArray): String {
        if (stored.size < IV_BYTES) throw IOException("Truncated")
        val iv = GCMParameterSpec(TAG_BITS, stored, 0, IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), iv)
        return String(cipher.doFinal(stored, IV_BYTES, stored.size - IV_BYTES))
    }

    private fun fileOf(serverId: Long) = File(directory, serverId.toString())

    private companion object {
        const val TAG = "PasswordStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}

private const val KEY_STORE = "AndroidKeyStore"
private const val KEY_ALIAS = "smb-passwords"

/** The key never leaves the device, so a copy of the encrypted passwords is of no use elsewhere. */
private fun deviceBoundKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEY_STORE).apply { load(null) }
    (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let {
        return it
    }
    val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
    val spec =
        KeyGenParameterSpec.Builder(KEY_ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE)
        .apply { init(spec) }
        .generateKey()
}
