package com.aritxonly.bdfun.di

import android.content.Context
import com.aritxonly.bdfun.BuildConfig
import com.aritxonly.bdfun.core.application.identity
import com.aritxonly.bdfun.data.BiliApi
import com.aritxonly.bdfun.data.LogCollector
import com.aritxonly.bdfun.infra.playback.VideoEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class VideoPlaybackFactory(
    private val container: AppContainer, context: Context?, private val presentationScope: CoroutineScope,
) {
    private val settings get() = container.settings
    private val bufferHistory by lazy { com.aritxonly.bdfun.infra.storage.AndroidBufferHistoryStore(requireNotNull(context)) }
    private val playbackLog: ((String) -> Unit)? =
        if (BuildConfig.DEBUG) { message -> LogCollector.record("PLAYBACK_TRACE", message) } else null
    private val openingPlayers = mutableMapOf<Context, OpeningPlayer>()

    fun close() {
        openingPlayers.values.forEach { it.ready?.releaseUnused() }
        openingPlayers.clear()
    }

    private fun engine(app: Context, mode: Int, eq: Boolean) = VideoEngine(
        app, mode, com.aritxonly.bdfun.core.domain.buffering.BufferSession(bufferHistory), eq, playbackLog,
    )

    private class OpeningPlayer(val mode: Int, val eq: Boolean) {
        var ready: VideoEngine? = null
    }

    // 主线程独占交接。快退、设置变化或播放先于预热完成时，丢弃未用的引擎，绝不等待。
    fun prepareOpeningPlayer(owner: Context): AutoCloseable {
        val pending = OpeningPlayer(settings.decoderMode, settings.loudnessEq)
        val app = owner.applicationContext
        openingPlayers.put(owner, pending)?.ready?.releaseUnused()
        presentationScope.launch(Dispatchers.Default) {
            val built = try {
                engine(app, pending.mode, pending.eq)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                LogCollector.record("PLAYBACK_TRACE", "预热不可用: ${error.javaClass.simpleName}")
                return@launch
            }
            withContext(Dispatchers.Main.immediate + NonCancellable) {
                if (openingPlayers[owner] === pending && presentationScope.isActive) pending.ready = built
                else built.releaseUnused()
            }
        }
        val handle = AutoCloseable {
            if (openingPlayers.remove(owner, pending)) pending.ready?.releaseUnused()
        }
        // 播放源不可用或页面改走其他入口时，预热资源不能一直留到退出。
        presentationScope.launch {
            delay(2500)
            handle.close()
        }
        return handle
    }

    fun createPlaybackController(context: Context, decoderMode: Int): com.aritxonly.bdfun.feature.video.presentation.VideoPlaybackPlatform {
        val pending = openingPlayers.remove(context)
        val eq = settings.loudnessEq
        val prepared = pending?.ready?.takeIf { pending.mode == decoderMode && pending.eq == eq }
        if (prepared == null) pending?.ready?.releaseUnused()
        return com.aritxonly.bdfun.playback.AndroidVideoPlaybackPlatform(
            com.aritxonly.bdfun.infra.playback.Media3PlaybackController(context.applicationContext,
                prepared ?: engine(context.applicationContext, decoderMode, eq),
                { (container.sessionController.identity.mid?.takeIf { it > 0 }?.toString().orEmpty()) to settings.adaptiveBuffering },
                playbackLog,
                settings.state.map { settings.repository.playback.allowConcurrentPlayback }.distinctUntilChanged(),
            ), container.mediaControls, decoderMode)
    }

    fun audioPreview(context: Context, bvid: String,
        status: (com.aritxonly.bdfun.core.application.AudioPreviewStatus) -> Unit,
    ): com.aritxonly.bdfun.core.application.AudioPreviewController =
        com.aritxonly.bdfun.infra.playback.Media3AudioPreview(context, BiliApi.UA,
            mapOf("Referer" to "https://www.bilibili.com/video/$bvid/"), status)

    fun createInlinePlayback(context: Context, bvid: String, muted: Boolean): com.aritxonly.bdfun.ui.InlinePlaybackRuntime {
        val controller = com.aritxonly.bdfun.infra.playback.Media3InlinePlaybackController(context, muted, BiliApi.UA,
            mapOf("Referer" to "https://www.bilibili.com/video/$bvid/"))
        return com.aritxonly.bdfun.ui.InlinePlaybackRuntime(controller, controller::bindSurface)
    }
}
