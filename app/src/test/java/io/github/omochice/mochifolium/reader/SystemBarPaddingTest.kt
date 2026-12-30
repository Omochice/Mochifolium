package io.github.omochice.mochifolium.reader

import android.graphics.Rect
import android.view.View
import android.widget.FrameLayout
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SystemBarPaddingTest {
    private val page = FrameLayout(ApplicationProvider.getApplicationContext())

    @Test
    fun `the page stays clear of the system bars and the display cutout`() {
        page.padForSystemBars(isTopLeftToPage = false)
        page.dispatchBars()
        assertEquals(Rect(30, 60, 0, 40), page.padding())
    }

    @Test
    fun `a page that leaves room at its start scrolls behind the status bar`() {
        page.padForSystemBars(isTopLeftToPage = true)
        page.dispatchBars()
        assertEquals(Rect(30, 0, 0, 40), page.padding())
    }

    private fun View.dispatchBars() {
        ViewCompat.dispatchApplyWindowInsets(
            this,
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 60, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 40))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(30, 0, 0, 0))
                .build(),
        )
    }

    private fun View.padding() = Rect(paddingLeft, paddingTop, paddingRight, paddingBottom)
}
