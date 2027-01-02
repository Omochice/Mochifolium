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
class ButtonPlaceStoreTest {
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
