package com.aritxonly.bdfun.localplayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.aritxonly.bdfun.ui.FullscreenSeekBar
import com.aritxonly.bdfun.ui.TeakIcon
import com.aritxonly.bdfun.ui.formatPlayTime
import com.aritxonly.teak.common.player.PauseGlyph
import com.aritxonly.teak.common.player.PlayGlyph
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward

private val LocalSpeedOptions = listOf(1.0f, 1.25f, 1.5f, 2.0f)

private class LocalPlayerUiState(
    private val player: ExoPlayer,
    defaultTopPx: Float,
    defaultBottomPx: Float,
) {
    var controlsVisible by mutableStateOf(true)
    var scrubbing by mutableStateOf(false)
    var playing by mutableStateOf(player.isPlaying)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var previewMs by mutableLongStateOf(-1L)
    var seekBaseMs by mutableLongStateOf(0L)
    var seekLook by mutableFloatStateOf(0f)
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

    fun gestureCallbacks(): LocalPlayerGestureCallbacks = LocalPlayerGestureCallbacks(
        onTap = { controlsVisible = !controlsVisible; if (controlsVisible) interactTick++ },
        onDoubleTap = ::togglePlayPause,
        onHorizontalStart = {
            seekBaseMs = player.currentPosition.coerceAtLeast(0L)
            previewMs = if (player.duration > 0L) seekBaseMs else -1L
            seekLook = 0f
            scrubbing = true
            controlsVisible = true
            interactTick++
        },
        onHorizontalDrag = { fraction ->
            seekLook = (fraction / 0.04f).coerceIn(-1f, 1f)
            val duration = player.duration.coerceAtLeast(0L)
            if (duration > 0L) {
                val delta = (fraction * duration * 0.2f).toLong()
                previewMs = (seekBaseMs + delta).coerceIn(0L, duration)
            }
        },
        onHorizontalEnd = { commitSeek ->
            val target = previewMs
            seekLook = 0f
            previewMs = -1L
            scrubbing = false
            controlsVisible = false
            if (commitSeek && target >= 0L && player.duration > 0L) seekTo(target)
        },
        shouldIgnoreDown = { pos, h ->
            controlsVisible && (pos.y < topBarHeightPx || pos.y > h - bottomBarHeightPx)
        },
    )
}

@Composable
internal fun LocalPlayerScreen(player: ExoPlayer, title: String, onBack: () -> Unit) {
    val density = LocalDensity.current
    val ui = remember(player) {
        LocalPlayerUiState(player, with(density) { 72.dp.toPx() }, with(density) { 96.dp.toPx() })
    }
    BindPlayerUiProgress(player, ui.scrubbing, { ui.playing = it }) { pos, dur ->
        ui.positionMs = pos
        ui.durationMs = dur
    }
    LaunchedEffect(ui.controlsVisible, ui.scrubbing, ui.playing, ui.interactTick) {
        if (ui.controlsVisible && !ui.scrubbing && ui.playing) {
            delay(3500)
            ui.controlsVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .localPlayerGestures(ui.gestureCallbacks()),
    ) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { useController = false; this.player = player } },
            modifier = Modifier.fillMaxSize(),
        )
        if (ui.previewMs >= 0L) LocalSeekPreviewBadge(ui.previewMs, ui.durationMs)
        AnimatedVisibility(visible = ui.controlsVisible || ui.scrubbing, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                LocalPlayerTopBar(
                    title = title,
                    speed = LocalSpeedOptions[ui.speedIndex],
                    onHeightChanged = { ui.topBarHeightPx = it },
                    onBack = onBack,
                    onCycleSpeed = ui::cycleSpeed,
                )
                LocalPlayerBottomBar(
                    playing = ui.playing,
                    shownMs = if (ui.previewMs >= 0L) ui.previewMs else ui.positionMs,
                    durationMs = ui.durationMs,
                    externalPressed = ui.scrubbing,
                    externalLook = ui.seekLook,
                    onHeightChanged = { ui.bottomBarHeightPx = it },
                    onTogglePlayPause = ui::togglePlayPause,
                    onInteract = { ui.interactTick++ },
                    onSeek = ui::seekTo,
                    onScrubStart = { ui.scrubbing = true },
                    onScrubEnd = { ui.scrubbing = false },
                    onScrubPreview = { ui.previewMs = it },
                )
            }
        }
    }
}

private fun toggleLocalPlayerPlayback(player: ExoPlayer) {
    if (player.playbackState == Player.STATE_ENDED) {
        player.seekTo(0L)
        player.play()
    } else if (player.isPlaying) {
        player.pause()
    } else {
        player.play()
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

@Composable
private fun BoxScope.LocalSeekPreviewBadge(previewMs: Long, durationMs: Long) {
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = "${formatPlayTime(previewMs)} / ${formatPlayTime(durationMs)}",
            color = Color.White,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun BoxScope.LocalPlayerTopBar(
    title: String,
    speed: Float,
    onHeightChanged: (Float) -> Unit,
    onBack: () -> Unit,
    onCycleSpeed: () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height.toFloat()) }
            .background(Brush.verticalGradient(listOf(Color.Black.copy(0.65f), Color.Transparent)))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MiuixIcons.Regular.ChevronBackward,
            contentDescription = "返回",
            tint = Color.White,
            modifier = Modifier.size(32.dp).clickable(onClick = onBack).padding(4.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (speed == 1.0f) "倍速" else "${speed}x",
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCycleSpeed)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun BoxScope.LocalPlayerBottomBar(
    playing: Boolean,
    shownMs: Long,
    durationMs: Long,
    externalPressed: Boolean,
    externalLook: Float,
    onHeightChanged: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onInteract: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubStart: () -> Unit,
    onScrubEnd: () -> Unit,
    onScrubPreview: (Long) -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height.toFloat()) }
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.7f))))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(32.dp).clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center,
        ) {
            if (playing) PauseGlyph() else PlayGlyph(TeakIcon.PlayerPlay, size = 22.dp)
        }
        Spacer(Modifier.width(8.dp))
        FullscreenSeekBar(
            positionMs = shownMs,
            durationMs = durationMs,
            onInteract = onInteract,
            onSeek = onSeek,
            modifier = Modifier.weight(1f),
            externalPressed = externalPressed,
            externalLook = externalLook,
            onScrubStart = onScrubStart,
            onScrubEnd = onScrubEnd,
            onScrubPreview = onScrubPreview,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "${formatPlayTime(shownMs)} / ${formatPlayTime(durationMs)}",
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}
