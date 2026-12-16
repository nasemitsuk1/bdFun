package com.aritxonly.bdfun.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

class PortraitMode(val bottomLift: Boolean, val search: () -> Unit) {
    var directExit: (() -> Unit)? = null
    var showEntry by mutableStateOf(true)
    var foreground: PortraitPlaybackSlot? = null
    var selected: PortraitPreparedVideo? = null
    val prepared = androidx.compose.runtime.mutableStateMapOf<String, PortraitPreparedVideo>()
    val residents = mutableMapOf<String, PortraitPlaybackSlot>()
    var manualPause by mutableStateOf(false)
    var detailTab by mutableStateOf<Int?>(null)
    var active by mutableStateOf(false)
    var bufferReady by mutableStateOf(false)
    var failedVideo by mutableStateOf<String?>(null)
    var consecutiveFailures = 0
    var blocked by mutableStateOf(false)
    /** 竖屏模式的画面上长按加速；由播放器布局写入，退出竖屏时清理。 */
    var boostActions: StoryBoostActions? = null
}

val LocalPortraitSheetHeight = androidx.compose.runtime.compositionLocalOf { 0f }
val LocalPortraitMode = staticCompositionLocalOf<PortraitMode?> { null }
internal val LocalPortraitActions = staticCompositionLocalOf<VideoPlayerActions?> { null }
