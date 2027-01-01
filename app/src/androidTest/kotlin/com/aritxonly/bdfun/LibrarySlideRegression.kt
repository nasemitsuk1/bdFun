package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.ViewTreeObserver
import android.view.MotionEvent
import android.view.InputDevice
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.widget.FrameLayout
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import kotlin.math.abs

internal fun Instrumentation.verifyLibrarySlide() {
    val result = runCatching {
        verifyRapidReturns()
        verifyScrollingDuringReturn("predictive")
        val source = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        val previous = AppGraph.settings.predictiveBackEnabled
        try {
            runOnMainSync { AppGraph.settings.predictiveBackEnabled = true }
            SystemClock.sleep(1500)
            verifyInterruptedEntrance(source)
            listOf(SettingsActivity::class.java, LibraryActivity::class.java, HistoryActivity::class.java, WatchLaterActivity::class.java, HelpActivity::class.java).joinToString { type ->
                verifySlideFrom(source, type)
            }
        } finally {
            runOnMainSync { AppGraph.settings.predictiveBackEnabled = previous; source.finish() }
        }
        listOf("entry", "normal").forEach { verifyScrollingDuringReturn(it) }
        val main = startActivitySync(Intent(targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            runOnMainSync { AppGraph.settings.predictiveBackEnabled = true }
            SystemClock.sleep(2000)
            verifySlideFrom(main, LibraryActivity::class.java)
        } finally {
            runOnMainSync { AppGraph.settings.predictiveBackEnabled = previous; main.finish() }
        }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}

private fun Instrumentation.verifyInterruptedEntrance(source: Activity) {
    // 入场尚未结束时直接返回，不能先回到完整页面再退出。
    val earlyMonitor = addMonitor(LibraryActivity::class.java.name, null, false)
    runOnMainSync { source.startActivity(Intent(source, LibraryActivity::class.java)) }
    val early = waitForMonitorWithTimeout(earlyMonitor, 5000) as BdFunActivity
    val earlyRoot = early.findViewById<FrameLayout>(android.R.id.content)
    val entryDeadline = SystemClock.uptimeMillis() + 3000
    while (SystemClock.uptimeMillis() < entryDeadline) {
        var started = false
        runOnMainSync { started = (earlyRoot.slidePageOrNull()?.translationX ?: 0f) in (earlyRoot.width * .15f)..(earlyRoot.width * .85f) }
        if (started) break
        SystemClock.sleep(2)
    }
    var earlyStart = -1f
    val earlySamples = mutableListOf<Float>()
    runOnMainSync {
        val page = earlyRoot.slidePageOrNull()
        if (page != null) {
            earlyStart = page.translationX
            val listener = object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (!early.isFinishing && !early.isDestroyed) earlySamples.add(page.translationX)
                    return true
                }
            }
            earlyRoot.viewTreeObserver.addOnPreDrawListener(listener)
        }
        early.onBackPressedDispatcher.onBackPressed()
    }
    val earlyDeadline = SystemClock.uptimeMillis() + 3000
    while (!early.isFinishing && SystemClock.uptimeMillis() < earlyDeadline) SystemClock.sleep(5)
    check(early.isFinishing) { "entry interruption did not finish" }
    check(earlyRoot.width > 0 && earlyStart in (earlyRoot.width * .15f)..(earlyRoot.width * .85f)) {
        "entry interruption missed the middle of entrance animation: $earlyStart"
    }
    check(earlySamples.none { it + 3f < earlyStart }) {
        "entry interruption jumped backwards: start=$earlyStart samples=$earlySamples"
    }
    SystemClock.sleep(1100)
}
private fun Instrumentation.verifySlideFrom(source: Activity, type: Class<out BdFunActivity>): String {
    val monitor = addMonitor(type.name, null, false)
    runOnMainSync {
        source.startActivity(Intent(source, type))
    }
    val target = waitForMonitorWithTimeout(monitor, 5000) as BdFunActivity
    SystemClock.sleep(1600)
    val root = target.findViewById<FrameLayout>(android.R.id.content)
    val page = requireNotNull(root.slidePageOrNull())
    val origin = requireNotNull(source.findViewById<FrameLayout>(android.R.id.content).slidePageOrNull())
    val input = object : NavigationEventInput() {
        fun event(x: Float) = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT,
            touchX = x, touchY = 500f, progress = .98f)
        fun swipe() {
            dispatchOnBackStarted(event(5f))
            dispatchOnBackProgressed(event(5f + root.width * .1f))
        }
        fun dispatchStartForTest() {
            dispatchOnBackStarted(event(5f))
            dispatchOnBackProgressed(event(5f))
        }
        fun cancel() = dispatchOnBackCancelled()
        fun commit() = dispatchOnBackCompleted()
    }
    runOnMainSync { target.navigationEventDispatcher.addInput(input); input.swipe() }
    waitForIdleSync()
    val distance = abs(page.translationX) / root.width
    check(page.clipToOutline && root.getChildAt(0).alpha in 0.44f..0.46f && abs(origin.translationX) > 1f) { "corner/dim ${type.name}" }
    runOnMainSync { input.cancel() }
    SystemClock.sleep(40)
    var beforeGrab = 0f
    var afterGrab = 0f
    runOnMainSync {
        beforeGrab = page.translationX
        input.dispatchStartForTest()
        afterGrab = page.translationX
    }
    check(beforeGrab > 1f && abs(afterGrab - beforeGrab) <= 3f) {
        "re-grab jumped ${type.name}: before=$beforeGrab after=$afterGrab"
    }
    runOnMainSync { input.cancel() }
    SystemClock.sleep(950)
    check(abs(distance - .1f) < .002f && abs(page.translationX) < 1f && origin.translationX == 0f && !target.isFinishing) {
        "${type.name} distance=$distance cancel=${page.translationX}"
    }
    val handoffSamples = mutableListOf<Float>()
    var handoffStart = 0f
    runOnMainSync {
        input.swipe()
        handoffStart = page.translationX
        root.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!target.isFinishing && !target.isDestroyed) handoffSamples.add(page.translationX)
                return true
            }
        })
        input.commit()
        target.navigationEventDispatcher.removeInput(input)
    }
    val previousPage = requireNotNull(source.findViewById<FrameLayout>(android.R.id.content).slidePageOrNull())
    val start = SystemClock.uptimeMillis()
    while (!source.hasWindowFocus() && SystemClock.uptimeMillis() - start < 1100) SystemClock.sleep(5)
    val focus = SystemClock.uptimeMillis() - start
    val shift = previousPage.translationX
    check(source.hasWindowFocus() && abs(shift) > .1f) { "no live handoff ${type.name} focus=$focus shift=$shift" }
    SystemClock.sleep(1100)
    check(previousPage.translationX == 0f && previousPage.alpha == 1f)
    check(target.isFinishing && source.hasWindowFocus()) { "commit ${type.name}" }
    check(handoffSamples.none { it + 3f < handoffStart }) {
        "handoff jumped backwards ${type.name}: start=$handoffStart samples=$handoffSamples"
    }
    return "${type.simpleName} distance=$distance focus=$focus shift=$shift cancel+commit OK"
}

