package com.aritxonly.bdfun.playback

import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.VideoActivity
import com.aritxonly.bdfun.core.domain.shouldContinueOnVideoExit
import com.aritxonly.bdfun.ui.BackgroundPlayback

/**
 * 退出视频页：关掉「退出视频页后继续播放」就暂停并关闭；
 * 开着则直接启动后台保活并关闭页面，屏蔽画中画与悬浮唱片，交由系统通知栏媒体卡片控制。
 */
internal fun VideoActivity.applyVideoExitPlayback(pause: () -> Unit) {
    val settings = AppGraph.settings
    val returningToVideo = intent?.getBooleanExtra("fromVideoPage", false) == true
    if (!shouldContinueOnVideoExit(settings.continueAfterVideoExit, returningToVideo)) {
        BackgroundPlayback.cancelHandOff()
        pause()
        finish()
        return
    }
    BackgroundPlayback.startKeepAlive(this)
    finish()
}

/** custom: 屏蔽后台自动进入画中画，直接保持纯后台通知栏媒体播放。 */
internal fun VideoActivity.tryEnterBackgroundPip() = Unit
