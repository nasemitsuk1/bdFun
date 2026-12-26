package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoChapter
import com.aritxonly.bdfun.design.themedAccent
import com.kyant.shapes.Capsule

@Composable
fun FullscreenSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long = 0L,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    externalPressed: Boolean = false,
    externalLook: Float = 0f,
    scrub: FullscreenScrubActions = FullscreenScrubActions({}, {}, {}, {}),
    chapters: List<VideoChapter> = emptyList(),
    accentColor: Color = themedAccent(darkSurface = true),
    onInteract: () -> Unit = {},
) {

    val ui = remember { FullscreenSeekBarUiStateHolder() }
    val pressed by ui.pressed
    val dragRatio by ui.dragRatio
    val dragLook by ui.dragLook
    val ratio = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val latestRatio = rememberUpdatedState(ratio)
    val shown = if (dragRatio >= 0f) dragRatio else ratio
    BoxWithConstraints(
        modifier = modifier
            .height(24.dp)
            .fullscreenSeekGestures(durationMs, latestRatio, ui, onInteract, onSeek, scrub),
        contentAlignment = Alignment.CenterStart,
    ) {
        FullscreenSeekTrack(maxWidth, shown, durationMs, bufferedMs, pressed || externalPressed, dragLook, externalLook, chapters, accentColor)
    }
}

private fun Modifier.fullscreenSeekGestures(
    durationMs: Long, latestRatio: State<Float>, ui: FullscreenSeekBarUiStateHolder,
    onInteract: () -> Unit = {}, onSeek: (Long) -> Unit, scrub: FullscreenScrubActions,
): Modifier {
    var pressed by ui.pressed
    var dragRatio by ui.dragRatio
    var dragLook by ui.dragLook
    return pointerInput(durationMs) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            pressed = true
            dragLook = 0f
            val startX = down.position.x
            var lastX = startX
            var dragging = false
            var completedUp = false
            val anchorRatio = latestRatio.value
            onInteract()
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        completedUp = !change.isConsumed
                        break
                    }
                    val dx = change.position.x - lastX
                    if (!dragging && kotlin.math.abs(change.position.x - startX) > touchSlop) {
                        dragging = true
                        scrub.onScrubStart()
                        scrub.onScrubLook(0f)
                        if (durationMs > 0 && size.width > 0) {
                            dragRatio = (anchorRatio + (change.position.x - startX) / size.width)
                                .coerceIn(0f, 1f)
                            scrub.onScrubPreview((dragRatio * durationMs).toLong())
                        }
                    } else if (dragging) {
                        if (kotlin.math.abs(dx) > 0.5f && size.width > 0) {
                            dragLook = (dragLook + dx / (size.width * 0.08f))
                                .coerceIn(-1f, 1f)
                            scrub.onScrubLook(dragLook)
                        }
                        if (durationMs > 0 && size.width > 0) {
                            dragRatio = (dragRatio + dx / size.width).coerceIn(0f, 1f)
                            scrub.onScrubPreview((dragRatio * durationMs).toLong())
                        }
                    }
                    lastX = change.position.x
                    if (dragging) change.consume()
                }
                if (completedUp && durationMs > 0 && size.width > 0) {
                    val targetRatio = if (dragging && dragRatio >= 0f) {
                        dragRatio
                    } else {
                        (down.position.x / size.width).coerceIn(0f, 1f)
                    }
                    onSeek((targetRatio * durationMs).toLong())
                }
            } finally {
                dragRatio = -1f
                dragLook = 0f
                pressed = false
                if (dragging) {
                    scrub.onScrubEnd()
                    scrub.onScrubLook(0f)
                    scrub.onScrubPreview(-1L)
                }
            }
        }
    }
}

@Composable
private fun FullscreenSeekTrack(
    w: androidx.compose.ui.unit.Dp, shown: Float, durationMs: Long, bufferedMs: Long,
    thick: Boolean, dragLook: Float, externalLook: Float,
    chapters: List<VideoChapter>,
    accentColor: Color,
) {
    val thickness = if (thick) 4.dp else 2.5.dp
    val bufferedRatio = if (durationMs > 0) {
        (bufferedMs.toFloat() / durationMs).coerceIn(shown, 1f)
    } else {
        0f
    }
    val segments = LocalSponsorSegments.current
    Box(Modifier.fillMaxWidth().height(thickness).sponsorDots(segments) { durationMs }) {
        if (chapters.isNotEmpty() && durationMs > 0L) {
            ChapterProgressTrack(chapters, durationMs, shown, bufferedRatio, accentColor,
                Modifier.fillMaxWidth().height(thickness))
        } else {
            Box(Modifier.fillMaxWidth().height(thickness).clip(Capsule()).background(Color.White.copy(alpha = 0.3f)))
            Box(Modifier.width(w * bufferedRatio).height(thickness).clip(Capsule()).background(Color.White.copy(alpha = 0.52f)))
            Box(Modifier.width(w * shown).height(thickness).clip(Capsule()).background(accentColor))
        }
    }
    val thumbSize = 17.6.dp
    val activeLook = if (kotlin.math.abs(dragLook) > 0.01f) dragLook else externalLook
    val thumbX = (w * shown - thumbSize / 2f)
        .coerceIn(0.dp, (w - thumbSize).coerceAtLeast(0.dp))
    TvSeekThumb(
        look = activeLook,
        modifier = Modifier
            .padding(start = thumbX)
            .offset(y = (-1).dp)
            .size(thumbSize),
    )
}
