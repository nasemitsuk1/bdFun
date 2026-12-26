package com.aritxonly.bdfun

import android.app.*
import android.content.Intent
import android.media.session.MediaSession

/** 复用直播播放器的系统媒体会话，服务不创建第二个播放器。 */
class LivePlaybackService : Service() {
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val token = intent?.getParcelableExtra("session", MediaSession.Token::class.java)
        if (token == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val channel = "live_playback"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "直播播放", NotificationManager.IMPORTANCE_LOW),
        )
        val restore = Intent(this, LiveRoomActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(LiveRoomActivity.EXTRA_ROOM_ID, intent.getLongExtra("room", 0L))
        val pending = PendingIntent.getActivity(this, 0, restore,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(this, channel)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(intent.getStringExtra("title"))
            .setContentText("bdFun 直播")
            .setStyle(Notification.MediaStyle().setMediaSession(token))
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
        startForeground(40119, notification)
        return START_NOT_STICKY
    }
}
