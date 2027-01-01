package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.design.cardSurfaceShape
import com.aritxonly.bdfun.presentation.common.card.rememberCoverClip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.settings.MineSection
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.presentation.pgc.rememberBangumiOpener
import com.aritxonly.bdfun.MineListActivity
import com.aritxonly.bdfun.presentation.common.FullBleedRow
import com.aritxonly.bdfun.presentation.pgc.BangumiVipBadge
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.aritxonly.bdfun.design.CardBoundary
import com.aritxonly.bdfun.design.rememberCardShape
import com.aritxonly.teakui.theme.TeakUiStyle
import kotlinx.coroutines.CancellationException
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class MineSeries(val id: Long, val title: String, val cover: String, val note: String,
    val progress: String = "", val renewal: String = "", val vip: Boolean = false,
    val premiere: String = "", val areas: String = "", val styles: String = "")

internal class MineSeriesPages {
    val subscriptions = SubscriptionPages<MineSeries> { it.id }
    val following = SubscriptionPages<MineSeries> { it.id }
}

internal suspend fun MineDependencies.loadSeries(mid: Long, page: Int, anime: Boolean): Pair<List<MineSeries>, Boolean> {
    if (anime) {
        val (cards, more) = following(page)
        return cards.map { MineSeries(it.seasonId, it.title, it.cover, it.indexShow, it.watchProgress, it.renewalTime, it.vip,
            it.premiere, it.areas, it.styles) } to more
    }
    val (folders, more) = subscriptions(mid, page)
    return folders.map { MineSeries(it.id, it.title, it.cover, "共 ${it.count} 个视频") } to more
}

