package io.github.omochice.mochifolium.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.shelf.Shelf
import io.github.omochice.mochifolium.shelf.ShelfFolder
import io.github.omochice.mochifolium.shelf.ShelfItem
import io.github.omochice.mochifolium.shelf.ShelfLocation

/** The folders and books at one place on the shelf, folders first and books as a grid of covers. */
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
    val direction = LocalLayoutDirection.current
    // The top is clipped by the bar, while the bottom scrolls behind the bar for resuming a book.
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(direction),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(direction),
            )
    ) {
        val foldersPerRow = foldersPerRow(maxWidth)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minCoverWidth(maxWidth)),
            contentPadding =
                PaddingValues(
                    start = SHELF_PADDING,
                    top = SHELF_PADDING,
                    end = SHELF_PADDING,
                    bottom = SHELF_PADDING + contentPadding.calculateBottomPadding(),
                ),
            horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            items(
                shelf.folders.chunked(foldersPerRow),
                key = { row -> "folder:${row.first().location}" },
                span = { GridItemSpan(maxLineSpan) },
            ) { row ->
                FolderRow(row, foldersPerRow, onOpenFolder)
            }
            items(shelf.books, key = { "book:${it.id}" }) { item ->
                BookTile(
                    item,
                    isReady = item.id !in shelf.unreadyBookIds,
                    Modifier.clickable { onOpenBook(item.id) },
                )
            }
        }
    }
}

@Composable
private fun FolderRow(
    folders: List<ShelfFolder>,
    slots: Int,
    onOpenFolder: (ShelfLocation) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
        folders.forEach { folder ->
            FolderButton(folder.name, { onOpenFolder(folder.location) }, Modifier.weight(1f))
        }
        repeat(slots - folders.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun FolderButton(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val kind = stringResource(R.string.shelf_folder)
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(width = 16.dp, height = 24.dp)
                    .background(MaterialTheme.colorScheme.primary, LEAF_SHAPE)
                    .semantics { contentDescription = kind }
            )
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BookTile(item: ShelfItem, isReady: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(COVER_ASPECT_RATIO)) {
            Cover(item, Modifier.fillMaxSize())
            if (!isReady) NotDownloadedMark(Modifier.align(Alignment.BottomEnd).padding(6.dp))
        }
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
private fun NotDownloadedMark(modifier: Modifier = Modifier) {
    Surface(
        modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = CircleShape,
    ) {
        Icon(
            painterResource(R.drawable.ic_cloud),
            contentDescription = stringResource(R.string.shelf_not_downloaded),
            modifier = Modifier.padding(4.dp).size(16.dp),
        )
    }
}

/** Phones fit three covers in a row; a tablet has room for larger ones. */
private fun minCoverWidth(shelfWidth: Dp): Dp = if (shelfWidth < 600.dp) 96.dp else 140.dp

private fun foldersPerRow(shelfWidth: Dp): Int =
    ((shelfWidth - SHELF_PADDING * 2 + TILE_GAP) / (180.dp + TILE_GAP)).toInt().coerceAtLeast(1)

private val SHELF_PADDING = 16.dp

private val TILE_GAP = 16.dp

private val LEAF_SHAPE =
    RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomEnd = 2.dp, bottomStart = 12.dp)
