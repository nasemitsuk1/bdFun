package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.teakui.icons.AppGlyph
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import com.aritxonly.bdfun.core.model.video.VideoMusicDetail
import com.aritxonly.teakui.teakPinnedTitleBarHeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp

@Composable
internal fun MusicHero(
    detail: VideoMusicDetail?, title: String, artist: String, cover: String,
    inset: Dp, onHeight: (Int) -> Unit,
    onVideos: (() -> Unit)?,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().onSizeChanged { onHeight(it.height) }
        .padding(horizontal = inset).padding(top = teakPinnedTitleBarHeight(), bottom = 56.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val side = maxWidth * .60f
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(side)
                    .clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = .15f))) {
                    if (cover.isNotBlank()) {
                        AsyncImage(rememberImageRequest(cover, size = 720), null,
                            Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        DiscFace(Modifier.fillMaxSize(), showEmptyMarker = true) {}
                        DiscCenterHole()
                    }
                }
                Column(Modifier.weight(1f).heightIn(min = side),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween) {
                    detail?.stats?.let { stats ->
                        if (stats.heat > 0) MusicHeroStat(formatCount(stats.heat), "热度值")
                        if (stats.listenPv > 0) MusicHeroStat(formatCount(stats.listenPv), "播放量")
                    }
                    if (onVideos != null) {
                        Column(Modifier.clickable(interactionSource = null, indication = null, onClick = onVideos)) {
                            val count = detail?.stats?.usedVideoCount
                            if (count != null) {
                                MusicHeroStat(formatCount(count), "稿件量", showArrow = true)
                            } else {
                                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("使用稿件", color = LocalContentColor.current, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    MusicUsageArrow(LocalContentColor.current)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(title, Modifier.padding(top = 16.dp).combinedClickable(onClick = {}, onLongClick = {
            context.copyToClipboard("音乐", title)
        }), color = LocalContentColor.current, fontSize = 24.sp, lineHeight = 28.sp,
            fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
        val byline = listOf(artist, detail?.musicPublish.orEmpty()).filter(String::isNotBlank).joinToString(" · ")
        if (byline.isNotEmpty()) Text(byline, Modifier.padding(top = 5.dp), color = LocalContentColor.current, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        MusicCredit("原唱", detail?.originArtist.orEmpty().ifBlank { artist })
        MusicCredit("专辑", detail?.album.orEmpty())
    }
}

@Composable
private fun MusicCredit(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label, Modifier.width(52.dp), color = LocalContentColor.current.copy(alpha = .78f), fontSize = 14.sp)
        Text(value, color = LocalContentColor.current, fontSize = 15.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun MusicHeroStat(value: String, label: String, showArrow: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = LocalContentColor.current, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 25.sp)
        val ink = LocalContentColor.current.copy(alpha = .76f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = ink, fontSize = 13.sp, lineHeight = 17.sp)
            if (showArrow) MusicUsageArrow(ink)
        }
    }
}

@Composable
private fun MusicUsageArrow(ink: Color) {
    Spacer(Modifier.width(3.dp))
    AppGlyph(MiuixIcons.Basic.ArrowRight, ink, size = 12.dp)
}
