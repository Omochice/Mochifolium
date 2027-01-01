package io.github.omochice.mochifolium.smb

/** Keeps the password of each server. */
interface PasswordStore {
    /** Replaces the password kept for the server. */
    fun save(serverId: Long, password: String)

    /** @return the password, or null when none is kept or it can no longer be read. */
    fun load(serverId: Long): String?
}
