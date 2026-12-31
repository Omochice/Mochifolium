package io.github.omochice.mochifolium.reader

import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Keeps the children of this view clear of the system bars and the display cutout.
 *
 * @param isTopLeftToPage whether the children make room for the status bar by themselves.
 * @param onChange told what is covered, also when the screen is turned upside down, which does not
 *   recreate the activity.
 */
internal fun View.padForSystemBars(
    isTopLeftToPage: Boolean,
    onChange: (CoveredSides) -> Unit = {},
) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val covered = insets.getInsets(SYSTEM_BARS)
        view.setPadding(
            covered.left,
            if (isTopLeftToPage) 0 else covered.top,
            covered.right,
            covered.bottom,
        )
        onChange(CoveredSides(covered, insets.cutoutSides()))
        WindowInsetsCompat.CONSUMED
    }
    requestApplyInsets()
}

/** @return how much the status bar or the display cutout covers at the top, in dp. */
internal fun View.coveredTopInDp(): Float =
    (ViewCompat.getRootWindowInsets(this)?.getInsets(SYSTEM_BARS)?.top ?: 0) /
        resources.displayMetrics.density

/** @return how much of each side is left empty for the display cutout alone, in pixels. */
private fun WindowInsetsCompat.cutoutSides(): Insets {
    val bars = getInsets(WindowInsetsCompat.Type.systemBars())
    val cutout = getInsets(WindowInsetsCompat.Type.displayCutout())
    return Insets.of(
        if (bars.left == 0) cutout.left else 0,
        0,
        if (bars.right == 0) cutout.right else 0,
        0,
    )
}

private val SYSTEM_BARS =
    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
