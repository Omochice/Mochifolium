package io.github.omochice.mochifolium.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.shelf.Shelf

/** Tells which place of the shelf is shown, and leads back up and to adding books. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryTopBar(
    shelf: Shelf,
    onGoUp: () -> Unit,
    add: AddActions,
    modifier: Modifier = Modifier,
) {
    val name = shelf.name
    TopAppBar(
        modifier = modifier,
        title = { if (name == null) AppTitle() else PlaceTitle(name, shelf.title) },
        navigationIcon = {
            if (name != null) {
                IconButton(onClick = onGoUp) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.shelf_go_up),
                    )
                }
            }
        },
        actions = { AddMenu(add) },
    )
}

@Composable
private fun AppTitle() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(colorResource(R.color.ic_launcher_background)),
            contentAlignment = Alignment.Center,
        ) {
            // The foreground of an adaptive icon has a margin for the mask of the launcher.
            Image(
                painterResource(R.mipmap.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.requiredSize(60.dp),
            )
        }
        Text(stringResource(R.string.app_name))
    }
}

@Composable
private fun PlaceTitle(name: String, path: String?) {
    Column {
        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (path != null && path != name) {
            Text(
                path,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis,
            )
        }
    }
}

@Composable
private fun AddMenu(add: AddActions) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        FilledTonalIconButton(onClick = { isOpen = true }) {
            Icon(
                painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.shelf_add),
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shelf_add_book)) },
                onClick = {
                    isOpen = false
                    add.addBook()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shelf_add_folder)) },
                onClick = {
                    isOpen = false
                    add.addFolder()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shelf_add_network_folder)) },
                onClick = {
                    isOpen = false
                    add.addNetworkFolder()
                },
            )
        }
    }
}
