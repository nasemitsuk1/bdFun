package com.aritxonly.bdfun

import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.Choreographer
import android.view.InputDevice
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.core.view.doOnPreDraw
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.aritxonly.bdfun.design.CardBoundary
import com.aritxonly.bdfun.design.CardLevel
import com.aritxonly.bdfun.design.rememberCardShape
import com.aritxonly.bdfun.presentation.common.card.rememberCardRadiusPx
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.feature.home.presentation.HomeCardLayout
import com.aritxonly.bdfun.ui.homeFeedCardShape
import com.aritxonly.bdfun.ui.OneTakeAnchor
import com.aritxonly.bdfun.ui.rememberOneTakeAnchor

// 保留真实的窗口和生命周期，用确定的内容隔离网络、账号和自动播放。
internal fun VideoActivity.showReturnTestContent() {
    setContent { Box(Modifier.fillMaxSize().background(Color(0xff214980))) }
}

private fun VideoActivity.previewForTest(progress: Float) {
    val settings = AppGraph.settings
    val previous = settings.predictiveBackEnabled
    try {
        settings.predictiveBackEnabled = true
        previewBack(progress)
    } finally {
        settings.predictiveBackEnabled = previous
    }
}

internal enum class ReturnCard(val radiusDp: Float, val homeLayout: HomeCardLayout? = null) {
    Square(0f), Explicit(17.5f), Automatic(17.5f),
    HomeTwoColumn(18f, HomeCardLayout.TwoColumn), HomeAdaptive(18f, HomeCardLayout.Adaptive),
}

