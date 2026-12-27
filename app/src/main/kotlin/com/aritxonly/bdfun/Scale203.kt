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
