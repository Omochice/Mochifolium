package io.github.omochice.mochifolium.network

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.smb.SmbPath

/** Asks for a server, then for one of its folders. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkFolderScreen(
    state: NetworkFolderState,
    actions: NetworkFolderActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(titleOf(state), maxLines = 1, overflow = TextOverflow.StartEllipsis)
                },
                navigationIcon = {
                    IconButton(onClick = actions.goBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.network_go_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(
                    stringResource(messageOf(it)),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            when (state) {
                is NetworkFolderState.Login -> LoginForm(state, actions.connect)
                is NetworkFolderState.Browse -> FolderList(state, actions.open, actions.add)
                is NetworkFolderState.Added -> Unit
            }
        }
    }
}

@Composable
private fun LoginForm(
    state: NetworkFolderState.Login,
    onConnect: (address: String, user: String, password: String) -> Unit,
) {
    // Filled in again when the server added last becomes known.
    var address by rememberSaveable(state.address) { mutableStateOf(state.address) }
    var user by rememberSaveable(state.user) { mutableStateOf(state.user) }
    // Not saved, because the saved state of a screen is written to the disk.
    var password by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                address,
                { address = it },
                Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.network_address)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
            )
            OutlinedTextField(
                user,
                { user = it },
                Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.network_user)) },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                    ),
                singleLine = true,
            )
            OutlinedTextField(
                password,
                { password = it },
                Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.network_password)) },
                supportingText = { Text(stringResource(R.string.network_password_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
            )
            Button(
                onClick = { onConnect(address, user, password) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isBusy && address.isNotBlank() && user.isNotBlank(),
            ) {
                Text(stringResource(R.string.network_connect))
            }
        }
    }
}

@Composable
private fun FolderList(
    state: NetworkFolderState.Browse,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f)) {
            if (state.folders.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.network_no_folders),
                        Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.folders) { name ->
                Text(
                    name,
                    Modifier.fillMaxWidth()
                        .clickable(enabled = !state.isBusy) { onOpen(name) }
                        .padding(16.dp),
                )
                HorizontalDivider()
            }
        }
        if (state.path != null) {
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(),
                enabled = !state.isBusy,
            ) {
                Text(stringResource(R.string.network_add_this_folder))
            }
        }
    }
}

@Composable
private fun titleOf(state: NetworkFolderState): String {
    val path = (state as? NetworkFolderState.Browse)?.path
    return when {
        path != null -> path.displayName
        state is NetworkFolderState.Browse -> stringResource(R.string.network_shared_folders)
        else -> stringResource(R.string.shelf_add_network_folder)
    }
}

private val SmbPath.displayName: String
    get() = if (path.isEmpty()) share else "$share/$path"

@StringRes
private fun messageOf(error: ConnectionError): Int =
    when (error) {
        ConnectionError.PASSWORD_MISSING -> R.string.network_password_missing
        ConnectionError.LOGIN_REFUSED -> R.string.network_login_refused
        ConnectionError.UNREACHABLE -> R.string.network_unreachable
    }
