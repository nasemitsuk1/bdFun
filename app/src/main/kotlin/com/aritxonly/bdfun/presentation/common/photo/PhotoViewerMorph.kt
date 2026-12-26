package com.aritxonly.bdfun.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.asAndroidPath
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import androidx.compose.ui.unit.Dp

/**
 * 一帧「比例展开」的结果。
 *
 * 和单纯缩放不同，这里把两件事分开：
 * - clip 矩形：从缩略图矩形插值到全屏里图片的实际矩形；
 * - imageScale：从「铺满缩略图框」的裁切倍率插值到 1（完整可见）。
 *
 * p=0 时，图片被放大到刚好铺满缩略图框，再裁掉框外的部分——画面和卡片上看到的
 * Crop 完全一致；p=1 时倍率为 1、裁剪框就是图片矩形，完整图可见。中间过程中
 * 被裁掉的内容会自然展开，不会变形（倍率始终是等比的）。
 */
internal data class PhotoMorphFrame(
    val clipLeft: Float,
    val clipTop: Float,
    val clipWidth: Float,
    val clipHeight: Float,
    val imageWidth: Float,
    val imageHeight: Float,
    val imageCenterX: Float,
    val imageCenterY: Float,
    val imageScale: Float,
    val cornerRadius: Float,
)

internal fun photoMorphFrame(
    progress: Float,
    originX: Float,
    originY: Float,
    originWidth: Float,
    originHeight: Float,
    screenWidth: Float,
    screenHeight: Float,
    imageAspect: Float,
    originRadius: Float,
): PhotoMorphFrame {
    val p = progress.coerceIn(0f, 1f)
    val aspect = if (imageAspect > 0f) imageAspect else screenWidth / screenHeight
    // 全屏里图片的实际矩形（Contain）
    val long = aspect < .2f && screenWidth / screenHeight > aspect
    val imageWidth = if (!long && screenWidth / screenHeight > aspect) screenHeight * aspect else screenWidth
    val imageHeight = imageWidth / aspect
    val imageLeft = (screenWidth - imageWidth) / 2f
    val imageTop = if (long) 0f else (screenHeight - imageHeight) / 2f

    val startWidth = if (originWidth > 1f) originWidth else screenWidth
    val startHeight = if (originHeight > 1f) originHeight else screenHeight
    val startCenterX = originX + startWidth / 2f
    val startCenterY = originY + startHeight / 2f
    val endCenterX = imageLeft + imageWidth / 2f
    val endCenterY = imageTop + imageHeight / 2f

    // p=0 需要铺满缩略图框，取两个方向里更大的那个倍率
    val coverScale = maxOf(startWidth / imageWidth, startHeight / imageHeight)
    val scale = coverScale + (1f - coverScale) * p

    val centerX = startCenterX + (endCenterX - startCenterX) * p
    val centerY = startCenterY + (endCenterY - startCenterY) * p
    val clipWidth = startWidth + (imageWidth - startWidth) * p
    val clipHeight = startHeight + (minOf(imageHeight, screenHeight) - startHeight) * p

    return PhotoMorphFrame(
        clipLeft = centerX - clipWidth / 2f,
        clipTop = if (long) originY * (1f - p) else centerY - clipHeight / 2f,
        clipWidth = clipWidth,
        clipHeight = clipHeight,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        imageCenterX = centerX,
        imageCenterY = centerY,
        imageScale = scale,
        cornerRadius = (originRadius * (1f - p)).coerceAtLeast(0f),
    )
}

/** 只在尺寸、锚点或原图比例变化时计算端点。每帧直接变换同一个图片图层。 */
internal fun Modifier.photoOneTake(
    view: PhotoViewerTransitionState, source: Rect?, radius: Float, aspect: Float, deviceCornerRadius: Dp,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val anchor = source?.takeIf { !it.isEmpty && it.overlaps(Rect(0f, 0f, w, h)) }
    val start = anchor ?: Rect(w * .38f, h * .38f, w * .62f, h * .62f)
    val first = photoMorphFrame(0f, start.left, start.top, start.width, start.height, w, h, aspect, radius)
    val last = photoMorphFrame(1f, start.left, start.top, start.width, start.height, w, h, aspect, radius)
    val corners = androidx.compose.ui.graphics.Path()
    val path = corners.asAndroidPath()
    // 过渡中点的圆角对齐屏幕物理圆角；方屏时为 0。
    val midRadius = (deviceCornerRadius.toPx() - first.cornerRadius * .5f).coerceAtLeast(0f)
    onDrawWithContent {
        val p = view.progress.floatValue.coerceIn(0f, 1f)
        if (p >= 1f) {
            drawContent()
        } else if (p > 0f) {
            val q = 1f - p
            val x = first.imageCenterX * q + last.imageCenterX * p
            val y = first.imageCenterY * q + last.imageCenterY * p
            val scale = first.imageScale * q + p
            val r = first.cornerRadius * q + midRadius * (4f * p * q)
            val canvas = drawContext.canvas.nativeCanvas
            val save = canvas.save()
            try {
                path.rewind()
                // 常规浏览贴着图片收圆角，手动旋转或放大时保留已经可见的完整区域。
                val fit = view.zoom <= 1.01f && view.rotationQuarter % 4 == 0
                val left = if (fit) last.clipLeft else 0f
                val top = if (fit) last.clipTop else 0f
                val width = start.width * q + (w - 2f * left) * p
                val height = start.height * q + (h - 2f * top) * p
                corners.addSquircleRect(width, height, cornerRadius = minOf(r, width / 2, height / 2))
                path.offset(start.left * q + left * p, start.top * q + top * p)
                canvas.clipPath(path)
                canvas.translate(x - last.imageCenterX * scale, y - last.imageCenterY * scale)
                canvas.scale(scale, scale)
                drawContent()
            } finally {
                canvas.restoreToCount(save)
            }
        }
    }
}
