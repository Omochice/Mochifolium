package io.github.omochice.mochifolium.shelf

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.test.core.app.ApplicationProvider
import io.github.omochice.mochifolium.FakeStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SafBookImporterTest {
    @Test
    fun `a document the storage describes exists`() {
        assertTrue(existsWhen { documents("book.pdf") })
    }

    @Test
    fun `a document the storage does not know does not exist`() {
        assertFalse(existsWhen { documents() })
        assertFalse(existsWhen { null })
        assertFalse(existsWhen { throw IllegalArgumentException("Unknown document") })
    }

    @Test
    fun `a document that may no longer be read does not exist`() {
        // Deleting a document takes the permission for it away.
        assertFalse(existsWhen { throw SecurityException("Revoked") })
    }

    @Test
    fun `a picked folder is named as its storage names it and stays readable`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FakeStorage(onQuery = { documents("Comics") }).install(context, AUTHORITY)
        val treeUri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "comics")

        val name = SafBookImporter(context.contentResolver).takeFolder(treeUri)

        assertEquals("Comics", name)
        assertEquals(
            listOf(treeUri),
            context.contentResolver.persistedUriPermissions.map { it.uri },
        )
    }

    private fun existsWhen(answer: () -> Cursor?): Boolean {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FakeStorage(onQuery = answer).install(context, AUTHORITY)
        return SafBookImporter(context.contentResolver)
            .exists(Uri.parse("content://$AUTHORITY/book.pdf"))
    }

    private fun documents(vararg names: String) =
        MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply {
            names.forEach { addRow(arrayOf(it)) }
        }

    private companion object {
        const val AUTHORITY = "storage.fake"
    }
}
