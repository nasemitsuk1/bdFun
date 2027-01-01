package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.feature.video.application.PlaybackContinuationStateHolder

@Composable
internal fun VideoPlayer(
    media: VideoMediaInput, presentation: VideoPlayerPresentation,
    actions: VideoPlayerActions, modifier: Modifier = Modifier,
    forceAutoPlay: Boolean = false, halfMoreOpen: MutableState<Boolean>,
    continuation: PlaybackContinuationStateHolder,
) {
    VideoPlayerEntry(media, presentation, actions, modifier, rememberPlayerEntryPorts(forceAutoPlay), halfMoreOpen, continuation)
}
