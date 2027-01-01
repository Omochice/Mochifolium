package io.github.omochice.mochifolium

import android.app.Application
import android.net.Uri
import android.util.Size
import androidx.room.Room
import io.github.omochice.mochifolium.book.BookFiles
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.SafStorage
import io.github.omochice.mochifolium.data.AppDatabase
import io.github.omochice.mochifolium.data.RoomReaderStore
import io.github.omochice.mochifolium.data.RoomServerStore
import io.github.omochice.mochifolium.data.RoomShelfContents
import io.github.omochice.mochifolium.data.RoomShelfStore
import io.github.omochice.mochifolium.reader.ReaderDependencies
import io.github.omochice.mochifolium.reader.ReaderStore
import io.github.omochice.mochifolium.readium.BookSource
import io.github.omochice.mochifolium.shelf.CoverCache
import io.github.omochice.mochifolium.shelf.CoverFiles
import io.github.omochice.mochifolium.shelf.FolderSync
import io.github.omochice.mochifolium.shelf.SafBookImporter
import io.github.omochice.mochifolium.shelf.ShelfRepository
import io.github.omochice.mochifolium.shelf.ShelfStore
import io.github.omochice.mochifolium.shelf.ShelfSync
import io.github.omochice.mochifolium.smb.BookCopies
import io.github.omochice.mochifolium.smb.KeystorePasswordStore
import io.github.omochice.mochifolium.smb.SmbConnector
import io.github.omochice.mochifolium.smb.SmbDependencies
import io.github.omochice.mochifolium.smb.SmbFolders
import io.github.omochice.mochifolium.smb.SmbServers
import io.github.omochice.mochifolium.smb.SmbStorage
import io.github.omochice.mochifolium.smb.SmbjConnector
import java.io.File

/** Holds the process-wide singletons; no DI framework is used because there are only a few. */
class MochifoliumApp : Application(), ReaderDependencies, SmbDependencies {
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "mochifolium.db").build()
    }

    override val readerStore: ReaderStore by lazy { RoomReaderStore(database.bookDao()) }

    private val shelfStore: ShelfStore by lazy {
        RoomShelfStore(database.bookDao(), database.shelfDao())
    }

    val shelfRepository: ShelfRepository by lazy {
        ShelfRepository(
            shelfStore,
            RoomShelfContents(database.bookDao(), database.shelfDao()),
            isReady = bookFiles::isReady,
        )
    }

    private val safStorage: SafStorage by lazy { SafStorage(contentResolver) }

    private val smbConnector: SmbConnector by lazy { SmbjConnector() }

    // Neither the passwords nor the copies belong in a backup, unlike the rest of the files.
    private val smbServers: SmbServers by lazy {
        SmbServers(
            RoomServerStore(database.serverDao()),
            KeystorePasswordStore(File(noBackupFilesDir, "passwords")),
        )
    }

    private val smbStorage: SmbStorage by lazy {
        SmbStorage(
            smbServers,
            smbConnector,
            BookCopies(File(noBackupFilesDir, "books"), COPIES_LIMIT_BYTES),
        )
    }

    override val bookFiles: BookFiles by lazy {
        BookFiles { type ->
            when (type) {
                BookSourceType.LOCAL_SAF -> safStorage
                BookSourceType.SMB -> smbStorage
            }
        }
    }

    private val folderSync: FolderSync by lazy { FolderSync(shelfRepository, bookFiles) }

    override val smbFolders: SmbFolders by lazy {
        SmbFolders(smbServers, smbConnector) { uri, name ->
            folderSync.add(uri, name, BookSourceType.SMB)
        }
    }

    override val bookSource: BookSource by lazy { BookSource(this, bookFiles) }

    // Kept under filesDir rather than cacheDir because the database stores these paths.
    // The system may clear cacheDir at any time, which would leave the shelf pointing at nothing.
    private val coverCache: CoverCache by lazy {
        val files = CoverFiles(File(filesDir, "covers")) { bookSource.cover(it, COVER_SIZE) }
        CoverCache(shelfStore, bookFiles::isReady, files::draw)
    }

    val importer: SafBookImporter by lazy { SafBookImporter(contentResolver) }

    val shelfSync: ShelfSync by lazy {
        ShelfSync(shelfRepository, folderSync, coverCache) { importer.exists(Uri.parse(it)) }
    }

    private companion object {
        /** About twice the shelf tile size, so covers stay sharp on high-density screens. */
        val COVER_SIZE = Size(480, 720)

        const val COPIES_LIMIT_BYTES = 5L * 1024 * 1024 * 1024
    }
}
