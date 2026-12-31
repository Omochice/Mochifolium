package io.github.omochice.mochifolium.reader

import org.json.JSONArray
import org.readium.r2.navigator.epub.EpubNavigatorFragment

/**
 * Tells which of [anchors] the reader has scrolled to in the file on the screen.
 *
 * An anchor counts from the first third of the screen on, where the eyes are when reading. The one
 * jumped to counts wherever it is until the page is scrolled, because the last ones of a file
 * cannot be scrolled up that far.
 */
internal suspend fun EpubNavigatorFragment.reachedAnchors(anchors: List<String>): Set<String> {
    val reached =
        evaluateJavascript(
            """
            ((anchors) => {
              const { clientWidth, clientHeight } = document.documentElement;
              const isVertical = getComputedStyle(document.body).writingMode === "vertical-rl";
              const { scrollLeft, scrollTop } = document.scrollingElement;
              const jump = window.lastJump;
              const isStill =
                jump && Math.abs(jump.x - scrollLeft) <= 2 && Math.abs(jump.y - scrollTop) <= 2;
              return anchors.filter((anchor) => {
                if (isStill && jump.anchor === anchor) return true;
                const box = document.getElementById(anchor)?.getBoundingClientRect();
                if (!box) return false;
                return isVertical ? box.right >= clientWidth * 2 / 3 : box.top <= clientHeight / 3;
              });
            })(${JSONArray(anchors)})
            """
                .trimIndent()
        )
    // The page answers "null" when it is not loaded yet.
    if (reached == null || !reached.startsWith("[")) return emptySet()
    val names = JSONArray(reached)
    return List(names.length(), names::getString).toSet()
}
