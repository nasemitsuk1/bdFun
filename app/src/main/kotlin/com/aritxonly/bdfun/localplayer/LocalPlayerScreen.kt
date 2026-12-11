package com.aritxonly.bdfun.localplayer

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import com.aritxonly.bdfun.AppGraph

private val LocalSpeedOptions = listOf(1.0f, 1.25f, 1.5f, 2.0f)

internal class LocalPlayerUiState(
    private val player: ExoPlayer,
    private val activity: Activity?,
    private val audio: AudioManager?,
    defaultTopPx: Float,
    defaultBottomPx: Float,
) {
    var controlsVisible by mutableStateOf(true)
    var locked by mutableStateOf(false)
    var showDrawer by mutableStateOf(false)
    var fillZoom by mutableStateOf(false)
    var scrubbing by mutableStateOf(false)
    var boosting by mutableStateOf(false)
    var playing by mutableStateOf(player.isPlaying)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var previewMs by mutableLongStateOf(-1L)
    var seekBaseMs by mutableLongStateOf(0L)
    var seekLook by mutableFloatStateOf(0f)
    var brightnessTip by mutableStateOf<Float?>(null)
    var volumeTip by mutableStateOf<Float?>(null)
    var dragBase by mutableFloatStateOf(0.5f)
    var speedIndex by mutableIntStateOf(0)
    var interactTick by mutableIntStateOf(0)
    var topBarHeightPx by mutableFloatStateOf(defaultTopPx)
    var bottomBarHeightPx by mutableFloatStateOf(defaultBottomPx)

    fun togglePlayPause() {
        toggleLocalPlayerPlayback(player)
        interactTick++
    }

    fun cycleSpeed() {
        speedIndex = (speedIndex + 1) % LocalSpeedOptions.size
        player.setPlaybackSpeed(LocalSpeedOptions[speedIndex])
        interactTick++
    }

    fun seekTo(target: Long) {
        positionMs = target
        player.seekTo(target)
        interactTick++
    }

    fun resetTransient() {
        previewMs = -1L
        seekLook = 0f
        scrubbing = false
        brightnessTip = null
        volumeTip = null
        if (boosting) {
            boosting = false
            player.setPlaybackSpeed(LocalSpeedOptions[speedIndex])
        }
        interactTick++
    }

    private fun startLongPress(): Boolean {
        if (!player.isPlaying) return false
        boosting = true
        player.setPlaybackSpeed(AppGraph.settings.boostDefaultSpeed)
        buzzLocalLongPress(activity)
        controlsVisible = false
        return true
    }

    private fun endLongPress() {
        if (!boosting) return
        boosting = false
        player.setPlaybackSpeed(LocalSpeedOptions[speedIndex])
    }

    private fun startHorizontal() {
        seekBaseMs = player.currentPosition.coerceAtLeast(0L)
        previewMs = if (player.duration > 0L) seekBaseMs else -1L
        seekLook = 0f
        scrubbing = true
        controlsVisible = true
        interactTick++
    }

    private fun dragHorizontal(fraction: Float) {
        seekLook = (fraction / 0.04f).coerceIn(-1f, 1f)
        val duration = player.duration.coerceAtLeast(0L)
        if (duration > 0L) {
            previewMs = (seekBaseMs + (fraction * duration * 0.2f).toLong()).coerceIn(0L, duration)
        }
    }

    private fun endHorizontal(commit: Boolean) {
        val target = previewMs
        seekLook = 0f
        previewMs = -1L
        scrubbing = false
        controlsVisible = false
        if (commit && target >= 0L && player.duration > 0L) seekTo(target)
    }

    private fun startVertical(leftSide: Boolean) {
        dragBase = if (leftSide) readLocalBrightness(activity) else readLocalVolume(audio)
        if (leftSide) brightnessTip = dragBase else volumeTip = dragBase
    }

    private fun dragVertical(leftSide: Boolean, totalDy: Float) {
        val next = (dragBase - totalDy / 1200f).coerceIn(0f, 1f)
        if (leftSide) {
            applyLocalBrightness(activity, next)
            brightnessTip = next.coerceIn(0.02f, 1f)
        } else {
            applyLocalVolume(audio, next)
            volumeTip = next
        }
    }

    fun gestureCallbacks(): LocalPlayerGestureCallbacks = LocalPlayerGestureCallbacks(
        locked = locked,
        onTap = { controlsVisible = !controlsVisible; if (controlsVisible) interactTick++ },
        onDoubleTap = ::togglePlayPause,
        onLongPressStart = ::startLongPress,
        onLongPressEnd = ::endLongPress,
        onHorizontalStart = ::startHorizontal,
        onHorizontalDrag = ::dragHorizontal,
        onHorizontalEnd = ::endHorizontal,
        onVerticalStart = ::startVertical,
        onVerticalDrag = ::dragVertical,
        onVerticalEnd = { brightnessTip = null; volumeTip = null },
        shouldIgnoreDown = { pos, h ->
            showDrawer || (!locked && controlsVisible && (pos.y < topBarHeightPx || pos.y > h - bottomBarHeightPx))
        },
    )
}

