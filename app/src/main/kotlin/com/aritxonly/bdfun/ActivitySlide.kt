package com.aritxonly.bdfun

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Outline
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.doOnPreDraw
import androidx.lifecycle.lifecycleScope
import java.lang.ref.WeakReference
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec

private val Activity.secureWindow get() = window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
private val Activity.slideRoot get() = findViewById<FrameLayout>(android.R.id.content)
private val Activity.alive get() = !isFinishing && !isDestroyed
internal const val SCROLL_TO_TOP_DISPATCHER_TAG = "scroll-top-dispatcher"
internal const val SLIDE_VEIL_TAG = "bdfun.activity-slide-veil"
internal const val SLIDE_SNAPSHOT_TAG = "bdfun.activity-slide-snapshot"

internal data class SlidePageCandidate(val tag: Any?, val isCompose: Boolean)

/** 只有一个 ComposeView 时它就是页面；多个 ComposeView 无法判断；无 ComposeView 时只保留单内容兼容路径。 */
internal fun selectSlidePageIndex(candidates: List<SlidePageCandidate>): Int? {
    val pages = candidates.withIndex().filterNot { (_, candidate) ->
        candidate.tag == SCROLL_TO_TOP_DISPATCHER_TAG || candidate.tag == SLIDE_VEIL_TAG ||
            candidate.tag == SLIDE_SNAPSHOT_TAG
    }
    val compose = pages.filter { it.value.isCompose }
    return when {
        compose.size == 1 -> compose.single().index
        compose.isNotEmpty() -> null
        else -> pages.singleOrNull()?.index
    }
}

/** 首页的 MIUI 回顶层和转场临时层不是页面；其余直接子 View 按内容类型交给纯选择函数判断。 */
internal fun FrameLayout.slidePageOrNull(): View? {
    val candidates = (0 until childCount).map { index ->
        val child = getChildAt(index)
        SlidePageCandidate(child.tag, child is ComposeView)
    }
    return selectSlidePageIndex(candidates)?.let(::getChildAt)
}

/** 只接管普通应用内启动。系统任务栈、带结果的启动和自带动画的入口由调用方负责。 */
internal fun BdFunActivity.launchSlide(intent: Intent, launch: (Intent, Boolean) -> Unit): Boolean {
    val component = intent.component ?: return false
    if (component.packageName != packageName || intent.flags != 0 || !alive || !hasWindowFocus() ||
        secureWindow || !AppGraph.settings.animationsEnabled || !android.animation.ValueAnimator.areAnimatorsEnabled()) return false
    val type = runCatching { classLoader.loadClass(component.className) }.getOrNull() ?: return false
    if (!BdFunActivity::class.java.isAssignableFrom(type) || MainActivity::class.java.isAssignableFrom(type)) return false
    val source = slideRoot
    if (!source.isAttachedToWindow || source.width <= 0 || source.height <= 0 || source.slidePageOrNull() == null) return false
    val request = Intent(intent)
    ActivitySlide.attach(this, request)
    launch(request, true)
    return true
}

private class SlideOrigin(source: BdFunActivity) {
    val owner = WeakReference(source)
    val width = source.slideRoot.width
    val height = source.slideRoot.height
}

internal class ActivitySlide private constructor(private val activity: BdFunActivity, private val origin: SlideOrigin) {
    companion object {
        private const val EXTRA = "bdfun.activity.slide"
        private val pending = mutableMapOf<Long, SlideOrigin>()
        fun attach(source: BdFunActivity, intent: Intent) {
            val id = System.nanoTime()
            intent.putExtra(EXTRA, id)
            pending[id] = SlideOrigin(source)
            Handler(Looper.getMainLooper()).postDelayed({ pending.remove(id) }, 4000)
        }
        fun consume(activity: BdFunActivity): ActivitySlide? {
            val id = activity.intent.getLongExtra(EXTRA, 0L)
            if (id == 0L) return null
            activity.intent.removeExtra(EXTRA)
            val origin = pending.remove(id) ?: return null
            if (activity.secureWindow) return null
            return ActivitySlide(activity, origin)
        }
    }

    private val root get() = activity.slideRoot
    private var layers: SlideLayers? = null
    private var animator: Job? = null
    private var fraction = 0f
    private var closing = false
    internal val ownsWindowBackground get() = transparent || closing
    private var gestureStart = 0f
    private var previewing = false
    private var captureId = 0
    private var capturing = false
    private var afterCapture: (() -> Unit)? = null
    private var foreground: Bitmap? = null

    fun open() {
        // 窗口首次分配 Surface 就要支持透明像素。等内容安装完成后再切换底色和可见性。
        activity.window.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
        root.doOnPreDraw {
            if (!activity.alive || closing || previewing || layers != null) return@doOnPreDraw
            val views = prepare() ?: return@doOnPreDraw restoreWindow()
            fraction = views.openFrom
            views.render(fraction)
            settle(0f, NavMotion.Default.programmatic) { reset() }
        }
    }

