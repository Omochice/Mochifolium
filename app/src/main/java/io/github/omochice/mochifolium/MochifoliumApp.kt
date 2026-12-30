package io.github.omochice.mochifolium

import android.app.Application
import android.util.Size
import androidx.room.Room
import io.github.omochice.mochifolium.cover.CoverCache
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.BookRepository
import io.github.omochice.mochifolium.data.BookSourceType
import io.github.omochice.mochifolium.data.FolderSync
import io.github.omochice.mochifolium.data.SafStorage
import io.github.omochice.mochifolium.data.ShelfRepository
import io.github.omochice.mochifolium.readium.BookSource
import java.io.File

/** Holds the process-wide singletons; no DI framework is used because there are only a few. */
class MochifoliumApp : Application() {
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "mochifolium.db").build()
    }

    val repository: BookRepository by lazy {
        BookRepository(database.bookDao())
    }

    val shelfRepository: ShelfRepository by lazy {
        ShelfRepository(database.shelfDao(), repository)
    }

    private val safStorage: SafStorage by lazy { SafStorage(contentResolver) }

    val folderSync: FolderSync by lazy {
        FolderSync(shelfRepository, safStorage)
    }

    val bookSource: BookSource by lazy {
        BookSource(this) { type ->
            when (type) {
                BookSourceType.LOCAL_SAF -> safStorage
            }
        }
    }

    // Kept under filesDir rather than cacheDir because the database stores these paths.
    // The system may clear cacheDir at any time, which would leave the shelf pointing at nothing.
    val coverCache: CoverCache by lazy {
        CoverCache(File(filesDir, "covers"), repository) { bookSource.cover(it, COVER_SIZE) }
    }

    private companion object {
        /** About twice the shelf tile size, so covers stay sharp on high-density screens. */
        val COVER_SIZE = Size(480, 720)
    }
}
