package com.aritxonly.rotanim.preview

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure math port of the viewport/crop/rotation part of
 * com.android.wm.shell.common.transition.ScreenRotationAnimationImpl
 * (HyperOS 4.0.8, /system_ext/framework/Miui-WindowManager-Shell.jar).
 *
 * All geometry is expressed in the 1220 x 2656 (short side x long side) stage.
 * Layer types match the framework:
 *   1 = TYPE_APP        -> old screenshot layer (exit)
 *   2 = TYPE_BACKGROUND -> new app layer (enter)
 *   3 = TYPE_SCREEN_SHOT-> optional screen-shot layer
 */

internal const val LAYER_TYPE_APP = 1
internal const val LAYER_TYPE_BACKGROUND = 2
internal const val LAYER_TYPE_SCREEN_SHOT = 3

internal const val ANIM_TOP_VIDEO = 1
internal const val ANIM_CENTER_TOP_VIDEO = 2
internal const val ANIM_CENTER_VIDEO = 3
internal const val ANIM_CENTER = 4
internal const val ANIM_UI = 5

internal data class Bounds(
    var x: Float = 0f,
    var y: Float = 0f,
    var width: Float = 0f,
    var height: Float = 0f,
) {
    fun isEmpty(): Boolean = x == 0f && y == 0f && width == 0f && height == 0f

    override fun toString(): String = "($x,$y,${width}x$height)"
}

data class LayerFrame(
    val rotation: Float,
    val tx: Float,
    val ty: Float,
    val scaleX: Float,
    val scaleY: Float,
    val clipLeft: Int,
    val clipTop: Int,
    val clipRight: Int,
    val clipBottom: Int,
)

