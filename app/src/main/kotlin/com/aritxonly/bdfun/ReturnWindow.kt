package com.aritxonly.bdfun

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager.LayoutParams
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/** 仅在确认返回、来源页可绘制时使用。先交还触摸，系统焦点可以在 finish 后恢复。 */
internal class ReturnWindow(
    private val video: VideoActivity,
    private val source: View,
    private val canPresent: () -> Boolean,
    private val finish: () -> Unit,
) : DefaultLifecycleObserver, View.OnAttachStateChangeListener {
    private val handler = Handler(Looper.getMainLooper())
    private val sizeListener = View.OnLayoutChangeListener { _, l, t, r, b, oldL, oldT, oldR, oldB ->
        if (r - l != oldR - oldL || b - t != oldB - oldT) complete()
    }
    private var pendingCommit: Runnable? = null
    private val timeout = Runnable { complete() }
    private var done = false
    var yielded = false
        private set

    private fun onCommit(action: () -> Unit) {
        val callback = Runnable {
            pendingCommit = null
            if (!done) action()
        }
        pendingCommit = callback
        source.viewTreeObserver.registerFrameCommitCallback(callback)
        handler.postDelayed(timeout, 64L)
    }

    fun awaitSource() {
        android.os.Trace.beginAsyncSection("OneTake.waitForList", hashCode())
        video.lifecycle.addObserver(this)
        source.addOnAttachStateChangeListener(this)
        source.addOnLayoutChangeListener(sizeListener)
        // 没有提交回调（窗口被遮挡、绘制取消等）时走原来的 finish 路径。
        onCommit {
            if (!canPresent() || !video.hasWindowFocus() || video.isFinishing || video.isDestroyed) {
                complete()
                return@onCommit
            }
            val window = video.window
            window.attributes = window.attributes.apply {
                alpha = 0f
                flags = flags or LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_NOT_FOCUSABLE
            }
            android.os.Trace.endAsyncSection("OneTake.waitForList", hashCode())
            android.os.Trace.beginAsyncSection("OneTake.listTail", hashCode())
            yielded = true
            handler.removeCallbacks(timeout)
            // 允许系统动画缩放；后台、旋转或动画时钟停止时仍有上限。
            handler.postDelayed(timeout, 1500L)
        }
    }

    private val idle = Runnable { complete() }
    private val drawing = ViewTreeObserver.OnDrawListener {
        handler.removeCallbacks(idle)
        handler.postDelayed(idle, 48L)
    }

    fun afterLastDraw(scrolled: Boolean) {
        if (done) return
        if (!yielded || !source.isAttachedToWindow) return complete()
        onCommit {
            if (!scrolled || !source.isShown) return@onCommit complete()
            // 手指已离开时列表可能仍在惯性滚动。只观察后续绘制，不主动请求帧。
            // 无关动画也可能持续重绘，不能无限等到列表静止。
            handler.removeCallbacks(timeout)
            source.viewTreeObserver.addOnDrawListener(drawing)
            handler.postDelayed(idle, 48L)
            handler.postDelayed(timeout, 600L)
        }
        source.invalidate()
    }

    override fun onPause(owner: LifecycleOwner) = complete()
    override fun onViewDetachedFromWindow(v: View) = complete()
    override fun onViewAttachedToWindow(v: View) = Unit

    fun complete() {
        if (done) return
        done = true
        android.os.Trace.endAsyncSection(if (yielded) "OneTake.listTail" else "OneTake.waitForList", hashCode())
        handler.removeCallbacksAndMessages(null)
        source.viewTreeObserver.takeIf { it.isAlive }?.let { tree ->
            pendingCommit?.let(tree::unregisterFrameCommitCallback)
            tree.removeOnDrawListener(drawing)
        }
        pendingCommit = null
        source.removeOnAttachStateChangeListener(this)
        source.removeOnLayoutChangeListener(sizeListener)
        video.lifecycle.removeObserver(this)
        finish()
    }
}
