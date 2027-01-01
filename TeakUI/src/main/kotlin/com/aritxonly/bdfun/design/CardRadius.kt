package com.aritxonly.bdfun.design

import kotlin.math.floor
import kotlin.math.roundToInt

/** 只计独立可见的边界，贴边封面直接沿用外卡的裁剪。
 * 内卡按全局半径的 80% 换算，再下一层取 80% 的 80%，保证同层一致。
 */
enum class CardLevel(internal val factor: Float) {
    Outer(1f),
    Inner(0.8f),
    Nested(0.64f);

    internal val child: CardLevel get() = if (this == Outer) Inner else Nested
}

internal fun childCardLevel(parent: CardLevel?, media: Boolean = false): CardLevel =
    parent?.child ?: if (media) CardLevel.Inner else CardLevel.Outer

internal fun targetCardRadiusDp(base: Float, level: CardLevel): Float =
    if (base.isFinite() && base > 0f) (base * level.factor * 2).roundToInt() / 2f else 0f

/** 同层容器只取主题与层级，最终取整到 0.5dp。
 * 极小卡片的半径不超过短边 40%，左右两角间至少保留短边的五分之一。
 */
internal fun boundedCardRadiusDp(target: Float, width: Float, height: Float): Float {
    if (!width.isFinite() || !height.isFinite()) return 0f
    val short = minOf(width, height)
    if (short <= 0f) return 0f
    return minOf(target, floor(short * 0.8f) / 2f)
}
