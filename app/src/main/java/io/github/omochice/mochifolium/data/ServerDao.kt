package io.github.omochice.mochifolium.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** Database access for the servers that folders are read from. */
@Dao
interface ServerDao {
    /** @return the new row id, or -1 when the same user of the same server is already stored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertServer(server: ServerEntity): Long

    @Query("SELECT * FROM servers WHERE id = :serverId")
    suspend fun findServer(serverId: Long): ServerEntity?

    @Query("SELECT * FROM servers WHERE address = :address AND user = :user")
    suspend fun findServerByLogin(address: String, user: String): ServerEntity?

    @Query("SELECT * FROM servers ORDER BY id DESC") suspend fun findServers(): List<ServerEntity>
}
