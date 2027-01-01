package com.aritxonly.bdfun

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.PausableMonotonicFrameClock

/**
 * 详情页与转场都在主线程。暂停时可能已有一帧排进 Choreographer，
 * 因此交付前再检查一次，避免返回首帧既重组整页又创建硬件层。
 */
internal class OneTakeFrameClock(source: MonotonicFrameClock) : MonotonicFrameClock {
    private val clock = PausableMonotonicFrameClock(source)

    fun pause() = clock.pause()
    fun resume() = clock.resume()

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
        while (true) {
            val delivered = clock.withFrameNanos { nanos ->
                if (clock.isPaused) null else Result.success(onFrame(nanos))
            }
            if (delivered != null) return delivered.getOrThrow()
        }
    }
}
