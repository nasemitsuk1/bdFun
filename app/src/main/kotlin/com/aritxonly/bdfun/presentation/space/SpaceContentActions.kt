package com.aritxonly.bdfun

import com.aritxonly.bdfun.presentation.common.PageClickSpec
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.model.user.SpaceSeason
import com.aritxonly.bdfun.ui.showToast
import kotlinx.coroutines.launch

internal class SpaceContentActions(private val runtime: SpaceScreenRuntime, private val context: android.content.Context) {
    private val content = runtime.content
    private val controller = runtime.controller
    private val scope = runtime.scope
    private val isSelf = content.isSelf
    private val loggedIn = content.loggedIn
    private val ui = content.ui
    private val pagerState = content.pagerState
    private val followBusy get() = controller.state.value.profile.followBusy
    fun loadVideos(page: Int) { scope.launch { controller.loadVideos(page) } }
    fun loadArticles(page: Int) { scope.launch { controller.loadArticles(page) } }
    fun loadShop() { scope.launch { controller.loadShop() } }
    fun loadMoreFeeds() { scope.launch { controller.loadMoreFeeds() } }
    fun loadBangumi(page: Int) { scope.launch { controller.loadBangumi(page) } }
    fun loadMore(tab: Int, submissionMode: Int) {
        when (val request = controller.nextPage(tab, submissionMode)) {
            is com.aritxonly.bdfun.feature.space.application.SpacePageRequest.Videos -> loadVideos(request.page)
            is com.aritxonly.bdfun.feature.space.application.SpacePageRequest.Articles -> loadArticles(request.page)
            is com.aritxonly.bdfun.feature.space.application.SpacePageRequest.Bangumi -> loadBangumi(request.page)
            com.aritxonly.bdfun.feature.space.application.SpacePageRequest.Feeds -> loadMoreFeeds()
            null -> Unit
        }
    }
    fun loadCollection(collection: SpaceSeason) {
        ui.selectedCollection = collection
        ui.submissionMode = 2
        ui.selectedTab = 2
        scope.launch { pagerState.animateScrollToPage(2, animationSpec = PageClickSpec) }
        scope.launch { controller.loadCollection(collection) }
    }

    fun videoOrder(byPlay: Boolean) {
        if (ui.videoByPlay == byPlay) return
        ui.videoByPlay = byPlay
        scope.launch {
            if (!controller.setVideoOrder(byPlay) && ui.videoByPlay == byPlay) {
                ui.videoByPlay = !byPlay
                context.showToast("投稿排序加载失败，请重试")
            }
        }
    }
    fun playAll() {
        if (ui.preparingPlayback || controller.state.value.videos.loading && ui.submissionMode == 0) return
        val mode = ui.submissionMode
        val collection = ui.selectedCollection
        val order = ui.videoByPlay
        if (mode == 2 && (controller.state.value.collection.loading || controller.state.value.collection.error != null)) {
            context.showToast("合集尚未加载完成")
            return
        }
        ui.preparingPlayback = true
        scope.launch {
            try {
                val videos = if (ui.submissionMode == 2) com.aritxonly.bdfun.feature.space.application.sortSpaceVideos(controller.state.value.collection.items, ui.videoByPlay) else controller.allVideos()
                if (ui.submissionMode != mode || ui.selectedCollection != collection || ui.videoByPlay != order) return@launch
                val first = videos?.firstOrNull() ?: run { context.showToast("暂无可播放视频或加载失败"); return@launch }
                val dependencies = runtime.dependencies
                val title = if (ui.submissionMode == 2) ui.selectedCollection?.title.orEmpty()
                    else "${content.snapshot.profile.space?.profile?.name.orEmpty()}的全部视频"
                dependencies.playbackQueue.set(videos, first.bvid, title)
                if (ui.submissionMode == 2) dependencies.localCollection.clear()
                else dependencies.localCollection.set(first.bvid, videos, title)
                navigateToVideo(context, first)
            } finally { ui.preparingPlayback = false }
        }
    }
    fun follow() {
        if (isSelf) context.showToast("编辑资料暂未接入")
        else if (!loggedIn) context.showToast("请先登录")
        else if (!followBusy) scope.launch { controller.toggleFollow()?.let { context.showToast(it) } }
    }

    /** 动态 Tab 的点赞：和首页动态一致，由 state holder 做乐观更新与回滚。 */
    fun like(item: com.aritxonly.bdfun.core.model.feed.FeedItem) {
        if (!loggedIn) { context.showToast("请先登录"); return }
        scope.launch { reportLike(controller.toggleLike(item)) }
    }

    /** 「动态搜索」结果列表是另一份游标，点赞写回它自己的列表。 */
    fun likeSearched(item: com.aritxonly.bdfun.core.model.feed.FeedItem) {
        if (!loggedIn) { context.showToast("请先登录"); return }
        scope.launch { reportLike(controller.tools.dynamics.toggleLike(item)) }
    }

    private fun reportLike(result: com.aritxonly.bdfun.core.common.Outcome<Boolean>?) {
        when (result) {
            is com.aritxonly.bdfun.core.common.Outcome.Success -> context.showToast(if (result.value) "点赞成功" else "已取消赞")
            is com.aritxonly.bdfun.core.common.Outcome.Failure -> context.showToast("点赞失败")
            null -> Unit
        }
    }

    /** 动态菜单里的举报：和首页动态同一套理由，提交后按原提示弹出结果。 */
    fun report(item: com.aritxonly.bdfun.core.model.feed.FeedItem, reason: com.aritxonly.bdfun.core.domain.DynamicReportReason) {
        if (!loggedIn) { context.showToast("请先登录"); return }
        scope.launch {
            when (val result = controller.reportDynamic(item, reason)) {
                is com.aritxonly.bdfun.core.common.Outcome.Success -> context.showToast("举报已提交")
                is com.aritxonly.bdfun.core.common.Outcome.Failure ->
                    context.showToast(result.error.messageOr("举报失败"))
                null -> Unit
            }
        }
    }
}
