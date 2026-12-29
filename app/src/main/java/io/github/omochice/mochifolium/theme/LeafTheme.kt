package io.github.omochice.mochifolium.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFFDF5E1)
private val Ink = Color(0xFF22301A)
private val FadedInk = Color(0xFF55603F)
private val Leaf = Color(0xFF4F7A22)
private val PaleLeaf = Color(0xFFE4EBC4)
private val DeepLeaf = Color(0xFF2F4F25)
private val YoungLeaf = Color(0xFFC5D86D)

/** The `Leaf` set of the `Colours` variables in `doc/design.fig`. */
private val LeafColours =
    lightColorScheme(
        primary = Leaf,
        onPrimary = Color.White,
        secondaryContainer = PaleLeaf,
        onSecondaryContainer = Ink,
        background = Paper,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = Color(0xFFEADFC0),
        onSurfaceVariant = FadedInk,
        surfaceContainer = Color(0xFFFFFBF0),
        inverseSurface = DeepLeaf,
        inverseOnSurface = Paper,
        inversePrimary = YoungLeaf,
    )

/** The look of the app: paper and leaves, after its launcher icon. */
@Composable
fun LeafTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LeafColours, content = content)
}
