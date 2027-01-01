package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.design.cardSurfaceShape
import com.aritxonly.bdfun.design.CardBoundary
import com.aritxonly.bdfun.design.rememberMediaCardShape
import com.aritxonly.bdfun.design.rememberCardShape
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.theme.TeakUiStyle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import com.aritxonly.bdfun.presentation.common.FullBleedRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import com.aritxonly.teakui.icons.AppGlyph
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.feature.mine.application.*
import com.aritxonly.bdfun.feature.library.application.historyProgress
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MinePreviewCard(kind: MinePreviewKind, section: MinePreviewSection, navigation: MineNavigation,
    prepareQueue: (List<com.aritxonly.bdfun.core.model.video.VideoItem>, String) -> Unit, openLikes: () -> Unit, retry: () -> Unit) {
    val openAll = when (kind) {
        MinePreviewKind.Likes -> openLikes
        MinePreviewKind.History -> navigation.onOpenHistory
        MinePreviewKind.Favorites -> navigation.onOpenLibrary
        MinePreviewKind.WatchLater -> navigation.onOpenWatchLater
    }
    val title = when (kind) {
        MinePreviewKind.Likes -> "最近点赞"
        MinePreviewKind.History -> "历史记录"
        MinePreviewKind.Favorites -> "我的收藏"
        MinePreviewKind.WatchLater -> "稍后再看"
    }

    Column(verticalArrangement = Arrangement.spacedBy(TeakUiStyle.design.itemSpacing(12.dp, 6.dp))) {
        MinePreviewHeader(title, openAll)
        val shape = rememberCardShape()
        Column(
            Modifier.fillMaxWidth().clip(cardSurfaceShape(shape))
                .background(MiuixTheme.colorScheme.surfaceContainer).padding(16.dp),
        ) {
            CardBoundary(shape, enabled = !TeakUiStyle.isClassic) {
                MinePreviewBody(kind, section, navigation, openAll, prepareQueue, retry)
            }
        }
    }
}

@Composable
internal fun MinePreviewHeader(title: String, onClick: () -> Unit) {
    val color = MiuixTheme.colorScheme.onBackgroundVariant
    Row(
        Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = if (TeakUiStyle.isClassic) 16.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), fontSize = 12.sp, color = color)
        Text("查看全部", fontSize = 12.sp, color = color)
        Spacer(Modifier.width(4.dp))
        AppGlyph(teakIcons.ChevronForward, color, size = 14.dp)
    }
}

@Composable
private fun MinePreviewBody(kind: MinePreviewKind, section: MinePreviewSection, navigation: MineNavigation,
    openAll: () -> Unit, prepareQueue: (List<com.aritxonly.bdfun.core.model.video.VideoItem>, String) -> Unit,
    retry: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val videoWidth = ((maxWidth - 12.dp).coerceAtLeast(0.dp) / 2).coerceAtMost(180.dp)
        val density = LocalDensity.current
        val textHeight = with(density) {
            VideoCardTitleLineHeightSp.sp.toDp() * 2 + 6.dp + 2.dp + maxOf(22.dp, 20.sp.toDp())
        }
        val bodyHeight = videoWidth / (16f / 9f) + textHeight + 12.dp
        // 固定的是与实际内容相同的预留高度；字体缩放和窗口宽度仍参与尺寸计算。
        Box(Modifier.fillMaxWidth().height(bodyHeight), contentAlignment = Alignment.Center) {
            when {
                !section.loaded && section.error != null -> Text("加载失败，点击重试",
                    Modifier.clickable(onClick = retry).padding(12.dp),
                    color = MiuixTheme.colorScheme.primary, fontSize = 13.sp)
                !section.loaded -> MiuixLoadingRow(verticalPadding = 0.dp)
                kind == MinePreviewKind.Favorites -> MineFolderPreviews(section, openAll, videoWidth)
                kind == MinePreviewKind.Likes && section.entries.isEmpty() -> MinePreviewMessage("暂无最近点赞的视频")
                section.entries.isEmpty() -> MinePreviewMessage(
                    if (kind == MinePreviewKind.History) "还没有观看记录" else "还没有待看视频")
                else -> MineVideoPreviews(section, kind == MinePreviewKind.History, navigation, prepareQueue, videoWidth)
            }
        }
    }
}

