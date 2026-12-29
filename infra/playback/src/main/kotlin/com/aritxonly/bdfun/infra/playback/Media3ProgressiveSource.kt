package com.aritxonly.bdfun.infra.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.aritxonly.bdfun.core.application.PlaybackSource

@OptIn(UnstableApi::class)
internal fun createProgressiveMediaSource(source: PlaybackSource, data: androidx.media3.datasource.DataSource.Factory): MediaSource {
    val video: MediaSource = ProgressiveMediaSource.Factory(data).createMediaSource(MediaItem.fromUri(source.videoUrl))
    val audioUrl = source.audioUrl
    return if (audioUrl.isNullOrBlank()) video else MergingMediaSource(video,
        ProgressiveMediaSource.Factory(data).createMediaSource(MediaItem.fromUri(audioUrl)))
}
