package io.github.omochice.mochifolium.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.shelf.ShelfItem

/** Floats over the shelf and opens the last read book where it was left. */
@Composable
fun ContinueReadingBar(book: ShelfItem, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colours = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onContinue,
            modifier = Modifier.widthIn(max = 600.dp),
            shape = RoundedCornerShape(20.dp),
            color = colours.inverseSurface,
            contentColor = colours.inverseOnSurface,
            shadowElevation = 6.dp,
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Without the key, the previous cover stays until the new one is decoded.
                key(book.id) { Cover(book, Modifier.size(width = 40.dp, height = 60.dp)) }
                ReadingPosition(book, Modifier.weight(1f))
                Button(
                    onClick = onContinue,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colours.inversePrimary,
                            contentColor = colours.inverseSurface,
                        ),
                ) {
                    Text(stringResource(R.string.shelf_continue))
                }
            }
        }
    }
}

@Composable
private fun ReadingPosition(book: ShelfItem, modifier: Modifier = Modifier) {
    val colours = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            book.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
            progress = { book.totalProgression?.toFloat() ?: 0f },
            modifier = Modifier.fillMaxWidth(),
            color = colours.inversePrimary,
            trackColor = colours.inverseOnSurface.copy(alpha = 0.24f),
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            progressLabel(book.totalProgression),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
