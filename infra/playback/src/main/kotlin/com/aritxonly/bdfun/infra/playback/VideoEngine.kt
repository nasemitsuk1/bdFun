package com.aritxonly.bdfun.infra.playback

import android.content.Context
import com.aritxonly.bdfun.core.domain.buffering.BufferSession

/** 只创建未绑定媒体、监听器或画面的引擎。交付后所有播放器操作仍在主线程。 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class VideoEngine(
    context: Context,
    decoderMode: Int,
    internal val buffering: BufferSession,
    loudnessEq: Boolean,
    diagnosticLog: ((String) -> Unit)?,
) {
    internal val network = PlaybackNetworkMonitor(context, diagnosticLog)
    internal val player = buildPlayer(context, decoderMode, buffering, loudnessEq, diagnosticLog, network)

    fun releaseUnused() = player.release()
}
