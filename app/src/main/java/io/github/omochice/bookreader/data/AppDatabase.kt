package io.github.omochice.bookreader.data

import androidx.room.Database
import androidx.room.RoomDatabase

/** The app's only database. */
@Database(
    entities = [BookEntity::class, ReadingProgressEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}
