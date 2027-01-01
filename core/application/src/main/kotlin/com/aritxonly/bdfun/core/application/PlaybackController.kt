package com.aritxonly.bdfun.core.application

import kotlinx.coroutines.flow.StateFlow

enum class PlaybackPhase { Idle, Buffering, Ready, Ended }
data class PlaybackFailure(val code: String, val message: String?)
enum class PlaybackVideoOutputMode { Standard, Hdr, DolbyVision }

data class PlaybackVideoTarget(
    val qualityId: Int,
    val mode: PlaybackVideoOutputMode,
)

/** 播放器当前真正选中的视频轨，来自 Media3 的 Format，不是设置里的期望档位。 */
data class PlaybackVideoTrack(
    val id: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val bitrate: Int = 0,
    val codecs: String? = null,
)

/** 解码后的画面尺寸与实际视频轨；轨信息用于显示自动档真正选中的清晰度。 */
data class PlaybackVideoFrame(
    val width: Int = 0,
    val height: Int = 0,
    val track: PlaybackVideoTrack? = null,
)

data class PlaybackSnapshot(
    val playing: Boolean = false, val playWhenReady: Boolean = false,
    val phase: PlaybackPhase = PlaybackPhase.Idle, val ready: Boolean = false, val ended: Boolean = false,
    val positionMs: Long = 0, val bufferedMs: Long = 0, val durationMs: Long = 0,
    val speed: Float = 1f, val error: PlaybackFailure? = null,
    /** 默认值表示画面尚未就绪。 */
    val videoFrame: PlaybackVideoFrame = PlaybackVideoFrame(),
) {
    /** 0 表示尚未就绪，用于把覆盖层限制在真实画面内。 */
    val videoWidth: Int get() = videoFrame.width
    val videoHeight: Int get() = videoFrame.height
    val videoTrack: PlaybackVideoTrack? get() = videoFrame.track
}
/** 自动恢复才检查此条件，用户手动点播放仍允许从头重播。 */
fun PlaybackSnapshot.canResumeAfterInterruption(): Boolean =
    !ended && !playWhenReady && (phase == PlaybackPhase.Ready || phase == PlaybackPhase.Buffering)

data class PlaybackSource(
    val videoUrl: String, val audioUrl: String? = null,
    val headers: Map<String, String> = emptyMap(), val userAgent: String,
    val resumePositionMs: Long = 0, val autoPlay: Boolean = true, val speed: Float = 1f,
    val mediaKey: String? = null,
    /** 投屏优先用能带声音的渐进流（durl）；没有时才退回 [videoUrl]。 */
    val castUrl: String? = null,
    /** 非 null 时用本地 MPD 播放：换档只改轨道选择，不重建播放源，音频不会断。 */
    val dash: PlaybackDashSource? = null,
    val videoTarget: PlaybackVideoTarget? = null,
)

/** 前台、后台和系统媒体控件共享传输控制，不暴露 Media3 或 Android 类型。 */
interface PlaybackController {
    val state: StateFlow<PlaybackSnapshot>
    fun refresh(): PlaybackSnapshot
    /**
     * 只读当前播放位置：不读设置、不加锁、不发布状态。
     * 给弹幕时钟、常显进度条这类高频读取用，避免每秒几十次惊动整棵界面。
     */
    fun currentPositionMs(): Long = state.value.positionMs
    fun prepare(source: PlaybackSource)
    /**
     * 只换视频档位：当前已经是同一内容的 DASH 自适应源时，直接改轨道选择。
     *
     * @return true 表示已经在原位切换（播放位置/音频轨都没动）；false 表示调用方要按原方式重建播放源。
     */
    fun selectVideoQuality(qualityId: Int): Boolean = false
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    /**
     * 跳到指定位置并起播：评论时间点、弹幕跳转用。
     *
     * 只 [seekTo] 在暂停时只会挪进度条；而先 play 再 seek 又会被 Ended 的重播逻辑拉回 0，
     * 所以把「清结束标记 + seek + play」收成一个动作，具体实现可绕开自己的重播分支。
     */
    fun seekToAndPlay(positionMs: Long) {
        acknowledgeEnd()
        seekTo(positionMs)
        play()
    }
    fun setSpeed(speed: Float)
    fun acknowledgeEnd()
    /** 已脱离页面且不再复用。先停止输出，再由持有者安排最终释放。 */
    fun stopForRelease() = pause()
    fun release()
    fun addListener(listener: Listener)
    fun removeListener(listener: Listener)

    /** 当前视频直链；投屏需要把同一地址交给电视端。没有可投源时为 null。 */
    val currentMediaUrl: String? get() = null
    /** 当前播放器网络请求累计接收字节数。 */
    val transferredBytes: Long get() = 0L

    interface Listener {
        fun onRenderedFirstFrame() {}
        fun onPlayingChanged(playing: Boolean) {}
        fun onPhaseChanged(phase: PlaybackPhase) {}
        fun onError(error: PlaybackFailure) {}
    }
}
