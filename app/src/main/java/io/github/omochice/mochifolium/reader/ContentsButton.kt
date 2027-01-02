package io.github.omochice.mochifolium.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import io.github.omochice.mochifolium.R
import kotlinx.coroutines.launch

/** The height of [ContentsButton]. */
internal val CONTENTS_BUTTON_HEIGHT = 48.dp

private val WIDTH = 40.dp
private val ROUND = 20.dp

private const val SEE_THROUGH = 0.4f

/**
 * Opens the table of contents, and can be dragged out of the way within the space it is given.
 *
 * It rests against one side of that space like a tab, whose colour reaches the edge of the screen.
 */
@Composable
internal fun ContentsButton(
    place: ButtonPlace,
    onMove: (ButtonPlace) -> Unit,
    onClick: () -> Unit,
    cutouts: CutoutSides,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val room =
            with(LocalDensity.current) {
                Size(
                    (maxWidth - WIDTH).toPx().coerceAtLeast(0f),
                    (maxHeight - CONTENTS_BUTTON_HEIGHT).toPx().coerceAtLeast(0f),
                )
            }
        val scope = rememberCoroutineScope()
        val offset = remember(room) { Animatable(place.offsetIn(room), Offset.VectorConverter) }
        val currentOnMove by rememberUpdatedState(onMove)

        var isDragged by remember { mutableStateOf(false) }
        val outerCorner by animateDpAsState(if (isDragged) ROUND else 0.dp)
        val beyond by animateDpAsState(if (isDragged) 0.dp else cutouts.on(place.isLeft))
        val colour = MaterialTheme.colorScheme.inverseSurface.copy(alpha = SEE_THROUGH)
        fun settle() {
            isDragged = false
            val resting = placeNear(offset.value.x, offset.value.y, room.width, room.height)
            currentOnMove(resting)
            scope.launch { offset.animateTo(resting.offsetIn(room)) }
        }
        Box(
            Modifier.offset { offset.value.round() }
                .size(WIDTH, CONTENTS_BUTTON_HEIGHT)
                // At the side of the screen a drag would otherwise be the back gesture.
                .systemGestureExclusion()
                .drawBeyond(place.isLeft, beyond, colour)
                .clip(tabShape(place.isLeft, outerCorner))
                .background(colour)
                .clickable(role = Role.Button, onClick = onClick)
                .pointerInput(room) {
                    detectDragGestures(
                        onDragStart = { isDragged = true },
                        onDragEnd = ::settle,
                        onDragCancel = ::settle,
                    ) { change, drag ->
                        change.consume()
                        val moved = offset.value + drag
                        val inside =
                            Offset(
                                moved.x.coerceIn(0f, room.width),
                                moved.y.coerceIn(0f, room.height),
                            )
                        scope.launch { offset.snapTo(inside) }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_toc),
                stringResource(R.string.contents_title),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

private fun ButtonPlace.offsetIn(room: Size) = Offset(xIn(room.width), yIn(room.height))

private fun tabShape(isLeft: Boolean, outerCorner: Dp): Shape =
    if (isLeft) RoundedCornerShape(outerCorner, ROUND, ROUND, outerCorner)
    else RoundedCornerShape(ROUND, outerCorner, outerCorner, ROUND)
