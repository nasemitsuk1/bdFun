package com.aritxonly.bdfun.ui

import androidx.compose.runtime.*
import com.aritxonly.bdfun.core.model.comment.CommentMention
import com.aritxonly.bdfun.feature.comment.application.commentPostTarget
import com.aritxonly.bdfun.feature.comment.application.threadReplyMessage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun CommentPageEffects(
    runtime: CommentPageRuntime, layout: CommentScreenLayout,
    header: CommentScreenHeader?, detailScroll: FeedDetailScrollState?, scrollToSection: suspend () -> Unit,
) {
    val request = runtime.request
    LaunchedEffect(runtime.actions, layout.playerFullscreen) {
        if (layout.playerFullscreen) {
            runtime.ui.replySheetVisible = false
            runtime.menu.hide()
        }
    }
    val emotes = LocalRichTextDependencies.current.emotes
    LaunchedEffect(Unit) { emotes.ensure() }
    LaunchedEffect(runtime.list) { runtime.list.reset(request.query()) }
    LaunchedEffect(runtime.list) {
        runtime.list.state.map { it.loading }.distinctUntilChanged().collect { loading ->
            if (loading) runtime.threadController?.clearLocal()
        }
    }
    CommentPaginationEffect(runtime)
    CommentSenderEffect(runtime, scrollToSection)
    if (!layout.playerFullscreen) CommentFocusEffect(runtime, header, detailScroll)
}

@Composable
private fun CommentPaginationEffect(runtime: CommentPageRuntime) {
    val state by key(runtime.list) { runtime.list.state.collectAsState() }
    val listState = runtime.listState
    // 键里不再带 items.size/end：否则每翻一页都会重启 snapshotFlow，
    // 首帧还会重复触发一次加载判断；最新页码/结束态由 shouldLoadMore 在读时判断。
    LaunchedEffect(runtime.list, listState, state.query.sortHot) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, count) ->
            if (runtime.list.shouldLoadMore(last, count)) runtime.list.loadMore()
        }
    }
}

@Composable
private fun CommentSenderEffect(
    runtime: CommentPageRuntime, scrollToSection: suspend () -> Unit,
) {
    val request = runtime.request
    val page = runtime.page
    val ui = runtime.ui
    DisposableEffect(runtime, scrollToSection) {
        if (request.commentType == 1) page.aid = request.aid
        val sender: suspend (String, String?, Boolean, Map<String, Long>) -> Boolean = sender@ { text, pictures, syncToDynamic, selectedMentions ->
            val visibleRoot = ui.replySheetTarget?.rpid?.takeIf { ui.replySheetVisible } ?: 0L
            val (root, parent) = commentPostTarget(page.replyTarget.root, page.replyTarget.parent, visibleRoot)
            val targetName = page.replyTarget.name
            val targetMid = page.replyTarget.mid
            // 回复楼里的某个人而不是楼主时，正文明确写出对象，否则服务端只会显示成回复楼主。
            val message = threadReplyMessage(text, targetName, parent, root)
            // 同时登记成真正的提及：对方能收到 @ 通知，正文里的 @ 也能点进主页。
            val replyMention = if (parent > 0L && parent != root && targetMid > 0L && !targetName.isNullOrBlank()) {
                mapOf(targetName to targetMid)
            } else {
                emptyMap()
            }
            val atNameToMid = selectedMentions.filterKeys { "@$it" in text } + replyMention
            val mentions = atNameToMid.map { (name, mid) -> CommentMention(mid, name) }
            val result = runtime.actions.post(message, root, parent, pictures, atNameToMid, syncToDynamic)
                ?: return@sender false
            currentCoroutineContext().ensureActive()
            if (!runtime.actions.isActive) return@sender false
            page.dependencies.sentHistory.record(
                "comment", text, request.bvid, request.title,
                rpid = if (request.commentType == 1) result else 0L,
                root = if (request.commentType == 1) root else 0L,
            )
            val local = runtime.localComment(message, result, root, parent, mentions, pictures)
            if (root <= 0L) {
                runtime.list.prependLocal(local)
                runtime.scope.launch {
                    scrollToSection()
                    runtime.flashComment(local.rpid)
                }
            } else {
                val attached = runtime.list.addLocalPreviewReply(root, local)
                val visibleThread = runtime.threadController?.takeIf {
                    ui.replySheetVisible && ui.replySheetTarget?.rpid == root && it.isActive
                }
                if (visibleThread != null) visibleThread.addLocal(local)
                else if (attached) runtime.flashComment(local.rpid)
            }
            runtime.context.showToast("回复成功")
            true
        }
        page.commentSender = sender
        onDispose { if (page.commentSender === sender) page.commentSender = null }
    }
}

