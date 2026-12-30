package io.github.omochice.mochifolium.readium

import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import io.github.omochice.mochifolium.data.BookEntity
import io.github.omochice.mochifolium.data.BookSourceType
import io.github.omochice.mochifolium.data.SafStorage
import java.io.FileNotFoundException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BookSourceTest {
    @Test
    fun `a book whose file is gone has no cover`() = runTest {
        assertNull(coverFrom(FakeStorage(onOpen = { throw FileNotFoundException("No such file") })))
    }

    @Test
    fun `a book that may no longer be read has no cover`() = runTest {
        assertNull(coverFrom(FakeStorage(onOpen = { throw SecurityException("Revoked") })))
    }

    private suspend fun coverFrom(storage: FakeStorage): Bitmap? {
        val context = ApplicationProvider.getApplicationContext<Context>()
        storage.install(context, AUTHORITY)
        return BookSource(context) { SafStorage(context.contentResolver) }
            .cover(storedBook(), Size(480, 720))
    }

    private fun storedBook() =
        BookEntity(
            id = 1,
            uri = "content://$AUTHORITY/book.pdf",
            sourceType = BookSourceType.LOCAL_SAF,
            mediaType = "application/pdf",
            title = "book",
            coverPath = null,
            addedAt = 0,
        )

    private companion object {
        const val AUTHORITY = "storage.fake"
    }
}