@Composable
internal fun MineSubscriptions(section: MineSection, mid: Long, dependencies: MineDependencies,
    navigation: MineNavigation, series: MineSeriesPages) {
    val anime = section == MineSection.Following
    val context = LocalContext.current
    val pages = if (anime) series.following else series.subscriptions
    val select = rememberMineSeriesClick(anime, dependencies, navigation.onOpenVideo)
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { pages.refreshIfStale() }
    pages.Load { dependencies.loadSeries(mid, it, anime) }
    Column(verticalArrangement = Arrangement.spacedBy(TeakUiStyle.design.itemSpacing(12.dp, 6.dp))) {
        MinePreviewHeader(if (anime) "我的追番" else "我的订阅") {
            MineListActivity.open(context, section, mid, series = pages.snapshot())
        }
        val shape = rememberCardShape()
        BoxWithConstraints(Modifier.fillMaxWidth().clip(cardSurfaceShape(shape))
            .background(MiuixTheme.colorScheme.surfaceContainer).padding(16.dp), contentAlignment = Alignment.Center) {
            val width = ((maxWidth - 12.dp).coerceAtLeast(0.dp) / 2).coerceAtMost(180.dp)
            val seriesWidth = (maxWidth * .79f).coerceAtMost(290.dp)
            CardBoundary(shape, enabled = !TeakUiStyle.isClassic) {
                if (pages.rows.isEmpty()) pages.Footer(if (anime) "暂无追番" else "暂无订阅的合集")
                else FullBleedRow(16.dp, Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                    items(pages.rows.take(5), key = { it.id }) { entry ->
                        if (anime) MineSeriesRow(entry, true, select, Modifier.width(seriesWidth))
                        else {
                            val anchor = rememberOneTakeAnchor()
                            MineFolderCard(entry.cover, entry.title, entry.note, width, anchor.modifier) { select(entry, anchor) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberMineSeriesClick(anime: Boolean, dependencies: MineDependencies,
    openVideo: (VideoItem) -> Unit): (MineSeries, OneTakeAnchor?) -> Unit {
    val context = LocalContext.current
    val open = rememberBangumiOpener(context)
    val scope = rememberCoroutineScope()
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var busy by remember { mutableStateOf(false) }
    return { entry, anchor ->
        if (anime) open(entry.id)
        else if (!busy) {
            busy = true
            scope.launch {
                try {
                    val first = dependencies.firstSeasonVideo(entry.id)
                    if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) return@launch
                    if (first != null) {
                        if (anchor != null) anchor.open(context, first, 12f * context.resources.displayMetrics.density) { openVideo(first) }
                        else openVideo(first)
                    }
                    else android.widget.Toast.makeText(context, "暂无可播放的视频", android.widget.Toast.LENGTH_SHORT).show()
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    android.widget.Toast.makeText(context, "合集加载失败，请重试", android.widget.Toast.LENGTH_SHORT).show()
                } finally { busy = false }
            }
        }
    }
}

@Composable
internal fun MineSeriesRow(series: MineSeries, anime: Boolean, select: (MineSeries, OneTakeAnchor?) -> Unit, modifier: Modifier = Modifier) {
    val anchor = rememberOneTakeAnchor()
    val cover = rememberCoverClip()
    val context = LocalContext.current
    Row(modifier.then(anchor.modifier).clickable(interactionSource = null, indication = null) {
        if (anime) anchor.openSeason(context, series.id, cover.radiusPx()) { select(series, null) } else select(series, anchor)
    }) {
        Box(Modifier.width(if (anime) BangumiRowCoverWidth else 142.dp).aspectRatio(if (anime) .75f else 16f / 9f)
            .then(cover.modifier).background(MiuixTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(rememberImageRequest(series.cover), null, Modifier.fillMaxSize(),
                contentScale = if (anime) ContentScale.Fit else ContentScale.Crop)
            if (series.vip) BangumiVipBadge()
        }
        val info = Modifier.weight(1f).padding(start = 10.dp)
        if (anime) {
            Column(info.heightIn(min = 126.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(series.title, style = VideoCardTitleStyle, color = MiuixTheme.colorScheme.onBackground,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val origin = listOf(series.premiere, series.areas).filter { it.isNotBlank() }.joinToString(" · ")
                    if (origin.isNotBlank()) PgcNote(origin)
                    if (series.styles.isNotBlank()) PgcNote(series.styles)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val update = listOf(series.note, series.renewal).filter { it.isNotBlank() }.joinToString(" · ")
                    if (update.isNotBlank()) PgcNote(update, maxLines = 2)
                    if (series.progress.isNotBlank()) PgcNote(series.progress)
                }
            }
        } else {
            Column(info.padding(top = 3.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(series.title, style = VideoCardTitleStyle, color = MiuixTheme.colorScheme.onBackground,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(series.note, style = VideoCardOwnerStyle, color = MiuixTheme.colorScheme.onBackgroundVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun FooterAction(label: String, onClick: () -> Unit) {
    Text(label, Modifier.clickable(interactionSource = null, indication = null, onClick = onClick).padding(16.dp),
        color = MiuixTheme.colorScheme.primary)
}

internal data class MinePageSnapshot<T>(val items: List<T>, val page: Int, val more: Boolean)

internal class SubscriptionPages<T>(initial: MinePageSnapshot<T>? = null, val id: (T) -> Any) {
    fun snapshot() = if (completed > 0) MinePageSnapshot(rows.toList(), completed, more) else null
    val rows = mutableStateListOf<T>().apply { initial?.let { addAll(it.items) } }
    private var page by mutableIntStateOf(initial?.page ?: 1)
    private var failed by mutableStateOf(false)
    private var more by mutableStateOf(initial?.more ?: true)
    private var busy by mutableStateOf(initial == null)
    private var attempt by mutableIntStateOf(0)
    private var loadedAt = 0L
    private var skippedEmptyPage = false
    fun refreshIfStale() {
        if (busy || completed == 0 || android.os.SystemClock.elapsedRealtime() - loadedAt < 30_000) return
        completed = 0
        page = 1
        attempt++
    }

    @Composable fun Load(fetch: suspend (Int) -> Pair<List<T>, Boolean>) {
        LaunchedEffect(page, attempt) {
            if (page <= completed) return@LaunchedEffect
            busy = true
            failed = false
            try {
                val (items, hasMore) = fetch(page)
                if (page == 1) rows.clear()
                loadedAt = android.os.SystemClock.elapsedRealtime()
                val known = rows.mapTo(hashSetOf()) { id(it) }
                val added = rows.addAll(items.filter { known.add(id(it)) })
                completed = page
                // 自动翻页遇到服务端重复返回同一页时停止，避免页尾无限请求。
                val skipEmpty = items.isEmpty() && (page == 1 || !skippedEmptyPage)
                more = hasMore && (added || skipEmpty)
                skippedEmptyPage = skipEmpty
                if (skipEmpty && more) page++
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                failed = true
            } finally { busy = false }
        }
    }
    private var completed = initial?.page ?: 0
    @Composable fun Footer(empty: String) {
        when {
            busy -> Text("加载中…", Modifier.padding(16.dp))
            failed -> FooterAction("加载失败，点击重试") { attempt++ }
            more -> LaunchedEffect(page) {
                if (!busy && !failed && page == completed) {
                    busy = true
                    page++
                }
            }
            rows.isEmpty() -> Text(empty, Modifier.padding(16.dp))
        }
    }
}
