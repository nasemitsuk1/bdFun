package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aritxonly.teakui.navigation.TeakBatchAction
import com.aritxonly.teakui.navigation.TeakBatchActionBar
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.settings.TeakSettingsPage
import com.aritxonly.teakui.motion.TeakParticleBurstLayer
import com.aritxonly.teakui.motion.TeakParticleRemovalSync
import com.aritxonly.teakui.motion.rememberTeakParticleBurstState
import com.aritxonly.teakui.motion.teakParticleAnchor
import com.aritxonly.teakui.chrome.TeakTopGlassButton
import com.aritxonly.teakui.navigation.TeakMorphMenuAnchor
import com.aritxonly.teakui.navigation.TeakMorphMenuHost
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.aritxonly.teakui.TeakMenuItem

import com.aritxonly.bdfun.core.application.DownloadQueueStateHolder
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.teakui.chrome.TrackTeakPageScroll
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.chrome.TeakLargeTitle
import com.aritxonly.teakui.theme.TeakUiStyle

@Composable
internal fun CacheScreen(queue: DownloadQueueStateHolder, batch: CacheBatchState, onOpen: (VideoItem) -> Unit) {
    val context = LocalContext.current
    val entries by queue.state.collectAsState()
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(pageCount = { 2 })
    val local = rememberLocalDownloadState(active = pager.currentPage == 1)
    BackHandler(enabled = batch.visible) { batch.cancel() }

    val cacheList = rememberLazyListState()
    val localList = rememberLazyListState()
    val activePageState = com.aritxonly.teakui.chrome.LocalTeakPageScrollState.current
    val activeList = if (pager.currentPage == 0) cacheList else localList
    TrackTeakPageScroll(activeList, activePageState)
    RegisterScrollTop(activeList, "cache")
    val particle = rememberTeakParticleBurstState()
    CacheBatchBindings(batch, entries, particle, scope, queue)
    TeakParticleRemovalSync(state = particle, generation = null, keys = entries.map { it.id })

    LaunchedEffect(pager.currentPage) {
        batch.supported = (pager.currentPage == 0)
        if (pager.currentPage == 1) batch.cancel()
    }

    val horizontalInset =
        TeakUiStyle.design.contentInset(TeakChromeDefaults.ContentHorizontalPadding)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = TeakChromeDefaults.ContentTopPadding),
    ) {
        TeakLargeTitle(
            title = "离线缓存",
            pageState = activePageState,
            modifier = Modifier.padding(horizontal = horizontalInset),
        )
        CacheModeTabs(pager) { scope.launch { pager.animateScrollToPage(it) } }

        HorizontalPager(
            state = pager,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            val listPadding = PaddingValues(
                start = horizontalInset,
                end = horizontalInset,
                bottom = TeakChromeDefaults.ContentBottomPadding,
            )
            if (page == 0) {
                CachedVideoPage(entries, cacheList, listPadding, queue, batch, particle, scope, onOpen)
            } else {
                val visible = local.visible
                val summary = visible.takeIf { it.isNotEmpty() }?.let {
                    "共 ${it.size} 个 · ${formatCacheSize(it.sumOf { f -> f.sizeBytes })}"
                }
                LazyColumn(
                    state = localList,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = listPadding,
                ) {
                    if (summary != null) item(key = "local-summary") { CacheSummaryLine(summary) }
                    localDownloadItems(local, context)
                }
            }
        }
    }
}

@Composable
private fun CachedVideoPage(
    entries: List<com.aritxonly.bdfun.core.model.cache.CachedVideo>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    listPadding: PaddingValues,
    queue: DownloadQueueStateHolder,
    batch: CacheBatchState,
    particle: com.aritxonly.teakui.motion.TeakParticleBurstState,
    scope: kotlinx.coroutines.CoroutineScope,
    onOpen: (VideoItem) -> Unit,
) {
    val context = LocalContext.current
    val summary = entries.takeIf { it.isNotEmpty() }?.let {
        "共 ${it.size} 个 · ${formatCacheSize(it.sumOf { e -> e.totalBytes })}"
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = listPadding,
        ) {
            if (summary != null) item(key = "cache-summary") { CacheSummaryLine(summary) }
            cachedVideoItems(entries, queue, batch, particle, scope, context, onOpen)
        }
        if (entries.isEmpty()) CacheEmptyState()
        TeakParticleBurstLayer(particle)
    }
}