/** 真正注入系统触摸，必须在底页仍位移时观察到列表滚动。 */
private fun Instrumentation.verifyScrollingDuringReturn(mode: String) {
    checkNotNull(uiAutomation)
    val source = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
    val list = LazyListState()
    val oldPredictive = AppGraph.settings.predictiveBackEnabled
    try {
        runOnMainSync {
            AppGraph.settings.predictiveBackEnabled = true
            source.setContent {
                LazyColumn(state = list) {
                    items(100) { Text("回归条目 $it", Modifier.fillMaxWidth().height(72.dp)) }
                }
            }
        }
        waitForIdleSync()
        SystemClock.sleep(500)
        val monitor = addMonitor(LibraryActivity::class.java.name, null, false)
        runOnMainSync { source.startActivity(Intent(source, LibraryActivity::class.java)) }
        val target = waitForMonitorWithTimeout(monitor, 5000) as BdFunActivity
        removeMonitor(monitor)
        val root = target.findViewById<FrameLayout>(android.R.id.content)
        if (mode == "entry") {
            val deadline = SystemClock.uptimeMillis() + 3000
            var fraction = 0f
            while (SystemClock.uptimeMillis() < deadline) {
                runOnMainSync { fraction = (root.slidePageOrNull()?.translationX ?: 0f) / root.width }
                if (fraction in .15f.. .85f) break
                SystemClock.sleep(2)
            }
            check(fraction in .15f.. .85f) { "entry animation not observed: $fraction" }
        } else SystemClock.sleep(1600)
        if (mode == "predictive") {
            val input = object : NavigationEventInput() {
                fun event(x: Float) = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT,
                    touchX = x, touchY = 500f, progress = .98f)
                fun commit() {
                    dispatchOnBackStarted(event(5f))
                    dispatchOnBackProgressed(event(5f + root.width * .1f))
                    dispatchOnBackCompleted()
                }
            }
            runOnMainSync { target.navigationEventDispatcher.addInput(input); input.commit() }
        } else runOnMainSync { target.onBackPressedDispatcher.onBackPressed() }
        verifyLiveScroll(source, target, list, mode)
    } finally {
        runOnMainSync { AppGraph.settings.predictiveBackEnabled = oldPredictive; source.finish() }
    }
    SystemClock.sleep(1100)
}

