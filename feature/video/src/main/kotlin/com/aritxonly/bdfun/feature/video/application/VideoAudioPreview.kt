package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.VideoPlaybackRepository
import com.aritxonly.bdfun.core.domain.VideoRepository
import com.aritxonly.bdfun.core.domain.VideoStreamRequest
import com.aritxonly.bdfun.core.model.video.VideoMusicMv

/** 只在用户点播后读取当前账号的播放源，不能回退到视频流或其他分 P。 */
class VideoAudioPreview(private val videos: VideoRepository, private val playback: VideoPlaybackRepository) {
    suspend fun resolve(mv: VideoMusicMv, codec: String, cdn: String): String? {
        if (mv.bvid.isBlank()) return null
        val detail = (videos.videoDetail(mv.bvid) as? Outcome.Success)?.value ?: return null
        if (mv.aid > 0 && detail.aid != mv.aid) return null
        val cid = mv.cid.takeIf { it > 0 } ?: detail.cid.takeIf { detail.pages.size <= 1 } ?: return null
        val page = detail.pages.firstOrNull { it.cid == cid }
        if (cid <= 0 || (page == null && cid != detail.cid)) return null
        val request = VideoStreamRequest(detail, 32, cid, page?.duration ?: detail.duration, codec, cdn)
        val info = (playback.playInfo(request) as? Outcome.Success)?.value ?: return null
        return info.audioUrl?.takeIf { it.isNotBlank() }
    }
}