    private fun sourceRoot(): FrameLayout? {
        val source = origin.owner.get() ?: return null
        if (!source.alive || source.taskId != activity.taskId || source.secureWindow) return null
        return source.slideRoot.takeIf { it.isAttachedToWindow &&
            it.width == root.width && it.height == root.height }
    }

    private var background: android.graphics.drawable.Drawable? = null

    private var transparent = false

    private fun revealSource(): Boolean {
        if (transparent) return true
        if (activity.secureWindow || origin.owner.get()?.alive != true) return false
        background = activity.window.decorView.background
        activity.window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        transparent = activity.setTranslucent(true)
        if (!transparent) {
            activity.window.setBackgroundDrawable(background)
            background = null
        }
        return transparent
    }

    private fun restoreWindow() {
        if (transparent && activity.alive) {
            activity.window.setBackgroundDrawable(background)
            activity.setTranslucent(false)
        }
        activity.window.setFormat(android.graphics.PixelFormat.UNKNOWN)
        transparent = false
        background = null
    }

    private fun prepare(): SlideLayers? {
        layers?.let { return it }
        if (activity.secureWindow || root.width != origin.width || root.height != origin.height) return null
        val page = root.slidePageOrNull() ?: return null
        val parent = sourceRoot() ?: return null
        val sourcePage = parent.slidePageOrNull() ?: return null
        if (!revealSource()) return null
        // 新窗口真正准备好后再交接。先同步撤下旧快照，避免把旧动画的偏移和透明度存为原值。
        activity.slideTail?.stop()
        val old = origin.owner.get()?.slideTail
        val start = old?.progressFor(activity.javaClass, sourcePage) ?: 1f
        old?.stop()
        return SlideLayers(root, page, sourcePage, start).also { layers = it }
    }

    private fun reset() {
        layers?.remove()
        layers = null
        restoreWindow()
        captureId++
        capturing = false
        afterCapture = null
        foreground?.recycle()
        foreground = null
    }

    fun preview(progress: Float) {
        if (closing || !AppGraph.settings.predictiveBackEnabled || !AppGraph.settings.animationsEnabled ||
            !android.animation.ValueAnimator.areAnimatorsEnabled()) return
        val views = prepare() ?: return
        animator?.cancel()
        if (!previewing) gestureStart = fraction
        // 请求复制上一帧（未位移的整页），手势期间仍显示真实页面并允许取消。
        if (!previewing && fraction == 0f && !capturing && foreground == null) {
            val id = ++captureId
            capturing = true
            captureOneTakeWindow(activity) { image ->
                if (id != captureId) {
                    image?.recycle()
                } else {
                    capturing = false
                    val finish = afterCapture
                    afterCapture = null
                    if (finish != null) handOff(image, finish) else {
                        foreground?.recycle()
                        foreground = image
                    }
                }
            }
        }
        previewing = true
        fraction = slideGestureFraction(gestureStart, progress)
        views.render(fraction)
    }

    fun cancelPreview() {
        if (!previewing || closing) return
        previewing = false
        settle(0f, NavMotion.Default.cancel, ::reset)
    }

    fun close(finish: () -> Unit): Boolean {
        if (closing) return true
        if ((!activity.hasWindowFocus() && layers == null) || !AppGraph.settings.animationsEnabled ||
            !android.animation.ValueAnimator.areAnimatorsEnabled() || prepare() == null) return false
        closing = true
        animator?.cancel()
        // 返回已提交，复制窗口期间也不再截获下一次滑动。预览和取消不改变触摸归属。
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        if (capturing) {
            afterCapture = finish
            return true
        }
        val image = foreground
        foreground = null
        if (image != null) handOff(image, finish) else {
            // 入场尚未结束时只复制当前可见区域，回程只会继续缩小这一区域。
            val offset = layers?.drawnOffset ?: 0f
            if (activity.secureWindow || sourceRoot() == null) handOff(null, finish)
            else captureOneTakeWindow(activity) { handOff(it, finish, offset) }
        }
        return true
    }

