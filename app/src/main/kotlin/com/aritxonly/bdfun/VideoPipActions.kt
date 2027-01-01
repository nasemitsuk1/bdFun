package com.aritxonly.bdfun

import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import com.aritxonly.bdfun.core.domain.playbackIntentIsPlaying

internal const val PIP_TOGGLE_ACTION = "com.aritxonly.bdfun.PIP_TOGGLE"

internal enum class PipActionMode { Hidden, Play, Pause }

/** 图标、文案和点击语义共用同一判断，和前台播放切换保持完全一致。 */
internal fun pipActionMode(
    enabled: Boolean,
    owned: Boolean,
    receiverReady: Boolean,
    playback: PlaybackSnapshot,
): PipActionMode = when {
    !enabled || !owned || !receiverReady -> PipActionMode.Hidden
    playbackIntentIsPlaying(playback.ended, playback.playWhenReady) -> PipActionMode.Pause
    else -> PipActionMode.Play
}

/** 只在派生按钮状态变化时刷新小窗，忽略进度等无关字段的发布。 */
internal class PipActionChangeTracker(private val onChange: (PipActionMode) -> Unit) {
    private var current: PipActionMode? = null

    fun update(next: PipActionMode) {
        if (next == current) return
        current = next
        onChange(next)
    }

    fun reset() {
        current = null
    }
}

/** 每个视频页使用独立 action，旧页面的广播不会命中新页面的 receiver。 */
internal fun dispatchPipToggle(
    expectedAction: String,
    receivedAction: String?,
    onToggle: () -> Unit,
) {
    if (receivedAction == expectedAction) onToggle()
}

internal class PipToggleReceiver(
    private val expectedAction: String,
    private val onToggle: () -> Unit,
) : android.content.BroadcastReceiver() {
    override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) =
        dispatchPipToggle(expectedAction, intent?.action, onToggle)
}

internal fun VideoActivity.registerPipToggleReceiver(
    receiver: PipToggleReceiver,
    action: String,
): Boolean = runCatching {
    registerReceiver(
        receiver,
        android.content.IntentFilter(action),
        android.content.Context.RECEIVER_NOT_EXPORTED,
    )
}.isSuccess

internal fun VideoActivity.buildPipParams(
    mode: PipActionMode,
    toggleAction: String,
): android.app.PictureInPictureParams {
    val builder = android.app.PictureInPictureParams.Builder()
        .setAspectRatio(android.util.Rational(16, 9))
    if (mode == PipActionMode.Hidden) {
        builder.setActions(emptyList())
        return builder.build()
    }
    val playing = mode == PipActionMode.Pause
    val intent = android.content.Intent(toggleAction).setPackage(packageName)
    val pending = android.app.PendingIntent.getBroadcast(
        this, 384, intent,
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
    )
    val action = android.app.RemoteAction(
        android.graphics.drawable.Icon.createWithResource(
            this, if (playing) R.drawable.fs_pause else R.drawable.fs_play,
        ),
        if (playing) "暂停" else "播放",
        if (playing) "暂停播放" else "继续播放",
        pending,
    )
    builder.setActions(listOf(action))
    return builder.build()
}
