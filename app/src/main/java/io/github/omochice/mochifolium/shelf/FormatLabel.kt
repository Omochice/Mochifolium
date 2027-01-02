package io.github.omochice.mochifolium.shelf

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.book.BookFormat

/** Names the format of a book, as a leaf in the top left corner of its cover. */
@Composable
internal fun FormatLabel(format: BookFormat, modifier: Modifier = Modifier) {
    val colours = MaterialTheme.colorScheme
    val (background, text) =
        when (format) {
            BookFormat.EPUB -> colours.inversePrimary to colours.inverseSurface
            BookFormat.PDF -> colours.inverseSurface to colours.inverseOnSurface
        }
    Surface(
        modifier,
        color = background,
        contentColor = text,
        shape =
            MaterialTheme.shapes.small.copy(
                topEnd = CornerSize(2.dp),
                bottomEnd = CornerSize(12.dp),
                bottomStart = CornerSize(2.dp),
            ),
    ) {
        Text(
            format.name,
            Modifier.padding(start = 8.dp, top = 3.dp, end = 10.dp, bottom = 3.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
