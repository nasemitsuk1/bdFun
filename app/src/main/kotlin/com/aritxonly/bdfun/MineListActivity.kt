package com.aritxonly.bdfun

import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.settings.MineSection
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.ui.*
import com.aritxonly.teakui.chrome.TrackTeakPageScroll

private class MineInitialPage(
    val revision: Long, val likes: List<VideoItem>?, val series: MinePageSnapshot<MineSeries>?,
) : Binder()

class MineListActivity : BdFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val mid = intent.getLongExtra("mid", 0L)
        val section = MineSection.entries.find { it.key == intent.getStringExtra("section") }
        val title = when (section) {
            MineSection.Likes -> "最近点赞"
            MineSection.Subscriptions -> "我的订阅"
            MineSection.Following -> "我的追番"
            else -> return finish()
        }
        val initial = intent.getBundleExtra("preview")?.getBinder("page") as? MineInitialPage
        setSessionContent {
            if (mid <= 0 || AppGraph.session.value?.mid != mid) {
                LaunchedEffect(Unit) { finish() }
                return@setSessionContent
            }
            val revision = AppGraph.session.identity.revision
            TeakActivityScaffold(settings = AppGraph.settings, onBack = { finish() },
                options = ActivityPageOptions(title = title)) {
                key(revision) {
                    MineListPage(section, title, mid, initial?.takeIf { it.revision == revision })
                }
            }
        }
    }

    companion object {
        internal fun open(context: Context, section: MineSection, mid: Long, likes: List<VideoItem>? = null,
            series: MinePageSnapshot<MineSeries>? = null) {
            // 同进程只传首屏引用。进程重建后 Binder 失效时按账号重新请求。
            val preview = MineInitialPage(AppGraph.session.identity.revision, likes, series)
            context.startActivity(Intent(context, MineListActivity::class.java)
                .putExtra("section", section.key).putExtra("mid", mid)
                .putExtra("preview", Bundle().apply { putBinder("page", preview) }))
        }
    }
}

@Composable
private fun MineListPage(section: MineSection, title: String, mid: Long, initial: MineInitialPage?) {
    val context = LocalContext.current
    val deps = AppGraph.mineDependencies
    val likes = section == MineSection.Likes
    val anime = section == MineSection.Following
    val list = rememberLazyListState()
    val statusBarTop = rememberStatusBarTop()
    TrackTeakPageScroll(list)
    RegisterScrollTop(list, section.key)
    val videos = remember { SubscriptionPages(initial?.likes?.let { MinePageSnapshot(it, 1, it.size >= 20) }) { it.bvid } }
    val series = remember { SubscriptionPages(initial?.series) { it.id } }
    val select = rememberMineSeriesClick(anime, deps) { navigateToVideo(context, it) }
    if (likes) videos.Load { page ->
        val batch = deps.recentLikes(mid, page)
        batch to (batch.size >= 20)
    } else series.Load { deps.loadSeries(mid, it, anime) }
    LazyColumn(state = list, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = statusBarTop + 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(if (likes) 4.dp else 16.dp)) {
        item("header") { SentHistoryHeader(title, showNotice = false) }
        if (likes) {
            items(videos.rows, key = { it.bvid }) { video ->
                val anchor = rememberOneTakeAnchor()
                SearchResultRow(video, modifier = anchor.modifier, onClick = {
                    deps.playbackQueue.set(videos.rows.toList(), video.bvid, title)
                    anchor.open(context, video, 12f * context.resources.displayMetrics.density) {
                        navigateToVideo(context, video)
                    }
                })
            }
            item { videos.Footer("暂无最近点赞的视频") }
        } else {
            items(series.rows, key = { it.id }) { MineSeriesRow(it, anime, select, Modifier.fillMaxWidth()) }
            item { series.Footer(if (anime) "暂无追番" else "暂无订阅的合集") }
        }
    }
}
