package com.aritxonly.bdfun

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner

// Activity 和页面业务照常停止。只有已经交接给列表的窗口，才延后拆除 Compose 节点。
internal class ReturnDisposal : LifecycleOwner, LifecycleEventObserver {
    override val lifecycle = LifecycleRegistry(this)
    private var host: View? = null
    private var destroyed = false
    private val handler = Handler(Looper.getMainLooper())
    private val finish = Runnable {
        host?.viewTreeObserver?.takeIf { it.isAlive }?.removeOnPreDrawListener(drawListener)
        host = null
        handler.removeCallbacksAndMessages(null)
        if (destroyed) lifecycle.currentState = Lifecycle.State.DESTROYED
    }

    private val drawListener: ViewTreeObserver.OnPreDrawListener = ViewTreeObserver.OnPreDrawListener {
        scheduleIdle()
        true
    }

    private fun scheduleIdle() {
        handler.removeCallbacks(finish)
        handler.postDelayed(finish, 96)
    }

    fun deferUntilIdle(list: View) {
        host = list
        list.viewTreeObserver.addOnPreDrawListener(drawListener)
        // 连续滚动或页面被覆盖也要有界回收。
        handler.postDelayed({ finish.run() }, 1200)
        scheduleIdle()
    }

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        if (event == Lifecycle.Event.ON_DESTROY) {
            destroyed = true
            source.lifecycle.removeObserver(this)
            if (host != null) return
        }
        lifecycle.handleLifecycleEvent(event)
    }
}

internal fun VideoActivity.installReturnDisposal() {
    val view = findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as? ComposeView ?: return
    val owner = ReturnDisposal()
    returnDisposal = owner
    lifecycle.addObserver(owner)
    view.setViewTreeLifecycleOwner(owner)
    view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(owner.lifecycle))
}
