package io.github.omochice.mochifolium.reader

import org.json.JSONObject
import org.readium.r2.navigator.epub.EpubNavigatorFragment

/**
 * Puts [anchor] at the start of the screen after a jump to it.
 *
 * Readium leaves it behind the status bar, ignoring the `scroll-padding-top` of CSS, and does not
 * scroll sideways to it in vertical text.
 *
 * @return false when the jump is not over yet.
 */
internal suspend fun EpubNavigatorFragment.finishJumpTo(
    anchor: String,
    coveredTopInDp: Float,
): Boolean =
    evaluateJavascript(
        """
        ((anchor, coveredTop) => {
          const box = document.getElementById(anchor)?.getBoundingClientRect();
          if (!box || document.readyState !== "complete") return false;
          const page = document.scrollingElement;
          const isAtEnd = page.scrollTop + page.clientHeight >= page.scrollHeight - 2;
          const isVertical = getComputedStyle(document.body).writingMode === "vertical-rl";
          if (isVertical) {
            page.scrollLeft += box.right - page.clientWidth;
          } else if (Math.abs(box.top) <= 2 || (isAtEnd && box.top > 0)) {
            page.scrollTop -= Math.max(0, coveredTop - box.top);
          } else {
            return false;
          }
          window.lastJump = { anchor, x: page.scrollLeft, y: page.scrollTop };
          return true;
        })(${JSONObject.quote(anchor)}, $coveredTopInDp)
        """
            .trimIndent()
    ) == "true"
