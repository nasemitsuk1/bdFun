package com.aritxonly.bdfun.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RuntimeShader
import android.os.SystemClock
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class WaveAnchor {
    var coordinates: LayoutCoordinates? = null
    fun center(): Offset? = coordinates?.takeIf { it.isAttached }?.let {
        it.localToWindow(Offset(it.size.width / 2f, it.size.height / 2f))
    }
}

// 在窗口叠层绘制，避免元数据缓存层、列表内边距截断波纹。仅跟随点赞按钮。
@Composable
internal fun LikeRipple(state: VideoActionPressStateHolder, activity: Activity?, anchor: WaveAnchor) {
    val decor = activity?.window?.decorView as? ViewGroup ?: return
    val view = remember(decor, anchor) { LikeRippleView(decor, anchor, state.rippleBurst) }
    DisposableEffect(view) { onDispose { decor.overlay.remove(view) } }
    val held = state.rippleHolding || state.awaitingTriple
    val burst = state.rippleBurst
    SideEffect { view.update(held, burst, activity) }
}

private class LikeRippleView(
    private val host: ViewGroup,
    private val anchor: WaveAnchor,
    private var lastBurst: Int,
) : View(host.context) {
    private val radius = (84f * resources.displayMetrics.density).roundToInt()
    private val hostPosition = IntArray(2)

    private fun place(): Boolean {
        val like = anchor.center() ?: return false
        host.getLocationInWindow(hostPosition)
        val top = like.y.roundToInt() - radius - hostPosition[1]
        val left = like.x.roundToInt() - radius - hostPosition[0]
        layout(left, top, left + 2 * radius, top + 2 * radius)
        return true
    }

    private val emptyPage by lazy { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).linearShader() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var particles: LikeWaveParticles? = null
    private var lens: RuntimeShader? = null
    private var loading: Job? = null
    private var generation = 0
    private var holding = false
    private var started = 0L
    private var released = 0L
    private var completed = false

    fun update(pressed: Boolean, burst: Int, activity: Activity?) {
        if (burst != lastBurst) {
            lastBurst = burst
            completed = true
        }
        // 三连成功只改变松手后的收尾方式，不重置动画时间或重新抓图。
        if (pressed == holding) return
        holding = pressed
        val now = SystemClock.uptimeMillis()
        if (pressed) {
            if (!place()) return
            if (parent == null) host.overlay.add(this)
            completed = false
            started = now
            released = 0L
            val token = ++generation
            snapshot = null
            paint.shader = null
            invalidate()
            if (activity != null) postOnAnimation {
                if (token == generation && isAttachedToWindow) capture(activity, token)
            }
            if (particles == null && loading?.isActive != true) {
                loading = CoroutineScope(Dispatchers.Main.immediate).launch {
                    val (dots, shader) = withContext(Dispatchers.Default) {
                        val assets = LikeWaveAssets(context.assets)
                        LikeWaveParticles(assets.particles) to runCatching { assets.shader() }
                            .onFailure { android.util.Log.w("LikeRipple", "水波着色器不可用", it) }
                            .getOrNull()
                    }
                    particles = dots
                    lens = shader
                    bindSnapshot()
                    invalidate()
                }
            }
        } else {
            released = now
            invalidate()
        }
    }

    private var snapshot: Bitmap? = null
    private var cropX = 0f
    private var cropY = 0f

    private fun capture(activity: Activity, token: Int) {
        if (activity.isDestroyed || width <= 0 || height <= 0) return
        val window = activity.window
        val decor = window.decorView
        val xy = IntArray(2)
        getLocationInWindow(xy)
        val area = Rect(xy[0], xy[1], xy[0] + width, xy[1] + height)
        // 左侧点赞按钮的波纹可能越过屏幕边缘，保留裁剪偏移，避免采样错位。
        if (!area.intersect(0, 0, decor.width, decor.height)) return
        val bitmap = Bitmap.createBitmap(area.width(), area.height(), Bitmap.Config.ARGB_8888)
        try {
            PixelCopy.request(window, Rect(area), bitmap, { result ->
                if (token == generation && started != 0L && result == PixelCopy.SUCCESS) {
                    snapshot = bitmap
                    cropX = (area.left - xy[0]).toFloat()
                    cropY = (area.top - xy[1]).toFloat()
                    bindSnapshot()
                    invalidate()
                }
            }, handler)
        } catch (_: IllegalArgumentException) {
            // 切换窗口时 Surface 可能已失效，仍可绘制粒子。
        }
    }

    private fun bindSnapshot() {
        val shader = lens ?: return
        val bitmap = snapshot ?: return
        shader.setInputShader("page", bitmap.linearShader())
        shader.setFloatUniform("crop", cropX, cropY)
        shader.setFloatUniform("radius", radius.toFloat())
        paint.shader = shader
    }

    override fun onDraw(canvas: Canvas) {
        if (started == 0L) return
        val now = SystemClock.uptimeMillis()
        val elapsed = now - started
        val opacity = likeWaveOpacity(elapsed, if (holding) 0L else now - released, completed)
        if (!holding && opacity <= 0f) {
            clearWave()
            post { if (started == 0L) host.overlay.remove(this) }
            return
        }
        val phase = likeWavePhase(elapsed)
        val r = radius.toFloat()
        if (canvas.isHardwareAccelerated && paint.shader != null) {
            lens?.setFloatUniform("phase", phase)
            lens?.setFloatUniform("opacity", opacity)
            canvas.drawCircle(r, r, r, paint)
        }
        particles?.prepare(r, phase)
        particles?.draw(canvas, opacity)
        postInvalidateOnAnimation()
    }

    private fun clearWave() {
        generation++
        started = 0L
        paint.shader = null
        snapshot = null
        // 清除 shader 对截图的引用。
        lens?.setInputShader("page", emptyPage)
    }

    override fun onDetachedFromWindow() {
        loading?.cancel()
        clearWave()
        super.onDetachedFromWindow()
    }
}
