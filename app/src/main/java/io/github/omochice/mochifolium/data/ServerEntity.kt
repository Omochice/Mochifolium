package io.github.omochice.mochifolium.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.omochice.mochifolium.smb.SmbServer

/**
 * The stored form of [SmbServer].
 *
 * The password is not here, because the database is part of the backup of the device.
 */
@Entity(tableName = "servers", indices = [Index(value = ["address", "user"], unique = true)])
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val user: String,
)
