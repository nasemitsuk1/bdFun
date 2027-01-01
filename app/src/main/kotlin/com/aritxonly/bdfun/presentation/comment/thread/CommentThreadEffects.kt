package com.aritxonly.bdfun.ui

import androidx.compose.runtime.*
import com.aritxonly.bdfun.core.model.comment.CommentItem
import kotlinx.coroutines.flow.first

@Composable
internal fun CommentThreadEffects(
    runtime: CommentThreadRuntime, input: CommentThreadInput, viewport: CommentThreadViewport,
    allReplies: List<CommentItem>, latestLocalRpid: Long, localRevision: Long, navigation: CommentThreadNavigation,
) {
    val listState = runtime.listState
    val comment = input.comment
    val commentOid = input.commentOid
    val commentType = input.commentType
    val end = input.end
    val loading = input.loading
    val loadFailed = input.loadFailed
    val focusRpid = viewport.focusRpid
    LaunchedEffect(runtime.controller, listState, commentOid, commentType, comment.rpid, allReplies.size, end, loading) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, count) ->
            if (!end && !loading && allReplies.isNotEmpty() && last >= count - 1) {
                navigation.onLoadMore()
            }
        }
    }

    // 消息页定位到楼中楼：回复列表里找到这条就直接滚过去。
    LaunchedEffect(input.visible, runtime.controller, comment.rpid, focusRpid, allReplies.size, loading, end, loadFailed) {
        if (!input.visible) {
            runtime.transient.consumedFocusRpid = 0L
            return@LaunchedEffect
        }
        if (focusRpid <= 0L || runtime.transient.consumedFocusRpid == focusRpid) return@LaunchedEffect
        val index = allReplies.indexOfFirst { it.rpid == focusRpid }
        if (index >= 0) {
            runtime.transient.consumedFocusRpid = focusRpid
            // 闪灰放在 finally：滚动期间 allReplies/loading 变化会让这个 effect 重启，
            // 先把“已消费”写掉再滚，闪灰必须无条件执行，否则就会出现偶发不闪。
            try {
                // 前面有「原评论」和「共 N 条评论」两个 item。
                runCatching { listState.animateScrollToItem(threadListKeys(allReplies).indexOf(focusRpid)) }
                    .getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it }
            } finally {
                runtime.flash(focusRpid)
            }
        } else if (!end && !loading) {
            navigation.onLoadMore()
        } else if (end && !loading) {
            if (loadFailed && focusRpid != comment.rpid) {
                // 加载失败不消费目标：切换排序或重新加载后仍能继续定位。
                runtime.context.showToast("评论加载失败，请稍后重试")
            } else if (!loadFailed) {
                // 目标回复确实不在列表里（已删除/被折叠/被屏蔽）：闪一下根评论楼并给出提示；
                // focus 就是根评论本身时面板顶部已经是它，只闪不提示。
                runtime.transient.consumedFocusRpid = focusRpid
                runtime.flash(comment.rpid)
                if (focusRpid != comment.rpid) {
                    runtime.context.showToast("未找到该评论，可能已被删除、折叠或屏蔽")
                }
            }
        }
    }

    val currentReplies by rememberUpdatedState(allReplies)
    LaunchedEffect(runtime.controller, localRevision) {
        if (localRevision == 0L || latestLocalRpid <= 0L) return@LaunchedEffect
        val reply = snapshotFlow { currentReplies.firstOrNull { it.rpid == latestLocalRpid } }
            .first { it != null } ?: return@LaunchedEffect
        if (shouldScrollToLocalThreadReply(reply, comment.rpid)) {
            val index = threadListKeys(currentReplies).indexOf(latestLocalRpid)
            try { listState.animateScrollToItem(index) } finally { runtime.flash(latestLocalRpid) }
        } else {
            runtime.flash(latestLocalRpid)
        }
    }

    LaunchedEffect(input.visible, comment.rpid) {
        if (input.visible && focusRpid <= 0L) listState.scrollToItem(0)
    }
}
