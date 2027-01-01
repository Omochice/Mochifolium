package io.github.omochice.mochifolium.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.shelf.ShelfRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        context.deleteDatabase(NAME)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(NAME)
    }

    @Test
    fun `a book and its reading position stored by version 1 survive the upgrade`() = runTest {
        createVersion1WithOneReadBook()

        val database = Room.databaseBuilder(context, AppDatabase::class.java, NAME).build()
        val books = BookRepository(database.bookDao())
        val shelf = ShelfRepository(database.shelfDao(), books).observeShelf().first()
        database.close()

        assertEquals(listOf("Software Design"), shelf.books.map { it.title })
        assertEquals(listOf(0.25), shelf.books.map { it.totalProgression })
    }

    @Test
    fun `a folder stored by version 2 is still one of the device`() = runTest {
        createFromSchema(version = 2) { db ->
            db.execSQL(
                "INSERT INTO folders (uri, name, addedAt) VALUES ('content://tree/a', 'A', 1)"
            )
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, NAME).build()
        val folders = database.shelfDao().findFolders()
        database.close()

        assertEquals(listOf(BookSourceType.LOCAL_SAF), folders.map { it.sourceType })
    }

    private fun createFromSchema(version: Int, fill: (SQLiteDatabase) -> Unit) {
        val schema = File("schemas/${AppDatabase::class.java.name}/$version.json").readText()
        val definition = JSONObject(schema).getJSONObject("database")
        context.getDatabasePath(NAME).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(NAME), null).use { db ->
            definition.getJSONArray("entities").objects().forEach { entity ->
                val table = entity.getString("tableName")
                val indices = entity.optJSONArray("indices")?.objects().orEmpty()
                (listOf(entity) + indices).forEach {
                    db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            definition.getJSONArray("setupQueries").let { queries ->
                repeat(queries.length()) { db.execSQL(queries.getString(it)) }
            }
            fill(db)
            db.version = version
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun createVersion1WithOneReadBook() {
        context.getDatabasePath(NAME).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(NAME), null).use { db ->
            // Copied from schemas/.../1.json, which is what devices on version 1 hold.
            db.execSQL(
                "CREATE TABLE `books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`uri` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `mediaType` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, `coverPath` TEXT, `addedAt` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE TABLE `reading_progress` (`bookId` INTEGER NOT NULL, " +
                    "`locatorJson` TEXT NOT NULL, `totalProgression` REAL, " +
                    "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`bookId`), " +
                    "FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL(
                "INSERT INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '72fd4cc0e5d1aa78e9c95e767461516e')"
            )
            db.execSQL(
                "INSERT INTO books (id, uri, sourceType, mediaType, title, coverPath, addedAt) " +
                    "VALUES (1, 'content://media/document/71', 'LOCAL_SAF', 'application/pdf', " +
                    "'Software Design', NULL, 1000)"
            )
            db.execSQL(
                "INSERT INTO reading_progress (bookId, locatorJson, totalProgression, updatedAt) " +
                    "VALUES (1, '{}', 0.25, 2000)"
            )
            db.version = 1
        }
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
