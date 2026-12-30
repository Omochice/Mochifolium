package io.github.omochice.mochifolium

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.mochifolium.data.SafBookImporter
import io.github.omochice.mochifolium.library.LibraryRoute
import io.github.omochice.mochifolium.library.LibraryViewModel
import io.github.omochice.mochifolium.network.NetworkFolderActivity
import io.github.omochice.mochifolium.reader.ReaderActivity
import io.github.omochice.mochifolium.theme.LeafTheme

/** Entry point that shows the shelf. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // SystemBarStyle.auto also follows the dark mode, but it makes the system draw a
        // translucent band behind the navigation buttons, which would cover the shelf.
        val barStyle =
            if (isSystemDark()) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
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
            LeafTheme {
                LibraryRoute(
                    viewModel,
                    onOpenBook = { id -> startActivity(ReaderActivity.intent(this, id)) },
                    onAddNetworkFolder = {
                        startActivity(Intent(this, NetworkFolderActivity::class.java))
                    },
                )
            }
        }
    }

    private fun isSystemDark(): Boolean =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
}
