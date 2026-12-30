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
        ((x, y) => {
          const { body, documentElement } = document;
          let element = document.elementFromPoint(x, y);
          let widensPage = false;
          while (element && element !== body && element !== documentElement) {
            const { overflowX } = getComputedStyle(element);
            const isBox = ["auto", "scroll"].includes(overflowX);
            if (isBox && element.scrollWidth > element.clientWidth) return true;
            // Whatever is wider inside is cut off here, so it does not make the page scroll.
            if (overflowX !== "visible") widensPage = false;
            if (element.getBoundingClientRect().width > documentElement.clientWidth) widensPage = true;
            element = element.parentElement;
          }
          return widensPage;
        })(${point.x}, ${point.y})
        """
            .trimIndent()
    ) == "true"
