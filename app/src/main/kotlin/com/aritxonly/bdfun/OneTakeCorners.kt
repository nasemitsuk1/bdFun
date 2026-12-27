package com.aritxonly.bdfun

import android.view.RoundedCorner
import android.view.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp

/** 屏幕物理圆角；方屏、模拟器或窗口未上报时为 0。 */
internal fun WindowInsets?.deviceCornerRadiusPx(): Float {
    val insets = this ?: return 0f
    return listOf(
        RoundedCorner.POSITION_TOP_LEFT,
        RoundedCorner.POSITION_TOP_RIGHT,
        RoundedCorner.POSITION_BOTTOM_LEFT,
        RoundedCorner.POSITION_BOTTOM_RIGHT,
    ).maxOf { insets.getRoundedCorner(it)?.radius ?: 0 }.toFloat()
}

@Composable
internal fun deviceCornerRadius(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    return with(density) { view.rootWindowInsets.deviceCornerRadiusPx().toDp() }
}