@Composable
private fun CacheSummaryLine(text: String) {
    Text(
        text = text,
        color = MiuixTheme.colorScheme.onBackgroundVariant,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun CacheModeTabs(pager: androidx.compose.foundation.pager.PagerState, onSelect: (Int) -> Unit) {
    val chips = remember {
        listOf(
            com.aritxonly.teakui.navigation.TeakChip(0, "B 站缓存"),
            com.aritxonly.teakui.navigation.TeakChip(1, "本地下载"),
        )
    }
    val horizontalInset = TeakUiStyle.design.contentInset(TeakChromeDefaults.ContentHorizontalPadding)
    com.aritxonly.teakui.navigation.TeakSlidingChipRow(
        chips = chips,
        selectedKey = pager.currentPage,
        onSelect = { onSelect(it.key as Int) },
        modifier = Modifier.padding(horizontal = horizontalInset, vertical = 4.dp),
        elasticTravel = true,
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.cachedVideoItems(
    entries: List<com.aritxonly.bdfun.core.model.cache.CachedVideo>,
    queue: DownloadQueueStateHolder,
    batch: CacheBatchState,
    particle: com.aritxonly.teakui.motion.TeakParticleBurstState,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context,
    onOpen: (VideoItem) -> Unit,
) {
    items(entries, key = { it.id }) { entry ->
        val colors = MiuixTheme.colorScheme
        val oneTake = rememberOneTakeAnchor()
        val cacheRadiusPx = with(LocalDensity.current) { 10.dp.toPx() }
        val playable = remember(entry.id, entry.coverPath, entry.videoPath, entry.audioPath) { queue.video(entry) }
        CacheRow(
            entry = entry,
            selection = if (batch.visible) entry.id in batch.selected else null,
            onSelect = { batch.selected = if (entry.id in batch.selected) batch.selected - entry.id else batch.selected + entry.id },
            video = playable,
            modifier = Modifier.animateItem().then(oneTake.modifier)
                .teakParticleAnchor(particle, entry.id, colors.surfaceContainerHigh),
            onOpen = { oneTake.open(context = context, video = playable, radiusPx = cacheRadiusPx) { onOpen(playable) } },
            onDelete = {
                particle.expectRemoval(listOf(entry.id))
                scope.launch { queue.delete(entry.id) }
                context.showToast("已删除缓存")
            },
        )
    }
}

@Composable
private fun CacheEmptyState() {
    val colors = MiuixTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "还没有缓存的视频",
                color = colors.onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
            )
            Text(
                text = "在播放器「更多」中选择「缓存」即可下载",
                modifier = Modifier.padding(top = 6.dp),
                color = colors.onBackgroundVariant,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
internal fun CacheTopActions() {
    TeakMorphMenuAnchor(LocalPageChromeState.current.moreMenu) { onClick ->
        TeakTopGlassButton(onClick = onClick) { LibraryThreeDotsGlyph() }
    }
}

@Composable
internal fun CachePageMenu(batchEnabled: Boolean = true, onBatch: () -> Unit) {
    val chrome = LocalPageChromeState.current
    TeakMorphMenuHost(chrome.moreMenu) { dismiss ->
        TeakMenuItem(text = "回到顶部", onClick = { dismiss { chrome.action?.invoke() } })
        if (batchEnabled) {
            TeakMenuItem(text = "批量管理", onClick = { dismiss { onBatch() } })
        }
    }
}

internal class CacheBatchState {
    var visible by mutableStateOf(false)
    var supported by mutableStateOf(true)
    var selected by mutableStateOf(setOf<String>())
    var all: () -> Unit = {}
    var delete: () -> Unit = {}
    fun cancel() { selected = emptySet(); visible = false }
}

@Composable
internal fun CacheBatchOverlay(batch: CacheBatchState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        TeakBatchActionBar(
            visible = batch.visible && batch.supported, selectedCount = batch.selected.size,
            actions = listOf(
                TeakBatchAction("all", "全选"),
                TeakBatchAction("delete", "删除", enabled = batch.selected.isNotEmpty(), danger = true),
                TeakBatchAction("cancel", "取消"),
            ),
            onAction = { action ->
                when (action.key) {
                    "all" -> batch.all()
                    "delete" -> batch.delete()
                    "cancel" -> batch.cancel()
                }
            },
            modifier = Modifier.navigationBarsPadding().padding(end = 16.dp, bottom = 14.dp),
        )
    }
}

@Composable
private fun CacheBatchBindings(
    batch: CacheBatchState,
    entries: List<com.aritxonly.bdfun.core.model.cache.CachedVideo>,
    particle: com.aritxonly.teakui.motion.TeakParticleBurstState,
    scope: kotlinx.coroutines.CoroutineScope,
    queue: DownloadQueueStateHolder,
) {
    androidx.compose.runtime.SideEffect {
        batch.all = { batch.selected = entries.map { it.id }.toSet() }
        batch.delete = {
            val ids = batch.selected.intersect(entries.map { it.id }.toSet())
            particle.expectRemoval(ids.toList())
            scope.launch { ids.forEach { queue.delete(it) } }
            batch.cancel()
        }
    }
}
