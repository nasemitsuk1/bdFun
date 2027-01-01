package com.aritxonly.bdfun.ui

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlin.math.abs

internal const val SYNC_INTERVAL_MS = 200L
internal const val SEEK_THRESHOLD_MS = 700L

/** 比较基准跨播放/缓冲状态保留，避免重启 effect 时把 seek 后的位置当成旧位置。 */
internal class DanmakuClockSync {
    private var lastPosition: Long? = null
    private var lastSyncAt = 0L

    fun update(position: Long, playing: Boolean, now: Long): DanmakuClockAction {
        val current = position.coerceAtLeast(0L)
        val last = lastPosition
        lastPosition = current
        if (last != null && abs(current - last) > SEEK_THRESHOLD_MS) {
            lastSyncAt = now
            return DanmakuClockAction.Seek(current)
        }
        if (last == null || (playing && now - lastSyncAt >= SYNC_INTERVAL_MS)) {
            lastSyncAt = now
            return if (playing) DanmakuClockAction.Sync(current) else DanmakuClockAction.None
        }
        return DanmakuClockAction.None
    }
}

internal sealed interface DanmakuClockAction {
    data object None : DanmakuClockAction
    data class Seek(val position: Long) : DanmakuClockAction
    data class Sync(val position: Long) : DanmakuClockAction
}

@Composable
internal fun BindDanmakuEngineClock(engine: com.android.purebilibili.danmaku.engine.DanmakuEngine,
    playing: Boolean, positionMs: () -> Long) {
    val readPosition by rememberUpdatedState(positionMs)
    val clock = remember(engine) { DanmakuClockSync() }
    LaunchedEffect(engine, playing) {
        // frameMs 是 Compose 状态：seek 更新时立即处理，普通播放仍限制为 200ms 一次软同步。
        snapshotFlow { readPosition() }.collect { current ->
            when (val action = clock.update(current, playing, SystemClock.uptimeMillis())) {
                DanmakuClockAction.None -> Unit
                is DanmakuClockAction.Seek -> engine.seekTo(action.position)
                is DanmakuClockAction.Sync -> engine.synchronizeTo(action.position)
            }
        }
    }
}
