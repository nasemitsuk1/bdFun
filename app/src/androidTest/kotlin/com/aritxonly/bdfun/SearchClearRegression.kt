package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.SearchLanding
import com.aritxonly.bdfun.ui.SearchLandingStyle

/** 只使用内存中的历史，不修改真实搜索记录。 */
internal fun Instrumentation.verifySearchClear() {
    val result = runCatching {
        val activity = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        try {
            var history by mutableStateOf(listOf("回归示例甲", "回归示例乙", "回归示例丙"))
            runOnMainSync {
                activity.setContent {
                    BdFunTheme(AppGraph.settings, false) {
                        SearchLanding(history = history, hot = emptyList(), discovery = emptyList(),
                            query = "", suggestions = emptyList(), onPickKeyword = {},
                            onClearHistory = { history = emptyList() },
                            style = SearchLandingStyle(includeStatusBar = false, topContentPadding = 0.dp))
                    }
                }
            }
            awaitSearchClearNode("回归示例甲")
            clickSearchClearNode("清空")
            val frames = (1..5).map {
                SystemClock.sleep(55)
                checkNotNull(uiAutomation.takeScreenshot())
            }
            SystemClock.sleep(1000)
            val settled = checkNotNull(uiAutomation.takeScreenshot())
            val differences = try { frames.maxOf { frameDifference(it, settled) } } finally {
                frames.forEach(Bitmap::recycle)
                settled.recycle()
            }
            check(history.isEmpty()) { "清空没有更新示例历史" }
            check(findSearchClearNode(uiAutomation.rootInActiveWindow, "回归示例甲") == null) { "记录仍然可见" }

            "示例历史已清空，动画帧相对结束帧最大变化像素=$differences"
        } finally { runOnMainSync { activity.finish() } }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}

private fun findSearchClearNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
    if (node == null) return null
    if (node.text?.toString() == text || node.contentDescription?.toString() == text) return node
    for (i in 0 until node.childCount) findSearchClearNode(node.getChild(i), text)?.let { return it }
    return null
}

private fun Instrumentation.awaitSearchClearNode(text: String): AccessibilityNodeInfo {
    val deadline = SystemClock.uptimeMillis() + 5000
    while (SystemClock.uptimeMillis() < deadline) {
        findSearchClearNode(uiAutomation.rootInActiveWindow, text)?.let { return it }
        SystemClock.sleep(50)
    }
    error("未找到界面元素：$text")
}

private fun Instrumentation.clickSearchClearNode(text: String) {
    var node: AccessibilityNodeInfo? = awaitSearchClearNode(text)
    while (node != null && !node.isClickable) node = node.parent
    check(node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) { "无法点击：$text" }
}

private fun frameDifference(a: Bitmap, b: Bitmap): Int {
    if (a.width != b.width || a.height != b.height) return 0
    var changed = 0
    for (y in 0 until a.height step 3) for (x in 0 until a.width step 3) {
        if (a.getPixel(x, y) != b.getPixel(x, y)) changed++
    }
    return changed
}
