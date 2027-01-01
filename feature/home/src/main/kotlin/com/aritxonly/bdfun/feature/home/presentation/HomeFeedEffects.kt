package com.aritxonly.bdfun.feature.home.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.IntSize

@Composable
internal fun HomeFeedEffects(state: HomeFeedState) {
    LaunchedEffect(state) { state.ensureLoaded() }
    NativeRefreshToTopEffect(
        request = state.refreshRequest,
        isBusy = { state.refreshing || state.loading },
        scrollToTop = { state.gridState.animateScrollToItem(0) },
        refresh = { state.refresh() },
    )

    LaunchedEffect(state) {
        val grid = state.gridState
        var previous: HomePageWindow? = null
        snapshotFlow {
            val info = grid.layoutInfo
            val total = state.videos.size
            val boundary = state.refreshBoundary?.let { it in 1 until total } == true
            HomePageWindow(
                total, boundary, info.totalItemsCount,
                info.visibleItemsInfo.lastOrNull()?.index ?: -1, info.visibleItemsInfo.size,
                grid.canScrollBackward, grid.canScrollForward, state.optimizationEnabled, info.viewportSize,
                busy = state.loading || state.refreshing || state.loadingMore,
            )
        }.collect { window ->
            // 请求结束后等新数据和布局一致再判断。忙碌状态切换本身不能反复触发失败重试。
            if (!window.isReady) return@collect
            val load = window.shouldLoadMore(previous)
            previous = window
            if (load) state.loadMore()
        }
    }
}

internal data class HomePageWindow(
    val total: Int, val boundary: Boolean, val layoutCount: Int,
    val last: Int, val visibleCount: Int, val canScrollBackward: Boolean,
    val canScrollForward: Boolean, val optimized: Boolean, val viewport: IntSize, val busy: Boolean,
) {
    private val contentCount get() = total + if (boundary) 1 else 0
    // 网格还有一个页脚。旧布局或预取缓存都不能代替实际数据末尾。
    val isReady get() = !busy && total > 0 && last >= 0 && layoutCount == contentCount + 1

    fun shouldLoadMore(previous: HomePageWindow?): Boolean {
        if (!isReady) return false
        if (!canScrollBackward) {
            if (canScrollForward) return false
            // 首批内容不够一屏时主动补页，连续重复的布局只补一次。
            return previous == null || previous.total != total || previous.canScrollForward ||
                previous.canScrollBackward
        }
        // 返回、旋转和分屏会改变可见行数，单纯重新布局不算滚到了末尾。
        if (previous == null || previous.viewport != viewport) return false
        // 首屏缓存可能只比视口高一点，页脚已露出，滑到底时最后一项的索引不变。
        if (previous.last == last) {
            return previous.canScrollForward && !canScrollForward && last == contentCount &&
                previous.total == total && previous.boundary == boundary
        }
        val threshold = if (optimized) maxOf(2, visibleCount * 2) else 2
        return last >= contentCount - threshold
    }
}
