package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.foundation.pager.PagerState
import kotlinx.coroutines.CoroutineScope
import com.aritxonly.bdfun.AppAccent

@Composable
internal fun VideoScreenLayout(
    request: VideoScreenRequest, presentation: VideoScreenPresentation,
    events: VideoScreenEvents, pager: PagerState, inlineLayout: VideoInlineLayout,
    holders: VideoScreenStateHolders, content: VideoScreenContent,
    actions: VideoDetailViewActions, scope: CoroutineScope,
) {
    val background = LocalVideoPageState.current.dependencies.background
    PortraitSheetHost(content, presentation) {
        VideoDetailLayout(presentation, inlineLayout, holders.ui, content.read.loading,
            VideoDetailLayoutSlots(
                pager = {
                    key(request.video.bvid, request.video.aid) {
                        VideoScreenPager(request, presentation, pager, inlineLayout, holders.ui,
                            holders.description, content, actions, events.onBrowseRelated)
                    }
                },
                player = { viewport -> VideoDetailPlayerWindow(content, presentation, events, inlineLayout,
                    viewport, holders.ui, actions, holders.metadata, scope, holders.controllers.detail.continuation) },
                loading = { modifier, color -> TeakLoading(modifier = modifier, color = color) },
                togglePlayback = background::togglePlayPause, accentColor = AppAccent, playIcon = TeakIcon.PlayerPlay,
                onBack = { actions.leaveVideo() }, onHome = { actions.openHome() },
            ))
    }
}
