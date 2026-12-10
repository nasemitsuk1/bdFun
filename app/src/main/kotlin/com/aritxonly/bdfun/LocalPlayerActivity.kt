package com.aritxonly.bdfun

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.aritxonly.bdfun.localplayer.LocalPlaybackQueue
import com.aritxonly.bdfun.localplayer.LocalPlayerScreen
import com.aritxonly.bdfun.localplayer.LocalProgressStore
import com.aritxonly.bdfun.localplayer.resolveLocalDisplayName
import java.io.File

class LocalPlayerActivity : BdFunActivity() {
    override val managesOrientationOnConfigurationChange = true

    private lateinit var player: ExoPlayer
    private lateinit var mediaControls: LocalMediaControls
    private lateinit var progressStore: LocalProgressStore
    private var titleState by mutableStateOf("本地媒体")
    private var playlistState by mutableStateOf<List<String>>(emptyList())
    private var currentIndexState by mutableIntStateOf(0)
    private var currentKey: String? = null
    private var orientationApplied = false
    private var pendingResumeMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        progressStore = LocalProgressStore(this)
        if (intent.resolveMediaUri() == null && resolveQueueFromIntent(intent).first.isEmpty()) {
            finish()
            return
        }

        player = buildPlayer()
        mediaControls = LocalMediaControls(this, player) { titleState }
        applyIntent(intent)
        setContent {
            LocalPlayerScreen(
                player = player,
                title = titleState,
                playlist = playlistState,
                currentIndex = currentIndexState,
                onSelectIndex = ::playIndex,
                onBack = { finish() },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        saveCurrentProgress()
        applyIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onStop() {
        super.onStop()
        if (::player.isInitialized && !isChangingConfigurations) {
            saveCurrentProgress()
            player.pause()
        }
    }

    override fun onDestroy() {
        if (::player.isInitialized) saveCurrentProgress()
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
        override fun onVideoSizeChanged(videoSize: VideoSize) = applyOrientation(videoSize)
        override fun onIsPlayingChanged(isPlaying: Boolean) = mediaControls.sync(updateNotification = true)
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY && pendingResumeMs > 0L) {
                val resume = pendingResumeMs
                pendingResumeMs = 0L
                val dur = player.duration
                if (dur > 6_000L && resume in 3_000L until (dur - 3_000L)) player.seekTo(resume)
            } else if (playbackState == Player.STATE_ENDED) {
                currentKey?.let(progressStore::clear)
                playNextAvailable(currentIndexState + 1)
            }
            mediaControls.sync(updateNotification = true)
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) =
            mediaControls.sync(updateNotification = false)

        override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) =
            mediaControls.sync(updateNotification = false)
    }

    private fun applyIntent(src: Intent) {
        val (queue, idx) = resolveQueueFromIntent(src)
        playlistState = queue
        if (queue.isNotEmpty()) {
            playIndex(idx)
        } else {
            src.resolveMediaUri()?.let { loadUri(it, it.toString(), resetOrientation = true) }
        }
    }

    private fun resolveQueueFromIntent(src: Intent): Pair<List<String>, Int> {
        val localPath = src.getStringExtra("local_path")
        val fromExtra = src.getStringArrayListExtra("local_playlist").orEmpty().filter { File(it).isFile }
        val candidates = when {
            fromExtra.isNotEmpty() -> fromExtra
            !localPath.isNullOrBlank() -> LocalPlaybackQueue.consumeOrPeek().first.filter { File(it).isFile }
            else -> emptyList()
        }
        if (candidates.isEmpty()) return emptyList<String>() to 0
        val matched = if (!localPath.isNullOrBlank()) candidates.indexOf(localPath) else -1
        val fallbackIdx = src.getIntExtra("local_index", 0).coerceIn(0, candidates.lastIndex)
        return candidates to (if (matched >= 0) matched else fallbackIdx)
    }

    private fun playIndex(index: Int) {
        val path = playlistState.getOrNull(index) ?: return
        val file = File(path).takeIf { it.isFile } ?: run { playNextAvailable(index + 1); return }
        saveCurrentProgress()
        val switchingSequence = currentKey != null
        currentIndexState = index
        loadUri(Uri.fromFile(file), file.absolutePath, resetOrientation = !switchingSequence)
    }

    private fun playNextAvailable(startIndex: Int) {
        for (idx in startIndex until playlistState.size) {
            if (File(playlistState[idx]).isFile) {
                playIndex(idx)
                return
            }
        }
    }

    private fun loadUri(uri: Uri, key: String, resetOrientation: Boolean) {
        orientationApplied = false
        if (resetOrientation) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        currentKey = key
        titleState = resolveLocalDisplayName(this, uri)
        pendingResumeMs = progressStore.read(key)
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
        mediaControls.sync(updateNotification = true)
    }

    private fun applyOrientation(videoSize: VideoSize) {
        if (orientationApplied || videoSize.width <= 0 || videoSize.height <= 0) return
        orientationApplied = true
        @Suppress("DEPRECATION")
        val rotated = videoSize.unappliedRotationDegrees == 90 || videoSize.unappliedRotationDegrees == 270
        val w = if (rotated) videoSize.height else videoSize.width
        val h = if (rotated) videoSize.width else videoSize.height
        requestedOrientation = if (w > h) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    private fun saveCurrentProgress() {
        val key = currentKey ?: return
        progressStore.save(key, player.currentPosition.coerceAtLeast(0L), player.duration.coerceAtLeast(0L))
    }

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

private fun Intent?.resolveMediaUri(): Uri? =
    this?.data ?: this?.getStringExtra("local_path")
        ?.takeIf { it.isNotBlank() }
        ?.let { File(it).takeIf { file -> file.isFile } }
        ?.let(Uri::fromFile)
