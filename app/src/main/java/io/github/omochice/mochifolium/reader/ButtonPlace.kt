package io.github.omochice.mochifolium.reader

/**
 * Where the contents button rests, at one side of the page.
 *
 * @property height from 0.0 at the top to 1.0 at the bottom, so that it fits any screen.
 */
internal data class ButtonPlace(val isLeft: Boolean, val height: Float) {
    /** @param roomWidth how far the button can move sideways. */
    fun xIn(roomWidth: Float): Float = if (isLeft) 0f else roomWidth

    /** @param roomHeight how far the button can move up and down. */
    fun yIn(roomHeight: Float): Float = height * roomHeight
}

/** @return the resting place for a button let go at [x] and [y]. */
internal fun placeNear(x: Float, y: Float, roomWidth: Float, roomHeight: Float): ButtonPlace =
    ButtonPlace(
        isLeft = x < roomWidth / 2,
        height = if (roomHeight > 0) (y / roomHeight).coerceIn(0f, 1f) else 0f,
    )