internal class RotationLayerMath(
    private val stageW: Int,
    private val stageH: Int,
    private val originRotation: Int,
    private val currentRotation: Int,
    private val layerType: Int,
) {
    private val red = MovieClip()
    private val finalRed = MovieClip()
    val verRed = Bounds()
    val horRed = Bounds()
    private var animationType = ANIM_CENTER
    private var statusBarHeight = 0
    private var isLetterboxedForDisplayCutout = false
    private var xScale = 1f
    private var yScale = 1f
    private var left = 0
    private var top = 0
    private var right = 0
    private var bottom = 0
    private var xOffset = 0f
    private var yOffset = 0f
    private val aspectRatio = 1.7777778f

    /**
     * Mirrors ScreenRotationRotateAnimation.updateAnimationTypeAndInfo() followed by
     * initialize() -> calculateRed(). Call this before compute().
     */
    fun configure(animationType: Int, statusBarHeight: Int, letterboxed: Boolean) {
        this.animationType = animationType
        this.statusBarHeight = statusBarHeight
        this.isLetterboxedForDisplayCutout = letterboxed
        calculateRed()
    }

    /** Optional override populated on the system side through WMS.setContiguousRegion(). */
    fun setStartRedBounds(x: Float, y: Float, width: Float, height: Float) {
        setRedBounds(x, y, width, height)
    }

    private fun calculateRed() {
        if (!horRed.isEmpty() && !verRed.isEmpty()) return
        val w = stageW
        val h = stageH
        val ar = aspectRatio
        when (animationType) {
            ANIM_TOP_VIDEO -> {
                horRed.height = w.toFloat()
                horRed.width = w * ar
                horRed.x = if (isLetterboxedForDisplayCutout) {
                    ((h - statusBarHeight - horRed.width) / 2f) + statusBarHeight
                } else {
                    (h - horRed.width) / 2f
                }
                horRed.y = 0f
                verRed.width = w.toFloat()
                verRed.height = w / ar
                verRed.x = 0f
                verRed.y = statusBarHeight.toFloat()
            }
            ANIM_CENTER_TOP_VIDEO -> {
                horRed.height = w.toFloat()
                horRed.width = w * ar
                horRed.x = if (isLetterboxedForDisplayCutout) {
                    ((h - statusBarHeight - horRed.width) / 2f) + statusBarHeight
                } else {
                    (h - horRed.width) / 2f
                }
                horRed.y = 0f
                verRed.width = w.toFloat()
                verRed.height = w / ar
                verRed.x = 0f
                verRed.y = (h - verRed.height) * 0.35f
            }
            ANIM_CENTER_VIDEO -> {
                horRed.height = w.toFloat()
                horRed.width = w * ar
                horRed.x = if (isLetterboxedForDisplayCutout) {
                    ((h - statusBarHeight - horRed.width) / 2f) + statusBarHeight
                } else {
                    (h - horRed.width) / 2f
                }
                horRed.y = 0f
                verRed.width = w.toFloat()
                verRed.height = w / ar
                verRed.x = 0f
                verRed.y = (h - verRed.height) / 2f
            }
            ANIM_CENTER -> {
                horRed.height = w.toFloat()
                horRed.width = w.toFloat()
                horRed.x = (h - w) / 2f
                horRed.y = 0f
                verRed.width = w.toFloat()
                verRed.height = w.toFloat()
                verRed.x = 0f
                verRed.y = (h - w) / 2f
            }
            ANIM_UI -> {
                // Original code uses mStageW for BOTH dimensions.
                horRed.height = w.toFloat()
                horRed.width = w.toFloat()
                horRed.x = 0f
                horRed.y = 0f
                verRed.width = w.toFloat()
                verRed.height = w.toFloat()
                verRed.x = 0f
                verRed.y = 0f
            }
        }
    }

    private fun setRedBounds(rectX: Float, rectY: Float, rectW: Float, rectH: Float) {
        if (currentRotation == 1 || currentRotation == 3) {
            verRed.width = rectW
            verRed.height = rectH
            verRed.x = rectX
            verRed.y = rectY
            val ratio = rectW / rectH
            val screenRatio = stageH.toFloat() / stageW
            if (ratio <= screenRatio) {
                val width = (stageW / rectH) * rectW
                horRed.width = width
                horRed.height = stageW.toFloat()
                horRed.x = (stageH - width) / 2f
                horRed.y = 0f
            } else {
                val height = (stageH * rectH) / rectW
                horRed.width = stageH.toFloat()
                horRed.height = height
                horRed.x = 0f
                horRed.y = (stageW - height) / 2f
            }
        } else {
            horRed.width = rectW
            horRed.height = rectH
            horRed.x = rectX
            horRed.y = rectY
            val ratio = rectW / rectH
            val screenRatio = stageW.toFloat() / stageH
            if (ratio >= screenRatio) {
                val height = (stageW / rectW) * rectH
                verRed.width = stageW.toFloat()
                verRed.height = height
                verRed.x = 0f
                verRed.y = (stageH - height) / 2f
            } else {
                val width = (stageH * rectW) / rectH
                verRed.height = stageH.toFloat()
                verRed.width = width
                verRed.x = (stageW - width) / 2f
                verRed.y = 0f
            }
        }
    }

    /** f is ALREADY interpolated (spring output, may slightly exceed 1). */
    fun compute(f: Float): LayerFrame {
        updateTransformation(f)
        updateEachLayerTransform(f)
        return LayerFrame(
            rotation = finalRed.rotation,
            tx = finalRed.x + xOffset,
            ty = finalRed.y + yOffset,
            scaleX = xScale,
            scaleY = yScale,
            clipLeft = left,
            clipTop = top,
            clipRight = right,
            clipBottom = bottom,
        )
    }

    private fun lerp(f: Float, a: Float, b: Float): Float = (b - a) * f + a

    private fun cosd(deg: Float): Float = cos(deg * 0.017453292519943295).toFloat()

    private fun sind(deg: Float): Float = sin(deg * 0.017453292519943295).toFloat()

    private fun calPoint(f: Float, base: Float, end: Float, angleBase: Float, angleEnd: Float): Pair<Float, Float> {
        val radius = lerp(f, base, end)
        val angle = lerp(f, angleBase, angleEnd)
        return Pair(
            cosd(angle) * radius + stageW * 0.5f,
            stageH * 0.5f - radius * sind(angle),
        )
    }

    private fun rotate(x: Float, y: Float, deg: Float): Pair<Float, Float> {
        return Pair(cosd(deg) * x - sind(deg) * y, y * cosd(deg) + x * sind(deg))
    }

    private fun updateTransformation(f: Float) {
        var value = f
        val o = originRotation
        val c = currentRotation
        if ((o == 3 && c == 0) || (o == 1 && c == 2)) {
            value -= 1f
        } else if ((o == 0 && c == 3) || (o == 2 && c == 1)) {
            value = -value
        } else if ((o == 1 && c == 0) || (o == 3 && c == 2)) {
            value = 1f - value
        }
        val clamped = min(1f, max(-1f, value))
        val root = sqrt(2f) * (stageH / 2f - stageW / 2f)
        val point: Pair<Float, Float>
        val angleSign: Float
        if (clamped >= 0f) {
            val a = abs(clamped)
            point = calPoint(a, 0f, root, 225f, 135f)
            angleSign = 90f
        } else {
            val a = abs(clamped)
            point = calPoint(a, 0f, root, -135f, -45f)
            angleSign = -90f
        }
        val f2 = angleSign * abs(clamped)
        val r = rotate(-stageW / 2f, -stageH / 2f, f2)
        red.x = point.first + r.first
        red.y = point.second + r.second
        red.rotation = f2
        if ((o == 3 && c == 0) || (o == 1 && c == 2) || (o == 1 && c == 0) || (o == 3 && c == 2)) {
            finalRed.x = red.x
            finalRed.y = red.y
            finalRed.rotation = red.rotation
        } else if ((o == 0 && c == 3) || (o == 2 && c == 1)) {
            finalRed.rotation = f2 + 90f
            finalRed.x = stageH - red.y
            finalRed.y = red.x
        } else if ((o == 0 && c == 1) || (o == 2 && c == 3)) {
            finalRed.rotation = f2 - 90f
            finalRed.x = red.y
            finalRed.y = stageW - red.x
        }
    }

    private fun updateEachLayerTransform(f: Float) {
        val d = finalRed.rotation
        val animatedW = lerp(f, stageW.toFloat(), stageH.toFloat()).toInt()
        val animatedH = lerp(f, stageH.toFloat(), stageW.toFloat()).toInt()
        val w = stageW
        val h = stageH
        val vr = verRed
        val hr = horRed
        val t = layerType
        val empty = vr.isEmpty() || hr.isEmpty()

        if (currentRotation != 1 && currentRotation != 3) {
            // Final orientation: portrait
            if (empty) {
                if (t == LAYER_TYPE_APP) {
                    val v = lerp(f, 1f, h.toFloat() / w)
                    yScale = v
                    xScale = v
                    left = 0
                    top = (((h * v) - animatedH) / (v * 2f)).toInt()
                    right = w
                    bottom = ((animatedH / v) + top).toInt()
                    xOffset = -cosd(d) * top * xScale
                    yOffset = -sind(d) * top * yScale
                }
                if (t == LAYER_TYPE_BACKGROUND) {
                    val v = animatedH.toFloat() / w
                    yScale = v
                    xScale = v
                    left = 0
                    top = (((h * v) - animatedW) / (2f * v)).toInt()
                    right = w
                    bottom = ((animatedW / v) + top).toInt()
                    xOffset = sind(d) * top * xScale
                    yOffset = -cosd(d) * top * yScale
                }
                if (t == LAYER_TYPE_SCREEN_SHOT) {
                    left = 0
                    top = 0
                    right = animatedH
                    bottom = animatedW
                }
                return
            }
            val v5 = lerp(f, hr.width / vr.width, 1f)
            val v6 = lerp(f, hr.height / vr.height, 1f)
            val cd = cosd(d)
            val sd = sind(d)
            val tmpX = hr.x - ((vr.x * hr.width) / vr.width)
            val tmpY = ((vr.y * hr.height) / vr.height) - hr.y
            val p7 = cd * lerp(f, tmpX, 0f)
            val p8 = (sd * lerp(f, tmpY, 0f)) + p7
            val p9 = sind(d) * lerp(f, tmpX, 0f)
            val p10 = p9 - (cosd(d) * lerp(f, tmpY, 0f))
            if (t == LAYER_TYPE_BACKGROUND) {
                xScale = v5
                yScale = v6
                left = lerp(f, ((vr.x * hr.width) / vr.width) + (-hr.x), 0f).toInt()
                val tmpTop = (lerp(f, tmpY, 0f) / v6).toInt()
                top = tmpTop
                right = (animatedH / xScale).toInt() + left
                bottom = (animatedW / yScale).toInt() + tmpTop
                xOffset = p8
                yOffset = p10
            }
            if (t == LAYER_TYPE_APP) {
                xScale = (vr.width * v5) / hr.width
                yScale = (vr.height * v6) / hr.height
                val root = sqrt((yScale * cd) * (yScale * cd) + (sind(d) * xScale) * (sind(d) * xScale))
                left = (lerp(f, 0f, ((-vr.y) * hr.height / vr.height) + hr.y) / v5).toInt()
                val rawLeft = tmpX - (lerp(f, tmpX, 0f) / root)
                top = rawLeft.toInt()
                right = (animatedW / xScale).toInt() + left
                bottom = (animatedH / yScale).toInt() + top
                xOffset = (((hr.x * xScale) - (vr.x * v5)) * (-cd)) -
                    (((vr.y * v5) - (hr.y * xScale)) * sind(d)) + p8
                yOffset = (((vr.y * v6) - (hr.y * yScale)) * cd) +
                    (((hr.x * yScale) - (vr.x * v6)) * (-sind(d))) + p10
            }
            if (t == LAYER_TYPE_SCREEN_SHOT) {
                left = 0
                top = 0
                right = animatedH
                bottom = animatedW
            }
            return
        }

        // Final orientation: landscape
        if (empty) {
            if (t == LAYER_TYPE_APP) {
                val v = animatedW.toFloat() / w
                yScale = v
                xScale = v
                left = (((h * v) - animatedH) / (v * 2f)).toInt()
                top = 0
                right = ((animatedH / v) + left).toInt()
                bottom = w
                xOffset = sind(d) * left * yScale
                yOffset = -cosd(d) * left * xScale
            }
            if (t == LAYER_TYPE_BACKGROUND) {
                val v = lerp(f, h.toFloat() / w, 1f)
                yScale = v
                xScale = v
                left = (((h * v) - animatedW) / (2f * v)).toInt()
                top = 0
                right = ((animatedW / v) + left).toInt()
                bottom = w
                xOffset = -cosd(d) * left * xScale
                yOffset = -sind(d) * left * yScale
            }
            if (t == LAYER_TYPE_SCREEN_SHOT) {
                left = 0
                top = 0
                right = animatedW
                bottom = animatedH
            }
            return
        }

        val v14 = lerp(f, 1f, hr.width / vr.width)
        val v15 = lerp(f, 1f, hr.height / vr.height)
        val cd = cosd(d)
        val sd = sind(d)
        val tmpX = hr.x - ((vr.x * hr.width) / vr.width)
        val tmpY = ((vr.y * hr.height) / vr.height) - hr.y
        val p16 = cd * lerp(f, 0f, tmpX)
        val p17 = (sd * lerp(f, 0f, tmpY)) + p16
        val p18 = sind(d) * lerp(f, 0f, tmpX)
        val p19 = p18 - (cosd(d) * lerp(f, 0f, tmpY))
        if (t == LAYER_TYPE_APP) {
            xScale = v14
            yScale = v15
            if (d >= 0f) {
                left = ((h - (animatedH / v15)) - (lerp(f, 0f, tmpY) / yScale)).toInt()
            } else {
                left = (lerp(f, 0f, tmpY) / yScale).toInt()
            }
            top = lerp(f, 0f, ((vr.x * hr.width) / vr.width) - hr.x).toInt()
            right = (animatedH / yScale).toInt() + left
            bottom = (animatedW / xScale).toInt() + top
            xOffset = p17
            yOffset = p19
        }
        if (t == LAYER_TYPE_BACKGROUND) {
            yScale = (vr.height * v15) / hr.height
            xScale = (vr.width * v14) / hr.width
            val sq = sqrt((cosd(d) * xScale) * (cosd(d) * xScale) + (sind(d) * yScale) * (sind(d) * yScale))
            left = (tmpX - (lerp(f, 0f, tmpX) / sq)).toInt()
            top = (lerp(f, hr.y - ((vr.y * hr.height) / vr.height), 0f) / v15).toInt()
            right = (animatedW / xScale).toInt() + left
            bottom = (animatedH / sq).toInt() + top
            xOffset = (((hr.x * xScale) - (vr.x * v14)) * (-cosd(d))) -
                (((vr.y * v14) - (hr.y * xScale)) * sind(d)) + p17
            yOffset = (((vr.y * v15) - (hr.y * yScale)) * cosd(d)) +
                (((hr.x * yScale) - (vr.x * v15)) * (-sind(d))) + p19
        }
        if (t == LAYER_TYPE_SCREEN_SHOT) {
            left = 0
            top = 0
            right = animatedW
            bottom = animatedH
        }
    }

    private data class MovieClip(
        var x: Float = 0f,
        var y: Float = 0f,
        var rotation: Float = 0f,
    )
}
