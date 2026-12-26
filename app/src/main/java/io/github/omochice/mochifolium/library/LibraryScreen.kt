package io.github.omochice.mochifolium.library

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.data.Shelf
import io.github.omochice.mochifolium.data.ShelfFolder
import io.github.omochice.mochifolium.data.ShelfItem
import io.github.omochice.mochifolium.data.ShelfLocation
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The folders and books at one place on the shelf, shown as a grid of covers. */
@Composable
fun LibraryScreen(
    shelf: Shelf,
    onOpenBook: (Long) -> Unit,
    onOpenFolder: (ShelfLocation) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    if (shelf.title == null && shelf.folders.isEmpty() && shelf.books.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.shelf_empty))
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        shelf.title?.let { title ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
        }
        items(shelf.folders, key = { "folder:${it.location}" }) { folder ->
            FolderTile(folder, Modifier.clickable { onOpenFolder(folder.location) })
        }
        items(shelf.books, key = { "book:${it.id}" }) { item ->
            BookTile(item, Modifier.clickable { onOpenBook(item.id) })
        }
    }
}

@Composable
private fun FolderTile(folder: ShelfFolder, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            Modifier.fillMaxWidth().aspectRatio(COVER_ASPECT_RATIO),
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
        ) {
            Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                Text(folder.name, style = MaterialTheme.typography.titleSmall)
            }
        }
        Text(
            folder.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.shelf_folder),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BookTile(item: ShelfItem, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Cover(item, Modifier.fillMaxWidth().aspectRatio(COVER_ASPECT_RATIO))
        Text(
            item.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            progressLabel(item.totalProgression),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Cover(item: ShelfItem, modifier: Modifier = Modifier) {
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
        if (image == null) {
            Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                Text(item.title, style = MaterialTheme.typography.labelMedium)
            }
        } else {
            Image(image, contentDescription = item.title, contentScale = ContentScale.Crop)
        }
    }
}

private suspend fun loadImage(
    path: String,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): ImageBitmap? = withContext(dispatcher) { BitmapFactory.decodeFile(path)?.asImageBitmap() }

@Composable
private fun progressLabel(totalProgression: Double?): String =
    if (totalProgression == null) {
        stringResource(R.string.shelf_unread)
    } else {
        stringResource(R.string.shelf_progress, (totalProgression * PERCENT).roundToInt())
    }

private const val PERCENT = 100

/** Width over height of a typical book cover. */
private const val COVER_ASPECT_RATIO = 2f / 3f
