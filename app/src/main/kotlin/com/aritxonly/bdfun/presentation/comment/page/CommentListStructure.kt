package com.aritxonly.bdfun.ui

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.chrome.TeakChromeDefaults

/** 页头由实际列表项构成，评论定位与展示共同消费这一份结构。 */
internal class CommentHeaderItem(
    val key: String,
    val content: @Composable LazyItemScope.() -> Unit,
)

internal class CommentScreenHeader(val items: List<CommentHeaderItem>)

internal fun commentSectionIndex(header: CommentScreenHeader?): Int = header?.items?.size ?: 0

/** 排序行紧接页头，正常加载后评论依次排在排序行之后。 */
internal fun commentItemIndex(header: CommentScreenHeader?, position: Int): Int {
    require(position >= 0)
    return commentSectionIndex(header) + 1 + position
}

/** 发送期间可能跨过分栏断点，回包和点击评论按钮都按执行时的页头与顶栏定位。 */
@Composable
internal fun rememberCommentSectionScroll(
    list: LazyListState, header: CommentScreenHeader?, immersive: Boolean, scroll: FeedDetailScrollState?,
): suspend () -> Unit {
    val index by rememberUpdatedState(commentSectionIndex(header))
    val offset by rememberUpdatedState(with(LocalDensity.current) {
        if (immersive) -(TeakChromeDefaults.TopBarHeight - 8.dp).roundToPx() else 0
    })
    val currentScroll by rememberUpdatedState(scroll)
    return remember(list) {
        suspend {
            currentScroll?.activateComments()
            list.animateScrollToItem(index, offset)
        }
    }
}
