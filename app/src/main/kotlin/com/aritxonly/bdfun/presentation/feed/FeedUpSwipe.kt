package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.navigation.TeakPageSwitchSpec
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private class FeedUpDrag {
    val deltas = Channel<Float>(Channel.UNLIMITED)
    var releaseVelocity = 0f
    var completed = false
}

@Composable
internal fun Modifier.feedUpSwipe(
    pager: PagerState,
    enabled: Boolean,
    onSettled: (Int) -> Unit,
): Modifier {
    val latestSettled by rememberUpdatedState(onSettled)
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    if (!enabled) return this
    return pointerInput(pager, direction) {
        val minimumVelocity = 200.dp.toPx()
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var overSlop = 0f
                val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    // 一次切页结束后再接下一次滑动，快速连划也从完整页面开始。
                    if (!pager.isScrollInProgress) {
                        change.consume()
                        overSlop = over
                    }
                } ?: return@awaitEachGesture
                val drag = FeedUpDrag()
                val tracker = VelocityTracker()
                tracker.addPosition(start.uptimeMillis, start.position)
                launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        pager.runFeedUpDrag(drag, minimumVelocity)?.let(latestSettled)
                    } finally {
                        drag.deltas.cancel()
                    }
                }
                drag.deltas.trySend(overSlop * direction)
                try {
                    drag.completed = horizontalDrag(start.id) { change ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        drag.deltas.trySend((change.position.x - change.previousPosition.x) * direction)
                        change.consume()
                    }
                    val up = currentEvent.changes.firstOrNull { it.id == start.id }
                    if (drag.completed && up != null) {
                        tracker.addPosition(up.uptimeMillis, up.position)
                        drag.releaseVelocity = tracker.calculateVelocity().x * direction
                    }
                } finally {
                    drag.deltas.close()
                }
            }
        }
    }
}

private suspend fun PagerState.runFeedUpDrag(drag: FeedUpDrag, minimumVelocity: Float): Int? {
    var settled: Int? = null
    scroll(MutatePriority.UserInput) {
        val origin = settledPage
        val count = pageCount
        val pageSpan = (layoutInfo.pageSize + layoutInfo.pageSpacing).toFloat()
        if (pageSpan <= 0f || count == 0) return@scroll
        val lower = if (origin > 0) -pageSpan else 0f
        val upper = if (origin < count - 1) pageSpan else 0f
        var displacement = (currentPage - origin + currentPageOffsetFraction) * pageSpan
        for (delta in drag.deltas) {
            val next = (displacement + delta).coerceIn(lower, upper)
            displacement += scrollBy(next - displacement)
            val preview = when {
                displacement > 1f -> origin + 1
                displacement < -1f -> origin - 1
                else -> origin
            }
            updateTargetPage(preview.coerceIn(0, count - 1))
        }
        val target = if (drag.completed) {
            feedUpSwipeTarget(origin, count, displacement, drag.releaseVelocity, pageSpan, minimumVelocity)
        } else {
            origin
        }
        updateTargetPage(target)
        val distance = (target - currentPage - currentPageOffsetFraction) * pageSpan
        var previous = 0f
        animate(0f, distance, animationSpec = TeakPageSwitchSpec()) { value, _ ->
            previous += scrollBy(value - previous)
        }
        updateCurrentPage(target)
        settled = target
    }
    return settled
}
