package com.aritxonly.bdfun.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

interface OneTakeBackTarget {
    fun previewBack(progress: Float)
    fun stopPreview()
}

// 系统进度可能在手指只走了很短的距离时已经饱和。使用实际像素，分栏时按当前窗格宽度换算。
fun fingerBackProgress(start: NavigationEvent, event: NavigationEvent, width: Int): Float {
    val x = event.touchX
    val initial = start.touchX
    if (width <= 0 || !x.isFinite() || !initial.isFinite() || x < 0f || initial < 0f ||
        (initial == 0f && x == 0f && start.touchY == 0f && event.touchY == 0f)
    ) return event.progress
    val delta = when (start.swipeEdge) {
        NavigationEvent.EDGE_LEFT -> x - initial
        NavigationEvent.EDGE_RIGHT -> initial - x
        else -> return event.progress
    }
    return (delta / width).coerceIn(0f, 1f)
}

class FingerBackCallback(
    private val width: () -> Int,
    private val preview: (Float) -> Unit,
    private val cancel: () -> Unit,
    private val commit: () -> Unit,
) : NavigationEventHandler<NavigationEventInfo>(
    initialInfo = NavigationEventInfo.None, isBackEnabled = false, isForwardEnabled = false,
) {
    private var start: NavigationEvent? = null
    public override fun onBackStarted(event: NavigationEvent) { start = event }
    public override fun onBackProgressed(event: NavigationEvent) {
        val first = start ?: return
        preview(fingerBackProgress(first, event, width()))
    }
    public override fun onBackCancelled() = reset()
    public override fun onBackCompleted() {
        start = null
        commit()
    }
    fun reset() {
        if (start == null) return
        start = null
        cancel()
    }
}

@Composable
fun FingerBackHandler(
    enabled: Boolean,
    onPreview: (Float) -> Unit,
    onCancel: () -> Unit,
    onCommit: () -> Unit,
) {
    val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val view = LocalView.current
    val preview by rememberUpdatedState(onPreview)
    val cancel by rememberUpdatedState(onCancel)
    val commit by rememberUpdatedState(onCommit)
    val handler = remember(dispatcher, view) {
        FingerBackCallback({ view.rootView.width }, { preview(it) }, { cancel() }, { commit() })
    }
    SideEffect {
        if (!enabled) handler.reset()
        handler.isBackEnabled = enabled
    }
    DisposableEffect(dispatcher, handler) {
        dispatcher.addHandler(handler)
        onDispose { handler.reset(); handler.remove() }
    }
}

@Composable
fun OneTakeBackHandler(preview: Boolean = true, onBack: () -> Unit) {
    val target = LocalActivity.current as? OneTakeBackTarget
    FingerBackHandler(
        enabled = true,
        onPreview = { if (preview) target?.previewBack(it) },
        onCancel = { target?.stopPreview() },
        onCommit = { try { onBack() } finally { target?.stopPreview() } },
    )
}
