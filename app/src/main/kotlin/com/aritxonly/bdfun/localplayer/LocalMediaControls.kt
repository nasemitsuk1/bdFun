package com.aritxonly.bdfun.localplayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.aritxonly.bdfun.LocalPlayerActivity

/**
 * 轻量 MediaSession + MediaStyle 通知：负责通知栏与三星 Now Bar 同步与控制。
 */
internal class LocalMediaControls(
    private val context: Context,
    private val player: ExoPlayer,
    private val titleProvider: () -> String,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private var lastNotifiedPlaying: Boolean? = null
    private var lastNotifiedTitle: String? = null

    private val session = MediaSessionCompat(context, "bdFunLocalPlayer").apply {
        setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() = resumeOrReplay()
            override fun onPause() = player.pause()
            override fun onSeekTo(pos: Long) = player.seekTo(pos.coerceAtLeast(0L))
            override fun onFastForward() = seekBy(10_000L)
            override fun onRewind() = seekBy(-10_000L)
        })
        isActive = true
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_TOGGLE -> if (player.isPlaying) player.pause() else resumeOrReplay()
                ACTION_REWIND -> seekBy(-10_000L)
                ACTION_FORWARD -> seekBy(10_000L)
            }
        }
    }

    init {
        manager?.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "本地媒体播放", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            },
        )
        val filter = IntentFilter().apply {
            addAction(ACTION_TOGGLE)
            addAction(ACTION_REWIND)
            addAction(ACTION_FORWARD)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    fun sync(updateNotification: Boolean = true) {
        val title = titleProvider()
        val duration = player.duration.coerceAtLeast(0L)
        val position = player.currentPosition.coerceAtLeast(0L)
        val playing = player.isPlaying

        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, "本地媒体")
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, duration)
                .build(),
        )
        val stateCode = when {
            playing -> PlaybackStateCompat.STATE_PLAYING
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStateCompat.STATE_BUFFERING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(SUPPORTED_ACTIONS)
                .setState(stateCode, position, if (playing) player.playbackParameters.speed else 0f)
                .build(),
        )
        if (updateNotification && (lastNotifiedPlaying != playing || lastNotifiedTitle != title)) {
            lastNotifiedPlaying = playing
            lastNotifiedTitle = title
            postNotification(title, playing)
        }
    }

    fun release() {
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { manager?.cancel(NOTIFICATION_ID) }
        session.isActive = false
        session.release()
    }

    private fun resumeOrReplay() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
        player.play()
    }

    private fun seekBy(deltaMs: Long) {
        val duration = player.duration.coerceAtLeast(0L)
        val target = (player.currentPosition + deltaMs).coerceIn(0L, duration)
        player.seekTo(target)
    }

    private fun postNotification(title: String, playing: Boolean) {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, LocalPlayerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText("本地媒体")
            .setContentIntent(openIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(playing)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_rew, "快退", actionIntent(ACTION_REWIND, 1))
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "暂停" else "播放",
                actionIntent(ACTION_TOGGLE, 2),
            )
            .addAction(android.R.drawable.ic_media_ff, "快进", actionIntent(ACTION_FORWARD, 3))
            .setStyle(MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .build()
        runCatching { manager?.notify(NOTIFICATION_ID, notification) }
    }

    private fun actionIntent(action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            code,
            Intent(action).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        const val CHANNEL_ID = "bdfun_local_playback"
        const val NOTIFICATION_ID = 49102
        const val ACTION_TOGGLE = "com.aritxonly.bdfun.LOCAL_MEDIA_TOGGLE"
        const val ACTION_REWIND = "com.aritxonly.bdfun.LOCAL_MEDIA_REWIND"
        const val ACTION_FORWARD = "com.aritxonly.bdfun.LOCAL_MEDIA_FORWARD"
        const val SUPPORTED_ACTIONS = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_REWIND or
            PlaybackStateCompat.ACTION_FAST_FORWARD
    }
}
