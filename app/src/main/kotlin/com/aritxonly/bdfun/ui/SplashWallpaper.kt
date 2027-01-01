package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.aritxonly.teakui.interaction.blockTouches

/**
 * 开屏：默认使用内置品牌图居中展示；用户自定义壁纸时优先用壁纸铺满。
 *
 * 退出沿用「第一次从开始页进入首页」那套系统过渡：logo 原地淡出，
 * 首页在下面直接显影，不做横向滑出，也不改变 logo 位置。
 */
@Composable
fun SplashWallpaper(
    uri: String,
    dark: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    ready: Boolean,
) {
    val custom = uri.isNotBlank()
    var visible by remember(uri) { mutableStateOf(!ready) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "splash-alpha",
    )
    LaunchedEffect(uri, ready) {
        if (ready) visible = false
    }
    if (alpha <= 0.01f && !visible) return
    val background = com.aritxonly.bdfun.appPageBackground(dark)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            // 加载和淡出期间只展示开屏，不能让触摸落到尚未完成的首页。
            .blockTouches(true)
            // 图片是透明 PNG：浅色模式跟页面白底，深色模式跟黑底。
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (custom) {
            AsyncImage(
                model = rememberImageRequest(uri, crossfade = false),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            BoxWithConstraints(contentAlignment = Alignment.Center) {
                BdFunWordmark(Modifier.width(minOf(maxWidth * 0.52f, 240.dp)))
            }
        }
    }
}
