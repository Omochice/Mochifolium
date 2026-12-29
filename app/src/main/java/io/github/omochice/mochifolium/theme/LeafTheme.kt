package io.github.omochice.mochifolium.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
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

private val NightPaper = Color(0xFF1D1813)
private val NightInk = Color(0xFFF0E6D2)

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

/** The `Leaf dark` set of the `Colours` variables in `doc/design.fig`. */
private val DarkLeafColours =
    darkColorScheme(
        primary = Color(0xFFA5CC6B),
        onPrimary = NightPaper,
        secondaryContainer = Color(0xFF39351F),
        onSecondaryContainer = Color(0xFFEDE6C8),
        background = NightPaper,
        onBackground = NightInk,
        surface = NightPaper,
        onSurface = NightInk,
        surfaceVariant = Color(0xFF40372B),
        onSurfaceVariant = Color(0xFFCBBFA8),
        surfaceContainer = Color(0xFF2C251D),
        inverseSurface = Color(0xFF35562A),
        inverseOnSurface = Paper,
        inversePrimary = YoungLeaf,
    )

internal fun leafColours(isDark: Boolean): ColorScheme =
    if (isDark) DarkLeafColours else LeafColours

/** The look of the app: paper and leaves, after its launcher icon, by day or by night. */
@Composable
fun LeafTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = leafColours(isDark), content = content)
}
