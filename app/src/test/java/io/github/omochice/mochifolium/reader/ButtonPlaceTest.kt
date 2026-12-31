package io.github.omochice.mochifolium.reader

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ButtonPlaceTest {
    private val room = Size(width = 100f, height = 200f)

    @Test
    fun `the button goes to the nearer side and keeps its height`() {
        assertEquals(ButtonPlace(isLeft = true, height = 0.25f), placeNear(Offset(49f, 50f), room))
        assertEquals(ButtonPlace(isLeft = false, height = 0.25f), placeNear(Offset(51f, 50f), room))
    }

    @Test
    fun `the height is kept in proportion when the room changes`() {
        val place = ButtonPlace(isLeft = false, height = 0.5f)

        assertEquals(Offset(100f, 100f), place.offsetIn(room))
        assertEquals(Offset(200f, 50f), place.offsetIn(Size(200f, 100f)))
    }

    @Test
    fun `a room too low for the button to move leaves it at the top`() {
        assertEquals(0f, placeNear(Offset(0f, 0f), Size(100f, 0f)).height)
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
