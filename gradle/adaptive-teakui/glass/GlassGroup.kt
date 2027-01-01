package com.aritxonly.teakui.material

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import top.yukonga.miuix.kmp.blur.Backdrop

/** 只录制正文图层引用。HWUI 更新其内容时，所有消费者仍读到同一帧。 */
internal class GlassGroup(
    val key: GlassSource,
    val region: GlassRegion,
) {
    val divisor = if (key.halfSize) 2 else 1
    private var users = 0
    private var layer: GraphicsLayer? = null

    fun retain() { users++ }

    fun release() {
        if (--users != 0) return
        layer?.let { key.context.releaseGraphicsLayer(it) }
        layer = null
    }

    fun texture(scope: DrawScope): GraphicsLayer? {
        if (users == 0) return null
        layer?.let { return it }
        val buffer = key.context.createGraphicsLayer()
        // Auto 会在每个消费者内重放整个正文，必须让区域自身成为离屏层。
        buffer.compositingStrategy = CompositingStrategy.Offscreen
        buffer.clip = true
        val size = IntSize(sampleExtent(region.width, divisor), sampleExtent(region.height, divisor))
        buffer.record(scope, scope.layoutDirection, size) {
            scale(1f / divisor, Offset.Zero) {
                translate(-region.left.toFloat(), -region.top.toFloat()) {
                    drawLayer(key.source.graphicsLayer)
                }
            }
        }
        layer = buffer
        return buffer
    }
}

internal class GlassReader(
    private val group: GlassGroup,
    private val padding: Int,
) : Backdrop by group.key.source {
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        val source = group.key.source.backdropCoordinates ?: return
        if (coordinates == null || !coordinates.isAttached) return
        val p = if (layerBlock == null && source.findRootCoordinates() === coordinates.findRootCoordinates()) {
            source.localPositionOf(coordinates, Offset.Zero)
        } else Offset(-1f, -1f)
        val region = group.region
        // 渐进模糊会按不同倍率多次读取，覆盖范围始终用原控件尺寸判断。
        val fits = region.covers(p.x, p.y, coordinates.size.width, coordinates.size.height,
            padding, source.size.width, source.size.height)
        // 渐进模糊的清晰端必须回读原图，不能用缩略图放大代替。
        val texture = if (fits && downscaleFactor >= group.divisor) group.texture(this) else null
        if (texture == null) {
            // 位移可以早于布局通知，越界的一帧直接交还原链。
            with(group.key.source) {
                this@drawBackdrop.drawBackdrop(density, coordinates, layerBlock, downscaleFactor)
            }
            return
        }
        translate((region.left - p.x) / downscaleFactor, (region.top - p.y) / downscaleFactor) {
            scale(group.divisor / downscaleFactor, Offset.Zero) { drawLayer(texture) }
        }
    }
}
