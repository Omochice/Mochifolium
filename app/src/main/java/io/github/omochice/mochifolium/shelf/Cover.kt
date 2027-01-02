package io.github.omochice.mochifolium.shelf

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The cover of the book, or its title when it has none.
 *
 * @param label goes in the top left corner; it covers part of an image, but never the title.
 */
@Composable
internal fun Cover(
    item: ShelfItem,
    modifier: Modifier = Modifier,
    label: @Composable () -> Unit = {},
) {
    val cover by
        produceState<ImageBitmap?>(initialValue = null, item.coverPath) {
            value = item.coverPath?.let { loadImage(it) }
        }
    Surface(
        modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
    ) {
        val image = cover
        if (image != null) {
            Image(image, contentDescription = item.title, contentScale = ContentScale.Crop)
        }
        Column {
            // Not once for each case, which would build it anew as soon as the image is loaded.
            label()
            if (image == null) {
                Box(
                    Modifier.weight(1f).fillMaxWidth().padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(item.title, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private suspend fun loadImage(
    path: String,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): ImageBitmap? = withContext(dispatcher) { BitmapFactory.decodeFile(path)?.asImageBitmap() }

/** How much of a book has been read, in words. */
@Composable
internal fun progressLabel(totalProgression: Double?): String =
    if (totalProgression == null) {
        stringResource(R.string.shelf_unread)
    } else {
        stringResource(R.string.shelf_progress, (totalProgression * PERCENT).roundToInt())
    }

private const val PERCENT = 100

/** Width over height of a typical book cover. */
internal const val COVER_ASPECT_RATIO = 2f / 3f
