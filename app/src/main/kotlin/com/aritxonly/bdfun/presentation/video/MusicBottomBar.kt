package com.aritxonly.bdfun.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.aritxonly.bdfun.feature.video.application.VideoMusicStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoMusic
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.icons.AppGlyph

/** 与动态详情共用底栏和按钮；音乐页只提供已支持的操作。 */
@Composable
internal fun MusicBottomBar(
    song: VideoMusic,
    holder: VideoMusicStateHolder,
    comments: Boolean,
    modifier: Modifier = Modifier,
    onComment: () -> Unit,
) {
    val share = rememberSharePanel()
    val state by holder.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(state.wishError) {
        state.wishError?.let {
            context.showToast(it)
            holder.clearWishError()
        }
    }
    Box(modifier) {
        DetailActionBar {
            state.detail?.let { detail ->
                val count = detail.stats.wishCount
                DetailBarAction(
                    if (detail.wishListen) "取消想听" else "想听",
                    if (count > 0) formatCount(count.toLong()) else "想听",
                    selected = detail.wishListen, enabled = !state.updatingWish,
                    icon = { AppGlyph(teakIcons.drawables.Headphones, it, size = 20.dp) },
                ) { scope.launch { holder.toggleWish() } }
            }
            if (comments) {
                DetailBarAction("评论", "评论",
                    icon = { AppGlyph(teakIcons.Reply, it, size = 20.dp) }, onClick = onComment)
            }
            if (song.id.isNotBlank()) {
                DetailBarAction("分享", "分享", icon = { AppGlyph(teakIcons.Share, it, size = 20.dp) }) {
                    val url = "https://music.bilibili.com/h5/music-detail?music_id=${Uri.encode(song.id)}&cid=${song.cid}&aid=${song.aid}&na_close_hide=1&isMulti=1"
                    share.open(listOf(song.title, url).filter { it.isNotBlank() }.joinToString(" "))
                }
            }
        }
    }
}
