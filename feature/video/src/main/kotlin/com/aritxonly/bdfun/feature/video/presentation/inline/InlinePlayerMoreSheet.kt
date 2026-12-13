package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.modal.TeakActionSheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aritxonly.teakui.modal.MiuixBottomSheet
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun HalfScreenMoreSheet(
    visible: Boolean, onDismiss: () -> Unit,
    state: HalfMoreState, quick: HalfMoreQuickActions, settings: HalfMoreSettingsActions,
    accentColor: androidx.compose.ui.graphics.Color,
    /** 播放器下边界给出的高度上限：面板不能盖住半屏画面。 */
    maxBodyHeight: androidx.compose.ui.unit.Dp? = null,
) {

    val now = System.currentTimeMillis()
    val timerMinutes = if (state.sleepAtMs > now) {
        ((state.sleepAtMs - now + 59_999L) / 60_000L).toInt()
    } else {
        0
    }
    MiuixBottomSheet(
        show = visible,
        title = null,
        onDismissRequest = onDismiss,
        maxBodyHeight = maxBodyHeight,
        contentFadeHeight = 0.dp,
        modifier = Modifier.clip(RoundedCornerShape(36.dp)),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 18.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            HalfMoreQuickRow(onDismiss, quick)
            HalfMorePlaybackSettings(state, settings, timerMinutes, accentColor)
            HalfMoreExtraSettings(state, settings, accentColor)
        }
    }
}


@Composable
private fun HalfMoreQuickRow(onDismiss: () -> Unit, quick: HalfMoreQuickActions) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        HalfQuickAction("不感兴趣", colors.onBackground) {
            quick.onDislike()
            onDismiss()
        }
        HalfQuickAction("稍后再看", colors.onBackground) {
            quick.onWatchLater()
            onDismiss()
        }
        HalfQuickAction("缓存", colors.onBackground) {
            quick.onCache()
            onDismiss()
        }
        HalfQuickAction("小窗播放", colors.onBackground) {
            quick.onPictureInPicture()
            onDismiss()
        }
        HalfQuickAction("投屏", colors.onBackground) {
            quick.onCast()
            onDismiss()
        }
    }
}

@Composable
private fun HalfMorePlaybackSettings(state: HalfMoreState, settings: HalfMoreSettingsActions, timerMinutes: Int, accentColor: androidx.compose.ui.graphics.Color) {
    val colors = MiuixTheme.colorScheme
    HalfSpeedRow(
        speed = state.speed,
        accentColor = accentColor,
        onSelect = settings.onSpeed,
    )
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "自动连播",
        checked = state.autoPlayNext,
        glyph = { AutoPlayNextGlyph(colors.onBackground) },
        onToggle = settings.onAutoPlayNext,
    )
    HalfLoopRow(loopMode = state.loopMode, onSelect = settings.onLoopMode, accentColor = accentColor)
    HalfMoreChoiceRow(
        label = "定时关闭",
        value = if (timerMinutes > 0) "${timerMinutes}分钟" else "不开启",
        glyph = { TimerGlyph(colors.onBackground) },
    ) {
        val next = when {
            timerMinutes <= 0 -> 15
            timerMinutes <= 15 -> 30
            timerMinutes <= 30 -> 60
            else -> 0
        }
        settings.onSleepAt(if (next == 0) 0L else System.currentTimeMillis() + next * 60_000L)
    }
}

@Composable
private fun HalfMoreExtraSettings(
    state: HalfMoreState, settings: HalfMoreSettingsActions,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    val colors = MiuixTheme.colorScheme
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "后台听视频",
        checked = state.backgroundPlay,
        glyph = { BackgroundListenGlyph(colors.onBackground) },
        onToggle = settings.onBackgroundPlay,
    )
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "字幕",
        checked = state.subtitlesOn,
        glyph = { SubtitleGlyph(colors.onBackground) },
        onToggle = settings.onSubtitlesToggle,
    )
    HalfMoreChoiceRow(
        label = "弹幕设置",
        value = "",
        glyph = { DanmakuSettingGlyph(colors.onBackground) },
    ) {
        // 叠一层新的 sheet，「更多」先留在下面，关掉弹幕设置就回到这里。
        settings.onDanmakuSettings()
    }
    HalfMoreChoiceRow(
        label = "CDN 设置",
        value = "",
        glyph = { CdnSettingGlyph(colors.onBackground) },
    ) {
        // 只有点进来才会创建选择器并测速；「更多」展开时完全不发网络请求。
        settings.onCdnSettings()
    }
    HalfMoreSwitchRow(
        accentColor = accentColor,
        label = "镜像翻转",
        checked = state.mirror,
        glyph = { MirrorGlyph(colors.onBackground) },
        onToggle = settings.onMirror,
    )
}
