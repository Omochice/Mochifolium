package io.github.omochice.mochifolium.network

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.mochifolium.MochifoliumApp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.theme.LeafTheme

/** Adds a folder on an SMB server to the shelf. */
class NetworkFolderActivity : ComponentActivity() {
    private val viewModel: NetworkFolderViewModel by viewModels {
        val app = application as MochifoliumApp
        viewModelFactory {
            initializer { NetworkFolderViewModel(app.smbServers, app.smbConnector, app.folderSync) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        setContent { LeafTheme { Content() } }
    }

    @Composable
    private fun Content() {
        val state by viewModel.state.collectAsStateWithLifecycle()
        val connect = connectOnceAllowed()
        LaunchedEffect(state) { (state as? NetworkFolderState.Added)?.let(::finishAdded) }
        BackHandler(enabled = state is NetworkFolderState.Browse) { viewModel.goUp() }
        NetworkFolderScreen(
            state,
            NetworkFolderActions(
                connect = connect,
                open = viewModel::open,
                add = viewModel::add,
                goBack = onBackPressedDispatcher::onBackPressed,
            ),
        )
    }

    /** Asks for the permission to reach the local network first, where Android requires one. */
    @Composable
    private fun connectOnceAllowed(): (String, String, String) -> Unit {
        var connect by remember { mutableStateOf({}) }
        // Goes on after a refusal as well, because a server behind a VPN needs no permission.
        val ask =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                connect()
            }
        return { address, user, password ->
            connect = { viewModel.connect(address, user, password) }
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
                    checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                        PackageManager.PERMISSION_GRANTED
            ) {
                ask.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            } else {
                connect()
            }
        }
    }

    private fun finishAdded(state: NetworkFolderState.Added) {
        if (!state.isRead) {
            Toast.makeText(this, R.string.network_added_unread, Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