@Composable
private fun CommentFocusEffect(
    runtime: CommentPageRuntime, header: CommentScreenHeader?, detailScroll: FeedDetailScrollState?,
) {
    val root = runtime.request.focusRootRpid
    val target = runtime.request.focusTargetRpid
    if (root <= 0L) return
    val currentHeader by rememberUpdatedState(header)
    val currentDetailScroll by rememberUpdatedState(detailScroll)
    LaunchedEffect(runtime.list, runtime.replies, root, target) {
        val key = "$root:$target"
        val ui = runtime.ui
        if (ui.consumedFocusKey == key) return@LaunchedEffect
        currentDetailScroll?.activateComments()
        val nested = target > 0L && target != root
        // 楼中楼接口自带根评论，热评列表没有这层楼也能打开，且不重复拉取第一页。
        if (nested) {
            when (runtime.openMessageThread(root, target)) {
                MessageThreadOpenResult.Opened -> {
                    ui.consumedFocusKey = key
                    return@LaunchedEffect
                }
                MessageThreadOpenResult.AlreadyOpen,
                MessageThreadOpenResult.Inactive,
                MessageThreadOpenResult.Superseded -> return@LaunchedEffect
                MessageThreadOpenResult.NotFound,
                MessageThreadOpenResult.Failed -> Unit
            }
        }
        // 旧响应缺少根评论时保留列表回退。不要让分页更新取消正在执行的定位。
        while (isActive && !ui.replySheetVisible) {
            currentCoroutineContext().ensureActive()
            if (!runtime.actions.isActive) return@LaunchedEffect
            val state = runtime.list.state.first { !it.loading && !it.loadingMore }
            if (ui.replySheetVisible) return@LaunchedEffect
            val index = state.items.indexOfFirst { it.rpid == root }
            if (index >= 0) {
                if (nested) runtime.openReplySheet(state.items[index], target)
                ui.consumedFocusKey = key
                if (!nested) {
                    try {
                        currentDetailScroll?.activateComments()
                        runtime.listState.animateScrollToItem(commentItemIndex(currentHeader, index))
                    } finally {
                        runtime.flashComment(root)
                    }
                }
                return@LaunchedEffect
            }
            if (state.end || state.error != null || state.page !in 1..4) {
                // 热评前几页里没有（自己刚发的评论通常不在热评里）：打开这条评论的详情面板定位。
                when (runtime.openMessageThread(root, target)) {
                    MessageThreadOpenResult.Opened -> {
                        ui.consumedFocusKey = key
                        return@LaunchedEffect
                    }
                    MessageThreadOpenResult.NotFound -> {
                        ui.consumedFocusKey = key
                        runtime.context.showToast("未找到该评论，可能已被删除、折叠或屏蔽")
                        return@LaunchedEffect
                    }
                    MessageThreadOpenResult.Failed -> {
                        runtime.context.showToast("评论加载失败，请稍后重试")
                        // 瞬时失败不消费焦点；等用户刷新评论后继续定位。
                        runtime.list.state.first { it.loading }
                        runtime.list.state.first { !it.loading && !it.loadingMore }
                    }
                    MessageThreadOpenResult.AlreadyOpen,
                    MessageThreadOpenResult.Inactive,
                    MessageThreadOpenResult.Superseded -> return@LaunchedEffect
                }
                continue
            }
            runtime.list.loadMore()
        }
    }
}
