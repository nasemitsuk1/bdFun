package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import com.aritxonly.bdfun.PageBottomShade
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.aritxonly.teakui.chrome.TrackTeakPageScroll
import com.aritxonly.teakui.chrome.LocalTeakPageScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.*
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.video.application.VideoMusicStateHolder
import com.aritxonly.bdfun.navigateToSpace
import com.aritxonly.bdfun.navigateToVideo
import com.aritxonly.bdfun.openVideoMusic
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.chrome.TeakScrollContainer
import com.aritxonly.teakui.teakPinnedTitleBarHeight
import com.aritxonly.teakui.theme.TeakUiStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import com.aritxonly.teakui.chrome.TeakLoadingRow
import com.aritxonly.teakui.settings.*
import com.aritxonly.teakui.theme.LocalTeakContentColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

@Composable
internal fun VideoMusicScreen(
    song: VideoMusic, videos: Boolean, holder: VideoMusicStateHolder, settings: SettingsBindings, back: () -> Unit,
    playback: @Composable () -> Unit = {},
) {
    val state by holder.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(holder) { holder.load(song, videos) }
    val title = if (videos) "使用音乐的视频" else "音乐详情"
    var section by remember(song.id) { mutableIntStateOf(0) }
    val detail = state.detail
    val comments = detail != null && !detail.comments.disabled && detail.comments.oid > 0
    val scroll = com.aritxonly.teakui.chrome.rememberTeakPageScrollState()
    val distance = with(androidx.compose.ui.platform.LocalDensity.current) { AboutFadeDistance.toPx() }
    val heroHeight = remember(song.id) { mutableIntStateOf(0) }
    val offset = remember(scroll) {
        derivedStateOf {
            val list = scroll.scrollableState as? androidx.compose.foundation.lazy.LazyListState
            when {
                list == null -> 0f
                list.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                else -> list.firstVisibleItemScrollOffset.toFloat()
            }
        }
    }
    val fade by remember(offset, distance) { derivedStateOf { (offset.value / distance).coerceIn(0f, 1f) } }
    val lightInk = !videos && fade < .44f
    val darkHeader = lightInk && !TeakUiStyle.isClassic
    TeakActivityScaffold(
        settings, back, ActivityPageOptions(title = if (videos) title else "", customMorphMenuHost = comments,
            limitContentWidth = videos,
            titleAlwaysVisible = !videos, backRevealed = if (videos) null else !darkHeader,
            topBarGlyphColor = if (darkHeader) Color.White else null,
            topBarMaterialProgress = if (!videos) fade else null),
        pageState = scroll,
        disc = ActivityDiscOptions(discLift = if (videos) 0.dp else BackgroundDiscDockLift),
        slots = ActivityPageSlots(topBarCenter = {
            if (!videos) Text(title, color = if (darkHeader) Color.White else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold, fontSize = TeakChromeDefaults.SmallTitleFontSize)
        }, topOverlay = {
            if (!videos) MusicActions(song, comments, settings, holder) { section++ }
        }),
    ) {
        val context = LocalContext.current
        val dark = darkHeader || LocalTeakContentColors.current.background.luminance() < .5f
        LaunchedEffect(context, dark) { context.findHostActivity()?.syncSystemBarIcons(dark) }
        if (!videos) {
            val paper = LocalTeakContentColors.current.background
            val cover = detail?.mv?.cover.orEmpty().ifBlank { song.cover }
            val seed = rememberRoomSeed(cover)
            val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val listTop = status + 4.dp
            val refreshTop = status + teakPinnedTitleBarHeight()
            val inset = 20.dp - if (comments) commentListHorizontalPadding(true) else 0.dp
            val info = @Composable {
                val ink = if (lightInk) Color.White else MiuixTheme.colorScheme.onBackground
                CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
                    MusicInfo(song, detail, cover, seed, inset, { heroHeight.intValue = it }, playback)
                }
            }
            Box(Modifier.fillMaxSize().background(paper)) {
                MusicPageBackground(seed, settings.animationsEnabled, listTop, heroHeight, offset)
                TeakScrollContainer(scroll.scrollableState, Modifier.fillMaxSize()) {
                    MusicList(song, state, comments, back, section, refreshTop, listTop, info) {
                        scope.launch { holder.load(song, false) }
                    }
                }
            }
        } else MusicVideoList(title, state) { scope.launch { holder.load(song, true) } }
    }
}

