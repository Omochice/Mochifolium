package io.github.omochice.mochifolium.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.omochice.mochifolium.R
import kotlinx.coroutines.launch

/** How many lines before the current chapter stay visible when the list opens. */
private const val LINES_BEFORE_CURRENT = 2

/** Deeper chapters are not indented any further, or long titles would have no room left. */
private const val DEEPEST_INDENT = 5

/**
 * Lists the chapters of a book over its page.
 *
 * @param current the chapter being read, if any.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContentsSheet(
    chapters: List<Chapter>,
    current: Chapter?,
    onSelect: (Chapter, ChapterTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Text(
            stringResource(R.string.contents_title),
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        if (chapters.isEmpty()) {
            Text(
                stringResource(R.string.contents_none),
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            ChapterList(chapters, chapters.indexOfFirst { it === current }) { chapter, target ->
                onSelect(chapter, target)
                scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
            }
        }
    }
}

@Composable
private fun ChapterList(
    chapters: List<Chapter>,
    currentIndex: Int,
    onSelect: (Chapter, ChapterTarget) -> Unit,
) {
    val list = rememberLazyListState((currentIndex - LINES_BEFORE_CURRENT).coerceAtLeast(0))
    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 12.dp), list) {
        itemsIndexed(chapters) { index, chapter ->
            ChapterLine(chapter, isCurrent = index == currentIndex, onSelect)
        }
    }
}

@Composable
private fun ChapterLine(
    chapter: Chapter,
    isCurrent: Boolean,
    onSelect: (Chapter, ChapterTarget) -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    val isTopLevel = chapter.depth == 0
    val target = chapter.target
    Text(
        chapter.title,
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) colours.secondaryContainer else Color.Transparent)
            .clickable(enabled = target != null) { target?.let { onSelect(chapter, it) } }
            .semantics { selected = isCurrent }
            .padding(vertical = 12.dp)
            .padding(
                start = 12.dp + 20.dp * chapter.depth.coerceAtMost(DEEPEST_INDENT),
                end = 12.dp,
            ),
        color = if (isTopLevel || isCurrent) colours.onSurface else colours.onSurfaceVariant,
        fontWeight = if (isTopLevel || isCurrent) FontWeight.SemiBold else null,
        style = MaterialTheme.typography.bodyLarge,
    )
}
