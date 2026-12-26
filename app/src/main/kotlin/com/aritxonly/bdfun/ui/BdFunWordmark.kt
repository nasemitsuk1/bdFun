package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.aritxonly.bdfun.AppAccent
import com.aritxonly.bdfun.R
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BdFunWordmark(
    modifier: Modifier,
    description: String = "bdFun",
    painter: Painter = painterResource(R.drawable.bdfun_wordmark),
) {
    val accent = AppAccent
    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    // 深色底上提亮深绿等低亮度预设，保留原色相。
    val neutral = MiuixTheme.colorScheme.onBackground
    val ink = if (dark && accent.luminance() < 0.2f) lerp(accent, Color.White, 0.36f) else accent
    Image(
        painter = painter,
        contentDescription = description,
        modifier = modifier.aspectRatio(1276f / 314f)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                // 分界线落在 d 和 F 之间的透明间隙，流光描边在此图层之外。
                val fill = Brush.horizontalGradient(
                    0f to neutral, 0.39f to neutral, 0.39f to ink, 1f to ink,
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(fill, blendMode = BlendMode.SrcIn)
                }
            },
    )
}
