package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.*
import com.aritxonly.teakui.chrome.LocalTeakPageScrollState
import com.aritxonly.teakui.chrome.TeakPageScrollState
import kotlinx.coroutines.launch

private class PaneFixture {
    var width by mutableStateOf(768.dp)
    var direction by mutableStateOf(LayoutDirection.Ltr)
    val page = TeakPageScrollState()
    lateinit var chrome: PageChromePresentationState
    lateinit var comments: LazyListState
    lateinit var scroll: FeedDetailScrollState
    lateinit var onSent: () -> Unit
    var list = Rect.Zero
    var composer = Rect.Zero
    var thread = Rect.Zero
    var articleOffset = 0

    fun checkAlignment() {
        check(list.width > 0 && list == thread && list.left == composer.left && list.right == composer.right) {
            "direction=$direction list=$list thread=$thread composer=$composer"
        }
    }
}

@Composable
private fun PaneFixture.Render() {
    val panes = feedDetailPanes(width, 8.dp, 24.dp, 23.dp)
    val state = rememberFeedDetailScrollState(rememberLazyListState(), panes.split)
    val density = LocalDensity.current
    val bus = LocalPageChromeState.current
    SideEffect {
        chrome = bus
        scroll = state
        articleOffset = with(density) { 300.dp.roundToPx() }
    }
    CompositionLocalProvider(LocalLayoutDirection provides direction, LocalTeakPageScrollState provides page) {
        BoxWithConstraints(Modifier.requiredWidth(width).height(480.dp)) {
            FeedDetailPaneLayout(panes, state, article = {
                LazyColumn(state = state.article, modifier = Modifier.fillMaxSize()) {
                    item { Box(Modifier.height(1400.dp)) }
                }
            }) { Comments(panes) }
            Box(commentOverlay(panes).fillMaxWidth().height(24.dp).onGloballyPositioned { composer = it.boundsInRoot() })
            if (panes.split) {
                val rect = rememberCommentThreadPanelRect(
                    ThreadSheetLayout(1f, 0f, panes.top, panes.commentWidth, false, 0.dp, paneEnd = panes.end),
                    constraints.maxWidth, constraints.maxHeight,
                )
                Box(Modifier.offset { IntOffset(rect.x, rect.y) }
                    .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
                    .onGloballyPositioned { thread = it.boundsInRoot() })
            }
        }
    }
}

@Composable
private fun PaneFixture.Comments(panes: FeedDetailPanes) {
    val state = rememberLazyListState()
    val detail = LocalFeedDetailScrollState.current
    TrackFeedDetailScroll(detail, state, trackBackProgress = true, scrollTop = true)
    val header = if (panes.split) null else CommentScreenHeader(listOf("title", "post", "extra").map {
        CommentHeaderItem(it) { Box(Modifier.height(128.dp)) }
    })
    val scrollToSection = rememberCommentSectionScroll(state, header, !panes.split, detail)
    val scope = rememberCoroutineScope()
    SideEffect {
        comments = state
        onSent = { scope.launch { scrollToSection() } }
    }
    LazyColumn(Modifier.fillMaxSize().onGloballyPositioned { list = it.boundsInRoot() }, state = state) {
        header?.items?.forEach { item(key = it.key, content = it.content) }
        item(key = "sort") { Box(Modifier.height(48.dp)) }
        items(50, key = { it }) { Box(Modifier.height(72.dp)) }
    }
}

/** 使用真实列表和回包时的滚动动作，不发送网络评论。 */
internal fun Instrumentation.verifyFeedDetailPanes() {
    var activity: SettingsActivity? = null
    val result = runCatching {
        val target = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        activity = target
        val fixture = PaneFixture()
        fun settle(ms: Long = 300) { waitForIdleSync(); SystemClock.sleep(ms); waitForIdleSync() }
        runOnMainSync { target.setContent { PageChromeScope { fixture.Render() } } }
        settle(650)
        with(fixture) {
            checkAlignment()
            val initial = comments
            val sentFromWide = onSent
            runOnMainSync {
                direction = LayoutDirection.Rtl
                scroll.activateArticle()
                scroll.article.requestScrollToItem(0, articleOffset)
                comments.requestScrollToItem(10)
            }
            settle()
            checkAlignment()
            check(page.scrollableState === scroll.article && page.backRevealed && chrome.scrolled)
            runOnMainSync { checkNotNull(chrome.action).invoke() }
            settle(900)
            check(scroll.article.firstVisibleItemScrollOffset == 0 && comments.firstVisibleItemIndex == 10)
            runOnMainSync { width = 767.dp }
            settle()
            check(comments === initial && page.scrollableState === comments && page.backRevealed)
            check(comments.layoutInfo.visibleItemsInfo.first().key == 9)
            val sentFromCompact = onSent
            runOnMainSync { sentFromWide() }
            settle(1000)
            check(comments.layoutInfo.visibleItemsInfo.first { it.key == "sort" }.offset > 0)
            runOnMainSync { width = 820.dp; direction = LayoutDirection.Ltr }
            settle()
            checkAlignment()
            check(comments === initial)
            runOnMainSync { scroll.activateArticle(); comments.requestScrollToItem(12) }
            settle()
            runOnMainSync { sentFromCompact() }
            settle(1000)
            check(page.scrollableState === comments && !page.backRevealed && !chrome.scrolled)
            check(comments.layoutInfo.visibleItemsInfo.first().key == "sort" && comments.firstVisibleItemScrollOffset == 0)
        }
    }
    activity?.let { runOnMainSync { it.finish() } }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK panes, RTL, scroll ownership, resize, delayed reply" },
            { it.stackTraceToString() })) })
}
