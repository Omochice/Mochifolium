package io.github.omochice.bookreader.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.omochice.bookreader.R
import io.github.omochice.bookreader.data.ShelfItem
import kotlin.math.roundToInt

/** The list of books on the shelf. */
@Composable
fun LibraryScreen(
    shelf: List<ShelfItem>,
    onOpenBook: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    if (shelf.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.shelf_empty))
        }
        return
    }
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        items(shelf, key = { it.id }) { item ->
            ListItem(
                supportingContent = { Text(progressLabel(item.totalProgression)) },
                modifier = Modifier.clickable { onOpenBook(item.id) },
            ) {
                Text(item.title)
            }
        }
    }
}

@Composable
private fun progressLabel(totalProgression: Double?): String =
    if (totalProgression == null) {
        stringResource(R.string.shelf_unread)
    } else {
        stringResource(R.string.shelf_progress, (totalProgression * PERCENT).roundToInt())
    }

private const val PERCENT = 100
