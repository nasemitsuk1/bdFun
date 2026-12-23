package com.aritxonly.rotanim.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Scene describing one transition.
 *
 * type: 1..5 for the whitelist 90-degree animations, ignored when rotate180 == true.
 * startRotation/endRotation: Surface.ROTATION_0/1/2/3.
 */
data class RotationScene(
    val type: Int,
    val startRotation: Int,
    val endRotation: Int,
    val rotate180: Boolean = false,
)

data class PreviewFrameInfo(
    val rotate180: Boolean,
    val type: Int,
    val startRotation: Int,
    val endRotation: Int,
    val progress: Float,
    val elapsedMs: Float,
    val durationMs: Int,
    val interpolated: Float,
    val rotationDeg: Float,
    val scaleX: Float,
    val scaleY: Float,
    val tx: Float,
    val ty: Float,
    val alpha: Float,
    val clipLeft: Int,
    val clipTop: Int,
    val clipRight: Int,
    val clipBottom: Int,
    val exit: LayerFrame? = null,
    val enter: LayerFrame? = null,
)

internal object ExtractionSpec {
    const val STAGE_W = 1220
    const val STAGE_H = 2656
    const val ROTATE_180_DURATION_MS = 500
    const val ROTATION_DAMPING = 0.93f
    const val ROTATION_RESPONSE = 0.36f
    const val ALPHA_DAMPING = 0.95f
    const val ALPHA_RESPONSE = 0.15f
    const val SCALE_180_MIDDLE = 0.94f
}

/**
 * Draws the exact two-layer compositing model of HyperOS's rotation transition:
 *   - new app layer (TYPE_BACKGROUND = 2) underneath
 *   - pre-rotation screen snapshot (TYPE_APP = 1) on top, fading through an alpha spring
 * Every matte/crop/rotation number comes from RotationMath.kt, which is a direct port of
 * ScreenRotationAnimationImpl$ScreenRotationRotateAnimation.
 */
class RotationPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var onFrame: ((PreviewFrameInfo) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val statusBarHeight: Int = resolveStatusBarHeight(context)
    private val rotationSpring = SpringInterpolator(
        ExtractionSpec.ROTATION_DAMPING, ExtractionSpec.ROTATION_RESPONSE
    )
    private val alphaSpring = SpringInterpolator(
        ExtractionSpec.ALPHA_DAMPING, ExtractionSpec.ALPHA_RESPONSE
    )
    private val artwork: MockArtwork by lazy {
        MockArtwork(ExtractionSpec.STAGE_W, ExtractionSpec.STAGE_H, statusBarHeight)
    }

    private var scene: RotationScene? = null
    private var progress = 0f
    private var frameW = ExtractionSpec.STAGE_W
    private var frameH = ExtractionSpec.STAGE_H
    private var oldFrameBitmap: Bitmap? = null
    private var newBitmap: Bitmap? = null
    private var exitMath: RotationLayerMath? = null
    private var enterMath: RotationLayerMath? = null

    private val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val contentPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val workMatrix = Matrix()
    private val initMatrix = Matrix()
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        color = Color.rgb(43, 54, 72)
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = Color.argb(70, 255, 213, 74)
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(139, 154, 177)
        textSize = 11f * density
    }
    private val screenPath = Path()
    private val screenRect = RectF()

    val durationMs: Int
        get() = if (scene?.rotate180 == true) {
            ExtractionSpec.ROTATE_180_DURATION_MS
        } else {
            rotationSpring.durationMs
        }

    val rotationSpringDurationMs: Int get() = rotationSpring.durationMs
    val alphaSpringDurationMs: Int get() = alphaSpring.durationMs
    val resolvedStatusBarHeight: Int get() = statusBarHeight

    fun setScene(newScene: RotationScene) {
        scene = newScene
        rebuildScene()
        progress = 0f
        invalidate()
    }

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    private fun resolveStatusBarHeight(context: Context): Int {
        val res = context.resources
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        val resolved = if (id > 0) res.getDimensionPixelSize(id) else 0
        return if (resolved > 0) resolved else (26f * res.displayMetrics.density).roundToInt()
    }

    private fun rebuildScene() {
        val sc = scene ?: return
        val art = artwork
        val startLandscape = sc.startRotation == 1 || sc.startRotation == 3
        val endLandscape = sc.endRotation == 1 || sc.endRotation == 3
        val startW = if (startLandscape) ExtractionSpec.STAGE_H else ExtractionSpec.STAGE_W
        val startH = if (startLandscape) ExtractionSpec.STAGE_W else ExtractionSpec.STAGE_H
        val endW = if (endLandscape) ExtractionSpec.STAGE_H else ExtractionSpec.STAGE_W
        val endH = if (endLandscape) ExtractionSpec.STAGE_W else ExtractionSpec.STAGE_H
        frameW = endW
        frameH = endH

        // Old screenshot, already placed into the post-rotation logical display frame.
        oldFrameBitmap?.recycle()
        val oldBmp = if (startLandscape) art.oldLandscape else art.oldPortrait
        val oldFrame = Bitmap.createBitmap(frameW, frameH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(oldFrame)
        canvas.drawBitmap(
            oldBmp,
            snapshotChildMatrix(startW, startH, sc.startRotation, sc.endRotation),
            contentPaint,
        )
        oldFrameBitmap = oldFrame
        newBitmap = if (endLandscape) art.newLandscape else art.newPortrait

        if (sc.rotate180) {
            exitMath = null
            enterMath = null
        } else {
            exitMath = RotationLayerMath(
                ExtractionSpec.STAGE_W,
                ExtractionSpec.STAGE_H,
                sc.startRotation,
                sc.endRotation,
                LAYER_TYPE_APP,
            ).also { it.configure(sc.type, statusBarHeight, false) }
            enterMath = RotationLayerMath(
                ExtractionSpec.STAGE_W,
                ExtractionSpec.STAGE_H,
                sc.startRotation,
                sc.endRotation,
                LAYER_TYPE_BACKGROUND,
            ).also { it.configure(sc.type, statusBarHeight, false) }
        }
    }

    /**
     * The initial screenshot-layer matrix used by DefaultTransitionHandler.startRotationAnimation():
     * it places the captured old-orientation buffer into the new display frame.
     */
    private fun snapshotChildMatrix(startW: Int, startH: Int, startRot: Int, endRot: Int): Matrix {
        val m = Matrix()
        val delta = (startRot - endRot) and 3
        when (delta) {
            1 -> {
                m.setRotate(90f)
                m.postTranslate(startH.toFloat(), 0f)
            }
            2 -> {
                m.setRotate(180f)
                m.postTranslate(startW.toFloat(), startH.toFloat())
            }
            3 -> {
                m.setRotate(270f)
                m.postTranslate(0f, startW.toFloat())
            }
            else -> {
                val sx = frameW.toFloat() / startW
                val sy = frameH.toFloat() / startH
                val cover = max(sx, sy)
                m.setScale(cover, cover)
            }
        }
        return m
    }

    /**
     * ScreenRotationRotateAnimation.createScreenShotInitMatrix(): extra matrix used only by
     * the TYPE_APP (old snapshot) animation. For the preview pairs it cancels the first-frame
     * "finalred" transform so the animation starts on the unmodified old frame.
     */
    private fun buildForwardInitMatrix(originRotation: Int, currentRotation: Int): Matrix {
        val m = Matrix()
        val delta = (currentRotation - originRotation) and 3
        val a: Int
        val b: Int
        if (originRotation == 1 || originRotation == 3) {
            a = ExtractionSpec.STAGE_H
            b = ExtractionSpec.STAGE_W
        } else {
            a = ExtractionSpec.STAGE_W
            b = ExtractionSpec.STAGE_H
        }
        when (delta) {
            1 -> {
                m.setRotate(90f, 0f, 0f)
                m.preTranslate(0f, -a.toFloat())
            }
            2 -> {
                m.setRotate(180f, 0f, 0f)
                m.preTranslate(-a.toFloat(), -b.toFloat())
            }
            3 -> {
                m.setRotate(270f, 0f, 0f)
                m.preTranslate(-b.toFloat(), 0f)
            }
        }
        return m
    }

    private fun setAnimMatrix(matrix: Matrix, frame: LayerFrame) {
        matrix.reset()
        // Same call order as ScreenRotationRotateAnimation.applyTransformation():
        // setRotate -> preScale -> postTranslate  ==  Translate * Rotate * Scale
        matrix.setRotate(frame.rotation)
        matrix.preScale(frame.scaleX, frame.scaleY)
        matrix.postTranslate(frame.tx, frame.ty)
    }

    private fun drawLayer(
        canvas: Canvas,
        bitmap: Bitmap,
        matrix: Matrix,
        frame: LayerFrame,
        alpha: Float,
    ) {
        canvas.save()
        canvas.concat(matrix)
        canvas.clipRect(
            frame.clipLeft.toFloat(),
            frame.clipTop.toFloat(),
            frame.clipRight.toFloat(),
            frame.clipBottom.toFloat(),
        )
        layerPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
        canvas.drawBitmap(bitmap, 0f, 0f, layerPaint)
        canvas.restore()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sc = scene ?: return
        val old = oldFrameBitmap ?: return
        val new = newBitmap ?: return
        val widthF = width.toFloat()
        val heightF = height.toFloat()
        if (widthF <= 0f || heightF <= 0f) return

        val pad = 10f * density
        val availableW = widthF - pad * 2f
        val availableH = heightF - pad * 2f
        val fit = min(availableW / frameW, availableH / frameH)
        val vw = frameW * fit
        val vh = frameH * fit
        val vx = (widthF - vw) / 2f
        val vy = (heightF - vh) / 2f
        val radius = 16f * density
        screenRect.set(vx, vy, vx + vw, vy + vh)
        screenPath.reset()
        screenPath.addRoundRect(screenRect, radius, radius, Path.Direction.CW)

        if (vy > 30f * density) {
            canvas.drawText("模拟屏幕 1220×2656 · 画面位于旋转后的逻辑坐标系", vx + 4f * density, vy - 12f * density, captionPaint)
        }
        if (heightF - (vy + vh) > 34f * density) {
            canvas.drawText("上层 · 黄色标记旧界面快照（弹簧渐隐）   下层 · 新界面逐帧进入", vx + 4f * density, vy + vh + 22f * density, captionPaint)
        }

        canvas.save()
        canvas.clipPath(screenPath)
        canvas.drawColor(Color.BLACK)
        canvas.translate(vx, vy)
        canvas.scale(fit, fit)

        val info = if (sc.rotate180) {
            draw180(canvas, sc, old, new)
        } else {
            draw90(canvas, sc, old, new)
        }
        canvas.restore()

        canvas.drawPath(screenPath, borderPaint)
        // tiny top accent at the screen's top-left corner, outside the animation content
        canvas.drawLine(vx + radius, vy + 1f, vx + radius + 46f * density, vy + 1f, haloPaint)
        onFrame?.invoke(info)
    }

    private fun draw90(canvas: Canvas, sc: RotationScene, old: Bitmap, new: Bitmap): PreviewFrameInfo {
        val enter = enterMath!!
        val exit = exitMath!!
        val interpolated = rotationSpring.getInterpolation(progress)
        val elapsed = progress * rotationSpring.durationMs
        val alphaPosition = (elapsed / alphaSpring.durationMs).coerceIn(0f, 1f)
        val alpha = (1f - alphaSpring.getInterpolation(alphaPosition)).coerceIn(0f, 1f)

        val exitFrame = exit.compute(interpolated)
        val enterFrame = enter.compute(interpolated)

        // 1) entering app layer (TYPE_BACKGROUND)
        setAnimMatrix(workMatrix, enterFrame)
        drawLayer(canvas, new, workMatrix, enterFrame, 1f)

        // 2) old snapshot layer (TYPE_APP), on top, with its forward init matrix
        setAnimMatrix(workMatrix, exitFrame)
        val forwardInit = buildForwardInitMatrix(sc.startRotation, sc.endRotation)
        workMatrix.postConcat(forwardInit) // init * animation
        drawLayer(canvas, old, workMatrix, exitFrame, alpha)

        return PreviewFrameInfo(
            rotate180 = false,
            type = sc.type,
            startRotation = sc.startRotation,
            endRotation = sc.endRotation,
            progress = progress,
            elapsedMs = elapsed,
            durationMs = rotationSpring.durationMs,
            interpolated = interpolated,
            rotationDeg = exitFrame.rotation,
            scaleX = exitFrame.scaleX,
            scaleY = exitFrame.scaleY,
            tx = exitFrame.tx,
            ty = exitFrame.ty,
            alpha = alpha,
            clipLeft = exitFrame.clipLeft,
            clipTop = exitFrame.clipTop,
            clipRight = exitFrame.clipRight,
            clipBottom = exitFrame.clipBottom,
            exit = exitFrame,
            enter = enterFrame,
        )
    }

    private fun quartOut(t: Float): Float {
        val u = 1f - t
        return 1f - u * u * u * u
    }

    private fun sineInOut(t: Float): Float = 0.5f - 0.5f * cos(PI * t).toFloat()

    /** 180-degree rotation: scale dips from 1.0 to 0.94 during the first third, then rebounds. */
    private fun scale180(progress: Float): Float {
        val middle = ExtractionSpec.SCALE_180_MIDDLE
        return if (progress <= 1f / 3f) {
            1f + (middle - 1f) * quartOut(progress * 3f)
        } else {
            middle + (1f - middle) * sineInOut(((progress - 1f / 3f) * 1.5f).coerceIn(0f, 1f))
        }
    }

    private fun setCenterMatrix(matrix: Matrix, centerX: Float, centerY: Float, rotation: Float, scale: Float) {
        matrix.reset()
        // Translate(-c) -> Scale -> Rotate -> Translate(c)
        matrix.setTranslate(-centerX, -centerY)
        matrix.postScale(scale, scale)
        matrix.postRotate(rotation)
        matrix.postTranslate(centerX, centerY)
    }

    private fun draw180(canvas: Canvas, sc: RotationScene, old: Bitmap, new: Bitmap): PreviewFrameInfo {
        val p = progress
        val q = quartOut(p)
        val exitRotation = -180f * q
        val enterRotation = 180f * (1f - q)
        val scale = scale180(p)
        val alphaPosition = (p * 2f).coerceIn(0f, 1f) // AlphaAnimation lasts duration / 2
        val alpha = (1f - quartOut(alphaPosition)).coerceIn(0f, 1f)
        val cx = frameW / 2f
        val cy = frameH / 2f

        // Entering app surface: RotateAnimation(180 -> 0)
        setCenterMatrix(workMatrix, cx, cy, enterRotation, scale)
        layerPaint.alpha = 255
        canvas.save()
        canvas.concat(workMatrix)
        canvas.drawBitmap(new, 0f, 0f, layerPaint)
        canvas.restore()

        // Exiting old snapshot: RotateAnimation(0 -> -180), AlphaAnimation(1 -> 0, QuartOut, duration/2)
        setCenterMatrix(workMatrix, cx, cy, exitRotation, scale)
        layerPaint.alpha = (alpha * 255f).roundToInt()
        canvas.save()
        canvas.concat(workMatrix)
        canvas.drawBitmap(old, 0f, 0f, layerPaint)
        canvas.restore()

        return PreviewFrameInfo(
            rotate180 = true,
            type = sc.type,
            startRotation = sc.startRotation,
            endRotation = sc.endRotation,
            progress = p,
            elapsedMs = p * ExtractionSpec.ROTATE_180_DURATION_MS,
            durationMs = ExtractionSpec.ROTATE_180_DURATION_MS,
            interpolated = q,
            rotationDeg = exitRotation,
            scaleX = scale,
            scaleY = scale,
            tx = cx,
            ty = cy,
            alpha = alpha,
            clipLeft = 0,
            clipTop = 0,
            clipRight = frameW,
            clipBottom = frameH,
            exit = null,
            enter = null,
        )
    }
}
