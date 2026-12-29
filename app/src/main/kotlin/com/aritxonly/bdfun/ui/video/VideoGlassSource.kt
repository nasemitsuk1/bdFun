package com.aritxonly.bdfun.ui

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.*
import androidx.media3.common.Player
import com.aritxonly.bdfun.TeakOneTake
import com.aritxonly.bdfun.VideoActivity
import com.aritxonly.teakui.material.LocalTeakBackdrop
import top.yukonga.miuix.kmp.blur.Backdrop
import kotlin.math.roundToInt

/** 一个播放窗口只采一份低分辨率影像。仅当玻璃实际覆盖视频时才触发，不替换播放表面。 */
internal class VideoBlurSampler {
    private val handler = Handler(Looper.getMainLooper())
    private var target by mutableStateOf<SurfaceView?>(null)
    private var player: Player? = null
    private val location = IntArray(2)
    private val visible = Rect()
    private var pending = false
    private var frame by mutableStateOf<Bitmap?>(null)
    private var spare: Bitmap? = null

    fun attach(surface: SurfaceView, source: Player) {
        target = surface
        player = source
        frame = null
    }

    private var generation by mutableIntStateOf(0)

    fun resetFrame(surface: SurfaceView) {
        if (target !== surface) return
        generation++
        frame = null
    }

    fun detach(surface: SurfaceView) {
        if (surface !== target) return
        target = null
        player = null
        frame = null
        spare = null
    }

    fun draw(scope: DrawScope, coords: LayoutCoordinates, factor: Float) {
        val view = target ?: return
        if (!view.isShown || !coords.isAttached || !view.getLocalVisibleRect(visible)) return
        val activity = TeakOneTake.findActivity(view.context) ?: return
        if ((activity as? VideoActivity)?.oneTakeRunning == true || !activity.hasWindowFocus() || activity.isFinishing ||
            activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0) return
        view.getLocationOnScreen(location)
        val origin = coords.positionOnScreen()
        val x = location[0] - origin.x
        val y = location[1] - origin.y
        if (x + visible.right <= 0 || y + visible.bottom <= 0 ||
            x + visible.left >= coords.size.width || y + visible.top >= coords.size.height) return
        val image = frame
        val version = generation
        if (!pending && (image == null || player?.isPlaying == true)) request(view, version)
        if (image == null) return
        val scale = factor.coerceAtLeast(1f)
        with(scope) {
            clipRect(
                (x + visible.left) / scale, (y + visible.top) / scale,
                (x + visible.right) / scale, (y + visible.bottom) / scale,
            ) {
                drawImage(image.asImageBitmap(), dstOffset = IntOffset((x / scale).roundToInt(), (y / scale).roundToInt()),
                    dstSize = IntSize((view.width / scale).roundToInt(), (view.height / scale).roundToInt()))
            }
        }
    }

    private fun request(view: SurfaceView, version: Int) {
        pending = true
        handler.postDelayed({
            if (target !== view || (TeakOneTake.findActivity(view.context) as? VideoActivity)?.oneTakeRunning == true ||
                !view.isShown || !view.hasWindowFocus() || !view.holder.surface.isValid) {
                pending = false
                return@postDelayed
            }
            val ratio = 180f / maxOf(view.width, view.height, 1)
            val w = (view.width * ratio).roundToInt().coerceAtLeast(1)
            val h = (view.height * ratio).roundToInt().coerceAtLeast(1)
            val next = spare?.takeIf { it.width == w && it.height == h }
                ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                PixelCopy.request(view, next, { result ->
                    pending = false
                    if (version != generation && target === view) generation++
                    if (version == generation && target === view && result == PixelCopy.SUCCESS) {
                        spare = frame
                        frame = next
                    }
                }, handler)
            } catch (_: IllegalArgumentException) {
                // Surface 在校验之后可能因转屏销毁。保留页面原有底片。
                pending = false
            }
        }, 100L)
    }
}

@Composable
internal fun VideoGlassSource(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sampler = (TeakOneTake.findActivity(context) as? VideoActivity)?.videoBlur
    val page = LocalTeakBackdrop.current
    if (sampler == null || page == null) return content()
    val source = remember(page, sampler) {
        object : Backdrop by page {
            override val isCoordinatesDependent get() = true
            override fun DrawScope.drawBackdrop(density: Density, coordinates: LayoutCoordinates?,
                layerBlock: (GraphicsLayerScope.() -> Unit)?, downscaleFactor: Float) {
                with(page) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
                if (coordinates != null) sampler.draw(this, coordinates, downscaleFactor)
            }
        }
    }
    CompositionLocalProvider(LocalTeakBackdrop provides source) {
        com.aritxonly.teakui.chrome.TeakPageMaterialFrom(source) { content() }
    }
}
