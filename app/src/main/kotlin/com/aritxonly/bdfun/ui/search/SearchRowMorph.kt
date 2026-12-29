package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.aritxonly.bdfun.data.VideoItem
import com.aritxonly.teakui.navigation.TeakMorphMenuState

internal class SearchRowMorph(
    val state: TeakMorphMenuState?,
    val open: (() -> Unit)?,
    val longPress: ((Rect) -> Unit)?,
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun Modifier.searchRowClicks(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    longPress: ((Rect) -> Unit)?,
    bounds: CardBoundsHolder,
    press: FloatArray,
): Modifier = if (onLongClick == null && longPress == null) {
    clickable(interactionSource = null, indication = null, onClick = onClick)
} else {
    combinedClickable(
        interactionSource = null,
        indication = null,
        onClick = onClick,
        onLongClick = {
            if (longPress != null) {
                val point = bounds.value.topLeft + Offset(press[0], press[1])
                longPress(Rect(point, point))
            } else onLongClick?.invoke()
        },
    )
}

/** 解析这一行的形变锚点：显式接线优先，否则复用页面提供的本地菜单。 */
@Composable
internal fun rememberSearchRowMorph(
    video: VideoItem,
    state: TeakMorphMenuState?,
    open: (() -> Unit)?,
    longPress: ((Rect) -> Unit)?,
): SearchRowMorph {
    val local = LocalVideoCardMorphMenu.current
    val moreState = state ?: if (local != null) {
        remember(video.bvid) { TeakMorphMenuState() }
    } else null
    val pointState = if (local != null && state == null) {
        remember(video.bvid) { TeakMorphMenuState() }
    } else null
    val resolvedLongPress = longPress ?: if (local != null && pointState != null) {
        { rect: Rect -> local.show(video, pointState, Offset(rect.left, rect.top)) }
    } else null
    val resolvedOpen = open ?: if (local != null && moreState != null) {
        { local.show(video, moreState, null) }
    } else null
    return SearchRowMorph(moreState, resolvedOpen, resolvedLongPress)
}
