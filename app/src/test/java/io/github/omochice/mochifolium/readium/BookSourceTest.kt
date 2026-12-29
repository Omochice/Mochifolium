package io.github.omochice.mochifolium.readium

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Size
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.data.BookEntity
import io.github.omochice.mochifolium.data.BookSourceType
import java.io.FileNotFoundException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BookSourceTest {
    @Test
    fun `a book whose file is gone has no cover`() = runTest {
        assertNull(coverFrom(FailingStorage { FileNotFoundException("No such file") }))
    }

    @Test
    fun `a book that may no longer be read has no cover`() = runTest {
        assertNull(coverFrom(FailingStorage { SecurityException("Permission revoked") }))
    }

    private suspend fun coverFrom(storage: ContentProvider): Bitmap? {
        val context = ApplicationProvider.getApplicationContext<Context>()
        storage.attachInfo(context, ProviderInfo().apply { authority = AUTHORITY })
        ShadowContentResolver.registerProviderInternal(AUTHORITY, storage)
        return BookSource(context).cover(goneBook(), Size(480, 720))
    }

    private fun goneBook() =
        BookEntity(
            id = 1,
            uri = "content://$AUTHORITY/book.pdf",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/pdf",
            title = "gone",
            coverPath = null,
            addedAt = 0,
        )

    private class FailingStorage(private val failure: () -> Exception) : ContentProvider() {
        override fun onCreate(): Boolean = true

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
            throw failure()

        override fun getType(uri: Uri): String? = null

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<out String>?,
        ): Int = 0

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
            0
    }

    private companion object {
        const val AUTHORITY = "storage.empty"
    }
}
