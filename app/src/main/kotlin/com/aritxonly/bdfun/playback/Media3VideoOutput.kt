@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.aritxonly.bdfun.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.view.LayoutInflater
import android.view.SurfaceView
import android.view.TextureView
import androidx.media3.common.VideoSize
import android.widget.FrameLayout
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.aritxonly.bdfun.R
import com.aritxonly.bdfun.core.application.PlaybackVideoOutputMode
import com.aritxonly.bdfun.feature.video.presentation.VideoOutput
import com.aritxonly.bdfun.infra.playback.Media3PlaybackController
import com.aritxonly.bdfun.infra.playback.Media3VideoHandoffOutput

internal class Media3VideoOutput(
    context: Context,
    private val controller: Media3PlaybackController,
    /** 0 自动 / 1 优先硬解 / 2 只用软解 / 3 只硬解；软解的输出缓冲不带 dataspace。 */
    private val decoderMode: Int = 0,
) : VideoOutput, Media3VideoHandoffOutput {
    override val view = FrameLayout(context)
    private val owner = com.aritxonly.bdfun.TeakOneTake.findActivity(context) as? com.aritxonly.bdfun.VideoActivity
    private val blur = owner?.videoBlur
    private var visible: PlayerView? = null
    private var sizeListener: Player.Listener? = null
    private var visibleMode = PlaybackVideoOutputMode.Standard

    override var mirrored: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            val current = visible ?: return
            val player = current.player ?: return
            if (visibleMode == PlaybackVideoOutputMode.DolbyVision) return
            if (decoderMode == 2) {
                current.videoSurfaceView?.scaleX = if (value) -1f else 1f
            } else {
                // SurfaceView 的视频由系统单独合成。只在镜像期间使用可变换的纹理，
                // 复用同一播放器和播放进度，关闭后恢复 SurfaceView 的直通色彩。
                remove(current)
                visible = newView(player, visibleMode).also { view.addView(it, size()) }
            }
        }

    override var resizeMode: Int = 0
        set(value) {
            field = value
            visible?.resizeMode = aspectMode()
        }

    init {
        controller.attachVideoOutput(this)
    }

    override fun show(player: Player, mode: PlaybackVideoOutputMode) {
        if (visible?.player === player && visibleMode == mode) return
        remove(visible)
        visibleMode = mode
        visible = newView(player, mode).also { view.addView(it, size()) }
        owner?.closingOutput = java.lang.ref.WeakReference(this)
    }

    fun clearClosingSurface() {
        val output = visible ?: return
        val surface = output.videoSurfaceView as? SurfaceView ?: return
        if (surface.isAttachedToWindow) output.player?.clearVideoSurfaceView(surface)
    }

    override fun captureThirdSize(): Bitmap? {
        val texture = visible?.videoSurfaceView as? TextureView ?: return null
        if (texture.width <= 0 || texture.height <= 0) return null
        val width = (texture.width / 3).coerceAtLeast(1)
        val height = (texture.height / 3).coerceAtLeast(1)
        return runCatching { texture.getBitmap(width, height) }.getOrNull()
    }

    override suspend fun portraitTransitionFrame(): Bitmap? {
        if (visibleMode != PlaybackVideoOutputMode.Standard) return null
        val surface = visible?.videoSurfaceView as? SurfaceView ?: return captureThirdSize()
        if (!surface.isAttachedToWindow || !surface.holder.surface.isValid ||
            surface.width <= 0 || surface.height <= 0) return null
        // 只复制视频面，避开控件和弹幕。限制长边，避免全分辨率 GPU 回读。
        val scale = minOf(1f, 720f / maxOf(surface.width, surface.height))
        val frame = Bitmap.createBitmap((surface.width * scale).toInt().coerceAtLeast(1),
            (surface.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        return kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
            try {
                android.view.PixelCopy.request(surface, frame, { result ->
                    val valid = result == android.view.PixelCopy.SUCCESS && surface === visible?.videoSurfaceView
                    continuation.resumeWith(Result.success(if (valid) frame else null))
                }, android.os.Handler(android.os.Looper.getMainLooper()))
            } catch (_: IllegalArgumentException) {
                continuation.resumeWith(Result.success(null))
            }
        }
    }

    override fun release() {
        if (owner?.closingOutput?.get() === this) owner.closingOutput = null
        controller.detachVideoOutput(this)
        remove(visible)
        visible = null
    }

    private fun newView(player: Player, mode: PlaybackVideoOutputMode): PlayerView {
        // 统一走 SurfaceView：颜色交给硬件合成器按 dataspace 转换，和 PiliPlus/系统播放器一致。
        // 原实现在普通画质用 TextureView（为了纹理变换/抓帧），但 GL 采样不做色彩空间转换
        // （limited 不展开、BT.601/709 不换算），实测饱和度 0.364（PiliPlus 0.461）、
        // 黑位抬升、整体发白过曝，见 issue #248。
        // 例外：「只用软件解码」时 c2.android 的 YUV buffer 不带 dataspace，
        // SurfaceView 的合成器会把它当错格式处理（绿屏），这条路径保留纹理表面。
        val layout = if ((decoderMode == 2 || mirrored) && mode != PlaybackVideoOutputMode.DolbyVision) {
            R.layout.teak_player_view
        } else R.layout.teak_player_view_surface
        return (LayoutInflater.from(view.context).inflate(layout, view, false) as PlayerView).apply {
            keepScreenOn = false
            setKeepContentOnPlayerReset(true)
            useController = false
            resizeMode = aspectMode()
            setShutterBackgroundColor(Color.BLACK)
            if (mode != PlaybackVideoOutputMode.DolbyVision) setBackgroundColor(Color.BLACK)
            // 竖屏展开逐帧改变 View 高度，解码缓冲保持视频尺寸，避免反复重建表面。
            val surface = videoSurfaceView as? SurfaceView
            if (surface != null && mode == PlaybackVideoOutputMode.Standard) {
                val listener = object : Player.Listener {
                    private var fixed = false
                    override fun onRenderedFirstFrame() { blur?.resetFrame(surface) }
                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        if (videoSize.width <= 0 || videoSize.height <= 0) return
                        if (videoSize.height > videoSize.width) {
                            surface.holder.setFixedSize(videoSize.width, videoSize.height)
                            fixed = true
                        } else if (fixed) {
                            surface.holder.setSizeFromLayout()
                            fixed = false
                        }
                    }
                }
                blur?.attach(surface, player)
                sizeListener = listener
                player.addListener(listener)
                listener.onVideoSizeChanged(player.videoSize)
            }
            if (mirrored && videoSurfaceView is TextureView) videoSurfaceView?.scaleX = -1f
            this.player = player
        }
    }

    private fun remove(playerView: PlayerView?) {
        if (playerView == null) return
        (playerView.videoSurfaceView as? SurfaceView)?.let { blur?.detach(it) }
        sizeListener?.let { playerView.player?.removeListener(it) }
        sizeListener = null
        playerView.player = null
        view.removeView(playerView)
    }

    private fun size() = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
    )

    private fun aspectMode() = when (resizeMode) {
        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
}
