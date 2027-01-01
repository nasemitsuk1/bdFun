package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import com.aritxonly.bdfun.ui.CommentEditorScrim
import com.aritxonly.bdfun.ui.FingerBackHandler
import com.aritxonly.bdfun.ui.ThreadMotion
import com.aritxonly.bdfun.ui.rememberCommentThreadProgress
import kotlin.math.abs

/** 独立组件回归：不请求评论数据，也不改变账号或服务端状态。 */
internal fun Instrumentation.verifyCommentMotion() {
    val result = runCatching {
        val activity = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        var committed by mutableStateOf(false)
        lateinit var motion: ThreadMotion
        val input = object : NavigationEventInput() {
            fun event(fraction: Float): NavigationEvent {
                val width = activity.window.decorView.width.toFloat()
                return NavigationEvent(swipeEdge = NavigationEvent.EDGE_RIGHT,
                    touchX = width - 5f - width * fraction, touchY = 500f, progress = .98f)
            }
            fun begin() = dispatchOnBackStarted(event(0f))
            fun move(fraction: Float) = dispatchOnBackProgressed(event(fraction))
            fun cancel() = dispatchOnBackCancelled()
            fun commit() = dispatchOnBackCompleted()
        }
        try {
            runOnMainSync {
                activity.navigationEventDispatcher.addInput(input)
                activity.setContent {
                    BdFunTheme(AppGraph.settings, false) {
                        motion = rememberCommentThreadProgress(true, true)
                        FingerBackHandler(true, motion::preview, motion::release) { committed = true }
                        Box(Modifier.fillMaxSize().background(Color.White)) {
                            CommentEditorScrim(editing = true, auxiliary = true, backProgress = motion.value) {}
                        }
                    }
                }
            }
            SystemClock.sleep(600)
            fun center(): Int {
                val image = checkNotNull(uiAutomation.takeScreenshot())
                return try { image.getPixel(image.width / 2, image.height / 2) } finally { image.recycle() }
            }
            val dimmed = center()
            runOnMainSync { input.begin(); input.move(.5f) }
            SystemClock.sleep(120)
            val preview = motion.value
            val faded = center()
            check(abs(preview - .5f) < .01f) { "手势进度未传到遮罩: $preview" }
            check(android.graphics.Color.red(faded) > android.graphics.Color.red(dimmed)) {
                "遮罩未随手势淡出: $dimmed -> $faded"
            }
            runOnMainSync { input.cancel() }
            SystemClock.sleep(500)
            check(abs(motion.value - 1f) < .01f && !committed) { "取消未恢复: ${motion.value}" }
            runOnMainSync { input.begin(); input.move(.4f); input.commit() }
            SystemClock.sleep(120)
            check(committed && abs(motion.value - .6f) < .01f) { "提交未保留进度: ${motion.value}" }
            runOnMainSync { motion.reset() }
            check(abs(motion.value - 1f) < .01f) { "退场后未复位" }
            "手势进度、遮罩淡出、取消回弹和提交保留通过"
        } finally {
            runOnMainSync { activity.navigationEventDispatcher.removeInput(input); activity.finish() }
        }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}
