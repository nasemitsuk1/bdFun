package com.aritxonly.bdfun.localplayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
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

@Composable
internal fun LocalPlayerScreen(player: ExoPlayer, title: String, onBack: () -> Unit) {
    var controlsVisible by remember { mutableStateOf(true) }
    var scrubbing by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var previewMs by remember { mutableLongStateOf(-1L) }
    var speedIndex by remember { mutableIntStateOf(0) }
    var interactTick by remember { mutableIntStateOf(0) }

    BindPlayerUiProgress(
        player = player,
        scrubbing = scrubbing,
        onPlayingChanged = { playing = it },
        onProgressChanged = { pos, dur ->
            positionMs = pos
            durationMs = dur
        },
    )
    LaunchedEffect(controlsVisible, scrubbing, playing, interactTick) {
        if (controlsVisible && !scrubbing && playing) {
            delay(3500)
            controlsVisible = false
        }
    }

    val togglePlayPause: () -> Unit = {
        toggleLocalPlayerPlayback(player)
        interactTick++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                        if (controlsVisible) interactTick++
                    },
                    onDoubleTap = { togglePlayPause() },
                )
            },
    ) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { useController = false; this.player = player } },
            modifier = Modifier.fillMaxSize(),
        )
        if (previewMs >= 0L) LocalSeekPreviewBadge(previewMs, durationMs)
        AnimatedVisibility(visible = controlsVisible || scrubbing, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                LocalPlayerTopBar(title, LocalSpeedOptions[speedIndex], onBack) {
                    speedIndex = (speedIndex + 1) % LocalSpeedOptions.size
                    player.setPlaybackSpeed(LocalSpeedOptions[speedIndex])
                    interactTick++
                }
                LocalPlayerBottomBar(
                    playing = playing,
                    shownMs = if (previewMs >= 0L) previewMs else positionMs,
                    durationMs = durationMs,
                    onTogglePlayPause = togglePlayPause,
                    onInteract = { interactTick++ },
                    onSeek = { target ->
                        positionMs = target
                        player.seekTo(target)
                        interactTick++
                    },
                    onScrubStart = { scrubbing = true },
                    onScrubEnd = { scrubbing = false },
                    onScrubPreview = { previewMs = it },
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
    onBack: () -> Unit,
    onCycleSpeed: () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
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
