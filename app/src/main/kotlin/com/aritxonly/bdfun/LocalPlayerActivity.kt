package com.aritxonly.bdfun

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.aritxonly.bdfun.input.setContent
import com.aritxonly.bdfun.localplayer.LocalMediaControls
import com.aritxonly.bdfun.localplayer.LocalPlayerScreen

class LocalPlayerActivity : BdFunActivity() {
    override val managesOrientationOnConfigurationChange = true

    private lateinit var player: ExoPlayer
    private lateinit var mediaControls: LocalMediaControls
    private var titleState by mutableStateOf("本地媒体")
    private var orientationApplied = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        val uri = intent.resolveMediaUri()
        if (uri == null) {
            finish()
            return
        }

        player = buildPlayer()
        mediaControls = LocalMediaControls(this, player) { titleState }
        loadUri(uri)
        setContent {
            LocalPlayerScreen(player = player, title = titleState, onBack = { finish() })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.resolveMediaUri()?.let(::loadUri)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onStop() {
        super.onStop()
        if (::player.isInitialized && !isChangingConfigurations) {
            player.pause()
        }
    }

    override fun onDestroy() {
        if (::mediaControls.isInitialized) mediaControls.release()
        if (::player.isInitialized) player.release()
        super.onDestroy()
    }

    private fun buildPlayer(): ExoPlayer {
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(this)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply { addListener(createPlayerListener()) }
    }

    private fun createPlayerListener(): Player.Listener = object : Player.Listener {
        @Suppress("DEPRECATION")
        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (!orientationApplied && videoSize.width > 0 && videoSize.height > 0) {
                orientationApplied = true
                val rotated = videoSize.unappliedRotationDegrees == 90 || videoSize.unappliedRotationDegrees == 270
                val w = if (rotated) videoSize.height else videoSize.width
                val h = if (rotated) videoSize.width else videoSize.height
                requestedOrientation = if (w > h) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) = mediaControls.sync(updateNotification = true)
        override fun onPlaybackStateChanged(playbackState: Int) = mediaControls.sync(updateNotification = true)
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = mediaControls.sync(updateNotification = false)
        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) = mediaControls.sync(updateNotification = false)
    }

    private fun loadUri(uri: Uri) {
        orientationApplied = false
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        titleState = resolveDisplayName(uri)
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
        mediaControls.sync(updateNotification = true)
    }

    private fun resolveDisplayName(uri: Uri): String {
        runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "本地媒体" }
    }

    private fun Intent?.resolveMediaUri(): Uri? =
        this?.data ?: this?.getStringExtra("local_path")
            ?.takeIf { it.isNotBlank() }
            ?.let { java.io.File(it).takeIf { file -> file.isFile } }
            ?.let(Uri::fromFile)

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
