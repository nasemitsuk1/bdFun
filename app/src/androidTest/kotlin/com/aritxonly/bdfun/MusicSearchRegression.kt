package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoMusic
import com.aritxonly.bdfun.core.model.video.VideoTag
import com.aritxonly.bdfun.ui.rememberVideoDetailTailSlots
import com.aritxonly.bdfun.ui.videoDetailTail
import com.aritxonly.bdfun.ui.VideoTailContent

/** 使用无 ID 歌曲验证原生音乐入口。 */
internal fun Instrumentation.verifyMusicSearch() {
    val result = runCatching {
        val activity = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        try {
            val song = VideoMusic(id = "", title = "Once Upon a Time", actor = "Max Oazo, Moonessa", jumpUrl = "https://example.invalid/music")
            runOnMainSync {
                activity.setContent {
                    BdFunTheme(AppGraph.settings, false) {
                        val slots = rememberVideoDetailTailSlots()
                        LazyColumn(modifier = Modifier.statusBarsPadding()) {
                            videoDetailTail(detail = null, metaReady = true, currentCid = 0, error = null,
                                tailContent = VideoTailContent(emptyList(), listOf(song)),
                                textColor = Color.Black, onPage = {}, onRelated = {}, slots = slots,
                                maxSheetHeight = 400.dp)
                        }
                    }
                }
            }
            awaitMusicSearchNode("Once Upon a Time")
            waitForIdleSync()
            SystemClock.sleep(500)
            val screenshot = checkNotNull(uiAutomation.takeScreenshot())
            try {
                checkNotNull(targetContext.getExternalFilesDir(null)).resolve("music-capsule.png")
                    .outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally { screenshot.recycle() }
            val nativeMonitor = addMonitor(VideoMusicActivity::class.java.name, null, false)
            try {
                clickMusicSearchNode("Once Upon a Time")
                val opened = checkNotNull(waitForMonitorWithTimeout(nativeMonitor, 5000)) { "未打开原生音乐详情" }
                try {
                    check(opened is VideoMusicActivity)
                    check(opened.intent.getStringExtra("music_id").isNullOrEmpty())
                    check(opened.intent.getStringExtra("title") == song.title)
                    val deadline = SystemClock.uptimeMillis() + 5000
                    while (!opened.hasWindowFocus() && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(20)
                    check(opened.hasWindowFocus()) { "音乐详情窗口没有获得焦点" }
                    awaitMusicSearchNode("音乐详情")
                    val titleNode = awaitMusicSearchNode(song.title)
                    check(titleNode.isLongClickable || titleNode.parent?.isLongClickable == true) { "歌名缺少长按复制操作" }
                    check(findMusicSearchNode(uiAutomation.rootInActiveWindow, "复制歌名") == null)
                    waitForIdleSync()
                    SystemClock.sleep(500)
                    val detailShot = checkNotNull(uiAutomation.takeScreenshot())
                    try {
                        checkNotNull(targetContext.getExternalFilesDir(null)).resolve("music-detail.png")
                            .outputStream().use { detailShot.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    } finally { detailShot.recycle() }
                } finally { runOnMainSync { opened.finish() } }
            } finally { removeMonitor(nativeMonitor) }
            var selectedTopic = ""
            runOnMainSync {
                activity.setContent {
                    BdFunTheme(AppGraph.settings, false) {
                        val slots = rememberVideoDetailTailSlots()
                        LazyColumn(modifier = Modifier.statusBarsPadding()) {
                            videoDetailTail(detail = null, metaReady = true, currentCid = 0, error = null,
                                tailContent = VideoTailContent(emptyList(), emptyList(),
                                    listOf(VideoTag(name = "话题甲", type = "topic"), VideoTag(name = "话题乙", type = "topic"),
                                        VideoTag(name = "普通标签", type = "tag")), { selectedTopic = it }),
                                textColor = Color.Black, onPage = {}, onRelated = {}, slots = slots,
                                maxSheetHeight = 400.dp)
                        }
                    }
                }
            }
            awaitMusicSearchNode("话题甲")
            clickMusicSearchNode("话题乙")
            check(selectedTopic == "话题乙") { "话题未沿用搜索回调: $selectedTopic" }
            check(findMusicSearchNode(uiAutomation.rootInActiveWindow, "普通标签") == null)
            "单曲打开原生详情，纯话题按类型显示并回调搜索"
        } finally { runOnMainSync { activity.finish() } }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}

private fun findMusicSearchNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
    if (node == null) return null
    if (node.text?.toString() == text || node.contentDescription?.toString() == text) return node
    for (i in 0 until node.childCount) findMusicSearchNode(node.getChild(i), text)?.let { return it }
    return null
}

private fun Instrumentation.awaitMusicSearchNode(text: String): AccessibilityNodeInfo {
    val deadline = SystemClock.uptimeMillis() + 5000
    while (SystemClock.uptimeMillis() < deadline) {
        findMusicSearchNode(uiAutomation.rootInActiveWindow, text)?.let { return it }
        SystemClock.sleep(50)
    }
    error("未找到界面元素：$text")
}

private fun Instrumentation.clickMusicSearchNode(text: String) {
    var node: AccessibilityNodeInfo? = awaitMusicSearchNode(text)
    while (node != null && !node.isClickable) node = node.parent
    check(node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) { "无法点击：$text" }
}
