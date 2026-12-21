package io.github.omochice.bookreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.bookreader.data.SUPPORTED_MEDIA_TYPES
import io.github.omochice.bookreader.data.SafBookImporter
import io.github.omochice.bookreader.library.LibraryScreen
import io.github.omochice.bookreader.library.LibraryViewModel
import io.github.omochice.bookreader.reader.ReaderActivity

/** Entry point that shows the shelf. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as BookReaderApp
        val importer = SafBookImporter(contentResolver)
        setContent {
            val viewModel: LibraryViewModel =
                viewModel(
                    factory =
                        viewModelFactory {
                            initializer {
                                LibraryViewModel(
                                    app.repository,
                                    app.shelfRepository,
                                    importer,
                                    app.coverCache::fillMissing,
                                )
                            }
                        }
                )
            val shelf by viewModel.shelf.collectAsStateWithLifecycle()
            val pickDocument =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    uri?.let(viewModel::addBook)
                }
            MaterialTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = { pickDocument.launch(SUPPORTED_MEDIA_TYPES.toTypedArray()) }
                        ) {
                            Text(stringResource(R.string.shelf_add))
                        }
                    },
                ) { padding ->
                    LibraryScreen(
                        shelf = shelf,
                        onOpenBook = { id ->
                            startActivity(ReaderActivity.intent(this, id))
                        },
                        contentPadding = padding,
                    )
                }
            }
        }
    }
}
