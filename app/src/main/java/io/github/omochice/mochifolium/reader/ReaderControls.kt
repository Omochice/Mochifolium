package io.github.omochice.mochifolium.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val MARGIN = 16.dp

private class OpenContents(val current: Chapter?)

/** Floats over the page and lets the reader move between chapters. */
@Composable
internal fun ReaderControls(
    contents: TableOfContents,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var opened by remember { mutableStateOf<OpenContents?>(null) }

    Box(modifier.fillMaxSize()) {
        ContentsButton(
            onClick = { scope.launch { opened = OpenContents(contents.currentChapter()) } },
            Modifier.align(Alignment.BottomEnd).padding(MARGIN),
        )
    }
    opened?.let {
        ContentsSheet(
            contents.chapters,
            it.current,
            onSelect = { _, target -> scope.launch { contents.goTo(target) } },
            onDismiss = { opened = null },
        )
    }
}
