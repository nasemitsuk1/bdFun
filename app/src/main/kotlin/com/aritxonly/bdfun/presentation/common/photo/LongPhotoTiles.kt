package com.aritxonly.bdfun.ui

import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil.imageLoader
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class PhotoStrip(val top: Int, val bottom: Int, val height: Int, val image: ImageBitmap)

/** 复用 Coil 的原图缓存。只解码屏幕附近的条带，滑动期间下层预览始终可见。 */
@OptIn(coil.annotation.ExperimentalCoilApi::class)
@Composable
internal fun LongPhotoTiles(key: String, page: PhotoViewerPageState, viewport: IntSize, widthZoom: Float) {
    val cache = LocalContext.current.imageLoader.diskCache ?: return
    val strip by produceState<PhotoStrip?>(null, key, viewport, widthZoom) {
        value = null
        withContext(Dispatchers.IO) {
            try {
                cache.openSnapshot(key)?.use { snapshot ->
                    val decoder = BitmapRegionDecoder.newInstance(snapshot.data.toFile().absolutePath)
                    try {
                        val width = decoder.width
                        val height = decoder.height
                        val options = BitmapFactory.Options().apply {
                            inSampleSize = 1
                            while (width / inSampleSize >= viewport.width * 2) inSampleSize *= 2
                        }
                        val step = (height / widthZoom / 2).roundToInt().coerceAtLeast(1)
                        snapshotFlow {
                            val zoom = page.zoom
                            val center = (.5f - page.pan.y / (viewport.height * zoom)) * height
                            if (zoom >= widthZoom * .95f) (center / step).toInt() else -1
                        }.collect { index ->
                            if (index < 0) {
                                value = null
                                return@collect
                            }
                            val top = ((index - 2) * step).coerceAtLeast(0)
                            val bottom = ((index + 3) * step).coerceAtMost(height)
                            if (bottom <= top) return@collect
                            val bitmap = decoder.decodeRegion(Rect(0, top, width, bottom), options)
                            if (bitmap != null) value = PhotoStrip(top, bottom, height, bitmap.asImageBitmap())
                        }
                    } finally {
                        decoder.recycle()
                    }
                }
            } catch (_: IOException) {
                // 格式不支持局部解码或缓存已淘汰时继续使用 Coil 预览。
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val tile = strip ?: return@Canvas
        val scale = page.zoom
        val width = size.width * scale / widthZoom
        val height = size.height * scale
        val left = center.x + page.pan.x - width / 2
        val top = center.y + page.pan.y + height * (tile.top.toFloat() / tile.height - .5f)
        val span = height * (tile.bottom - tile.top) / tile.height
        drawImage(tile.image, dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
            dstSize = IntSize(width.roundToInt(), span.roundToInt()))
    }
}
