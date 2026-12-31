package io.github.omochice.mochifolium.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R

/** The width and height of [ContentsButton]. */
internal val CONTENTS_BUTTON_SIZE = 48.dp

private const val SEE_THROUGH = 0.4f

/** Opens the table of contents. */
@Composable
internal fun ContentsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(CONTENTS_BUTTON_SIZE)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = SEE_THROUGH))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_toc),
            stringResource(R.string.contents_title),
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
