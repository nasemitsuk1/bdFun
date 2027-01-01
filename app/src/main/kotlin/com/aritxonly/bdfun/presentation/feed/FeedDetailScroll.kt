package com.aritxonly.bdfun.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.chrome.LocalTeakPageScrollState
import com.aritxonly.teakui.chrome.TrackTeakPageScroll

internal enum class FeedDetailScrollPane { Article, Comments }

/** 只在触摸另一栏或程序化定位评论时改变归属，惯性不夺回焦点。 */
@Stable
internal class FeedDetailScrollState(val article: LazyListState, val split: Boolean) {
    var activePane by mutableStateOf(FeedDetailScrollPane.Comments)
        private set

    fun activateComments() { activePane = FeedDetailScrollPane.Comments }
    fun activateArticle() { if (split) activePane = FeedDetailScrollPane.Article }

    val articleGesture: Modifier = Modifier.selectFeedDetailPane { activateArticle() }
    val commentGesture: Modifier = Modifier.selectFeedDetailPane { activateComments() }
}

private fun Modifier.selectFeedDetailPane(onInteraction: () -> Unit): Modifier = pointerInput(onInteraction) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Scroll || event.changes.any { it.pressed && !it.previousPressed }) {
                onInteraction()
            }
        }
    }
}

internal val LocalFeedDetailScrollState = staticCompositionLocalOf<FeedDetailScrollState?> { null }

@Composable
internal fun rememberFeedDetailScrollState(article: LazyListState, split: Boolean): FeedDetailScrollState =
    remember(article, split) { FeedDetailScrollState(article, split) }

/** 在两个独立列表间只注册当前活跃的一个列表。 */
@Composable
internal fun TrackFeedDetailScroll(
    state: FeedDetailScrollState?, comments: LazyListState, trackBackProgress: Boolean, scrollTop: Boolean,
) {
    val article = state?.takeIf { it.split && it.activePane == FeedDetailScrollPane.Article }?.article
    val selected = article ?: comments
    val pageScroll = LocalTeakPageScrollState.current
    if (trackBackProgress && state?.split == true) {
        // 方向缓存不能跨列表复用，否则切换栏后顶栏会误判滚动方向。
        DisposableEffect(selected, pageScroll) {
            pageScroll.reset()
            onDispose { }
        }
    }
    if (scrollTop) RegisterScrollTop(selected, "comment", if (article != null) 240.dp else null)
    if (trackBackProgress) key(state?.split) { TrackTeakPageScroll(selected, pageScroll) }
}
