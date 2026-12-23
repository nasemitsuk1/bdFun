package com.aritxonly.rotanim.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/**
 * Synthetic "old / new app" screens used as the two layers of the rotation transition.
 * They are drawn at the exact 1220 x 2656 stage size so that every coordinate in
 * RotationMath.kt is 1:1 in device pixels.
 */
internal class MockArtwork(
    private val stageW: Int,
    private val stageH: Int,
    private val statusBarHeight: Int,
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val textRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT
    }

    // Declared after the Paint fields: Kotlin initialises properties in declaration order.
    val oldPortrait: Bitmap by lazy { drawOldPortrait() }
    val oldLandscape: Bitmap by lazy { drawOldLandscape() }
    val newPortrait: Bitmap by lazy { drawNewPortrait() }
    val newLandscape: Bitmap by lazy { drawNewLandscape() }

    private fun text(
        c: Canvas,
        s: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        paint: Paint = text,
    ) {
        paint.textSize = size
        paint.color = color
        c.drawText(s, x, y, paint)
    }

    private fun drawVideo(c: Canvas, left: Float, top: Float, width: Float, height: Float, label: String) {
        val rect = RectF(left, top, left + width, top + height)
        fill.shader = LinearGradient(
            left, top, left + width, top + height,
            intArrayOf(Color.rgb(15, 141, 150), Color.rgb(68, 112, 150), Color.rgb(145, 75, 126)),
            null, Shader.TileMode.CLAMP,
        )
        c.drawRect(rect, fill)
        fill.shader = null
        stroke.color = Color.argb(180, 255, 255, 255)
        stroke.strokeWidth = 6f
        c.drawRect(rect, stroke)

        // Big play triangle
        val cx = rect.centerX()
        val cy = rect.centerY()
        val unit = minOf(width, height) / 9f
        val path = Path().apply {
            moveTo(cx - unit, cy - unit * 1.2f)
            lineTo(cx - unit, cy + unit * 1.2f)
            lineTo(cx + unit * 1.3f, cy)
            close()
        }
        fill.color = Color.argb(220, 255, 255, 255)
        c.drawPath(path, fill)

        text(c, "VIDEO 16:9", left + width * 0.06f, top + height * 0.83f, height * 0.14f, Color.WHITE)
        text(c, label, left + width * 0.06f, top + height * 0.30f, height * 0.085f, Color.argb(235, 255, 255, 255), textRegular)
    }

    private fun drawStatusBar(c: Canvas, width: Int, dark: Boolean = true) {
        fill.color = if (dark) Color.rgb(8, 10, 15) else Color.rgb(23, 17, 12)
        c.drawRect(0f, 0f, width.toFloat(), statusBarHeight.toFloat(), fill)
        text(c, "9:41", 44f, statusBarHeight * 0.68f, statusBarHeight * 0.42f, Color.WHITE)
        val right = "5G  ▮▮▮"
        textRegular.textSize = statusBarHeight * 0.36f
        textRegular.color = Color.WHITE
        c.drawText(right, width - 260f, statusBarHeight * 0.68f, textRegular)
    }

    private fun drawOldPortrait(): Bitmap {
        val w = stageW
        val h = stageH
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(12, 18, 31))
        drawStatusBar(c, w)
        val videoH = w * 9f / 16f
        val videoTop = statusBarHeight.toFloat()
        drawVideo(c, 0f, videoTop, w.toFloat(), videoH, "OLD · 竖屏顶部视频区域")

        // app chrome below the video
        val headerTop = videoTop + videoH
        fill.color = Color.rgb(22, 30, 47)
        c.drawRect(0f, headerTop, w.toFloat(), headerTop + 190f, fill)
        text(c, "旧界面 OLD · 视频详情", 54f, headerTop + 92f, 62f, Color.WHITE)
        text(c, "上滑看简介 · 这里是竖屏页面", 54f, headerTop + 160f, 40f, Color.rgb(164, 178, 202), textRegular)

        // region guide markers
        stroke.color = Color.argb(110, 255, 213, 74)
        stroke.strokeWidth = 5f
        stroke.pathEffect = android.graphics.DashPathEffect(floatArrayOf(22f, 18f), 0f)
        val centerSquare = (h - w) / 2f
        c.drawRect(0f, centerSquare, w.toFloat(), centerSquare + w, stroke)
        text(c, "CENTER 区域 1220×1220", 32f, centerSquare + 54f, 34f, Color.argb(190, 255, 213, 74), textRegular)
        val y35 = statusBarHeight + (h - w * 9f / 16f) * 0.35f
        c.drawLine(0f, y35, w.toFloat(), y35, stroke)
        text(c, "centerTopVideo 裁切锚点 35%", 32f, y35 - 22f, 32f, Color.argb(190, 255, 213, 74), textRegular)
        stroke.pathEffect = null

        // cards
        val cardsTop = headerTop + 260f
        val palette = intArrayOf(
            Color.rgb(43, 62, 92),
            Color.rgb(62, 77, 108),
            Color.rgb(87, 73, 108),
            Color.rgb(73, 101, 91),
        )
        var y = cardsTop
        var i = 0
        while (y + 300f < h - 170f) {
            fill.color = palette[i % palette.size]
            val rect = RectF(44f, y, w - 44f, y + 260f)
            c.drawRoundRect(rect, 34f, 34f, fill)
            text(c, "推荐卡片 ${i + 1}  ·  OLD UI", 92f, y + 104f, 57f, Color.WHITE)
            text(c, "左下角 marker L / 右下角 marker R", 92f, y + 190f, 38f, Color.rgb(222, 230, 242), textRegular)
            fill.color = Color.WHITE
            c.drawCircle(w - 165f, y + 165f, 66f, fill)
            text(c, "${i + 1}", w - 205f, y + 192f, 64f, Color.rgb(28, 34, 46))
            y += 310f
            i++
        }

        // bottom nav
        fill.color = Color.rgb(8, 13, 24)
        c.drawRect(0f, h - 140f, w.toFloat(), h.toFloat(), fill)
        val tabs = arrayOf("首页", "动态", "我的")
        tabs.indices.forEach { idx ->
            text(c, tabs[idx], 160f + idx * 360f, h - 52f, 46f, Color.rgb(198, 210, 228), textRegular)
        }
        return bmp
    }

    private fun drawOldLandscape(): Bitmap {
        val w = stageH
        val h = stageW
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.BLACK)
        val videoW = h * 16f / 9f
        val videoLeft = (w - videoW) / 2f
        drawVideo(c, videoLeft, 0f, videoW, h.toFloat(), "OLD · 全屏横屏")
        drawStatusBar(c, w)
        text(c, "◀ 返回", 90f, h - 70f, 52f, Color.WHITE)
        text(c, "旧界面 OLD · 横屏播放器", 90f, 130f, 50f, Color.WHITE)
        text(c, "评论 2.3万", w - 420f, h - 70f, 48f, Color.WHITE, textRegular)
        text(c, "弹幕设置", w - 830f, h - 70f, 48f, Color.WHITE, textRegular)
        return bmp
    }

    private fun drawNewPortrait(): Bitmap {
        val w = stageW
        val h = stageH
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(27, 18, 10))
        drawStatusBar(c, w, dark = false)
        val videoH = w * 9f / 16f
        val videoTop = 280f
        drawVideo(c, 0f, videoTop, w.toFloat(), videoH, "NEW · 新竖屏界面")
        val headerTop = videoTop + videoH
        fill.color = Color.rgb(47, 31, 15)
        c.drawRect(0f, headerTop, w.toFloat(), headerTop + 200f, fill)
        text(c, "新界面 NEW · 竖屏详情", 54f, headerTop + 96f, 62f, Color.WHITE)
        text(c, "旋转结束后的最终页面", 54f, headerTop + 166f, 40f, Color.rgb(245, 210, 167), textRegular)
        val palette = intArrayOf(
            Color.rgb(99, 66, 38),
            Color.rgb(120, 82, 44),
            Color.rgb(84, 87, 62),
            Color.rgb(107, 61, 58),
        )
        var y = headerTop + 280f
        var i = 0
        while (y + 300f < h - 170f) {
            fill.color = palette[i % palette.size]
            c.drawRoundRect(RectF(44f, y, w - 44f, y + 260f), 34f, 34f, fill)
            text(c, "新推荐 ${i + 1}  ·  NEW UI", 92f, y + 156f, 55f, Color.WHITE)
            y += 310f
            i++
        }
        return bmp
    }

    private fun drawNewLandscape(): Bitmap {
        val w = stageH
        val h = stageW
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.BLACK)
        val videoW = h * 16f / 9f
        val videoLeft = (w - videoW) / 2f
        drawVideo(c, videoLeft, 0f, videoW, h.toFloat(), "NEW · 横屏全屏播放器")
        drawStatusBar(c, w)
        text(c, "◀ 返回", 90f, h - 70f, 52f, Color.WHITE)
        text(c, "新界面 NEW · 横屏播放器", 90f, 130f, 50f, Color.rgb(255, 214, 88))
        text(c, "评论 9.9万", w - 420f, h - 70f, 48f, Color.WHITE, textRegular)
        text(c, "清晰度 1080P", w - 900f, h - 70f, 48f, Color.WHITE, textRegular)
        return bmp
    }
}
