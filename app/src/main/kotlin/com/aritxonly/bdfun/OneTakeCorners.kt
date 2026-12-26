package com.aritxonly.bdfun

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.RoundedCorner
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.squircle.addSquircleRect

/** 两层共用一条 MIUIX 路径，预览、取消和正常返回只改变进度。 */
internal class OneTakeCorners : ViewOutlineProvider() {
    private val path = Path()
    private val native = path.asAndroidPath()

    fun update(width: Int, height: Int, radius: Float) {
        native.rewind()
        val w = width.toFloat()
        val h = height.toFloat()
        if (radius <= .5f) native.addRect(0f, 0f, w, h, android.graphics.Path.Direction.CW)
        else path.addSquircleRect(width = w, height = h, cornerRadius = minOf(radius, w / 2f, h / 2f))
    }

    override fun getOutline(view: View, out: Outline) = out.setPath(native)
}

/** 从已有的 PixelCopy 位图采样一次。只保存三个颜色，避免再做一次全屏模糊。 */
internal fun Bitmap.edgeTones(): IntArray = IntArray(3) { band ->
    var r = 0
    var g = 0
    var b = 0
    for (row in 0 until 4) {
        val y = height * (band * 8 + row * 2 + 1) / 24
        for (col in 0 until 12) {
            val pixel = getPixel(width * (col * 2 + 1) / 24, y)
            r += Color.red(pixel)
            g += Color.green(pixel)
            b += Color.blue(pixel)
        }
    }
    Color.rgb(16 + r / 96, 16 + g / 96, 18 + b / 96)
}

internal fun IntArray.edgeFill() = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, this)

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
