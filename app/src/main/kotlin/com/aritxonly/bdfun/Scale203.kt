package com.aritxonly.bdfun

import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import kotlin.math.*

// XiaomiOneTake / ScaleUpDownView.applyFrame 与 Spring.value，单位为秒。
internal object Scale203 {
    const val OPEN = 247f
    const val CLOSE = 305f
    const val DAMPING = 0.9f
    const val OPEN_MS = 400L
    const val CLOSE_MS = 360L
    fun spec(open: Boolean) = spring<Float>(DAMPING, if (open) OPEN else CLOSE, visibilityThreshold = 0.002f)

    fun travel(seconds: Float, open: Boolean): Float {
        val t = seconds.coerceAtLeast(0f) * sqrt(if (open) OPEN else CLOSE)
        val d = sqrt(1f - DAMPING * DAMPING)
        return (1f - exp(-DAMPING * t) * (cos(d * t) + DAMPING / d * sin(d * t))).coerceIn(0f, 1f)
    }

    // 窗口单独调速，保留图片查看器的时间轴。末帧精确铺满，避免切回真实页面时跳动。
    const val WINDOW_OPEN_MS = 360L
    private val windowEnd = travel(WINDOW_OPEN_MS * .0011f, true)
    fun windowOpen(seconds: Float) = (travel(seconds * 1.1f, true) / windowEnd).coerceIn(0f, 1f)

    // 普通窗口约 360ms 收完尺寸，其后只保留中心回位。图片查看器和唱片沿用原时长。
    const val WINDOW_CLOSE_MS = 560L
    private const val TURN = .36f

    // 前段轻起步，中段加速。到回弹顶点时与后段的时间和速度连续。
    fun closeTime(seconds: Float): Float {
        if (seconds >= TURN) return seconds
        val u = seconds.coerceAtLeast(0f) / TURN
        return seconds * u * (2f - u)
    }

    fun closeRemaining(seconds: Float): Float =
        if (seconds >= TURN) 0f else 1f - travel(closeTime(seconds), false)

    // 首次越过落点的幅度为行程的 1%。最后 120ms 平滑收尾，避免末帧突然截断。
    const val OVERSHOOT = .01f
    private val decay = -ln(OVERSHOOT)
    fun centerRemaining(seconds: Float): Float {
        if (seconds >= WINDOW_CLOSE_MS / 1000f) return 0f
        val phase = closeTime(seconds) / TURN
        val angle = PI.toFloat() * phase
        val response = exp(-decay * phase) * (cos(angle) + decay / PI.toFloat() * sin(angle))
        return response * (1f - smoothFraction((seconds - .44f) / .12f))
    }

    // 横向先于纵向展开、稍迟收拢。接近落点时差值衰减到零，避免回弹拐弯。
    fun horizontalCenter(p: Float) = p + .52f * p * p * (1f - p)
    fun widthProgress(p: Float) = p + .14f * p * (1f - p)
    fun heightProgress(p: Float) = p - .08f * p * (1f - p)

    fun circularRemaining(seconds: Float): Float {
        val tail = smoothFraction((seconds - .16f) / .104f)
        return (1f - travel(seconds * 1.1f, false)) * (1f - tail)
    }

    private val effects = arrayOfNulls<BlurEffect>(41)
    fun blur(progress: Float): BlurEffect? {
        val radius = (40f * progress).roundToInt().coerceIn(0, 40)
        if (radius == 0) return null
        return effects[radius] ?: BlurEffect(radius.toFloat(), radius.toFloat(), TileMode.Clamp)
            .also { effects[radius] = it }
    }

    fun fade(seconds: Float): Float {
        val t = seconds.coerceAtLeast(0f) * sqrt(4407f)
        return 1f - (1f + t) * exp(-t)
    }
}

internal fun smoothFraction(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
