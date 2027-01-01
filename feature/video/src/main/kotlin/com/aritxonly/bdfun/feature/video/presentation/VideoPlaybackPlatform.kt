package com.aritxonly.bdfun.feature.video.presentation

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import com.aritxonly.bdfun.core.application.ForegroundMediaSession
import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.application.PlaybackVideoTarget
import kotlinx.coroutines.flow.StateFlow

/** 一个播放器组合的原生接缝；展示不读取解码器、Media3 轨道或平台会话实现。 */
interface VideoPlaybackPlatform : PlaybackController {
    val userAgent: String

    val videoOutputTarget: StateFlow<PlaybackVideoTarget?>
    fun createOutput(context: Context): VideoOutput
    fun setVideoEnabled(enabled: Boolean)
    fun createMediaSession(
        context: Context, title: String, artist: String, artworkUrl: String?, shareUrl: String,
        onQueueSelected: (Int) -> Unit,
    ): ForegroundMediaSession
}

interface VideoOutput {
    val view: View
    var resizeMode: Int
    var mirrored: Boolean

    /** 只有纹理输出能抓帧；直通表面返回 null，调用方按“没有背景图”处理。 */
    fun captureThirdSize(): Bitmap?

    /** 仅在用户主动展开竖屏时请求一帧，受保护或未就绪的输出可跳过。 */
    suspend fun portraitTransitionFrame(): Bitmap? = null

    /** 换输出表面前先解绑，避免旧视图把新表面清掉。 */
    fun release()
}
