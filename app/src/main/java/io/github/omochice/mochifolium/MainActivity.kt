package io.github.omochice.mochifolium

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.mochifolium.data.SafBookImporter
import io.github.omochice.mochifolium.library.LibraryRoute
import io.github.omochice.mochifolium.library.LibraryViewModel
import io.github.omochice.mochifolium.reader.ReaderActivity

/** Entry point that shows the shelf. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MochifoliumApp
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
                                    app.folderSync,
                                    app.coverCache::fillMissing,
                                )
                            }
                        }
                )
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            ) {
                LibraryRoute(
                    viewModel,
                    onOpenBook = { id -> startActivity(ReaderActivity.intent(this, id)) },
                )
            }
        }
    }
}
