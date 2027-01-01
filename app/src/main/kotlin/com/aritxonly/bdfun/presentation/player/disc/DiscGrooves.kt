package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.aritxonly.teakui.LocalTeakThemeMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 播放唱片和发现音乐共用盘面。旋转、玻璃和触摸由外层按场景提供。 */
@Composable
internal fun DiscFace(modifier: Modifier, showEmptyMarker: Boolean = false, cover: @Composable () -> Unit) {
    val mode = LocalTeakThemeMode.current
    Box(modifier, contentAlignment = Alignment.Center) {
        if (discShowsGrooves(mode) || showEmptyMarker) DiscGrooves(showLines = discShowsGrooves(mode))
        Box(
            Modifier.fillMaxSize(discCoverFraction(mode)).clip(CircleShape)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
        ) { cover() }
    }
}

@Composable
private fun DiscGrooves(showLines: Boolean) {
    val colors = MiuixTheme.colorScheme
    val darkTheme = colors.background.luminance() < 0.5f
    Canvas(modifier = Modifier.fillMaxSize()) {
        val r = size.minDimension / 2f
        val lineColor = colors.onBackground.copy(
            alpha = if (darkTheme) 0.22f else 0.26f,
        )
        // 纹路：细同心圆。
        if (showLines) for (i in 1..7) {
            drawCircle(
                color = lineColor.copy(alpha = lineColor.alpha * (1f - i * 0.09f)),
                radius = r * (.46f + i * .072f),
                style = Stroke(width = 0.6.dp.toPx()),
            )
        }
        // 不对称标记，转起来才看得出来。
        drawCircle(
            color = colors.primary.copy(alpha = 0.85f),
            radius = r * .06f,
            center = Offset(center.x + r * 0.75f, center.y - r * 0.10f),
        )
    }
}
