package com.aritxonly.bdfun.localplayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.ui.FullscreenSeekBar
import com.aritxonly.bdfun.ui.FullscreenScrubActions
import com.aritxonly.bdfun.ui.TeakIcon
import com.aritxonly.bdfun.ui.formatPlayTime
import com.aritxonly.bdfun.design.PauseGlyph
import com.aritxonly.bdfun.design.PlayGlyph
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import java.io.File
import kotlin.math.roundToInt

@Composable
internal fun BoxScope.LocalPlayerTopBar(
    ui: LocalPlayerUiState,
    title: String,
    speed: Float,
    hasPlaylist: Boolean,
    onBack: () -> Unit,
    onOpenPlaylist: () -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .onSizeChanged { ui.topBarHeightPx = it.height.toFloat() }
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
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        LocalBarAction(if (ui.fillZoom) "铺满" else "适应") { ui.fillZoom = !ui.fillZoom; ui.interactTick++ }
        LocalBarAction(if (speed == 1.0f) "倍速" else "${speed}x", ui::cycleSpeed)
        if (hasPlaylist) LocalBarAction("列表", onOpenPlaylist)
    }
}

@Composable
internal fun BoxScope.LocalPlayerBottomBar(
    ui: LocalPlayerUiState,
    shownMs: Long,
) {
    Row(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .onSizeChanged { ui.bottomBarHeightPx = it.height.toFloat() }
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.7f))))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clickable(onClick = ui::togglePlayPause), contentAlignment = Alignment.Center) {
            if (ui.playing) PauseGlyph() else PlayGlyph(TeakIcon.PlayerPlay, size = 22.dp)
        }
        Spacer(Modifier.width(8.dp))
        FullscreenSeekBar(
            positionMs = shownMs,
            durationMs = ui.durationMs,
            onInteract = { ui.interactTick++ },
            onSeek = ui::seekTo,
            modifier = Modifier.weight(1f),
            externalPressed = ui.scrubbing,
            externalLook = ui.seekLook,
            scrub = FullscreenScrubActions(
                            onScrubStart = { ui.scrubbing = true },
                            onScrubEnd = { ui.scrubbing = false },
                            onScrubLook = {},
                            onScrubPreview = { ui.previewMs = it },
                        ),
        )
        Spacer(Modifier.width(8.dp))
        Text("${formatPlayTime(shownMs)} / ${formatPlayTime(ui.durationMs)}", color = Color.White, fontSize = 11.5.sp, maxLines = 1)
        Spacer(Modifier.width(4.dp))
        LocalBarAction("锁屏") { ui.locked = true; ui.controlsVisible = false }
    }
}

@Composable
private fun LocalBarAction(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = Color.White,
        fontSize = 12.5.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    )
}

@Composable
internal fun BoxScope.LocalCenterHudTip(
    previewMs: Long,
    durationMs: Long,
    brightnessTip: Float?,
    volumeTip: Float?,
) {
    val label = when {
        previewMs >= 0L -> "${formatPlayTime(previewMs)} / ${formatPlayTime(durationMs)}"
        brightnessTip != null -> "亮度 ${(brightnessTip * 100f).roundToInt().coerceIn(0, 100)}%"
        volumeTip != null -> "音量 ${(volumeTip * 100f).roundToInt().coerceIn(0, 100)}%"
        else -> null
    } ?: return
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text = label, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
internal fun BoxScope.LocalLockOverlay(visible: Boolean, onUnlock: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterStart)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 20.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(onClick = onUnlock)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text("点击解锁", color = Color.White, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun BoxScope.LocalPlaylistDrawer(
    playlist: List<String>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(onClick = onDismiss),
    )
    Column(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .widthIn(min = 240.dp, max = 320.dp)
            .background(Color(0xE6161618))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = "播放列表 (${playlist.size})",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(playlist) { index, path ->
                val active = index == currentIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0x33FB7299) else Color.White.copy(alpha = 0.06f))
                        .clickable { onSelect(index) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = File(path).name.ifBlank { path },
                        color = if (active) Color(0xFFFB7299) else Color.White,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
