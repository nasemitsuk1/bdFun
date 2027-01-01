package com.aritxonly.bdfun

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.MutableState
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer

/** 一镜到底首帧期间暂停详情重组，原生 View 完成转场后再恢复。 */
internal fun VideoActivity.installOneTakeTransitionClock(
    transitionReady: MutableState<Boolean>,
): OneTakeFrameClock? {
    if (!oneTakeRunning) return null
    val content = findViewById<android.view.ViewGroup>(android.R.id.content)
    val dispatcher = AndroidUiDispatcher.CurrentThread
    val clock = OneTakeFrameClock(checkNotNull(dispatcher[MonotonicFrameClock]))
    content.compositionContext = content.createLifecycleAwareWindowRecomposer(dispatcher + clock, lifecycle)
    if (!transitionReady.value) {
        clock.pause()
        afterOneTake {
            // 先把解除裁剪的完整末帧交给窗口，再统一唤醒积压的状态与播放器。
            // 在同一个帧回调里设置 ready，避免先重组一次半成品又立刻重组整个详情。
            content.postOnAnimation {
                if (!isFinishing && !isDestroyed && !returningToAnchor) {
                    transitionReady.value = true
                    clock.resume()
                }
            }
        }
    }
    return clock
}
