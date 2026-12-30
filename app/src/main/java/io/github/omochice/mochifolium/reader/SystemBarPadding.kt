package io.github.omochice.mochifolium.reader

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Keeps the children of this view clear of the system bars and the display cutout.
 *
 * @param isTopLeftToPage whether the children make room for the status bar by themselves.
 */
internal fun View.padForSystemBars(isTopLeftToPage: Boolean) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val covered = insets.getInsets(SYSTEM_BARS)
        view.setPadding(
            covered.left,
            if (isTopLeftToPage) 0 else covered.top,
            covered.right,
            covered.bottom,
        )
        WindowInsetsCompat.CONSUMED
    }
    requestApplyInsets()
}

/** @return how much the status bar or the display cutout covers at the top, in dp. */
internal fun View.coveredTopInDp(): Float =
    (ViewCompat.getRootWindowInsets(this)?.getInsets(SYSTEM_BARS)?.top ?: 0) /
        resources.displayMetrics.density

private val SYSTEM_BARS =
    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
