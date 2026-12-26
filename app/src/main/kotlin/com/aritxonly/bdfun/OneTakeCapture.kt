package com.aritxonly.bdfun

import android.app.Activity
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.*

/** Window PixelCopy 不包含独立的 SurfaceView。把视频帧填进透明孔，保留其上的弹幕和控件。 */
internal fun captureOneTakeWindow(activity: Activity, done: (Bitmap?) -> Unit) {
    val decor = activity.window.decorView
    val handler = Handler(Looper.getMainLooper())
    val width = decor.width
    val height = decor.height
    if (width <= 0 || height <= 0) return done(null)
    // 转场背景会缩小并模糊。PixelCopy 直接输出目标尺寸，避免先分配全分辨率再缩图。
    val scale = kotlin.math.sqrt(1_500_000.0 / (width.toDouble() * height)).coerceAtMost(1.0)
    val bitmap = try {
        Bitmap.createBitmap((width * scale).toInt().coerceAtLeast(1),
            (height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    } catch (_: OutOfMemoryError) { return done(null) }
    val video = decor.videoSurface()
    val location = IntArray(2)
    val bounds = video?.let {
        it.getLocationInWindow(location)
        Rect(location[0], location[1], location[0] + it.width, location[1] + it.height)
    }
    var pending = if (video == null) 1 else 2
    var image: Bitmap? = null
    var windowReady = false
    fun complete() {
        if (--pending != 0) return
        if (!windowReady || decor.width != width || decor.height != height ||
            activity.isDestroyed || activity.isFinishing) return done(null)
        if (bounds != null) {
            val canvas = Canvas(bitmap)
            canvas.scale(bitmap.width.toFloat() / width, bitmap.height.toFloat() / height)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.DST_OVER }
            val frame = image
            if (frame != null) {
                canvas.drawBitmap(frame, null, bounds, paint)
                frame.recycle()
            }
            paint.color = Color.BLACK
            canvas.drawRect(bounds, paint)
        }
        bitmap.prepareToDraw()
        done(bitmap)
    }
    if (video != null) {
        try {
            val frame = Bitmap.createBitmap((video.width / 2).coerceAtLeast(1),
                (video.height / 2).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            PixelCopy.request(video, frame, {
                if (it == PixelCopy.SUCCESS) image = frame
                complete()
            }, handler)
        } catch (_: IllegalArgumentException) { complete() }
        catch (_: OutOfMemoryError) { complete() }
    }
    try {
        PixelCopy.request(activity.window, bitmap, {
            windowReady = it == PixelCopy.SUCCESS
            complete()
        }, handler)
    } catch (_: IllegalArgumentException) { complete() }
}

private fun View.videoSurface(): SurfaceView? {
    if (!isShown || width <= 0 || height <= 0) return null
    if (this is SurfaceView && holder.surface.isValid) return this
    if (this is ViewGroup) {
        for (index in 0 until childCount) getChildAt(index).videoSurface()?.let { return it }
    }
    return null
}