    private fun handOff(image: Bitmap?, finish: () -> Unit, capturedOffset: Float = 0f) {
        val motion = if (previewing) NavMotion.Default.commit else NavMotion.Default.programmatic
        val source = origin.owner.get()
        if (!activity.alive) { image?.recycle(); return }
        val parent = sourceRoot()
        val sourcePage = layers?.back
        if (image == null || activity.secureWindow || source == null || parent == null || !parent.isAttachedToWindow ||
            parent.width != origin.width || parent.height != origin.height ||
            sourcePage == null || sourcePage.parent !== parent || parent.slidePageOrNull() !== sourcePage) {
            image?.recycle()
            reset()
            finish()
            return
        }
        // 交接时只移交底页变换。前景必须保持当前位置，直到窗口消失。
        layers?.releaseBackdrop()
        layers = null
        val snapshot = object : ImageView(parent.context) {
            init {
                setImageBitmap(image)
                scaleType = ScaleType.FIT_XY
            }

            override fun onDraw(canvas: android.graphics.Canvas) {
                // PixelCopy 已含窗口内位移。还原局部坐标后，交给同一套位移和圆角裁剪。
                canvas.save()
                canvas.translate(-capturedOffset, 0f)
                super.onDraw(canvas)
                canvas.restore()
            }
        }
        source.slideTail?.stop()
        val tail = SlideLayers(parent, snapshot, sourcePage)
        val owner = ActivitySlideTail(source, activity.javaClass, sourcePage, fraction, tail::render) {
            tail.remove()
            image.recycle()
        }
        source.slideTail = owner
        owner.start { start, render -> animateSlide(start, 1f, motion, render) }
        finish()
    }

    private fun settle(end: Float, motion: NavSettleSpec, done: () -> Unit) {
        animator?.cancel()
        animator = activity.lifecycleScope.launch(AndroidUiDispatcher.CurrentThread) {
            animateSlide(fraction, end, motion) { fraction = it; layers?.render(it) }
            done()
        }
    }

    fun dispose() {
        animator?.cancel()
        reset()
    }
}

private suspend fun animateSlide(start: Float, end: Float, motion: NavSettleSpec, render: (Float) -> Unit) {
    val spec = when (motion) {
        is NavSettleSpec.Tween -> tween<Float>(motion.durationMillis, easing = motion.easing)
        is NavSettleSpec.Spring -> spring(motion.dampingRatio, motion.stiffness, .0025f)
    }
    animate(start, end, animationSpec = spec) { value, _ -> render(value) }
}

/** 同一套几何和压暗分别用于前台预览、来源页接管。 */
private class SlideLayers(
    private val host: FrameLayout, private val front: View, internal val back: View,
    val openFrom: Float = 1f,
) {
    private val rtl = host.layoutDirection == View.LAYOUT_DIRECTION_RTL
    private val veil = View(host.context).apply {
        setBackgroundColor(android.graphics.Color.BLACK)
        tag = SLIDE_VEIL_TAG
    }
    private val snapshot = (front as? ImageView)?.apply { tag = SLIDE_SNAPSHOT_TAG }
    private val previousOutline = front.outlineProvider
    private val previousClip = front.clipToOutline
    private val previousAlpha = back.alpha
    private val frontX = front.translationX
    private val backX = back.translationX
    var drawnOffset = 0f
        private set
    private val onDraw = ViewTreeObserver.OnDrawListener { drawnOffset = front.translationX }

    init {
        val radius = host.rootWindowInsets.deviceCornerRadiusPx().takeIf { it > 0f }
            ?: 24f * host.resources.displayMetrics.density
        front.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val extra = kotlin.math.ceil(radius).toInt()
                outline.setRoundRect(if (rtl) -extra else 0, 0, view.width + if (rtl) 0 else extra, view.height, radius)
            }
        }
        front.clipToOutline = true
        if (snapshot != null) {
            host.overlay.add(veil)
            host.overlay.add(snapshot)
        } else {
            host.viewTreeObserver.addOnDrawListener(onDraw)
            host.addView(veil, 0, FrameLayout.LayoutParams(-1, -1))
        }
        for (view in listOfNotNull(snapshot, veil)) {
            view.measure(View.MeasureSpec.makeMeasureSpec(host.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(host.height, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, host.width, host.height)
        }
    }

    fun render(progress: Float) {
        val width = if (rtl) -host.width else host.width
        val transform = activitySlideTransform(progress)
        front.translationX = frontX + kotlin.math.round(width * transform.page)
        back.translationX = backX + width * transform.backdrop
        back.alpha = previousAlpha * transform.alpha
        veil.alpha = transform.dim
    }

    fun releaseBackdrop() {
        if (snapshot == null && host.viewTreeObserver.isAlive) host.viewTreeObserver.removeOnDrawListener(onDraw)
        back.translationX = backX
        back.alpha = previousAlpha
        veil.alpha = 0f
    }

    fun remove() {
        front.outlineProvider = previousOutline
        front.clipToOutline = previousClip
        front.translationX = frontX
        releaseBackdrop()
        if (snapshot != null) {
            host.overlay.remove(snapshot)
            host.overlay.remove(veil)
            snapshot.setImageDrawable(null)
        } else host.removeView(veil)
    }
}

internal fun slideGestureFraction(start: Float, distance: Float): Float =
    (start + distance).coerceIn(0f, 1f)

internal data class ActivitySlideTransform(val page: Float, val backdrop: Float, val alpha: Float, val dim: Float)
internal fun activitySlideTransform(progress: Float): ActivitySlideTransform {
    val p = progress.coerceIn(0f, 1f)
    return ActivitySlideTransform(p, -.25f + .25f * p, .9f + .1f * p, .5f * (1f - p))
}
