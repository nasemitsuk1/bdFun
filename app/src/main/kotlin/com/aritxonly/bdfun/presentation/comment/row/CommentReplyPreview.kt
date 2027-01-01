package com.aritxonly.bdfun.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateBounds
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import com.aritxonly.bdfun.design.CardLevel
import com.aritxonly.bdfun.design.rememberRoundedContentCardShape
import com.aritxonly.bdfun.design.TextFoldEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.aritxonly.bdfun.design.foldDurationMs
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.comment.CommentItem
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.teakui.interaction.blockTouches
import com.aritxonly.teakui.theme.LocalTeakContentColors

@Composable
internal fun ReplyBlock(item: CommentItem, actions: CommentPreviewActions) {
    if (item.replyCount <= 0) return
    val animate = LocalSettingsBindings.current.animationsEnabled
    val height = remember(item.rpid) { mutableIntStateOf(0) }
    val travel = if (height.intValue > 0) height.intValue / LocalDensity.current.density else item.previewReplies.size * 26f
    val duration = foldDurationMs(travel, !actions.repliesCollapsed)
    val transition = updateTransition(!actions.repliesCollapsed, label = "comment-reply-preview")
    val progress = transition.animateFloat(
        transitionSpec = { if (animate) tween(duration, easing = TextFoldEasing) else snap() },
        label = "comment-reply-fold-progress",
    ) { if (it) 1f else 0f }
    // 全屏面板没有内容页的分组底色：浅色主题的 groupedBackground 是近白色，会在黑面板上糊成一块白斑。
    // 面板里改用和倍速/画质面板相同的半透明灰，和下面的输入框保持一致。
    val replyBackground = if (LocalFullscreenCommentPanel.current) {
        FullscreenCommentPanelFill
    } else {
        LocalTeakContentColors.current.groupedBackground
    }
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rememberRoundedContentCardShape(level = CardLevel.Inner))
            // 非面板入口沿用分组底色，和详情合集保持一致，避免透明叠色随父背景变化。
            .background(replyBackground)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        val allVisible = !actions.repliesCollapsed && item.replyCount <= 2 && item.previewReplies.size >= item.replyCount
        if (item.previewReplies.isNotEmpty()) {
            transition.AnimatedVisibility(
                visible = { it },
                modifier = Modifier.blockTouches(actions.repliesCollapsed),
                enter = if (animate) expandVertically(tween(duration, easing = TextFoldEasing), expandFrom = Alignment.Top) else EnterTransition.None,
                exit = if (animate) shrinkVertically(tween(duration, easing = TextFoldEasing), shrinkTowards = Alignment.Top) else ExitTransition.None,
            ) {
                Box(Modifier.onSizeChanged { height.intValue = it.height }) {
                    CommentPreviewRows(item, actions, animate, duration, bottomGap = if (allVisible) 0.dp else 8.dp)
                }
            }
        }
        CommentPreviewLinks(item.replyCount, allVisible, actions) { progress.value }
    }
}

@Composable
private fun CommentPreviewRows(
    item: CommentItem,
    actions: CommentPreviewActions,
    animate: Boolean,
    duration: Int,
    bottomGap: Dp,
) {
    val bounds = remember(animate, duration) {
        BoundsTransform { _, _ -> if (animate) tween(duration, easing = TextFoldEasing) else snap() }
    }
    LookaheadScope {
        val scope = this
        Column(
            modifier = Modifier.padding(bottom = bottomGap),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item.previewReplies.forEach { reply ->
                key(reply.rpid) {
                    val target = if (reply.root > 0) reply else reply.copy(extras = reply.extras.copy(root = item.rpid))
                    Box(Modifier.animateBounds(lookaheadScope = scope, boundsTransform = bounds)) {
                        CommentPreviewRow(target, actions)
                    }
                }
            }
        }
    }
}
