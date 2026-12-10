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
import androidx.compose.ui.unit.Density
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
    val locked: Boolean,
    val onTap: () -> Unit,
    val onDoubleTap: () -> Unit,
    val onLongPressStart: () -> Boolean,
    val onLongPressEnd: () -> Unit,
    val onHorizontalStart: () -> Unit,
    val onHorizontalDrag: (fraction: Float) -> Unit,
    val onHorizontalEnd: (commitSeek: Boolean) -> Unit,
    val onVerticalStart: (leftSide: Boolean) -> Unit,
    val onVerticalDrag: (leftSide: Boolean, totalDy: Float) -> Unit,
    val onVerticalEnd: () -> Unit,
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
            val session = createGestureSession(
                downId = down.id,
                pos = down.position,
                width = width,
                height = height,
                touchSlop = viewConfiguration.touchSlop,
                scope = scope,
                taps = taps,
                callbacks = { latestCallbacks },
            )
            runGestureLoop(down.id, session)
        }
    }
}

private fun Density.createGestureSession(
    downId: PointerId,
    pos: Offset,
    width: Float,
    height: Float,
    touchSlop: Float,
    scope: CoroutineScope,
    taps: LocalTapWindow,
    callbacks: () -> LocalPlayerGestureCallbacks,
): LocalGestureSession {
    val sideZone = when {
        pos.x < width * 0.28f -> -1
        pos.x > width * 0.72f -> 1
        else -> 0
    }
    val compact = height < 320.dp.toPx()
    val topGuard = (if (compact) 24.dp else 80.dp).toPx()
    val bottomGuard = height - (if (compact) 40.dp else 100.dp).toPx()
    val verticalAllowed = sideZone != 0 && pos.y > topGuard && pos.y < bottomGuard
    return LocalGestureSession(
        initial = pos,
        width = width,
        touchSlop = touchSlop,
        sideZone = sideZone,
        verticalAllowed = verticalAllowed,
        scope = scope,
        taps = taps,
        callbacks = callbacks,
    )
}

private suspend fun AwaitPointerEventScope.runGestureLoop(
    downId: PointerId,
    session: LocalGestureSession,
) {
    val longPressJob = session.startLongPress()
    var completed = false
    try {
        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } > 1) {
                completed = session.isHorizontal
                break
            }
            val change = event.changes.firstOrNull { it.id == downId } ?: break
            if (!change.pressed) {
                session.released()
                completed = session.isHorizontal
                break
            }
            session.move(change.position) { change.consume() }
        }
    } finally {
        longPressJob?.cancel()
        session.finish(completed)
    }
}

private class LocalGestureSession(
    initial: Offset,
    private val width: Float,
    private val touchSlop: Float,
    private val sideZone: Int,
    private val verticalAllowed: Boolean,
    private val scope: CoroutineScope,
    private val taps: LocalTapWindow,
    private val callbacks: () -> LocalPlayerGestureCallbacks,
) {
    private val downTime = System.currentTimeMillis()
    private var prev = initial
    private var totalDx = 0f
    private var totalDy = 0f
    private var mode = 0 // 0=none, 1=horizontal, 2=vertical
    private var dragged = false
    private var boosting = false
    val isHorizontal: Boolean get() = dragged && mode == 1

    fun startLongPress(): Job? {
        if (callbacks().locked) return null
        return scope.launch {
            delay(380L)
            if (!dragged && callbacks().onLongPressStart()) {
                boosting = true
                taps.lastTapMs = 0L
                taps.pendingTap?.cancel()
            }
        }
    }

    fun move(position: Offset, consume: () -> Unit) {
        totalDx += position.x - prev.x
        totalDy += position.y - prev.y
        prev = position
        if (boosting) {
            consume()
            return
        }
        if (callbacks().locked) return
        if (!dragged && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
            dragged = true
            taps.pendingTap?.cancel()
            taps.lastTapMs = 0L
            if (abs(totalDx) > abs(totalDy)) {
                mode = 1
                callbacks().onHorizontalStart()
            } else if (verticalAllowed) {
                mode = 2
                callbacks().onVerticalStart(sideZone < 0)
            }
        }
        if (dragged && mode == 1 && width > 0f) {
            callbacks().onHorizontalDrag(totalDx / width)
            consume()
        } else if (dragged && mode == 2) {
            callbacks().onVerticalDrag(sideZone < 0, totalDy)
            consume()
        }
    }

    fun released() {
        if (dragged || boosting || System.currentTimeMillis() - downTime >= 300L) return
        if (callbacks().locked) {
            callbacks().onTap()
            return
        }
        dispatchTapOrDoubleTap(scope, taps, callbacks)
    }

    fun finish(completed: Boolean) {
        if (boosting) callbacks().onLongPressEnd()
        if (dragged && mode == 1) callbacks().onHorizontalEnd(completed)
        if (dragged && mode == 2) callbacks().onVerticalEnd()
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
