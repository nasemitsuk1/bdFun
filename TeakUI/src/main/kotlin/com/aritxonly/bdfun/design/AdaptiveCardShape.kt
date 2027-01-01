package com.aritxonly.bdfun.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.teakContainerRadius
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.UnevenRoundedRectangle

val BdFunContainerRadius = 22.dp

// 边界只在样式切换或换父时变化。平时无需为每张子卡订阅可变状态。
private val LocalParentCardLevel = staticCompositionLocalOf<CardLevel?> { null }
private val parentLevels = CardLevel.entries.map { LocalParentCardLevel provides it }
private val noParent = LocalParentCardLevel provides null
private val defaultShapes = CardLevel.entries.map { AdaptiveCardShape(BdFunContainerRadius, it) }

private val homeSmallCardRadius = 18.dp
private val homeSmallCardShape = AdaptiveCardShape(homeSmallCardRadius, CardLevel.Outer)

/** 首页小卡只收紧外轮廓，主题本来更小时仍保留主题值。 */
@Composable
fun rememberHomeSmallCardShape(): AdaptiveCardShape {
    val base = teakContainerRadius(BdFunContainerRadius)
    if (base >= homeSmallCardRadius) return homeSmallCardShape
    return remember(base) { AdaptiveCardShape(base, CardLevel.Outer) }
}

/** 仅在有独立子卡的内容槽使用。直角外层和独立窗口可用 enabled=false 隔断继承。 */
@Composable
fun CardBoundary(shape: AdaptiveCardShape, enabled: Boolean = true, content: @Composable () -> Unit) {
    val parent = if (enabled) parentLevels[shape.level.ordinal] else noParent
    CompositionLocalProvider(parent, content = content)
}

/** 显式层级只用于需要脱离上层的独立边界。 */
@Composable
fun rememberCardShape(level: CardLevel? = null): AdaptiveCardShape =
    resolvedCardShape(level ?: childCardLevel(LocalParentCardLevel.current))

/** 独立缩略图没有外卡时仍使用内层半径。 */
@Composable
fun rememberMediaCardShape(): AdaptiveCardShape =
    resolvedCardShape(childCardLevel(LocalParentCardLevel.current, media = true))

@Composable
private fun resolvedCardShape(level: CardLevel): AdaptiveCardShape {
    val base = teakContainerRadius(BdFunContainerRadius)
    if (base == BdFunContainerRadius) return defaultShapes[level.ordinal]
    return remember(base, level) { AdaptiveCardShape(base, level) }
}

@Immutable
class AdaptiveCardShape internal constructor(
    base: Dp,
    internal val level: CardLevel,
) : Shape {
    private val target = targetCardRadiusDp(base.value, level)
    private val normalShape = continuousShape(target.dp)

    internal fun radius(size: Size, density: Density): Float =
        boundedCardRadiusDp(target, size.width / density.density, size.height / density.density)

    internal fun radius(size: IntSize, density: Density): Float =
        radius(Size(size.width.toFloat(), size.height.toFloat()), density)

    /** 转场在点击时读完整尺寸，屏幕坐标仍由原锚点负责。 */
    fun radiusPx(coordinates: LayoutCoordinates?, density: Density): Float {
        val size = coordinates?.takeIf { it.isAttached }?.size ?: return 0f
        return radius(size, density) * density.density
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = radius(size, density).dp
        if (r == 0.dp) return RectangleShape.createOutline(size, layoutDirection, density)
        // 只共享轮廓参数。每个图层仍按自己的实际大小生成路径。
        val shape = if (r.value == target) normalShape else continuousShape(r)
        return shape.createOutline(size, layoutDirection, density)
    }
}

private fun continuousShape(r: Dp) = UnevenRoundedRectangle(r, r, r, r, RoundedCornerStyle.Continuous)
