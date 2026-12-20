package io.github.omochice.bookreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.bookreader.library.LibraryScreen
import io.github.omochice.bookreader.library.LibraryViewModel

/** Entry point that shows the shelf. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as BookReaderApp).repository
        setContent {
            val viewModel: LibraryViewModel =
                viewModel(
                    factory = viewModelFactory { initializer { LibraryViewModel(repository) } }
                )
            val shelf by viewModel.shelf.collectAsStateWithLifecycle()
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    LibraryScreen(shelf = shelf, contentPadding = padding)
                }
            }
        }
    }
}
