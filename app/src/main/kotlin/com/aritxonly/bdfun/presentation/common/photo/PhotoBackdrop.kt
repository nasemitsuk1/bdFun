package com.aritxonly.bdfun.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import com.aritxonly.bdfun.Scale203

internal fun blurSampleSize(pixels: Int, divisor: Int): Int {
    require(divisor > 0)
    return if (pixels <= 0) 1 else 1 + (pixels - 1) / divisor
}

/** 仅背景做降采样。内层保留页面绘制指令，转场期间只重录缩放与模糊。 */
internal fun Modifier.photoBackdrop(view: PhotoViewerTransitionState, cornerRadius: Dp): Modifier = drawWithCache {
    val layer = obtainGraphicsLayer()
    val clip = Path()
    val w = size.width.toInt()
    val h = size.height.toInt()
    val half = IntSize(blurSampleSize(w, 2), blurSampleSize(h, 2))
    val quarter = IntSize(blurSampleSize(w, 4), blurSampleSize(h, 4))
    onDrawWithContent {
        val p = view.backdropProgress
        if (p <= 0f) {
            drawContent()
        } else if (p < 1f && w > 0 && h > 0) {
            val divisor = when {
                p < .075f -> 1
                p < .25f -> 2
                else -> 4
            }
            val sample = when (divisor) {
                4 -> quarter
                2 -> half
                else -> IntSize(w, h)
            }
            val sx = sample.width / size.width
            val sy = sample.height / size.height
            layer.record(size = sample) {
                scale(sx, sy, Offset.Zero) { this@onDrawWithContent.drawContent() }
            }
            layer.renderEffect = Scale203.blur(p / divisor)
            drawRect(Color(0xFF585862))
            clip.reset()
            clip.addSquircleRect(width = size.width, height = size.height,
                cornerRadius = cornerRadius.toPx() * com.aritxonly.bdfun.smoothFraction(4f * p))
            scale(1f - .1f * p) {
                clipPath(clip) {
                    scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(layer) }
                }
            }
        }
    }
}.graphicsLayer()
