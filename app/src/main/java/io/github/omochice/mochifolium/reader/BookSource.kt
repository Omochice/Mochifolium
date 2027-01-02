package io.github.omochice.mochifolium.reader

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.util.Size
import io.github.omochice.mochifolium.book.Book
import io.github.omochice.mochifolium.book.BookFiles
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
import org.readium.r2.shared.util.toDebugDescription
import org.readium.r2.shared.util.zip.compress.archivers.zip.ExtraFieldUtils
import org.readium.r2.shared.util.zip.compress.archivers.zip.Zip64ExtendedInformationExtraField
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

/** Opens the publication behind a book. */
class BookSource(context: Context, private val files: BookFiles) {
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

    /**
     * @param onProgress receives how much of the wait for the file is over, from 0.0 to 1.0.
     * @return the publication, or null when the file is missing or cannot be parsed.
     */
    suspend fun open(book: Book, onProgress: (Float) -> Unit = {}): Publication? =
        urlOf(book, onProgress)?.let { url ->
            nullOnStorageError(url) { retrieve(url)?.let { openAsset(it) } }
        }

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
        files.locate(book, onProgress)?.let { Uri.parse(it).toAbsoluteUrl() }

    private suspend fun retrieve(url: AbsoluteUrl): Asset? =
        assetRetriever.retrieve(url).getOrElse {
            Log.w(TAG, "Cannot retrieve $url: ${it.toDebugDescription()}")
            null
        }

    private suspend fun openAsset(asset: Asset): Publication? =
        publicationOpener.open(asset, allowUserInteraction = false).getOrElse {
            Log.w(TAG, "Cannot open publication: ${it.toDebugDescription()}")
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

        init {
            // Readium's copy of Commons Compress lost this registration.
            // Without it, a file with a single ZIP64 field is refused as a whole.
            ExtraFieldUtils.register(Zip64ExtendedInformationExtraField::class.java)
        }
    }
}
