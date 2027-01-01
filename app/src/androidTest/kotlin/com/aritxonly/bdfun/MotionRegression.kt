package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import com.aritxonly.bdfun.presentation.common.PageClickSpec
import com.aritxonly.bdfun.presentation.pgc.BangumiBanner
import com.aritxonly.bdfun.presentation.pgc.BangumiBannerItem
import com.aritxonly.bdfun.ui.*
import kotlinx.coroutines.launch

internal fun Instrumentation.verifyMotion() {
    val result = runCatching {
        val activity = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        val width = activity.window.decorView.width.toFloat()
        val height = activity.window.decorView.height.toFloat()
        val list = LazyListState()
        val comments = LazyListState()
        lateinit var pager: PagerState
        lateinit var switch: (Int) -> Unit
        lateinit var motion: ThreadMotion
        var visible by mutableStateOf(true)
        val input = object : NavigationEventInput() {
            fun event(x: Float) = NavigationEvent(swipeEdge = NavigationEvent.EDGE_RIGHT,
                touchX = width - 5f - x, touchY = 500f, progress = .98f)
            fun begin() = dispatchOnBackStarted(event(0f))
            fun move(f: Float) = dispatchOnBackProgressed(event(width * f))
            fun cancel() = dispatchOnBackCancelled()
            fun finishBack() = dispatchOnBackCompleted()
        }
        fun swipe(x: Float, y: Float, dx: Float, dy: Float) {
            val start = SystemClock.uptimeMillis()
            for (i in 0..10) {
                val action = when (i) { 0 -> 0; 10 -> 1; else -> 2 }
                val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action,
                    width * (x + dx * i / 10), height * (y + dy * i / 10), 0)
                event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
                check(uiAutomation.injectInputEvent(event, false))
                event.recycle()
                SystemClock.sleep(12)
            }
        }
        val files = (0..5).map { java.io.File(targetContext.cacheDir, "motion-card-$it.png") }
        try {
            val cards = files.mapIndexed { i, file ->
                val bitmap = android.graphics.Bitmap.createBitmap(32, 18, android.graphics.Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(if (i == 0) 0xffff0000.toInt() else 0xff0000ff.toInt())
                file.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
                bitmap.recycle()
                BangumiBannerItem(file.toURI().toString(), "卡片 $i", "切换", i.toLong())
            }
            runOnMainSync {
                activity.navigationEventDispatcher.addInput(input)
                activity.setContent {
                    BdFunTheme(AppGraph.settings, false) {
                        val scope = rememberCoroutineScope()
                        pager = rememberPagerState { 2 }
                        switch = { scope.launch { pager.animateScrollToPage(it, animationSpec = PageClickSpec) } }
                        Column {
                            BangumiBanner(cards, false) {}
                            CompositionLocalProvider(LocalVideoDetailListState provides list) {
                                Box(Modifier.fillMaxSize()) {
                                    VideoDetailPager(VideoDetailPaneState(false, false, false,
                                        resolveVideoPaneLayout(412f, 900f, 412), 0.dp, 0.dp, true),
                                        pager, remember { object : NestedScrollConnection {} }, {},
                                        { items(60) { Spacer(Modifier.height(80.dp)) } },
                                        { LazyColumn(Modifier.fillMaxSize(), state = comments) {
                                            items(60) { Spacer(Modifier.height(80.dp)) }
                                        } })
                                }
                            }
                        }
                        motion = rememberCommentThreadProgress(visible, true)
                        FingerBackHandler(true, motion::preview, motion::release) { motion.release(); visible = false }
                    }
                }
            }
            SystemClock.sleep(2300)
            fun center(): Int {
                val frame = checkNotNull(uiAutomation.takeScreenshot())
                return frame.getPixel(frame.width / 2, frame.height / 20).also { frame.recycle() }
            }
            val first = center()
            swipe(.75f, .125f, -.5f, 0f)
            SystemClock.sleep(800)
            val next = center()
            swipe(.25f, .125f, .5f, 0f)
            SystemClock.sleep(800)
            val prev = center()
            val colors = listOf(first, next, prev).map { it.toUInt().toString(16) }
            check(android.graphics.Color.red(first) > 200 && android.graphics.Color.blue(next) > 200 && prev == first) { "banner $colors" }
            runOnMainSync { input.begin(); input.move(.1f) }
            SystemClock.sleep(80)
            val captured = motion.value
            check(kotlin.math.abs(captured - .9f) < .001f) { "preview $captured" }
            runOnMainSync { input.move(.5f); input.cancel() }
            SystemClock.sleep(500)
            check(visible && motion.value == 1f) { "cancel ${motion.value}" }
            runOnMainSync { input.begin(); input.move(.4f); input.finishBack() }
            SystemClock.sleep(500)
            check(!visible && motion.value == 0f) { "commit ${motion.value}" }
            val offsets = mutableListOf<Int>()
            swipe(.86f, .72f, -.72f, 0f)
            SystemClock.sleep(850)
            check(pager.settledPage == 1) { "initial horizontal ${pager.currentPage} ${pager.currentPageOffsetFraction}" }
            swipe(.14f, .72f, .72f, 0f)
            SystemClock.sleep(850)
            check(pager.settledPage == 0) { "initial reverse" }
            for (page in listOf(1, 0)) {
                runOnMainSync { switch(page) }
                SystemClock.sleep(160)
                check(pager.isScrollInProgress) { "late $page" }
                swipe(.67f, .84f, .012f, -.29f)
                SystemClock.sleep(620)
                val state = if (page == 1) comments else list
                offsets += state.firstVisibleItemIndex
                check(pager.settledPage == page && state.firstVisibleItemIndex > 0) { "vertical $page $offsets" }
            }
            // 等刚刚的纵向高速 fling 完成，避免首个触摸用于中止纵向惯性。
            repeat(40) { if (list.isScrollInProgress || pager.isScrollInProgress) SystemClock.sleep(50) }
            check(!list.isScrollInProgress && !pager.isScrollInProgress) {
                "vertical fling=${list.isScrollInProgress}, horizontal settling=${pager.isScrollInProgress}"
            }
            swipe(.86f, .72f, -.72f, 0f)
            SystemClock.sleep(900)
            check(pager.settledPage == 1 && !pager.isScrollInProgress && pager.currentPageOffsetFraction == 0f) {
                "horizontal ${pager.currentPage} ${pager.currentPageOffsetFraction}"
            }
            val before = list.firstVisibleItemIndex
            swipe(.18f, .72f, .59f, 0f)
            SystemClock.sleep(42)
            check(pager.isScrollInProgress) { "no settling phase ${pager.currentPageOffsetFraction}" }
            swipe(.4f, .51f, .006f, .29f)
            SystemClock.sleep(800)
            check(pager.settledPage == 0 && pager.currentPageOffsetFraction == 0f &&
                list.firstVisibleItemIndex < before) {
                "settling ${pager.currentPage} ${pager.currentPageOffsetFraction}, list $before -> ${list.firstVisibleItemIndex}"
            }
            "banner=$colors preview=$captured cancel+commit OK vertical=$offsets horizontal=1 down=$before->${list.firstVisibleItemIndex}"
        } finally {
            runOnMainSync { activity.navigationEventDispatcher.removeInput(input); activity.finish() }
            files.forEach { it.delete() }
        }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}
