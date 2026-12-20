package io.github.omochice.bookreader

import android.app.Application
import androidx.room.Room
import io.github.omochice.bookreader.data.AppDatabase
import io.github.omochice.bookreader.data.BookRepository
import io.github.omochice.bookreader.readium.BookSource

/** Holds the process-wide singletons; no DI framework is used because there are only a few. */
class BookReaderApp : Application() {
    val repository: BookRepository by lazy {
        val database = Room.databaseBuilder(this, AppDatabase::class.java, "book-reader.db").build()
        BookRepository(database.bookDao())
    }

    val bookSource: BookSource by lazy { BookSource(this) }
}
