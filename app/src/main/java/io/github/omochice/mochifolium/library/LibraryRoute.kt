package io.github.omochice.mochifolium.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.data.SUPPORTED_MEDIA_TYPES
import io.github.omochice.mochifolium.data.ShelfLocation

/** The shelf screen with its buttons for adding books and folders. */
@Composable
fun LibraryRoute(
    viewModel: LibraryViewModel,
    onOpenBook: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shelf by viewModel.shelf.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val pickDocument =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(viewModel::addBook)
        }
    val pickFolder =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let(viewModel::addFolder)
        }
    BackHandler(enabled = location != ShelfLocation.Root) { viewModel.goUp() }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExtendedFloatingActionButton(onClick = { pickFolder.launch(null) }) {
                    Text(stringResource(R.string.shelf_add_folder))
                }
                ExtendedFloatingActionButton(
                    onClick = { pickDocument.launch(SUPPORTED_MEDIA_TYPES.toTypedArray()) }
                ) {
                    Text(stringResource(R.string.shelf_add_book))
                }
            }
        },
    ) { padding ->
        LibraryScreen(
            shelf = shelf,
            onOpenBook = onOpenBook,
            onOpenFolder = viewModel::open,
            contentPadding = padding,
        )
    }
}
