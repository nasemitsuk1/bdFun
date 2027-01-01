package com.aritxonly.bdfun.core.model.video

data class VideoMusic(
    val id: String, val title: String, val actor: String, val jumpUrl: String,
    val aid: Long = 0, val cid: Long = 0, val cover: String = "",
)

data class VideoMusicArtist(val mid: Long = 0, val name: String = "", val face: String = "", val identity: String = "")

data class VideoMusicDetail(
    val title: String = "", val originArtist: String = "", val originArtistList: String = "",
    val album: String = "", val musicSource: String = "", val musicPublish: String = "",
    val artists: List<VideoMusicArtist> = emptyList(),
    val mv: VideoMusicMv = VideoMusicMv(),
    val stats: VideoMusicStats = VideoMusicStats(),
    val comments: VideoMusicComments = VideoMusicComments(),
    val heatTrend: List<VideoMusicHeatPoint> = emptyList(),
    val wishListen: Boolean = false,
)

data class VideoMusicMv(val cover: String = "", val aid: Long = 0, val bvid: String = "", val cid: Long = 0)

data class VideoMusicStats(
    val rank: String = "", val wishCount: Int = 0, val listenPv: Long = 0, val heat: Long = 0,
    val achievements: List<String> = emptyList(),
    val usedVideoCount: Long? = null,
)

data class VideoMusicComments(val oid: Long = 0, val pageType: Int = 0, val disabled: Boolean = false)

data class VideoMusicHeatPoint(val date: Long, val heat: Long)
