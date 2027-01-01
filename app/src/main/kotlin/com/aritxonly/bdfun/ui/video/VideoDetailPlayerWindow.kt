package com.aritxonly.bdfun.ui


import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.navigateToSpace
import com.aritxonly.bdfun.feature.video.application.PlaybackContinuationStateHolder

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.VideoDetailPlayerWindow(
    content: VideoScreenContent, presentation: VideoScreenPresentation, events: VideoScreenEvents,
    inlineLayout: VideoInlineLayout, viewport: VideoPlayerViewport,
    pageUi: VideoDetailUiStateHolder, actions: VideoDetailViewActions,
    metadataController: com.aritxonly.bdfun.feature.video.application.VideoMetadataStateHolder,
    scope: kotlinx.coroutines.CoroutineScope, continuation: PlaybackContinuationStateHolder,
) {
    val VideoPageBus = LocalVideoPageState.current
    val context = LocalContext.current
    val video = content.video
    val detail = content.read.detail
    val playInfo = content.read.playInfo
    val activeQuality = content.quality
    val danmaku = content.read.danmaku
    val selectionState = content.selection
    val interactionState = content.interaction
    val metadataState = content.metadata
    val fullscreen by pageUi.fullscreen
    val immersiveStatusBar = presentation.immersiveStatusBar
    val pictureInPicture = presentation.pictureInPicture
    val portraitVideo = isPortraitAspectRatio(resolveVideoAspectRatio(activeQuality, detail, video))
    VideoDetailPlayerViewport(presentation, inlineLayout, viewport, pageUi,
        publishBottom = { VideoPageBus.playerBottomPx = it },
        portraitVideo = portraitVideo) {
        // 首次组合还没有播放源，沿用播放器窗口的黑底，避免先创建没有内容的 Surface。
        if (!LocalVideoTransitionReady.current && playInfo == null && VideoPageBus.settings.autoPlay) {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black))
            return@VideoDetailPlayerViewport
        }
        // 画面直接铺满不断收缩的播放器窗口：BiliPai 的 continuousPlayerViewportHeight。
        // 窗口变矮时 PlayerView 会按高度贴合，视频底边始终贴住窗口底边（Tab 行）。
        val playerAssembly = assembleVideoPlayer(
            VideoPlayerContent(video, detail, playInfo, activeQuality, danmaku, selectionState,
                interactionState, metadataState, content.loggedIn, danmakuCid = content.read.danmakuCid),
            VideoPlayerFlags(fullscreen, immersiveStatusBar, pictureInPicture,
                presentation.autoFullscreen, presentation.autoExitFullscreen),
        )
        val localItems = content.read.localItems
        val localIndex = localItems.indexOfFirst { it.bvid == content.selection.bvid }
        val queue by VideoPageBus.dependencies.queue.state.collectAsState()
        val localNext = if (!queue.preferVideoCollection && localIndex >= 0) localItems.getOrNull(localIndex + 1) else null
        VideoPlayer(
            media = playerAssembly.media,
            presentation = playerAssembly.presentation.copy(related = content.read.related,
                fullscreenInfo = playerAssembly.presentation.fullscreenInfo.copy(localNext = localNext)),
            actions = VideoDetailPlayerActionBindings(scope, detail, pageUi, actions, metadataController, events).create(onAuthor = {
                val mid = detail?.ownerMid?.takeIf { it > 0L } ?: video.ownerMid
                if (mid > 0L) navigateToSpace(context, mid)
            }, onRelated = events.onPlayRelated),
            forceAutoPlay = events.forceAutoPlay,
            halfMoreOpen = pageUi.halfMoreOpen,
            continuation = continuation,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
