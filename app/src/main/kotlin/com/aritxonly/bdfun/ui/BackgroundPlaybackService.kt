package com.aritxonly.bdfun.ui

import android.content.Intent
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.core.application.BackgroundDiscPlayback
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.infra.playback.PlaybackForegroundService
import com.aritxonly.bdfun.navigation.createRouteIntent

/** 系统组件只装配进程依赖，通知与媒体会话实现在 infra:playback。 */
class BackgroundPlaybackService : PlaybackForegroundService() {
    override val playback: BackgroundDiscPlayback get() = AppGraph.backgroundPlayback
    override fun onCreate() { AppGraph.ensure(applicationContext); super.onCreate() }

    /** 点击通知栏媒体卡片直接回到正在播放的视频详情页。 */
    override fun contentLaunchIntent(): Intent? {
        val base = playback.video ?: return super.contentLaunchIntent()
        val pos = playback.positionMs.coerceAtLeast(0L)
        val target = base.copy(
            extras = base.extras.copy(
                startPosition = com.aritxonly.bdfun.core.model.video.VideoStartPosition(
                    ms = pos,
                    isExplicit = pos > 0L,
                ),
            ),
        )
        return createRouteIntent(
            this,
            Route.Video(
                bvid = target.bvid,
                aid = target.aid,
                snapshot = target,
                seekMs = pos,
                epId = target.recommendationEpisodeId,
            ),
        ).apply {
            putExtra("fromMediaNotification", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    companion object {
        const val ACTION_START = PlaybackForegroundService.ACTION_START
        const val ACTION_TOGGLE = PlaybackForegroundService.ACTION_TOGGLE
        const val ACTION_PREV = PlaybackForegroundService.ACTION_PREV
        const val ACTION_NEXT = PlaybackForegroundService.ACTION_NEXT
        const val ACTION_STOP = PlaybackForegroundService.ACTION_STOP
    }
}