@Composable
private fun MineFolderPreviews(section: MinePreviewSection, openAll: () -> Unit, coverWidth: Dp) {
    if (section.folders.isEmpty()) MinePreviewMessage("还没有收藏夹")
    FullBleedRow(sidePadding = 16.dp, modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(section.folders, key = { it.id }) { folder ->
            MineFolderCard(folder.cover, folder.title, "共 ${folder.count} 个视频", coverWidth, onClick = openAll)
        }
    }
}

@Composable
internal fun MineFolderCard(cover: String, title: String, count: String, width: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.width(width).reuseMediaCardLayer().clickable(interactionSource = null, indication = null, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AsyncImage(rememberImageRequest(cover), null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(rememberMediaCardShape())
                .background(MiuixTheme.colorScheme.surfaceContainerHigh))
        val inset = Modifier.padding(start = 8.dp, end = 4.dp)
        Text(title, inset, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = VideoCardTitleStyle, color = MiuixTheme.colorScheme.onBackground)
        Text(count, inset, maxLines = 1, style = VideoCardOwnerStyle,
            color = MiuixTheme.colorScheme.onBackgroundVariant)
    }
}

@Composable
private fun MineVideoPreviews(section: MinePreviewSection, history: Boolean, navigation: MineNavigation,
    prepareQueue: (List<com.aritxonly.bdfun.core.model.video.VideoItem>, String) -> Unit, width: Dp) {
    // 卡片里的顺序就是连播顺序：点开任意一条都先把整卡塞进播放队列。
    val videos = androidx.compose.runtime.remember(section.entries, section.likes, history) {
        section.likes.takeIf { it.isNotEmpty() } ?: section.entries.map { it.mineVideo(history) }
    }
    val context = LocalContext.current
    val ownerHeight = with(LocalDensity.current) { maxOf(22.dp, 20.sp.toDp()) }
    FullBleedRow(sidePadding = 16.dp, modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(section.entries, key = { index, entry -> "${entry.bvid}-$index" }) { index, entry ->
            val video = videos.getOrNull(index) ?: entry.mineVideo(history)
            val anchor = rememberOneTakeAnchor()
            Column(Modifier.width(width).then(anchor.modifier).reuseMediaCardLayer().clickable(interactionSource = null, indication = null) {
                prepareQueue(videos, video.bvid)
                anchor.open(context, video, 12f * context.resources.displayMetrics.density) { navigation.onOpenVideo(video) }
            },
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(rememberMediaCardShape())
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)) {
                    AsyncImage(rememberImageRequest(entry.cover), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize())
                    VideoChargeBadge(video.isCharge)
                    val progress = if (history) entry.historyProgress() else null
                    if (progress != null || entry.duration > 0) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(30.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))))
                        Text(progress?.label ?: formatDuration(entry.duration), color = Color.White,
                            fontSize = 10.sp, lineHeight = 11.sp,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 7.dp))
                    }
                    progress?.fraction?.let { fraction ->
                        HistoryCoverProgress(fraction, Modifier.align(Alignment.BottomStart))
                    }
                }
                Text(entry.title, Modifier.padding(start = 8.dp, end = 4.dp), minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = VideoCardTitleStyle,
                    color = MiuixTheme.colorScheme.onBackground)
                Row(Modifier.padding(start = 8.dp, end = 4.dp, top = 2.dp).height(ownerHeight),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (entry.author.isNotBlank()) VideoOwnerBadges(video)
                    Text(entry.author.ifBlank { com.aritxonly.bdfun.core.common.formatVideoPublishTime(entry.viewedAt) }, minLines = 1, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = VideoCardOwnerStyle,
                        color = MiuixTheme.colorScheme.onBackgroundVariant)
                }
            }
        }
    }
}

@Composable
private fun MinePreviewMessage(message: String) {
    Text(message, Modifier.padding(vertical = 14.dp), fontSize = 13.sp,
        color = MiuixTheme.colorScheme.onBackgroundVariant)
}