@Composable
private fun MusicList(
    song: VideoMusic, state: com.aritxonly.bdfun.feature.video.application.VideoMusicState,
    comments: Boolean, back: () -> Unit, section: Int,
    refreshTop: Dp, listTop: Dp, info: @Composable () -> Unit, retry: () -> Unit,
) {
    val detail = state.detail
    if (comments && detail != null) {
        CommentScreen(
            request = CommentScreenRequest(detail.comments.oid, 0, detail.title.ifBlank { song.title },
                commentType = detail.comments.pageType.takeIf { it > 0 } ?: 47),
            onBack = back, scrollToSectionRequest = section,
            layout = CommentScreenLayout(bare = true, trackBackProgress = true, flatList = true, scrollTop = true,
                immersiveStatusBar = true, insets = CommentScreenInsets(
                    top = 0.dp,
                    refreshIndicatorTop = refreshTop,
                )),
            header = CommentScreenHeader(listOf(CommentHeaderItem("song") { info() })),
        )
    } else {
        val list = rememberLazyListState()
        TrackTeakPageScroll(list, LocalTeakPageScrollState.current)
        com.aritxonly.bdfun.feature.home.presentation.AppPullToRefresh(
            isRefreshing = state.loading, onRefresh = retry,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = refreshTop),
        ) {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = listTop, bottom = 96.dp)) {
                item("song") { info() }
                when {
                    state.loading -> item { TeakLoadingRow() }
                    state.error != null -> item { TeakSettingsCard {
                        TeakSettingsActionRow(state.error.orEmpty(), "重试") { retry() }
                    } }
                    else -> item {
                        Text(if (detail == null) "暂无更多音乐信息" else "这首音乐暂未开放评论",
                            Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                            color = MiuixTheme.colorScheme.onBackgroundVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.MusicActions(
    song: VideoMusic, comments: Boolean, settings: SettingsBindings, holder: VideoMusicStateHolder, onComment: () -> Unit,
) {
    val page = LocalVideoPageState.current
    if (!comments && song.id.isBlank()) return
    CommentThreadBackdropLayers(page.commentThreadVisible, thread = { CommentThreadOverlaySlot() }) {
        PageBottomShade(settings, background = LocalTeakContentColors.current.background)
        if (comments) {
            CommentEditorScrim(page.replyEditing, page.replyAuxiliary, page.replyBackProgress) { page.dismissReply++ }
            CommentReplyBar(
                Modifier.align(Alignment.BottomCenter), expandedVideoStyle = true, showSyncToDynamic = false,
                collapsedAction = { MusicBottomBar(song, holder, true, onComment = onComment) },
            )
            com.aritxonly.teakui.navigation.LocalTeakMorphMenu.current?.let {
                com.aritxonly.teakui.navigation.TeakMorphMenuOverlay(it)
            }
        } else MusicBottomBar(song, holder, false, Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding().padding(bottom = 12.dp), onComment)
    }
}

@Composable
private fun MusicInfo(
    song: VideoMusic, detail: VideoMusicDetail?, cover: String, seed: Color, inset: Dp, onHeight: (Int) -> Unit,
    playback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val title = detail?.title.orEmpty().ifBlank { song.title }
    val artist = detail?.originArtistList.orEmpty().ifBlank { detail?.originArtist.orEmpty() }.ifBlank { song.actor }
    val dark = LocalTeakContentColors.current.background.luminance() < .5f
    Column {
        MusicHero(detail, title, artist, cover, inset, onHeight,
            if (song.id.isBlank()) null else ({ openVideoMusic(context, song, true) }))
        if (detail != null && detail.heatTrend.isNotEmpty()) {
            val accent = androidx.compose.ui.graphics.lerp(seed, if (dark) Color.White else Color.Black,
                if (dark) .22f else .29f)
            Box(Modifier.padding(horizontal = inset, vertical = 8.dp)) { MusicTrend(detail, accent) }
        }
        Box(Modifier.padding(horizontal = inset)) { playback() }
        if (detail != null && detail.mv.cid > 0 && (detail.mv.bvid.isNotBlank() || detail.mv.aid > 0)) {
            TeakSettingsActionRow("看 MV") {
                navigateToVideo(context, VideoItem(detail.mv.bvid, detail.mv.aid, title, cover, artist, "", 0,
                    0, 0, 0, 0, VideoItemExtras(cid = detail.mv.cid)))
            }
        }
        if (detail != null) MusicCredits(detail, artist)
    }
}

@Composable
private fun MusicCredits(detail: VideoMusicDetail, displayedArtist: String) {
    val context = LocalContext.current
    val stats = buildList {
        if (detail.stats.rank.isNotBlank()) add("热歌榜排名" to detail.stats.rank)
    }
    val artists = detail.artists.filter { it.name.isNotBlank() && it.name !in displayedArtist && it.identity !in setOf("演唱", "演唱者", "歌手") }
    if (stats.isEmpty() && artists.isEmpty()) return
    TeakSettingsCard {
        artists.forEach { artist ->
            val label = artist.identity.ifBlank { "音乐人" }
            if (artist.mid > 0) TeakSettingsActionRow(label, artist.name) { navigateToSpace(context, artist.mid) }
            else TeakSettingsValueRow(label, artist.name)
        }
        stats.forEach { (name, value) -> TeakSettingsValueRow(name, value) }
    }
}


@Composable
private fun MusicVideoList(
    title: String, state: com.aritxonly.bdfun.feature.video.application.VideoMusicState, retry: () -> Unit,
) {
    val context = LocalContext.current
    TeakSettingsPage(title) {
        when {
            state.loading -> item { TeakLoadingRow() }
            state.error != null -> item { TeakSettingsCard {
                TeakSettingsActionRow(state.error.orEmpty(), "重试") { retry() }
            } }
            state.videos.isNotEmpty() -> items(state.videos, key = { "${it.bvid}:${it.cid}" }) { video ->
                RelatedRow(video, { navigateToVideo(context, video) }, horizontalPadding = 0.dp)
            }
            else -> item {
                Text("暂无使用这首音乐的视频", Modifier.padding(vertical = 24.dp), color = MiuixTheme.colorScheme.onBackgroundVariant)
            }
        }
    }
}
