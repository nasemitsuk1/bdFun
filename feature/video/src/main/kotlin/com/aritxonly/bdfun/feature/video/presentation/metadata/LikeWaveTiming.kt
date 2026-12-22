package com.aritxonly.bdfun.ui

internal const val TripleStartDelayMs = 280L
internal const val TripleHoldMs = 1280L

internal data class LikeWaveBeat(val atMs: Long, val amplitude: Int)

// 每圈 5000 / 3 ms，轻震落在波纹的起点、24%、45%、63% 处。
internal val likeWaveBeats = listOf(
    LikeWaveBeat(0L, 42),
    LikeWaveBeat(400L, 62),
    LikeWaveBeat(750L, 86),
    LikeWaveBeat(1050L, 115),
)

// ChargeLensView 的 fract(elapsedMs * 0.0006)：5 秒恰好三周。
// 先取模再转 Float，长按时也保持毫秒精度。贴图本身包含多道连续的波峰。
internal fun likeWavePhase(elapsedMs: Long): Float =
    ((elapsedMs % 5000L) * 3L % 5000L) / 5000f

// 只对整个手势做一次入场和退场。松手后时间仍向前走，不能定格最后一帧。
internal fun likeWaveOpacity(elapsedMs: Long, sinceReleaseMs: Long, completed: Boolean): Float {
    val enter = ((elapsedMs - sinceReleaseMs) / 1400f).coerceAtMost(1f)
    val releaseDuration = if (completed) 600f else 160f
    val exit = (sinceReleaseMs / releaseDuration).coerceAtMost(1f)
    return enter * (1f - exit)
}
