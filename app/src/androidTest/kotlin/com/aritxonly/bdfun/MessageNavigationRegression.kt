package com.aritxonly.bdfun

import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File

/** 游客真实宿主回归：隐藏的首页不能抢走子页的系统返回。 */
internal class MessageNavigationRegression(private val test: Instrumentation) {
    fun run() {
        var activity: Activity? = null
        var failure: Throwable? = null
        var originalPreview: Boolean? = null
        try {
            test.runOnMainSync { AppGraph.ensure(test.targetContext.applicationContext) }
            check(!AppGraph.api.isLoggedIn) { "仅允许游客测试环境" }
            test.runOnMainSync {
                originalPreview = AppGraph.settings.predictiveBackEnabled
                AppGraph.settings.predictiveBackEnabled = true
            }
            activity = test.startActivitySync(Intent(test.targetContext, MessageActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            awaitText("联系人")
            click("回复与@")
            awaitText("更多设置")
            SystemClock.sleep(900)
            snapshot("message-reply")
            checkPreview(activity as MessageActivity)
            click("@我")
            SystemClock.sleep(400)
            snapshot("message-mention")
            test.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            awaitText("联系人")
            val target = checkNotNull(activity)
            test.runOnMainSync { check(!target.isFinishing && !target.isDestroyed) { "子页返回退出了消息宿主" } }
            click("收到喜欢")
            awaitText("更多设置")
            clickTopBack()
            awaitText("联系人")
            test.runOnMainSync { check(!target.isFinishing && !target.isDestroyed) }
        } catch (error: Throwable) {
            failure = error
            if (activity != null) {
                try { snapshot("message-navigation-failure") } catch (_: Exception) { }
                try {
                    File(test.targetContext.cacheDir, "message-navigation-tree.txt").writeText(tree(test.uiAutomation.rootInActiveWindow))
                } catch (_: Exception) { }
            }
        } finally {
            test.runOnMainSync {
                originalPreview?.let { AppGraph.settings.predictiveBackEnabled = it }
                activity?.finish()
            }
        }
        test.finish(if (failure == null) Activity.RESULT_OK else Activity.RESULT_CANCELED,
            Bundle().apply { putString("stream", failure?.stackTraceToString() ?: "OK: message system/top back and tab screenshots") })
    }

    fun settingsDistance() {
        val report = runCatching {
            val activity = test.startActivitySync(Intent(test.targetContext, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
            val previous = AppGraph.settings.predictiveBackEnabled
            try {
                test.runOnMainSync { AppGraph.settings.predictiveBackEnabled = true }
                AdaptiveShellRegression(test, "device").click("外观与显示")
                SystemClock.sleep(1200)
                listOf(NavigationEvent.EDGE_LEFT, NavigationEvent.EDGE_RIGHT).map { checkPreview(activity, it) }
            } finally {
                test.runOnMainSync {
                    AppGraph.settings.predictiveBackEnabled = previous
                    activity.finish()
                }
            }
        }
        test.finish(if (report.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
            Bundle().apply { putString("stream", report.fold({ "OK $it" }, { it.stackTraceToString() })) })
    }

    private fun checkPreview(activity: androidx.activity.ComponentActivity, edge: Int = NavigationEvent.EDGE_LEFT): List<Int> {
        // graphicsLayer 平移不改变无障碍节点的布局坐标，用顶栏像素匹配可见位移。
        val before = checkNotNull(test.uiAutomation.takeScreenshot())
        val width = before.width
        val rows = before.height / 5
        fun pixels(bitmap: android.graphics.Bitmap) = IntArray(width * rows).also {
            bitmap.getPixels(it, 0, width, 0, bitmap.height / 20, width, rows)
        }
        val reference = pixels(before)
        before.recycle()
        fun offset(): Int {
            val frame = checkNotNull(test.uiAutomation.takeScreenshot())
            try {
                val current = pixels(frame)
                return (0..width / 4).minBy { dx ->
                    var error = 0L
                    for (y in 0 until rows step 7) {
                        for (x in width / 16 until width * 7 / 10 step 9) {
                            val old = android.graphics.Color.green(reference[y * width + x])
                            val now = android.graphics.Color.green(current[y * width + x + dx])
                            error += kotlin.math.abs(old - now)
                        }
                    }
                    error
                }
            } finally { frame.recycle() }
        }
        val input = object : NavigationEventInput() {
            fun event(dx: Float, progress: Float) = NavigationEvent(
                swipeEdge = edge, touchY = 520f, progress = progress,
                touchX = if (edge == NavigationEvent.EDGE_LEFT) 4f + dx else width - 4f - dx,
            )
            fun start() = dispatchOnBackStarted(event(0f, 0f))
            fun drag(dx: Float) = dispatchOnBackProgressed(event(dx, .98f))
            fun cancel() = dispatchOnBackCancelled()
        }
        val measured = mutableListOf<Int>()
        test.runOnMainSync {
            activity.navigationEventDispatcher.addInput(input)
            input.start()
        }
        try {
            for (percent in listOf(10, 20, 5)) {
                val dx = width * percent / 100f
                test.runOnMainSync { input.drag(dx) }
                SystemClock.sleep(300)
                val distance = offset()
                measured.add(distance)
                check(kotlin.math.abs(distance - dx) <= 2f) { "edge=$edge expected=$dx actual=$distance / $width" }
            }
        } finally {
            test.runOnMainSync {
                input.cancel()
                activity.navigationEventDispatcher.removeInput(input)
            }
        }
        SystemClock.sleep(950)
        val restored = offset()
        check(restored <= 2) { "取消预测性返回后页面未复位" }
        return measured
    }

    private fun awaitText(text: String): AccessibilityNodeInfo {
        val end = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < end) {
            test.waitForIdleSync()
            findText(test.uiAutomation.rootInActiveWindow, text)?.let { return it }
            SystemClock.sleep(100)
        }
        error("未找到界面元素：$text")
    }

    private fun click(text: String) {
        var node: AccessibilityNodeInfo? = awaitText(text)
        while (node != null && !node.isClickable) node = node.parent
        check(node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) { "无法点击：$text" }
        test.waitForIdleSync()
    }

    private fun clickTopBack() {
        val density = test.targetContext.resources.displayMetrics.density
        fun find(node: AccessibilityNodeInfo?, depth: Int = 0): AccessibilityNodeInfo? {
            if (node == null || depth > 12) return null
            val bounds = Rect().also { node.getBoundsInScreen(it) }
            // 既有 Canvas 返回键没有文字语义，按实际可点击节点的左上角按钮边界定位。
            if (node.isVisibleToUser && node.isClickable && bounds.width() in 1..(64 * density).toInt() &&
                bounds.centerX() < 80 * density && bounds.centerY() < 180 * density) return node
            for (index in 0 until node.childCount) find(node.getChild(index), depth + 1)?.let { return it }
            return null
        }
        val button = checkNotNull(find(test.uiAutomation.rootInActiveWindow)) { "未找到顶栏返回键" }
        check(button.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        test.waitForIdleSync()
    }

    private fun findText(node: AccessibilityNodeInfo?, text: String, depth: Int = 0): AccessibilityNodeInfo? {
        if (node == null || depth > 12) return null
        if (node.isVisibleToUser && (node.text?.contains(text) == true || node.contentDescription?.contains(text) == true)) return node
        for (index in 0 until node.childCount) findText(node.getChild(index), text, depth + 1)?.let { return it }
        return null
    }

    private fun tree(node: AccessibilityNodeInfo?, depth: Int = 0): String {
        if (node == null || depth > 12) return ""
        return "${node.text} / ${node.contentDescription} / ${node.isVisibleToUser}\n" +
            (0 until node.childCount).joinToString("") { tree(node.getChild(it), depth + 1) }
    }

    private fun snapshot(name: String) {
        val bitmap = checkNotNull(test.uiAutomation.takeScreenshot())
        File(test.targetContext.cacheDir, "$name.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
