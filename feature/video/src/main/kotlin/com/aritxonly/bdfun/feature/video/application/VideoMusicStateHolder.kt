package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.domain.VideoMetadataRepository
import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VideoMusicState(
    val loading: Boolean = true,
    val detail: VideoMusicDetail? = null,
    val videos: List<VideoItem> = emptyList(),
    val error: String? = null,
    val updatingWish: Boolean = false,
    val wishError: String? = null,
)

class VideoMusicStateHolder(private val repository: VideoMetadataRepository) {
    private val mutable = MutableStateFlow(VideoMusicState())
    val state = mutable.asStateFlow()
    private var generation = 0L
    private var musicId = ""
    private val lock = Any()
    private var wishInFlight = false

    suspend fun load(song: VideoMusic, videos: Boolean) {
        val request = synchronized(lock) {
            musicId = if (videos) "" else song.id
            mutable.value = VideoMusicState()
            ++generation
        }
        val next = when {
            song.id.isBlank() -> VideoMusicState(loading = false)
            videos -> when (val result = repository.musicVideos(song.id)) {
                is Outcome.Success -> VideoMusicState(false, videos = result.value)
                is Outcome.Failure -> VideoMusicState(false, error = result.error.messageOr("视频加载失败"))
            }
            else -> when (val result = repository.musicDetail(song.id, song.aid, song.cid)) {
                is Outcome.Success -> VideoMusicState(false, detail = result.value)
                is Outcome.Failure -> VideoMusicState(false, error = result.error.messageOr("音乐详情加载失败"))
            }
        }
        synchronized(lock) { if (generation == request) mutable.value = next }
    }

    fun clearWishError() = synchronized(lock) {
        mutable.value = mutable.value.copy(wishError = null)
    }

    suspend fun toggleWish() {
        val operation = synchronized(lock) {
            val current = mutable.value
            val detail = current.detail
            if (current.loading || wishInFlight || detail == null || musicId.isBlank()) return
            wishInFlight = true
            mutable.value = current.copy(updatingWish = true, wishError = null)
            Triple(generation, musicId, detail.wishListen)
        }
        try {
            val result = repository.updateMusicWish(operation.second, !operation.third)
            synchronized(lock) {
                if (generation != operation.first) return@synchronized
                val current = mutable.value
                mutable.value = when (result) {
                    is Outcome.Success -> current.copy(detail = current.detail?.let { detail ->
                        detail.copy(wishListen = !operation.third, stats = detail.stats.copy(
                            wishCount = (detail.stats.wishCount + if (operation.third) -1 else 1).coerceAtLeast(0),
                        ))
                    })
                    is Outcome.Failure -> current.copy(wishError = result.error.messageOr("操作失败"))
                }
            }
        } finally {
            synchronized(lock) {
                wishInFlight = false
                if (generation == operation.first) mutable.value = mutable.value.copy(updatingWish = false)
            }
        }
    }
}
