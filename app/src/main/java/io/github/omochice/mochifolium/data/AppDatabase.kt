package io.github.omochice.mochifolium.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

/** The app's only database. */
@Database(
    entities = [BookEntity::class, ReadingProgressEntity::class, FolderEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun shelfDao(): ShelfDao
}
