package io.github.omochice.mochifolium.readium

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.util.Size
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookSourceType
import io.github.omochice.mochifolium.book.BookStorage
import java.io.IOException
import org.readium.adapter.pdfium.document.PdfiumDocumentFactory
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.coverFitting
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.asset.Asset
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.toAbsoluteUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

/**
 * Opens the publication behind a book.
 *
 * @param storageOf returns the storage that holds the files of that type.
 */
class BookSource(
    context: Context,
    private val storageOf: (BookSourceType) -> BookStorage,
) {
    private val httpClient = DefaultHttpClient()
    private val assetRetriever = AssetRetriever(context.contentResolver, httpClient)
    private val publicationOpener =
        PublicationOpener(
            DefaultPublicationParser(
                context,
                httpClient = httpClient,
                assetRetriever = assetRetriever,
                pdfFactory = PdfiumDocumentFactory(context),
            )
        )

    /** @return whether [open] can start without waiting for the file. */
    suspend fun isReady(book: Book): Boolean = storageOf(book.sourceType).isReady(book)

    /**
     * @param onProgress receives how much of the wait for the file is over, from 0.0 to 1.0.
     * @return the publication, or null when the file is missing or cannot be parsed.
     */
    suspend fun open(book: Book, onProgress: (Float) -> Unit = {}): Publication? =
        urlOf(book, onProgress)?.let { retrieve(it) }?.let { openAsset(it) }

    /**
     * @param maxSize the largest size to return, in pixels.
     * @return the cover of the book, or null when it has none or cannot be opened.
     */
    suspend fun cover(book: Book, maxSize: Size): Bitmap? =
        open(book)?.let { publication ->
            try {
                publication.coverFitting(maxSize)
            } finally {
                publication.close()
            }
        }

    private suspend fun urlOf(book: Book, onProgress: (Float) -> Unit): AbsoluteUrl? =
        storageOf(book.sourceType).locate(book, onProgress)?.let { Uri.parse(it).toAbsoluteUrl() }

    private suspend fun retrieve(url: AbsoluteUrl): Asset? =
        nullOnStorageError(url) {
            assetRetriever.retrieve(url).getOrElse {
                Log.w(TAG, "Cannot retrieve $url: $it")
                null
            }
        }

    private suspend fun openAsset(asset: Asset): Publication? =
        publicationOpener.open(asset, allowUserInteraction = false).getOrElse {
            Log.w(TAG, "Cannot open publication: $it")
            asset.close()
            null
        }

    // Readium lets the exceptions of the storage through instead of returning them as errors.
    private inline fun <T> nullOnStorageError(url: AbsoluteUrl, read: () -> T?): T? =
        try {
            read()
        } catch (e: IOException) {
            Log.w(TAG, "Cannot read $url", e)
            null
        } catch (e: SecurityException) {
            Log.w(TAG, "No access to $url", e)
            null
        } catch (e: IllegalArgumentException) {
            // A file deleted from a folder is reported like this, not as a missing file.
            Log.w(TAG, "No longer in its folder: $url", e)
            null
        }

    private companion object {
        const val TAG = "BookSource"
    }
}
