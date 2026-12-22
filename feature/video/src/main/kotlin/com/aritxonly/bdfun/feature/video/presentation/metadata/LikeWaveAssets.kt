package com.aritxonly.bdfun.ui

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import kotlin.math.sqrt

/** ChargeLensDemo 的径向查找表和粒子轨迹。仅在首次长按时在后台解码。 */
internal class LikeWaveAssets(assets: AssetManager) {
    private fun AssetManager.texture(name: String) =
        open("like_wave/$name.png").use { requireNotNull(BitmapFactory.decodeStream(it)) }

    private val normal = assets.texture("normal")
    private val animation = assets.texture("anim")
    private val environment = assets.texture("env")
    private val source = assets.open("like_wave/lens.agsl").bufferedReader().use { it.readText() }
    val particles = assets.texture("particle").run {
        IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    }

    fun shader() = RuntimeShader(source).apply {
        setInputShader("normals", normal.linearShader(Shader.TileMode.REPEAT))
        setInputShader("animation", animation.linearShader(Shader.TileMode.REPEAT))
        setInputShader("environment", environment.linearShader())
    }
}

internal fun Bitmap.linearShader(timeMode: Shader.TileMode = Shader.TileMode.CLAMP) =
    BitmapShader(this, Shader.TileMode.CLAMP, timeMode).apply {
        setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
    }

internal class LikeWaveParticles(private val pixels: IntArray) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        color = android.graphics.Color.WHITE
    }
    // 以亮度分组，1024 次单粒子绘制合并为至多 8 次 drawPoints。
    private val groups = Array(8) { FloatArray(1024 * 2) }
    private val counts = IntArray(groups.size)

    fun prepare(radius: Float, phase: Float) {
        counts.fill(0)
        val row = (1f - phase) * 0.9f * 67
        val base = row.toInt() * 1024
        val f = row - row.toInt()
        for (i in 0 until 1024) {
            val a = pixels[base + i]
            val b = pixels[base + i + 1024]
            val g = channel(a, b, 8, f)
            if (g < 5f) continue
            // R/B 为带符号的平面坐标，G 为亮度。按正方形画布还原径向运动。
            val x = (channel(a, b, 16, f) - 127.5f) / 85f
            val y = (channel(a, b, 0, f) - 127.5f) / 85f
            val length = sqrt(x * x + y * y)
            val scale = radius * (0.54f + 0.14f / length)
            val bucket = (g / 32f).toInt()
            val points = groups[bucket]
            val index = counts[bucket]
            points[index] = radius + x * scale
            points[index + 1] = radius - y * scale
            counts[bucket] = index + 2
        }
        paint.strokeWidth = (radius * 0.014f).coerceIn(1.8f, 5.2f)
    }

    fun draw(canvas: Canvas, opacity: Float) {
        for (index in groups.indices) {
            if (counts[index] == 0) continue
            paint.alpha = ((index + 0.5f) * 26.5f * opacity).toInt()
            canvas.drawPoints(groups[index], 0, counts[index], paint)
        }
    }

    private fun channel(a: Int, b: Int, shift: Int, f: Float): Float {
        val start = (a shr shift) and 255
        return start + (((b shr shift) and 255) - start) * f
    }
}
