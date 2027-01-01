package io.github.omochice.mochifolium.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterTurnTest {
    @Test
    fun `a long swipe to the left turns to the next chapter`() {
        assertEquals(ChapterTurn.NEXT, chapterTurnOf(x = -96f, y = 0f, isRightToLeft = false))
    }

    @Test
    fun `a long swipe to the right turns to the previous chapter`() {
        assertEquals(ChapterTurn.PREVIOUS, chapterTurnOf(x = 96f, y = 0f, isRightToLeft = false))
    }

    @Test
    fun `the directions are swapped in a right-to-left book`() {
        assertEquals(ChapterTurn.PREVIOUS, chapterTurnOf(x = -96f, y = 0f, isRightToLeft = true))
        assertEquals(ChapterTurn.NEXT, chapterTurnOf(x = 96f, y = 0f, isRightToLeft = true))
    }

    @Test
    fun `a short swipe turns no chapter`() {
        assertNull(chapterTurnOf(x = -95f, y = 0f, isRightToLeft = false))
        assertNull(chapterTurnOf(x = 95f, y = 0f, isRightToLeft = false))
    }

    @Test
    fun `a swipe that is not clearly sideways turns no chapter`() {
        assertNull(chapterTurnOf(x = -200f, y = 100f, isRightToLeft = false))
        assertNull(chapterTurnOf(x = -200f, y = -100f, isRightToLeft = false))
        assertEquals(ChapterTurn.NEXT, chapterTurnOf(x = -200f, y = 99f, isRightToLeft = false))
    }
}