/** 红色为截图，蓝色为真实卡片，右边的绿色条与列表同步移动。 */
internal fun Instrumentation.verifyReturnTail(
    predictive: Boolean, playbackBvid: String?, timingOnly: Boolean, cardMode: ReturnCard, handoff: Boolean = false,
) {
    fun main(block: () -> Unit) {
        var outcome = Result.success(Unit)
        runOnMainSync { outcome = runCatching(block) }
        outcome.getOrThrow()
    }
    val result = runCatching {
        val list = androidx.compose.foundation.lazy.LazyListState()
        val source = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        val tint = mutableStateOf(Color.Red)
        lateinit var anchor: OneTakeAnchor
        var radiusPx: () -> Float = { 0f }
        main {
            // 默认使用测试内容，仅显式指定稿件时才验证实际播放。
            source.setContent {
                BdFunTheme(AppGraph.settings, false) {
                    LazyColumn(Modifier.fillMaxSize().background(Color.White), state = list) {
                        item { Spacer(Modifier.height(320.dp)) }
                        item {
                            Row(Modifier.fillMaxWidth().height(120.dp)) {
                                anchor = rememberOneTakeAnchor()
                                val card = anchor.modifier.weight(3f).fillMaxHeight()
                                when (cardMode) {
                                    ReturnCard.Square -> Box(card.background(tint.value))
                                    ReturnCard.Explicit, ReturnCard.HomeTwoColumn, ReturnCard.HomeAdaptive -> {
                                        val shape = cardMode.homeLayout?.let { homeFeedCardShape(it) }
                                            ?: rememberCardShape(CardLevel.Inner)
                                        radiusPx = rememberCardRadiusPx(anchor, shape)
                                        Box(card.clip(shape).background(tint.value))
                                    }
                                    ReturnCard.Automatic -> CardBoundary(rememberCardShape()) {
                                        val shape = rememberCardShape()
                                        radiusPx = rememberCardRadiusPx(anchor, shape)
                                        Box(card.clip(shape).background(tint.value))
                                    }
                                }
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color.Green))
                            }
                        }
                        items(16) { Spacer(Modifier.height(100.dp)) }
                    }
                }
            }
        }
        SystemClock.sleep(2600)
        fun runCycle(checkHandoff: Boolean = false): String {
            val monitor = addMonitor(VideoActivity::class.java.name, null, false)
            var initial = 0
            main {
                val bounds = checkNotNull(anchor.screenRect())
                initial = bounds.centerY()
                val snapshot = com.aritxonly.bdfun.core.model.video.VideoItem(
                    bvid = playbackBvid ?: "BV0000000000", aid = 0L, title = "转场测试",
                    cover = "", ownerName = "", ownerFace = "", ownerMid = 0L,
                    play = 0L, danmaku = 0L, duration = 0, pubdate = 0L,
                )
                val radius = radiusPx()
                check(kotlin.math.abs(radius / source.resources.displayMetrics.density - cardMode.radiusDp) < .01f)
                anchor.open(source, snapshot, radius, android.graphics.Color.WHITE) {
                    error("未走一镜到底入口")
                }
            }
            val video = waitForMonitorWithTimeout(monitor, 5000) as VideoActivity
            SystemClock.sleep(if (playbackBvid == null) 2300 else 5500)
            main {
                check(video.hasWindowFocus() && !video.oneTakeRunning)
                tint.value = Color.Blue
                if (playbackBvid != null) {
                    val parent = video.findViewById<android.view.ViewGroup>(android.R.id.content)
                    val page = parent.getChildAt(0)
                    val settings = AppGraph.settings
                    val previous = settings.predictiveBackEnabled
                    val input = object : NavigationEventInput() {
                        fun event(distance: Float) = NavigationEvent(
                            swipeEdge = NavigationEvent.EDGE_LEFT, touchY = 400f, progress = .98f,
                            touchX = 4f + distance * parent.width,
                        )
                        fun start() = dispatchOnBackStarted(event(0f))
                        fun drag(fraction: Float) = dispatchOnBackProgressed(event(fraction))
                        fun cancel() = dispatchOnBackCancelled()
                    }
                    video.navigationEventDispatcher.addInput(input)
                    try {
                        settings.predictiveBackEnabled = true
                        input.start()
                        input.drag(.1f)
                        val near = page.scaleX
                        input.drag(.2f)
                        val far = page.scaleX
                        input.drag(.1f)
                        check(far < near && near < 1f && kotlin.math.abs(page.scaleX - near) < .001f) {
                            "preview scales $near $far ${page.scaleX}"
                        }
                        input.drag(.5f)
                    } finally {
                        input.cancel()
                        video.navigationEventDispatcher.removeInput(input)
                        settings.predictiveBackEnabled = previous
                    }
                }
                video.previewForTest(.5f)
                check(video.oneTakeRunning)
            }
            if (playbackBvid != null) {
                // 固定预览进度，录屏检查播放器 Surface 是否持续呈现新帧。
                SystemClock.sleep(2400)
            }
            main { video.stopPreview() }
            SystemClock.sleep(if (playbackBvid == null) 600 else 1500)
            if (checkHandoff) {
                if (predictive) {
                    main { video.previewForTest(.6f) }
                    SystemClock.sleep(280)
                }
                return verifyHandoff(source, video, anchor, initial, playbackBvid != null, ::main)
            }
            val ui = uiAutomation
            val focused = CountDownLatch(1)
            val inputReady = CountDownLatch(1)
            val focusTime = java.util.concurrent.atomic.AtomicLong(-1)
            val frames = ArrayList<Long>()
            val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener {
                if (it) { focusTime.set(SystemClock.uptimeMillis()); focused.countDown(); inputReady.countDown() }
            }
            val videoFocusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener {
                if (!it && !XiaomiTransition.legacyReturn) inputReady.countDown()
            }
            if (predictive) {
                main { video.previewForTest(.6f) }
                SystemClock.sleep(280)
            }
            val start = SystemClock.uptimeMillis()
            fun elapsed() = SystemClock.uptimeMillis() - start
            main {
                source.window.decorView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
                video.window.decorView.viewTreeObserver.addOnWindowFocusChangeListener(videoFocusListener)
                val clock = Choreographer.getInstance()
                clock.postFrameCallback(object : Choreographer.FrameCallback {
                    override fun doFrame(frameTimeNanos: Long) {
                        frames.add(frameTimeNanos)
                        if (elapsed() < 560) clock.postFrameCallback(this)
                    }
                })
                check(video.oneTakeRunning == predictive)
                androidx.core.os.trace("OneTake.testReturn") {
                    if (playbackBvid == null) video.finish() else video.onBackPressedDispatcher.onBackPressed()
                }
            }
            check(inputReady.await(560, TimeUnit.MILLISECONDS)) { "输入窗口未准备好" }
            val ready = elapsed()
            val width = source.window.decorView.width
            val height = source.window.decorView.height
            val down = SystemClock.uptimeMillis()
            fun touch(action: Int, y: Float) {
                val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, width * .4f, y, 0)
                event.source = InputDevice.SOURCE_TOUCHSCREEN
                check(ui.injectInputEvent(event, false))
                event.recycle()
            }
            touch(MotionEvent.ACTION_DOWN, height * .65f)
            for (i in 1..6) {
                SystemClock.sleep(10)
                touch(MotionEvent.ACTION_MOVE, height * .65f - i * 80)
            }
            SystemClock.sleep(35)
            var moved = 0
            main { moved = checkNotNull(anchor.screenRect()).centerY() }
            val dragged = elapsed()
            // 单独测帧时避免截图阻塞 RenderThread。像素回归仍走完整的双图断言。
            val image = if (timingOnly) null else ui.takeScreenshot()
            val capture = elapsed()
            touch(MotionEvent.ACTION_UP, height * .65f - 480)
            SystemClock.sleep(650)
            check(focused.await(3, TimeUnit.SECONDS)) { "列表未恢复焦点" }
            // 系统可以在旧窗口销毁之前发送焦点事件。
            var destroyed = false
            while (!destroyed && elapsed() < 2000) {
                main { destroyed = video.isDestroyed }
                if (!destroyed) SystemClock.sleep(10)
            }
            main {
                source.window.decorView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
                video.window.decorView.viewTreeObserver.takeIf { it.isAlive }?.removeOnWindowFocusChangeListener(videoFocusListener)
                check(source.hasWindowFocus() && video.isDestroyed) { "动画结束后来源未获焦点或视频未销毁" }
            }
            val focus = focusTime.get() - start
            val gaps = frames.zipWithNext { a, b -> (b - a) / 1_000_000 }
            val timing = "inputReady=$ready focus=$focus drag=$dragged capture=$capture gaps=$gaps"
            android.util.Log.i("ReturnTailTest", timing)
            if (image == null) {
                check(dragged < 560 && initial - moved > 280) { timing }
                return "timing-only predictive=$predictive $timing"
            }
            val color = image.getPixel(image.width / 2, moved)
            fun center(x: Int, channel: (Int) -> Int): Int {
                val rows = (0 until image.height).filter {
                    val pixel = image.getPixel(x, it)
                    channel(pixel) > 220 && android.graphics.Color.blue(pixel) < 40
                }
                check(rows.isNotEmpty()) { "missing marker x=$x $timing y=$moved" }
                return (rows.first() + rows.last()) / 2
            }
            val cardY = center(image.width / 2, android.graphics.Color::red)
            val listY = center(image.width * 7 / 8, android.graphics.Color::green)
            val old = image.getPixel(image.width / 2, initial)
            image.recycle()
            val report = "predictive=$predictive $timing y=$initial->$moved centers=$cardY/$listY card=${color.toUInt().toString(16)} old=${old.toUInt().toString(16)}"
            check(kotlin.math.abs(cardY - listY) <= 8 && dragged < 560 && initial - moved > 280 && android.graphics.Color.red(color) > 220 &&
                android.graphics.Color.blue(color) < 40 && android.graphics.Color.blue(old) > 200) { report }
            val end = ui.takeScreenshot()
            main { moved = checkNotNull(anchor.screenRect()).centerY() }
            check(android.graphics.Color.red(end.getPixel(end.width / 2, moved)) < 40) { report }
            end.recycle()
            return report
        }
        try {
            val first = runCycle(handoff)
            if (timingOnly || handoff) {
                // 同一进程、同一锚点再次进入，分开记录首次和再次播放。
                main {
                    list.requestScrollToItem(0)
                    tint.value = Color.Red
                }
                SystemClock.sleep(1300)
                "first=$first\nrepeat=${runCycle(handoff)}"
            } else first
        } finally {
            main { source.finish() }
        }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}

