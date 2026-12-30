package io.github.omochice.mochifolium.reader

import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.input.DragEvent
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.preferences.ReadingProgression
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link

/** Turns to the start of the next or previous chapter after a sideways swipe. */
@OptIn(ExperimentalReadiumApi::class)
internal class ChapterSwipeListener(
    private val navigator: EpubNavigatorFragment,
    private val chapters: List<Link>,
    private val density: Float,
) : InputListener {
    override fun onDrag(event: DragEvent): Boolean {
        if (event.type == DragEvent.Type.End) {
            chapterTurnOf(
                    x = event.offset.x / density,
                    y = event.offset.y / density,
                    isRightToLeft =
                        navigator.settings.value.readingProgression == ReadingProgression.RTL,
                )
                ?.let(::turn)
        }
        // Claiming the drag would keep the page from scrolling.
        return false
    }

    private fun turn(turn: ChapterTurn) {
        val current = navigator.currentLocator.value.href
        val index = chapters.indexOfFirst { it.url().isEquivalent(current) }
        if (index < 0) return
        val target =
            when (turn) {
                ChapterTurn.PREVIOUS -> index - 1
                ChapterTurn.NEXT -> index + 1
            }
        // Not goBackward, which would open the previous chapter at its end.
        chapters.getOrNull(target)?.let { navigator.go(it) }
    }
}
