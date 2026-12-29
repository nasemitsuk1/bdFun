package com.aritxonly.bdfun

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.PausableMonotonicFrameClock
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer

/** 一镜到底首帧期间暂停详情重组，原生 View 完成转场后再恢复。 */
internal fun VideoActivity.installOneTakeTransitionClock(
    transitionReady: MutableState<Boolean>,
): PausableMonotonicFrameClock? {
    if (!oneTakeRunning) return null
    val content = findViewById<android.view.ViewGroup>(android.R.id.content)
    val dispatcher = AndroidUiDispatcher.CurrentThread
    val clock = PausableMonotonicFrameClock(checkNotNull(dispatcher[MonotonicFrameClock]))
    content.compositionContext = content.createLifecycleAwareWindowRecomposer(dispatcher + clock, lifecycle)
    if (!transitionReady.value) {
        clock.pause()
        afterOneTake {
            if (!returningToAnchor && !isFinishing && !isDestroyed) {
                clock.resume()
                content.postOnAnimation {
                    if (!isFinishing && !isDestroyed && !returningToAnchor) transitionReady.value = true
                }
            }
        }
    }
    return clock
}