internal fun VideoActivity.sampleOpeningFrames() {
    window.decorView.doOnPreDraw {
        val clock = Choreographer.getInstance()
        val frames = ArrayList<Long>()
        var opened = -1
        clock.postFrameCallback(object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                frames.add(frameTimeNanos)
                if (opened < 0 && !oneTakeRunning) opened = frames.lastIndex
                if (frameTimeNanos - frames.first() < 1_000_000_000L) {
                    clock.postFrameCallback(this)
                } else {
                    val gaps = frames.zipWithNext { a, b -> (b - a) / 1_000_000 }
                    val cut = if (opened < 0) gaps.size else opened
                    val after = gaps.drop(cut).maxOrNull()
                    android.util.Log.i("ReturnTailTest", "afterMax=$after open=${gaps.take(cut)}")
                }
            }
        })
    }
}


/** 观察真实窗口交接，不向生产代码注入测试钩子。 */
private fun Instrumentation.verifyHandoff(
    source: Activity, video: VideoActivity, anchor: OneTakeAnchor, initial: Int, realPlayback: Boolean,
    main: (() -> Unit) -> Unit,
): String {
    val start = SystemClock.uptimeMillis()
    fun elapsed() = SystemClock.uptimeMillis() - start
    fun log(event: String) = android.util.Log.i("ReturnHandoffTest", "$event=${elapsed()}ms")
    val committed = CountDownLatch(1)
    val focused = CountDownLatch(1)
    val inputReady = CountDownLatch(1)
    val destroyed = CountDownLatch(1)
    val lifecycle = object : android.app.Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) { if (activity === source || activity === video) log("${activity.localClassName}.resume") }
        override fun onActivityPaused(activity: Activity) { if (activity === source || activity === video) log("${activity.localClassName}.pause") }
        override fun onActivityStopped(activity: Activity) { if (activity === source || activity === video) log("${activity.localClassName}.stop") }
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) {
            if (activity === source || activity === video) log("${activity.localClassName}.destroy")
            if (activity === video) destroyed.countDown()
        }
    }
    val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener {
        if (it) { log("source.focus"); focused.countDown(); inputReady.countDown() }
    }
    val videoFocusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener {
        if (!it) { log("video.focusLost"); inputReady.countDown() }
    }
    val app = source.application
    val decor = source.window.decorView
    try {
        main {
            app.registerActivityLifecycleCallbacks(lifecycle)
            decor.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
            video.window.decorView.viewTreeObserver.addOnWindowFocusChangeListener(videoFocusListener)
            decor.viewTreeObserver.registerFrameCommitCallback {
                log("source.firstFrameCommit")
                committed.countDown()
            }
            log("return.request")
            if (realPlayback) video.onBackPressedDispatcher.onBackPressed() else video.finish()
            decor.invalidate()
        }
        check(inputReady.await(5, TimeUnit.SECONDS)) { "输入窗口未准备好" }
        check(committed.count == 0L) { "来源首帧尚未提交" }
        log("inputReady")
        val ui = uiAutomation
        val width = decor.width
        val height = decor.height
        val down = SystemClock.uptimeMillis()
        fun touch(action: Int, y: Float) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, width * .4f, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            try { check(ui.injectInputEvent(event, false)) { "触摸注入失败 action=$action" } } finally { event.recycle() }
        }
        var moved = initial
        var observed = false
        var lastY = height * .65f
        touch(MotionEvent.ACTION_DOWN, lastY)
        try {
            for (i in 1..6) {
                lastY = height * .65f - i * 80f
                touch(MotionEvent.ACTION_MOVE, lastY)
                SystemClock.sleep(12)
                main {
                    moved = checkNotNull(anchor.screenRect()).centerY()
                    if (!observed && moved != initial) {
                        observed = true
                        log("source.firstOffsetChange")
                    }
                    check(!video.isFinishing && !video.isDestroyed) {
                        "列表拖动期间视频已关闭或正在关闭: $initial->$moved"
                    }
                }
            }
        } finally {
            touch(MotionEvent.ACTION_UP, lastY)
        }
        check(observed && initial - moved > 280) { "真实触摸没有充分改变列表偏移: $initial->$moved" }
        check(focused.await(5, TimeUnit.SECONDS)) { "来源窗口没有获得焦点" }
        check(destroyed.await(5, TimeUnit.SECONDS)) { "视频没有正常销毁" }
        return "handoff offset=$initial->$moved duration=${elapsed()}ms"
    } finally {
        main {
            decor.viewTreeObserver.takeIf { it.isAlive }?.removeOnWindowFocusChangeListener(focusListener)
            video.window.decorView.viewTreeObserver.takeIf { it.isAlive }?.removeOnWindowFocusChangeListener(videoFocusListener)
            app.unregisterActivityLifecycleCallbacks(lifecycle)
            if (!video.isFinishing && !video.isDestroyed) video.finishWithoutOneTake()
        }
    }
}
