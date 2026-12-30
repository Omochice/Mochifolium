package io.github.omochice.mochifolium.reader

import android.graphics.PointF
import org.readium.r2.navigator.epub.EpubNavigatorFragment

/**
 * Tells whether swiping sideways at [point] scrolls the content there, such as a wide table.
 *
 * Such content either scrolls inside its own box or, without one, makes the whole page scroll.
 *
 * @param point a position in the navigator view, in dp.
 */
internal suspend fun EpubNavigatorFragment.scrollsSidewaysAt(point: PointF): Boolean =
    evaluateJavascript(
        """
        (function (x, y) {
          const pageWidth = document.documentElement.clientWidth;
          let e = document.elementFromPoint(x, y);
          for (; e && e !== document.body && e !== document.documentElement; e = e.parentElement) {
            const overflow = getComputedStyle(e).overflowX;
            const isBox = overflow === "auto" || overflow === "scroll";
            if (isBox && e.scrollWidth > e.clientWidth) return true;
            if (e.getBoundingClientRect().width > pageWidth) return true;
          }
          return false;
        })(${point.x}, ${point.y})
        """
            .trimIndent()
    ) == "true"
