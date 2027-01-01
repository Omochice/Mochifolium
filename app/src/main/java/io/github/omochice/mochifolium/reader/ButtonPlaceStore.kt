package io.github.omochice.mochifolium.reader

import android.content.SharedPreferences
import androidx.core.content.edit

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
