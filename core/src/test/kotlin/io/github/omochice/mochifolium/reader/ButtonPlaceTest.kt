package io.github.omochice.mochifolium.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonPlaceTest {
    @Test
    fun `the button goes to the nearer side and keeps its height`() {
        assertEquals(ButtonPlace(isLeft = true, height = 0.25f), placeNear(49f, 50f, 100f, 200f))
        assertEquals(ButtonPlace(isLeft = false, height = 0.25f), placeNear(51f, 50f, 100f, 200f))
    }

    @Test
    fun `the height is kept in proportion when the room changes`() {
        val place = ButtonPlace(isLeft = false, height = 0.5f)

        assertEquals(100f to 100f, place.xIn(100f) to place.yIn(200f))
        assertEquals(200f to 50f, place.xIn(200f) to place.yIn(100f))
    }

    @Test
    fun `a room too low for the button to move leaves it at the top`() {
        assertEquals(0f, placeNear(0f, 0f, 100f, 0f).height)
    }
}
