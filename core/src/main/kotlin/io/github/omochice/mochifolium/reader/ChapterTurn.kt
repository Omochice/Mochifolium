package io.github.omochice.mochifolium.reader

import kotlin.math.abs

private const val MINIMUM_DISTANCE_DP = 96f
private const val MINIMUM_SLOPE = 2f

/** Which way a swipe leads from the chapter being read. */
enum class ChapterTurn {
    PREVIOUS,
    NEXT,
}

/**
 * Tells a deliberate sideways swipe from a finger that drifted while scrolling.
 *
 * @param x how far the finger moved to the right, in dp.
 * @param y how far the finger moved down, in dp.
 * @return the chapter to turn to, or null when the movement is not such a swipe.
 */
fun chapterTurnOf(x: Float, y: Float, isRightToLeft: Boolean): ChapterTurn? =
    when {
        abs(x) < MINIMUM_DISTANCE_DP || abs(x) <= abs(y) * MINIMUM_SLOPE -> null
        (x < 0) != isRightToLeft -> ChapterTurn.NEXT
        else -> ChapterTurn.PREVIOUS
    }
