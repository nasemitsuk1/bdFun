package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.net.URLDecoder

internal fun mapVideoMusic(data: JSONObject, aid: Long, cid: Long): List<VideoMusic> {
    val list = data.optJSONArray("list") ?: return emptyList()
    return (0 until list.length()).mapNotNull { i ->
        val item = list.optJSONObject(i) ?: return@mapNotNull null
        val title = item.optString("music_title").trim()
        if (title.isEmpty()) return@mapNotNull null
        val id = item.optString("music_id").trim().ifBlank {
            val raw = item.optString("jump_url").substringAfter('?', "").substringBefore('#')
                .split('&').firstOrNull { it.startsWith("music_id=") }?.substringAfter('=').orEmpty()
            try { URLDecoder.decode(raw, "UTF-8") } catch (_: IllegalArgumentException) { "" }
        }
        val url = item.optString("jump_url").trim().ifBlank {
            if (id.isEmpty()) "" else "https://music.bilibili.com/h5/music-detail?music_id=${URLEncoder.encode(id, "UTF-8")}&cid=$cid&aid=$aid&na_close_hide=1&isMulti=1"
        }
        VideoMusic(id, title, item.optString("actor").trim(), url, aid, cid,
            item.optString("cover_url").ifBlank { item.optString("cover") }.ifBlank { item.optString("mv_cover") })
    }
}

internal suspend fun BiliApiContext.videoMusic(aid: Long, cid: Long): List<VideoMusic> = withContext(Dispatchers.IO) {
    mapVideoMusic(dataRequest("/x/copyright-music-publicity/bgm/multiple/music", mapOf("aid" to aid.toString(), "cid" to cid.toString())), aid, cid)
}

internal fun videoMusicDetailParams(musicId: String, aid: Long, cid: Long): Map<String, String> = buildMap {
    put("music_id", musicId)
    put("relation_from", "bgm_page")
    if (aid > 0) put("aid", aid.toString())
    if (cid > 0) put("cid", cid.toString())
}

internal fun mapVideoMusicDetail(data: JSONObject): VideoMusicDetail {
    val artists = data.optJSONArray("artists_list")
    val achievements = data.optJSONArray("achievement")
    val comment = data.optJSONObject("music_comment")
    val flow = data.optJSONObject("flow_attr")
    val heat = data.optJSONObject("hot_song_heat")?.optJSONArray("song_heat")
    return VideoMusicDetail(
        wishListen = data.optBoolean("wish_listen"),
        title = data.optString("music_title"), originArtist = data.optString("origin_artist"),
        originArtistList = data.optString("origin_artist_list"), album = data.optString("album"),
        musicSource = data.optString("music_source"), musicPublish = data.optString("music_publish"),
        mv = VideoMusicMv(data.optString("mv_cover"), data.optLong("mv_aid"),
            data.optString("mv_bvid"), data.optLong("mv_cid")),
        artists = (0 until (artists?.length() ?: 0)).mapNotNull { artists?.optJSONObject(it) }.map {
            VideoMusicArtist(it.optLong("mid"), it.optString("name"), it.optString("face"), it.optString("identity"))
        },
        stats = VideoMusicStats(
            rank = data.optString("music_rank"), wishCount = data.optInt("wish_count"),
            listenPv = data.optLong("listen_pv"), heat = data.optLong("music_hot"),
            usedVideoCount = data.optLong("music_relation", -1L).takeIf { it >= 0L },
            achievements = (0 until (achievements?.length() ?: 0)).mapNotNull { achievements?.optString(it) },
        ),
        heatTrend = (0 until (heat?.length() ?: 0)).mapNotNull { index ->
            val point = heat?.optJSONObject(index) ?: return@mapNotNull null
            val date = point.optLong("date", 0)
            if (date <= 0 || !point.has("heat") || point.isNull("heat")) return@mapNotNull null
            val value = point.optString("heat").toLongOrNull() ?: return@mapNotNull null
            VideoMusicHeatPoint(date, value)
        }.sortedBy { it.date },
        comments = VideoMusicComments(comment?.optLong("oid") ?: 0, comment?.optInt("page_type") ?: 0,
            flow?.optBoolean("no_comment") ?: false),
    )
}

internal fun mapVideoMusicVideos(data: JSONObject): List<VideoItem> {
    val list = data.optJSONArray("list") ?: return emptyList()
    return (0 until list.length()).mapNotNull { list.optJSONObject(it) }.mapNotNull {
        val bvid = it.optString("bvid")
        if (bvid.isBlank()) return@mapNotNull null
        VideoItem(bvid = bvid, aid = it.optLong("aid"), title = it.optString("title"),
            cover = it.optString("cover"), ownerName = it.optString("up_nick_name"), ownerFace = "",
            ownerMid = it.optLong("mid"), play = it.optLong("play"), danmaku = it.optLong("danmu"),
            duration = it.optInt("duration"), pubdate = 0, extras = VideoItemExtras(cid = it.optLong("cid")))
    }.distinctBy { it.bvid to it.cid }
}

internal suspend fun BiliApiContext.videoMusicDetail(musicId: String, aid: Long, cid: Long): VideoMusicDetail = withContext(Dispatchers.IO) {
    val root = rawRequest("/x/copyright-music-publicity/bgm/detail", videoMusicDetailParams(musicId, aid, cid), signed = true)
    val code = root.optInt("code", 0)
    if (code != 0) throw BiliException(code, apiMessage(code, root.optString("message")))
    mapVideoMusicDetail(requireNotNull(root.optJSONObject("data")) { "暂无音乐详情" })
}

internal suspend fun BiliApiContext.videoMusicVideos(musicId: String): List<VideoItem> = withContext(Dispatchers.IO) {
    mapVideoMusicVideos(dataRequest("/x/copyright-music-publicity/bgm/recommend_list", mapOf("music_id" to musicId)))
}

internal fun videoMusicWishFields(musicId: String, wish: Boolean, csrf: String): Map<String, String> =
    mapOf("music_id" to musicId, "state" to if (wish) "1" else "2", "csrf" to csrf)

internal suspend fun BiliApiContext.updateVideoMusicWish(musicId: String, wish: Boolean) = withContext(Dispatchers.IO) {
    val token = csrf
    if (!isLoggedIn || token.isBlank()) throw BiliException(-101, "请先登录")
    require(musicId.isNotBlank()) { "音乐 ID 为空" }
    val response = rawRequest("/x/copyright-music-publicity/bgm/wish/update",
        videoMusicWishFields(musicId, wish, token), method = "POST", tolerateEmptyBody = false)
    val code = response.optInt("code", Int.MIN_VALUE)
    if (code != 0) throw BiliException(code, apiMessage(code, response.optString("message")))
    check(isLoggedIn && csrf == token) { "账号已切换" }
    Unit
}
