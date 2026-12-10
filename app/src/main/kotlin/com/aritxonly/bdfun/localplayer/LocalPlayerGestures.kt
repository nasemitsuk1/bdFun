package com.aritxonly.bdfun.localplayer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

internal class LocalTapWindow {
    var lastTapMs: Long = 0L
    var pendingTap: Job? = null
}

internal data class LocalPlayerGestureCallbacks(
    val onTap: () -> Unit,
    val onDoubleTap: () -> Unit,
    val onHorizontalStart: () -> Unit,
    val onHorizontalDrag: (fraction: Float) -> Unit,
    val onHorizontalEnd: (commitSeek: Boolean) -> Unit,
    val shouldIgnoreDown: (position: Offset, height: Float) -> Boolean,
)

@Composable
internal fun Modifier.localPlayerGestures(
    callbacks: LocalPlayerGestureCallbacks,
): Modifier {
    val scope = rememberCoroutineScope()
    val taps = remember { LocalTapWindow() }
    val latestCallbacks by rememberUpdatedState(callbacks)
    return pointerInput(Unit) {
        val edgeGuardPx = 24.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val width = size.width.toFloat()
            val height = size.height.toFloat()
            val nearSideEdge = down.position.x < edgeGuardPx || down.position.x > width - edgeGuardPx
            if (down.isConsumed || nearSideEdge || latestCallbacks.shouldIgnoreDown(down.position, height)) {
                drainAllPointers()
                return@awaitEachGesture
            }
            handleGestureSession(
                downId = down.id,
                initialPos = down.position,
                width = width,
                touchSlop = viewConfiguration.touchSlop,
                scope = scope,
                taps = taps,
                callbacks = { latestCallbacks },
            )
        }
    }
}

private suspend fun AwaitPointerEventScope.handleGestureSession(
    downId: PointerId,
    initialPos: Offset,
    width: Float,
    touchSlop: Float,
    scope: CoroutineScope,
    taps: LocalTapWindow,
    callbacks: () -> LocalPlayerGestureCallbacks,
) {
    val downTime = System.currentTimeMillis()
    var prev = initialPos
    var totalDx = 0f
    var totalDy = 0f
    var dragged = false
    var horizontal = false
    var completed = false

    try {
        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } > 1) {
                completed = horizontal
                break
            }
            val change = event.changes.firstOrNull { it.id == downId } ?: break
            if (!change.pressed) {
                if (!dragged && System.currentTimeMillis() - downTime < 300L) {
                    dispatchTapOrDoubleTap(scope, taps, callbacks)
                }
                completed = horizontal
                break
            }
            totalDx += change.position.x - prev.x
            totalDy += change.position.y - prev.y
            prev = change.position
            if (!dragged && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                dragged = true
                horizontal = abs(totalDx) > abs(totalDy)
                if (horizontal) {
                    taps.pendingTap?.cancel()
                    taps.lastTapMs = 0L
                    callbacks().onHorizontalStart()
                }
            }
            if (dragged && horizontal) {
                if (width > 0f) callbacks().onHorizontalDrag(totalDx / width)
                change.consume()
            }
        }
    } finally {
        if (dragged && horizontal) {
            callbacks().onHorizontalEnd(completed)
        }
    }
}

private fun dispatchTapOrDoubleTap(
    scope: CoroutineScope,
    taps: LocalTapWindow,
    callbacks: () -> LocalPlayerGestureCallbacks,
) {
    val now = System.currentTimeMillis()
    if (now - taps.lastTapMs < 260L) {
        taps.lastTapMs = 0L
        taps.pendingTap?.cancel()
        taps.pendingTap = null
        callbacks().onDoubleTap()
    } else {
        taps.lastTapMs = now
        taps.pendingTap?.cancel()
        taps.pendingTap = scope.launch {
            delay(260L)
            if (taps.lastTapMs != 0L) {
                taps.lastTapMs = 0L
                callbacks().onTap()
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.drainAllPointers() {
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.none { it.pressed }) return
    }
}
