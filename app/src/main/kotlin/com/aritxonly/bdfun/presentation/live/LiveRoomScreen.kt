package com.aritxonly.bdfun.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aritxonly.teakui.navigation.TeakMorphMenuHost
import com.aritxonly.teakui.navigation.TeakMorphMenuState
import com.aritxonly.teakui.chrome.TeakRootLayerPage
import com.aritxonly.teakui.chrome.TeakPageSourceBox
import com.aritxonly.teakui.chrome.teakPageCapture
import com.aritxonly.teakui.material.LocalTeakBackdrop
import com.aritxonly.teakui.material.LocalTeakMaterialSpec
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import com.aritxonly.teakui.chrome.LocalTeakPageScrollState
import com.aritxonly.teakui.chrome.TeakStatusBarScrollToTop
import com.aritxonly.teakui.chrome.rememberTeakPageScrollState
import com.aritxonly.teakui.TeakMenuItem

@Composable
internal fun LiveRoomScreen(
    content: LiveRoomContent,
    portraitStream: Boolean,
    actions: LiveRoomActions,
    player: com.aritxonly.bdfun.feature.live.presentation.LiveVideoOutput?,
    modifier: Modifier = Modifier,
) {
    val activity = androidx.activity.compose.LocalActivity.current as? com.aritxonly.bdfun.LiveRoomActivity
    if (activity != null && activity.listening) {
        androidx.activity.compose.BackHandler { activity.listening = false }
        val timer = rememberPlaybackTimer(activity.deadline) { activity.deadline = it }
        LiveAudioMode(
            content.room.title, content.room.uname, content.room.cover.ifBlank { content.room.face },
            content.isPlaying, TeakIcon.PlayerPlay, { activity.listening = false }, actions.onTogglePlay, timer,
        ) { url, imageModifier ->
            coil.compose.AsyncImage(url, null, imageModifier, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        }
        return
    }
    val room = content.room
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val landscape = !portraitStream && configuration.screenWidthDp > configuration.screenHeightDp
    // 平板/展开折叠屏才进左右分屏；手机横屏仍保持原来的全屏直播，竖屏布局不动。
    val wideSplit = configuration.smallestScreenWidthDp >= 600 && landscape
    val ui = remember { LiveRoomUiStateHolder() }
    val wideFullscreen = ui.wideFullscreen
    val menuState = remember { TeakMorphMenuState() }
    val render = LiveRoomRender(content, actions, player, menuState, ui)
    // 直播间不在 TeakPageScaffold 下：自带一个页面滚动状态，聊天列表绑定它，
    // 状态栏点击就能回到聊天顶部。点击区只铺状态栏一条，不盖播放器控件。
    val pageChrome = rememberTeakPageScrollState()

    // 分屏时保留系统栏（和视频详情左右分栏一致）；只有真正全屏才隐藏。
    val hideSystemBars = (landscape && !wideSplit) || (wideSplit && wideFullscreen)
    LaunchedEffect(hideSystemBars) {
        val window = context.findLiveActivity()?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (hideSystemBars) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    // 分屏里的全屏不换方向，返回键先退回分屏。
    androidx.activity.compose.BackHandler(enabled = wideSplit && wideFullscreen) {
        ui.wideFullscreen = false
    }

    val backdrop = rememberLayerBackdrop { drawRect(Color.Black); drawContent() }
    val capture = if (LocalTeakMaterialSpec.current.textureBlurEnabled) Modifier.layerBackdrop(backdrop) else Modifier
    TeakRootLayerPage(modifier = modifier.fillMaxSize().background(Color.Black), backdrop = backdrop) {
        TeakPageSourceBox(Modifier.fillMaxSize().teakPageCapture().then(capture)) {
            LiveRoomBody(render, pageChrome, room.cover, wideSplit, wideFullscreen, landscape, ui)
        }
        TeakStatusBarScrollToTop(pageState = pageChrome)
        CompositionLocalProvider(LocalTeakBackdrop provides backdrop) {
            render.LiveRoomMenu()
            render.RoomSheet(landscape)
        }
    }
}

@Composable
private fun LiveRoomBody(
    render: LiveRoomRender, pageChrome: com.aritxonly.teakui.chrome.TeakPageScrollState, cover: String,
    wideSplit: Boolean, wideFullscreen: Boolean, landscape: Boolean, ui: LiveRoomUiStateHolder,
) {
    CompositionLocalProvider(
        LocalTeakPageScrollState provides pageChrome,
        LocalRoomSeed provides rememberRoomSeed(cover),
    ) {
        when {
            wideSplit && wideFullscreen -> render.LandscapeLiveLayout { ui.wideFullscreen = false }
            wideSplit -> render.WideLiveLayout { ui.wideFullscreen = true }
            landscape -> render.LandscapeLiveLayout()
            else -> render.PortraitLiveLayout()
        }
    }
}

@Composable
internal fun LiveRoomRender.LiveRoomMenu() {
    val context = LocalContext.current
    val share = rememberSharePanel()
    TeakMorphMenuHost(menuState) { dismiss ->
        TeakMenuItem(text = "播放设置", onClick = { dismiss { onOpenSettings() } })
        TeakMenuItem(text = "弹幕设置", onClick = { dismiss { onOpenDanmakuSettings() } })
        TeakMenuItem(
            text = "复制直播间链接",
            onClick = {
                val url = "https://live.bilibili.com/${room.roomId}"
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("直播间链接", url))
                dismiss { context.showToast("已复制直播间链接") }
            },
        )
        TeakMenuItem(
            text = "在浏览器中打开",
            onClick = {
                dismiss {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://live.bilibili.com/${room.roomId}"),
                            ),
                        )
                    }.onFailure { context.showToast("无法打开链接") }
                }
            },
        )
        TeakMenuItem(
            text = "分享直播间",
            onClick = { dismiss { share.open("https://live.bilibili.com/${room.roomId}") } },
        )
    }
}
