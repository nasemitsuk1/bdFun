package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.Scale203

internal object PhotoViewerMotion {
    const val OpenDurationMs = Scale203.OPEN_MS
    const val CloseDurationMs = Scale203.CLOSE_MS

    private val openEnd = Scale203.travel(OpenDurationMs / 1000f, true)
    private val closeEnd = Scale203.travel(CloseDurationMs / 1000f, false)

    // 背景先于位移动画收尾，后半程只保留移动中的图片和控件。
    fun backdrop(progress: Float, dismiss: Float): Float =
        (progress / .78f).coerceIn(0f, 1f) * (1f - dismiss.coerceIn(0f, 1f))

    fun progressAt(elapsedMs: Float, durationMs: Long): Float {
        if (durationMs <= 0L || elapsedMs >= durationMs) return 1f
        val open = durationMs != CloseDurationMs
        return (Scale203.travel(elapsedMs / 1000f, open) /
            (if (open) openEnd else closeEnd)).coerceIn(0f, 1f)
    }
}
