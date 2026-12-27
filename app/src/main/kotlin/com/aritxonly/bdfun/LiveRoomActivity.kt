package com.aritxonly.bdfun

import android.os.Bundle
import com.aritxonly.bdfun.ui.releaseVideoBrightness
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.util.Rational
import androidx.compose.runtime.*
import com.aritxonly.bdfun.feature.live.application.LiveRoomStateHolder
import com.aritxonly.bdfun.feature.live.presentation.LivePlaybackRuntime
import com.aritxonly.bdfun.ui.showToast
import com.aritxonly.bdfun.input.setContent
import androidx.activity.enableEdgeToEdge

class LiveRoomActivity : VendorTransitionActivity() {
    override val managesOrientationOnConfigurationChange = true
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        AppGraph.ensure(applicationContext)
        val requestedRoomId = intent.getLongExtra(EXTRA_ROOM_ID, 0L)
        setContent { LiveRoomTheme(AppGraph.settings) { LiveRoomRoute(this, requestedRoomId) } }
    }
    internal var pip by mutableStateOf(false)
        private set
    internal var listening by mutableStateOf(false)
    internal var deadline by mutableLongStateOf(0L)
    internal var controller: LiveRoomStateHolder? = null
    internal var runtime: LivePlaybackRuntime? = null
    private var portraitLocked = false

    internal fun syncStreamOrientation(portrait: Boolean) {
        if (isInPictureInPictureMode || isFinishing) return
        if (portrait) {
            val upright = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            if (requestedOrientation != upright) requestedOrientation = upright
        } else if (portraitLocked) {
            applyIdleOrientation()
        }
        portraitLocked = portrait
    }

    private var stopped = false
    private var resumeOnStart = false
    private var keepingAlive = false

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!listening && AppGraph.settings.backgroundPlay && AppGraph.settings.backgroundPip) {
            enterMiniPlayer(automatic = true)
        }
    }

    internal fun enterMiniPlayer(automatic: Boolean = false) {
        if (isFinishing || isInPictureInPictureMode) return
        val state = controller?.state?.value?.playback
        if (state?.url == null || !state.playing) {
            if (!automatic) showToast("请先播放直播")
            return
        }
        val ratio = (runtime?.aspectRatio?.value?.takeIf { it > 0f } ?: if (controller?.displayRoom?.portrait == true) 9f / 16f else 16f / 9f).coerceIn(.42f, 2.38f)
        val params = PictureInPictureParams.Builder().setAspectRatio(Rational((ratio * 1000).toInt(), 1000)).build()
        val entered = runCatching { enterPictureInPictureMode(params) }.getOrDefault(false)
        if (entered) listening = false else if (!automatic) showToast("请检查系统画中画权限")
    }

    override fun onPictureInPictureModeChanged(inPip: Boolean, config: Configuration) {
        window.releaseVideoBrightness()
        super.onPictureInPictureModeChanged(inPip, config)
        pip = inPip
    }

    override fun onStart() {
        super.onStart()
        stopped = false
        if (resumeOnStart && controller?.state?.value?.playback?.playing == false) controller?.togglePlaying()
        resumeOnStart = false
    }

    override fun onPause() {
        window.releaseVideoBrightness()
        super.onPause()
    }

    override fun onStop() {
        stopped = true
        reconcilePlayback()
        super.onStop()
    }

    internal fun expireTimer() {
        deadline = 0
        resumeOnStart = false
        if (controller?.state?.value?.playback?.playing == true) controller?.togglePlaying()
        reconcilePlayback()
    }

    internal fun reconcilePlayback() {
        val holder = controller ?: return
        val player = runtime ?: return
        val state = holder.state.value.playback
        val background = listening || AppGraph.settings.backgroundPlay
        val active = state.playing && state.url != null && state.error == null
        if (active && stopped && !background && !isFinishing) {
            resumeOnStart = true
            holder.togglePlaying()
        }
        if (!active || !background || isFinishing) {
            stopKeepAlive()
        } else if (!keepingAlive && !stopped) {
            val service = Intent(this, LivePlaybackService::class.java)
                .putExtra("session", player.sessionToken)
                .putExtra("room", holder.displayRoom.roomId)
                .putExtra("title", holder.displayRoom.title)
            try {
                startForegroundService(service)
                keepingAlive = true
            } catch (e: IllegalStateException) {
                android.util.Log.w("LivePlayback", "无法启动直播后台服务", e)
            }
        }
    }

    private fun stopKeepAlive() {
        if (keepingAlive) stopService(Intent(this, LivePlaybackService::class.java))
        keepingAlive = false
    }

    override fun onDestroy() {
        stopKeepAlive()
        controller = null
        runtime = null
        super.onDestroy()
    }

    companion object { const val EXTRA_ROOM_ID = "room_id" }
}
