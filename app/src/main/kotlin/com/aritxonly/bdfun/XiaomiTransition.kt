package com.aritxonly.bdfun

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.view.doOnPreDraw

// 仅在进程内传递源窗口。保留真实目标 View，播放器与异步加载内容可在转场期间更新。
internal class XiaomiTransition private constructor(
    private val activity: Activity, private val frame: Frame,
) {
    internal data class Frame(val image: Bitmap, val width: Int, val height: Int, val bounds: Rect, val radius: Float, val color: Int) {
        val edgeColors by lazy(LazyThreadSafetyMode.NONE) { image.edgeTones() }
    }

    companion object {
        private val blurEffects = arrayOfNulls<RenderEffect>(41)
        private const val EXTRA = "bdfun.scale203"
        private val pending = mutableMapOf<Long, Frame>()

        fun attach(intent: Intent, frame: Frame) {
            val key = System.nanoTime()
            intent.putExtra(EXTRA, key)
            pending[key] = frame
            Handler(Looper.getMainLooper()).postDelayed({ pending.remove(key) }, 4000L)
        }

        fun consume(activity: Activity): XiaomiTransition? {
            val key = activity.intent.getLongExtra(EXTRA, 0L)
            val frame = pending.remove(key) ?: return null
            activity.intent.removeExtra(EXTRA)
            return XiaomiTransition(activity, frame).also { effect ->
                activity.window.decorView.doOnPreDraw {
                    if (!activity.isFinishing && !activity.isDestroyed && !effect.closing) effect.animate(true) {}
                }
            }
        }

        fun capture(activity: Activity, anchor: Rect, radius: Float, color: Int, done: (Frame?) -> Unit) {
            val decor = activity.window.decorView
            if (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0) return done(null)
            val origin = IntArray(2)
            decor.getLocationOnScreen(origin)
            val bounds = Rect(anchor).apply { offset(-origin[0], -origin[1]) }
            if (!bounds.intersect(0, 0, decor.width, decor.height)) return done(null)
            captureOneTakeWindow(activity) { bitmap ->
                done(bitmap?.let { Frame(it, decor.width, decor.height, bounds, radius, color) })
            }
        }
    }

    private val root get() = activity.findViewById<FrameLayout>(android.R.id.content)
    private var animator: ValueAnimator? = null
    private var closing = false
    private var previewing = false
    private var opened = false

    fun preview(progress: Float) {
        if (!opened || closing || activity.isDestroyed || activity.isInPictureInPictureMode) return
        val parent = root
        if (parent.width != frame.width || parent.height != frame.height || parent.childCount == 0) return
        if (!previewing) {
            stopAnimator()
            previewing = true
        }
        val layer = layers ?: Layers(parent, parent.getChildAt(0), frame).also { layers = it }
        fraction = 1f - 0.80f * progress.coerceIn(0f, 1f)
        layer.update(fraction, 0f, 1f)
    }

    fun restorePreview() {
        if (!previewing || closing) return
        previewing = false
        if (activity.isDestroyed || activity.isFinishing || activity.isInPictureInPictureMode ||
            root.width != frame.width || root.height != frame.height) {
            dispose()
            fraction = 1f
        } else animate(true) {}
    }

    private fun stopAnimator() {
        animator?.removeAllListeners()
        animator?.removeAllUpdateListeners()
        animator?.cancel()
        animator = null
    }
    private var fraction = 0f
    private var layers: Layers? = null

    fun close(finish: () -> Unit): Boolean {
        if (closing) return true
        if (!AppGraph.settings.animationsEnabled || !activity.hasWindowFocus() || activity.isInPictureInPictureMode) return false
        closing = true
        animate(false, finish)
        return true
    }

    private fun animate(open: Boolean, end: () -> Unit) {
        val parent = root
        if (parent.width != frame.width || parent.height != frame.height || parent.childCount == 0) {
            end()
            return
        }
        val layer = layers ?: Layers(parent, parent.getChildAt(0), frame).also { layers = it }
        val from = fraction
        val restoring = open && opened
        stopAnimator()
        layer.update(from, if (open && !restoring) 1f else 0f, 1f)
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (open) Scale203.OPEN_MS else Scale203.CLOSE_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                val time = it.animatedFraction * duration / 1000f
                val distance = Scale203.travel(time, open)
                fraction = if (open) from + (1f - from) * distance else from * (1f - distance)
                val alpha = Scale203.fade(if (open) time else time - 0.1f)
                if (restoring) layer.update(fraction, 0f, 1f)
                else layer.update(fraction, if (open) 1f - alpha else alpha, 1f)
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    animator = null
                    if (open) {
                        opened = true
                        fraction = 1f
                        layer.reset()
                        layers = null
                    }
                    end()
                }
            })
            start()
        }
    }

    fun dispose() {
        stopAnimator()
        layers?.reset()
        layers = null
    }

    private class Layers(val host: FrameLayout, val page: View, val frame: Frame) {
        private val originalBackground = host.background
        private val originalOutline = page.outlineProvider
        private val clipped = page.clipToOutline
        private val bg = ImageView(host.context).apply {
            setImageBitmap(frame.image)
            scaleType = ImageView.ScaleType.FIT_XY
        }
        private val card = object : View(host.context) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            override fun onDraw(canvas: Canvas) {
                val b = frame.bounds
                val scale = if (circular) {
                    val zoom = maxOf(crop.width().toFloat() / b.width(), crop.height().toFloat() / b.height())
                    canvas.translate((crop.width() - b.width() * zoom) / 2f, (crop.height() - b.height() * zoom) / 2f)
                    zoom
                } else minOf(width.toFloat() / b.width(), height.toFloat() / b.height())
                canvas.scale(scale, scale)
                canvas.clipRect(0, 0, b.width(), b.height())
                canvas.translate(-b.left.toFloat(), -b.top.toFloat())
                canvas.scale(frame.width.toFloat() / frame.image.width, frame.height.toFloat() / frame.image.height)
                canvas.drawBitmap(frame.image, 0f, 0f, paint)
            }
        }
        // 转场圆角只跟随屏幕物理圆角；方屏或模拟器上报 0 时保持直角。
        private val corner = host.rootWindowInsets.deviceCornerRadiusPx()
        private val startRadius = frame.radius.coerceIn(0f, minOf(frame.bounds.width(), frame.bounds.height()) / 2f)
        private val circular = kotlin.math.abs(frame.bounds.width() - frame.bounds.height()) <= 2 &&
            startRadius * 2f >= minOf(frame.bounds.width(), frame.bounds.height()) - 2f
        private val crop = Rect()
        private val outline = OneTakeCorners()
        private val backgroundCorners = OneTakeCorners()

        private val targets = arrayOf(page, card)
        private var lastRadius = -1

        init {
            host.background = frame.edgeColors.edgeFill()
            bg.outlineProvider = backgroundCorners
            bg.clipToOutline = true
            host.addView(bg, 0, FrameLayout.LayoutParams(-1, -1))
            host.addView(card, FrameLayout.LayoutParams(-1, -1))
            for (view in targets) {
                view.pivotX = 0f
                view.pivotY = 0f
                view.outlineProvider = outline
                view.clipToOutline = true
            }
            for (view in listOf(bg, card)) {
                view.measure(View.MeasureSpec.makeMeasureSpec(host.width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(host.height, View.MeasureSpec.EXACTLY))
                view.layout(0, 0, host.width, host.height)
            }
        }

        fun update(p: Float, thumbAlpha: Float, targetAlpha: Float) {
            val b = frame.bounds
            val w = transitionSpan(b.width(), host.width, host.height, p, circular)
            val h = transitionSpan(b.height(), host.height, host.width, p, circular)
            val scale = maxOf(w / host.width, h / host.height)
            crop.set(0, 0, (w / scale).toInt(), (h / scale).toInt())
            val shortSide = minOf(w, h)
            val start = if (circular) shortSide * .5f else startRadius
            val shape = if (circular) p * p * (3f - 2f * p) else (p * 2f).coerceAtMost(1f)
            val end = corner
            val radius = minOf(shortSide * .5f, start + (end - start) * shape) / scale
            outline.update(crop.width(), crop.height(), radius)
            // 唱片透明度随几何进度同步，反向拖动和取消手势时不切换时间轴。
            val reveal = (p / .32f).coerceIn(0f, 1f)
            val alpha = if (circular) 1f - reveal * reveal * (3f - 2f * reveal) else thumbAlpha
            if (circular && alpha > .001f) card.invalidate()
            bg.scaleX = 1f - 0.1f * p
            bg.scaleY = bg.scaleX
            val backRadius = corner
            backgroundCorners.update(host.width, host.height, backRadius / bg.scaleX)
            bg.invalidateOutline()
            bg.setColorFilter(Color.argb(0.5f * p, 0f, 0f, 0f), PorterDuff.Mode.SRC_OVER)
            val blur = (40f * p + .5f).toInt().coerceIn(0, 40)
            if (blur != lastRadius) {
                lastRadius = blur
                bg.setRenderEffect(if (blur == 0) null else blurEffects[blur] ?:
                    RenderEffect.createBlurEffect(blur.toFloat(), blur.toFloat(), Shader.TileMode.CLAMP)
                        .also { blurEffects[blur] = it })
            }
            for (view in targets) {
                view.translationX = b.left * (1f - p) + (b.width() + (host.width - b.width()) * p - w) * .5f
                view.translationY = b.top * (1f - p) + (b.height() + (host.height - b.height()) * p - h) * .5f
                view.scaleX = scale
                view.scaleY = scale
                view.invalidateOutline()
            }
            page.alpha = targetAlpha
            card.alpha = alpha
        }

        fun reset() {
            host.background = originalBackground
            host.removeView(bg)
            host.removeView(card)
            page.scaleX = 1f
            page.scaleY = 1f
            page.translationX = 0f
            page.translationY = 0f
            page.resetPivot()
            page.alpha = 1f
            page.outlineProvider = originalOutline
            page.clipToOutline = clipped
        }
    }
}

// 唱片先等比放大，长边随后展开。保持中心轨迹不变，返回手势沿原路径逆行。
internal fun transitionSpan(source: Int, target: Int, other: Int, p: Float, circular: Boolean): Float {
    val extra = if (circular) (target - other).coerceAtLeast(0) else 0
    return source + (target - source - extra) * p + extra * p * p
}

internal fun smoothFraction(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
