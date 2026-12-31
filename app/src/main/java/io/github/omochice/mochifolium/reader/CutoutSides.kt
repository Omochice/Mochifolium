package io.github.omochice.mochifolium.reader

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** How far the screen goes on beyond each side of the page, next to a display cutout. */
internal data class CutoutSides(val left: Dp, val right: Dp) {
    fun on(isLeft: Boolean): Dp = if (isLeft) left else right
}

/** Paints a strip outside one side of the content, as high as the content and [width] wide. */
internal fun Modifier.drawBeyond(isLeft: Boolean, width: Dp, colour: Color): Modifier = drawBehind {
    val start = if (isLeft) -width.toPx() else size.width
    drawRect(colour, Offset(start, 0f), Size(width.toPx(), size.height))
}
