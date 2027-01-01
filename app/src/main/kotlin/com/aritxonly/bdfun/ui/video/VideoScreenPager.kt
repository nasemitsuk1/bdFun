package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.navigateToSpace

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.VideoScreenPager(
    request: VideoScreenRequest, presentation: VideoScreenPresentation,
    pager: androidx.compose.foundation.pager.PagerState, inlineLayout: VideoInlineLayout,
    pageUi: VideoDetailUiStateHolder, description: VideoDescriptionStateHolder,
    content: VideoScreenContent, actions: VideoDetailViewActions, onRelated: (VideoItem) -> Unit,
) {
    val page = LocalVideoPageState.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val renderActions = VideoDetailRenderActions(
        VideoMetadataActions(actions::toggleFollow, actions::toggleLike, actions::toggleDislike,
            actions::giveCoin, actions::toggleFavorite, actions::shareVideo, actions::tripleAction,
            onOpenSpace = {
                page.pauseAll()
                navigateToSpace(context, content.read.detail?.ownerMid ?: content.video.ownerMid)
            },
            toggleMemberFollow = actions::toggleMemberFollow),
        onPage = actions::switchPage,
        onRelated = onRelated,
        onToggleSeasonFavorite = actions::toggleSeasonFavorite,
        onCollectionPage = { episode ->
            page.dependencies.queue.chooseVideoCollection()
            actions.switchPage(episode)
        },
        onLocalItem = { item ->
            page.dependencies.queue.chooseSource(item.bvid)
            // 跨稿件选集不会新建浏览记录。选回入口稿件时，复用当前播放器切回去。
            if (item.bvid != content.selection.bvid) {
                val original = content.read.detail?.episodes?.firstOrNull {
                    it.bvid == item.bvid && item.bvid == request.video.bvid
                }
                if (original == null) onRelated(item)
                else actions.switchPage(com.aritxonly.bdfun.core.model.video.VideoPage(
                    original.cid, 1, original.title, original.duration,
                ))
            }
        },
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalCollectionPlaying provides pageUi.playing) {
        VideoDetailContentPager(request, presentation, pager, inlineLayout, pageUi, description,
            content, renderActions, VideoDetailPagerSlots(
                metadata = {
                    val metadata = rememberVideoMetadataAssembly()
                    VideoMetadataVisuals(metadata.appearance, metadata.slots)
                },
                tail = rememberVideoDetailTailSlots(), comments = { pane ->
                    // 播放地址和详情通常同时到达。离屏评论面板让出起播这一帧，直达评论或开始滑动时立即挂载。
                    val visited = androidx.compose.runtime.remember(pane.detail.bvid, pane.detail.aid) {
                        androidx.compose.runtime.mutableStateOf(false)
                    }
                    val preload = !visited.value && pager.currentPage == 0 && !pager.isScrollInProgress &&
                        pager.currentPageOffsetFraction == 0f && pane.root == 0L && pane.target == 0L
                    if (!preload && !visited.value) androidx.compose.runtime.SideEffect { visited.value = true }
                    val mounted = androidx.compose.runtime.remember(pane.detail.bvid, pane.detail.aid) {
                        androidx.compose.runtime.mutableStateOf(false)
                    }
                    if (preload && !mounted.value) {
                        androidx.compose.runtime.LaunchedEffect(mounted) {
                            androidx.compose.runtime.withFrameNanos { }
                            mounted.value = true
                        }
                    } else {
                        androidx.compose.runtime.CompositionLocalProvider(LocalPreloadVideoComments provides preload) {
                            VideoScreenComments(pane, scrollTop = pager.currentPage == 1)
                        }
                    }
                },
            ))
    }
}

@Composable
internal fun VideoScreenComments(pane: VideoCommentPane, scrollTop: Boolean) {
    val d = pane.detail
    // PGC 评论挂在 epId 上；换集后 bvid/aid/oid 都会变，显式换 key，评论列表、滚动位置、楼中楼全部从新集重建。
    val target = com.aritxonly.bdfun.core.domain.videoCommentTarget(d)
    key(d.bvid, d.aid, target.oid, target.type) {
        CommentScreen(
            request = CommentScreenRequest(aid = d.aid, upMid = if (d.isPgc) 0L else d.ownerMid,
                title = d.title, bvid = d.bvid,
                commentOid = target.oid, commentType = target.type,
                focusRootRpid = pane.root, focusTargetRpid = pane.target),
            onBack = {},
            showCommentCount = false,
            layout = CommentScreenLayout(bare = true, flatList = true,
                insets = CommentScreenInsets(top = pane.topInset, pullRefreshEnabled = pane.playerFullyExpanded),
                trackBackProgress = pane.trackBackProgress, threadPlayerBottom = pane.threadPlayerBottom,
                threadPaneWidth = pane.threadPaneWidth, playerFullscreen = pane.fullscreen,
                scrollTop = scrollTop, compactHeaderSpacing = pane.compactHeaderSpacing),
        )
    }
}