@OptIn(UnstableApi::class)
@Composable
internal fun LocalPlayerScreen(
    player: ExoPlayer,
    title: String,
    playlist: List<String>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val density = LocalDensity.current
    val ui = remember(player) {
        LocalPlayerUiState(player, activity, audio, with(density) { 72.dp.toPx() }, with(density) { 96.dp.toPx() })
    }
    BindLocalPlayerEffects(player, currentIndex, ui)
    BackHandler(enabled = ui.showDrawer) { ui.showDrawer = false }
    BackHandler(enabled = ui.locked && !ui.showDrawer) { ui.controlsVisible = true }

    Box(Modifier.fillMaxSize().background(Color.Black).localPlayerGestures(ui.gestureCallbacks())) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { useController = false; this.player = player } },
            update = { view ->
                view.resizeMode = if (ui.fillZoom) AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                else AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier.fillMaxSize(),
        )
        LocalCenterHudTip(ui.previewMs, ui.durationMs, ui.brightnessTip, ui.volumeTip)
        LocalPlayerChrome(ui, title, playlist, onBack) { ui.showDrawer = true }
        if (ui.showDrawer) {
            LocalPlaylistDrawer(playlist, currentIndex, onDismiss = { ui.showDrawer = false }) { idx ->
                ui.showDrawer = false
                onSelectIndex(idx)
            }
        }
    }
}

@Composable
private fun BindLocalPlayerEffects(player: ExoPlayer, currentIndex: Int, ui: LocalPlayerUiState) {
    LaunchedEffect(currentIndex) { ui.resetTransient() }
    BindPlayerUiProgress(player, ui.scrubbing, { ui.playing = it }) { pos, dur ->
        ui.positionMs = pos
        ui.durationMs = dur
    }
    LaunchedEffect(ui.controlsVisible, ui.scrubbing, ui.playing, ui.showDrawer, ui.interactTick) {
        if (ui.controlsVisible && !ui.scrubbing && !ui.showDrawer && ui.playing) {
            delay(3500)
            ui.controlsVisible = false
        }
    }
}

@Composable
private fun BoxScope.LocalPlayerChrome(
    ui: LocalPlayerUiState,
    title: String,
    playlist: List<String>,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
) {
    if (ui.locked) {
        LocalLockOverlay(visible = ui.controlsVisible) {
            ui.locked = false
            ui.controlsVisible = true
            ui.interactTick++
        }
        return
    }
    AnimatedVisibility(
        visible = (ui.controlsVisible || ui.scrubbing) && !ui.showDrawer,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(Modifier.fillMaxSize()) {
            LocalPlayerTopBar(
                ui = ui,
                title = title,
                speed = LocalSpeedOptions[ui.speedIndex],
                hasPlaylist = playlist.size > 1,
                onBack = onBack,
                onOpenPlaylist = onOpenDrawer,
            )
            LocalPlayerBottomBar(
                ui = ui,
                shownMs = if (ui.previewMs >= 0L) ui.previewMs else ui.positionMs,
            )
        }
    }
}

@Composable
private fun BindPlayerUiProgress(
    player: ExoPlayer,
    scrubbing: Boolean,
    onPlayingChanged: (Boolean) -> Unit,
    onProgressChanged: (Long, Long) -> Unit,
) {
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = onPlayingChanged(isPlaying)
            override fun onPlaybackStateChanged(playbackState: Int) {
                onProgressChanged(player.currentPosition.coerceAtLeast(0L), player.duration.coerceAtLeast(0L))
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, scrubbing) {
        while (true) {
            if (!scrubbing) {
                onProgressChanged(player.currentPosition.coerceAtLeast(0L), player.duration.coerceAtLeast(0L))
            }
            delay(250)
        }
    }
}
