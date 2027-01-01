package com.aritxonly.bdfun

import androidx.lifecycle.lifecycleScope
import com.aritxonly.bdfun.ui.BackgroundPlayback
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** 画中画按钮的接收器、状态观察和参数刷新归页面所有，Activity 只转发生命周期。 */
internal class VideoPipController(private val activity: VideoActivity) {
    val action = "$PIP_TOGGLE_ACTION.${System.identityHashCode(activity)}"
    private val receiver = PipToggleReceiver(action, ::onToggle)
    private var registered = false
    private var syncJob: Job? = null
    private val tracker = PipActionChangeTracker(::applyMode)

    private fun onToggle() {
        if (activity.isFinishing || activity.isDestroyed || !activity.isInPictureInPictureMode) return
        if (!BackgroundPlayback.ownsForeground(activity)) return
        BackgroundPlayback.togglePlayPause()
    }

    private fun applyMode(mode: PipActionMode) {
        if (activity.isInPictureInPictureMode) {
            runCatching { activity.setPictureInPictureParams(activity.buildPipParams(mode, action)) }
        }
    }

    private fun currentMode() = pipActionMode(
        enabled = AppGraph.settings.pipPlayPauseAction,
        owned = BackgroundPlayback.ownsForeground(activity),
        receiverReady = registered,
        playback = BackgroundPlayback.state.value.playback,
    )

    private fun ensureRegistered(): Boolean {
        if (registered) return true
        if (!AppGraph.settings.pipPlayPauseAction) return false
        registered = activity.registerPipToggleReceiver(receiver, action)
        return registered
    }

    private fun releaseReceiver() {
        if (!registered) return
        registered = false
        runCatching { activity.unregisterReceiver(receiver) }
    }

    private fun stopSync() {
        syncJob?.cancel()
        syncJob = null
        tracker.reset()
    }

    fun prepareForEnter(): PipActionMode {
        ensureRegistered()
        return currentMode()
    }

    fun onEnter() {
        ensureRegistered()
        stopSync()
        syncJob = activity.lifecycleScope.launch {
            BackgroundPlayback.state
                .map { state ->
                    pipActionMode(
                        enabled = AppGraph.settings.pipPlayPauseAction,
                        owned = BackgroundPlayback.ownsForeground(activity),
                        receiverReady = registered,
                        playback = state.playback,
                    )
                }
                .distinctUntilChanged()
                .collect { tracker.update(it) }
        }
    }

    fun onExit() {
        stopSync()
        releaseReceiver()
    }
}
