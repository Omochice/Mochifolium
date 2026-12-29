package io.github.omochice.mochifolium

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.FileNotFoundException
import org.robolectric.shadows.ShadowContentResolver

/** Answers for every document as told, in place of the app that holds the files. */
class FakeStorage(
    private val onOpen: () -> ParcelFileDescriptor = { throw FileNotFoundException() },
    private val onQuery: () -> Cursor? = { null },
) : ContentProvider() {
    /** Makes documents under `content://[authority]` be answered by this storage. */
    fun install(context: Context, authority: String) {
        attachInfo(context, ProviderInfo().also { it.authority = authority })
        ShadowContentResolver.registerProviderInternal(authority, this)
    }

    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = onOpen()

    override fun getType(uri: Uri): String? = null

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = onQuery()

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
