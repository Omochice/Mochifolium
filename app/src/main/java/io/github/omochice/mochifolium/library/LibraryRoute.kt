package io.github.omochice.mochifolium.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.omochice.mochifolium.data.SUPPORTED_MEDIA_TYPES
import io.github.omochice.mochifolium.data.ShelfLocation

/** The shelf screen with its bars. */
@Composable
fun LibraryRoute(
    viewModel: LibraryViewModel,
    onOpenBook: (Long) -> Unit,
    onAddNetworkFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shelf by viewModel.shelf.collectAsStateWithLifecycle()
    val lastRead by viewModel.lastRead.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val pickDocument =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(viewModel::addBook)
        }
    val pickFolder =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let(viewModel::addFolder)
        }
    // A book on a server gets its cover once it has been downloaded for reading.
    LifecycleResumeEffect(viewModel) {
        viewModel.updateCovers()
        onPauseOrDispose {}
    }
    BackHandler(enabled = location != ShelfLocation.Root) { viewModel.goUp() }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            LibraryTopBar(
                shelf = shelf,
                onGoUp = viewModel::goUp,
                add =
                    AddActions(
                        addBook = { pickDocument.launch(SUPPORTED_MEDIA_TYPES.toTypedArray()) },
                        addFolder = { pickFolder.launch(null) },
                        addNetworkFolder = onAddNetworkFolder,
                    ),
            )
        },
        bottomBar = {
            lastRead?.let { book -> ContinueReadingBar(book, onContinue = { onOpenBook(book.id) }) }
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
