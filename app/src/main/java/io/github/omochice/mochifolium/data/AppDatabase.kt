package io.github.omochice.mochifolium.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

/** The app's only database. */
@Database(
    entities =
        [BookEntity::class, ReadingProgressEntity::class, FolderEntity::class, ServerEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun shelfDao(): ShelfDao

    abstract fun serverDao(): ServerDao
}

/** What Room returns from an insert that the IGNORE conflict strategy skipped. */
internal const val NOT_INSERTED = -1L
