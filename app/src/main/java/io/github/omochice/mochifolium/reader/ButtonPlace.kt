package io.github.omochice.mochifolium.reader

import android.content.SharedPreferences
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.core.content.edit

/**
 * Where the contents button rests, at one side of the page.
 *
 * @property height from 0.0 at the top to 1.0 at the bottom, so that it fits any screen.
 */
internal data class ButtonPlace(val isLeft: Boolean, val height: Float)

/** @param room how far the button can move in each direction. */
internal fun ButtonPlace.offsetIn(room: Size): Offset =
    Offset(if (isLeft) 0f else room.width, height * room.height)

/** @return the resting place for a button let go at [offset]. */
internal fun placeNear(offset: Offset, room: Size): ButtonPlace =
    ButtonPlace(
        isLeft = offset.x < room.width / 2,
        height = if (room.height > 0) (offset.y / room.height).coerceIn(0f, 1f) else 0f,
    )

/** Remembers one place of the contents button for all books. */
internal class ButtonPlaceStore(private val preferences: SharedPreferences) {
    /** @return the bottom right when the button was never moved. */
    fun load(): ButtonPlace =
        ButtonPlace(
            isLeft = preferences.getBoolean(IS_LEFT, false),
            height = preferences.getFloat(HEIGHT, 1f),
        )

    fun save(place: ButtonPlace) = preferences.edit {
        putBoolean(IS_LEFT, place.isLeft)
        putFloat(HEIGHT, place.height)
    }

    private companion object {
        const val IS_LEFT = "contents_button_is_left"
        const val HEIGHT = "contents_button_height"
    }
}
