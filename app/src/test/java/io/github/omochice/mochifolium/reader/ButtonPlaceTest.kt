package io.github.omochice.mochifolium.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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

    @Test
    fun `the button starts at the bottom right and is found again where it was left`() {
        val preferences =
            ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences("test", Context.MODE_PRIVATE)
        assertEquals(ButtonPlace(isLeft = false, height = 1f), ButtonPlaceStore(preferences).load())

        val moved = ButtonPlace(isLeft = true, height = 0.25f)
        ButtonPlaceStore(preferences).save(moved)

        assertEquals(moved, ButtonPlaceStore(preferences).load())
    }
}
