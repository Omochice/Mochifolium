package io.github.omochice.mochifolium.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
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
    val resources = LocalResources.current
    val messages = remember { SnackbarHostState() }
    var opened by remember { mutableStateOf<OpenContents?>(null) }

    fun jump(chapter: Chapter, target: ChapterTarget) {
        val before = contents.position
        scope.launch { contents.goTo(target) }
        messages.currentSnackbarData?.dismiss()
        scope.launch {
            val answer =
                messages.showSnackbar(
                    resources.getString(R.string.contents_moved, chapter.title),
                    resources.getString(R.string.contents_go_back),
                    duration = SnackbarDuration.Short,
                )
            if (answer == SnackbarResult.ActionPerformed) contents.goBack(before)
        }
    }

    Box(modifier.fillMaxSize()) {
        ContentsButton(
            onClick = { scope.launch { opened = OpenContents(contents.currentChapter()) } },
            Modifier.align(Alignment.BottomEnd).padding(MARGIN),
        )
        SnackbarHost(
            messages,
            Modifier.align(Alignment.BottomCenter).padding(bottom = MARGIN + CONTENTS_BUTTON_SIZE),
        )
    }
    opened?.let {
        ContentsSheet(contents.chapters, it.current, ::jump, onDismiss = { opened = null })
    }
}
