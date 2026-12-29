package com.aritxonly.bdfun.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import com.aritxonly.teakui.chrome.TeakMotion

/** 保留短段落的起落时间，正文和标签每多展开 1dp 增加约 0.85ms。 */
fun foldDurationMs(travelDp: Float, expanded: Boolean): Int {
    val duration = 180f + travelDp.coerceAtLeast(0f) * .85f
    return (if (expanded) duration else duration * .83f).toInt().coerceAtMost(2400)
}

val TextFoldEasing = CubicBezierEasing(0.25f, 0.08f, 0.23f, 1f)

@Composable
fun textFoldProgress(expanded: Boolean, travelDp: Float = 160f): Float {
    val duration = if (!TeakMotion.enabled) 0 else foldDurationMs(travelDp, expanded)
    return animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(duration, easing = TextFoldEasing),
        label = "textFold",
    ).value
}
