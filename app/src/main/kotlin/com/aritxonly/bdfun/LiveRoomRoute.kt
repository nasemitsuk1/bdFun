package com.aritxonly.bdfun

import androidx.activity.ComponentActivity
import com.aritxonly.bdfun.ui.OneTakeBackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.ui.LiveRoomScreen
import com.aritxonly.bdfun.ui.LiveRoomContent
import com.aritxonly.bdfun.ui.LiveRoomActions
import com.aritxonly.bdfun.ui.showToast
import kotlinx.coroutines.launch

@Composable
internal fun LiveRoomTheme(settings: SettingsBindings, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalSettingsBindings provides settings,
        com.aritxonly.bdfun.ui.LocalRichTextDependencies provides AppGraph.richTextDependencies,
    ) {
        BdFunTheme(settings, dark = true) { com.aritxonly.teakui.modal.TeakModalHost(content) }
    }
}

@Composable
internal fun LiveRoomRoute(activity: LiveRoomActivity, requestedRoomId: Long) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playback = remember { AppGraph.createLivePlayback(context) }
    val connection = remember { AppGraph.liveDanmakuConnection(scope) }
    val controller = remember { AppGraph.liveRoomState(requestedRoomId, scope, connection, playback) }
    val state by controller.state.collectAsState()
    var liked by remember(controller) { mutableStateOf(false) }
    var confirmed by remember(controller) { mutableStateOf(false) }
    var pendingLikes by remember(controller) { mutableIntStateOf(0) }
    var likeJob by remember(controller) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    BindLivePlayback(activity, controller, playback)
    // 系统媒体控件：房间信息上屏后同步标题/主播/封面；离开页面关闭会话。
    val room = controller.displayRoom
    LaunchedEffect(room.roomId, room.title, room.uname, room.cover) {
        playback.updateMediaMetadata(room.title, room.uname, room.cover.ifBlank { room.face })
    }
    DisposableEffect(playback) {
        playback.setPlaybackCommandListener { playing -> controller.syncPlaying(playing) }
        playback.setMediaControlsEnabled(true)
        onDispose {
            playback.setPlaybackCommandListener(null)
            playback.setMediaControlsEnabled(false)
        }
    }
    LaunchedEffect(requestedRoomId) { controller.loadRoom() }
    LaunchedEffect(state.content.roomId) {
        launch { controller.loadEmotes() }
        launch { controller.loadSuperChats(state.content.roomId) }
        controller.loadInteraction()
    }
    LaunchedEffect(state.content.roomId, state.playback.reloadTick) { controller.receiveDanmaku() }
    LaunchedEffect(state.playback.url, playback) { state.playback.url?.let(controller::startPlayback) }
    val ratio by playback.aspectRatio.collectAsState()
    val portrait = isPortraitStream(ratio, controller.displayRoom.portrait)
    LaunchedEffect(portrait, activity.pip) {
        if (!activity.pip) activity.syncStreamOrientation(portrait)
    }
    LiveRoomWindowEffects(activity, state.playback.playing && !activity.listening, portrait)
    if (activity.pip) {
        com.aritxonly.bdfun.ui.LivePlayerSurface(playback, androidx.compose.ui.Modifier.fillMaxSize())
        return
    }
    LiveRoomScreen(
        portraitStream = portrait,
        content = LiveRoomContent(controller.displayRoom, state.messages, state.playback.error,
            state.content.qualities, state.playback.quality, state.content.emotes,
            state.playback.playing, state.playback.danmakuEnabled, state.audience, liked),
        actions = LiveRoomActions({ text ->
            scope.launch {
                controller.sendMessage(text)?.let(context::showToast)
            }
        }, {
            liked = true
            pendingLikes++
            if (likeJob?.isActive != true) likeJob = scope.launch {
                while (pendingLikes > 0) {
                    kotlinx.coroutines.delay(800)
                    val count = pendingLikes
                    pendingLikes = 0
                    val result = controller.likeRoom(count) { confirmed = true }
                    liked = confirmed || pendingLikes > 0
                    context.showToast(result)
                }
            }
        }, { activity.finish() },
            { qn -> if (qn != controller.state.value.playback.quality) controller.reload(qn) },
            controller::togglePlaying, controller::toggleDanmaku,
            { if (!portrait) toggleLiveFullscreen(activity) }, { controller.reload(controller.state.value.playback.quality) },
            onFollow = { scope.launch { controller.toggleFollow()?.let(context::showToast) } },
            viewers = controller::audience, gifts = controller::gifts, more = controller::recommendations),
        player = if (state.playback.url != null) playback else null,
    )
}

@Composable
private fun LiveRoomWindowEffects(activity: ComponentActivity, playing: Boolean, portrait: Boolean) {
    DisposableEffect(playing) {
        val flag = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (playing) activity.window.addFlags(flag) else activity.window.clearFlags(flag)
        onDispose { activity.window.clearFlags(flag) }
    }
    val landscape = !portrait && androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    OneTakeBackHandler(preview = !landscape) {
        if (landscape) {
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else activity.finish()
    }
}

private fun toggleLiveFullscreen(activity: ComponentActivity) {
    activity.requestedOrientation = if (activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    } else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
}

@Composable
private fun BindLivePlayback(
    activity: LiveRoomActivity,
    controller: com.aritxonly.bdfun.feature.live.application.LiveRoomStateHolder,
    playback: com.aritxonly.bdfun.feature.live.presentation.LivePlaybackRuntime,
) {
    DisposableEffect(controller) {
        activity.controller = controller
        activity.runtime = playback
        onDispose { controller.close() }
    }
    val audioOnly = activity.listening
    LaunchedEffect(audioOnly) { playback.setAudioOnly(audioOnly) }
    val state by controller.state.collectAsState()
    LaunchedEffect(state.playback, audioOnly, AppGraph.settings.backgroundPlay) { activity.reconcilePlayback() }
    val deadline = activity.deadline
    LaunchedEffect(deadline) {
        if (deadline <= 0) return@LaunchedEffect
        while (activity.deadline == deadline) {
            val left = deadline - System.currentTimeMillis()
            if (left <= 0L) {
                activity.expireTimer()
                break
            }
            kotlinx.coroutines.delay(left.coerceAtMost(30_000L))
        }
    }
}

internal fun isPortraitStream(decodedRatio: Float, portraitHint: Boolean): Boolean {
    return if (decodedRatio.isFinite() && decodedRatio > 0f) decodedRatio < 1f else portraitHint
}
