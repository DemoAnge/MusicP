package com.example.music.ui.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.music.core.theme.Accent
import com.example.music.core.theme.ArtistGray
import com.example.music.core.theme.OnBackground
import com.example.music.core.theme.Surface
import com.example.music.core.theme.SurfaceElevated
import com.example.music.domain.model.PlaybackSource
import com.example.music.domain.model.PlayerState
import com.example.music.domain.model.Track
import com.example.music.domain.player.WebBridgeOps
import com.example.music.ui.components.AlbumArt
import com.example.music.ui.components.PlayingBars
import kotlin.math.roundToInt

private data class QueueDrag(
    val fromIndex: Int,
    val targetIndex: Int,
    val offsetY: Float,
    val anchorY: Float,
    val stride: Float,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    playerState: PlayerState,
    onDismiss: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dragState = remember { mutableStateOf<QueueDrag?>(null) }
    val drag = dragState.value
    val rowTops = remember { mutableMapOf<Int, Float>() }
    val boxRootY = remember { mutableFloatStateOf(0f) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Cola", style = MaterialTheme.typography.titleLarge, color = OnBackground)
            Text(
                text = "${playerState.queue.size} canciones · toca para elegir, mantén pulsado y arrastra",
                style = MaterialTheme.typography.bodyMedium,
                color = ArtistGray,
            )
            Spacer(Modifier.height(12.dp))
            if (playerState.queue.isEmpty()) {
                Text("La cola está vacía.", color = ArtistGray, style = MaterialTheme.typography.bodyMedium)
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { boxRootY.floatValue = it.positionInRoot().y },
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(
                            playerState.queue,
                            key = { _, track -> track.id },
                        ) { index, track ->
                            QueueRow(
                                track = track,
                                index = index,
                                lastIndex = playerState.queue.lastIndex,
                                isCurrent = index == playerState.queueIndex,
                                isPlaying = index == playerState.queueIndex && playerState.isPlaying,
                                drag = drag,
                                onReportTop = { top -> rowTops[index] = top },
                                onDragChange = { dragState.value = it },
                                onPlay = { onPlayIndex(index) },
                                onRemove = { onRemove(track.id) },
                                onMove = onMove,
                                rowTop = { rowTops[index] ?: boxRootY.floatValue },
                                nextRowTop = { rowTops[index + 1] },
                                previousRowTop = { rowTops[index - 1] },
                                boxRoot = { boxRootY.floatValue },
                            )
                        }
                    }
                    if (drag != null) {
                        val track = playerState.queue.getOrNull(drag.fromIndex)
                        if (track != null) {
                            QueueRowFace(
                                track = track,
                                isCurrent = drag.fromIndex == playerState.queueIndex,
                                isPlaying = drag.fromIndex == playerState.queueIndex && playerState.isPlaying,
                                onRemove = {},
                                showRemove = false,
                                modifier = Modifier
                                    .offset {
                                        IntOffset(0, (drag.anchorY + drag.offsetY).roundToInt())
                                    }
                                    .fillMaxWidth()
                                    .zIndex(2f)
                                    .graphicsLayer {
                                        scaleX = 1.03f
                                        scaleY = 1.03f
                                        shadowElevation = 18f
                                        alpha = 0.98f
                                    }
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SurfaceElevated)
                                    .border(1.dp, Accent, RoundedCornerShape(8.dp))
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    track: Track,
    index: Int,
    lastIndex: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    drag: QueueDrag?,
    onReportTop: (Float) -> Unit,
    onDragChange: (QueueDrag?) -> Unit,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onMove: (Int, Int) -> Unit,
    rowTop: () -> Float,
    nextRowTop: () -> Float?,
    previousRowTop: () -> Float?,
    boxRoot: () -> Float,
) {
    val density = LocalDensity.current
    val spacingPx = with(density) { 2.dp.toPx() }
    val indexState = rememberUpdatedState(index)
    val lastIndexState = rememberUpdatedState(lastIndex)
    val playState = rememberUpdatedState(onPlay)
    val moveState = rememberUpdatedState(onMove)
    val isDragged = drag?.fromIndex == index
    val isDrop = drag != null && drag.targetIndex == index && drag.targetIndex != drag.fromIndex
    val shift = if (drag == null) {
        0f
    } else {
        QueueDragMath.neighborShiftPx(index, drag.fromIndex, drag.targetIndex, drag.stride)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragged) 1f else 0f)
            .onGloballyPositioned { onReportTop(it.positionInRoot().y) },
    ) {
        if (isDragged) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Accent.copy(alpha = 0.14f))
                    .border(1.dp, Accent, RoundedCornerShape(8.dp)),
            )
        }
        if (isDrop) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Accent),
            )
        }
        QueueRowFace(
            track = track,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            onRemove = onRemove,
            showRemove = true,
            modifier = Modifier
                .offset { IntOffset(0, shift.roundToInt()) }
                .fillMaxWidth()
                .graphicsLayer { alpha = if (isDragged) 0f else 1f }
                .padding(vertical = 4.dp, horizontal = 4.dp),
            dragModifier = Modifier.pointerInput(track.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val longPress = awaitLongPressOrCancellation(down.id)
                        if (longPress == null) {
                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (up != null && !up.pressed && !up.isConsumed) playState.value()
                            return@awaitEachGesture
                        }
                        longPress.consume()
                        val from = indexState.value
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        val top = rowTop()
                        val stride = rowStride(top, nextRowTop(), previousRowTop(), height, spacingPx)
                        var current = QueueDrag(
                            fromIndex = from,
                            targetIndex = from,
                            offsetY = 0f,
                            anchorY = top - boxRoot(),
                            stride = stride,
                        )
                        onDragChange(current)
                        val finished = drag(longPress.id) { change ->
                            val offset = current.offsetY + change.positionChange().y
                            current = current.copy(
                                offsetY = offset,
                                targetIndex = QueueDragMath.targetIndex(
                                    from,
                                    offset,
                                    current.stride,
                                    lastIndexState.value,
                                ),
                            )
                            onDragChange(current)
                            change.consume()
                        }
                        onDragChange(null)
                        if (finished && current.fromIndex != current.targetIndex) {
                            moveState.value(current.fromIndex, current.targetIndex)
                        }
                    }
                },
        )
    }
}

private fun rowStride(
    top: Float,
    nextTop: Float?,
    previousTop: Float?,
    height: Float,
    spacingPx: Float,
): Float {
    val measured = when {
        nextTop != null -> nextTop - top
        previousTop != null -> top - previousTop
        else -> height + spacingPx
    }
    return measured.coerceAtLeast(1f)
}

@Composable
private fun QueueRowFace(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onRemove: () -> Unit,
    showRemove: Boolean,
    modifier: Modifier = Modifier,
    dragModifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = dragModifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(track = track, size = 44.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) Accent else OnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (track.source == PlaybackSource.WEB) {
                        WebBridgeOps.sourceSubtitle(track.artist)
                    } else {
                        track.artist
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArtistGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isPlaying) {
                PlayingBars()
                Spacer(Modifier.width(4.dp))
            }
        }
        if (showRemove) {
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Quitar de la cola", tint = ArtistGray)
            }
        }
    }
}
