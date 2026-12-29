package com.aritxonly.bdfun.infra.playback

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.aritxonly.bdfun.core.application.ForegroundPlaybackAttachment
import com.aritxonly.bdfun.core.application.PlaybackController
import com.aritxonly.bdfun.core.application.PlaybackSource
import com.aritxonly.bdfun.core.domain.playbackIntentIsPlaying
import com.aritxonly.bdfun.core.model.video.VideoItemExtras
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 原生播放器/token、后台交接和释放线程归平台层，应用壳只提供配置与UI投影。 */
open class AndroidBackgroundPlayback(
    protected val session: com.aritxonly.bdfun.core.application.PlaybackSessionStateHolder,
    private val queue: com.aritxonly.bdfun.core.application.BackgroundQueueLoader,
    private val ports: BackgroundPlaybackPlatformPorts,
) : com.aritxonly.bdfun.core.application.BackgroundDiscPlayback, ForegroundPlaybackAttachment {

    override val playbackSnapshot get() = session.controller?.refresh() ?: session.state.value.playback
    override val state get() = session.state
    // app的Compose投影覆写这两个接缝，保持原读取与同步更新时机。
    protected open val snapshot get() = session.state.value
    protected open fun sync() {}
    val fullscreen get() = snapshot.fullscreen
    override fun updateFullscreen(owner: Any, value: Boolean) { session.setFullscreen(owner, value); sync() }
    val active get() = snapshot.active
    val detached get() = snapshot.detached
    override val playing get() = snapshot.playback.playing
    override val positionMs get() = snapshot.playback.positionMs
    override val durationMs get() = snapshot.playback.durationMs
    override var video: VideoItem?
        get() = snapshot.video
        set(value) { session.updateMetadata(value, title, author, cover); sync() }
    override var title: String
        get() = snapshot.title
        set(value) { session.updateMetadata(video, value, author, cover); sync() }
    override var author: String
        get() = snapshot.author
        set(value) { session.updateMetadata(video, title, value, cover); sync() }
    override var cover: String
        get() = snapshot.cover
        set(value) { session.updateMetadata(video, title, author, value); sync() }
    override val shareUrl: String
        get() = video?.bvid?.takeIf { it.isNotBlank() }?.let { "https://www.bilibili.com/video/$it" }.orEmpty()

    private var detail: VideoDetail? = null
    private var currentCid: Long = 0L
    private var qualityId: Int = 0

    private var token: Any? = null
    fun ownsForeground(host: Any): Boolean =
        (token as? com.aritxonly.bdfun.core.application.ForegroundPlaybackOwner)?.host === host &&
            !session.state.value.detached

    private var actions: ForegroundPlaybackAttachment.Actions? = null
    private var appContext: Context? = null

    private var detachedPlayer: PlaybackController? = null
    private var detachedScope: CoroutineScope? = null

    override fun attach(token: Any, playback: PlaybackController, actions: ForegroundPlaybackAttachment.Actions) {
        this.token = token
        this.actions = actions
        session.attach(token, playback)
        sync()
    }

    override fun detach(token: Any) {
        if (this.token !== token) return
        this.token = null
        if (detached || session.state.value.handOffRequested) {
            session.detach(token)
            actions = null
            return
        }
        session.detach(token)
        clearState()
    }

    fun updateInfo(video: VideoItem?, title: String, author: String, cover: String) {
        this.video = video
        this.title = title
        this.author = author
        this.cover = cover
    }

    fun updateSession(
        video: VideoItem?,
        detail: VideoDetail?,
        currentCid: Long,
        qualityId: Int,
    ) {
        if (video != null) this.video = video
        this.detail = detail
        this.currentCid = currentCid
        this.qualityId = qualityId
    }

    /** 视频页按返回时调用：先标记“要交棒”，随后正常 finish 让系统播一镜到底退出动画。 */
    fun requestHandOff() {
        session.requestHandOff(); sync()
    }

    fun cancelHandOff() {
        session.cancelHandOff(); sync()
    }

    fun shouldHandOff(player: PlaybackController) = session.shouldHandOff(player)
    fun cancelHandOff(player: PlaybackController) {
        if (!session.shouldHandOff(player)) return
        session.cancelHandOff(player)
        sync()
    }

    /** 把仍在使用中的 ExoPlayer 交给后台。必须在 exo.release() 之前调用。 */
    fun adopt(exo: PlaybackController, context: Context) {
        if (detached) {
            // 后台槽位已被释放：不能把传进来的播放器静默丢掉（会连同解码器泄漏）。
            runCatching { exo.release() }
            return
        }
        session.adopt(exo); sync()
        session.cancelHandOff(); sync()
        actions = null
        appContext = context.applicationContext
        detachedPlayer = exo
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        detachedScope = scope
        scope.launch {
            while (isActive) {
                val playback = exo.refresh()
                if (ports.debug) {
                    ports.debugLog("BGP_STATE",
                        "id=${System.identityHashCode(exo)} position=${playback.positionMs} " +
                            "playing=${playback.playing} speed=${playback.speed}")
                }
                // 播放中每秒发布进度，暂停后依赖控制器的播放状态回调恢复。
                if (playback.playing) delay(1_000L) else exo.state.first { it.playing }
            }
        }
        startKeepAlive(context)
    }

    fun startKeepAlive(context: Context) {
        appContext = context.applicationContext
        if (!PlaybackNotificationArbiter.reserveServiceStart()) return
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ports.serviceClass)
                    .setAction(ports.startAction),
            )
        }.onFailure { PlaybackNotificationArbiter.stopService(context) }
    }

    fun stopKeepAlive() {
        if (detached) return
        val ctx = appContext ?: return
        if (PlaybackNotificationArbiter.stopService(ctx)) {
            runCatching { ctx.stopService(Intent(ctx, ports.serviceClass)) }
        }
    }

    override fun next() {
        if (detached) {
            skipDetached(1)
        } else {
            actions?.next()
        }
    }

    override fun previous() {
        if (detached) {
            skipDetached(-1)
        } else {
            actions?.previous()
        }
    }

    override fun togglePlayPause() {
        val exo = detachedPlayer
        if (detached && exo != null) {
            // 播完后 playWhenReady 仍是 true，按它判会变成“再暂停一次”，这里要能重播。
            val tick = exo.refresh()
            if (playbackIntentIsPlaying(tick.ended, tick.playWhenReady)) exo.pause() else exo.play()
        } else {
            actions?.togglePlayPause()
        }
    }

    override fun boostStart() {
        if (detached) {
            detachedPlayer?.let { exo ->
                if (!exo.refresh().playing) return
                exo.setSpeed(ports.settings().boostDefaultSpeed)
            }
        } else {
            actions?.boostStart()
        }
    }

    override fun boostEnd() {
        if (detached) {
            detachedPlayer?.setSpeed(ports.settings().defaultPlaybackSpeed)
        } else {
            actions?.boostEnd()
        }
    }

    /** 唱片上旋转手指调进度。 */
    fun seekTo(ms: Long) {
        val max = durationMs.coerceAtLeast(0L)
        val target = if (max > 0L) ms.coerceIn(0L, max) else ms.coerceAtLeast(0L)
        if (detached) {
            detachedPlayer?.seekTo(target)
        } else {
            actions?.seekTo(target)
        }
    }

    /** 上滑退出：停掉后台播放器和常驻通知。 */
    override fun exit() {
        ports.trace(
            "BGP",
            "exit() detached=$detached actions=${actions != null}",
        )
        if (detached) {
            stopDetached()
        } else {
            actions?.exit()
            clearState()
        }
        ports.trace("BGP", "exit() done")
    }

    /** 打开新视频或单击唱片前调用：释放后台播放器，避免两路声音。 */
    fun stopDetached(scheduleRelease: ((() -> Unit) -> Unit)? = null) {
        if (!detached) return
        val t0 = SystemClock.elapsedRealtime()
        val exo = detachedPlayer
        val scope = detachedScope
        // 先只做不阻塞的事：把界面状态清掉，重活全部交给后台线程。
        detachedPlayer = null
        detachedScope = null
        session.cancelHandOff(); sync()
        clearState()
        ports.trace(
            "BGP",
            "stopDetached: state cleared in ${SystemClock.elapsedRealtime() - t0}ms",
        )
        // Media3 的 release 必须回播放器线程。先让内部播放线程拆解解码器，
        // 新页面有转场时再错开最后的同步等待。旧队列任务不能继续准备媒体。
        scope?.cancel()
        if (exo == null) return
        if (scheduleRelease == null) {
            try { exo.pause() } finally {
                android.os.Handler(android.os.Looper.getMainLooper()).post { exo.release() }
            }
        } else {
            try { exo.stopForRelease() } finally { scheduleRelease(exo::release) }
        }
    }

    private fun clearState() {
        queue.invalidate()
        token = null
        actions = null
        session.clear()
        sync()
        stopKeepAlive()
        detail = null
        currentCid = 0L
        qualityId = 0
    }

    private fun skipDetached(delta: Int) {
        val exo = detachedPlayer ?: return
        val d = detail ?: return
        val scope = detachedScope ?: return
        scope.launch {
            val track = queue.skip(d, currentCid, delta, qualityId,
                ports.settings().codecPreference, ports.settings().cdnService) ?: return@launch
            if (detachedPlayer !== exo || !detached) return@launch
            exo.prepare(PlaybackSource(
                videoUrl = track.audioUrl, userAgent = ports.userAgent,
                headers = mapOf("Referer" to "https://www.bilibili.com/video/${track.detail.bvid}/"),
            ))
            detail = track.detail
            currentCid = track.cid
            title = track.detail.title
            author = track.detail.ownerName
            cover = track.detail.cover
            video = track.detail.toVideoItem(currentCid)
        }
    }

    private fun VideoDetail.toVideoItem(cid: Long = this.cid): VideoItem = VideoItem(
        bvid = bvid,
        aid = aid,
        title = title,
        cover = cover,
        ownerName = ownerName,
        ownerFace = ownerFace,
        ownerMid = ownerMid,
        play = play,
        danmaku = danmaku,
        duration = duration,
        pubdate = pubdate,
        extras = VideoItemExtras(
            cid = cid,
            startPosition = com.aritxonly.bdfun.core.model.video.VideoStartPosition(ms = positionMs),
        ),
    )
}
