package com.aritxonly.bdfun.infra.playback

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.aritxonly.bdfun.core.application.AudioPreviewController
import com.aritxonly.bdfun.core.application.AudioPreviewStatus

class Media3AudioPreview(
    context: Context, userAgent: String, headers: Map<String, String>,
    private val status: (AudioPreviewStatus) -> Unit,
) : AudioPreviewController, Player.Listener {
    private val source = ProgressiveMediaSource.Factory(
        DefaultHttpDataSource.Factory().setUserAgent(userAgent).setDefaultRequestProperties(headers))
    private val player = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(AudioAttributes.DEFAULT, true)
        .setHandleAudioBecomingNoisy(true).build().apply { addListener(this@Media3AudioPreview) }

    override val positionMs get() = player.currentPosition.coerceAtLeast(0)
    override val durationMs get() = player.duration.coerceAtLeast(0)
    override fun start(url: String) {
        player.setMediaSource(source.createMediaSource(MediaItem.fromUri(url)))
        player.prepare()
        play()
    }
    override fun play() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        player.play()
    }
    override fun pause() = player.pause()
    override fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    override fun onPlayerError(error: PlaybackException) = status(AudioPreviewStatus.Failed)
    override fun onEvents(player: Player, events: Player.Events) {
        status(when {
            player.playerError != null -> AudioPreviewStatus.Failed
            player.isPlaying -> AudioPreviewStatus.Playing
            player.playWhenReady && player.playbackState == Player.STATE_BUFFERING -> AudioPreviewStatus.Loading
            else -> AudioPreviewStatus.Paused
        })
    }
    override fun close() {
        player.removeListener(this)
        player.release()
    }
}
