package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun MusicPageBackground(
    seed: Color, animations: Boolean, listTop: Dp, heroHeight: IntState, offset: State<Float>,
) {
    val distance = with(LocalDensity.current) { AboutFadeDistance.toPx() }
    if (offset.value >= distance) return
    val time = rememberAboutAnimationTime(animations)
    val deep = lerp(Color.Black, seed, .065f)
    val tint = lerp(Color(0xFF45AB7A), seed, .55f)
    Canvas(Modifier.fillMaxSize().graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        alpha = (1f - offset.value / distance).coerceIn(0f, 1f)
    }) {
        val phase = time.floatValue * .32f
        val width = size.width
        val height = size.height
        val radius = size.maxDimension * .62f
        // 信息区只定位过渡中心，整张画布始终使用同一组封面色。
        val seam = (heroHeight.intValue + listTop.toPx() - offset.value)
            .coerceIn(1f, height + 220.dp.toPx())
        drawRect(Brush.linearGradient(
            listOf(deep, lerp(deep, tint, .13f), lerp(deep, tint, .42f)),
            Offset.Zero, Offset(width * .35f, height),
        ))
        fun glow(x: Float, y: Float, r: Float, color: Color, strength: Float) {
            drawRect(Brush.radialGradient(
                0f to color.copy(alpha = strength), .46f to color.copy(alpha = strength * .44f),
                1f to color.copy(alpha = 0f), center = Offset(x * width, y), radius = r,
            ))
        }
        glow(.85f + .14f * sin(phase), seam * (.07f + .12f * cos(phase)),
            minOf(width * .98f, height * .65f), tint, .65f)
        glow(.14f + .16f * cos(phase * .83f), seam * .76f, radius * .81f, seed, .22f)
        glow(.77f + .19f * sin(phase * .73f), seam + height * .13f, radius, tint, .42f)
        glow(.24f + .16f * sin(phase * .61f), height * .91f, radius * .84f, seed, .48f)

        // 只擦除光晕，让主题底色逐渐透出，趋势图和评论区仍有余色。
        val span = minOf(220.dp.toPx(), seam * .66f)
        val tail = maxOf(height - seam, 120.dp.toPx())
        val start = seam - span
        fun stop(delta: Float) = (span + delta) / (span + tail)
        drawRect(Brush.verticalGradient(
            0f to Color.White,
            stop(-span * .60f) to Color.White.copy(alpha = .96f),
            stop(-span * .28f) to Color.White.copy(alpha = .80f),
            stop(0f) to Color.White.copy(alpha = .43f),
            stop(tail * .24f) to Color.White.copy(alpha = .25f),
            stop(tail * .61f) to Color.White.copy(alpha = .12f),
            1f to Color.Transparent,
            startY = start, endY = seam + tail,
        ), blendMode = BlendMode.DstIn)
    }
}
