package com.aritxonly.bdfun.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.navigation.TeakPagerTabs
import com.aritxonly.teakui.navigation.TeakTabIndicatorStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit

internal val VideoTabRowHeight = 54.dp
private val VideoTabLabels = listOf("简介", "评论")

@Composable
fun VideoDetailTabs(
    labels: List<String>, selected: Int, onSelect: (Int) -> Unit, itemWidth: androidx.compose.ui.unit.Dp = 80.dp,
) {
    TeakPagerTabs(
        options = labels, selected = selected, onSelect = onSelect, itemWidth = itemWidth,
        indicatorStyle = TeakTabIndicatorStyle.NeutralPill,
        flatBackgroundColor = com.aritxonly.teakui.theme.LocalTeakContentColors.current.groupedBackground,
    )
}

@Composable
fun androidx.compose.foundation.layout.BoxScope.VideoPageTabs(
    layout: VideoActivityLayout, playerBottomPx: () -> Float,
    pager: androidx.compose.foundation.pager.PagerState, onSelect: (Int) -> Unit,
    danmakuOn: Boolean, onOpenInput: () -> Unit, onToggleDanmaku: () -> Unit,
    commentCount: Long = 0L,
) {
    val pageOverlayAlpha = layout.overlayAlpha
    val paneLayout = layout.paneLayout
    val splitPanes = layout.splitPanes
    val statusBarDp = layout.statusBarTop
    val commentBadge = remember(commentCount) { videoCommentBadgeText(commentCount) }
    // 两格文案都是纯两字（「简介」/「评论」），单格略收窄同时给右上角标留出 20~24dp 余量。
    val tabItemWidth = if (splitPanes) 68.dp else 76.dp
    val pageScroll = com.aritxonly.teakui.chrome.LocalTeakPageScrollState.current
    val tabsModifier = Modifier
        .align(if (splitPanes) Alignment.TopEnd else Alignment.TopStart)
        .then(if (splitPanes) Modifier.width(paneLayout.detailsWidthDp.dp) else Modifier.fillMaxWidth())
        .graphicsLayer {
            alpha = pageOverlayAlpha
            translationY = if (splitPanes) 0f else playerBottomPx()
        }
    val tabsRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(top = if (splitPanes) statusBarDp else 0.dp)
                .height(VideoTabRowHeight)
                .padding(
                    start = if (splitPanes) 8.dp else 16.dp,
                    end = if (splitPanes) 8.dp else 16.dp,
                    top = if (splitPanes) 0.dp else 2.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val centeredTabTextStyle = LocalTextStyle.current.copy(
                lineHeight = TextUnit.Unspecified,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
                baselineShift = BaselineShift(0.12f),
            )
            Box {
                CompositionLocalProvider(LocalTextStyle provides centeredTabTextStyle) {
                    TeakPagerTabs(
                        options = VideoTabLabels,
                        selected = pager.currentPage,
                        onSelect = onSelect,
                        itemWidth = tabItemWidth,
                        indicatorStyle = TeakTabIndicatorStyle.NeutralPill,
                        flatBackgroundColor = com.aritxonly.teakui.theme.LocalTeakContentColors.current.groupedBackground,
                    )
                }
                if (commentBadge != null) {
                    val colors = MiuixTheme.colorScheme
                    val badgeColor by animateColorAsState(
                        targetValue = if (pager.currentPage == 1) colors.primary else colors.onBackgroundVariant,
                        label = "comment_badge_color",
                    )
                    Text(
                        text = commentBadge,
                        color = badgeColor,
                        maxLines = 1,
                        softWrap = false,
                        style = LocalTextStyle.current.merge(
                            TextStyle(
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                        ),
                        // 锚定在「评论」两字的右上肩，无论数字是 2 位还是 1.2w 都紧贴不飘远。
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(
                                start = tabItemWidth + tabItemWidth / 2 + 18.dp,
                                top = 6.dp,
                            ),
                    )
                }
            }
            CompositionLocalProvider(LocalTextStyle provides centeredTabTextStyle) {
                VideoDanmakuActions(splitPanes, danmakuOn, onOpenInput, onToggleDanmaku)
            }
        }
    }
    Box(tabsModifier) { tabsRow() }
}

@Composable
private fun RowScope.VideoDanmakuActions(
    compact: Boolean, danmakuOn: Boolean, onOpenInput: () -> Unit, onToggleDanmaku: () -> Unit,
) {
    Spacer(Modifier.weight(1f))
    VideoDanmakuControl(compact, danmakuOn, onOpenInput, onToggleDanmaku)
}

/**
 * 评论 Tab 右上角标文案（1~999 原样显示，千级用 k，万级用 w，去掉无意义的 `.0`）。
 */
internal fun videoCommentBadgeText(count: Long): String? {
    if (count <= 0L) return null
    return when {
        count >= 1_000_000L -> "99w+"
        count >= 100_000L -> "${count / 10_000L}w"
        count >= 9_950L -> {
            val s = String.format(Locale.US, "%.1f", count / 10_000.0).removeSuffix(".0")
            "${s}w"
        }
        count >= 1_000L -> {
            val s = String.format(Locale.US, "%.1f", count / 1_000.0).removeSuffix(".0")
            "${s}k"
        }
        else -> count.toString()
    }
}

/**
 * Tab 上的评论标签文案（保留供既有单测使用）。
 */
fun videoCommentTabLabel(count: Long): String {
    if (count <= 0L) return "评论"
    val compact = com.aritxonly.bdfun.core.common.formatCount(count)
        .replace(" ", "")
        .replace(".0万", "万")
        .replace(".0亿", "亿")
    return "评论 $compact"
}