private fun Instrumentation.verifyLiveScroll(
    source: Activity, target: Activity, list: LazyListState, mode: String,
) {
    val root = source.findViewById<FrameLayout>(android.R.id.content)
    val page = requireNotNull(root.slidePageOrNull())
    val deadline = SystemClock.uptimeMillis() + 1100
    while ((!source.hasWindowFocus() || !target.isFinishing) && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(2)
    check(source.hasWindowFocus() && target.isFinishing) { "$mode did not hand off" }
    val downTime = SystemClock.uptimeMillis()
    val x = root.width * .5f
    val y = root.height * .72f
    var scrolledWhileMoving = false
    var firstShift = Float.NaN
    var lastShift = Float.NaN
    fun inject(action: Int, pointY: Float) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, pointY, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        try { uiAutomation.injectInputEvent(event, false) } finally { event.recycle() }
    }
    inject(MotionEvent.ACTION_DOWN, y)
    for (step in 1..12) {
        inject(MotionEvent.ACTION_MOVE, y - root.height * .025f * step)
        runOnMainSync {
            val shift = page.translationX
            if (firstShift.isNaN()) firstShift = shift
            lastShift = shift
            if (abs(shift) > 1f && (list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0)) {
                scrolledWhileMoving = true
            }
        }
        SystemClock.sleep(8)
    }
    inject(MotionEvent.ACTION_UP, y - root.height * .3f)
    check(scrolledWhileMoving) { "$mode: no list scrolling during return, shift=$firstShift..$lastShift" }
    check(abs(firstShift - lastShift) > 1f) { "$mode: source translation did not advance: $firstShift..$lastShift" }
}

private fun Instrumentation.verifyRapidReturns() {
    val source = startActivitySync(Intent(targetContext, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
    try {
        SystemClock.sleep(1500)
        val root = source.findViewById<FrameLayout>(android.R.id.content)
        val page = requireNotNull(root.slidePageOrNull())
        repeat(6) { attempt ->
            val monitor = addMonitor(LibraryActivity::class.java.name, null, false)
            runOnMainSync { source.startActivity(Intent(source, LibraryActivity::class.java)) }
            val target = waitForMonitorWithTimeout(monitor, 5000) as BdFunActivity
            removeMonitor(monitor)
            SystemClock.sleep(450)
            runOnMainSync { target.onBackPressedDispatcher.onBackPressed() }
            val deadline = SystemClock.uptimeMillis() + 1600
            while (!source.hasWindowFocus() && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(2)
            check(source.hasWindowFocus() && target.isFinishing) { "rapid return $attempt did not hand off" }
            // 一获得焦点就启动下一页，不等待上一段退场动画。
        }
        SystemClock.sleep(1400)
        runOnMainSync {
            check(abs(page.translationX) < 1f && abs(page.alpha - 1f) < .001f) {
                "rapid returns left source transformed: x=${page.translationX} alpha=${page.alpha}"
            }
        }
    } finally { runOnMainSync { source.finish() } }
}
