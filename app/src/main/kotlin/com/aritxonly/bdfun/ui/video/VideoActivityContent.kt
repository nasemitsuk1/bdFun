package com.aritxonly.bdfun.ui

import android.graphics.Rect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aritxonly.bdfun.TeakOneTake
import com.aritxonly.bdfun.VideoActivity
import com.aritxonly.bdfun.appPageBackground
import com.aritxonly.bdfun.rememberAppThemeColors
import com.aritxonly.bdfun.discardTransitionParents
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingStateHolder

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun VideoActivityContent(
    isLoggedIn: () -> Boolean, settings: SettingsBindings,
    route: Route.Video?, requestedBvid: String?, requestedAid: Long,
    pipMode: Boolean, host: VideoActivityHostActions, browsing: VideoBrowsingStateHolder,
) {
    val page = LocalVideoPageState.current
    val directFeed = rememberDirectPortraitFeed(browsing, settings)
    val initialVideo = if (directFeed != null) {
        directFeed.items.value.firstOrNull() ?: return
    } else rememberVideoActivityEntry(route?.snapshot, requestedBvid, requestedAid, host, page.dependencies.controllers) ?: return
    LaunchedEffect(initialVideo) { browsing.start(initialVideo) }
    val session by browsing.state.collectAsState()
    val video = session.current?.video ?: initialVideo
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = TeakOneTake.findActivity(context) as? VideoActivity
    val detailList = rememberBrowsingDetailList(video, session.restoredAnchor)
    var returning by remember { mutableStateOf(false) }
    val back = {
        val next = browsing.snapshotAfterBack()
        if (!returning) {
            if (next == null) {
                activity?.discardTransitionParents()
                host.onBack()
            } else {
                returning = true
                navigateBackInVideoSession(activity, next) {
                    page.pauseAll(allowResume = false)
                    browsing.restore(next)
                    returning = false
                }
            }
        }
        Unit
    }
    val pauseAndOpen: (VideoItem, Boolean) -> Boolean = { item, force ->
        val opened = browsing.open(item, force)
        if (opened) page.pauseAll(allowResume = false)
        opened
    }
    val relatedTransition = rememberRelatedVideoTransition(activity, browsing, detailList) { next ->
        page.pauseAll(allowResume = false)
        browsing.restore(next)
    }
    val navigation = VideoBrowsingPageActions(
        onBack = back,
        onOpenRelated = pauseAndOpen,
        hasPreviousVideo = session.backStack.size > 1 || host.openedFromVideoPage(),
        isCellular = host.isCellular,
        playRelatedTransition = relatedTransition,
    )
    val ui = remember { VideoActivityPageStateHolder(page.autoNextRequest) }
    BindVideoActivityQueue(video, ui, browsing, page.dependencies.queue) { page.autoNextRequest }
    val initialRoute = route.takeIf { video.bvid == initialVideo.bvid && video.aid == initialVideo.aid }
    val commentRequest = if (!session.switched && initialRoute != null) {
        Triple(initialRoute.commentRoot, initialRoute.commentTarget, initialRoute.seekMs)
    } else Triple(0L, 0L, 0L)
    val scene = VideoActivityScene(video, commentRequest, initialRoute?.epId ?: 0L, initialRoute?.seasonId ?: 0L)
    PortraitVideoPager(video, browsing, pipMode, host.isCellular, settings, isLoggedIn, directFeed, host.onBack) {
        CompositionLocalProvider(LocalVideoDetailListState provides detailList) {
            VideoBrowsingScene(isLoggedIn, settings, scene, pipMode, host, ui, navigation, session)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun VideoBrowsingScene(
    isLoggedIn: () -> Boolean, settings: SettingsBindings, scene: VideoActivityScene, pipMode: Boolean,
    host: VideoActivityHostActions, ui: VideoActivityPageStateHolder, navigation: VideoBrowsingPageActions,
    session: VideoBrowsingState,
) {
    val page = LocalVideoPageState.current
    // 竖屏首帧早于详情页发布全屏状态，不能让详情的渐变和标签栏先画出来再淡出。
    val portrait = LocalPortraitMode.current?.active == true
    val fullscreen = portrait || page.playerUi.fullscreen || pipMode
    val transitionAlpha = rememberManualProgress(if (fullscreen) 0f else 1f, 200f)
    // 进入全屏时详情渐变和 Tab 必须立刻消失，不能跟着过渡在播放器上闪一下；
    // 只有退出全屏才播放 200ms 淡入。
    val alpha = if (portrait || fullscreen) 0f else transitionAlpha
    val pager = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = if (scene.commentRequest.first > 0L || scene.commentRequest.second > 0L || settings.defaultVideoComments) 1 else 0, pageCount = { 2 },
    )
    val scope = rememberCoroutineScope()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    BindBrowsingPageChange(scene.video, session.switched, ui, pager, settings.defaultVideoComments)
    val smallestWidthDp = configuration.smallestScreenWidthDp
    val statusBarDp = rememberStatusBarTop()
    val immersive = portrait || settings.videoImmersiveStatusBar
    val playerTopInset = if (immersive) 0.dp else statusBarDp
    BindVideoActivityWindow(immersive, ui, host)
    val contentBackdrop = rememberVideoBrowsingContentBackdrop(settings)
    val commentThreadOverlayHost = remember { CommentThreadOverlayHost() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val paneLayout = resolveVideoPaneLayout(maxWidth.value, maxHeight.value, smallestWidthDp)
        val layout = VideoActivityLayout(paneLayout, statusBarDp, fullscreen, pipMode, alpha, playerTopInset)
        androidx.compose.runtime.SideEffect { host.syncSystemBars(layout.splitPanes) }
        CompositionLocalProvider(
            LocalCommentThreadOverlayHost provides commentThreadOverlayHost,
            LocalRelatedVideoTransition provides navigation.playRelatedTransition,
        ) {
            TeakActivityScaffold(
                settings = settings,
                onBack = navigation.onBack,
                options = ActivityPageOptions(backRevealed = false, showBackButton = false,
                    showTopBar = false, showScrollTop = !fullscreen, customMorphMenuHost = !fullscreen && !pipMode),
                disc = ActivityDiscOptions(showBackgroundDisc = false),
                slots = ActivityPageSlots(
                    bottomShade = false,
                    overlay = { VideoGlassSource { VideoActivityOverlay(layout, ui, pager, scope) } },
                ),
            ) {
                VideoGlassSource {
                    VideoActivityBody(isLoggedIn, settings, scene, layout, ui, pager, scope, navigation, contentBackdrop = contentBackdrop,
                        forceAutoPlay = session.current?.forceAutoPlay == true || LocalPortraitMode.current?.directExit != null,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberVideoBrowsingContentBackdrop(settings: SettingsBindings): top.yukonga.miuix.kmp.blur.LayerBackdrop {
    // Tab 只采播放器下方的内容，避免整个视频层参与离屏合成。
    val dark = when (settings.darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val colors = rememberAppThemeColors(settings, dark)
    val contentBackground = if (colors.useGeneratedPalette) colors.material.background else appPageBackground(dark)
    return top.yukonga.miuix.kmp.blur.rememberLayerBackdrop {
        drawRect(contentBackground)
        drawContent()
    }
}

@Composable
private fun BindBrowsingPageChange(
    video: VideoItem, switched: Boolean, ui: VideoActivityPageStateHolder,
    pager: androidx.compose.foundation.pager.PagerState, defaultComments: Boolean,
) {
    LaunchedEffect(video) {
        if (!switched) return@LaunchedEffect
        ui.comments.value = null
        ui.commentCount.value = 0L
        ui.danmakuInputOpen.value = false
        pager.scrollToPage(if (defaultComments) 1 else 0)
    }
}

@Composable
private fun rememberRelatedVideoTransition(
    activity: VideoActivity?, browsing: VideoBrowsingStateHolder,
    detailList: androidx.compose.foundation.lazy.LazyListState,
    onOpen: (VideoBrowsingState) -> Unit,
): (VideoItem, Rect?, Float, Boolean) -> Unit {
    var opening by remember { mutableStateOf(false) }
    // 相关推荐转场会保留父 Activity，返回父页时组合不会重建，
    // 这里必须在重新可见时解锁，否则父页的相关推荐再也点不动。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) opening = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return action@{ item, bounds, radius, fromPlaybackEnd ->
        if (opening) return@action
        val from = browsing.state.value.current?.key
        val anchor = if (activity != null && from != null && bounds != null) {
            captureVideoReturnAnchor(activity, from, bounds, detailList)
        } else null
        val next = browsing.snapshotAfterOpen(item, forceAutoPlay = fromPlaybackEnd, returnAnchor = anchor) ?: return@action
        if (activity == null) {
            onOpen(next)
        } else {
            opening = true
            TeakOneTake.openBrowsingVideo(
                activity, bounds, radius, next, useNativeReturn = true,
                // 播完推荐叠在黑色播放器上，普通相关推荐则叠在详情页底色上。
                foregroundColor = if (fromPlaybackEnd) android.graphics.Color.BLACK else activity.oneTakeWindowBackgroundColor(),
            ) {
                opening = false
                if (!activity.isFinishing) onOpen(next)
            }
        }
    }
}
