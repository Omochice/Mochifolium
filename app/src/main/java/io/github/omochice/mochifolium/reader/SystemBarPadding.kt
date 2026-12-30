package io.github.omochice.mochifolium.reader

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Keeps the children of this view clear of the system bars and the display cutout. */
internal fun View.padForSystemBars() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val covered =
            insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
        view.setPadding(covered.left, covered.top, covered.right, covered.bottom)
        // Readium would otherwise pad for the display cutout a second time.
        WindowInsetsCompat.CONSUMED
    }
}
